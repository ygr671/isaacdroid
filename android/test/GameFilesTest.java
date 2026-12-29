/* IsaacDroid, based on TboiDroid Duo by espi0207, https://github.com/espi0207/tboidroid-duo
 * SPDX-License-Identifier: GPL-3.0-only */
package org.tboi.recomp;

import java.io.File;
import java.io.IOException;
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
        mods();
        repentogon();
        trusted();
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

    static final String RUN = "ISAACNG_GSR0171 ";
    static void runs() throws Exception {
        is(GameFiles.keepRuns(null), "");
        File root = dir("runs"), saves = GameFiles.saves(root), to = GameFiles.copies(root);
        is(GameFiles.keepRuns(root), ""); yes(!to.exists(), "a folder for nothing");
        put(saves, "gamestate1.dat", RUN + "one"); put(saves, "gamestate3.dat", RUN + "three"); put(saves, "gamestate4.dat", RUN + "no such slot"); put(saves, "persistentgamedata1.dat", "progress");
        is(GameFiles.keepRuns(root), "");
        String[] there = to.list(); Arrays.sort(there); is(Arrays.asList(there), Arrays.asList("gamestate1.dat", "gamestate1.progreso.dat", "gamestate3.dat"));
        is(GameFiles.read(new File(to, "gamestate3.dat")), RUN + "three"); is(GameFiles.read(new File(saves, "gamestate3.dat")), RUN + "three"); is(GameFiles.read(new File(to, "gamestate1.progreso.dat")), "progress");
        // the next time: the new one takes its place, and the copy of a run that is over stays
        put(saves, "gamestate1.dat", RUN + "one, later"); yes(new File(saves, "gamestate3.dat").delete(), "run");
        is(GameFiles.keepRuns(root), "");
        is(GameFiles.read(new File(to, "gamestate1.dat")), RUN + "one, later"); is(GameFiles.read(new File(to, "gamestate3.dat")), RUN + "three"); yes(!new File(saves, "gamestate3.dat").exists(), "a run that is over came back");
        // one that cannot be copied is told, and the others are copied all the same
        GameFiles.deleteAll(to); put(to, "gamestate1.dat/in the way", "x"); put(saves, "gamestate2.dat", RUN + "two");
        yes(GameFiles.keepRuns(root).contains("gamestate1.dat"), "said nothing");
        is(GameFiles.read(new File(to, "gamestate2.dat")), RUN + "two"); yes(!new File(to, "gamestate1.dat.back").exists(), "half a copy left");
        // two of them: both are told
        GameFiles.deleteAll(to); put(to, "gamestate1.dat/in the way", "x"); put(to, "gamestate2.dat/in the way", "x");
        String both = GameFiles.keepRuns(root); yes(both.contains("gamestate1.dat") && both.contains("gamestate2.dat"), both);

        // on opening: one that the game threw away is back, and it is what the copy is made of
        GameFiles.deleteAll(to); put(to, "gamestate2.dat", RUN + "two"); put(to, Runs.THROWN, "2"); yes(new File(saves, "gamestate2.dat").delete(), "run");
        is(GameFiles.keepRuns(root), ""); is(GameFiles.read(new File(saves, "gamestate2.dat")), RUN + "two");

        // cut with both files written: finished before the player puts another one there, and it does not go over that one later
        put(saves, "gamestate2.dat.tmp", RUN + "new"); put(saves, "persistentgamedata2.dat.tmp", "new"); put(saves, "par2", "");
        GameFiles.settle(root);
        is(GameFiles.read(new File(saves, "gamestate2.dat")) + GameFiles.read(new File(saves, "persistentgamedata2.dat")), RUN + "newnew");
        put(saves, "persistentgamedata2.dat", "imported");
        is(GameFiles.keepRuns(root), ""); is(GameFiles.read(new File(saves, "persistentgamedata2.dat")), "imported");
    }

    static File mod(File root, String folder, String name) throws IOException { return put(root, "mods/" + folder + "/metadata.xml", "<metadata><name>" + name + "</name></metadata>").getParentFile(); }
    static String names(File root) { StringBuilder s = new StringBuilder(); for (GameFiles.Mod m : GameFiles.mods(root)) s.append(m.name).append(m.on ? "" : " (off)").append(';'); return s.toString(); }

    static void mods() throws Exception {
        File root = dir("mods");
        is(names(root), "");
        mod(root, "zeta_12", " Zeta &amp; Co "); mod(root, "signs_3", "!!~Alpha"); mod(root, "odd_4", "!!!");
        put(root, "mods/no name_567/metadata.xml", "<metadata/>"); put(root, "mods/not a mod/main.lua", ""); put(root, "mods/.hidden/metadata.xml", ""); put(root, "mods/a file", "");
        is(names(root), "!!!;Alpha;no name;Zeta & Co;");
        put(root, "mods/zeta_12/disable.it", ""); is(names(root), "!!!;Alpha;no name;Zeta & Co (off);");
        put(root, "mods/zeta_12/" + GameFiles.MARK, "1"); is(names(root), "!!!;Alpha;no name;Zeta & Co (off);");

        // the game's own mark for off; twice the same is no error
        GameFiles.Mod alpha = GameFiles.mods(root).get(1); File off = new File(alpha.dir, "disable.it");
        for (boolean on : new boolean[] { false, false, true, true }) { GameFiles.turn(alpha, on); is(alpha.on, on); is(off.exists(), !on); is(GameFiles.mods(root).get(1).on, on); }

        // only from the mods folder
        GameFiles.Mod away = new GameFiles.Mod(); away.dir = put(root, "saves/keep", "x").getParentFile(); away.name = "away";
        yes(!GameFiles.remove(root, away), "removed something else"); yes(away.dir.isDirectory(), "gone");
        put(root, ".mod-gone/left from before", "x");
        yes(GameFiles.remove(root, alpha), "not removed"); yes(!alpha.dir.exists() && !new File(root, ".mod-gone").exists(), "left behind");
        is(names(root), "!!!;no name;Zeta & Co (off);");
        yes(!GameFiles.remove(root, alpha), "removed twice");
        File kept = mod(dir("elsewhere"), "x_9", "Linked");
        java.nio.file.Files.createSymbolicLink(new File(root, "mods/linked_9").toPath(), kept.toPath());
        for (GameFiles.Mod m : GameFiles.mods(root)) if (m.name.equals("Linked")) yes(GameFiles.remove(root, m), "not removed");
        is(names(root), "!!!;no name;Zeta & Co (off);"); yes(new File(kept, "metadata.xml").isFile(), "followed a link");
        // one that TboiDroid Duo had put there goes like any other
        yes(GameFiles.remove(root, GameFiles.mods(root).get(2)), "a marked one stays"); is(names(root), "!!!;no name;");
    }

    /** A mod for REPENTOGON does nothing here, and the menu says so. */
    static void repentogon() throws Exception {
        File root = dir("repentogon");
        int n = 0;
        yes(!GameFiles.needsMore(mod(root, "none", "None")), "without a main.lua");
        for (String l : new String[] { "include('x')\nif not REPENTOGON then\n\treturn\nend", "if (REPENTOGON == nil) then print('no') return end", "if not _G.REPENTOGON then error() ; return end" })
            yes(GameFiles.needsMore(put(root, "yes" + n++ + "/main.lua", l).getParentFile()), l);
        for (String l : new String[] { "if not REPENTOGON then x = 1 end\nlocal function a() return 2 end", "if REPENTOGON then return end", "-- if not REPENTOGON then return end\nlocal x",
                "--[[ if not REPENTOGON then\nreturn end ]] local x", "" })
            yes(!GameFiles.needsMore(put(root, "no" + n++ + "/main.lua", l).getParentFile()), l);
        for (String l : new String[] { "Requires REPENTOGON!", "requires [b]REPENTOGON[/b]", "You need the latest Repentogon" }) yes(GameFiles.needsMore(put(root, "meta" + n++ + "/metadata.xml", l).getParentFile()), l);
        yes(!GameFiles.needsMore(put(root, "meta" + n + "/metadata.xml", "Works with REPENTOGON too").getParentFile()), "only names it");
        String eid = "item effects (Detailed informations require REPENTOGON installed!)";
        yes(!GameFiles.needsMore(put(root, GameFiles.EID + "/metadata.xml", eid).getParentFile()), "External Item Descriptions"); yes(GameFiles.needsMore(put(root, "other/metadata.xml", eid).getParentFile()), "another one");
    }

    /** The page of the mods says what the native side does with achievements: the names have to be the same ones. */
    static void trusted() throws Exception {
        File root = dir("trusted");
        yes(GameFiles.trusted(new File(root, GameFiles.EID.toUpperCase(java.util.Locale.ROOT))), "EID"); yes(GameFiles.trusted(new File(root, GameFiles.BARS)), "Boss Bars");
        File m = mod(root, "other_1", "Other"); yes(!GameFiles.trusted(m), "any mod"); put(m, GameFiles.MARK, ""); yes(GameFiles.trusted(m), "marked");
        String c = GameFiles.read(new File("../android_jni.c"));
        java.util.Set<String> there = new java.util.TreeSet<>();
        java.util.regex.Matcher x = java.util.regex.Pattern.compile("strcasecmp\\(e->d_name, \"([^\"]+)\"\\)").matcher(c);
        while (x.find()) there.add(x.group(1));
        is(there, new java.util.TreeSet<>(Arrays.asList(GameFiles.EID, GameFiles.BARS)));
        yes(c.contains("%s/%s/" + GameFiles.MARK + "\""), "the mark");
    }
}
