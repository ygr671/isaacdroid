#!/usr/bin/env python3
# IsaacDroid, based on TboiDroid Duo by espi0207, https://github.com/espi0207/tboidroid-duo
# SPDX-License-Identifier: GPL-3.0-only
"""check-apk.py <apk> [<listing>]

R-10 and C-4: lists what the APK holds (in <listing> too, if given) and fails if anything is outside what IsaacDroid may
ship: classes.dex, AndroidManifest.xml, resources.arsc, res/, assets/, META-INF/ and the two arm64 libraries. Inside
res/ and assets/, a name that git would refuse (forbidden-files.sh) is refused here too. Both libraries must be there.
And nothing of what was taken out comes back: the panel's files, or, in classes.dex, what opens something on another
display (R-04)."""
import sys
import zipfile

FILES = {"classes.dex", "AndroidManifest.xml", "resources.arsc",
         "lib/arm64-v8a/libisaac.so", "lib/arm64-v8a/libopenal.so"}
FOLDERS = ("res/", "assets/", "META-INF/")
NEEDED = {"classes.dex", "AndroidManifest.xml", "lib/arm64-v8a/libisaac.so", "lib/arm64-v8a/libopenal.so"}
BAD_ENDS = (".exe", ".dll", ".iso", ".dat", ".so", ".a", ".apk", ".aab", ".jks", ".keystore", ".p12", ".pfx", ".pem",
            ".key", ".pass", ".password", ".pwd", ".bin", ".anm2")

REMOVED_FOLDERS = {"assets/panel/": "R-04"}
# as classes.dex writes them: the types and methods that the code uses, and its texts
REMOVED_IN_DEX = {b"Landroid/app/Presentation;": "R-04", b"Landroid/hardware/display/DisplayManager;": "R-04",
                  b"setLaunchDisplayId": "R-04"}


def main() -> int:
    if len(sys.argv) not in (2, 3):
        print(__doc__, file=sys.stderr)
        return 2
    with zipfile.ZipFile(sys.argv[1]) as z:
        infos = [i for i in z.infolist() if not i.is_dir()]
        dex = z.read("classes.dex") if "classes.dex" in z.namelist() else b""
    lines = [f"{i.file_size:>12}  {i.filename}" for i in infos]
    print("\n".join(lines))
    if len(sys.argv) == 3:
        with open(sys.argv[2], "w", encoding="utf-8") as f:
            f.write("\n".join(lines) + "\n")

    bad = []
    names = {i.filename for i in infos}
    for n in sorted(names):
        low = n.lower()
        if n in FILES:
            continue
        if not n.startswith(FOLDERS) or ".." in n.split("/"):
            bad.append(f"{n}: not something IsaacDroid ships")
        elif n.startswith(("res/", "assets/")) and (low.endswith(BAD_ENDS) or "isaac-ng" in low):
            bad.append(f"{n}: a name that git refuses too")
    for folder, why in REMOVED_FOLDERS.items():
        bad += [f"{n}: taken out ({why})" for n in sorted(names) if n.startswith(folder)]
    bad += [f"classes.dex: has {x.decode()}, taken out ({why})" for x, why in REMOVED_IN_DEX.items() if x in dex]
    for n in sorted(NEEDED - names):
        bad.append(f"{n}: missing")
    for b in bad:
        print(f"apk: {b}", file=sys.stderr)
    if not bad:
        print(f"apk: {len(names)} entries, all allowed", file=sys.stderr)
    return 1 if bad else 0


if __name__ == "__main__":
    sys.exit(main())
