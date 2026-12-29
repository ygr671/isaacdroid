/* TboiDroid Duo, Copyright (C) 2026 espi0207 <https://github.com/espi0207/tboidroid-duo>
 * SPDX-License-Identifier: GPL-3.0-only
 * Changed for IsaacDroid: taken out of Files, with a list of what an import has copied. */
package org.tboi.recomp;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.LongPredicate;

/** Copying the game out of a picked folder. No android.* import: android/test/GameImportTest.java runs it on folders of
 *  the computer; the folders Android gives are read by Files. */
final class GameImport {
    interface Step { void at(String file, int percent); }

    static final class Doc {
        String id, name; long size, modified; boolean dir;       // size and modified: 0 when they are not known
    }

    /** Where it is copied from. */
    interface Source {
        List<Doc> list(String id);
        InputStream open(String id) throws IOException;
    }

    private GameImport() { }

    static Doc child(List<Doc> in, String name) {
        for (Doc d : in) if (d.name.equalsIgnoreCase(name)) return d;
        return null;
    }

    static long treeSize(Source s, Doc d) {
        if (!d.dir) return d.size;
        long n = 0;
        for (Doc x : s.list(d.id)) n += treeSize(s, x);
        return n;
    }

    /**
     * What an import has copied so far, a line for each file, in the game's folder until the import ends. One that was cut
     * short goes on from it. The size alone does not tell a file of this import from one of the game that was there
     * before: an update can change a file and not its size.
     */
    static final class Done {
        private final File list; private final Set<String> lines = new HashSet<>();

        /** `version`: what is being imported. The list of another one is of no use. */
        Done(File dest, String version) throws IOException {
            list = new File(dest, ".importing");
            if (list.isFile()) {
                String[] was = GameFiles.read(list).split("\n");
                if (was[0].equals(version)) { for (String l : was) lines.add(l); return; }
            }
            dest.mkdirs();
            GameFiles.write(list, version);
        }

        private static String line(Doc d, File to) { return d.size + " " + d.modified + " " + to.getPath(); }

        boolean has(Doc d, File to) { return d.size > 0 && to.isFile() && to.length() == d.size && lines.contains(line(d, to)); }

        void add(Doc d, File to) throws IOException {
            if (!lines.add(line(d, to))) return;
            // the end of line goes first: a line cut short does not spoil the next one
            try (OutputStream o = new FileOutputStream(list, true)) { o.write(("\n" + line(d, to)).getBytes(StandardCharsets.UTF_8)); }
        }

        /** The import is over: the next one copies everything again. */
        void end() { list.delete(); }
    }

    static final class Copier {
        final Source from; final Done before; final Step p; final long total; long done;

        /** `before`: null to copy everything. */
        Copier(Source from, Done before, long total, Step p) { this.from = from; this.before = before; this.total = Math.max(1, total); this.p = p; }

        void copy(Doc d, File to) throws IOException {
            if (d.dir) {
                to.mkdirs();
                for (Doc x : from.list(d.id)) copy(x, new File(to, x.name));
                return;
            }
            p.at(d.name, (int) (done * 100 / total));
            if (before == null || !before.has(d, to)) {
                try (InputStream in = from.open(d.id)) {
                    if (in == null) throw new IOException(d.name);
                    GameFiles.copy(in, to);
                }
                if (before != null) before.add(d, to);
            }
            done += d.size;
            p.at(d.name, (int) (done * 100 / total));
        }
    }

    enum End { COPIED, OTHER_VERSION, NO_ROOM }

    /** A folder already prepared, with its isaac.segs.bin and its guest folder. Its version and the room for it (`room`, from
     *  its size) are looked at before anything is written: the game that is there stays as it was if this one is refused. */
    static End prepared(Source s, Doc segs, Doc guest, File dest, LongPredicate room, Step p) throws IOException {
        if (!GameImage.current(start(s, segs))) return End.OTHER_VERSION;
        long total = segs.size + treeSize(s, guest);
        if (!room.test(total)) return End.NO_ROOM;
        Done done = new Done(dest, GameImage.LIBRARY);
        Copier k = new Copier(s, done, total, p);
        k.copy(guest, new File(dest, "guest"));
        k.copy(segs, new File(dest, "isaac.segs.bin"));          // last: with it in place the game counts as there
        done.end();
        return End.COPIED;
    }

    /** Languages alone, for the game that is there: `known` has the SHA-256 of each archive of its version. All of them are
     *  looked at before the first is written. */
    static End languages(Source s, List<Doc> packs, Map<String, String> known, File packed, Step p) throws IOException {
        long total = 0;
        for (Doc d : packs) {
            p.at(d.name, 0);
            try (InputStream in = s.open(d.id)) {
                if (in == null) throw new IOException(d.name);
                if (!GameImage.sha256(in).equals(known.get(d.name.toLowerCase(Locale.ROOT)))) return End.OTHER_VERSION;
            }
            total += d.size;
        }
        Copier k = new Copier(s, null, total, p);
        for (Doc d : packs) k.copy(d, new File(packed, d.name.toLowerCase(Locale.ROOT)));
        return End.COPIED;
    }

    private static byte[] start(Source s, Doc d) throws IOException {
        try (InputStream in = s.open(d.id)) {
            if (in == null) throw new IOException(d.name);
            byte[] b = new byte[GameImage.START];
            int have = 0;
            for (int n; have < b.length && (n = in.read(b, have, b.length - have)) > 0; ) have += n;
            return Arrays.copyOf(b, have);
        }
    }
}
