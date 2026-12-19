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

## Continuous integration

[`.github/workflows/android.yml`](../.github/workflows/android.yml) (**Android CI**) runs
on pushes to `main` and `beta`, on pull requests targeting either branch, and on manual
`workflow_dispatch`. The single `build` job runs on `ubuntu-latest` with a 30-minute
timeout and:

1. Runs the release version-bump policy tests:
   `python3 -m unittest discover -s scripts -p "test_*.py"`.
2. Sets up JDK 17 (Temurin), Gradle via `gradle/actions/setup-gradle`, and the Android SDK
   via `android-actions/setup-android`.
3. Runs `./gradlew lintDebug assembleDebug testDebugUnitTest`.

CI uses the committed Gradle wrapper (9.9.4) through `./gradlew`; it does not install a
separate Gradle version, so no wrapper or Gradle setup is required locally. Superseded
runs for the same pull request are cancelled automatically. Both the `main` and `beta`
rulesets require the `build` check to pass before a pull request can merge (see
[Branch protection](#branch-protection)).

The README shows GitHub Actions workflow badges for **Android CI** and **Android Release**:

- `https://github.com/ShivSt/PrivateSalaryCalculator/actions/workflows/android.yml/badge.svg`
- `https://github.com/ShivSt/PrivateSalaryCalculator/actions/workflows/release.yml/badge.svg`

## Version bump policy

The bump rule is implemented in [`scripts/release_version.py`](../scripts/release_version.py)
and shared by the automatic (`beta` → `main`) and manual release paths. Release changes
are applied by [`scripts/prepare_release.py`](../scripts/prepare_release.py). No GitHub labels are required to merge or release.

`app/build.gradle.kts` is the single source of truth for the version:

- `versionName` is a plain `MAJOR.MINOR.PATCH` version with no `v` prefix; the git tag is
  `vX.Y.Z`.
- `versionCode` increases by exactly 1 on every release and never changes on ordinary
  `beta` pushes.
- The About section of Settings reads `versionName` through `BuildConfig.VERSION_NAME`, so
  no separate UI change is needed.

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

## Downloading a release

Every published release is listed on the [Releases page](https://github.com/ShivSt/PrivateSalaryCalculator/releases)
and the [latest release](https://github.com/ShivSt/PrivateSalaryCalculator/releases/latest):

- The tag is `vX.Y.Z` and the release notes are the matching `CHANGELOG.md` section.
- The single asset is `app-debug.apk`, built with `./gradlew assembleDebug` by the release
  workflow. It is debug-signed because release signing is not configured yet
  ([#38](https://github.com/ShivSt/PrivateSalaryCalculator/issues/38)) and is not
  distributed through Google Play.
- On a device, download `app-debug.apk` from the release's **Assets**, open it and allow
  installation from the browser or file manager when prompted (Android 7.0 / API 24 or
  newer). From a computer with `adb`, run `adb install -r app-debug.apk`.
- Confirm the installed version under **Settings → About**.

## Repository setup for releases

### Branch protection

`main` and `beta` are protected by GitHub rulesets (`main branch push` and
`beta branch push`) that require a pull request and the **`build`** status check from
**Android CI** to pass before merging, so failing lint, build or tests block merges. No
release labels are used. To enable or recreate the protection on a fork:

1. Open **Settings → Rules → Rulesets** and edit (or create) a ruleset targeting `main`;
   set enforcement to **Active**.
2. Enable **Require a pull request before merging**.
3. Enable **Require status checks to pass**, then add **`build`** from the **Android CI**
   workflow as a required check. Keep this name in sync with the job name in
   `.github/workflows/android.yml`.
4. Save the ruleset and repeat for a ruleset targeting `beta`.

### Release deploy key

- The release workflow pushes the release commit/tag and the post-release sync with the
  `RELEASE_DEPLOY_KEY` repository secret (a write deploy key). Add the deploy key as a
  bypass actor on both the `main` and `beta` rulesets so those automated pushes are
  allowed; ordinary changes still need a pull request with a green `build` check. Rotate
  it by replacing the deploy key, updating the secret, and updating the ruleset bypass
  entry.
- The workflow uses `contents: write` and `pull-requests: write` permissions with the
  default `GITHUB_TOKEN` for the GitHub Release and fallback sync PR.
- The README workflow badges need no extra configuration; they read the public GitHub
  Actions status for `android.yml` and `release.yml`.

## Changelog convention

- Every user-visible change adds a bullet under `## [Unreleased]` in the same pull
  request, grouped under a Keep a Changelog heading (`Added`, `Changed`, `Deprecated`,
  `Removed`, `Fixed`, `Security`).
- Mention the issue or pull request number in parentheses where useful.
- Never rewrite released sections; record later corrections in a new release.
