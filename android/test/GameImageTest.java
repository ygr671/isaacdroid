/* IsaacDroid, based on TboiDroid Duo by espi0207, https://github.com/espi0207/tboidroid-duo
 * SPDX-License-Identifier: GPL-3.0-only */
package org.tboi.recomp;

import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;

/** Which version of the game an isaac.segs.bin was made from, with programs made here: nothing of the game. */
public final class GameImageTest {
    static final int PE = 0x400;             // far from the start: the headers are then in two segments, with zeros between them

    static void yes(boolean ok, String what) { if (!ok) throw new AssertionError(what); }

    /** A program for Windows with one section, made at that time. */
    static byte[] exe(int made) {
        ByteBuffer d = ByteBuffer.allocate(0x1200).order(ByteOrder.LITTLE_ENDIAN);
        d.putShort(0, (short) 0x5a4d).putInt(0x3c, PE).putInt(PE, 0x4550).putShort(PE + 6, (short) 1).putInt(PE + 8, made);
        d.putShort(PE + 20, (short) 0xe0).putInt(PE + 24 + 28, 0x400000).putInt(PE + 24 + 56, 0x3000).putInt(PE + 24 + 60, 0x1000);
        int s = PE + 24 + 0xe0;
        for (int i = 0; i < 5; i++) d.put(s + i, ".text".getBytes(StandardCharsets.US_ASCII)[i]);
        d.putInt(s + 8, 0x200).putInt(s + 12, 0x1000).putInt(s + 16, 0x200).putInt(s + 20, 0x1000);
        for (int i = 0x1000; i < 0x1200; i++) d.put(i, (byte) 0x90);
        return d.array();
    }

    public static void main(String[] x) throws Exception {
        File f = File.createTempFile("gameimage", ".bin");
        try {
            byte[] good = GameImage.segments(exe(GameImage.MADE));
            yes(ByteBuffer.wrap(good).order(ByteOrder.LITTLE_ENDIAN).getInt(8) > 1, "one segment only: the zeros were not skipped");
            is(f, good, true, "the version of the app");
            is(f, GameImage.segments(exe(0x6b0775bf)), false, "v1.9.7.20");
            is(f, GameImage.segments(exe(GameImage.MADE + 1)), false, "one second later");
            is(f, GameImage.segments(exe(0)), false, "no date");
            is(f, exe(GameImage.MADE), false, "the program itself");
            is(f, new byte[0], false, "an empty file");
            for (int n : new int[] { 3, 12, 20, 40 }) is(f, Arrays.copyOf(good, n), false, "cut at " + n);
        } finally { f.delete(); }
        yes(!GameImage.current(f), "a file that is not there");
        System.out.println("GameImageTest: ok");
    }

    static void is(File f, byte[] segs, boolean want, String what) throws IOException {
        Files.write(f.toPath(), segs);
        yes(GameImage.current(f) == want, what + (want ? ": not taken" : ": taken for the right one"));
    }
}
