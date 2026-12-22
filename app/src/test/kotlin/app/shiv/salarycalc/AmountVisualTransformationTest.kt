// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc

import androidx.compose.ui.text.AnnotatedString
import app.shiv.salarycalc.ui.IndianAmountVisualTransformation
import org.junit.Assert.assertEquals
import org.junit.Test

class AmountVisualTransformationTest {
    private fun transformed(raw: String) = IndianAmountVisualTransformation.filter(AnnotatedString(raw))

    @Test
    fun groupsIndianDigitsAndLeavesMalformedInputUnchanged() {
        assertEquals("12,34,567", transformed("1234567").text.text)
        assertEquals("1,23,45,67,890", transformed("1234567890").text.text)
        assertEquals("12,34,567.89", transformed("1234567.89").text.text)
        assertEquals(".5", transformed(".5").text.text)
        assertEquals("", transformed("").text.text)
        assertEquals("1.2.3", transformed("1.2.3").text.text)
        assertEquals(3, transformed("1.2.3").offsetMapping.originalToTransformed(3))
        assertEquals(3, transformed("1.2.3").offsetMapping.transformedToOriginal(3))
    }

    @Test
    fun appendDigitKeepsCaretAtEndAfterGrouping() {
        val t = transformed("1234567")
        assertEquals(9, t.text.text.length)
        assertEquals(9, t.offsetMapping.originalToTransformed(7))

        val appended = transformed("12345678")
        assertEquals("1,23,45,678", appended.text.text)
        assertEquals(11, appended.offsetMapping.originalToTransformed(8))
        assertEquals(8, appended.offsetMapping.transformedToOriginal(11))
    }

    @Test
    fun middleInsertionAndCaretOffsetsStayAligned() {
        val t = transformed("1234567") // 12,34,567
        assertEquals(4, t.offsetMapping.originalToTransformed(3))
        assertEquals(3, t.offsetMapping.transformedToOriginal(4))
        // Both sides of a comma map back to the same raw boundary.
        assertEquals(2, t.offsetMapping.originalToTransformed(2))
        assertEquals(2, t.offsetMapping.transformedToOriginal(2))
        assertEquals(2, t.offsetMapping.transformedToOriginal(3))

        val inserted = transformed("12934567")
        assertEquals("1,29,34,567", inserted.text.text)
        assertEquals(4, inserted.offsetMapping.originalToTransformed(3))
        assertEquals(3, inserted.offsetMapping.transformedToOriginal(4))
    }

    @Test
    fun deletionAroundCommasMapsCaretCorrectly() {
        val t = transformed("1234567") // 12,34,567
        assertEquals(2, t.offsetMapping.transformedToOriginal(3))
        assertEquals(7, t.offsetMapping.transformedToOriginal(9))
        assertEquals(0, t.offsetMapping.transformedToOriginal(0))

        val afterDelete = transformed("123467")
        assertEquals("1,23,467", afterDelete.text.text)
        assertEquals(4, afterDelete.offsetMapping.originalToTransformed(3))
        assertEquals(6, afterDelete.offsetMapping.originalToTransformed(4))
    }

    @Test
    fun decimalsMapCaretAfterTheGroupingSeparator() {
        val t = transformed("1234567.89") // 12,34,567.89
        assertEquals("12,34,567.89", t.text.text)
        assertEquals(10, t.offsetMapping.originalToTransformed(8))
        assertEquals(8, t.offsetMapping.transformedToOriginal(10))
        assertEquals(12, t.offsetMapping.originalToTransformed(10))
        assertEquals(10, t.offsetMapping.transformedToOriginal(12))
        assertEquals(4, t.offsetMapping.originalToTransformed(3))
        assertEquals(3, t.offsetMapping.transformedToOriginal(4))
    }
}
