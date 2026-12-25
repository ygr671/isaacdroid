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
        places();
        runs();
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

    static void game(File d) throws IOException { put(d, "isaac.segs.bin", "x"); new File(d, "guest").mkdirs(); }
    static File root(File in, File ext) { return GameFiles.gameRoot(in.getPath(), ext == null ? null : ext.getPath()); }

    static void places() throws Exception {
        File in = dir("in"), ext = dir("ext");
        is(root(in, ext), null); is(root(in, null), null);
        // the native side's order: outside before inside, and "game" before the folder itself
        game(in); is(root(in, ext), in);
        game(new File(in, "game")); is(root(in, ext), new File(in, "game")); is(root(in, null), new File(in, "game"));
        game(ext); is(root(in, ext), ext);
        game(new File(ext, "game")); is(root(in, ext), new File(ext, "game"));
        // half a game is none
        yes(new File(ext, "game/guest").delete(), "guest"); is(root(in, ext), ext);
        yes(new File(ext, "isaac.segs.bin").delete(), "segs"); is(root(in, ext), new File(in, "game"));

        in = dir("in"); ext = dir("ext");
        String packed = "game/guest/resources/packed";
        is(GameFiles.packedDir(in, ext), new File(in, packed)); is(GameFiles.packedDir(in, null), new File(in, packed));
        new File(ext, packed).mkdirs(); is(GameFiles.packedDir(in, ext), new File(in, packed));
        put(ext, packed + "/afterbirthp.a", "x"); is(GameFiles.packedDir(in, ext), new File(ext, packed)); is(GameFiles.packedDir(in, null), new File(in, packed));
    }

    static void runs() throws Exception {
        is(GameFiles.keepRuns(null), "");
        File root = dir("runs"), saves = new File(root, GameFiles.OPTIONS).getParentFile(), to = new File(root, "isaacduo-copias");
        is(GameFiles.keepRuns(root), ""); yes(!to.exists(), "a folder for nothing");
        put(saves, "gamestate1.dat", "one"); put(saves, "gamestate3.dat", "three"); put(saves, "gamestate4.dat", "no such slot"); put(saves, "persistentgamedata1.dat", "progress");
        is(GameFiles.keepRuns(root), "");
        String[] there = to.list(); Arrays.sort(there); is(Arrays.asList(there), Arrays.asList("gamestate1.dat", "gamestate3.dat"));
        is(GameFiles.read(new File(to, "gamestate3.dat")), "three"); is(GameFiles.read(new File(saves, "gamestate3.dat")), "three");
        // the next time: the new one takes its place, and the copy of a run that is over stays
        put(saves, "gamestate1.dat", "one, later"); yes(new File(saves, "gamestate3.dat").delete(), "run");
        is(GameFiles.keepRuns(root), "");
        is(GameFiles.read(new File(to, "gamestate1.dat")), "one, later"); is(GameFiles.read(new File(to, "gamestate3.dat")), "three");
        // one that cannot be copied is told, and the others are copied all the same
        GameFiles.deleteAll(to); put(to, "gamestate1.dat/in the way", "x"); put(saves, "gamestate2.dat", "two");
        yes(GameFiles.keepRuns(root).contains("gamestate1.dat"), "said nothing");
        is(GameFiles.read(new File(to, "gamestate2.dat")), "two"); yes(!new File(to, "gamestate1.dat.tmp").exists(), "half a copy left");
        // nor can this one: there is no writing it
        GameFiles.deleteAll(to); put(to, "gamestate1.dat.tmp/in the way", "x");
        yes(GameFiles.keepRuns(root).contains("gamestate1.dat"), "said nothing"); is(GameFiles.read(new File(to, "gamestate2.dat")), "two");
    }
}
