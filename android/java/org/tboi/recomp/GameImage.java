package org.tboi.recomp;

import java.io.File;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Isaac Duo: isaac.segs.bin from the player's own isaac-ng.exe.
 *
 * The recompiled code is in libisaac.so; what it still takes from the .exe is the program's initial memory: its headers
 * and sections, each at its address, as Windows would load them. That is all this does (the same as upstream's
 * scripts/recomp/host/memimage.py): it reads the file, nothing in it is changed, decrypted or run. Left out are .reloc
 * (only for loading somewhere else) and .bind (Steam's own piece, which is no part of the game).
 *
 * The file: "ISMG", version 1, count, image base; then address and length of each segment; then their bytes. Runs of 256
 * zeros or more are not stored.
 */
final class GameImage {
    /** The one version of the game this app is for: isaac-ng.exe of Repentance+ v1.9.7.22 (Steam build 27665785), when it was
     *  made (in its own headers), and the library with the places of that one. scripts/ci/test/test_game_version.py keeps
     *  what else names the version the same as here. */
    static final String VERSION = "1.9.7.22";
    static final String EXE_SHA256 = "b45abb39fe9a48eaeb975bc85f44c578c623ed0d555365cf76e4237254e6387e";
    /** Its languages' archives (resources/packed): on their own, with no isaac-ng.exe beside them, only this tells their version. */
    static final Map<String, String> LANGUAGES = new HashMap<>();
    static {
        LANGUAGES.put("repentance_de.a", "cc11543a05cacc9a2ff3bb7e65cd5bd4da6d6974fa50df53c30ffd69b5ea6c86");
        LANGUAGES.put("repentance_es.a", "3114d2072d802c5d3ba9601a3b9458d3ae64eedc503a69cbe6e78a062580d937");
        LANGUAGES.put("repentance_fr.a", "e219b76542b607f1eac340c9c56d4ef704d95aa6b6702c81740ab1b0a5382a02");
        LANGUAGES.put("repentance_jp.a", "3fd77b9b75ee8d0cac337ba2f9cf75815a0fbe08e0b9131d425b830e8c48002c");
        LANGUAGES.put("repentance_kr.a", "706ff60eda84cc0e4a3bae7ef42fc62edfe505fc2b2269ef4bc070fd33ac5612");
        LANGUAGES.put("repentance_ru.a", "c65f4e14e03f77bd0c69ba71b420e79b8775c59a6fc738c1fdd27fff2ae40b30");
        LANGUAGES.put("repentance_zh.a", "5e83608ed845bccc4cc208114b936fafc65616d9b72672c356defe9a54cf311b");
    }
    static final int MADE = 0x6b2e00d5;
    /** The version of its runs, in their first bytes: "ISAACNG_GSR0171". It throws away a newer one. */
    static final int RUNS = 171;
    static final String LIBRARY = "isaac-" + VERSION;
    private static final int ZERO_RUN = 256;
    static final int START = 1 << 16;                    // the program's headers are the first segments

    private GameImage() { }

    static String sha256(byte[] b) throws IOException {
        try {
            return hex(MessageDigest.getInstance("SHA-256").digest(b));
        } catch (NoSuchAlgorithmException e) { throw new IOException(e); }
    }

    static String sha256(InputStream in) throws IOException {
        try {
            MessageDigest d = MessageDigest.getInstance("SHA-256");
            byte[] b = new byte[1 << 18];
            for (int n; (n = in.read(b)) > 0; ) d.update(b, 0, n);
            return hex(d.digest());
        } catch (NoSuchAlgorithmException e) { throw new IOException(e); }
    }

    private static String hex(byte[] b) {
        StringBuilder s = new StringBuilder();
        for (byte x : b) s.append(String.format(Locale.ROOT, "%02x", x));
        return s.toString();
    }

    /** Whether an isaac.segs.bin was made from that version: one from before an update of the app may be there still. */
    static boolean current(File segs) {
        try (java.io.RandomAccessFile f = new java.io.RandomAccessFile(segs, "r")) {
            byte[] b = new byte[(int) Math.min(f.length(), START)];
            f.readFully(b);
            return current(b);
        } catch (IOException none) { return false; }
    }

    /** The same, from its first START bytes, or all of it if it has less. */
    static boolean current(byte[] b) {
        try {
            ByteBuffer d = ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN);
            if (d.getInt(0) != 0x474d5349) return false;                         // "ISMG"
            int base = d.getInt(12);
            return at(d, base + at(d, base + 0x3c) + 8) == MADE;
        } catch (RuntimeException none) { return false; }
    }

    /** Four bytes of the program's memory; those that are not stored are zeros. */
    private static int at(ByteBuffer d, int address) {
        int count = d.getInt(8), from = 16 + 8 * count, v = 0;
        for (int i = 0; i < count && from < d.limit(); from += d.getInt(20 + 8 * i++)) {
            int start = d.getInt(16 + 8 * i), length = d.getInt(20 + 8 * i);
            for (int k = 0; k < 4; k++) if (address + k >= start && address + k < start + length) v |= (d.get(from + address + k - start) & 0xff) << (8 * k);
        }
        return v;
    }

    static byte[] segments(byte[] exe) throws IOException {
        try {
            ByteBuffer d = ByteBuffer.wrap(exe).order(ByteOrder.LITTLE_ENDIAN);
            int pe = d.getInt(0x3c), count = d.getShort(pe + 6) & 0xffff, opt = d.getShort(pe + 20) & 0xffff;
            int base = d.getInt(pe + 24 + 28), size = d.getInt(pe + 24 + 56), headers = d.getInt(pe + 24 + 60);
            if (d.getInt(pe) != 0x4550 || size <= 0 || size > 64 << 20) throw new IOException("PE");
            byte[] m = new byte[size];
            System.arraycopy(exe, 0, m, 0, headers);
            for (int i = 0; i < count; i++) {
                int s = pe + 24 + opt + 40 * i;
                String name = new String(exe, s, 8, StandardCharsets.US_ASCII).trim();
                if (name.equals(".reloc") || name.equals(".bind")) continue;
                int virtual = d.getInt(s + 8), at = d.getInt(s + 12), raw = d.getInt(s + 16), from = d.getInt(s + 20);
                System.arraycopy(exe, from, m, at, virtual == 0 ? raw : Math.min(raw, virtual));
            }
            List<int[]> segs = new ArrayList<>();
            for (int i = 0; i < size; ) {
                while (i < size && m[i] == 0) i++;
                if (i >= size) break;
                int start = i, end = i;                                  // end: one past the last byte that is not zero
                for (int zeros = 0; i < size && zeros < ZERO_RUN; i++) {
                    if (m[i] == 0) zeros++; else { zeros = 0; end = i + 1; }
                }
                segs.add(new int[] { start, end - start });
            }
            ByteBuffer head = ByteBuffer.allocate(16 + 8 * segs.size()).order(ByteOrder.LITTLE_ENDIAN);
            head.put("ISMG".getBytes(StandardCharsets.US_ASCII)).putInt(1).putInt(segs.size()).putInt(base);
            for (int[] s : segs) head.putInt(base + s[0]).putInt(s[1]);
            ByteArrayOutputStream out = new ByteArrayOutputStream(size);
            out.write(head.array());
            for (int[] s : segs) out.write(m, s[0], s[1]);
            return out.toByteArray();
        } catch (RuntimeException e) { throw new IOException("PE: " + e.getMessage()); }
    }

    /** Laptop check: java GameImage.java <exe> <out> */
    public static void main(String[] a) throws IOException {
        byte[] exe = java.nio.file.Files.readAllBytes(new File(a[0]).toPath());
        java.nio.file.Files.write(new File(a[1]).toPath(), segments(exe));
        System.out.println((sha256(exe).equals(EXE_SHA256) ? VERSION : "another build") + ", and from its segments " + (current(new File(a[1])) ? VERSION : "another build"));
    }
}
