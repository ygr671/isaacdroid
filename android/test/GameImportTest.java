/* IsaacDroid, based on TboiDroid Duo by espi0207, https://github.com/espi0207/tboidroid-duo
 * SPDX-License-Identifier: GPL-3.0-only */
package org.tboi.recomp;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/** Importing the game over what is there, from a folder of the computer in place of the one Android gives. */
public final class GameImportTest {
    static File top;

    static void yes(boolean ok, String what) { if (!ok) throw new AssertionError(what); }
    static void is(Object got, Object want) { if (!want.equals(got)) throw new AssertionError("<" + got + "> and not <" + want + ">"); }
    static File dir(String name) { File d = new File(top, name); GameFiles.deleteAll(d); yes(d.mkdirs(), name); return d; }
    static void put(File d, String name, String text) throws IOException {
        File f = new File(d, name); f.getParentFile().mkdirs(); GameFiles.write(f, text); yes(f.setLastModified(1_000_000_000_000L), name);
    }

    /** A folder of the computer; it says what was opened, and `cut` is the file whose reading stops halfway. */
    static final class Folder implements GameImport.Source {
        final List<String> opened = new ArrayList<>(); String cut = "";

        static GameImport.Doc doc(File f) {
            GameImport.Doc d = new GameImport.Doc();
            d.id = f.getPath(); d.name = f.getName(); d.dir = f.isDirectory(); d.size = d.dir ? 0 : f.length(); d.modified = f.lastModified();
            return d;
        }
        @Override public List<GameImport.Doc> list(String id) {
            File[] in = new File(id).listFiles(); Arrays.sort(in);
            List<GameImport.Doc> out = new ArrayList<>(); for (File f : in) out.add(doc(f)); return out;
        }
        @Override public InputStream open(String id) throws IOException {
            File f = new File(id); opened.add(f.getName());
            if (!f.getName().equals(cut)) return new FileInputStream(f);
            return new InputStream() {
                final InputStream half = new ByteArrayInputStream(GameFiles.read(f).substring(0, 1).getBytes());
                @Override public int read() throws IOException { int c = half.read(); if (c < 0) throw new IOException("cut"); return c; }
                @Override public int read(byte[] b, int off, int n) throws IOException { int k = half.read(b, off, n); if (k < 0) throw new IOException("cut"); return k; }
            };
        }
    }

    /** An import of the folder; what it opened. */
    static List<String> run(File from, File to, String version, String cut) throws IOException {
        Folder s = new Folder(); s.cut = cut;
        GameImport.Doc d = Folder.doc(from);
        GameImport.Done done = new GameImport.Done(to, version);
        try { new GameImport.Copier(s, done, GameImport.treeSize(s, d), (f, percent) -> yes(percent >= 0 && percent <= 100, f + " " + percent)).copy(d, new File(to, "guest")); }
        catch (IOException e) { if (cut.isEmpty()) throw e; return s.opened; }
        yes(cut.isEmpty(), "not cut");
        done.end();
        return s.opened;
    }

    static String all(File d) throws IOException {
        StringBuilder s = new StringBuilder();
        File[] in = d.listFiles();
        if (in != null) for (File f : new TreeSet<>(Arrays.asList(in))) s.append(f.isDirectory() ? f.getName() + "/(" + all(f) + ")" : f.getName() + "=" + GameFiles.read(f)).append(' ');
        return s.toString().trim();
    }

    public static void main(String[] x) throws Exception {
        top = java.nio.file.Files.createTempDirectory("gameimport").toFile();
        try { sameSize(); cutShort(); prepared(); languages(); } finally { GameFiles.deleteAll(top); }
        System.out.println("GameImportTest: ok");
    }

    static File game(String name, String text) throws IOException {
        File d = dir(name);
        for (String f : new String[] { "a", "b", "sub/c", "sub/d" }) put(d, f, text + f.charAt(f.length() - 1));
        return d;
    }
    static final String NEW = "guest/(a=new a b=new b sub/(c=new c d=new d))";

    /** Same size and same date, other contents. */
    static void sameSize() throws Exception {
        File to = dir("to");
        run(game("old", "old "), to, "1", ""); is(all(to), "guest/(a=old a b=old b sub/(c=old c d=old d))");
        run(game("new", "new "), to, "2", ""); is(all(to), NEW);
        run(game("old", "old "), to, "2", ""); run(game("new", "new "), to, "2", ""); is(all(to), NEW);       // the same version, not cut short
    }

    static void cutShort() throws Exception {
        File to = dir("to"), old = game("old", "old "), now = game("new", "new ");
        run(old, to, "1", "");
        is(run(now, to, "2", "c"), Arrays.asList("a", "b", "c"));
        is(GameFiles.read(new File(to, "guest/sub/c")), "old c"); yes(!new File(to, "guest/sub/c.part").exists(), "half a file left");
        // what the first one copied stays; the old files of the same size do not
        is(run(now, to, "2", ""), Arrays.asList("c", "d")); is(all(to), NEW);

        // one that has changed since, on either side, is copied again
        run(now, to, "2", "c"); put(to, "guest/a", "half"); put(now, "b", "NEW b"); yes(new File(now, "b").setLastModified(1_100_000_000_000L), "date");
        is(run(now, to, "2", ""), Arrays.asList("a", "b", "c", "d")); is(GameFiles.read(new File(to, "guest/b")), "NEW b");

        // the list of another version is not gone on with, whichever it is
        run(old, to, "1", "d"); is(run(game("new", "new "), to, "2", ""), Arrays.asList("a", "b", "c", "d")); is(all(to), NEW);

        // killed while writing the list: that file is copied again, and the next line is good
        run(old, to, "1", "c");
        File list = new File(to, ".importing"); String s = GameFiles.read(list); GameFiles.write(list, s.substring(0, s.length() - 1));
        is(run(old, to, "1", "c"), Arrays.asList("b", "c")); is(run(old, to, "1", ""), Arrays.asList("c", "d"));
    }

    static GameImport.End languages(File from, File to, Map<String, String> known) throws IOException {
        Folder s = new Folder();
        return GameImport.languages(s, s.list(from.getPath()), known, to, (f, percent) -> yes(percent >= 0 && percent <= 100, f + " " + percent));
    }

    /** Languages alone: those of the version that is there, and no others. */
    static void languages() throws Exception {
        File good = dir("good"), to = dir("to");
        put(good, "Repentance_FR.a", "new fr"); put(good, "repentance_ru.a", "new ru");
        Map<String, String> known = new HashMap<>();
        known.put("repentance_fr.a", GameImage.sha256("new fr".getBytes())); known.put("repentance_ru.a", GameImage.sha256("new ru".getBytes()));
        put(to, "repentance_fr.a", "mine"); put(to, "graphics.a", "x");
        String before = all(to);
        // the last one is of another version, with the same size: not even the first is copied
        File other = dir("other"); put(other, "repentance_fr.a", "new fr"); put(other, "repentance_ru.a", "old ru");
        is(languages(other, to, known), GameImport.End.OTHER_VERSION); is(all(to), before);
        // one this version does not have
        File odd = dir("odd"); put(odd, "repentance_es.a", "new es");
        is(languages(odd, to, known), GameImport.End.OTHER_VERSION); is(all(to), before);
        is(languages(good, to, known), GameImport.End.COPIED); is(all(to), "graphics.a=x repentance_fr.a=new fr repentance_ru.a=new ru");
    }

    static final int BEFORE = 0x6b0775bf;                // when the program of v1.9.7.20 was made

    /** A folder already prepared, with the program made at that time (GameImageTest makes it: nothing of the game). */
    static File folder(String name, String text, int made) throws IOException {
        File d = dir(name);
        put(d, "guest/resources/packed/afterbirthp.a", text);
        java.nio.file.Files.write(new File(d, "isaac.segs.bin").toPath(), GameImage.segments(GameImageTest.exe(made)));
        return d;
    }

    static GameImport.End prepared(File from, File to, boolean room) throws IOException {
        return GameImport.prepared(new Folder(), Folder.doc(new File(from, "isaac.segs.bin")), Folder.doc(new File(from, "guest")), to, total -> {
            yes(total > new File(from, "isaac.segs.bin").length(), "the size: " + total); return room; }, (f, percent) -> { });
    }

    static void prepared() throws Exception {
        File good = folder("good", "good", GameImage.MADE), other = folder("other", "other", BEFORE), to = folder("to", "mine", GameImage.MADE);
        put(to, "saves/keep", "x");
        String before = all(to);
        is(prepared(other, to, true), GameImport.End.OTHER_VERSION); is(all(to), before);
        java.nio.file.Files.write(new File(other, "isaac.segs.bin").toPath(), new byte[0]);
        is(prepared(other, to, true), GameImport.End.OTHER_VERSION); is(all(to), before);
        is(prepared(good, to, false), GameImport.End.NO_ROOM); is(all(to), before);
        File none = new File(top, "none");
        is(prepared(folder("other", "other", BEFORE), none, true), GameImport.End.OTHER_VERSION); yes(!none.exists(), "a folder for nothing");

        // the right one, over a game of the version before, and with no game there
        to = folder("to", "past", BEFORE); put(to, "saves/keep", "x");
        is(prepared(good, to, true), GameImport.End.COPIED); is(all(new File(to, "guest")), all(new File(good, "guest")));
        yes(GameImage.current(new File(to, "isaac.segs.bin")), "still the version before"); is(GameFiles.read(new File(to, "saves/keep")), "x");
        yes(!new File(to, ".importing").exists(), "the list is still there");
        is(prepared(good, none, true), GameImport.End.COPIED); is(all(none), all(good));
    }
}
