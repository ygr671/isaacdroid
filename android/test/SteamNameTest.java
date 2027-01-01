/* IsaacDroid, based on TboiDroid Duo by espi0207, https://github.com/espi0207/tboidroid-duo
 * SPDX-License-Identifier: GPL-3.0-only */
package org.tboi.recomp;

import java.util.Objects;

/** R-16: the player's Steam profile name. */
public final class SteamNameTest {
    private static final String ME = "76561190000000001", OTHER = "76561190000000002";
    private static void is(String a, String b) { if (!Objects.equals(a, b)) throw new AssertionError("<" + a + "> and not <" + b + ">"); }
    private static void news(boolean want, String note, String signedIn, String name) { if (SteamName.news(note, signedIn, ME, name) != want) throw new AssertionError("news: " + note + ", " + signedIn + ", " + name); }
    public static void main(String[] x) {
        is(SteamName.line("Isaac M."), "Isaac M.");
        is(SteamName.line(" a\n\tb\u2028c "), "a b c");
        is(SteamName.line("Исаак ★"), "Исаак ★");
        for (String none : new String[] { null, "", " \r\n" }) is(SteamName.line(none), null);
        // kept, and read again
        is(SteamName.read(SteamName.note(ME, "Élodie ★"), ME), "Élodie ★");
        is(SteamName.read(SteamName.note(OTHER, "Other"), ME), null);
        for (String bad : new String[] { null, "", ME, ME + "\n", ME + "\n ", ME + "\na\nb", "\nIsaac" }) is(SteamName.read(bad, ME), null);
        // written when it is new, and only for the account that is signed in by then
        news(true, null, ME, "Isaac M."); news(true, SteamName.note(ME, "Before"), ME, "Isaac M."); news(true, SteamName.note(OTHER, "Isaac M."), ME, "Isaac M.");
        news(false, SteamName.note(ME, "Isaac M."), ME, "Isaac M."); news(false, null, ME, null);
        news(false, null, null, "Isaac M."); news(false, null, OTHER, "Isaac M.");
        // as the game draws it
        is(SteamName.drawn("Rabscuttle"), "Rabscuttle");
        is(SteamName.drawn("Élodie ★ Ñ"), "Elodie  N");
        is(SteamName.drawn("Исаак"), "");
        is(SteamName.drawn(null), "");
        is(SteamName.drawn("0123456789ABCDEFGH"), "0123456789ABCDEF");
        is(SteamName.drawn("0123456789ABCDE FGH"), "0123456789ABCDE");
        System.out.println("SteamNameTest: ok");
    }
}
