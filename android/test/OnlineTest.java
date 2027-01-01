/* IsaacDroid, based on TboiDroid Duo by espi0207, https://github.com/espi0207/tboidroid-duo
 * SPDX-License-Identifier: GPL-3.0-only */
package org.tboi.recomp;

import java.net.InetAddress;
import java.util.ArrayList;
import java.util.List;

public final class OnlineTest {
    static void is(boolean want, boolean up, String... addresses) throws Exception {
        List<InetAddress> l = new ArrayList<>();
        for (String a : addresses) l.add(InetAddress.getByName(a));           // numbers only: nothing is asked of the network
        if (Online.out(up, l) != want) throw new AssertionError(up + " " + l + ": not " + want);
    }
    public static void main(String[] x) throws Exception {
        is(true, true, "192.168.1.20"); is(true, true, "fe80::1", "2a01:e0a::5"); is(true, true, "10.0.0.2");
        is(false, true); is(false, true, "127.0.0.1", "::1"); is(false, true, "fe80::1"); is(false, true, "169.254.3.4"); is(false, true, "0.0.0.0", "224.0.0.1");
        is(false, false, "192.168.1.20");
        Online.now();
        System.out.println("OnlineTest: ok");
    }
}
