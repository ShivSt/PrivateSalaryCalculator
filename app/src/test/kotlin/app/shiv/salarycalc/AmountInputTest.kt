// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc

import app.shiv.salarycalc.ui.isMalformedAmount
import app.shiv.salarycalc.ui.mapSanitizedOffset
import app.shiv.salarycalc.ui.sanitizeAmountInput
import app.shiv.salarycalc.ui.toAmount
import app.shiv.salarycalc.ui.toAmountOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AmountInputTest {
    @Test
    fun sanitize_keepsValidInputUnchanged() {
        assertEquals("1234567", sanitizeAmountInput("1234567"))
        assertEquals("12.5", sanitizeAmountInput("12.5"))
        assertEquals("0.50", sanitizeAmountInput("0.50"))
    }

    @Test
    fun sanitize_allowsAtMostOneDecimalPoint() {
        assertEquals("1.23", sanitizeAmountInput("1.2.3"))
        assertEquals("1.2", sanitizeAmountInput("1..2"))
        assertEquals(".5", sanitizeAmountInput("..5"))
    }

    @Test
    fun sanitize_stripsNonNumericCharacters() {
        assertEquals("1234567", sanitizeAmountInput("₹12,34,567"))
        assertEquals("50000", sanitizeAmountInput(" 50 000 "))
    }

    @Test
    fun sanitize_capsDigitsAndDecimalPlaces() {
        assertEquals("1234567890", sanitizeAmountInput("1234567890123"))
        assertEquals("12.34", sanitizeAmountInput("12.3456"))
        assertEquals("1234567890.99", sanitizeAmountInput("1234567890.999"))
    }

    @Test
    fun sanitize_outputAlwaysParses_orIsBlankEdgeCase() {
        // Pasting malformed input never leaves a malformed value in the field.
        val cleaned = sanitizeAmountInput("1.2.3")
        assertEquals("1.23", cleaned)
        assertEquals(1.23, cleaned.toAmount(), 1e-9)
        assertFalse(cleaned.isMalformedAmount())
    }

    @Test
    fun sanitizedOffset_mapsCaretThroughDroppedCharacters() {
        assertEquals(3, mapSanitizedOffset("12,3", 4))
        assertEquals(2, mapSanitizedOffset("12,3", 2))
        assertEquals(4, mapSanitizedOffset("1.2.3", 5))
        assertEquals(3, mapSanitizedOffset("1.2.3", 3))
        assertEquals(2, mapSanitizedOffset("12", 2))
        assertEquals(5, mapSanitizedOffset("12.3456", 7))
        assertEquals(10, mapSanitizedOffset("123456789012", 12))
    }

    @Test
    fun parser_acceptsValidAmounts() {
        assertEquals(123.0, "123".toAmountOrNull()!!, 1e-9)
        assertEquals(12.5, "12.5".toAmountOrNull()!!, 1e-9)
        assertEquals(12.0, "12.".toAmountOrNull()!!, 1e-9)
        assertEquals(0.5, ".5".toAmountOrNull()!!, 1e-9)
        assertEquals(1200.0, " 1,200 ".toAmountOrNull()!!, 1e-9)
    }

    @Test
    fun malformedInput_isFlaggedAndNotParsed() {
        for (raw in listOf("1.2.3", ".", "-5", "1e5", "abc", "1.2.3.4")) {
            assertNull("$raw should not parse", raw.toAmountOrNull())
            assertTrue("$raw should be flagged as malformed", raw.isMalformedAmount())
            assertEquals(0.0, raw.toAmount(), 0.0)
        }
    }

    @Test
    fun blankInput_isNotFlaggedAsMalformed() {
        for (raw in listOf("", "   ")) {
            assertNull(raw.toAmountOrNull())
            assertFalse(raw.isMalformedAmount())
            assertEquals(0.0, raw.toAmount(), 0.0)
        }
    }
}
