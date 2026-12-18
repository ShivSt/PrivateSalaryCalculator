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

## Release checklist

1. Make sure the release PR (or `main` after a manual merge) is green in CI
   (`./gradlew lintDebug assembleDebug testDebugUnitTest`).
2. Update [`CHANGELOG.md`](../CHANGELOG.md): move the entries under `## [Unreleased]` into
   a new version heading with today's date (for example `## [1.2.0] - 2026-12-18`), keep
   the Keep a Changelog categories (`Added`, `Changed`, `Deprecated`, `Removed`, `Fixed`,
   `Security`), and leave a fresh `## [Unreleased]` section at the top.
3. Bump the app version in [`app/build.gradle.kts`](../app/build.gradle.kts):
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
