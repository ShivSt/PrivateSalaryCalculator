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
`workflow_dispatch`. It is split into two visible stages on `ubuntu-latest`, each with a
30-minute timeout:

1. **`test`** runs the release version-bump policy tests
   (`python3 -m unittest discover -s scripts -p "test_*.py"`), sets up JDK 21 (Temurin),
   Gradle via `gradle/actions/setup-gradle` and the Android SDK via
   `android-actions/setup-android`, then runs `./gradlew testDebugUnitTest`. That covers
   the JVM logic tests plus Robolectric Compose UI smoke tests for entering a CTC (take-home
   appears), switching tax regime (tax updates) and changing the theme. Test reports are
   uploaded even on failure.
2. **`build`** runs after `test` (`needs: test`) and fails immediately if the `test` stage
   did not succeed. It runs `./gradlew lintDebug assembleDebug assembleRelease` — Android
   lint, the debug APK and an unsigned minified release APK (which exercises R8 and
   resource shrinking without needing signing secrets) — then checks that
   `PrivateSalaryCalc-debug.apk` and `PrivateSalaryCalc-unsigned.apk` were produced.

CI uses the committed Gradle wrapper (9.9.4) through `./gradlew`; it does not install a
separate Gradle version, so no wrapper or Gradle setup is required locally. Superseded
runs for the same pull request are cancelled automatically. Both the `main` and `beta`
rulesets require the `build` check to pass before a pull request can merge (see
[Branch protection](#branch-protection)); because `build` fails whenever `test` fails,
both stages gate merging.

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

Both paths use the same scripts and follow the same order, shown as two visible jobs in
the workflow: prepare the version and changelog, build, test and sign the release, verify
the signed APK with `apksigner`, commit `chore(release): vX.Y.Z`, create an annotated tag
`vX.Y.Z` on that same commit, push the commit and tag to `main`, attest the APK's build
provenance, append its SHA-256 to the release notes, create the GitHub Release
with the signed release APK and the new changelog section as release notes, and sync
`main` back into `beta`. Because the version bump, changelog and tag all point at the same
commit, the tag always matches what is built into the APK. A failed signing, verification
or build stops the run before any tag or GitHub Release is published.

The workflow stages are:

- **`build`** runs in the protected `release-android` GitHub Environment, requires the
  four signing secrets described in [Release signing](#release-signing), prepares the
  version and changelog, runs `./gradlew lintDebug testDebugUnitTest assembleRelease`,
  verifies the signed APK, uploads the `PrivateSalaryCalc` APK artifact and a
  `release-metadata` artifact (prepared `app/build.gradle.kts`, `CHANGELOG.md` and release
  notes), and always removes the decoded keystore. Releases use `assembleRelease`, so R8
  minification and resource shrinking run with the rules in
  [`app/proguard-rules.pro`](../app/proguard-rules.pro).
- **`release`** runs after `build` (`needs: build`) and is skipped for a dry run. It
  downloads the artifacts, applies the prepared version and changelog, commits, tags and
  pushes to `main`, attests the APK's build provenance, appends its SHA-256 to the
  release notes, creates the GitHub Release and syncs `main` back into `beta`. The
  attestation permissions (`attestations: write`, `id-token: write`) are granted to this
  job only.

Both jobs use the `release-android` environment, so the `main`-only deployment branch
policy applies to publishing as well as signing.

### Automatic release (`beta` → `main` PR merged)

- Merge a release PR from `beta` into `main`. The merge creates a push to `main`, which
  triggers **Android Release** on `refs/heads/main`; pushes to `beta` and pull request
  events never trigger it. A `push` trigger is required because the protected
  `release-android` environment only allows `main`, while `pull_request` runs use the PR
  merge ref (`refs/pull/N/merge`) and are rejected before the job starts.
- The workflow reads the merged PR body and checks it for `Release-As: X.Y.Z`; otherwise
  the changelog headings decide the minor/patch bump as described above.
- The workflow updates `versionCode` (+1), `versionName` and `CHANGELOG.md`, then runs
  `./gradlew lintDebug testDebugUnitTest assembleRelease`, verifies
  `app/build/outputs/apk/release/PrivateSalaryCalc.apk` with `apksigner verify --verbose
  --print-certs`, and only then commits, tags and publishes.
- A concurrency group prevents two releases from running at once.
- Pushing the release commit (`chore(release): vX.Y.Z`) back to `main` starts one extra
  Android Release run. The `build` job skips pushes whose head commit starts with
  `chore(release): `, so that run skips `build` and `release`, creates no duplicate tag or
  release, and does not consume a runner.

### Manual release (`workflow_dispatch` from `main`)

- Go to **Actions → Android Release → Run workflow**, select the `main` branch, and set
  `bump` to `patch`, `minor`, `major`, or an explicit `X.Y.Z` (default `patch`).
- Optionally enable `dry_run` to prepare the changes, build, test, sign, verify and
  upload the signed APK artifact without committing, tagging or publishing.
- The manual path uses the same commit, changelog, tag and GitHub Release steps as the
  automatic path; a non-dry-run manual release also has the skipped follow-up run from
  its release commit push.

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
- Create the GitHub Release from the matching changelog section and upload the signed
  release APK (`PrivateSalaryCalc.apk`).
- The project is GPL-3.0-or-later: keep the license notice in the release notes and link
  both the [`LICENSE`](../LICENSE) file and the source tag whenever the license or its
  notices change.

## Downloading a release

Every published release is listed on the [Releases page](https://github.com/ShivSt/PrivateSalaryCalculator/releases)
and the [latest release](https://github.com/ShivSt/PrivateSalaryCalculator/releases/latest):

- The tag is `vX.Y.Z` and the release notes are the matching `CHANGELOG.md` section.
- The single asset is `PrivateSalaryCalc.apk`, built with `./gradlew assembleRelease` (R8
  minification and resource shrinking enabled) and signed with the project's release
  keystore. It is not debug-signed and is not distributed through Google Play. The filename
  intentionally omits the version because each release's assets are scoped to its tag.
- Verify the signing certificate locally with
  `apksigner verify --verbose --print-certs PrivateSalaryCalc.apk` (from Android SDK
  build-tools). Its SHA-256 digest should match the **Signing certificate SHA-256** line
  at the end of the release notes.
- Verify the build provenance and checksum:
  - `gh attestation verify PrivateSalaryCalc.apk -R ShivSt/PrivateSalaryCalculator`
    checks that the APK was produced by this repository's release workflow.
  - `sha256sum PrivateSalaryCalc.apk` (or `certutil -hashfile PrivateSalaryCalc.apk SHA256`
    on Windows) should match the **APK SHA-256** line at the end of the release notes.
- On a device, download `PrivateSalaryCalc.apk` from the release's **Assets**, open it and
  allow installation from the browser or file manager when prompted (Android 7.0 / API 24
  or newer). From a computer with `adb`, run `adb install -r PrivateSalaryCalc.apk`.
- To install and auto-update from these releases, add
  `https://github.com/ShivSt/PrivateSalaryCalculator` in
  [Obtainium](https://github.com/ImranR98/Obtainium).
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

### Release signing

Release builds are signed with a project-owned release keystore. Signing material is
never committed: [`.gitignore`](../.gitignore) excludes `*.jks`, `*.keystore`, `*.p12`,
`*.pfx` and `keystore.properties`.

#### Create the keystore (maintainer, once)

Generate the keystore outside this repository and back up the file and passwords in a
password manager plus an encrypted offline copy. Losing the keystore means you cannot
sign an update that installs over an existing release; anyone with the keystore and
passwords can sign builds as this app.

```powershell
New-Item -ItemType Directory -Force "$env:USERPROFILE\.android-keystores" | Out-Null
keytool -genkeypair -v `
  -keystore "$env:USERPROFILE\.android-keystores\salarycalc-release.jks" `
  -storetype PKCS12 `
  -alias salarycalc `
  -keyalg RSA -keysize 4096 -validity 10000
```

`keytool` asks for the keystore password interactively (not on the command line). With
`PKCS12` that same password is used for the key. Answer the certificate identity prompts
(they are visible in the certificate), then record the alias (`salarycalc`) and password
in your password manager.

#### Configure the GitHub Environment secrets

The release job declares `environment: release-android`, so the signing secrets live on
that environment rather than at repository level. Configure it under
**Settings → Environments → release-android**:

- Under **Deployment branches and tags**, choose **Selected branches and tags** and add
  only the `main` branch. Both a merged `beta` → `main` release PR and a manual dispatch
  from `main` run with `refs/heads/main`. Uncheck **Allow administrators to bypass
  configured protection rules** so no other branch can reach the signing secrets.
- Optionally add **Required reviewers** if you want to approve each release run.
- Add four **Environment secrets**:

| Secret | Value |
| --- | --- |
| `RELEASE_KEYSTORE_BASE64` | Base64 of the `.jks` file, single line |
| `RELEASE_STORE_PASSWORD` | Keystore password |
| `RELEASE_KEY_ALIAS` | `salarycalc` |
| `RELEASE_KEY_PASSWORD` | Key password (same as the store password for PKCS12) |

Generate the base64 without writing it into the repository:

```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("$env:USERPROFILE\.android-keystores\salarycalc-release.jks")) | Set-Clipboard
```

```bash
base64 < "$HOME/.android-keystores/salarycalc-release.jks" | tr -d '\n'
```

`RELEASE_KEYSTORE_PATH` is not a GitHub secret: the workflow decodes
`RELEASE_KEYSTORE_BASE64` into `$RUNNER_TEMP/release.keystore` with `umask 077`, exports
that path as `RELEASE_KEYSTORE_PATH`, and removes the file in an `if: always()` cleanup
step. A preflight step fails with a clear error listing any missing secret names before
anything is built.

#### How signing and verification work

- [`app/build.gradle.kts`](../app/build.gradle.kts) reads `RELEASE_KEYSTORE_PATH`,
  `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS` and `RELEASE_KEY_PASSWORD` from the
  environment.
- When all four are present, it creates `signingConfigs.release` and attaches it to the
  `release` build type, producing `app/build/outputs/apk/release/PrivateSalaryCalc.apk`.
- When none are present, the release build stays unsigned
  (`app/build/outputs/apk/release/PrivateSalaryCalc-unsigned.apk`), which is what Android
  CI's `assembleRelease` step builds. A partial set fails configuration and names the
  missing variables.
- `androidComponents.onVariants` sets the APK output filenames: signed release
  `PrivateSalaryCalc.apk`, unsigned release `PrivateSalaryCalc-unsigned.apk`, and debug
  `PrivateSalaryCalc-debug.apk`. No filename includes the version or tag.
- The release workflow runs `./gradlew lintDebug testDebugUnitTest assembleRelease` with
  R8 minification and resource shrinking, then verifies the APK with
  `apksigner verify --verbose --print-certs` before uploading the `PrivateSalaryCalc`
  artifact and attaching `PrivateSalaryCalc.apk` to the GitHub Release. If signing or
  verification fails, the run stops before any commit, tag or release is created.
- The verification step reads the signer certificate's SHA-256 digest from `apksigner`,
  and the release job adds it (colon-separated, uppercase) to the release notes, so
  users can compare it with `apksigner verify --print-certs` on their download.
- [`app/proguard-rules.pro`](../app/proguard-rules.pro) holds the R8 rules. Add narrow
  keep rules there only if a release build surfaces a minification problem; do not
  disable obfuscation.

#### Local signed build

Set the four environment variables in your shell (do not commit them), then run
`assembleRelease` and verify the APK:

```powershell
$env:RELEASE_KEYSTORE_PATH = "$env:USERPROFILE\.android-keystores\salarycalc-release.jks"
$env:RELEASE_STORE_PASSWORD = "<keystore-password>"
$env:RELEASE_KEY_ALIAS = "salarycalc"
$env:RELEASE_KEY_PASSWORD = "<key-password>"
.\gradlew.bat assembleRelease

& "$env:LOCALAPPDATA\Android\Sdk\build-tools\<version>\apksigner.bat" verify --verbose --print-certs `
  app\build\outputs\apk\release\PrivateSalaryCalc.apk
```

Close the shell afterwards so the variables are not left in the environment.

#### Key rotation and loss

Android only installs an update signed with the same key. Keep the keystore and passwords
backed up for the lifetime of the app. Rotating to a new key (or losing the old one)
requires a fresh install identity — users must uninstall the old app before installing
the newly signed APK. Update all four environment secrets together, then run a release
to verify the new certificate. Releases up to v1.2.0 were debug-signed.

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
