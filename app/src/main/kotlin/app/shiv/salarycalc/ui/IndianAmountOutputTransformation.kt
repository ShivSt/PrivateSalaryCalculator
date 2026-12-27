// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui

import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.insert

/**
 * Shows Indian digit grouping in amount fields (e.g. "1234567" -> "12,34,567").
 *
 * Only the displayed text changes: the text field's state keeps the ungrouped text and
 * selection. Each comma is inserted with its own granular [insert] call (right to left)
 * rather than one [replace] of the whole integer part — Compose derives the offset mapping
 * from individual edits, so a full replacement would be treated as an indivisible unit:
 * Backspace would delete the entire amount and the caret could not be placed between digits
 * (issue #242).
 */
object IndianAmountOutputTransformation : OutputTransformation {
    override fun TextFieldBuffer.transformOutput() {
        val raw = asCharSequence().toString()
        if (raw.isEmpty() || !isPlainAmountInput(raw)) return
        val integerEnd = raw.indexOf('.').let { if (it >= 0) it else raw.length }
        val integerPart = raw.substring(0, integerEnd)
        // Insert right to left so earlier indices stay valid.
        for (pos in indianCommaPositions(integerPart.length)) {
            insert(pos, ",")
        }
    }
}

/** Indices (relative to the ungrouped integer part) where Indian-grouping commas belong. */
internal fun indianCommaPositions(integerLength: Int): List<Int> {
    if (integerLength <= 3) return emptyList()
    val positions = ArrayList<Int>()
    var pos = integerLength - 3
    while (pos > 0) {
        positions.add(pos)
        pos -= 2
    }
    return positions
}
