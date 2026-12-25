# IsaacDroid, based on TboiDroid Duo by espi0207, https://github.com/espi0207/tboidroid-duo
# SPDX-License-Identifier: GPL-3.0-only
"""check-jni.py, on a small library and a small app made here (needs gcc and readelf)."""
import pathlib
import subprocess
import sys
import tempfile
import unittest

CHECK = pathlib.Path(__file__).parent.parent / "check-jni.py"
BRIDGE = """package org.tboi.recomp;
final class Bridge {
    /** a comment that says native void ghost(); */
    static native int start(String a,
                            int b);
    private static native byte[] with_line();
    static final String S = "// not a comment: native ";
}
"""
TLS = """package org.tboi.recomp;
public final class Tls {
    public static synchronized int open(String host, int port) { return 0; }
    public static synchronized int read(int h, byte[] b) { return 0; }
}
"""
C = """#define TLS "org/tboi/recomp/Tls"
/* FindClass(env, "org/tboi/recomp/Ghost") */
void f(void) { c = (*env)->FindClass(env, TLS);
  o = (*env)->GetStaticMethodID(env, c, "open", "(Ljava/lang/String;I)I");
  r = (*env)->GetStaticMethodID(env, c, "read", "(I[B)I"); s = (*env)->FindClass(env, "java/lang/String"); }
"""
LIB = """const char *n = "org/tboi/recomp/Tls";
void Java_org_tboi_recomp_Bridge_start(void) {} void Java_org_tboi_recomp_Bridge_with_1line(void) {}
void Java_org_tboi_recomp_Bridge_removed(void) {}
"""


class Jni(unittest.TestCase):
    def run_check(self, bridge=BRIDGE, tls=TLS, c=C, lib=LIB):
        with tempfile.TemporaryDirectory() as t:
            d = pathlib.Path(t)
            java = d / "android/java/org/tboi/recomp"
            java.mkdir(parents=True)
            (java / "Bridge.java").write_text(bridge)
            if tls:
                (java / "Tls.java").write_text(tls)
            (d / "android/tls.c").write_text(c)
            (d / "lib.c").write_text(lib)
            subprocess.run(["gcc", "-shared", "-fPIC", "-o", d / "lib.so", d / "lib.c"], check=True)
            r = subprocess.run([sys.executable, "-I", CHECK, d / "lib.so", d], capture_output=True, text=True)
            return r.returncode, r.stderr

    def fails(self, what, **k):
        code, err = self.run_check(**k)
        self.assertEqual(code, 1, err)
        self.assertIn(what, err)

    def test_good(self):
        code, err = self.run_check()
        self.assertEqual(code, 0, err)
        self.assertIn("2 native methods", err)
        self.assertIn("2 lookups", err)

    def test_native_missing_from_the_library(self):
        self.fails("Java_org_tboi_recomp_Bridge_more", bridge=BRIDGE.replace("static final", "static native void more(); static final"))

    def test_only_imported_by_the_library(self):
        self.fails("Bridge_start", lib=LIB.replace("Bridge_start(void) {}", "Bridge_start(void); void g(void) { Java_org_tboi_recomp_Bridge_start(); }"))

    def test_native_that_cannot_be_read(self):
        self.fails("cannot read", bridge=BRIDGE.replace("static final", "static native java.util.List<String> odd(); static final"))

    def test_method_gone(self):
        self.fails("read(I[B)I", tls=TLS.replace("int read", "int reads"))

    def test_signature_changed(self):
        self.fails("open(Ljava/lang/String;I)I", tls=TLS.replace("int port", "long port"))

    def test_method_no_longer_static(self):
        self.fails("read(I[B)I", tls=TLS.replace("static synchronized int read", "synchronized int read"))

    def test_class_gone(self):
        self.fails("lib.so names org/tboi/recomp/Tls", tls=None)

    def test_class_looked_up_and_gone(self):
        self.fails("tls.c: looks up org/tboi/recomp/Tls", tls=None, lib=LIB.replace("recomp/Tls", "recomp/Bridge"))

    def test_class_name_that_cannot_be_read(self):
        self.fails("cannot read", c=C.replace("#define", "// #define"))

    def test_no_native_at_all(self):
        self.fails("no native method", bridge="package org.tboi.recomp;\nfinal class Bridge { }\n")


if __name__ == "__main__":
    unittest.main()
