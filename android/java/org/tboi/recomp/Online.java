/* IsaacDroid, based on TboiDroid Duo by espi0207, https://github.com/espi0207/tboidroid-duo
 * SPDX-License-Identifier: GPL-3.0-only */
package org.tboi.recomp;

import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.Collections;
import java.util.Enumeration;

/** Whether it is worth asking Steam: without a network, nobody waits before playing. Android's own way of knowing takes one more
 *  permission (R-05). Being wrong costs little: Steam does not answer, and that is told. android/test/OnlineTest.java tries it. */
final class Online {
    private Online() { }

    static boolean now() {
        try {
            Enumeration<NetworkInterface> all = NetworkInterface.getNetworkInterfaces();
            if (all != null) for (NetworkInterface n : Collections.list(all)) if (out(n.isUp(), Collections.list(n.getInetAddresses()))) return true;
            return false;
        } catch (SocketException | RuntimeException e) { return true; }         // it cannot be known: Steam will say
    }

    /** One that is up, with an address that goes further than this device and its cable. */
    static boolean out(boolean up, Iterable<InetAddress> addresses) {
        if (up) for (InetAddress a : addresses) if (!a.isLoopbackAddress() && !a.isLinkLocalAddress() && !a.isAnyLocalAddress() && !a.isMulticastAddress()) return true;
        return false;
    }
}
