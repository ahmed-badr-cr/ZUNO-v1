package com.ahmedbadr.myai.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ZunoStage1UiFoundationTest {

    @Test
    fun calculateResponsiveDropdownMaxHeightDp_handlesCompactMediumAndTallScreens() {
        assertEquals(420, calculateResponsiveDropdownMaxHeightDp(640))
        assertEquals(420, calculateResponsiveDropdownMaxHeightDp(720))
        assertEquals(495, calculateResponsiveDropdownMaxHeightDp(900))
        assertEquals(660, calculateResponsiveDropdownMaxHeightDp(1200))
        assertEquals(680, calculateResponsiveDropdownMaxHeightDp(1300))
    }

    @Test
    fun resolveSettingDropdownDisplayValue_resolvesKeysAndPreservesTitlesAndUnknownValues() {
        val options = listOf("balanced" to "Balanced", "fast" to "Fast")
        assertEquals("Balanced", resolveSettingDropdownDisplayValue("balanced", options))
        assertEquals("Balanced", resolveSettingDropdownDisplayValue("Balanced", options))
        assertEquals("custom-value", resolveSettingDropdownDisplayValue("custom-value", options))
    }

    @Test
    fun isSettingDropdownOptionSelected_matchesKeyOrTitleOnly() {
        assertTrue(isSettingDropdownOptionSelected("balanced", "Balanced", "balanced"))
        assertTrue(isSettingDropdownOptionSelected("balanced", "Balanced", "Balanced"))
        assertFalse(isSettingDropdownOptionSelected("balanced", "Balanced", "fast"))
    }
}
