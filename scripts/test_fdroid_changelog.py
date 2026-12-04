"""Tests de fdroid_changelog.py : python3 -m unittest discover -s scripts"""

import unittest

import fdroid_changelog

NOTES = """## What's Changed
* feat(app): quick settings tile to pause the gesture (TS-32) by @babeuloula in https://github.com/babeuloula/TapShot/pull/31
* build(app): sign the release and publish it on GitHub (TS-34) by @babeuloula in https://github.com/babeuloula/TapShot/pull/33
* fix(app): resend the wake-up until the screen is on again (TS-24) by @babeuloula in https://github.com/babeuloula/TapShot/pull/23


**Full Changelog**: https://github.com/babeuloula/TapShot/compare/v1.0.0...v1.0.1
"""


class ChangelogTest(unittest.TestCase):
    def test_keeps_features_and_fixes_as_plain_sentences(self):
        self.assertEqual(
            "• Quick settings tile to pause the gesture\n• Resend the wake-up until the screen is on again\n",
            fdroid_changelog.changelog(NOTES),
        )

    def test_reads_a_breaking_change_without_scope(self):
        notes = "* feat!: drop Android 10 by @someone in https://example.org/pull/1\n"

        self.assertEqual("• Drop Android 10\n", fdroid_changelog.changelog(notes))

    def test_falls_back_on_a_generic_sentence_without_user_facing_change(self):
        notes = "* build(app): bump AGP (TS-1) by @babeuloula in https://example.org/pull/2\n"

        self.assertEqual(fdroid_changelog.FALLBACK + "\n", fdroid_changelog.changelog(notes))

    def test_stays_under_the_f_droid_limit_by_dropping_whole_lines(self):
        line = "* feat(app): " + "a" * 90 + " (TS-1) by @babeuloula in https://example.org/pull/3\n"

        text = fdroid_changelog.changelog(line * 10)

        self.assertLessEqual(len(text), fdroid_changelog.MAX_LENGTH)
        self.assertTrue(text.endswith(fdroid_changelog.MORE + "\n"))
        self.assertTrue(all(row.startswith("• ") for row in text.splitlines()[:-1]))


if __name__ == "__main__":
    unittest.main()
