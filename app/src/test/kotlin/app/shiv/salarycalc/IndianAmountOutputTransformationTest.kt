// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc

import app.shiv.salarycalc.ui.formatAmountInput
import app.shiv.salarycalc.ui.indianCommaPositions
import org.junit.Assert.assertEquals
import org.junit.Test

/** Regression tests for the granular comma-insertion offsets behind #242. */
class IndianAmountOutputTransformationTest {
    @Test
    fun commaPositions_followIndianGrouping() {
        assertEquals(emptyList<Int>(), indianCommaPositions(0))
        assertEquals(emptyList<Int>(), indianCommaPositions(3))
        assertEquals(listOf(1), indianCommaPositions(4))
        assertEquals(listOf(2), indianCommaPositions(5))
        assertEquals(listOf(3, 1), indianCommaPositions(6))
        assertEquals(listOf(4, 2), indianCommaPositions(7))
        assertEquals(listOf(5, 3, 1), indianCommaPositions(8))
        assertEquals(listOf(6, 4, 2), indianCommaPositions(9))
        assertEquals(listOf(7, 5, 3, 1), indianCommaPositions(10))
    }

    @Test
    fun granularInserts_matchTheDisplayedGroupedAmount() {
        for (digits in listOf("1", "123", "1234", "12345", "123456", "1234567", "12345678", "1234567890")) {
            val builder = StringBuilder(digits)
            // OutputTransformation inserts right to left; positions are ascending here, so
            // iterate in reverse to mirror the transformation's insert order.
            for (pos in indianCommaPositions(digits.length).asReversed()) {
                builder.insert(pos, ',')
            }
            assertEquals(formatAmountInput(digits), builder.toString())
        }
    }
}
