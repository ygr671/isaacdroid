/* IsaacDroid, based on TboiDroid Duo by espi0207, https://github.com/espi0207/tboidroid-duo
 * SPDX-License-Identifier: GPL-3.0-only */
package org.tboi.recomp;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.GZIPInputStream;

/** The few messages of Steam's client protocol that telling it "playing" takes (R-08), after android/steam/cm/native_steamproto.c.
 *  The numbers are those of SteamDatabase/Protobufs and SteamKit. No android.* import: android/test/SteamPlayingTest.java runs it. */
final class SteamWire {
    private SteamWire() { }

    static final int MULTI = 1, HEARTBEAT = 703, LOG_OFF = 706, GAMES_PLAYED = 742, LOGON_ANSWER = 751, LOGGED_OFF = 757, ACCOUNT_INFO = 768,
            LOGON = 5514, PLAYING_STATE = 9600, HELLO = 9805;
    private static final int PROTO = 0x80000000, VERSION = 65580, WINDOWS_10 = 16, LARGEST = 16 << 20;

    static final class Out {
        private final ByteArrayOutputStream b = new ByteArrayOutputStream();
        private void raw(long v) { for (; (v & ~127L) != 0; v >>>= 7) b.write((int) v & 127 | 128); b.write((int) v); }
        Out number(int field, long v) { raw((long) field << 3); raw(v); return this; }
        Out fixed64(int field, long v) { raw((long) field << 3 | 1); for (int i = 0; i < 64; i += 8) b.write((int) (v >>> i)); return this; }
        Out fixed32(int field, int v) { raw((long) field << 3 | 5); for (int i = 0; i < 32; i += 8) b.write(v >>> i); return this; }
        Out bytes(int field, byte[] v) { raw((long) field << 3 | 2); raw(v.length); b.write(v, 0, v.length); return this; }
        Out text(int field, String v) { return bytes(field, v.getBytes(StandardCharsets.UTF_8)); }
        byte[] done() { return b.toByteArray(); }
    }

    /** One message as it came. */
    static final class Message {
        final int kind;
        final byte[] header, body;
        Message(int kind, byte[] header, byte[] body) { this.kind = kind; this.header = header; this.body = body; }
    }

    /** The last value of a field, a Long or a byte[], or null when it is not there. */
    static Object field(byte[] m, int wanted) throws IOException {
        Object found = null;
        int[] at = { 0 };
        while (at[0] < m.length) {
            long tag = varint(m, at);
            Object v;
            switch ((int) tag & 7) {
                case 0: v = varint(m, at); break;
                case 1: v = little(m, at, 8); break;
                case 2: { long n = varint(m, at); if (n < 0 || n > m.length - at[0]) throw new IOException("a field too long"); v = part(m, at[0], (int) n); at[0] += (int) n; break; }
                case 5: v = little(m, at, 4); break;
                default: throw new IOException("a field of no known kind");
            }
            if (tag >>> 3 == wanted) found = v;
        }
        return found;
    }
    static long number(byte[] m, int field, long none) throws IOException { Object v = field(m, field); return v instanceof Long ? (Long) v : none; }

    private static long varint(byte[] m, int[] at) throws IOException {
        long v = 0;
        for (int s = 0; s < 64; s += 7) {
            if (at[0] >= m.length) throw new IOException("cut short");
            byte b = m[at[0]++];
            v |= (long) (b & 127) << s;
            if (b >= 0) return v;
        }
        throw new IOException("a number too long");
    }
    private static long little(byte[] m, int[] at, int n) throws IOException {
        if (n > m.length - at[0]) throw new IOException("cut short");
        long v = 0;
        for (int i = 0; i < n; i++) v |= (m[at[0]++] & 255L) << 8 * i;
        return v;
    }
    private static byte[] part(byte[] m, int from, int n) { return java.util.Arrays.copyOfRange(m, from, from + n); }

    static byte[] frame(int kind, byte[] header, byte[] body) {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        for (int v : new int[] { kind | PROTO, header.length }) for (int i = 0; i < 32; i += 8) o.write(v >>> i);
        o.write(header, 0, header.length);
        o.write(body, 0, body.length);
        return o.toByteArray();
    }

    /** The messages in what Steam sent, which can be several in one, and compressed. Those of the old kind are left out. */
    static List<Message> split(byte[] p) throws IOException { List<Message> l = new ArrayList<>(); split(p, l, 0); return l; }
    private static void split(byte[] p, List<Message> l, int depth) throws IOException {
        int[] at = { 0 };
        int kind = (int) little(p, at, 4);
        if ((kind & PROTO) == 0) return;
        long n = little(p, at, 4);
        if (n > p.length - 8) throw new IOException("a header too long");
        byte[] header = part(p, 8, (int) n), body = part(p, 8 + (int) n, p.length - 8 - (int) n);
        kind &= ~PROTO;
        if (kind != MULTI) { l.add(new Message(kind, header, body)); return; }
        Object in = field(body, 2);
        if (!(in instanceof byte[]) || depth > 1) throw new IOException("a bundle that cannot be opened");
        byte[] all = number(body, 1, 0) > 0 ? unzip((byte[]) in) : (byte[]) in;
        for (at[0] = 0; at[0] < all.length; ) {
            long k = little(all, at, 4);
            if (k > all.length - at[0]) throw new IOException("a message too long");
            split(part(all, at[0], (int) k), l, depth + 1);
            at[0] += (int) k;
        }
    }
    private static byte[] unzip(byte[] b) throws IOException {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        try (GZIPInputStream in = new GZIPInputStream(new ByteArrayInputStream(b))) {
            byte[] x = new byte[1 << 14];
            for (int n; (n = in.read(x)) > 0; ) { o.write(x, 0, n); if (o.size() > LARGEST) throw new IOException("too large"); }
        }
        return o.toByteArray();
    }

    // ---- what is said ----------------------------------------------------------------------------------------------

    static byte[] header(long account, long session) { return new Out().fixed64(1, account).number(2, session).done(); }
    static byte[] hello() { return new Out().number(1, VERSION).done(); }

    /** As the native side signs in, but for `login`: without a number of its own, one of the two connections would close the other. */
    static byte[] logon(long account, String token, String device, int login, byte[] machine, long instance) {
        return new Out().number(1, VERSION).number(2, login & 0xffffffffL).number(3, 0).number(5, 1771).text(6, "english").number(7, WINDOWS_10).number(8, 1)
                .bytes(11, new Out().fixed32(1, login).done()).fixed64(22, account).bytes(30, machine).number(33, 2).text(96, device).text(97, device)
                .fixed64(100, instance).number(102, 1).text(108, token).done();
    }

    /** `app` is being played, or nothing is with 0. */
    static byte[] played(int app, long account, int process) {
        Out o = new Out();
        if (app != 0) o.bytes(1, new Out().fixed64(2, app).number(9, process).number(12, account & 0xffffffffL).done());
        return o.number(2, WINDOWS_10).done();
    }
}
