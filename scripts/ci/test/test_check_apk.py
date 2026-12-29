# IsaacDroid, based on TboiDroid Duo by espi0207, https://github.com/espi0207/tboidroid-duo
# SPDX-License-Identifier: GPL-3.0-only
"""check-apk.py, on APKs made here."""
import pathlib
import subprocess
import sys
import tempfile
import unittest
import zipfile

CHECK = pathlib.Path(__file__).parent.parent / "check-apk.py"
GOOD = ("classes.dex", "AndroidManifest.xml", "resources.arsc", "res/a.xml", "assets/licenses.txt", "META-INF/K.RSA",
        "lib/arm64-v8a/libisaac-1.9.7.22.so", "lib/arm64-v8a/libopenal.so")


class Apk(unittest.TestCase):
    def run_check(self, names, **inside):
        with tempfile.TemporaryDirectory() as t:
            apk, listing = pathlib.Path(t) / "a.apk", pathlib.Path(t) / "list.txt"
            with zipfile.ZipFile(apk, "w") as z:
                for n in names:
                    z.writestr(n, inside.get(n.split(".")[0], b"x"))
            r = subprocess.run([sys.executable, "-I", CHECK, apk, listing], capture_output=True, text=True)
            return r.returncode, r.stderr, listing.read_text()

    def test_good(self):
        code, err, listing = self.run_check(GOOD)
        self.assertEqual(code, 0, err)
        for n in GOOD:
            self.assertIn(n, listing)

    def test_what_may_not_be_there(self):
        for n in ("classes2.dex", "isaac-ng.exe", "lib/x86_64/libisaac-1.9.7.22.so", "lib/arm64-v8a/libisaac.so", "lib/arm64-v8a/libother.so", "assets/save.dat",
                  "assets/isaac-ng.txt", "res/raw/x.SO", "assets/../k.txt", "assets/key.jks", "game/a.txt"):
            with self.subTest(n):
                code, err, _ = self.run_check((*GOOD, n))
                self.assertEqual(code, 1, err)
                self.assertIn(n, err)

    def test_what_must_be_there(self):
        for n in ("classes.dex", "AndroidManifest.xml", "lib/arm64-v8a/libisaac-1.9.7.22.so", "lib/arm64-v8a/libopenal.so"):
            with self.subTest(n):
                code, err, _ = self.run_check([g for g in GOOD if g != n])
                self.assertEqual(code, 1, err)
                self.assertIn(f"{n}: missing", err)

    def test_what_was_taken_out(self):
        for n, why in (("assets/panel/index.html", "R-04"), ("assets/Panel/index.html", "R-04"), ("assets/mods/mods.txt", "R-06")):
            with self.subTest(n):
                code, err, _ = self.run_check((*GOOD, n))
                self.assertEqual(code, 1, err)
                self.assertIn(f"{n}: taken out ({why})", err)
        for x in ("Landroid/app/Presentation;", "android.app.Presentation", "Landroid/hardware/display/DisplayManager;",
                  "android.hardware.display.DisplayManager", "setLaunchDisplayId", "createDisplayContext", "createWindowContext",
                  "https://a.workers.dev", "stun.l.google.com:19302", "Landroid/net/wifi/WifiManager;", "android.net.wifi.WifiManager",
                  "netSetup", "netStatus", "netStun", "netFar", "netPunch",
                  "https://gamebanana.com/apiv11/", "https://codeload.github.com/a/b/zip/c"):
            with self.subTest(x):
                code, err, _ = self.run_check(GOOD, classes=b"dex\n035\0..." + x.encode() + b"\0")
                self.assertEqual(code, 1, err)
                self.assertIn("classes.dex: has ", err)
        for x in ("org.tboi.recomp.PanelBack", "android.permission.REORDER_TASKS", "android.permission.ACCESS_WIFI_STATE",
                  "android.permission.CHANGE_WIFI_MULTICAST_STATE", "android.permission.ACCESS_NETWORK_STATE", "com.example.permission.OTHER"):
            for how in ("utf-8", "utf-16-le"):
                with self.subTest(x, how=how):
                    code, err, _ = self.run_check(GOOD, AndroidManifest=b"\3\0" + x.encode(how) + b"\0\0")
                    self.assertEqual(code, 1, err)
                    self.assertIn("AndroidManifest.xml: has ", err)

    def test_the_only_permissions(self):
        for x in ("android.permission.INTERNET", "android.permission.WAKE_LOCK"):
            for how in ("utf-8", "utf-16-le"):
                with self.subTest(x, how=how):
                    code, err, _ = self.run_check(GOOD, AndroidManifest=b"\3\0" + x.encode(how) + b"\0\0")
                    self.assertEqual(code, 0, err)


if __name__ == "__main__":
    unittest.main()
