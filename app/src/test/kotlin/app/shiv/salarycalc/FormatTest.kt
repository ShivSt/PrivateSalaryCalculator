// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc

import app.shiv.salarycalc.ui.formatAmountInput
import app.shiv.salarycalc.ui.formatCompactInr
import app.shiv.salarycalc.ui.formatDecimal
import app.shiv.salarycalc.ui.sanitizeAmountInput
import app.shiv.salarycalc.ui.toAmount
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class FormatTest {
    @Test
    fun formatDecimal_usesExplicitLocaleRegardlessOfDeviceLocale() {
        val original = Locale.getDefault()
        try {
            Locale.setDefault(Locale.GERMANY)
            assertEquals("12.5", formatDecimal(12.5))
            assertEquals("12.50", formatDecimal(12.5, 2))
            assertEquals("0.0", formatDecimal(0.0))
            assertEquals("12.4", formatDecimal(12.36, 1))
        } finally {
            Locale.setDefault(original)
        }
    }

    @Test
    fun formatCompactInr_usesIndianScale() {
        assertEquals("₹50L", formatCompactInr(5_000_000.0))
        assertEquals("₹1Cr", formatCompactInr(10_000_000.0))
        assertEquals("₹2Cr", formatCompactInr(20_000_000.0))
        assertEquals("₹1.25Cr", formatCompactInr(12_500_000.0))
        assertEquals("₹2,400", formatCompactInr(2_400.0))
    }

    @Test
    fun formatAmountInput_groupsDigitsIndianStyle() {
        assertEquals("", formatAmountInput(""))
        assertEquals("123", formatAmountInput("123"))
        assertEquals("1,234", formatAmountInput("1234"))
        assertEquals("12,345", formatAmountInput("12345"))
        assertEquals("1,23,456", formatAmountInput("123456"))
        assertEquals("12,34,567", formatAmountInput("1234567"))
        assertEquals("1,23,45,67,890", formatAmountInput("1234567890"))
    }

    @Test
    fun formatAmountInput_preservesDecimalsAndPartialInput() {
        assertEquals("12,34,567.5", formatAmountInput("1234567.5"))
        assertEquals("12,34,567.89", formatAmountInput("1234567.89"))
        assertEquals("12,34,567.", formatAmountInput("1234567."))
        assertEquals(".5", formatAmountInput(".5"))
        assertEquals(".", formatAmountInput("."))
        assertEquals("0.50", formatAmountInput("0.50"))
    }

    @Test
    fun formatAmountInput_leavesMalformedTextVisible() {
        for (raw in listOf("1.2.3", "abc", "-5", "1e5")) {
            assertEquals(raw, formatAmountInput(raw))
        }
    }

    @Test
    fun formattedInput_roundTripsThroughSanitizerAndParser() {
        val formatted = formatAmountInput("1234567.89")
        assertEquals("12,34,567.89", formatted)
        val sanitized = sanitizeAmountInput(formatted)
        assertEquals("1234567.89", sanitized)
        assertEquals(1_234_567.89, sanitized.toAmount(), 1e-6)

        // Editing the grouped display text still produces the raw digits in state.
        assertEquals("12345678.89", sanitizeAmountInput("1,23,45,678.89"))
    }
}
