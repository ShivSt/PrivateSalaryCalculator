// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc

import app.shiv.salarycalc.ui.amountToInputText
import app.shiv.salarycalc.ui.capAmountInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CappedInputTest {
    @Test
    fun capAmountInput_clampsAboveMax_allowsReducing_butBlocksIncreasing() {
        val max = 150_000.0

        val below = capAmountInput("100000", max)
        assertEquals("100000", below.text)
        assertFalse(below.clamped)

        val at = capAmountInput("150000", max)
        assertEquals("150000", at.text)
        assertFalse(at.clamped)

        val over = capAmountInput("150001", max)
        assertEquals("150000", over.text)
        assertTrue(over.clamped)

        val reduced = capAmountInput("100000", max)
        assertEquals("100000", reduced.text)
        assertFalse(reduced.clamped)

        // Editing back up is allowed while still at or below the maximum.
        val increasedAgain = capAmountInput("100001", max)
        assertEquals("100001", increasedAgain.text)
        assertFalse(increasedAgain.clamped)

        val overAfterReduce = capAmountInput("200000", max)
        assertEquals("150000", overAfterReduce.text)
        assertTrue(overAfterReduce.clamped)

        val hugePaste = capAmountInput("9999999999", max)
        assertEquals("150000", hugePaste.text)
        assertTrue(hugePaste.clamped)

        val grouped = capAmountInput("₹2,00,000", max)
        assertEquals("150000", grouped.text)
        assertTrue(grouped.clamped)
    }

    @Test
    fun capAmountInput_zeroCapBlocksAnyPositiveEntry() {
        val positive = capAmountInput("1", 0.0)
        assertEquals("0", positive.text)
        assertTrue(positive.clamped)

        val zero = capAmountInput("0", 0.0)
        assertEquals("0", zero.text)
        assertFalse(zero.clamped)

        val blank = capAmountInput("", 0.0)
        assertEquals("", blank.text)
        assertFalse(blank.clamped)
    }

    @Test
    fun capAmountInput_withoutMaxOnlySanitizes() {
        val clean = capAmountInput("1,23,456.78", null)
        assertEquals("123456.78", clean.text)
        assertFalse(clean.clamped)

        val messy = capAmountInput("12.3.4", null)
        assertEquals("12.34", messy.text)
        assertFalse(messy.clamped)
    }

    @Test
    fun amountToInputText_formatsPlainClampedValues() {
        assertEquals("0", amountToInputText(0.0))
        assertEquals("0", amountToInputText(-5.0))
        assertEquals("0", amountToInputText(Double.NaN))
        assertEquals("150000", amountToInputText(150_000.0))
        assertEquals("1234.5", amountToInputText(1234.5))
        assertEquals("1234.56", amountToInputText(1234.56))
        assertEquals("1234.57", amountToInputText(1234.567))
    }
}
