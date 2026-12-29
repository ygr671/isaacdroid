/* TboiDroid Duo, Copyright (C) 2026 espi0207 <https://github.com/espi0207/tboidroid-duo>
 * SPDX-License-Identifier: GPL-3.0-only
 * Changed for IsaacDroid: without the keyboard, which is not in its PadButtons. */
package org.tboi.recomp;

import java.util.Arrays;

final class PadButtonsTest {
    static int bad;
    static final int A = 96, B = 97, X = 99, Y = 100, START = 108, L1 = 102;                    // Android's
    static void is(String what, Object got, Object want) { if (!got.equals(want)) { bad++; System.out.println("BAD  " + what + ": " + got + ", not " + want); } }
    public static void main(String[] a) {
        is("A accepts", PadButtons.says(A), 1); is("start accepts", PadButtons.says(START), 1); is("B goes back", PadButtons.says(B), -1);
        for (int other : new int[] { X, Y, L1, 4, 66 }) is("another says nothing", PadButtons.says(other), 0);
        // to shoot, only the place counts: Isaac's are Xbox's, A down, B right, X left, Y up
        is("shoot right", PadButtons.play(true, A), B); is("shoot down", PadButtons.play(true, B), A); is("shoot up", PadButtons.play(true, X), Y); is("shoot left", PadButtons.play(true, Y), X);
        for (int k : new int[] { A, B, X, Y, START }) is("shoot, Xbox", PadButtons.play(false, k), k);
        is("start, playing", PadButtons.play(true, START), START);
        // which pad is which: maker, name, whether AYN's setting is on, whether the console's own pad is known; and whether its A is on the right
        Object[][] pads = {
            { 0x2020, "Odin Controller", true, true, true }, { 0x2020, "Odin Controller", false, true, false }, { 0x2020, "AYN Thor Controller", true, true, true },
            { 0x057e, "Nintendo Switch Pro Controller", false, false, true }, { 0x057e, "Pro Controller", false, true, true }, { 0x057e, null, false, true, true },
            { 0x2020, "Pro Controller", false, true, true }, { 0x2020, "Nintendo Switch Pro Controller", true, true, true }, { 0x2020, "Joy-Con (R)", false, true, true },
            { 0x045e, "Xbox Wireless Controller", true, true, false }, { 0x045e, "Xbox Wireless Controller", false, false, false }, { 0x2020, "Microsoft X-Box 360 pad", true, true, false },
            { 0x054c, "Wireless Controller", true, true, false }, { 0x054c, "DualSense Wireless Controller", false, false, false }, { 0x2dc8, "8BitDo Pro Controller 2", false, true, false },
            { 0x1234, "Some pad", true, false, true }, { 0, null, true, true, false }, { 0, null, false, false, false } };
        for (Object[] p : pads) is(Arrays.toString(p), PadButtons.aOnRight((boolean) p[2], (boolean) p[3], (int) p[0], (String) p[1]), p[4]);
        is("own", PadButtons.own("Xbox Wireless Controller"), false); is("no name, not own", PadButtons.own(null), false);
        // Nintendo's, by place: B at the bottom, A on the right, X on top, Y on the left; as Android has a table for the pad (a Pro Controller) or not
        int[][] places = { { 0x130, B, A }, { 0x131, A, B }, { 0x133, X, X }, { 0x134, Y, Y } };
        int[] shoots = { A, B, Y, X };                                                      // the Xbox button in that place: down, right, up, left
        for (int i = 0; i < 4; i++) for (int sent = 1; sent <= 2; sent++) {
            int scan = places[i][0], code = places[i][sent], letter = PadButtons.letter(true, code, scan); String what = "Nintendo's " + Integer.toHexString(scan) + " sent as " + code;
            is(what, letter, places[i][1]); is(what + ", shoots", PadButtons.play(true, letter), shoots[i]);
        }
        is("Nintendo's without a place", PadButtons.letter(true, A, 0), A); is("Nintendo's start", PadButtons.letter(true, START, 0x13b), START);
        for (int[] p : places) is("not Nintendo's: as Android has it", PadButtons.letter(false, p[2], p[0]), p[2]);
        // the app's own screens: what Android has already as it should be stays its own
        for (int k : new int[] { 4, 61, 66, 19, 20, 21, 22, 23, A, B, X, Y, START }) is("Android's own", PadButtons.app(k, k), k);
        // a pad with no table: Android has its letters the wrong way round
        is("no table: the right one accepts", PadButtons.app(B, A), 23); is("no table: the bottom one goes back", PadButtons.app(A, B), 4);
        for (int[] p : places) for (int sent = 1; sent <= 2; sent++) {
            int k = PadButtons.app(p[sent], PadButtons.letter(true, p[sent], p[0]));
            is("Nintendo's " + Integer.toHexString(p[0]) + " sent as " + p[sent] + ", in the app", k == 23 ? A : k == 4 ? B : k, p[1]);
        }
        System.out.println((bad == 0 ? "good" : "BAD") + "  pad buttons"); if (bad > 0) System.exit(1);
    }
}
