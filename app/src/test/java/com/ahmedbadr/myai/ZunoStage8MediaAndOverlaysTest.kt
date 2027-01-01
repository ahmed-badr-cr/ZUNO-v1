package com.ahmedbadr.myai

import org.junit.Assert.assertEquals
import org.junit.Test

class ZunoStage8MediaAndOverlaysTest {

    @Test
    fun clampLightboxOffset_resetsAtOrBelowBaseScale() {
        assertEquals(0f to 0f, clampLightboxOffset(120f, -240f, 1f, 400f, 800f))
        assertEquals(0f to 0f, clampLightboxOffset(-80f, 160f, 0.8f, 400f, 800f))
    }

    @Test
    fun clampLightboxOffset_resetsForNonPositiveContainerDimensions() {
        assertEquals(0f to 0f, clampLightboxOffset(120f, -240f, 2.5f, 0f, 800f))
        assertEquals(0f to 0f, clampLightboxOffset(120f, -240f, 2.5f, 400f, 0f))
        assertEquals(0f to 0f, clampLightboxOffset(120f, -240f, 2.5f, -400f, 800f))
        assertEquals(0f to 0f, clampLightboxOffset(120f, -240f, 2.5f, 400f, -800f))
    }

    @Test
    fun clampLightboxOffset_preservesInBoundsAndClampsSymmetrically() {
        assertEquals(100f to -200f, clampLightboxOffset(100f, -200f, 2.5f, 400f, 800f))
        assertEquals(300f to -600f, clampLightboxOffset(900f, -900f, 2.5f, 400f, 800f))
        assertEquals(-300f to 600f, clampLightboxOffset(-900f, 900f, 2.5f, 400f, 800f))
    }

    @Test
    fun formatLightboxZoomLabel_clampsAndUsesUsOneDecimalPrecision() {
        assertEquals("1.0x · Reset", formatLightboxZoomLabel(1f))
        assertEquals("1.0x · Reset", formatLightboxZoomLabel(0.8f))
        assertEquals("1.0x · Reset", formatLightboxZoomLabel(-2f))
        assertEquals("2.5x · Reset", formatLightboxZoomLabel(2.5f))
        assertEquals("3.3x · Reset", formatLightboxZoomLabel(3.25f))
    }

    @Test
    fun formatDocumentPreviewMeta_handlesZeroSingularAndPluralLines() {
        assertEquals("14.2 KB", formatDocumentPreviewMeta("14.2 KB", 0))
        assertEquals("14.2 KB", formatDocumentPreviewMeta("14.2 KB", -4))
        assertEquals("120 B · 1 line", formatDocumentPreviewMeta("120 B", 1))
        assertEquals("14.2 KB · 128 lines", formatDocumentPreviewMeta("14.2 KB", 128))
    }

    @Test
    fun formatLiveVoiceContextBadge_clampsAndPluralizesMessageCount() {
        assertEquals("Chat context · 0 msgs", formatLiveVoiceContextBadge(-2))
        assertEquals("Chat context · 0 msgs", formatLiveVoiceContextBadge(0))
        assertEquals("Chat context · 1 msg", formatLiveVoiceContextBadge(1))
        assertEquals("Chat context · 5 msgs", formatLiveVoiceContextBadge(5))
    }

    @Test
    fun formatAudioInstructionCounter_clampsLengthAndMaximum() {
        assertEquals("0/2000", formatAudioInstructionCounter(0, 2000))
        assertEquals("140/500", formatAudioInstructionCounter(140, 500))
        assertEquals("2000/2000", formatAudioInstructionCounter(2000, 2000))
        assertEquals("0/500", formatAudioInstructionCounter(-10, 500))
        assertEquals("4/1", formatAudioInstructionCounter(4, 0))
    }
}
