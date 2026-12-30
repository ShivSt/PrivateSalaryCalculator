// SPDX-License-Identifier: GPL-3.0-or-later

import org.gradle.testing.jacoco.plugins.JacocoTaskExtension
import org.gradle.testing.jacoco.tasks.JacocoReport

plugins {
    // AGP 9 compiles Kotlin itself (built-in Kotlin) — no kotlin-android plugin.
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jlleitschuh.gradle.ktlint")
    id("jacoco")
}

// Release signing is optional locally. When any RELEASE_* input is present, require all
// of them so a half-configured build never silently produces an unsigned APK.
val releaseSigningInputs =
    listOf(
        "RELEASE_KEYSTORE_PATH",
        "RELEASE_STORE_PASSWORD",
        "RELEASE_KEY_ALIAS",
        "RELEASE_KEY_PASSWORD",
    ).associateWith { System.getenv(it).orEmpty() }
val hasReleaseSigningInputs = releaseSigningInputs.values.any { it.isNotBlank() }
val hasReleaseSigning = releaseSigningInputs.values.all { it.isNotBlank() }
if (hasReleaseSigningInputs && !hasReleaseSigning) {
    val missing = releaseSigningInputs.filterValues { it.isBlank() }.keys
    throw GradleException(
        "Incomplete release signing configuration. Set all four RELEASE_* variables or " +
            "none; missing: ${missing.joinToString(", ")}",
    )
}
val releaseKeystoreFile =
    if (hasReleaseSigning) {
        file(releaseSigningInputs.getValue("RELEASE_KEYSTORE_PATH"))
    } else {
        null
    }
if (hasReleaseSigning && releaseKeystoreFile?.isFile != true) {
    throw GradleException(
        "RELEASE_KEYSTORE_PATH does not point to an existing keystore file: " +
            "${releaseKeystoreFile?.path}",
    )
}

android {
    namespace = "app.shiv.salarycalc"
    compileSdk = 37
    compileSdkMinor = 2
    // Pinned so CI and the F-Droid buildserver package resources with the same AAPT2.
    buildToolsVersion = "36.0.0"

    defaultConfig {
        applicationId = "app.shiv.salarycalc"
        minSdk = 24
        targetSdk = 37
        versionCode = 12
        versionName = "1.7.3"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // No analytics / crash-reporting IDs. Nothing is collected.
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = requireNotNull(releaseKeystoreFile)
                storePassword = releaseSigningInputs.getValue("RELEASE_STORE_PASSWORD")
                keyAlias = releaseSigningInputs.getValue("RELEASE_KEY_ALIAS")
                keyPassword = releaseSigningInputs.getValue("RELEASE_KEY_PASSWORD")
                // minSdk is 24, so APK Signature Scheme v2/v3 suffice; v1 (JAR) signing
                // is unnecessary and can trigger F-Droid's "Disabled Algorithm" anti-feature.
                enableV1Signing = false
                enableV2Signing = true
                enableV3Signing = true
            }
        }
    }

    buildTypes {
        debug {
            // JVM coverage data for unit/Compose tests (#237); no effect on release APKs.
            enableUnitTestCoverage = true
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            // VCS metadata embeds the checkout path/URL, which differs between CI and
            // the F-Droid buildserver and would break reproducible builds (#196).
            vcsInfo.include = false
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    // Built-in Kotlin defaults jvmTarget to targetCompatibility (17).
    buildFeatures {
        compose = true
        buildConfig = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
        jniLibs {
            // Stripping debug symbols depends on whether an NDK is installed; keep native
            // libraries identical whether built locally, on CI or on the F-Droid buildserver.
            keepDebugSymbols.add("**/*.so")
        }
    }
    dependenciesInfo {
        // The embedded dependency metadata is only consumed by Google Play's SDK index
        // and the app is distributed via GitHub Releases, Obtainium and F-Droid (#177, #194).
        includeInApk = false
        includeInBundle = false
    }
    testOptions {
        unitTests {
            // Robolectric Compose UI smoke tests need merged Android resources and manifest (#33).
            isIncludeAndroidResources = true
        }
    }
}

// Published releases use a stable, versionless filename. Each GitHub Release scopes its own
// assets under its tag, so every release can attach PrivateSalaryCalc.apk (#40).
androidComponents {
    onVariants { variant ->
        val apkName =
            when (variant.buildType) {
                "release" -> {
                    if (hasReleaseSigning) {
                        "PrivateSalaryCalc.apk"
                    } else {
                        "PrivateSalaryCalc-unsigned.apk"
                    }
                }

                "debug" -> {
                    "PrivateSalaryCalc-debug.apk"
                }

                else -> {
                    "PrivateSalaryCalc-${variant.name}.apk"
                }
            }
        variant.outputs.forEach { output ->
            output.outputFileName.set(apkName)
        }
    }
}

// Robolectric loads JDK internals; JaCoCo must not instrument them (#237).
tasks.withType<Test>().configureEach {
    extensions.configure<JacocoTaskExtension> {
        isIncludeNoLocationClasses = true
        excludes = listOf("jdk.internal.*")
    }
}

// Report-only coverage for the JVM unit/Compose suite; AGP 9 built-in Kotlin emits
// class files under intermediates/built_in_kotlinc, Java/BuildConfig under javac (#237).
tasks.register<JacocoReport>("jacocoTestReport") {
    dependsOn("testDebugUnitTest")
    val exclusions =
        listOf(
            "**/R.class",
            "**/R$*.class",
            "**/BuildConfig.*",
            "**/Manifest*.*",
            "**/*Test*.*",
            "android/**/*.*",
        )
    sourceDirectories.setFrom(files("src/main/kotlin"))
    classDirectories.setFrom(
        files(
            fileTree("build/intermediates/built_in_kotlinc/debug/compileDebugKotlin/classes") { exclude(exclusions) },
            fileTree("build/intermediates/javac/debug/compileDebugJavaWithJavac/classes") { exclude(exclusions) },
        ),
    )
    executionData.setFrom(
        files(
            fileTree("build/outputs/unit_test_code_coverage") { include("**/*.exec") },
            fileTree("build/jacoco") { include("**/*.exec") },
        ),
    )
    reports {
        xml.required.set(true)
        html.required.set(true)
    }
}

ktlint {
    version.set("1.8.0")
    android.set(true)
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2026.12.00")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.core:core-ktx:1.20.0")
    implementation("androidx.activity:activity-compose:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.11.1")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    debugImplementation("androidx.compose.ui:ui-tooling")

    // Pure unit tests for the calculation logic — no network, no instrumentation needed.
    testImplementation("junit:junit:4.13.2")

    // Compose UI smoke tests run on the JVM with Robolectric (#33), so no emulator or
    // instrumentation job is needed. Test-only dependencies.
    testImplementation(composeBom)
    testImplementation("androidx.compose.ui:ui-test-junit4")
    testImplementation("androidx.test:core:1.7.0")
    testImplementation("androidx.test.ext:junit:1.3.0")
    testImplementation("org.robolectric:robolectric:4.18.1")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
