#!/usr/bin/env python3
# IsaacDroid, based on TboiDroid Duo by espi0207, https://github.com/espi0207/tboidroid-duo
# SPDX-License-Identifier: GPL-3.0-only
"""check-strings.py [<repository>]

R-10: the app's texts. aapt2 does not complain about any of this:
  - every language has the same texts as android/res/values, no more and no less (one that is missing shows in English)
  - a text takes the same values (%1$s, %2$d) in every language: another one closes the app when it is formatted
  - every text is used, by the Java code (R.string.x, R.plurals.x) or by the resources and the manifest (@string/x)"""
import pathlib
import re
import sys
import xml.etree.ElementTree as ET

LANGUAGES = {"values-de", "values-es", "values-fr", "values-ru"}
KINDS = {"string": "string", "plurals": "plurals", "string-array": "array"}


def texts(path: pathlib.Path) -> dict:
    """(kind, name): the text, or for plurals each quantity's."""
    return {(KINDS[e.tag], e.get("name")): {i.get("quantity"): "".join(i.itertext()) for i in e} if e.tag == "plurals"
            else "".join(e.itertext()) for e in ET.parse(path).getroot() if e.tag in KINDS}


def values(text: str) -> list:
    """What it takes, with each one's place: "%s and %s" takes two, "%1$s and %1$s" one."""
    out, next_one = set(), 0
    for place, kind in re.findall(r"%(?:(\d+)\$)?[-#+ 0,(]*\d*(?:\.\d+)?([a-zA-Z])", text.replace("%%", "")):
        if not place:
            next_one += 1
        out.add(f"%{place or next_one}${kind}")
    return sorted(out)


def differences(key: tuple, base, own) -> list:
    """What makes `own` take other values than `base`."""
    if key[0] == "plurals":
        takes = values(base.get("other", ""))
        # a quantity may be written without its number ("one item"), and may not ask for anything else
        bad = [f"{key[1]} ({q}) takes {values(t)}, and {takes} in values" for q, t in own.items() if set(values(t)) - set(takes)]
        return bad if "other" in own else bad + [f"{key[1]} has no \"other\""]
    return [] if values(base) == values(own) else [f"{key[1]} takes {values(own)}, and {values(base)} in values"]


def main() -> int:
    if len(sys.argv) > 2:
        print(__doc__, file=sys.stderr)
        return 2
    android = pathlib.Path(sys.argv[1] if len(sys.argv) == 2 else ".") / "android"
    res, bad = android / "res", []
    base = texts(res / "values/strings.xml")
    there = {p.parent.name: texts(p) for p in sorted(res.glob("values-*/strings.xml"))}
    bad += [f"values: {d}" for key in sorted(base) for d in differences(key, base[key], base[key])]
    bad += [f"{lang}: no strings.xml" for lang in sorted(LANGUAGES - there.keys())]
    for lang, own in there.items():
        bad += [f"{lang}: {n} is missing" for _, n in sorted(base.keys() - own.keys())]
        bad += [f"{lang}: {n} is not in values" for _, n in sorted(own.keys() - base.keys())]
        for key in sorted(base.keys() & own.keys()):
            bad += [f"{lang}: {d}" for d in differences(key, base[key], own[key])]

    used = set()
    for p in (android / "java").rglob("*.java"):
        used |= set(re.findall(r"\bR\.(string|plurals|array)\.(\w+)", p.read_text(encoding="utf-8")))
    for p in [*res.rglob("*.xml"), android / "AndroidManifest.xml"]:
        used |= set(re.findall(r"@(string|plurals|array)/(\w+)", p.read_text(encoding="utf-8")))
    bad += [f"{n}: nothing uses it" for _, n in sorted(base.keys() - used)]
    bad += [f"{n}: used, and not in values" for _, n in sorted(used - base.keys())]

    for b in bad:
        print(f"strings: {b}", file=sys.stderr)
    if not bad:
        print(f"strings: {len(base)} texts in {len(there) + 1} languages, all used", file=sys.stderr)
    return 1 if bad else 0


if __name__ == "__main__":
    sys.exit(main())
