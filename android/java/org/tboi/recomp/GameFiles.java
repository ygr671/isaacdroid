/* TboiDroid Duo, Copyright (C) 2026 espi0207 <https://github.com/espi0207/tboidroid-duo>
 * SPDX-License-Identifier: GPL-3.0-only
 * Changed for IsaacDroid: gathered here from BundledMods, DuoPanel, Files and ModZip. */
package org.tboi.recomp;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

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

    /** The file is replaced once all of it is copied: until then, and if that fails, the one that was there stays. */
    static void copy(InputStream in, File to) throws IOException {
        to.getParentFile().mkdirs();
        File part = new File(to.getPath() + ".part");
        try {
            try (FileOutputStream o = new FileOutputStream(part)) {
                byte[] b = new byte[1 << 18];
                for (int n; (n = in.read(b)) > 0; ) o.write(b, 0, n);
                if (to.getName().endsWith(".dat")) o.getFD().sync();     // a save: a power cut must not leave the name without the contents
            }
            if (!part.renameTo(to)) throw new IOException(to.getName());
        } finally { part.delete(); }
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

    static File saves(File root) { return new File(root, OPTIONS).getParentFile(); }
    static File copies(File root) { return new File(root, "isaacduo-copias"); }

    /** With the game closed: a run that it threw away comes back, and a save that a cut left at half is finished (Runs).
     *  Before the game opens, and before anything else is put in a save: what was at half would go over it the next time. */
    static void settle(File root) throws IOException {
        Runs.back(saves(root), copies(root));
        Runs.finish(saves(root), copies(root));
    }

    /** The game is about to open: that, and a copy of each run in progress as it is now, with its progress. Gives back what
     *  went wrong, or "". */
    static String keepRuns(File root) {
        if (root == null) return "";
        try {
            settle(root);
            Runs.keep(saves(root), copies(root));
            return "";
        } catch (IOException e) {
            StringBuilder bad = new StringBuilder(e.toString());
            for (Throwable x : e.getSuppressed()) bad.append('\n').append(x);
            return bad.toString();
        }
    }

    /** In a mod's folder: TboiDroid Duo brought it. This app brings none; the native side still looks for it (android_jni.c). */
    static final String MARK = ".isaacduo-version";
    /** The mods TboiDroid Duo is made to work with: they only show things, the game plays the same with them, so they do
     *  not hold achievements back, whoever put them there (the same names as in android_jni.c). */
    static final String EID = "external item descriptions_836319872", BARS = "enhanced boss bars_2635267643";
    static boolean trusted(File mod) {
        return new File(mod, MARK).exists() || mod.getName().equalsIgnoreCase(EID) || mod.getName().equalsIgnoreCase(BARS);
    }

    static final class Mod { File dir; String name; boolean on, trusted; }

    static List<Mod> mods(File root) {
        List<Mod> out = new ArrayList<>();
        File[] in = new File(root, "mods").listFiles();
        if (in != null) for (File d : in) {
            File meta = new File(d, "metadata.xml");
            if (d.getName().startsWith(".") || !meta.isFile()) continue;
            Mod m = new Mod();
            m.dir = d;
            m.name = d.getName().replaceFirst("_\\d+$", "");
            try {
                java.util.regex.Matcher x = java.util.regex.Pattern.compile("<name>\\s*([^<]+?)\\s*</name>").matcher(read(meta));
                if (x.find()) m.name = x.group(1).replace("&amp;", "&").replace("&apos;", "'").replace("&quot;", "\"");
            } catch (IOException ignored) { }
            // authors put signs in front ("!!~", "'") to choose where the game's list shows them: not part of the name
            String clean = m.name.replaceFirst("^[^\\p{L}\\p{N}\\[(]+", "");
            if (!clean.isEmpty()) m.name = clean;
            m.on = !new File(d, "disable.it").exists();
            m.trusted = trusted(d);
            out.add(m);
        }
        out.sort((a, b) -> a.name.compareToIgnoreCase(b.name));
        return out;
    }

    /** The way the game itself turns a mod off: a disable.it file in its folder. */
    static void turn(Mod m, boolean on) throws IOException {
        File f = new File(m.dir, "disable.it");
        if (on) { if (f.exists() && !f.delete()) throw new IOException(f.getName()); }
        else write(f, "");
        m.on = on;
    }

    /** Folder and all. First out of the way in one move, so that a mod is never left by halves. */
    static boolean remove(File root, Mod m) {
        File mods = new File(root, "mods"), gone = new File(root, ".mod-gone");
        deleteAll(gone);
        if (!mods.equals(m.dir.getParentFile()) || !m.dir.renameTo(gone)) return false;
        deleteAll(gone);
        return true;
    }

    private static final java.util.regex.Pattern
        GIVES_UP = java.util.regex.Pattern.compile("\\bif\\s*\\(?\\s*(?:not\\s+(?:_G\\.)?REPENTOGON|(?:_G\\.)?REPENTOGON\\s*==\\s*nil)\\s*\\)?\\s*then\\b(?:(?!\\bend\\b)[\\s\\S]){0,600}?\\breturn\\b"),
        ASKS = java.util.regex.Pattern.compile("(?i)\\b(?:requires?|needs?|required:?)\\W{1,12}(?:the\\W+)?(?:\\w+\\W+)?repentogon");

    /** Whether the mod in `d` is for REPENTOGON, which adds itself to the Windows program: without it such a mod stops at its
     *  first lines and says nothing, so the menu has to. */
    static boolean needsMore(File d) {
        if (trusted(d)) return false;                   // it works without; External Item Descriptions only says that some details need it
        return GIVES_UP.matcher(start(new File(d, "main.lua"))).find() || ASKS.matcher(start(new File(d, "metadata.xml"))).find();
    }

    private static String start(File f) {
        byte[] b = new byte[1 << 17];
        int n = 0;
        try (InputStream i = new java.io.FileInputStream(f)) { for (int k; n < b.length && (k = i.read(b, n, b.length - n)) > 0; ) n += k; } catch (IOException e) { return ""; }
        return new String(b, 0, n, java.nio.charset.StandardCharsets.ISO_8859_1).replaceAll("--\\[\\[[\\s\\S]*?\\]\\]", " ").replaceAll("--[^\n]*", " ");
    }
}
