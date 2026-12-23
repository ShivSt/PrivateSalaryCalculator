// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui

import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer

/**
 * Shows Indian digit grouping in amount fields (e.g. "1234567" -> "12,34,567").
 *
 * Only the displayed text changes: the text field's state keeps the ungrouped text and
 * selection, and Compose derives the offset mapping from the edits made here, so
 * inserting or deleting digits never jumps the caret around inserted commas (issue #102).
 */
object IndianAmountOutputTransformation : OutputTransformation {
    override fun TextFieldBuffer.transformOutput() {
        val raw = asCharSequence().toString()
        if (raw.isEmpty() || !isPlainAmountInput(raw)) return
        val grouped = formatAmountInput(raw)
        if (grouped == raw) return
        val integerEnd = raw.indexOf('.').let { if (it >= 0) it else raw.length }
        replace(0, integerEnd, grouped.substringBefore('.'))
    }
}
