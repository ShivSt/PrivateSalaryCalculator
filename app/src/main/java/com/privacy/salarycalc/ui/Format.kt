package com.privacy.salarycalc.ui

import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

private val INDIA = Locale.Builder().setLanguage("en").setRegion("IN").build()

private val currencyFormat: NumberFormat = NumberFormat.getCurrencyInstance(INDIA).apply {
    maximumFractionDigits = 0
    minimumFractionDigits = 0
}

private val plainFormat: NumberFormat = NumberFormat.getNumberInstance(INDIA).apply {
    maximumFractionDigits = 0
}

/** e.g. 1234567 -> "₹12,34,567" */
fun formatInr(value: Double): String = currencyFormat.format(value.roundToLong())

/** e.g. 1234567 -> "12,34,567" (no symbol) */
fun formatPlain(value: Double): String = plainFormat.format(value.roundToLong())

/** Compact Indian short form, e.g. 1250000 -> "₹12.5 L", 25000000 -> "₹2.5 Cr". */
fun formatInrShort(value: Double): String {
    val v = abs(value)
    val sign = if (value < 0) "-" else ""
    return when {
        v >= 1_00_00_000 -> "$sign₹${trim(v / 1_00_00_000)} Cr"
        v >= 1_00_000 -> "$sign₹${trim(v / 1_00_000)} L"
        v >= 1_000 -> "$sign₹${trim(v / 1_000)} K"
        else -> formatInr(value)
    }
}

private fun trim(v: Double): String {
    val r = (v * 10).roundToLong() / 10.0
    return if (r % 1.0 == 0.0) r.toLong().toString() else r.toString()
}

/** Parse user-entered text (digits/decimal) to a Double, defaulting to 0. */
fun String.toAmount(): Double = trim().replace(",", "").toDoubleOrNull() ?: 0.0
