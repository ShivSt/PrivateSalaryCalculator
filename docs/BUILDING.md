# Building the app

There is **no compiler bundled in this repo** — you build it with the standard Android
toolchain. For a short overview see the [README](../README.md); for the full release
process see [Releasing](RELEASING.md).

## Option A — Android Studio (recommended, easiest)

1. Install [Android Studio](https://developer.android.com/studio) (Ladybug or newer).
2. **File → Open** → select this folder.
3. Let it sync — Android Studio uses the committed Gradle wrapper (9.9.4) and
   downloads the Android SDK components automatically.
4. Press **Run ▶** with an emulator or a connected device.

## Option B — Command line

Requires JDK 17 and the Android SDK (set `ANDROID_HOME`). The Gradle wrapper is committed,
so no separate Gradle installation is needed:

```bash
# build a debug APK
./gradlew assembleDebug

# build a release APK (signed when the RELEASE_* signing variables are set;
# see RELEASING.md#release-signing)
./gradlew assembleRelease

# run the JVM unit tests (tax logic + Compose UI smoke tests)
./gradlew testDebugUnitTest

# check Kotlin formatting/style
./gradlew ktlintCheck
```

On Windows, use `gradlew.bat` instead of `./gradlew`. The APK outputs are
`app/build/outputs/apk/debug/PrivateSalaryCalc-debug.apk`,
`app/build/outputs/apk/release/PrivateSalaryCalc.apk` when signed, and
`app/build/outputs/apk/release/PrivateSalaryCalc-unsigned.apk` when no `RELEASE_*` signing
variables are set.

## Requirements

- **compileSdk:** 37.2 (minor API level 2), **targetSdk:** 37
- **minSdk:** 24 (Android 7.0) — runs on ~98% of active devices
- **JDK:** 17
- **Kotlin:** 2.5.0 (via AGP 9 built-in Kotlin), **AGP:** 9.5.3, **Gradle:** 9.9.4
- **Compose BOM:** 2026.12.00 (via `platform(...)` in `app/build.gradle.kts`)
- **Dependency updates:** Dependabot checks Gradle dependencies and GitHub Actions
  weekly (`.github/dependabot.yml`), groups routine AndroidX/Compose/toolchain and
  action bumps into single PRs, and targets the `beta` integration branch.
- **Dependency graph:** `.github/workflows/dependency-submission.yml` submits the Gradle
  dependency graph on pushes to `main` so Dependabot alerts include transitive
  dependencies. It requires **Dependency graph** to be enabled in the repository's
  Settings → Code security and analysis; until then the workflow warns and stays green.
  It does not run on pull requests: PRs from forks receive a read-only `GITHUB_TOKEN`, so
  the required `contents: write` permission is unavailable.
- **Formatting:** [`.editorconfig`](../.editorconfig) captures the existing style
  (4 spaces, official Kotlin code style).

## Continuous integration

[`.github/workflows/android.yml`](../.github/workflows/android.yml) (**Android CI**) runs
on pushes to `main` and `beta`, on pull requests targeting either branch, weekly on a
schedule (Mondays 04:30 UTC, on the default branch) and on manual `workflow_dispatch`. It
is split into visible `test` and `build` stages on `ubuntu-latest`, each with a 30-minute
timeout:

1. **`test`** runs the release version-bump policy tests:
   `python3 -m unittest discover -s scripts -p "test_*.py"`, sets up JDK 17 (Temurin),
   Gradle via `gradle/actions/setup-gradle` and the Android SDK via
   `android-actions/setup-android`, then runs `./gradlew testDebugUnitTest` — the pure JVM
   logic tests plus Robolectric Compose UI smoke tests covering CTC → take-home, regime
   switch → updated tax, and theme changes. Test reports are uploaded even on failure.
2. **`build`** starts after `test` and fails immediately if `test` did not succeed. It runs
   `./gradlew lintDebug assembleDebug assembleRelease` — Android lint, the debug APK and an
   unsigned minified release APK (exercising R8 and resource shrinking without signing
   secrets) — then checks that the debug and unsigned release APKs have the expected
   output filenames.

CI invokes the committed Gradle wrapper (9.9.4) through `./gradlew`; it does not install
a separate Gradle version, so CI uses the same Gradle as a local build with no wrapper
setup required. Superseded runs for the same pull request are cancelled automatically.
The branch-protection rulesets require this `build` job to pass before a PR can merge;
because `build` fails whenever `test` fails, both stages gate merging.
