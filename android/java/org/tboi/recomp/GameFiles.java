/* TboiDroid Duo, Copyright (C) 2026 espi0207 <https://github.com/espi0207/tboidroid-duo>
 * SPDX-License-Identifier: GPL-3.0-only
 * Changed for IsaacDroid: gathered here from BundledMods, DuoPanel and Files. */
package org.tboi.recomp;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/** What the app does with the game's files that needs nothing of Android, so that android/test/GameFilesTest.java can run
 *  it on any computer. No android.* import here; what needs a Context is in Files. */
final class GameFiles {
    private GameFiles() { }

    static String read(File f) throws IOException {
        try (InputStream in = new FileInputStream(f)) {
            byte[] b = new byte[(int) f.length()];
            int off = 0;
            for (int n; off < b.length && (n = in.read(b, off, b.length - off)) > 0; ) off += n;
            return new String(b, 0, off, StandardCharsets.UTF_8);
        }
    }

    static void write(File f, String s) throws IOException {
        try (OutputStream out = new FileOutputStream(f)) { out.write(s.getBytes(StandardCharsets.UTF_8)); }
    }

    /** With everything in it. A link goes, and what it points to stays. */
    static void deleteAll(File f) {
        File[] in = java.nio.file.Files.isSymbolicLink(f.toPath()) ? null : f.listFiles();
        if (in != null) for (File c : in) deleteAll(c);
        f.delete();
    }

    static final String OPTIONS = "saves/documents/my games/binding of isaac repentance+/options.ini";

    /** The folder the native side will run the game from (the same choice as android_jni.c), or null. */
    static File gameRoot(String internal, String external) {
        if (external != null) {
            File e = new File(external, "game");
            if (hasGame(e)) return e;
            if (hasGame(new File(external))) return new File(external);
        }
        File i = new File(internal, "game");
        if (hasGame(i)) return i;
        return hasGame(new File(internal)) ? new File(internal) : null;
    }

    private static boolean hasGame(File d) {
        return new File(d, "isaac.segs.bin").exists() && new File(d, "guest").exists();
    }

    /** The folder with the game's packed archives, where the native side looks for the game. */
    static File packedDir(File internal, File external) {
        File[] roots = { external != null ? new File(external, "game") : null, new File(internal, "game") };
        for (File r : roots) {
            if (r == null) continue;
            File p = new File(r, "guest/resources/packed");
            if (new File(p, "afterbirthp.a").isFile()) return p;
        }
        return new File(internal, "game/guest/resources/packed");
    }

    /** A copy of the runs in progress as they were when the app was opened (game/isaacduo-copias): the port now also
     *  saves when you leave the app, and this keeps the save from before that at hand. Gives back what went wrong, a line for each, or "". */
    static String keepRuns(File root) {
        if (root == null) return "";
        StringBuilder bad = new StringBuilder();
        File from = new File(root, GameFiles.OPTIONS).getParentFile(), to = new File(root, "isaacduo-copias");
        for (int i = 1; i <= 3; i++) {
            File f = new File(from, "gamestate" + i + ".dat");
            if (!f.isFile()) continue;
            to.mkdirs();
            File tmp = new File(to, f.getName() + ".tmp");
            try (InputStream in = new FileInputStream(f); OutputStream out = new FileOutputStream(tmp)) {
                byte[] b = new byte[65536];
                for (int n; (n = in.read(b)) > 0; ) out.write(b, 0, n);
            } catch (IOException e) { bad.append(e).append('\n'); tmp.delete(); continue; }
            if (!tmp.renameTo(new File(to, f.getName()))) { bad.append("cannot rename ").append(tmp).append('\n'); tmp.delete(); }
        }
        return bad.toString();
    }
}
