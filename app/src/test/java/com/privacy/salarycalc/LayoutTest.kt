package com.privacy.salarycalc

import com.privacy.salarycalc.ui.components.TWO_PANE_MIN_WIDTH_DP
import com.privacy.salarycalc.ui.components.isTwoPaneLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LayoutTest {

    @Test
    fun phoneWidthsStaySingleColumn() {
        assertFalse(isTwoPaneLayout(0f))
        assertFalse(isTwoPaneLayout(360f))
        assertFalse(isTwoPaneLayout(600f))
        assertFalse(isTwoPaneLayout(TWO_PANE_MIN_WIDTH_DP - 0.1f))
    }

    @Test
    fun wideWidthsUseTwoPanes() {
        assertTrue(isTwoPaneLayout(TWO_PANE_MIN_WIDTH_DP))
        assertTrue(isTwoPaneLayout(1000f))
        assertTrue(isTwoPaneLayout(1280f))
    }

    @Test
    fun breakpointMatchesWindowSizeClassExpanded() {
        // Material 3's expanded width class starts at 840dp (tablets / landscape).
        assertEquals(840f, TWO_PANE_MIN_WIDTH_DP, 0f)
    }
}
