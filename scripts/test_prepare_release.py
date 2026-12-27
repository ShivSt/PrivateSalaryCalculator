#!/usr/bin/env python3
"""Unit tests for applying the release bump (#70/#71)."""

from __future__ import annotations

import contextlib
import io
import sys
import tempfile
import unittest
from pathlib import Path

SCRIPT_DIR = Path(__file__).resolve().parent
sys.path.insert(0, str(SCRIPT_DIR))

import prepare_release as pr  # noqa: E402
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


class PrepareReleaseTest(unittest.TestCase):
    def make_files(self, tmp: str, unreleased: str = "### Added\n- A feature.") -> tuple:
        root = Path(tmp)
        gradle = root / "build.gradle.kts"
        changelog = root / "CHANGELOG.md"
        gradle.write_text(gradle_text(), encoding="utf-8")
        changelog.write_text(
            changelog_text(
                unreleased,
                "\n## [1.2.3] - 2026-12-18\n\n### Fixed\n- Old fix.\n",
            ),
            encoding="utf-8",
        )
        return gradle, changelog

    def test_updates_version_code_and_changelog(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            gradle, changelog = self.make_files(
                tmp, "### Added\n- A feature.\n\n### Fixed\n- A bug."
            )
            notes = Path(tmp) / "release-notes.md"
            result = pr.prepare_release(
                gradle_file=gradle,
                changelog_file=changelog,
                bump="auto",
                release_date="2026-12-19",
                notes_file=notes,
            )

            self.assertEqual(result["version"], "1.3.0")
            self.assertEqual(result["version_code"], "8")
            self.assertEqual(result["tag"], "v1.3.0")
            updated_gradle = gradle.read_text(encoding="utf-8")
            self.assertIn('versionName = "1.3.0"', updated_gradle)
            self.assertIn("versionCode = 8", updated_gradle)

            updated_changelog = changelog.read_text(encoding="utf-8")
            unreleased = updated_changelog[
                updated_changelog.index("## [Unreleased]") + len("## [Unreleased]"):
                updated_changelog.index("## [1.3.0]")
            ].strip()
            self.assertEqual(unreleased, "")
            self.assertIn("## [1.3.0] - 2026-12-19", updated_changelog)
            self.assertIn("### Added\n- A feature.", updated_changelog)
            self.assertIn("## [1.2.3] - 2026-12-18", updated_changelog)
            self.assertEqual(
                notes.read_text(encoding="utf-8"),
                "### Added\n- A feature.\n\n### Fixed\n- A bug.\n",
            )

    def test_release_as_override(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            gradle, changelog = self.make_files(tmp)
            result = pr.prepare_release(
                gradle_file=gradle,
                changelog_file=changelog,
                bump="auto",
                pr_body="Release-As: 2.0.0",
                release_date="2026-12-19",
            )
            self.assertEqual(result["version"], "2.0.0")
            self.assertEqual(result["tag"], "v2.0.0")
            self.assertEqual(result["version_code"], "8")

    def test_manual_bump_and_dry_run_do_not_modify_files(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            gradle, changelog = self.make_files(tmp)
            original_gradle = gradle.read_text(encoding="utf-8")
            original_changelog = changelog.read_text(encoding="utf-8")
            notes = Path(tmp) / "release-notes.md"
            result = pr.prepare_release(
                gradle_file=gradle,
                changelog_file=changelog,
                bump="major",
                release_date="2026-12-19",
                dry_run=True,
                notes_file=notes,
            )
            self.assertEqual(result["version"], "2.0.0")
            self.assertEqual(result["version_code"], "8")
            self.assertEqual(gradle.read_text(encoding="utf-8"), original_gradle)
            self.assertEqual(changelog.read_text(encoding="utf-8"), original_changelog)
            self.assertTrue(notes.exists())

    def test_empty_unreleased_fails_without_writing(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            gradle, changelog = self.make_files(tmp, unreleased="")
            original_gradle = gradle.read_text(encoding="utf-8")
            original_changelog = changelog.read_text(encoding="utf-8")
            with self.assertRaises(rv.ReleaseVersionError):
                pr.prepare_release(
                    gradle_file=gradle,
                    changelog_file=changelog,
                    bump="auto",
                    release_date="2026-12-19",
                )
            self.assertEqual(gradle.read_text(encoding="utf-8"), original_gradle)
            self.assertEqual(changelog.read_text(encoding="utf-8"), original_changelog)

    def test_manual_bump_allows_empty_unreleased_section(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            gradle, changelog = self.make_files(tmp, unreleased="")
            result = pr.prepare_release(
                gradle_file=gradle,
                changelog_file=changelog,
                bump="patch",
                release_date="2026-12-19",
            )
            self.assertEqual(result["version"], "1.2.4")
            self.assertEqual(result["notes"], "")
            updated_changelog = changelog.read_text(encoding="utf-8")
            self.assertIn("## [1.2.4] - 2026-12-19", updated_changelog)
            self.assertIn("## [1.2.3] - 2026-12-18", updated_changelog)

    def test_invalid_date_fails(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            gradle, changelog = self.make_files(tmp)
            with self.assertRaises(rv.ReleaseVersionError):
                pr.prepare_release(
                    gradle_file=gradle,
                    changelog_file=changelog,
                    bump="patch",
                    release_date="19-12-2026",
                )

    def make_fdroid_metadata(self, root: Path, version: str = "1.2.3", code: int = 7) -> Path:
        path = root / ".fdroid.yml"
        path.write_text(
            "Categories:\n  - Finance Manager\n\n"
            "Builds:\n"
            f"  - versionName: {version}\n"
            f"    versionCode: {code}\n"
            "    commit: abcdef1234567890\n"
            "    subdir: app\n\n"
            "CurrentVersion: 1.2.3\n"
            "CurrentVersionCode: 7\n\n"
            "MaintainerNotes: |\n"
            "  Verified for v1.2.3 (versionCode 7).\n",
            encoding="utf-8",
        )
        return path

    def test_generates_fastlane_changelog_and_updates_fdroid_metadata(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            gradle, changelog = self.make_files(
                tmp, "### Added\n- A feature (#100).\n\n### Fixed\n- A bug."
            )
            fdroid = self.make_fdroid_metadata(root)
            fastlane = root / "changelogs"
            result = pr.prepare_release(
                gradle_file=gradle,
                changelog_file=changelog,
                bump="auto",
                release_date="2026-12-19",
                fastlane_changelogs=fastlane,
                fdroid_metadata=fdroid,
            )
            self.assertEqual(result["version"], "1.3.0")
            self.assertEqual(result["version_code"], "8")
            notes = (fastlane / "8.txt").read_text(encoding="utf-8")
            self.assertLessEqual(len(notes), 500)
            self.assertIn("- A feature.", notes)
            self.assertNotIn("(#100)", notes)
            self.assertIn("- A bug.", notes)

            updated = fdroid.read_text(encoding="utf-8")
            self.assertIn("  - versionName: 1.3.0", updated)
            self.assertIn("    versionCode: 8", updated)
            self.assertIn("CurrentVersion: 1.3.0", updated)
            self.assertIn("CurrentVersionCode: 8", updated)
            self.assertIn("    commit: abcdef1234567890", updated)
            self.assertIn("  Verified for v1.2.3 (versionCode 7).", updated)

    def test_release_as_override_keeps_all_three_changes_consistent(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            gradle, changelog = self.make_files(tmp, "### Fixed\n- A fix.")
            fdroid = self.make_fdroid_metadata(root)
            fastlane = root / "changelogs"
            result = pr.prepare_release(
                gradle_file=gradle,
                changelog_file=changelog,
                bump="auto",
                pr_body="Release-As: 1.2.4",
                release_date="2026-12-19",
                fastlane_changelogs=fastlane,
                fdroid_metadata=fdroid,
            )
            self.assertEqual(result["version"], "1.2.4")
            self.assertEqual(result["version_code"], "8")
            self.assertIn("- A fix.", (fastlane / "8.txt").read_text(encoding="utf-8"))
            updated = fdroid.read_text(encoding="utf-8")
            self.assertIn("  - versionName: 1.2.4", updated)
            self.assertIn("    versionCode: 8", updated)
            self.assertIn("CurrentVersion: 1.2.4", updated)
            self.assertIn("CurrentVersionCode: 8", updated)

    def test_fastlane_changelog_truncates_at_bullet_boundary(self) -> None:
        long_notes = "### Changed\n" + "\n".join(
            f"- Change number {i} with a reasonably detailed description of what changed."
            for i in range(40)
        )
        text = pr.fastlane_changelog_text("1.3.0", long_notes)
        self.assertLessEqual(len(text), 500)
        self.assertTrue(text.startswith("- Change number 0"))
        self.assertTrue(all(line.startswith("- ") for line in text.splitlines()))

    def test_dry_run_does_not_write_fastlane_or_fdroid(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            gradle, changelog = self.make_files(tmp)
            fdroid = self.make_fdroid_metadata(root)
            original = fdroid.read_text(encoding="utf-8")
            fastlane = root / "changelogs"
            pr.prepare_release(
                gradle_file=gradle,
                changelog_file=changelog,
                bump="patch",
                release_date="2026-12-19",
                dry_run=True,
                fastlane_changelogs=fastlane,
                fdroid_metadata=fdroid,
            )
            self.assertFalse(fastlane.exists())
            self.assertEqual(fdroid.read_text(encoding="utf-8"), original)

    def test_update_requires_single_version_declarations(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            gradle, changelog = self.make_files(tmp)
            gradle.write_text(
                gradle_text() + 'versionName = "9.9.9"\n', encoding="utf-8"
            )
            with self.assertRaises(rv.ReleaseVersionError):
                pr.prepare_release(
                    gradle_file=gradle,
                    changelog_file=changelog,
                    bump="patch",
                    release_date="2026-12-19",
                )


class CommandLineTest(unittest.TestCase):
    def run_main(self, args: list) -> tuple:
        stdout = io.StringIO()
        stderr = io.StringIO()
        with contextlib.redirect_stdout(stdout), contextlib.redirect_stderr(stderr):
            code = pr.main(args)
        return code, stdout.getvalue(), stderr.getvalue()

    def test_cli_writes_outputs_and_notes(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            gradle = root / "build.gradle.kts"
            changelog = root / "CHANGELOG.md"
            notes = root / "notes.md"
            output = root / "github-output.txt"
            gradle.write_text(gradle_text("1.2.3", 7), encoding="utf-8")
            changelog.write_text(
                changelog_text("### Security\n- A fix."), encoding="utf-8"
            )
            code, stdout, stderr = self.run_main(
                [
                    "--gradle-file",
                    str(gradle),
                    "--changelog",
                    str(changelog),
                    "--bump",
                    "auto",
                    "--date",
                    "2026-12-19",
                    "--notes-file",
                    str(notes),
                    "--github-output",
                    str(output),
                ]
            )
            self.assertEqual(code, 0)
            self.assertEqual(stderr, "")
            self.assertIn("version=1.2.4", stdout)
            self.assertIn("version_code=8", stdout)
            self.assertIn("tag=v1.2.4", stdout)
            self.assertEqual(output.read_text(encoding="utf-8"), stdout)
            self.assertIn("### Security", notes.read_text(encoding="utf-8"))

    def test_cli_invalid_release_exits_nonzero(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            gradle = root / "build.gradle.kts"
            changelog = root / "CHANGELOG.md"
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
