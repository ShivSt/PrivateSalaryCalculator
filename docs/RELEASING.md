# Releasing

This project follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and
[Semantic Versioning](https://semver.org/) (`MAJOR.MINOR.PATCH`).

## Branch model

- Ordinary feature and fix PRs target the `beta` integration branch; `main` is
  release-only.
- A release is prepared in a `beta` → `main` pull request. Both pushes to either branch
  and pull requests targeting either branch run Android CI.
- After a release, merge `main` back into `beta` to keep the branches in sync.
- The checklist below is the current manual release process.

## Version bump policy

The bump rule is implemented in [`scripts/release_version.py`](../scripts/release_version.py)
and shared by the automatic (`beta` → `main`) and manual release paths. No GitHub labels
are required to merge or release.

`app/build.gradle.kts` is the single source of truth for the version:

- `versionName` is a plain `MAJOR.MINOR.PATCH` version with no `v` prefix; the git tag is
  `vX.Y.Z`.
- `versionCode` increases by exactly 1 on every release and never changes on ordinary
  `beta` pushes.
- The About screen reads `versionName` through `BuildConfig.VERSION_NAME`.

### Automatic release (`beta` → `main`)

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

### Manual release

Manual releases can choose a `patch`, `minor` or `major` bump, or an explicit `X.Y.Z`
version. Major bumps are only produced by the manual release path or an explicit
`Release-As` in the release PR.

## Release checklist

1. Make sure the release PR (or `main` after a manual merge) is green in CI
   (`./gradlew lintDebug assembleDebug testDebugUnitTest`).
2. Update [`CHANGELOG.md`](../CHANGELOG.md): move the entries under `## [Unreleased]` into
   a new version heading with today's date (for example `## [1.2.0] - 2026-12-18`), keep
   the Keep a Changelog categories (`Added`, `Changed`, `Deprecated`, `Removed`, `Fixed`,
   `Security`), and leave a fresh `## [Unreleased]` section at the top.
3. Bump the app version in [`app/build.gradle.kts`](../app/build.gradle.kts) using the
   version bump policy above:
   - `versionCode`: increment by 1 for every release (never reuse or decrease it).
   - `versionName`: set the new semantic version (for example `1.2.0`).
   - The About screen reads this value from `BuildConfig.VERSION_NAME`, so no separate UI
     change is needed.
4. Commit the changelog and the version bump in a single commit, for example:

   ```bash
   git commit -am "Release v1.2.0"
   ```

5. Tag that same commit with an annotated tag and push the commit and tag together:

   ```bash
   git tag -a v1.2.0 -m "v1.2.0"
   git push origin main v1.2.0
   ```

   The changelog entry, the `versionCode`/`versionName` bump and the tag therefore all
   point at the same commit, so the tag always matches what is built into the APK.

6. Run the **Android Release** workflow (Actions → Android Release → Run workflow) with the
   tag (for example `v1.2.0`). The workflow builds the debug APK and publishes a GitHub
   Release. Keep the GitHub release notes in sync with the matching `CHANGELOG.md`
   section, or paste that section in as the release description.

## Changelog convention

- Every user-visible change adds a bullet under `## [Unreleased]` in the same pull
  request, grouped under a Keep a Changelog heading (`Added`, `Changed`, `Deprecated`,
  `Removed`, `Fixed`, `Security`).
- Mention the issue or pull request number in parentheses where useful.
- Never rewrite released sections; record later corrections in a new release.
