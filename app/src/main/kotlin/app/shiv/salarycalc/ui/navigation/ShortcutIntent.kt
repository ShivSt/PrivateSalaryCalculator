// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.navigation

import android.content.Intent

/** Launcher-shortcut intent contract, shared with `res/xml/shortcuts.xml` (#107). */
internal const val ACTION_OPEN_TAB = "app.shiv.salarycalc.action.OPEN_TAB"
internal const val EXTRA_TAB_INDEX = "app.shiv.salarycalc.extra.TAB_INDEX"

/**
 * Tab requested by a launcher shortcut (0 Salary, 1 Income Tax, 2 Compare), or null
 * for a normal launch. The shortcut XML sends the index as an extra, and Android may
 * deliver it as an int or a string, so both are accepted. `Bundle` has no typed getter
 * for that, so the API 33 deprecation is suppressed locally.
 */
@Suppress("DEPRECATION")
internal fun Intent.requestedTabIndex(): Int? {
    if (action != ACTION_OPEN_TAB) return null
    val index =
        when (val value = extras?.get(EXTRA_TAB_INDEX)) {
            is Int -> value
            is String -> value.toIntOrNull()
            else -> null
        }
    return index?.takeIf { it in 0..2 }
}
