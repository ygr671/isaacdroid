/* TboiDroid Duo, Copyright (C) 2026 espi0207 <https://github.com/espi0207/tboidroid-duo>
 * SPDX-License-Identifier: GPL-3.0-only
 * Changed for IsaacDroid: there is no going back to an earlier run by hand. */
package org.tboi.recomp;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** Runs that the game threw away because it could not read them. */
final class RunsTest {
    static int bad, done;
    static void is(String what, Object got, Object want) { done++; if (!got.equals(want)) { bad++; System.out.println("BAD  " + what + ": " + got + ", not " + want); } }

    static File root, saves, copies;
    static void set(String thrown, String here, String copy) throws IOException {
        root = Files.createTempDirectory("runs").toFile(); saves = new File(root, "saves"); copies = new File(root, "copies"); saves.mkdirs(); copies.mkdirs();
        if (thrown != null) write(new File(copies, Runs.THROWN), thrown);
        if (here != null) write(new File(saves, "gamestate1.dat"), here);
        if (copy != null) write(new File(copies, "gamestate1.dat"), copy);
    }
    static void write(File f, String s) throws IOException { Files.write(f.toPath(), s.getBytes(StandardCharsets.ISO_8859_1)); }
    static String run(int n) throws IOException { File f = new File(saves, "gamestate" + n + ".dat"); return f.exists() ? new String(Files.readAllBytes(f.toPath()), StandardCharsets.ISO_8859_1) : "none"; }

    static void progress(String s) throws IOException { write(new File(saves, "persistentgamedata1.dat"), s); }
    static String progress() throws IOException { return new String(Files.readAllBytes(new File(saves, "persistentgamedata1.dat").toPath()), StandardCharsets.ISO_8859_1); }
    static void change(String s) throws IOException { Runs.change(saves, copies, 1, s.getBytes(StandardCharsets.ISO_8859_1)); }
    static String copy(String what) throws IOException { File f = new File(copies, "gamestate1" + what + ".dat"); return f.exists() ? new String(Files.readAllBytes(f.toPath()), StandardCharsets.ISO_8859_1) : "none"; }

    static final class Cut extends Error { }

    public static void main(String[] a) throws Exception {
        set("1", null, "the PC's"); is("thrown away: how many come back", Runs.back(saves, copies), 1); is("  it is there again", run(1), "the PC's");
        new File(saves, "gamestate1.dat").delete(); is("  once only: not over what is imported later", Runs.back(saves, copies), 0); is("  really", run(1), "none");
        write(new File(copies, Runs.THROWN), "11"); is("  but yes if the game does it again", Runs.back(saves, copies), 1);
        set(null, null, "ended"); is("one that ended does not", Runs.back(saves, copies), 0); is("  really", run(1), "none");
        set("1", "a new one", "the PC's"); is("nor over another that was begun", Runs.back(saves, copies), 0); is("  really", run(1), "a new one");
        set("2", null, "of save 1"); write(new File(copies, "gamestate2.dat"), "of save 2"); Runs.back(saves, copies); is("of another save: that one", run(2), "of save 2"); is("  and only that one", run(1), "none");
        set("13", null, "one"); write(new File(copies, "gamestate3.dat"), "three"); is("two of them", Runs.back(saves, copies), 2); is("  really", run(1) + run(3), "onethree");
        set("1", null, null); is("without a copy", Runs.back(saves, copies), 0); is("  nothing is made up", run(1), "none");
        set("9x\n\u00ff", null, "x"); is("something else in the note", Runs.back(saves, copies), 0);
        is("no folder at all", Runs.back(new File(root, "no"), new File(root, "no")), 0);

        final String A = "ISAACNG_GSR0171\0A", B = "ISAACNG_GSR0171\0B", CUT = "ISAACNG_GSR0171\0";
        set(null, A, null); Runs.keep(saves, copies); is("on opening: the copy; the second one only comes from the game", copy("") + copy(".ultima"), A + "none");
        set(null, B, A); write(new File(copies, "gamestate1.ultima.dat"), B); Runs.keep(saves, copies); is("opened again, with what the game saved", copy("") + copy(".ultima"), B + B);
        for (int n = 1; n <= 3; n++) {
            set(null, null, null); File f = new File(saves, "gamestate" + n + ".dat"), u = new File(copies, "gamestate" + n + ".ultima.dat"); write(f, CUT); write(u, A);
            Runs.keep(saves, copies); is("damaged, save " + n + ": the second one stays", new String(Files.readAllBytes(u.toPath()), StandardCharsets.ISO_8859_1), A);
            f.delete(); write(new File(copies, Runs.THROWN), "" + (n + 3) + (n + 6)); is("  the game threw it away: it comes back", Runs.back(saves, copies), 1); is("  the good one", run(n), A); is("  and the others untouched", run(n % 3 + 1), "none");
            Runs.keep(saves, copies); f.delete(); write(new File(copies, Runs.THROWN), "" + (n + 6) + (n + 3)); is("  thrown away again: it does not go round for ever", Runs.back(saves, copies), 0); is("  lost, which is not ended", run(n), "");
            Runs.keep(saves, copies); f.delete(); write(new File(copies, Runs.THROWN), "" + (n + 3) + (n + 6)); Runs.back(saves, copies); is("  nor the next time", run(n), "");
        }
        for (String d : new String[] { "", "\0\0\0\0\0\0\0\0\0\0\0\0\0\0\0\0\0\0" }) {
            set(null, d, A); write(new File(copies, "gamestate1.ultima.dat"), B); Runs.keep(saves, copies); is("empty or all zeros: put right before the game opens", run(1), B);
            set(null, d, A); Runs.keep(saves, copies); is("  without a second one it is left as it is", run(1), d); is("  and not over the copy", copy(""), A);
        }
        set("47", null, CUT); write(new File(copies, "gamestate1.ultima.dat"), A); Runs.back(saves, copies); is("the second one, back in its place: it may be damaged too, not to be sent until the game takes it", run(1) + Runs.sure(copies, "gamestate1.dat", A.getBytes(StandardCharsets.ISO_8859_1)), A + false);
        set(null, null, null); write(new File(copies, "persistentgamedata1.ultima.dat"), "p"); is("progress as the game wrote it", Runs.sure(copies, "persistentgamedata1.dat", "p".getBytes()), true); is("  or not", Runs.sure(copies, "persistentgamedata1.dat", "q".getBytes()), false); is("  or nobody knows", Runs.sure(copies, "persistentgamedata2.dat", "p".getBytes()), false);
        File e = new File(copies, "e.dat"); write(e, "ISAACNG_GSR"); is("a run in progress", Runs.inProgress(e), true); write(e, ""); is("  a lost one is not", Runs.inProgress(e), false); is("  nor none", Runs.inProgress(new File(copies, "none.dat")), false); Files.delete(e.toPath());
        // ended is ended
        set("7", null, A); write(new File(copies, "gamestate1.ultima.dat"), A); is("opened and ended", Runs.back(saves, copies), 0); is("  really", run(1) + copy(".ultima"), "nonenone"); is("  the copy made on opening stays", copy(""), A);
        set("47a", null, A); write(new File(copies, "gamestate1.ultima.dat"), B); is("one thrown away, and then another begun, saved and ended", Runs.back(saves, copies), 0); is("  really", run(1) + copy(".ultima"), "nonenone");
        set(null, null, A); write(new File(copies, "gamestate1.ultima.dat"), A); Runs.keep(saves, copies); write(new File(saves, "gamestate1.dat"), ""); Runs.keep(saves, copies); is("ended without a word, and the next one is left empty", run(1), "");
        set("47", B, CUT); write(new File(copies, "gamestate1.ultima.dat"), B); is("another begun: that one stays", Runs.back(saves, copies), 0); is("  really", run(1), B);
        set("17", null, A); is("one that it did not understand and deleted comes back", Runs.back(saves, copies), 1); is("  really", run(1), A);
        set(null, A, null); write(new File(copies, "gamestate1.ultima.dat"), B); Runs.changed(copies, 1); Runs.keep(saves, copies); is("one brought from outside: no second one until the game saves", copy(".ultima"), "none");

        // other progress is put there: the run is set aside with its own, and comes back with it, once
        set(null, B, A); progress("pB"); Runs.keep(saves, copies); is("the copy of a run is not joined to another's progress", copy("") + copy(".progreso"), B + "pB");
        change("pA"); is("other progress: the run is set aside", run(1) + progress(), "nonepA"); is("  with its own", copy(".antes") + copy(".antes.progreso"), B + "pB");
        Runs.keep(saves, copies); change("pC"); is("  another one yet: it still waits", run(1) + progress() + copy(".antes"), "nonepC" + B);
        change("pB"); is("  its own comes back: both", run(1) + progress(), B + "pB"); is("  no mark", new File(saves, "par1").exists(), false); is("  not to be sent until the game saves it", copy(".ultima"), "none");
        is("  and it does not wait any more", copy(".antes") + copy(".antes.progreso"), "nonenone"); new File(saves, "gamestate1.dat").delete(); change("pA"); change("pB"); is("  so that once it ends it is over", run(1), "none");
        set(null, B, null); progress("pB"); Runs.keep(saves, copies); change("pA"); write(new File(saves, "gamestate1.dat"), A); write(new File(copies, "gamestate1.ultima.dat"), A); Runs.keep(saves, copies);
        change("pB"); is("another begun meanwhile: each with its own", run(1) + progress() + copy(".antes") + copy(".antes.progreso"), B + "pB" + A + "pA");
        Runs.keep(saves, copies); change("pA"); is("  and the other way", run(1) + progress() + copy(".antes") + copy(".antes.progreso"), A + "pA" + B + "pB");
        set(null, B, null); progress("pB"); Runs.keep(saves, copies); Runs.setAside(saves, copies, 1); progress("pc"); write(new File(saves, "gamestate1.dat"), A); Runs.changed(copies, 1); is("a run of the PC and its progress, in either order: nothing more is set aside", Runs.setAside(saves, copies, 1), false); is("  it stays", run(1), A); is("  and the one of before is still kept", copy(".antes") + copy(".antes.progreso"), B + "pB");
        change("pB"); is("  nor does that one take its place", run(1) + progress(), A + "pB");
        set(null, A, null); write(new File(saves, "gamestate1.dat.tmp"), B); Runs.finish(saves, copies); is("what was left at half without a mark goes", new File(saves, "gamestate1.dat.tmp").exists(), false); is("  and the run stays", run(1), A);

        set(null, B, null); progress("pB"); Runs.keep(saves, copies); change("pB"); is("the progress that is there already: its run stays", run(1) + progress() + copy(".antes"), B + "pB" + "none");

        // cut at each step of that: no run is lost, and none is with the progress of another
        int most = 0;
        for (int how = 0; how < 5; how++) for (int again = -1; again < 8; again++) for (int k = 0; ; k++) {      // again: and where what finishes it is cut too
            boolean aside = how == 0 || how == 2, there = how != 2;                     // 0: each takes the other's place; 1: one goes aside; 2: one comes back; 3: a run is imported; 4: one goes aside, over an older one
            set(null, there ? B : null, null); progress("pB"); Runs.keep(saves, copies);
            if (aside || how == 4) { write(new File(copies, "gamestate1.antes.dat"), A); write(new File(copies, "gamestate1.antes.progreso.dat"), "pA"); }
            final int[] left = { k };
            Runs.step = () -> { if (left[0]-- == 0) throw new Cut(); };
            boolean cut = false;
            try { if (how == 3) Runs.setAside(saves, copies, 1); else change(how == 1 || how == 4 ? "pC" : "pA"); } catch (Cut c) { cut = true; }
            left[0] = again;
            if (cut && again >= 0) try { Runs.finish(saves, copies); } catch (Cut c) { }
            Runs.step = () -> { };
            Runs.finish(saves, copies);
            String w = "cut " + how + "." + k + "." + again + ": ", now = run(1) + progress(), set = copy(".antes") + copy(".antes.progreso");
            if (there) is(w + "the one that was there", now.equals(B + "pB") || set.equals(B + "pB"), true);
            if (aside) is(w + "the one set aside", now.equals(A + "pA") || set.equals(A + "pA"), true);
            is(w + "each with its own", now.equals(B + "pB") || now.equals(A + "pA") || now.equals("nonepC") || !there && now.equals("nonepB"), true);
            is(w + "and aside too", (set.startsWith(A) || set.startsWith(B)) && !set.endsWith("none") && !set.equals(A + "pA") && !set.equals(B + "pB"), false);
            is(w + "nothing left at half", new File(saves, "par1").exists() || new File(saves, "gamestate1.dat.tmp").exists() || !copy(".otra").equals("none"), false);
            is(w + "not in both places", run(1).equals(copy(".antes")) && !run(1).equals("none"), false);
            if (run(1).equals(A)) {                                                     // it ends, and its progress is put back
                new File(saves, "gamestate1.dat").delete(); progress("pA, later"); change("pA"); is(w + "once ended it is over", run(1).equals(A), false);
            }
            if (!cut) { most = Math.max(most, k); break; }
        }
        is("steps to cut at", most > 8, true);

        // Steam's takes the place of this one: the run of other progress is aside, and what Steam says of the run of this same progress counts
        set(null, A, null); progress("p1"); write(new File(copies, "gamestate1.ultima.dat"), A); Runs.replacing(saves, copies, "persistentgamedata1.dat");
        is("Steam's progress comes: the run is set aside with its own", copy(".antes") + copy(".antes.progreso"), A + "p1"); is("  and it is there until Steam's comes", run(1), A);
        progress("p2"); Runs.replacing(saves, copies, "gamestate1.dat"); is("  its run too: the one aside stays", copy(".antes"), A);
        new File(saves, "gamestate1.dat").delete(); Runs.changed(copies, 1); Runs.finish(saves, copies); is("  no run in Steam: none comes back", run(1), "none");
        progress("p1"); Runs.finish(saves, copies); is("  with its progress again, it does", run(1), A);
        set(null, A + "x", null); progress("p1"); write(new File(copies, "gamestate1.antes.dat"), A); write(new File(copies, "gamestate1.antes.progreso.dat"), "p1");
        Runs.replacing(saves, copies, "gamestate1.dat"); new File(saves, "gamestate1.dat").delete(); Runs.finish(saves, copies); is("it ended in Steam: none comes back from aside", run(1) + copy(".antes"), "nonenone");
        Runs.replacing(saves, copies, "gamestate1.dat"); Runs.replacing(saves, copies, "persistentgamedata1.dat"); is("nothing there: nothing to set aside", copy(".antes"), "none");

        // cut short, but it begins well: put right with the second copy before anything else sees it (Steam, the game)
        final String LONG = A + "0123456789", ZEROS = A + "01234\0\0\0\0\0", OTHER = A + "01x3456789";
        File u1 = new File(copies, "gamestate1.ultima.dat");
        for (String d : new String[] { A, A + "012345678", ZEROS }) {
            set(null, d, null); u1 = new File(copies, "gamestate1.ultima.dat"); write(u1, LONG); is("cut: not to be sent as it is", Runs.sure(copies, "gamestate1.dat", d.getBytes(StandardCharsets.ISO_8859_1)), false);
            Runs.finish(saves, copies); is("  put right", run(1), LONG); is("  not to be sent until the game takes it and saves it", Runs.sure(copies, "gamestate1.dat", LONG.getBytes(StandardCharsets.ISO_8859_1)), false);
            write(new File(copies, "gamestate1.ultima.dat"), LONG); is("  then yes", Runs.sure(copies, "gamestate1.dat", LONG.getBytes(StandardCharsets.ISO_8859_1)), true);
            set(null, LONG, null); u1 = new File(copies, "gamestate1.ultima.dat"); write(u1, d); Runs.finish(saves, copies); is("the second one cut: the first stays", run(1), LONG); is("  and that copy goes", copy(".ultima"), "none");
        }
        set(null, OTHER, null); write(new File(copies, "gamestate1.ultima.dat"), LONG); Runs.finish(saves, copies); is("different in the middle: the game will say which", run(1) + copy(".ultima"), OTHER + LONG); is("  not to be sent meanwhile", Runs.sure(copies, "gamestate1.dat", OTHER.getBytes(StandardCharsets.ISO_8859_1)), false);
        set(null, LONG, null); Runs.finish(saves, copies); Runs.keep(saves, copies); is("without a second one, as after an update: not sure, and opening the game does not make it so", Runs.sure(copies, "gamestate1.dat", LONG.getBytes(StandardCharsets.ISO_8859_1)), false); progress("p"); is("  but it can be set aside", Runs.copyAside(saves, copies, 1), true); is("  without going", run(1) + copy(".antes") + copy(".antes.progreso"), LONG + LONG + "p");
        set(null, A, null); write(new File(saves, "gamestate1.dat.tmp"), LONG); write(new File(copies, "gamestate1.ultima.dat"), LONG); Runs.finish(saves, copies);
        is("closed before the progress came: the run of before, that goes with the progress there is", run(1) + copy(".ultima"), A + "none");
        set(null, null, null); write(new File(copies, "gamestate1.ultima.dat"), LONG); Runs.finish(saves, copies); is("no run there: none is made up", run(1), "none");

        // where a cut left the two files (duo_saves_test.c): never one of a save and one of another
        File[] cuts = a.length > 0 ? new File(a[0]).listFiles() : new File[0];
        java.util.Set<String> seen = new java.util.TreeSet<>();
        for (File c : cuts) {
            Runs.finish(c, new File(c, "copies"));
            String r = new String(Files.readAllBytes(new File(c, "gamestate2.dat").toPath()), StandardCharsets.ISO_8859_1), p = new String(Files.readAllBytes(new File(c, "persistentgamedata2.dat").toPath()), StandardCharsets.ISO_8859_1);
            is("cut " + c.getName() + ": run and progress of the same save", r.substring(r.length() - 1), p.substring(p.length() - 1)); is("  whole", r.length() + p.length(), 90000 + 4000); is("  and no mark", new File(c, "par2").exists(), false); seen.add(r.substring(r.length() - 1));
        }
        if (a.length > 0) is("cuts: before and after", seen.toString(), "[1, 2]");
        System.out.println((bad == 0 ? "good" : bad + " BAD in") + "  RunsTest, " + done + " checks"); if (bad > 0) System.exit(1);
    }
}
