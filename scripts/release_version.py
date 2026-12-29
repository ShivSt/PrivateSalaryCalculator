#!/usr/bin/env python3
"""Compute the next release version and versionCode for this repository (#69, #257).

The policy is documented in docs/RELEASING.md:

* `Release-As: X.Y.Z` in the release PR body overrides everything and must be
  greater than the current `versionName`.
* Otherwise every automatic release bumps only the patch (last) digit: X.Y.Z -> X.Y.(Z+1).
  Minor and major bumps are always explicit via `Release-As` or the manual release path.
* Manual releases pass `patch`, `minor`, `major` or an explicit `X.Y.Z`.
* `versionCode` always increments by exactly 1 per release.

The script only computes values; creating the release commit, tag and GitHub
Release is handled by the release workflows.
"""

from __future__ import annotations

import argparse
import os
import re
import sys
from pathlib import Path
from typing import Dict, Optional, Tuple

Version = Tuple[int, int, int]

SEMVER_RE = re.compile(r"^(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)$")
VERSION_NAME_RE = re.compile(r'^\s*versionName\s*=\s*"([^"]+)"\s*$', re.MULTILINE)
VERSION_CODE_RE = re.compile(r"^\s*versionCode\s*=\s*([0-9]+)\s*$", re.MULTILINE)
RELEASE_AS_RE = re.compile(r"^[ \t]*Release-As:[ \t]*(.*?)[ \t]*$", re.MULTILINE)


class ReleaseVersionError(ValueError):
    """Raised when the release inputs cannot produce a valid next version."""


def parse_semver(value: str) -> Version:
    """Parse a strict MAJOR.MINOR.PATCH version without a leading `v`."""
    if not SEMVER_RE.match(value):
        raise ReleaseVersionError(
            f"Invalid version '{value}': expected MAJOR.MINOR.PATCH without a leading 'v'"
        )
    major, minor, patch = (int(part) for part in value.split("."))
    return major, minor, patch


def format_semver(version: Version) -> str:
    return ".".join(str(part) for part in version)


def read_gradle_version(gradle_file: Path) -> Tuple[Version, int]:
    """Read the current versionName and versionCode from app/build.gradle.kts."""
    text = gradle_file.read_text(encoding="utf-8")
    names = VERSION_NAME_RE.findall(text)
    codes = VERSION_CODE_RE.findall(text)
    if len(names) != 1:
        raise ReleaseVersionError(
            f"{gradle_file}: expected exactly one versionName declaration, found {len(names)}"
        )
    if len(codes) != 1:
        raise ReleaseVersionError(
            f"{gradle_file}: expected exactly one versionCode declaration, found {len(codes)}"
        )
    return parse_semver(names[0]), int(codes[0])


def bump_version(current: Version, level: str) -> Version:
    major, minor, patch = current
    if level == "major":
        return major + 1, 0, 0
    if level == "minor":
        return major, minor + 1, 0
    if level == "patch":
        return major, minor, patch + 1
    raise ReleaseVersionError(f"Unknown bump level '{level}'")


def extract_release_as(pr_body: str) -> Optional[str]:
    """Return the explicit Release-As version from a PR body, if present."""
    values = [value.strip() for value in RELEASE_AS_RE.findall(pr_body or "")]
    if not values:
        return None
    if any(not value for value in values):
        raise ReleaseVersionError("Release-As must be followed by X.Y.Z")
    if len(set(values)) > 1:
        raise ReleaseVersionError(
            "Release-As appears multiple times with different versions: "
            + ", ".join(sorted(set(values)))
        )
    return values[0]


def next_explicit_version(current: Version, explicit: str) -> Version:
    candidate = parse_semver(explicit)
    if candidate <= current:
        raise ReleaseVersionError(
            f"Explicit version {explicit} must be greater than current version "
            f"{format_semver(current)}"
        )
    return candidate


def compute_release(
    current: Version,
    current_code: int,
    bump: str = "auto",
    pr_body: str = "",
) -> Dict[str, str]:
    """Compute the next release values according to the #257 policy."""
    if bump == "auto":
        release_as = extract_release_as(pr_body)
        next_version = (
            next_explicit_version(current, release_as)
            if release_as is not None
            else bump_version(current, "patch")
        )
    elif bump in ("major", "minor", "patch"):
        next_version = bump_version(current, bump)
    elif SEMVER_RE.match(bump):
        next_version = next_explicit_version(current, bump)
    else:
        raise ReleaseVersionError(
            f"Invalid bump '{bump}': expected auto, major, minor, patch or X.Y.Z"
        )

    version = format_semver(next_version)
    next_code = current_code + 1
    return {
        "version": version,
        "version_code": str(next_code),
        "tag": f"v{version}",
        "previous_version": format_semver(current),
        "previous_version_code": str(current_code),
    }


def output_lines(result: Dict[str, str]) -> list:
    keys = [
        "version",
        "version_code",
        "tag",
        "previous_version",
        "previous_version_code",
    ]
    return [f"{key}={result[key]}" for key in keys]


def main(argv: Optional[list] = None) -> int:
    parser = argparse.ArgumentParser(
        description="Compute the next release versionName and versionCode (#69, #257)."
    )
    parser.add_argument(
        "--gradle-file",
        default="app/build.gradle.kts",
        help="Path to app/build.gradle.kts (default: %(default)s)",
    )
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
        "--github-output",
        default=None,
        help="Also append key=value outputs to this file (for $GITHUB_OUTPUT)",
    )
    args = parser.parse_args(argv)

    try:
        current, current_code = read_gradle_version(Path(args.gradle_file))
        pr_body = args.pr_body if args.pr_body is not None else os.environ.get("PR_BODY", "")
        result = compute_release(
            current=current,
            current_code=current_code,
            bump=args.bump,
            pr_body=pr_body,
        )
    except (OSError, ReleaseVersionError) as error:
        print(f"error: {error}", file=sys.stderr)
        return 1

    lines = output_lines(result)
    for line in lines:
        print(line)
    if args.github_output:
        with open(args.github_output, "a", encoding="utf-8", newline="\n") as stream:
            stream.write("\n".join(lines) + "\n")
    return 0


if __name__ == "__main__":
    sys.exit(main())
