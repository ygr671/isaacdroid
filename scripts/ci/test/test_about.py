# IsaacDroid, based on TboiDroid Duo by espi0207, https://github.com/espi0207/tboidroid-duo
# SPDX-License-Identifier: GPL-3.0-only
"""The About text says where this app is and what it is based on, GPL 7(b), in every language."""
import pathlib
import unittest
import xml.etree.ElementTree as ET

RES = pathlib.Path(__file__).parents[3] / "android/res"
HERE = ": github.com/ygr671/isaacdroid."
BASED = "Based on TboiDroid Duo by espi0207, https://github.com/espi0207/tboidroid-duo."


def wrong(text: str) -> list:
    return [s for s in (HERE, BASED) if s not in text] + [s for s in ("ygr671/tboidroid-duo",) if s in text]


class About(unittest.TestCase):
    def test_languages(self):
        for lang in ("", "-de", "-es", "-fr", "-ru"):
            with self.subTest(lang):
                root = ET.parse(RES / f"values{lang}/strings.xml").getroot()
                self.assertEqual(wrong(root.find("string[@name='about']").text), [])

    def test_the_old_address_is_seen(self):
        self.assertEqual(wrong(f"x: github.com/ygr671/tboidroid-duo. {BASED}"), [HERE, "ygr671/tboidroid-duo"])


if __name__ == "__main__":
    unittest.main()
