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
}
