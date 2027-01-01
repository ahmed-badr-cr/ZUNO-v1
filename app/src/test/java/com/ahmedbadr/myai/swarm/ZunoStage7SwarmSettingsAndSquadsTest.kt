package com.ahmedbadr.myai.swarm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ZunoStage7SwarmSettingsAndSquadsTest {

    @Test
    fun formatReadyKeysLabel_clampsNegativeAndFormatsSingularAndPluralCounts() {
        assertEquals("0 keys ready", formatReadyKeysLabel(-1))
        assertEquals("0 keys ready", formatReadyKeysLabel(0))
        assertEquals("1 key ready", formatReadyKeysLabel(1))
        assertEquals("2 keys ready", formatReadyKeysLabel(2))
        assertEquals("12 keys ready", formatReadyKeysLabel(12))
    }

    @Test
    fun formatSquadEditorCharCounter_clampsLengthAndMaximumSafely() {
        assertEquals("0/48", formatSquadEditorCharCounter(0, 48))
        assertEquals("14/48", formatSquadEditorCharCounter(14, 48))
        assertEquals("420/1000", formatSquadEditorCharCounter(420, 1000))
        assertEquals("0/48", formatSquadEditorCharCounter(-5, 48))
        assertEquals("3/1", formatSquadEditorCharCounter(3, 0))
    }

    @Test
    fun shouldUseWideSquadIdentityRow_respectsViewportThreshold() {
        assertEquals(false, shouldUseWideSquadIdentityRow(360))
        assertEquals(false, shouldUseWideSquadIdentityRow(412))
        assertEquals(false, shouldUseWideSquadIdentityRow(459))
        assertEquals(true, shouldUseWideSquadIdentityRow(460))
        assertEquals(true, shouldUseWideSquadIdentityRow(597))
    }

    @Test
    fun resolveSquadEditorValidationHint_returnsHintForInvalidSquadNameOrMembers() {
        val validMembers = listOf(
            member("one", "Researcher", "Research the topic"),
            member("two", "Reviewer", "Review the findings")
        )

        assertEquals("Add a squad name and fill every member's name & role to save", resolveSquadEditorValidationHint("", validMembers))
        assertNotNull(resolveSquadEditorValidationHint("   ", validMembers))
        assertNotNull(
            resolveSquadEditorValidationHint(
                "One member",
                listOf(member("one", "Researcher", "Research the topic"))
            )
        )
        assertNotNull(
            resolveSquadEditorValidationHint(
                "Blank member name",
                listOf(
                    member("one", "", "Research the topic"),
                    member("two", "Reviewer", "Review the findings")
                )
            )
        )
        assertNotNull(
            resolveSquadEditorValidationHint(
                "Blank member instruction",
                listOf(
                    member("one", "Researcher", ""),
                    member("two", "Reviewer", "Review the findings")
                )
            )
        )
    }

    @Test
    fun resolveSquadEditorValidationHint_returnsNullForCompleteValidSquad() {
        val members = listOf(
            member("one", "Researcher", "Research the topic"),
            member("two", "Reviewer", "Review the findings")
        )

        assertNull(resolveSquadEditorValidationHint("Valid squad", members))
    }

    private fun member(id: String, name: String, instruction: String) =
        CustomSquadMember(id = id, name = name, instruction = instruction)
}
