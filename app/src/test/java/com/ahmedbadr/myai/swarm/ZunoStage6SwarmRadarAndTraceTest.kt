package com.ahmedbadr.myai.swarm

import org.junit.Assert.assertEquals
import org.junit.Test

class ZunoStage6SwarmRadarAndTraceTest {

    @Test
    fun formatSwarmDuration_clampsNegativeAndZeroValues() {
        assertEquals("0 ms", formatSwarmDuration(-50L))
        assertEquals("0 ms", formatSwarmDuration(0L))
    }

    @Test
    fun formatSwarmDuration_formatsMillisecondsSecondsAndMinutes() {
        assertEquals("640 ms", formatSwarmDuration(640L))
        assertEquals("999 ms", formatSwarmDuration(999L))
        assertEquals("1.0s", formatSwarmDuration(1_000L))
        assertEquals("14.8s", formatSwarmDuration(14_840L))
        assertEquals("1m 0s", formatSwarmDuration(60_000L))
        assertEquals("1m 14s", formatSwarmDuration(74_000L))
    }

    @Test
    fun formatSwarmElapsedSeconds_clampsNegativeAndZeroValues() {
        assertEquals("0:00", formatSwarmElapsedSeconds(-1_000L))
        assertEquals("0:00", formatSwarmElapsedSeconds(0L))
    }

    @Test
    fun formatSwarmElapsedSeconds_zeroPadsSecondsAndSupportsMultipleMinutes() {
        assertEquals("0:08", formatSwarmElapsedSeconds(8_000L))
        assertEquals("0:59", formatSwarmElapsedSeconds(59_999L))
        assertEquals("1:24", formatSwarmElapsedSeconds(84_000L))
    }

    @Test
    fun computeSwarmLaneProgress_returnsZeroProgressForEmptyList() {
        assertEquals(
            SwarmLaneProgress(
                completedCount = 0,
                finishedCount = 0,
                totalCount = 0,
                progressFraction = 0f
            ),
            computeSwarmLaneProgress(emptyList())
        )
    }

    @Test
    fun computeSwarmLaneProgress_countsCompletedAndAllFinishedStatuses() {
        val lanes = listOf(
            lane("completed", SwarmLaneStatus.COMPLETED),
            lane("running", SwarmLaneStatus.RUNNING),
            lane("queued", SwarmLaneStatus.QUEUED),
            lane("failed", SwarmLaneStatus.FAILED),
            lane("filtered", SwarmLaneStatus.FILTERED_SAFETY),
            lane("skipped", SwarmLaneStatus.SKIPPED)
        )

        assertEquals(
            SwarmLaneProgress(
                completedCount = 1,
                finishedCount = 4,
                totalCount = 6,
                progressFraction = 4f / 6f
            ),
            computeSwarmLaneProgress(lanes)
        )
    }

    @Test
    fun computeSwarmLaneProgress_returnsOneForAllCompletedLanes() {
        val progress = computeSwarmLaneProgress(
            listOf(
                lane("completed-1", SwarmLaneStatus.COMPLETED),
                lane("completed-2", SwarmLaneStatus.COMPLETED)
            )
        )

        assertEquals(2, progress.completedCount)
        assertEquals(2, progress.finishedCount)
        assertEquals(2, progress.totalCount)
        assertEquals(1f, progress.progressFraction, 0f)
    }

    @Test
    fun formatSwarmWaveHeader_classifiesEverySupportedRole() {
        assertEquals("WAVE 1 · PLANNING", waveHeader(SwarmAgentRole.PLANNER))
        assertEquals("WAVE 2 · SYNTHESIS", waveHeader(SwarmAgentRole.JUDGE))
        assertEquals("WAVE 3 · VERIFICATION", waveHeader(SwarmAgentRole.VERIFIER))
        assertEquals("WAVE 4 · VERIFICATION", waveHeader(SwarmAgentRole.CRITIC))
        assertEquals("WAVE 5 · MAPPING", waveHeader(SwarmAgentRole.MAPPER))
        assertEquals("WAVE 6 · REDUCING", waveHeader(SwarmAgentRole.REDUCER))
        assertEquals("WAVE 7 · EXECUTION", waveHeader(SwarmAgentRole.WEB_SEARCHER))
        assertEquals("WAVE 8 · EXECUTION", waveHeader(SwarmAgentRole.SPECIALIST))
        assertEquals("WAVE 9 · EXECUTION", waveHeader(SwarmAgentRole.CONTESTANT))
        assertEquals("WAVE 10 · EXECUTION", formatSwarmWaveHeader(10, emptyList()))
    }

    @Test
    fun formatSwarmWaveHeader_prioritizesPlannerWhenRolesAreMixed() {
        assertEquals(
            "WAVE 11 · PLANNING",
            formatSwarmWaveHeader(
                11,
                listOf(
                    lane("judge", SwarmLaneStatus.COMPLETED, SwarmAgentRole.JUDGE),
                    lane("planner", SwarmLaneStatus.COMPLETED, SwarmAgentRole.PLANNER)
                )
            )
        )
    }

    @Test
    fun laneStatusLabel_returnsSemanticLabelsForEveryStatus() {
        assertEquals("Queued", laneStatusLabel(SwarmLaneStatus.QUEUED))
        assertEquals("Running", laneStatusLabel(SwarmLaneStatus.RUNNING))
        assertEquals("Done", laneStatusLabel(SwarmLaneStatus.COMPLETED))
        assertEquals("Filtered by Safety", laneStatusLabel(SwarmLaneStatus.FILTERED_SAFETY))
        assertEquals("Skipped", laneStatusLabel(SwarmLaneStatus.SKIPPED))
        assertEquals("Failed", laneStatusLabel(SwarmLaneStatus.FAILED))
    }

    private fun waveHeader(role: SwarmAgentRole): String =
        formatSwarmWaveHeader(when (role) {
            SwarmAgentRole.PLANNER -> 1
            SwarmAgentRole.JUDGE -> 2
            SwarmAgentRole.VERIFIER -> 3
            SwarmAgentRole.CRITIC -> 4
            SwarmAgentRole.MAPPER -> 5
            SwarmAgentRole.REDUCER -> 6
            SwarmAgentRole.WEB_SEARCHER -> 7
            SwarmAgentRole.SPECIALIST -> 8
            SwarmAgentRole.CONTESTANT -> 9
            SwarmAgentRole.GAP_DETECTOR -> 12
            SwarmAgentRole.ARCHITECT -> 13
        }, listOf(lane(role.name, SwarmLaneStatus.COMPLETED, role)))

    private fun lane(
        id: String,
        status: SwarmLaneStatus,
        role: SwarmAgentRole = SwarmAgentRole.SPECIALIST
    ) = SwarmLaneTrace(
        laneId = id,
        waveIndex = 0,
        role = role,
        title = id,
        modelId = "test-model",
        accountLabel = "test-account",
        status = status
    )

@Test
    fun swarmRadarAndTraceLayoutConstants_matchReadingColumnAndPeekPolicies() {
        assertEquals(680, SWARM_CARD_MAX_WIDTH_DP)
        assertEquals(12, LIVE_PEEK_INLINE_MAX_LINES)
        assertEquals(1_500L, TRACE_COPY_RESET_DELAY_MILLIS)
    }

}
