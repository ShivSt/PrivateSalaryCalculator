# Releasing

This project follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and
[Semantic Versioning](https://semver.org/) (`MAJOR.MINOR.PATCH`).

## Branch model

- Ordinary feature and fix PRs target the `beta` integration branch; `main` is
  release-only.
- A release is prepared in a `beta` → `main` pull request. Pushes to either branch and
  pull requests targeting either branch run Android CI.
- After a release, merge `main` back into `beta` to keep the branches in sync. The
  automatic release workflow does this fast-forward automatically when possible and opens
  a sync PR otherwise.

## Version bump policy

The bump rule is implemented in [`scripts/release_version.py`](../scripts/release_version.py)
and shared by the automatic (`beta` → `main`) and manual release paths. Release changes
are applied by [`scripts/prepare_release.py`](../scripts/prepare_release.py). No GitHub labels are required to merge or release.

`app/build.gradle.kts` is the single source of truth for the version:

- `versionName` is a plain `MAJOR.MINOR.PATCH` version with no `v` prefix; the git tag is
  `vX.Y.Z`.
- `versionCode` increases by exactly 1 on every release and never changes on ordinary
  `beta` pushes.
- The About screen reads `versionName` through `BuildConfig.VERSION_NAME`, so no separate
  UI change is needed.

### Automatic bump rule (`beta` → `main`)

1. **Explicit override:** if the release PR body contains a line `Release-As: X.Y.Z`, that
   exact version is used. It must be greater than the current `versionName`; the `v`
   prefix is not allowed.
2. **Otherwise derive the bump from `## [Unreleased]` in `CHANGELOG.md`:**
   - `### Added`, `### Changed`, `### Deprecated` or `### Removed` → **minor** bump.
   - only `### Fixed` and/or `### Security` → **patch** bump.
   - when several headings are present, the highest bump wins (minor over patch).
3. `### Removed` never triggers a major bump automatically. For a breaking removal, add
   `Release-As: X.Y.Z` to the release PR or use the manual release path.
4. If `## [Unreleased]` has no recognized heading, the automatic bump fails instead of
   guessing.

Examples: `1.1.0` → `1.2.0` (minor), `1.2.0` → `1.2.1` (patch), `1.2.1` → `2.0.0`
(explicit `Release-As` or manual major).

The bump can be reproduced from `CHANGELOG.md` alone:

```bash
python3 scripts/release_version.py --bump auto
```

### Manual bump choice

Manual releases can choose a `patch`, `minor` or `major` bump, or an explicit `X.Y.Z`
version. Major bumps are only produced by the manual release path or an explicit
`Release-As` in the release PR.

## Release workflows

Both paths use the same scripts and follow the same order: prepare the version and
changelog, build and test, commit `chore(release): vX.Y.Z`, create an annotated tag
`vX.Y.Z` on that same commit, push the commit and tag to `main`, create the GitHub
Release with the debug APK and the new changelog section as release notes, and sync
`main` back into `beta`. Because the version bump, changelog and tag all point at the
same commit, the tag always matches what is built into the APK. A failed build stops the
run before any tag or GitHub Release is published.

### Automatic release (`beta` → `main` PR merged)

- Merge a release PR from `beta` into `main`. The **Android Release** workflow triggers
  only on that merged PR; ordinary pushes, pushes to `beta`, and the release commit
  itself do not trigger it.
- The PR body is checked for `Release-As: X.Y.Z`; otherwise the changelog headings decide
  the minor/patch bump as described above.
- The workflow updates `versionCode` (+1), `versionName` and `CHANGELOG.md`, then runs
  `./gradlew lintDebug assembleDebug testDebugUnitTest` before committing, tagging and
  publishing.
- A concurrency group prevents two releases from running at once.

### Manual release (`workflow_dispatch` from `main`)

- Go to **Actions → Android Release → Run workflow**, select the `main` branch, and set
  `bump` to `patch`, `minor`, `major`, or an explicit `X.Y.Z` (default `patch`).
- Optionally enable `dry_run` to prepare the changes, build/test and upload the APK
  artifact without committing, tagging or publishing.
- The manual path uses the same commit, changelog, tag and GitHub Release steps as the
  automatic path.

### Release commit and tag rules

- `versionCode`: increment by 1 for every release (never reuse or decrease it).
- `versionName`: set the new semantic version in
  [`app/build.gradle.kts`](../app/build.gradle.kts) (the workflow edits it for you).
- Move the `## [Unreleased]` entries in [`CHANGELOG.md`](../CHANGELOG.md) into a new
  heading with today's date (for example `## [1.2.0] - 2026-12-19`), keep the Keep a
  Changelog categories, and leave a fresh `## [Unreleased]` section at the top.
- Commit the changelog and version bump in a single commit
  `chore(release): vX.Y.Z`, then create an annotated tag on that same commit with
  `git tag -a vX.Y.Z -m "vX.Y.Z"`.
- Create the GitHub Release from the matching changelog section and upload the debug APK.

## Repository setup for releases

- `main` and `beta` are protected by rulesets that require the `build` check and a pull
  request (no release labels are used).
- The release workflow pushes the release commit/tag and the post-release sync with the
  `RELEASE_DEPLOY_KEY` repository secret (a write deploy key). The deploy key must be on
  the bypass list of both the `main` and `beta` rulesets. Rotate it by replacing the
  deploy key, updating the secret, and updating the ruleset bypass entry.
- The workflow uses `contents: write` and `pull-requests: write` permissions with the
  default `GITHUB_TOKEN` for the GitHub Release and fallback sync PR.

## Changelog convention

- Every user-visible change adds a bullet under `## [Unreleased]` in the same pull
  request, grouped under a Keep a Changelog heading (`Added`, `Changed`, `Deprecated`,
  `Removed`, `Fixed`, `Security`).
- Mention the issue or pull request number in parentheses where useful.
- Never rewrite released sections; record later corrections in a new release.
