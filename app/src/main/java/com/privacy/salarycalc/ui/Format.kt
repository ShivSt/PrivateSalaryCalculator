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

/** Maximum number of digits allowed before / after the decimal point in amount fields. */
const val MAX_AMOUNT_INTEGER_DIGITS = 10
const val MAX_AMOUNT_DECIMALS = 2

private val AMOUNT_PATTERN = Regex("""^(?:\d+(?:\.\d*)?|\.\d+)$""")

/**
 * Cleans raw keyboard/paste input for amount fields: digits and at most one decimal point,
 * capped at 10 integer digits and 2 decimal places. Extra dots and non-numeric characters
 * are dropped so values like "1.2.3" never reach calculator state.
 */
fun sanitizeAmountInput(raw: String): String {
    val out = StringBuilder()
    var seenDot = false
    var integerDigits = 0
    var fractionDigits = 0
    for (ch in raw) {
        when {
            ch in '0'..'9' && !seenDot -> {
                if (integerDigits < MAX_AMOUNT_INTEGER_DIGITS) {
                    out.append(ch)
                    integerDigits++
                }
            }
            ch in '0'..'9' && seenDot -> {
                if (fractionDigits < MAX_AMOUNT_DECIMALS) {
                    out.append(ch)
                    fractionDigits++
                }
            }
            ch == '.' && !seenDot -> {
                seenDot = true
                out.append(ch)
            }
        }
    }
    return out.toString()
}

/** Parses digits/decimal text, returning null for blank or malformed values. */
fun String.toAmountOrNull(): Double? {
    val cleaned = trim().replace(",", "")
    if (!AMOUNT_PATTERN.matches(cleaned)) return null
    return cleaned.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 }
}

/** True when a non-blank field value cannot be parsed as a valid non-negative amount. */
fun String.isMalformedAmount(): Boolean = isNotBlank() && toAmountOrNull() == null

/** Parse user-entered text (digits/decimal) to a Double, defaulting to 0. */
fun String.toAmount(): Double = toAmountOrNull() ?: 0.0
