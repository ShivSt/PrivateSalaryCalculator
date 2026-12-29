#!/usr/bin/env python3
"""Apply the #257 release bump to the Gradle version, CHANGELOG and store metadata (#70/#71).

This script is used by the automatic and manual release workflows. It:

* computes the next version and versionCode with `release_version.py`;
* updates `app/build.gradle.kts`;
* moves the `## [Unreleased]` entries to `## [X.Y.Z] - YYYY-MM-DD`;
* writes the new changelog section to a release-notes file.

It does not commit, tag or publish; the workflow does that after building and
testing the prepared release.
"""

from __future__ import annotations

import argparse
import datetime
import os
import re
import sys
from pathlib import Path
from typing import Dict, Optional

import release_version as rv

VERSION_NAME_LINE_RE = re.compile(
    r'^(\s*versionName\s*=\s*")([^"]+)(")', re.MULTILINE
)
VERSION_CODE_LINE_RE = re.compile(r"^(\s*versionCode\s*=\s*)([0-9]+)(\s*)$", re.MULTILINE)
FDROID_VERSION_NAME_RES = (
    re.compile(r"^(\s*-\s*versionName:\s*)\S+(\s*)$", re.MULTILINE),
    re.compile(r"^(CurrentVersion:\s*)\S+(\s*)$", re.MULTILINE),
)
FDROID_VERSION_CODE_RES = (
    re.compile(r"^(\s*versionCode:\s*)[0-9]+(\s*)$", re.MULTILINE),
    re.compile(r"^(CurrentVersionCode:\s*)[0-9]+(\s*)$", re.MULTILINE),
)
MAX_FASTLANE_CHANGELOG_CHARS = 500
UNRELEASED_RE = re.compile(r"^## \[Unreleased\][ \t]*$", re.MULTILINE)
NEXT_H2_RE = re.compile(r"^## ", re.MULTILINE)


def _replace_single(
    pattern: re.Pattern,
    text: str,
    replacement,
    description: str,
) -> str:
    matches = list(pattern.finditer(text))
    if len(matches) != 1:
        raise rv.ReleaseVersionError(
            f"Expected exactly one {description}, found {len(matches)}"
        )
    match = matches[0]
    return text[: match.start()] + replacement(match) + text[match.end():]


def update_gradle_version(text: str, version: str, version_code: int) -> str:
    """Update the versionName and versionCode declarations in app/build.gradle.kts."""
    text = _replace_single(
        VERSION_NAME_LINE_RE,
        text,
        lambda match: f'{match.group(1)}{version}{match.group(3)}',
        "versionName declaration",
    )
    return _replace_single(
        VERSION_CODE_LINE_RE,
        text,
        lambda match: f"{match.group(1)}{version_code}{match.group(3)}",
        "versionCode declaration",
    )


def update_changelog(text: str, version: str, release_date: str) -> tuple:
    """Move [Unreleased] entries into a dated release section.

    Returns (new_changelog, release_notes).
    """
    match = UNRELEASED_RE.search(text)
    if match is None:
        raise rv.ReleaseVersionError("CHANGELOG.md is missing a '## [Unreleased]' section")

    next_section = NEXT_H2_RE.search(text, match.end())
    body_end = next_section.start() if next_section is not None else len(text)
    body = text[match.end():body_end].strip()

    prefix = text[: match.end()].rstrip()
    suffix = text[body_end:].lstrip("\n")
    # An empty [Unreleased] is allowed: it produces a version heading with no release notes.
    if body:
        new_changelog = f"{prefix}\n\n## [{version}] - {release_date}\n\n{body}\n"
    else:
        new_changelog = f"{prefix}\n\n## [{version}] - {release_date}\n"
    if suffix:
        new_changelog += f"\n{suffix}"
    return new_changelog, f"{body}\n" if body else ""


def fastlane_changelog_text(version: str, notes: str) -> str:
    """Build a <=500-char store changelog from the release notes' bullet lines."""
    bullets = []
    for line in notes.splitlines():
        stripped = line.strip()
        if not stripped.startswith("- "):
            continue
        bullet = re.sub(r"\s*\(#\d+\)(?=\.?\s*$)", "", stripped[2:].strip())
        if bullet:
            bullets.append(f"- {bullet}")
    chosen = []
    for bullet in bullets:
        candidate = "\n".join(chosen + [bullet])
        if len(candidate) > MAX_FASTLANE_CHANGELOG_CHARS:
            break
        chosen.append(bullet)
    if not chosen:
        return f"Release {version} - see CHANGELOG.md for details."
    return "\n".join(chosen)


def update_fdroid_metadata(text: str, version: str, version_code: int) -> str:
    """Update the structured version lines in .fdroid.yml without touching notes or commit."""
    for pattern in FDROID_VERSION_NAME_RES:
        if len(pattern.findall(text)) != 1:
            raise rv.ReleaseVersionError(f"Expected exactly one {pattern.pattern} in .fdroid.yml")
        text = pattern.sub(lambda match: f"{match.group(1)}{version}{match.group(2)}", text)
    for pattern in FDROID_VERSION_CODE_RES:
        if len(pattern.findall(text)) != 1:
            raise rv.ReleaseVersionError(f"Expected exactly one {pattern.pattern} in .fdroid.yml")
        text = pattern.sub(lambda match: f"{match.group(1)}{version_code}{match.group(2)}", text)
    return text


def prepare_release(
    gradle_file: Path,
    changelog_file: Path,
    bump: str = "auto",
    pr_body: str = "",
    release_date: Optional[str] = None,
    dry_run: bool = False,
    notes_file: Optional[Path] = None,
    fastlane_changelogs: Optional[Path] = None,
    fdroid_metadata: Optional[Path] = None,
) -> Dict[str, str]:
    """Compute and apply a release; returns the version outputs plus notes."""
    gradle_text = gradle_file.read_text(encoding="utf-8")
    changelog_text = changelog_file.read_text(encoding="utf-8")
    current, current_code = rv.read_gradle_version(gradle_file)
    result = rv.compute_release(
        current=current,
        current_code=current_code,
        bump=bump,
        pr_body=pr_body,
    )

    date = release_date or datetime.datetime.now(datetime.timezone.utc).date().isoformat()
    if not re.match(r"^[0-9]{4}-[0-9]{2}-[0-9]{2}$", date):
        raise rv.ReleaseVersionError(f"Invalid release date '{date}': expected YYYY-MM-DD")

    next_gradle = update_gradle_version(
        gradle_text, result["version"], int(result["version_code"])
    )
    next_changelog, notes = update_changelog(
        changelog_text, result["version"], date
    )

    fastlane_path = (
        fastlane_changelogs / f"{result['version_code']}.txt"
        if fastlane_changelogs is not None
        else None
    )
    updated_fdroid = (
        update_fdroid_metadata(
            fdroid_metadata.read_text(encoding="utf-8"),
            result["version"],
            int(result["version_code"]),
        )
        if fdroid_metadata is not None
        else None
    )

    if not dry_run:
        gradle_file.write_text(next_gradle, encoding="utf-8")
        changelog_file.write_text(next_changelog, encoding="utf-8")
        if fastlane_path is not None:
            fastlane_changelogs.mkdir(parents=True, exist_ok=True)
            fastlane_path.write_text(
                fastlane_changelog_text(result["version"], notes),
                encoding="utf-8",
            )
        if updated_fdroid is not None:
            fdroid_metadata.write_text(updated_fdroid, encoding="utf-8")
    if notes_file is not None:
        notes_file.write_text(notes, encoding="utf-8")

    result = dict(result)
    result["release_date"] = date
    result["notes"] = notes
    if fastlane_path is not None:
        result["fastlane_changelog"] = str(fastlane_path)
    return result


def main(argv: Optional[list] = None) -> int:
    parser = argparse.ArgumentParser(
        description="Prepare the release version bump and changelog (#70/#71)."
    )
    parser.add_argument("--gradle-file", default="app/build.gradle.kts")
    parser.add_argument("--changelog", default="CHANGELOG.md")
    parser.add_argument(
        "--bump",
        default="auto",
        help="auto (PR body Release-As or patch), patch, minor, major, or X.Y.Z",
    )
    parser.add_argument(
        "--pr-body",
        default=None,
        help="Release PR body for Release-As detection (default: $PR_BODY)",
    )
    parser.add_argument(
        "--date",
        default=None,
        help="Release date in YYYY-MM-DD (default: current UTC date)",
    )
    parser.add_argument(
        "--notes-file",
        default=None,
        help="Write the new changelog section to this file for GitHub Release notes",
    )
    parser.add_argument(
        "--fastlane-changelogs",
        default=None,
        help="Directory for the Fastlane changelog <versionCode>.txt generated from the release notes",
    )
    parser.add_argument(
        "--fdroid-metadata",
        default=None,
        help="Path to .fdroid.yml whose structured version lines are updated with the new release",
    )
    parser.add_argument(
        "--github-output",
        default=None,
        help="Append key=value outputs to this file (for $GITHUB_OUTPUT)",
    )
    parser.add_argument(
        "--dry-run",
        action="store_true",
        help="Validate and write release notes without modifying the version or changelog",
    )
    args = parser.parse_args(argv)

    try:
        pr_body = args.pr_body if args.pr_body is not None else os.environ.get("PR_BODY", "")
        result = prepare_release(
            gradle_file=Path(args.gradle_file),
            changelog_file=Path(args.changelog),
            bump=args.bump,
            pr_body=pr_body,
            release_date=args.date,
            dry_run=args.dry_run,
            notes_file=Path(args.notes_file) if args.notes_file else None,
            fastlane_changelogs=Path(args.fastlane_changelogs) if args.fastlane_changelogs else None,
            fdroid_metadata=Path(args.fdroid_metadata) if args.fdroid_metadata else None,
        )
    except (OSError, rv.ReleaseVersionError) as error:
        print(f"error: {error}", file=sys.stderr)
        return 1

    lines = rv.output_lines(result)
    for line in lines:
        print(line)
    if args.github_output:
        with open(args.github_output, "a", encoding="utf-8", newline="\n") as stream:
            stream.write("\n".join(lines) + "\n")
    return 0


if __name__ == "__main__":
    sys.exit(main())
