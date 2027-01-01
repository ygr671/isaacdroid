/* IsaacDroid, based on TboiDroid Duo by espi0207, https://github.com/espi0207/tboidroid-duo
 * SPDX-License-Identifier: GPL-3.0-only */
package org.tboi.recomp;

/** The player's Steam profile name (R-16), as it is kept and as the game draws it. No android.* import: android/test/SteamNameTest.java runs it. */
final class SteamName {
    /** What fits over a player's head. */
    static final int LENGTH = 16;
    private SteamName() { }

    /** On one line, or null if there is nothing left. */
    static String line(String name) {
        String t = name == null ? "" : name.replaceAll("[\\p{Cntrl}\\u0085\\u2028\\u2029]+", " ").trim();
        return t.isEmpty() ? null : t;
    }

    /** What is written of it: the account it is of, and the name. */
    static String note(String account, String name) { return account + "\n" + name; }
    /** The name in that, or null: it is another account's, or it is not one. */
    static String read(String note, String account) {
        String[] l = note == null ? new String[0] : note.split("\n", -1);
        return l.length == 2 && l[0].equals(account) ? line(l[1]) : null;
    }

    /** Whether a name that Steam has just said is to be written: it is of the account that is signed in now, and it is not there yet. The game's
     *  connection lasts a little longer than the game, and the player may have signed out, or in with another account, meanwhile. */
    static boolean news(String note, String signedIn, String account, String name) {
        return account.equals(signedIn) && name != null && !name.equals(read(note, account));
    }

    /** With the letters the game can draw; "" if it has none. */
    static String drawn(String name) {
        String t = name == null ? "" : Typed.chat(name);
        return t.length() > LENGTH ? t.substring(0, LENGTH).trim() : t;
    }
}
