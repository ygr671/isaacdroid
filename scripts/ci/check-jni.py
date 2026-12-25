#!/usr/bin/env python3
# IsaacDroid, based on TboiDroid Duo by espi0207, https://github.com/espi0207/tboidroid-duo
# SPDX-License-Identifier: GPL-3.0-only
"""check-jni.py <libisaac.so> [<repository>]

R-10: what Java and the native library expect of each other, which neither compiler sees.
  - every `native` method of the Java code has its Java_<class>_<method> function in the library: one that is missing is
    an UnsatisfiedLinkError on the first call, on the device
  - every class of the app that the library names, and that the C code looks up (FindClass), exists in Java
  - every static method the C code looks up in it (GetStaticMethodID) exists with the same signature: SteamTls hides that
    error, and Steam would just stop working
A function of the library that Java no longer declares is fine: the official one keeps those of the removed features.
Needs readelf."""
import pathlib
import re
import subprocess
import sys

PKG = "org/tboi/recomp"
PRIMITIVES = {"void": "V", "boolean": "Z", "byte": "B", "char": "C", "short": "S", "int": "I", "long": "J", "float": "F",
              "double": "D"}
KNOWN = {"String": "Ljava/lang/String;", "Object": "Ljava/lang/Object;"}
MODIFIERS = r"(?:(?:public|protected|private|static|final|synchronized|native)\s+)"
METHOD = re.compile(rf"({MODIFIERS}+)([\w.]+(?:\s*\[\s*\])*)\s+(\w+)\s*\(([^()]*)\)\s*(?:throws\s[^{{;]*)?([;{{])")


def without_comments(s: str) -> str:
    """The code with its comments blanked; what looks like a comment inside a string stays."""
    return re.sub(r'"(?:\\.|[^"\\\n])*"|\'(?:\\.|[^\'\\\n])*\'|/\*.*?\*/|//[^\n]*',
                  lambda m: " " if m.group(0)[0] == "/" else m.group(0), s, flags=re.S)


def descriptor(t: str) -> str:
    t = re.sub(r"\s+", "", t)
    n = t.count("[]")
    t = t.replace("[]", "")
    return "[" * n + (PRIMITIVES.get(t) or KNOWN.get(t) or f"L{t.replace('.', '/')};")


def signature(ret: str, args: str) -> str:
    types = [re.sub(r"^final\s+", "", a.strip()).rsplit(None, 1)[0] for a in args.split(",") if a.strip()]
    return "(" + "".join(map(descriptor, types)) + ")" + descriptor(ret)


def main() -> int:
    if len(sys.argv) not in (2, 3):
        print(__doc__, file=sys.stderr)
        return 2
    lib = pathlib.Path(sys.argv[1])
    root = pathlib.Path(sys.argv[2] if len(sys.argv) == 3 else ".")
    out = subprocess.run(["readelf", "-W", "--dyn-syms", str(lib)], check=True, capture_output=True, text=True).stdout
    exported = {f[7].split("@")[0] for f in map(str.split, out.splitlines())
                if len(f) >= 8 and f[3] == "FUNC" and f[6] != "UND"}

    bad, natives, classes = [], 0, {}
    for p in sorted((root / "android/java").rglob("*.java")):
        code = without_comments(p.read_text(encoding="utf-8"))
        package = re.search(r"^\s*package\s+([\w.]+)\s*;", code, re.M)
        cls = (package.group(1).replace(".", "/") + "/" if package else "") + p.stem
        methods = classes.setdefault(cls, set())
        declared = 0
        for mods, ret, name, args, end in METHOD.findall(code):
            if "static" in mods.split():
                methods.add((name, signature(ret, args)))
            if "native" not in mods.split():
                continue
            declared += 1
            symbol = "Java_" + "_".join(x.replace("_", "_1") for x in cls.split("/") + [name])
            if symbol not in exported:
                bad.append(f"{cls}.{name}: {symbol} is not in {lib.name}")
        # a declaration written in a way METHOD does not read must not go unchecked
        if declared != len(re.findall(r"\bnative\s", re.sub(r'"(?:\\.|[^"\\\n])*"', '""', code))):
            bad.append(f"{p.name}: a native method that this check cannot read")
        natives += declared
    if not natives:
        bad.append("no native method found in android/java")

    for name in sorted(set(re.findall(rb"org/tboi/recomp/\w+", lib.read_bytes()))):
        if name.decode() not in classes:
            bad.append(f"{lib.name} names {name.decode()}, which is not in android/java")

    lookups = 0
    for p in sorted((root / "android").rglob("*.c")):
        code = without_comments(p.read_text(encoding="utf-8", errors="replace"))
        defines = dict(re.findall(r'^[ \t]*#[ \t]*define[ \t]+(\w+)[ \t]+"([^"]*)"', code, re.M))
        found = []
        for a in re.findall(r"\bFindClass\s*\(\s*\w+\s*,\s*([^()]*)\)", code):
            a = a.strip()
            literal = re.fullmatch(r'"([^"]*)"', a)
            if literal or a in defines:
                found.append(literal.group(1) if literal else defines[a])
            else:
                bad.append(f"{p.name}: FindClass of {a}, a name that this check cannot read")
        ours = [c for c in found if c.startswith(PKG)]
        bad += [f"{p.name}: looks up {c}, which is not in android/java" for c in ours if c not in classes]
        for name, sig in re.findall(r'\bGetStaticMethodID\s*\([^"()]*"([^"]+)"\s*,\s*"([^"]+)"\s*\)', code):
            lookups += 1
            if not any((name, sig) in classes.get(c, ()) for c in ours):
                bad.append(f"{p.name}: looks up the static method {name}{sig}, which is not in {', '.join(ours) or 'Java'}")

    for b in bad:
        print(f"jni: {b}", file=sys.stderr)
    if not bad:
        print(f"jni: {natives} native methods are in {lib.name}, {lookups} lookups from C are in Java", file=sys.stderr)
    return 1 if bad else 0


if __name__ == "__main__":
    sys.exit(main())
