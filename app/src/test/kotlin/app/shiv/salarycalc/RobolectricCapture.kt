// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.captureToImage
import java.io.File
import java.io.FileOutputStream

/**
 * Test-only Robolectric screenshot capture helper (#274).
 *
 * Captures any Compose node (root, tag, etc.) to a PNG in `app/build/captures/` so UI
 * components can be inspected or compared against a reference design during development.
 * Uses the existing `@GraphicsMode(NATIVE)` Robolectric pipeline — no screenshot library.
 */
object RobolectricCapture {
    fun outputDir(): File = File(System.getProperty("user.dir"), "build/captures").apply { mkdirs() }
}

fun SemanticsNodeInteraction.capturePng(name: String): File {
    val bitmap: Bitmap = captureToImage().asAndroidBitmap()
    val file = File(RobolectricCapture.outputDir(), "$name.png")
    FileOutputStream(file).use { stream ->
        check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
            "Failed to encode PNG for $name"
        }
    }
    return file
}
