package com.ahmedbadr.myai

import com.ahmedbadr.myai.ui.formatMemoryCharCounter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ZunoStage9SettingsAndDialogsTest {

    @Test
    fun shouldUseWideSettingsActionRow_respectsViewportThreshold() {
        assertFalse(shouldUseWideSettingsActionRow(360))
        assertFalse(shouldUseWideSettingsActionRow(412))
        assertFalse(shouldUseWideSettingsActionRow(459))
        assertTrue(shouldUseWideSettingsActionRow(460))
        assertTrue(shouldUseWideSettingsActionRow(597))
    }

    @Test
    fun formatWorkingCeilingLabel_formatsThousandsAndClampsSmallValues() {
        assertEquals("32K", formatWorkingCeilingLabel(32_000))
        assertEquals("64K", formatWorkingCeilingLabel(64_000))
        assertEquals("128K", formatWorkingCeilingLabel(128_000))
        assertEquals("1K", formatWorkingCeilingLabel(0))
        assertEquals("1K", formatWorkingCeilingLabel(-5))
    }

    @Test
    fun formatSystemInstructionCharCount_clampsAndUsesCorrectGrammar() {
        assertEquals("0 chars", formatSystemInstructionCharCount(-5))
        assertEquals("0 chars", formatSystemInstructionCharCount(0))
        assertEquals("1 char", formatSystemInstructionCharCount(1))
        assertEquals("2 chars", formatSystemInstructionCharCount(2))
        assertEquals("240 chars", formatSystemInstructionCharCount(240))
    }

    @Test
    fun formatUsageReadyAccountsBadge_clampsReadyAndTotalCounts() {
        assertEquals("3/5 ready", formatUsageReadyAccountsBadge(3, 5))
        assertEquals("0/4 ready", formatUsageReadyAccountsBadge(0, 4))
        assertEquals("5/5 ready", formatUsageReadyAccountsBadge(7, 5))
        assertEquals("0/5 ready", formatUsageReadyAccountsBadge(-1, 5))
        assertEquals("0/0 ready", formatUsageReadyAccountsBadge(2, 0))
    }

    @Test
    fun formatMemoryCharCounter_clampsLengthAndMaximum() {
        assertEquals("0/80", formatMemoryCharCounter(0, 80))
        assertEquals("24/80", formatMemoryCharCounter(24, 80))
        assertEquals("412/1000", formatMemoryCharCounter(412, 1000))
        assertEquals("0/80", formatMemoryCharCounter(-3, 80))
        assertEquals("5/1", formatMemoryCharCounter(5, 0))
    }
}
