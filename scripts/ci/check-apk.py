#!/usr/bin/env python3
# IsaacDroid, based on TboiDroid Duo by espi0207, https://github.com/espi0207/tboidroid-duo
# SPDX-License-Identifier: GPL-3.0-only
"""check-apk.py <apk> [<listing>]

R-10 and C-4: lists what the APK holds (in <listing> too, if given) and fails if anything is outside what IsaacDroid may
ship: classes.dex, AndroidManifest.xml, resources.arsc, res/, assets/, META-INF/ and the two arm64 libraries. Inside
res/ and assets/, a name that git would refuse (forbidden-files.sh) is refused here too. Both libraries must be there.
And nothing of what was taken out comes back: the panel's files, its screen in the manifest, or, in classes.dex, what
opens something on another display (R-04) or plays with others (R-05), or brings or downloads mods (R-06). INTERNET and WAKE_LOCK are the only permissions."""
import re
import sys
import zipfile

FILES = {"classes.dex", "AndroidManifest.xml", "resources.arsc",
         "lib/arm64-v8a/libisaac-1.9.7.22.so", "lib/arm64-v8a/libopenal.so"}
FOLDERS = ("res/", "assets/", "META-INF/")
NEEDED = {"classes.dex", "AndroidManifest.xml", "lib/arm64-v8a/libisaac-1.9.7.22.so", "lib/arm64-v8a/libopenal.so"}
BAD_ENDS = (".exe", ".dll", ".iso", ".dat", ".so", ".a", ".apk", ".aab", ".jks", ".keystore", ".p12", ".pfx", ".pem",
            ".key", ".pass", ".password", ".pwd", ".bin", ".anm2")

REMOVED_FOLDERS = {"assets/panel/": "R-04", "assets/mods/": "R-06"}
# with / as classes.dex names a type, with . as Class.forName does
REMOVED_IN_DEX = {b"android/app/Presentation": "R-04", b"android.app.Presentation": "R-04",
                  b"android/hardware/display/": "R-04", b"android.hardware.display.": "R-04",
                  b"setLaunchDisplayId": "R-04", b"createDisplayContext": "R-04", b"createWindowContext": "R-04",
                  b"workers.dev": "R-05", b"stun.": "R-05", b"android/net/wifi/": "R-05", b"android.net.wifi.": "R-05",
                  b"netSetup": "R-05", b"netStatus": "R-05", b"netStun": "R-05", b"netFar": "R-05", b"netPunch": "R-05",
                  b"gamebanana": "R-06", b"codeload.github.com": "R-06"}
REMOVED_IN_MANIFEST = {"PanelBack": "R-04"}
PERMISSIONS = {"android.permission.INTERNET", "android.permission.WAKE_LOCK"}
# aapt2 writes a text in UTF-8 or in UTF-16
PERMISSION = re.compile(rb"[A-Za-z][\w.]*\.permission\.\w+"), re.compile(rb"[A-Za-z]\0(?:[\w.]\0)*\.\0" + "permission.".encode("utf-16-le") + rb"(?:\w\0)+")


def permissions(manifest: bytes) -> set:
    return {x.replace(b"\0", b"").decode() for p in PERMISSION for x in p.findall(manifest)}


def main() -> int:
    if len(sys.argv) not in (2, 3):
        print(__doc__, file=sys.stderr)
        return 2
    with zipfile.ZipFile(sys.argv[1]) as z:
        infos = [i for i in z.infolist() if not i.is_dir()]
        dex, manifest = (z.read(n) if n in z.namelist() else b"" for n in ("classes.dex", "AndroidManifest.xml"))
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
        bad += [f"{n}: taken out ({why})" for n in sorted(names) if n.lower().startswith(folder)]
    bad += [f"classes.dex: has {x.decode()}, taken out ({why})" for x, why in REMOVED_IN_DEX.items() if x in dex]
    bad += [f"AndroidManifest.xml: has {x}, taken out ({why})" for x, why in REMOVED_IN_MANIFEST.items()
            if x.encode() in manifest or x.encode("utf-16-le") in manifest]       # aapt2 writes either
    bad += [f"AndroidManifest.xml: has {x}, not a permission of IsaacDroid (R-05)" for x in sorted(permissions(manifest) - PERMISSIONS)]
    for n in sorted(NEEDED - names):
        bad.append(f"{n}: missing")
    for b in bad:
        print(f"apk: {b}", file=sys.stderr)
    if not bad:
        print(f"apk: {len(names)} entries, all allowed", file=sys.stderr)
    return 1 if bad else 0


if __name__ == "__main__":
    sys.exit(main())
