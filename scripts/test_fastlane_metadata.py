"""Tests de la fiche F-Droid (fastlane/metadata/android) : python3 -m unittest discover -s scripts

F-Droid lit la fiche dans le dépôt (TS-35, ADR 0027) : ces tests vérifient que chaque langue est
complète et dans les limites de taille de F-Droid.
"""

import pathlib
import unittest

ROOT = pathlib.Path(__file__).resolve().parent.parent
METADATA = ROOT / "fastlane" / "metadata" / "android"
LOCALES = ("en-US", "fr-FR")
LIMITS = {"title.txt": 50, "short_description.txt": 80, "full_description.txt": 4000}


class FastlaneMetadataTest(unittest.TestCase):
    def test_every_locale_has_its_texts_within_the_limits(self):
        for locale in LOCALES:
            for name, limit in LIMITS.items():
                with self.subTest(locale=locale, file=name):
                    text = (METADATA / locale / name).read_text(encoding="utf-8").strip()
                    self.assertTrue(text, f"{locale}/{name} is empty")
                    self.assertLessEqual(len(text), limit)

    def test_the_short_description_is_one_line(self):
        for locale in LOCALES:
            with self.subTest(locale=locale):
                text = (METADATA / locale / "short_description.txt").read_text(encoding="utf-8").strip()
                self.assertNotIn("\n", text)

    def test_every_locale_has_the_same_screenshots(self):
        shots = {
            locale: sorted(p.name for p in (METADATA / locale / "images" / "phoneScreenshots").glob("*.jpg"))
            for locale in LOCALES
        }
        self.assertEqual(["1.jpg", "2.jpg", "3.jpg", "4.jpg"], shots["en-US"])
        self.assertEqual(shots["en-US"], shots["fr-FR"])


if __name__ == "__main__":
    unittest.main()
