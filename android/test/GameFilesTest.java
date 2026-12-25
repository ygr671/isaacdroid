/* IsaacDroid, based on TboiDroid Duo by espi0207, https://github.com/espi0207/tboidroid-duo
 * SPDX-License-Identifier: GPL-3.0-only */
package org.tboi.recomp;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;

public final class GameFilesTest {
    static File top;

    static void yes(boolean ok, String what) { if (!ok) throw new AssertionError(what); }
    static void is(Object got, Object want) { if (got == null ? want != null : !got.equals(want)) throw new AssertionError("<" + got + "> and not <" + want + ">"); }
    /** An empty folder. */
    static File dir(String name) { File d = new File(top, name); GameFiles.deleteAll(d); yes(d.mkdirs(), name); return d; }
    static File put(File d, String name, String text) throws IOException { File f = new File(d, name); f.getParentFile().mkdirs(); GameFiles.write(f, text); return f; }

    public static void main(String[] x) throws Exception {
        top = java.nio.file.Files.createTempDirectory("gamefiles").toFile();
        try { all(); } finally { GameFiles.deleteAll(top); }
        yes(!top.exists(), "left behind");
    }

    static void all() throws Exception {
        files();
        System.out.println("GameFilesTest: ok");
    }

    static void files() throws Exception {
        File d = dir("files");
        for (String s : new String[] { "", "one line", "Íñigo, привет, 日本, 😀\n" }) is(GameFiles.read(put(d, "a", s)), s);
        put(d, "a", "a long text"); is(GameFiles.read(put(d, "a", "short")), "short");
        try { GameFiles.read(new File(d, "none")); yes(false, "read a file that is not there"); } catch (IOException good) { }

        File out = put(d, "outside/keep", "x"), in = new File(d, "in");
        put(in, "a/b/c", "x");
        java.nio.file.Files.createSymbolicLink(new File(in, "folder").toPath(), out.getParentFile().toPath());
        java.nio.file.Files.createSymbolicLink(new File(in, "file").toPath(), out.toPath());
        GameFiles.deleteAll(in);
        yes(!in.exists(), "a folder is still there"); yes(out.isFile(), "followed a link");
        GameFiles.deleteAll(new File(d, "none"));
        File link = new File(d, "link");
        java.nio.file.Files.createSymbolicLink(link.toPath(), out.getParentFile().toPath());
        GameFiles.deleteAll(link); yes(!java.nio.file.Files.isSymbolicLink(link.toPath()), "the link is still there"); yes(out.isFile(), "followed a link");
    }
}
