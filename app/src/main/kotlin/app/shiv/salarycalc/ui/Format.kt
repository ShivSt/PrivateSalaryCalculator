// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui

import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToLong

private val INDIA =
    Locale
        .Builder()
        .setLanguage("en")
        .setRegion("IN")
        .build()

private val currencyFormat: NumberFormat =
    NumberFormat.getCurrencyInstance(INDIA).apply {
        maximumFractionDigits = 0
        minimumFractionDigits = 0
    }

/** e.g. 1234567 -> "₹12,34,567" */
fun formatInr(value: Double): String = currencyFormat.format(value.roundToLong())

/**
 * Short Indian-scale amount for dense reference text, e.g. 5,000,000 -> "₹50L" and
 * 10,000,000 -> "₹1Cr". Falls back to [formatInr] below a lakh.
 */
fun formatCompactInr(value: Double): String {
    fun scaled(
        unit: Double,
        suffix: String,
    ): String {
        val amount = value / unit
        val text =
            if (amount == amount.toLong().toDouble()) {
                amount.toLong().toString()
            } else {
                formatDecimal(amount, 2).trimEnd('0').trimEnd('.')
            }
        return "₹$text$suffix"
    }
    return when {
        value >= 10_000_000.0 -> scaled(10_000_000.0, "Cr")
        value >= 100_000.0 -> scaled(100_000.0, "L")
        else -> formatInr(value)
    }
}

/**
 * Locale-stable decimal formatting using an explicit en-IN locale, so rates always use a
 * dot on every device, e.g. formatDecimal(12.5, 2) -> "12.50".
 */
fun formatDecimal(
    value: Double,
    decimals: Int = 1,
): String = String.format(INDIA, "%.${decimals}f", value)

/** Maximum number of digits allowed before / after the decimal point in amount fields. */
const val MAX_AMOUNT_INTEGER_DIGITS = 10
const val MAX_AMOUNT_DECIMALS = 2

private val AMOUNT_PATTERN = Regex("""^(?:\d+(?:\.\d*)?|\.\d+)$""")
private val PLAIN_AMOUNT_PATTERN = Regex("""^\d*(?:\.\d*)?$""")

/** True when [raw] is plain digits with an optional decimal point, so it can be grouped. */
internal fun isPlainAmountInput(raw: String): Boolean = PLAIN_AMOUNT_PATTERN.matches(raw)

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

/**
 * Formats amount text with Indian digit grouping for display, e.g. "1234567.5" ->
 * "12,34,567.5". Only plain digits with an optional decimal point are grouped; anything
 * else is returned unchanged so malformed input stays visible with its error state.
 */
fun formatAmountInput(raw: String): String {
    if (raw.isEmpty() || !isPlainAmountInput(raw)) return raw
    val dot = raw.indexOf('.')
    val integerPart = if (dot >= 0) raw.substring(0, dot) else raw
    val fractionPart = if (dot >= 0) raw.substring(dot) else ""
    return groupIndian(integerPart) + fractionPart
}

/**
 * Maps a caret/selection boundary from [raw] into the result of [sanitizeAmountInput] on
 * [raw]. Characters dropped by sanitisation (stray commas, extra dots or digits, etc.)
 * do not move the caret past the characters that remain before it.
 */
fun mapSanitizedOffset(
    raw: String,
    offset: Int,
): Int {
    var seenDot = false
    var integerDigits = 0
    var fractionDigits = 0
    var kept = 0
    val end = offset.coerceIn(0, raw.length)
    for (i in 0 until end) {
        when (val ch = raw[i]) {
            in '0'..'9' -> {
                if (!seenDot) {
                    if (integerDigits < MAX_AMOUNT_INTEGER_DIGITS) {
                        integerDigits++
                        kept++
                    }
                } else {
                    if (fractionDigits < MAX_AMOUNT_DECIMALS) {
                        fractionDigits++
                        kept++
                    }
                }
            }

            '.' -> {
                if (!seenDot) {
                    seenDot = true
                    kept++
                }
            }
        }
    }
    return kept
}

private fun groupIndian(digits: String): String {
    if (digits.length <= 3) return digits
    val lastThree = digits.takeLast(3)
    val rest = digits.dropLast(3)
    val groups = ArrayList<String>()
    var end = rest.length
    while (end > 0) {
        val start = maxOf(0, end - 2)
        groups.add(rest.substring(start, end))
        end = start
    }
    return groups.asReversed().joinToString(",") + "," + lastThree
}

/** Result of clamping an amount field's raw text to a maximum allowed value. */
data class CappedAmountInput(
    val text: String,
    val clamped: Boolean,
)

/**
 * Sanitizes raw amount input and, when it parses above [maxValue], returns the text
 * for [maxValue] with [CappedAmountInput.clamped] set so the field can show a warning.
 */
fun capAmountInput(
    raw: String,
    maxValue: Double?,
): CappedAmountInput {
    val sanitized = sanitizeAmountInput(raw)
    val parsed = sanitized.toAmountOrNull()
    if (maxValue != null && parsed != null && parsed > maxValue) {
        return CappedAmountInput(amountToInputText(maxValue.coerceAtLeast(0.0)), true)
    }
    return CappedAmountInput(sanitized, false)
}

/** Plain (ungrouped) amount text suitable for storing in a text field. */
fun amountToInputText(value: Double): String {
    if (!value.isFinite() || value <= 0.0) return "0"
    val hundredths = (value * 100.0).roundToLong()
    val whole = hundredths / 100L
    val fraction = hundredths % 100L
    if (fraction == 0L) return whole.toString()
    return "$whole.${fraction.toString().padStart(2, '0')}"
        .trimEnd('0')
        .trimEnd('.')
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
