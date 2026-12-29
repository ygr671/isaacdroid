/* TboiDroid Duo, Copyright (C) 2026 espi0207 <https://github.com/espi0207/tboidroid-duo>
 * SPDX-License-Identifier: GPL-3.0-only
 * Changed for IsaacDroid: only the buttons, with no setting, and Nintendo's pads are known as such. */
package org.tboi.recomp;

/**
 * Which button of a pad says yes in the menus, of the app and of the game, and which one goes back: as the letters say, A accepts
 * and B goes back, wherever the pad has them. To shoot only the place counts.
 * No android.* import: android/test/PadButtonsTest.java runs it.
 */
final class PadButtons {
    private static final int A = 96, B = 97, X = 99, Y = 100, START = 108;      // KeyEvent.KEYCODE_BUTTON_*
    private static final int BACK = 4, CENTER = 23;                             // KeyEvent.KEYCODE_BACK, KEYCODE_DPAD_CENTER

    /** In the app's own screens: the key that Android has to be given for this one, or `code` if what Android makes of it is
     *  right already. code: as Android has the button; letter: as it is marked. */
    static int app(int code, int letter) { return letter == code ? code : letter == A ? CENTER : letter == B ? BACK : code; }

    /** 1: yes. -1: back. 0: neither. */
    static int says(int letter) { return letter == A || letter == START ? 1 : letter == B ? -1 : 0; }

    /** Playing: the button that an Xbox pad has in that place, which is what the game goes by. aOnRight: the pad has its A on the right, as Nintendo's, and not at the bottom. */
    static int play(boolean aOnRight, int code) { return !aOnRight ? code : code == A ? B : code == B ? A : code == X ? Y : code == Y ? X : code; }

    /** The pad that AYN's consoles have in them. Any other plugged into one goes by the same maker and model there: the name is all there is to tell them. */
    static boolean own(String name) { return name != null && (name.startsWith("Odin") || name.startsWith("AYN")); }

    private static final int NINTENDO = 0x057e;                                 // its number as a maker, by USB and by Bluetooth

    /** One of Nintendo's own. By the name too: plugged into an AYN console it may go by that one's maker. */
    static boolean nintendo(int maker, String name) {
        return maker == NINTENDO || name != null && (name.startsWith("Nintendo") || name.startsWith("Joy-Con") || name.equals("Pro Controller"));
    }

    /**
     * Whether a pad has its A on the right, as Nintendo's do; Xbox's have it at the bottom, and so has Android those with no
     * letters, as PlayStation's. The setting of AYN's consoles is of their own pad only, unless that one is not known.
     */
    static boolean aOnRight(boolean setting, boolean ownHere, int maker, String name) {
        return own(name) ? setting : nintendo(maker, name) || setting && !ownHere;
    }

    /**
     * The letter a button is marked with. Android's own table for a pad says it, but not all of Nintendo's have one: without it
     * the button at the bottom, their B, comes as A. The place (scan, Linux's BTN_SOUTH, EAST, NORTH and WEST) is always right.
     */
    static int letter(boolean nintendo, int code, int scan) {
        if (nintendo) switch (scan) {
            case 0x130: return B;
            case 0x131: return A;
            case 0x133: return X;
            case 0x134: return Y;
        }
        return code;
    }

    private PadButtons() { }
}
