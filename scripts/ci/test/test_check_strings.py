# IsaacDroid, based on TboiDroid Duo by espi0207, https://github.com/espi0207/tboidroid-duo
# SPDX-License-Identifier: GPL-3.0-only
"""check-strings.py, on a small app made here."""
import pathlib
import subprocess
import sys
import tempfile
import unittest

CHECK = pathlib.Path(__file__).parent.parent / "check-strings.py"
LANGUAGES = ("values", "values-de", "values-es", "values-fr", "values-ru")
TEXTS = ('<string name="app">App</string><string name="count">%1$d of %2$d, 100%%</string>'
         '<plurals name="items"><item quantity="one">one</item><item quantity="other">%d</item></plurals>')


class Strings(unittest.TestCase):
    def run_check(self, java="R.string.count R.plurals.items", without=(), **texts):
        """texts: the ones of a language that are not TEXTS, as values_fr="..." """
        with tempfile.TemporaryDirectory() as t:
            a = pathlib.Path(t) / "android"
            (a / "java").mkdir(parents=True)
            (a / "java/A.java").write_text(f"class A {{ int[] x = {{ {java} }}; }}")
            (a / "AndroidManifest.xml").write_text('<application label="@string/app"/>')
            for lang in LANGUAGES:
                if lang in without:
                    continue
                (a / "res" / lang).mkdir(parents=True)
                (a / "res" / lang / "strings.xml").write_text(f"<resources>{texts.get(lang.replace('-', '_'), TEXTS)}</resources>")
            r = subprocess.run([sys.executable, "-I", CHECK, t], capture_output=True, text=True)
            return r.returncode, r.stderr

    def fails(self, what, **k):
        code, err = self.run_check(**k)
        self.assertEqual(code, 1, err)
        self.assertIn(what, err)

    def test_good(self):
        code, err = self.run_check()
        self.assertEqual(code, 0, err)
        self.assertIn("3 texts in 5 languages", err)

    def test_values_in_another_order(self):
        code, err = self.run_check(values_de=TEXTS.replace("%1$d of %2$d", "%2$d, %1$d"))
        self.assertEqual(code, 0, err)

    def test_missing_in_a_language(self):
        self.fails("values-fr: app is missing", values_fr=TEXTS.replace('<string name="app">App</string>', ""))

    def test_only_in_a_language(self):
        self.fails("values-ru: extra is not in values", values_ru=TEXTS + '<string name="extra">x</string>')

    def test_language_gone(self):
        self.fails("values-es: no strings.xml", without=("values-es",))

    def test_other_values(self):
        self.fails("values-de: count takes", values_de=TEXTS.replace("%2$d", "%2$s"))

    def test_more_values_without_a_place(self):
        one = TEXTS.replace("App", "%s")
        self.fails("values-fr: app takes", values=one, values_de=one, values_es=one, values_ru=one, values_fr=TEXTS.replace("App", "%s, %s"))

    def test_same_value_twice(self):
        one = TEXTS.replace("App", "%1$s")
        code, err = self.run_check(values=one, values_de=one, values_es=one, values_ru=one, values_fr=TEXTS.replace("App", "%1$s, %1$s"))
        self.assertEqual(code, 0, err)

    def test_plurals(self):
        self.fails("values-fr: items (other) takes", values_fr=TEXTS.replace("%d<", "%s<"))
        self.fails("values-ru: items (one) takes", values_ru=TEXTS.replace(">one<", ">%d %d<"))
        self.fails('values-de: items has no "other"', values_de=TEXTS.replace('"other"', '"many"'))

    def test_not_used(self):
        self.fails("count: nothing uses it", java="R.plurals.items")

    def test_used_and_not_there(self):
        self.fails("ghost: used, and not in values", java="R.string.count R.plurals.items R.string.ghost")


if __name__ == "__main__":
    unittest.main()
