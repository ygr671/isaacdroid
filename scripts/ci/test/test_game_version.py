# IsaacDroid, based on TboiDroid Duo by espi0207, https://github.com/espi0207/tboidroid-duo
# SPDX-License-Identifier: GPL-3.0-only
"""The version of the game is the same wherever it is named: GameImage.java says which."""
import json
import pathlib
import re
import unittest

ROOT = pathlib.Path(__file__).parents[3]
IMAGE = (ROOT / "android/java/org/tboi/recomp/GameImage.java").read_text(encoding="utf-8")
VERSION = re.search(r'String VERSION = "([\d.]+)"', IMAGE).group(1)
PLACES = ["README.md", "README.fr.md", "README.es.md", "SPEC.md", "SPEC.fr.md", "CLAUDE.md", "android/fetch_official.sh",
          "scripts/ci/check-apk.py", ".github/workflows/ci.yml",
          *(f"android/res/values{x}/strings.xml" for x in ("", "-de", "-es", "-fr", "-ru"))]


def others(text: str, version: str) -> set:
    """The versions of Repentance+ in the text that are not this one."""
    return set(re.findall(r"(?<![\d.])1\.9\.7\.\d+", text)) - {version}


class GameVersion(unittest.TestCase):
    def test_places(self):
        for p in PLACES:
            with self.subTest(p):
                text = (ROOT / p).read_text(encoding="utf-8")
                self.assertIn(VERSION, text)
                self.assertEqual(others(text, VERSION), set())

    def test_places_table(self):
        t = json.loads((ROOT / f"android/versions/{VERSION}.json").read_text(encoding="utf-8"))
        self.assertEqual(t["version"], VERSION)
        self.assertEqual(t["exe_sha256"], re.search(r'EXE_SHA256 = "(\w+)"', IMAGE).group(1))

    def test_another_one_is_seen(self):
        self.assertEqual(others("v1.9.7.20 and libisaac-1.9.7.22.so", "1.9.7.22"), {"1.9.7.20"})


if __name__ == "__main__":
    unittest.main()
