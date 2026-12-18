#!/usr/bin/env python3
"""Unit tests for the #69 release version bump policy."""

from __future__ import annotations

import contextlib
import io
import sys
import tempfile
import unittest
from pathlib import Path

SCRIPT_DIR = Path(__file__).resolve().parent
REPO_ROOT = SCRIPT_DIR.parent
sys.path.insert(0, str(SCRIPT_DIR))

import release_version as rv  # noqa: E402


def gradle_text(version: str = "1.2.3", code: int = 7) -> str:
    return (
        "android {\n"
        "    defaultConfig {\n"
        f'        versionCode = {code}\n'
        f'        versionName = "{version}"\n'
        "    }\n"
        "}\n"
    )


def changelog_text(unreleased: str, released: str = "") -> str:
    return (
        "# Changelog\n\n"
        "## [Unreleased]\n\n"
        f"{unreleased}\n"
        f"{released}"
    )


class ChangelogBumpTest(unittest.TestCase):
    def test_minor_headings_bump_minor(self) -> None:
        for heading in ("Added", "Changed", "Deprecated", "Removed"):
            with self.subTest(heading=heading):
                text = changelog_text(f"### {heading}\n- Something.")
                self.assertEqual(rv.bump_from_changelog(text), "minor")

    def test_only_fixed_or_security_bumps_patch(self) -> None:
        for body in (
            "### Fixed\n- A bug.",
            "### Security\n- A fix.",
            "### Fixed\n- A bug.\n\n### Security\n- A fix.",
        ):
            with self.subTest(body=body):
                self.assertEqual(rv.bump_from_changelog(changelog_text(body)), "patch")

    def test_highest_bump_wins(self) -> None:
        body = "### Fixed\n- A bug.\n\n### Added\n- A feature."
        self.assertEqual(rv.bump_from_changelog(changelog_text(body)), "minor")
        body = "### Security\n- A fix.\n\n### Changed\n- A change."
        self.assertEqual(rv.bump_from_changelog(changelog_text(body)), "minor")

    def test_removed_is_minor_not_major(self) -> None:
        text = changelog_text("### Removed\n- Old behaviour.")
        result = rv.compute_release((1, 2, 3), 7, text, bump="auto")
        self.assertEqual(result["version"], "1.3.0")
        self.assertEqual(result["tag"], "v1.3.0")

    def test_released_sections_are_ignored(self) -> None:
        text = changelog_text(
            "### Fixed\n- A bug.",
            "\n## [1.2.3] - 2026-12-18\n\n### Added\n- Old feature.\n",
        )
        self.assertEqual(rv.bump_from_changelog(text), "patch")

    def test_missing_unreleased_section_fails(self) -> None:
        text = "# Changelog\n\n## [1.2.3] - 2026-12-18\n\n### Added\n- Old feature.\n"
        with self.assertRaises(rv.ReleaseVersionError):
            rv.bump_from_changelog(text)

    def test_no_recognized_headings_fails(self) -> None:
        with self.assertRaises(rv.ReleaseVersionError):
            rv.bump_from_changelog(changelog_text(""))
        with self.assertRaises(rv.ReleaseVersionError):
            rv.bump_from_changelog(changelog_text("### Notes\n- Not a category."))


class ReleaseAsTest(unittest.TestCase):
    def test_release_as_overrides_changelog(self) -> None:
        text = changelog_text("### Added\n- A feature.")
        result = rv.compute_release(
            (1, 2, 3),
            7,
            text,
            bump="auto",
            pr_body="Release notes\n\nRelease-As: 2.0.0\n",
        )
        self.assertEqual(result["version"], "2.0.0")
        self.assertEqual(result["tag"], "v2.0.0")
        self.assertEqual(result["version_code"], "8")

    def test_release_as_must_be_greater_than_current(self) -> None:
        text = changelog_text("### Fixed\n- A bug.")
        for explicit in ("1.2.3", "1.2.2", "1.0.0"):
            with self.subTest(explicit=explicit):
                with self.assertRaises(rv.ReleaseVersionError):
                    rv.compute_release(
                        (1, 2, 3),
                        7,
                        text,
                        bump="auto",
                        pr_body=f"Release-As: {explicit}",
                    )

    def test_release_as_requires_plain_semver(self) -> None:
        text = changelog_text("### Fixed\n- A bug.")
        for explicit in ("v2.0.0", "2.0", "2.0.0.0", "next"):
            with self.subTest(explicit=explicit):
                with self.assertRaises(rv.ReleaseVersionError):
                    rv.compute_release(
                        (1, 2, 3),
                        7,
                        text,
                        bump="auto",
                        pr_body=f"Release-As: {explicit}",
                    )

    def test_conflicting_release_as_lines_fail(self) -> None:
        text = changelog_text("### Fixed\n- A bug.")
        with self.assertRaises(rv.ReleaseVersionError):
            rv.compute_release(
                (1, 2, 3),
                7,
                text,
                bump="auto",
                pr_body="Release-As: 2.0.0\nRelease-As: 3.0.0\n",
            )

    def test_duplicate_identical_release_as_is_allowed(self) -> None:
        text = changelog_text("### Fixed\n- A bug.")
        result = rv.compute_release(
            (1, 2, 3),
            7,
            text,
            bump="auto",
            pr_body="Release-As: 2.0.0\nRelease-As: 2.0.0\n",
        )
        self.assertEqual(result["version"], "2.0.0")

    def test_missing_release_as_falls_back_to_changelog(self) -> None:
        text = changelog_text("### Changed\n- A change.")
        result = rv.compute_release(
            (1, 2, 3),
            7,
            text,
            bump="auto",
            pr_body="PR notes mentioning Release-As only in prose.",
        )
        self.assertEqual(result["version"], "1.3.0")


class ManualBumpTest(unittest.TestCase):
    def test_bump_levels(self) -> None:
        text = changelog_text("### Fixed\n- A bug.")
        expected = {
            "patch": "1.2.4",
            "minor": "1.3.0",
            "major": "2.0.0",
        }
        for bump, version in expected.items():
            with self.subTest(bump=bump):
                result = rv.compute_release((1, 2, 3), 7, text, bump=bump)
                self.assertEqual(result["version"], version)
                self.assertEqual(result["tag"], f"v{version}")
                self.assertEqual(result["version_code"], "8")

    def test_explicit_manual_version(self) -> None:
        text = changelog_text("### Fixed\n- A bug.")
        result = rv.compute_release((1, 2, 3), 7, text, bump="2.5.0")
        self.assertEqual(result["version"], "2.5.0")
        self.assertEqual(result["tag"], "v2.5.0")
        self.assertEqual(result["version_code"], "8")

    def test_explicit_manual_version_must_be_greater(self) -> None:
        text = changelog_text("### Fixed\n- A bug.")
        for explicit in ("1.2.3", "1.2.2", "0.9.9"):
            with self.subTest(explicit=explicit):
                with self.assertRaises(rv.ReleaseVersionError):
                    rv.compute_release((1, 2, 3), 7, text, bump=explicit)

    def test_invalid_bump_mode_fails(self) -> None:
        text = changelog_text("### Fixed\n- A bug.")
        for bump in ("", "release", "v2.0.0", "2.0"):
            with self.subTest(bump=bump):
                with self.assertRaises(rv.ReleaseVersionError):
                    rv.compute_release((1, 2, 3), 7, text, bump=bump)

    def test_version_code_always_increments_by_one(self) -> None:
        text = changelog_text("### Fixed\n- A bug.")
        for current_code in (0, 1, 7, 42):
            with self.subTest(current_code=current_code):
                result = rv.compute_release(
                    (1, 2, 3), current_code, text, bump="patch"
                )
                self.assertEqual(result["version_code"], str(current_code + 1))
                self.assertEqual(
                    result["previous_version_code"], str(current_code)
                )


class GradleParsingTest(unittest.TestCase):
    def test_reads_version_name_and_code(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            gradle = Path(tmp) / "build.gradle.kts"
            gradle.write_text(gradle_text("1.2.3", 7), encoding="utf-8")
            version, code = rv.read_gradle_version(gradle)
            self.assertEqual(version, (1, 2, 3))
            self.assertEqual(code, 7)

    def test_missing_or_duplicate_versions_fail(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            gradle = Path(tmp) / "build.gradle.kts"
            gradle.write_text("android {}\n", encoding="utf-8")
            with self.assertRaises(rv.ReleaseVersionError):
                rv.read_gradle_version(gradle)
            gradle.write_text(
                gradle_text("1.2.3", 7) + 'versionName = "1.2.4"\n',
                encoding="utf-8",
            )
            with self.assertRaises(rv.ReleaseVersionError):
                rv.read_gradle_version(gradle)

    def test_repository_gradle_file_has_valid_version(self) -> None:
        version, code = rv.read_gradle_version(
            REPO_ROOT / "app" / "build.gradle.kts"
        )
        self.assertRegex(rv.format_semver(version), rv.SEMVER_RE)
        self.assertGreater(code, 0)


class CommandLineTest(unittest.TestCase):
    def run_main(self, args: list, env_pr_body: str = "") -> tuple:
        stdout = io.StringIO()
        stderr = io.StringIO()
        old_env = rv.os.environ.get("PR_BODY")
        rv.os.environ["PR_BODY"] = env_pr_body
        try:
            with contextlib.redirect_stdout(stdout), contextlib.redirect_stderr(stderr):
                code = rv.main(args)
        finally:
            if old_env is None:
                rv.os.environ.pop("PR_BODY", None)
            else:
                rv.os.environ["PR_BODY"] = old_env
        return code, stdout.getvalue(), stderr.getvalue()

    def test_auto_changelog_and_github_output(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            tmp_path = Path(tmp)
            gradle = tmp_path / "build.gradle.kts"
            changelog = tmp_path / "CHANGELOG.md"
            output = tmp_path / "github-output.txt"
            gradle.write_text(gradle_text("1.2.3", 7), encoding="utf-8")
            changelog.write_text(
                changelog_text("### Added\n- A feature."), encoding="utf-8"
            )
            code, stdout, stderr = self.run_main(
                [
                    "--gradle-file",
                    str(gradle),
                    "--changelog",
                    str(changelog),
                    "--bump",
                    "auto",
                    "--github-output",
                    str(output),
                ]
            )
            self.assertEqual(code, 0)
            self.assertEqual(stderr, "")
            self.assertIn("version=1.3.0", stdout)
            self.assertIn("version_code=8", stdout)
            self.assertIn("tag=v1.3.0", stdout)
            self.assertEqual(output.read_text(encoding="utf-8"), stdout)

    def test_auto_uses_pr_body_from_environment(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            tmp_path = Path(tmp)
            gradle = tmp_path / "build.gradle.kts"
            changelog = tmp_path / "CHANGELOG.md"
            gradle.write_text(gradle_text("1.2.3", 7), encoding="utf-8")
            changelog.write_text(
                changelog_text("### Added\n- A feature."), encoding="utf-8"
            )
            code, stdout, _ = self.run_main(
                [
                    "--gradle-file",
                    str(gradle),
                    "--changelog",
                    str(changelog),
                    "--bump",
                    "auto",
                ],
                env_pr_body="Release-As: 3.0.0",
            )
            self.assertEqual(code, 0)
            self.assertIn("version=3.0.0", stdout)
            self.assertIn("version_code=8", stdout)

    def test_invalid_input_exits_nonzero(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            tmp_path = Path(tmp)
            gradle = tmp_path / "build.gradle.kts"
            changelog = tmp_path / "CHANGELOG.md"
            gradle.write_text(gradle_text("1.2.3", 7), encoding="utf-8")
            changelog.write_text(changelog_text(""), encoding="utf-8")
            code, stdout, stderr = self.run_main(
                [
                    "--gradle-file",
                    str(gradle),
                    "--changelog",
                    str(changelog),
                    "--bump",
                    "auto",
                ]
            )
            self.assertEqual(code, 1)
            self.assertEqual(stdout, "")
            self.assertIn("error:", stderr)


if __name__ == "__main__":
    unittest.main()
