// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

/**
 * Shows Indian digit grouping in amount fields (e.g. "1234567" -> "12,34,567") while
 * the underlying TextFieldValue keeps the ungrouped text and selection, so inserting or
 * deleting digits never jumps the caret around inserted commas (issue #102).
 */
object IndianAmountVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        if (raw.isEmpty() || !isPlainAmountInput(raw)) {
            return TransformedText(text, OffsetMapping.Identity)
        }
        return TransformedText(
            AnnotatedString(formatAmountInput(raw)),
            AmountOffsetMapping(raw),
        )
    }
}

private class AmountOffsetMapping(
    raw: String,
) : OffsetMapping {
    private val rawLength: Int = raw.length
    private val intLength: Int = raw.indexOf('.').let { if (it >= 0) it else raw.length }
    private val groupedInt: String = formatAmountInput(raw).substringBefore('.')
    private val commaBoundaries: List<Int> =
        buildList {
            var boundary = intLength - 3
            while (boundary > 0) {
                add(boundary)
                boundary -= 2
            }
        }
    private val transformedLength: Int = groupedInt.length + (rawLength - intLength)

    override fun originalToTransformed(offset: Int): Int {
        val original = offset.coerceIn(0, rawLength)
        if (original <= intLength) {
            return original + commaBoundaries.count { it < original }
        }
        return groupedInt.length + (original - intLength)
    }

    override fun transformedToOriginal(offset: Int): Int {
        val transformed = offset.coerceIn(0, transformedLength)
        if (transformed <= groupedInt.length) {
            var digits = 0
            for (i in 0 until transformed) {
                if (groupedInt[i] != ',') digits++
            }
            return digits
        }
        return intLength + (transformed - groupedInt.length)
    }
}
