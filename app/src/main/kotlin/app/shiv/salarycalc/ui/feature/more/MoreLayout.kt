// SPDX-License-Identifier: GPL-3.0-or-later

package app.shiv.salarycalc.ui.feature.more

/** More tab presentation preference (#266). List by default. */
enum class MoreLayout(
    val label: String,
) {
    LIST("List"),
    CARDS("Cards"),
}
