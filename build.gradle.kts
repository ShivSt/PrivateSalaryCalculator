// SPDX-License-Identifier: GPL-3.0-or-later

// Top-level build file. Plugin versions declared here, applied in :app.
plugins {
    id("com.android.application") version "9.5.3" apply false
    // AGP 9 has built-in Kotlin (no org.jetbrains.kotlin.android plugin needed);
    // the Compose compiler plugin also aligns the Kotlin Gradle plugin version.
    id("org.jetbrains.kotlin.plugin.compose") version "2.5.0" apply false
    id("org.jlleitschuh.gradle.ktlint") version "15.0.1" apply false
}
