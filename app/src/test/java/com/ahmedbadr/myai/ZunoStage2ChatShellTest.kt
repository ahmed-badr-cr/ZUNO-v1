package com.ahmedbadr.myai

import com.ahmedbadr.myai.swarm.SwarmPreFlightEstimate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ZunoStage2ChatShellTest {

    @Test
    fun calculateWelcomeHeroSizeDp_scalesCompactPhoneWithinBounds() {
        val normal = calculateWelcomeHeroSizeDp(maxWidthDp = 360, maxHeightDp = 720, isLiveVoiceActive = false)
        val liveVoice = calculateWelcomeHeroSizeDp(maxWidthDp = 360, maxHeightDp = 720, isLiveVoiceActive = true)

        assertTrue(normal in 136..244)
        assertTrue(liveVoice in 148..256)
        assertTrue(liveVoice >= normal)
    }

    @Test
    fun calculateWelcomeHeroSizeDp_clampsKeyboardConstrainedHeightToMinimum() {
        assertEquals(136, calculateWelcomeHeroSizeDp(360, 300, isLiveVoiceActive = false))
        assertEquals(148, calculateWelcomeHeroSizeDp(360, 300, isLiveVoiceActive = true))
        assertEquals(136, calculateWelcomeHeroSizeDp(597, 360, isLiveVoiceActive = false))
        assertEquals(148, calculateWelcomeHeroSizeDp(597, 360, isLiveVoiceActive = true))
    }

    @Test
    fun calculateWelcomeHeroSizeDp_clampsTallHighDpiViewportToMaximum() {
        assertEquals(244, calculateWelcomeHeroSizeDp(597, 1250, isLiveVoiceActive = false))
        assertEquals(256, calculateWelcomeHeroSizeDp(597, 1250, isLiveVoiceActive = true))
        assertEquals(244, calculateWelcomeHeroSizeDp(597, 1300, isLiveVoiceActive = false))
        assertEquals(256, calculateWelcomeHeroSizeDp(597, 1300, isLiveVoiceActive = true))
    }

    @Test
    fun resolveHorizontalEdgeFadeState_hidesBothEdgesWhenContentFits() {
        val state = resolveHorizontalEdgeFadeState(scrollValue = 0, maxValue = 0)

        assertFalse(state.showStart)
        assertFalse(state.showEnd)
    }

    @Test
    fun resolveHorizontalEdgeFadeState_hidesBothEdgesForNegativeMaxValue() {
        val state = resolveHorizontalEdgeFadeState(scrollValue = 0, maxValue = -10)

        assertFalse(state.showStart)
        assertFalse(state.showEnd)
    }

    @Test
    fun resolveHorizontalEdgeFadeState_showsOnlyEndEdgeAtStart() {
        val state = resolveHorizontalEdgeFadeState(scrollValue = 0, maxValue = 200)

        assertFalse(state.showStart)
        assertTrue(state.showEnd)
    }

    @Test
    fun resolveHorizontalEdgeFadeState_showsBothEdgesMidScroll() {
        val state = resolveHorizontalEdgeFadeState(scrollValue = 100, maxValue = 200)

        assertTrue(state.showStart)
        assertTrue(state.showEnd)
    }

    @Test
    fun resolveHorizontalEdgeFadeState_showsOnlyStartEdgeAtEnd() {
        val state = resolveHorizontalEdgeFadeState(scrollValue = 200, maxValue = 200)

        assertTrue(state.showStart)
        assertFalse(state.showEnd)
    }

@Test
    fun adaptiveAgentChipSizingHelpers_scaleFor597dpAndWideScreensWhileProtectingCompactPhones() {
        assertEquals(11, resolveAdaptiveSquadChipMaxChars(360))
        assertEquals(11, resolveAdaptiveSquadChipMaxChars(459))
        assertEquals(140, resolveAdaptiveDocumentChipMaxWidthDp(360))
        assertEquals(140, resolveAdaptiveDocumentChipMaxWidthDp(459))

        assertEquals(18, resolveAdaptiveSquadChipMaxChars(ADAPTIVE_WIDE_PHONE_THRESHOLD_DP))
        assertEquals(18, resolveAdaptiveSquadChipMaxChars(597))
        assertEquals(220, resolveAdaptiveDocumentChipMaxWidthDp(ADAPTIVE_WIDE_PHONE_THRESHOLD_DP))
        assertEquals(220, resolveAdaptiveDocumentChipMaxWidthDp(597))

        val wideLabel = abbreviateSquadChipLabel(
            "Product Architecture", resolveAdaptiveSquadChipMaxChars(597)
        )
        val compactLabel = abbreviateSquadChipLabel(
            "Product Architecture", resolveAdaptiveSquadChipMaxChars(392)
        )
        assertTrue(wideLabel.length > compactLabel.length)
        assertTrue(wideLabel.length <= 18)
        assertTrue(compactLabel.length <= 11)
        assertTrue(wideLabel.endsWith("…"))
        assertTrue(compactLabel.endsWith("…"))
    }

    @Test
    fun formatAgentTopBarTelemetry_surfacesZeroReadyKeysAndHealthyEstimateCleanly() {
        val zeroKeysEstimate = SwarmPreFlightEstimate(
            estimatedCalls = 4,
            maxParallelLanes = 1,
            plannedAngles = 2,
            readyKeysCount = 0
        )
        assertEquals("No keys ready", formatAgentTopBarTelemetry(zeroKeysEstimate))

        val healthyEstimate = SwarmPreFlightEstimate(
            estimatedCalls = 6,
            maxParallelLanes = 4,
            plannedAngles = 3,
            readyKeysCount = 4
        )
        assertEquals(
            "~6 calls · 4x · 4 keys",
            formatAgentTopBarTelemetry(healthyEstimate)
        )
    }

}
