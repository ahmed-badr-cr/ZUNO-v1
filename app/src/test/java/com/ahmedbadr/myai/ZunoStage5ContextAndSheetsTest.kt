package com.ahmedbadr.myai

import org.junit.Assert.assertEquals
import org.junit.Test

class ZunoStage5ContextAndSheetsTest {

    @Test
    fun checkpointSummaryClampsZeroAndNegativeCharacterCounts() {
        val expected = "0 / 24,000 chars · ~0 tok"
        assertEquals(expected, formatCheckpointSummarySupportingText(0))
        assertEquals(expected, formatCheckpointSummarySupportingText(-42))
    }

    @Test
    fun checkpointSummaryFormatsGroupedCountsAndApproximateTokens() {
        assertEquals("1,420 / 24,000 chars · ~355 tok", formatCheckpointSummarySupportingText(1_420))
        assertEquals("24,000 / 24,000 chars · ~6.0K tok", formatCheckpointSummarySupportingText(24_000))
        assertEquals("24,000 / 24,000 chars · ~6.0K tok", "24,000 / 24,000 chars · ~${formatContextMeterTokens(6_000)} tok")
        assertEquals("12.4K", formatContextMeterTokens(12_400))
        assertEquals("1.8K", formatContextMeterTokens(1_800))
    }

    @Test
    fun checkpointSummaryClampsNonPositiveCustomMaximumToOne() {
        assertEquals("5 / 1 chars · ~2 tok", formatCheckpointSummarySupportingText(5, 0))
        assertEquals("0 / 1 chars · ~0 tok", formatCheckpointSummarySupportingText(0, -10))
    }

    @Test
    fun compactionSavingsPillFormatsLargeTokenCountsAndPositiveSavings() {
        assertEquals(
            "~12.4K → ~1.8K tokens (-85%)",
            formatCompactionSavingsPill(12_400, 1_800, 85)
        )
    }

    @Test
    fun compactionSavingsPillOmitsZeroPercentSuffix() {
        assertEquals(
            "~12.4K → ~1.8K tokens",
            formatCompactionSavingsPill(12_400, 1_800, 0)
        )
    }

    @Test
    fun compactionSavingsPillClampsNegativeTokensAndPercent() {
        assertEquals("~0 → ~0 tokens", formatCompactionSavingsPill(-12, -3, -10))
    }

    @Test
    fun compactionSavingsPillClampsPercentAboveOneHundred() {
        assertEquals("~12.4K → ~1.8K tokens (-100%)", formatCompactionSavingsPill(12_400, 1_800, 150))
    }

    @Test
    fun focusNoteCounterFormatsZeroAndNegativeLengths() {
        assertEquals("0 / 600", formatFocusNoteCounter(0))
        assertEquals("0 / 600", formatFocusNoteCounter(-5))
    }

    @Test
    fun focusNoteCounterFormatsMidRangeAndMaximum() {
        assertEquals("145 / 600", formatFocusNoteCounter(145))
        assertEquals("600 / 600", formatFocusNoteCounter(600))
    }

    @Test
    fun focusNoteCounterClampsNonPositiveCustomMaximumToOne() {
        assertEquals("5 / 1", formatFocusNoteCounter(5, 0))
        assertEquals("0 / 1", formatFocusNoteCounter(-5, -20))
    }
}
