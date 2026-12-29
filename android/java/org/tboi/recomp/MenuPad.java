/* TboiDroid Duo, Copyright (C) 2026 espi0207 <https://github.com/espi0207/tboidroid-duo>
 * SPDX-License-Identifier: GPL-3.0-only
 * Changed for IsaacDroid: no setting of its own, and each pad has its own layout. */
package org.tboi.recomp;

import android.content.Context;
import android.provider.Settings;
import android.util.Log;
import android.view.InputDevice;
import android.view.KeyEvent;

import java.util.ArrayList;
import java.util.List;

/** The pads of this device, for PadButtons: read on opening a screen, in the menu's process and in the game's. */
final class MenuPad {
    private static boolean setting, ownHere;

    /* AYN handhelds (Thor, Odin) in their Nintendo-style ABXY mode (system setting temp_abxy_layout_mode = 1) send A from the
     * right button, B from the bottom, X from the top and Y from the left. Measured on an AYN Thor. */
    static void read(Context c) {
        String v = null;
        try { v = Settings.System.getString(c.getContentResolver(), "temp_abxy_layout_mode"); } catch (RuntimeException ignored) { }
        setting = "1".equals(v);
        ownHere = false;
        List<InputDevice> pads = new ArrayList<>();
        for (int id : InputDevice.getDeviceIds()) {
            InputDevice d = InputDevice.getDevice(id);
            if (d == null || (d.getSources() & InputDevice.SOURCE_GAMEPAD) != InputDevice.SOURCE_GAMEPAD) continue;
            pads.add(d);
            ownHere |= PadButtons.own(d.getName());
        }
        Log.i("IsaacRecomp", "[pad] temp_abxy_layout_mode=" + v);
        for (InputDevice d : pads) Log.i("IsaacRecomp", String.format(java.util.Locale.ROOT, "[pad] %s %04x:%04x, A %s", d.getName(), d.getVendorId(), d.getProductId(), aOnRight(d) ? "on the right" : "at the bottom"));
    }

    private static boolean aOnRight(InputDevice d) { return PadButtons.aOnRight(setting, ownHere, d == null ? 0 : d.getVendorId(), d == null ? null : d.getName()); }
    /** The button as it is marked. */
    private static int letter(KeyEvent e) {
        InputDevice d = e.getDevice();
        return PadButtons.letter(d != null && PadButtons.nintendo(d.getVendorId(), d.getName()), e.getKeyCode(), e.getScanCode());
    }

    /** What a key counts as for the game. */
    static int key(KeyEvent e, boolean playing) {
        int letter = letter(e);
        return playing ? PadButtons.play(aOnRight(e.getDevice()), letter) : letter;
    }
    static int says(KeyEvent e) { return PadButtons.says(letter(e)); }

    /** For the app's own screens: the key that Android would make of it, or null if it is as Android has it already. */
    static KeyEvent turned(KeyEvent e) {
        int code = e.getKeyCode(), k = PadButtons.app(code, letter(e));
        if (k == code) return null;
        return new KeyEvent(e.getDownTime(), e.getEventTime(), e.getAction(), k,
                e.getRepeatCount(), e.getMetaState(), e.getDeviceId(), 0, e.getFlags(), e.getSource());        // no place: it is not a pad's button any more
    }

    private MenuPad() { }
}
