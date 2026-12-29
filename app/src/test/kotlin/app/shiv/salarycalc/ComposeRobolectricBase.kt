// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc

import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Single source of Robolectric configuration for Compose UI unit tests (#261).
 * Robolectric's hierarchical configuration walks superclasses, so subclasses inherit
 * `@GraphicsMode` and `@Config` even though neither annotation is `@Inherited`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// Robolectric 4.18.1 (latest stable) has no API 37 runtime here, so the UI tests stay
// on API 35 until the upgrade tracked in #154. The app itself targets 37.
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xhdpi")
abstract class ComposeRobolectricBase
