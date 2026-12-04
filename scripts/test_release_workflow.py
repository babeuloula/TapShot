"""Tests de l'aiguillage du workflow Release : python3 -m unittest discover -s scripts

Lancé à la main, le workflow publie une release signée pour vX.Y.Z et une pré-version debug pour
vX.Y.Z-dev.N ; un tag poussé à la main ne peut être qu'une pré-version (ADR 0026).
"""

import pathlib
import re
import unittest

WORKFLOW = (pathlib.Path(__file__).resolve().parent.parent / ".github" / "workflows" / "release.yml").read_text(
    encoding="utf-8"
)


def job(name: str) -> str:
    """Texte du job [name], jusqu'au job suivant."""
    match = re.search(rf"(?ms)^  {name}:\n(.*?)(?=^  \w[\w-]*:\n|\Z)", WORKFLOW)
    assert match, f"job {name} not found"
    return match.group(1)


class ReleaseWorkflowTest(unittest.TestCase):
    def test_a_manual_run_with_a_development_version_never_signs_a_release(self):
        self.assertIn(
            "if: ${{ github.event_name == 'workflow_dispatch' && !contains(inputs.version, '-dev.') }}",
            job("release"),
        )

    def test_a_development_version_runs_by_hand_or_by_a_pushed_tag(self):
        development = job("development")

        self.assertIn("if: ${{ github.event_name == 'push' || contains(inputs.version, '-dev.') }}", development)
        self.assertIn("TAG: ${{ inputs.version || github.ref_name }}", development)

    def test_a_manual_development_run_tags_main_before_the_build(self):
        development = job("development")

        self.assertLess(development.index("Tag the development commit"), development.index("./gradlew assembleDebug"))
        self.assertIn(r"^v[0-9]+\.[0-9]+\.[0-9]+-dev\.[0-9]+$", development)

    def test_the_official_release_accepts_only_a_plain_version(self):
        self.assertIn(r"^v[0-9]+\.[0-9]+\.[0-9]+$", job("release"))


if __name__ == "__main__":
    unittest.main()
