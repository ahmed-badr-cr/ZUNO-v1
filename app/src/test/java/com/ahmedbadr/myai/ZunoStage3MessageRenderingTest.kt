package com.ahmedbadr.myai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ZunoStage3MessageRenderingTest {

    @Test
    fun responsiveTableColumnWidthsHandleEmptyCompactAndOverflowingTables() {
        assertEquals(emptyList<Int>(), calculateResponsiveTableColumnWidthsDp(emptyList(), 570))

        val compactTwoColumns = calculateResponsiveTableColumnWidthsDp(
            listOf(110, 120),
            availableWidthDp = 570
        )
        assertEquals(570, compactTwoColumns.sum())
        assertTrue(compactTwoColumns.all { it >= 104 })

        val compactThreeColumns = calculateResponsiveTableColumnWidthsDp(
            listOf(110, 120, 130),
            availableWidthDp = 570
        )
        assertEquals(570, compactThreeColumns.sum())
        assertTrue(compactThreeColumns.all { it >= 104 })

        assertEquals(
            listOf(200, 200, 200),
            calculateResponsiveTableColumnWidthsDp(
                listOf(260, 280, 260),
                availableWidthDp = 340
            )
        )
        assertEquals(
            listOf(256, 256, 256),
            calculateResponsiveTableColumnWidthsDp(
                listOf(300, 300, 300),
                availableWidthDp = 570
            )
        )
    }

    @Test
    fun responsiveUserBubbleWidthHandlesInvalidCompactStandardAndWideViewports() {
        assertEquals(280, calculateResponsiveUserBubbleMaxWidthDp(0))
        assertEquals(280, calculateResponsiveUserBubbleMaxWidthDp(-50))
        assertEquals(295, calculateResponsiveUserBubbleMaxWidthDp(360))
        assertEquals(337, calculateResponsiveUserBubbleMaxWidthDp(412))
        assertEquals(450, calculateResponsiveUserBubbleMaxWidthDp(597))

        val ultraNarrowWidth = calculateResponsiveUserBubbleMaxWidthDp(240)
        assertEquals(240, ultraNarrowWidth)
        assertFalse(ultraNarrowWidth > 240)
    }

    @Test
    fun responsiveSourceChipWidthHandlesInvalidCompactMidAndWideViewports() {
        assertEquals(170, calculateResponsiveSourceChipMaxWidthDp(0))
        assertEquals(170, calculateResponsiveSourceChipMaxWidthDp(-20))
        assertEquals(170, calculateResponsiveSourceChipMaxWidthDp(360))
        assertEquals(200, calculateResponsiveSourceChipMaxWidthDp(500))
        assertEquals(230, calculateResponsiveSourceChipMaxWidthDp(597))
    }

    @Test
    fun compactMessageExpansionCombinesUserPreferenceAndActiveSearchMatch() {
        assertFalse(resolveEffectiveCompactExpanded(false, false))
        assertTrue(resolveEffectiveCompactExpanded(true, false))
        assertTrue(resolveEffectiveCompactExpanded(false, true))
        assertTrue(resolveEffectiveCompactExpanded(true, true))
    }
}
