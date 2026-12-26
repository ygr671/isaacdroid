/* IsaacDroid, based on TboiDroid Duo by espi0207, https://github.com/espi0207/tboidroid-duo
 * SPDX-License-Identifier: GPL-3.0-only */
package org.tboi.recomp;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.InetSocketAddress;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;

/** A websocket to one of Steam's servers, over TLS with the system's certificates. Not SteamTls: there a connection that waits
 *  for something to read holds up all the others, and the native side sends the achievements through it. */
final class SteamLine implements SteamPlaying.Line {
    private static final String LIST = "https://api.steampowered.com/ISteamDirectory/GetCMListForConnect/v1/?cellid=0&cmtype=websockets";
    /** The account's key is in the first thing said to a server: only a name under Steam's own domains will do. */
    private static final Pattern SERVER = Pattern.compile("\"endpoint\":\"([a-z0-9.-]+\\.(?:steamserver\\.net|steampowered\\.com)):(\\d{1,5})\"");
    private static final int WAIT = 12_000, SILENCE = 60_000, LARGEST = 16 << 20;

    private final java.io.Closeable socket;
    private final DataInputStream in;
    private final OutputStream out;
    private final SecureRandom random = new SecureRandom();

    SteamLine(java.io.Closeable socket, InputStream in, OutputStream out) { this.socket = socket; this.in = new DataInputStream(in); this.out = out; }

    /** {name, port} of each server in Steam's answer that is Steam's. */
    static List<String[]> servers(String json) {
        List<String[]> l = new ArrayList<>();
        for (Matcher m = SERVER.matcher(json); m.find(); ) l.add(new String[] { m.group(1), m.group(2) });
        return l;
    }

    static SteamPlaying.Line open() throws IOException {
        List<String[]> all = servers(list());
        IOException last = new IOException("no server");
        for (int i = 0; i < all.size() && i < 4; i++) {
            SSLSocket s = (SSLSocket) SSLSocketFactory.getDefault().createSocket();
            try {
                String host = all.get(i)[0];
                int port = Integer.parseInt(all.get(i)[1]);
                SSLParameters p = s.getSSLParameters();
                p.setEndpointIdentificationAlgorithm("HTTPS");
                s.setSSLParameters(p);
                s.setTcpNoDelay(true);
                s.setSoTimeout(WAIT);
                s.connect(new InetSocketAddress(host, port), WAIT);
                s.startHandshake();
                SteamLine l = new SteamLine(s, new java.io.BufferedInputStream(s.getInputStream()), s.getOutputStream());
                l.greet(host + ":" + port);
                s.setSoTimeout(SILENCE);                // each beat is answered: more silence than this and it is dead
                return l;
            } catch (IOException | RuntimeException e) { s.close(); last = e instanceof IOException ? (IOException) e : new IOException(e); }
        }
        throw last;
    }

    private static String list() throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(LIST).openConnection();
        c.setConnectTimeout(WAIT);
        c.setReadTimeout(WAIT);
        c.setInstanceFollowRedirects(false);
        try (InputStream in = c.getInputStream()) {
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            byte[] b = new byte[8192];
            for (int n; (n = in.read(b)) > 0; ) { o.write(b, 0, n); if (o.size() > 1 << 20) throw new IOException("too large"); }
            return o.toString("UTF-8").replace("\\/", "/");
        } finally { c.disconnect(); }
    }

    void greet(String host) throws IOException {
        byte[] key = new byte[16];
        random.nextBytes(key);
        out.write(("GET /cmsocket/ HTTP/1.1\r\nHost: " + host + "\r\nUpgrade: websocket\r\nConnection: Upgrade\r\nSec-WebSocket-Key: "
                + java.util.Base64.getEncoder().encodeToString(key) + "\r\nSec-WebSocket-Version: 13\r\n\r\n").getBytes(StandardCharsets.US_ASCII));
        out.flush();
        StringBuilder head = new StringBuilder();
        while (head.indexOf("\r\n\r\n") < 0) { head.append((char) in.readUnsignedByte()); if (head.length() > 8192) throw new IOException("no websocket"); }
        if (!head.toString().startsWith("HTTP/1.1 101 ")) throw new IOException("no websocket");
    }

    @Override public void send(byte[] message) throws IOException { write(2, message); }
    @Override public void beat() throws IOException { write(9, new byte[0]); }

    /** Masked, as all that a client sends has to be. */
    private synchronized void write(int kind, byte[] b) throws IOException {
        ByteArrayOutputStream o = new ByteArrayOutputStream(b.length + 14);
        o.write(128 | kind);
        if (b.length < 126) o.write(128 | b.length);
        else if (b.length < 65536) { o.write(128 | 126); o.write(b.length >>> 8); o.write(b.length); }
        else { o.write(128 | 127); for (int s = 56; s >= 0; s -= 8) o.write((int) ((long) b.length >>> s)); }
        byte[] mask = new byte[4];
        random.nextBytes(mask);
        o.write(mask, 0, 4);
        for (int i = 0; i < b.length; i++) o.write(b[i] ^ mask[i & 3]);
        out.write(o.toByteArray());
        out.flush();
    }

    @Override public byte[] receive() throws IOException {
        ByteArrayOutputStream whole = new ByteArrayOutputStream();
        while (true) {
            int first = in.read();
            if (first < 0) return null;
            int second = in.readUnsignedByte(), kind = first & 15;
            long n = second & 127;
            if (n == 126) n = in.readUnsignedShort(); else if (n == 127) n = in.readLong();
            if (n < 0 || n + whole.size() > LARGEST) throw new IOException("too large");
            byte[] mask = new byte[4], b = new byte[(int) n];
            if ((second & 128) != 0) in.readFully(mask);
            in.readFully(b);
            for (int i = 0; i < b.length; i++) b[i] ^= mask[i & 3];
            if (kind == 8) return null;
            if (kind == 9) { write(10, b); continue; }
            if (kind > 2) continue;                     // the answer to a beat
            whole.write(b, 0, b.length);
            if ((first & 128) != 0) return whole.toByteArray();
        }
    }

    @Override public void close() { try { socket.close(); } catch (IOException ignored) { } }
}
