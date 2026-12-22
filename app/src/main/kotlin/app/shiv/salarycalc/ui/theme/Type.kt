// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Uses the platform default font family (no bundled fonts, keeps the APK small).
val AppTypography =
    Typography(
        headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 28.sp),
        titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 20.sp),
        titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
        bodyLarge = TextStyle(fontWeight = FontWeight.Normal, fontSize = 16.sp),
        bodyMedium = TextStyle(fontWeight = FontWeight.Normal, fontSize = 14.sp),
        labelLarge = TextStyle(fontWeight = FontWeight.Medium, fontSize = 14.sp),
        labelSmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 11.sp),
    )
