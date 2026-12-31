package com.ahmedbadr.myai

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone
import com.ahmedbadr.myai.data.local.entity.ConversationEntity

class ZunoStage4DrawerTest {

    private val utc: TimeZone = TimeZone.getTimeZone("UTC")
    private val nowMillis: Long = utcMillis(2026, Calendar.DECEMBER, 31, 15, 0)

    @Test
    fun calculateResponsiveDrawerWidthDp_handlesInvalidCompactStandardWideAndTabletWidths() {
        assertEquals(320, calculateResponsiveDrawerWidthDp(0))
        assertEquals(320, calculateResponsiveDrawerWidthDp(-100))
        assertEquals(302, calculateResponsiveDrawerWidthDp(360))
        assertEquals(340, calculateResponsiveDrawerWidthDp(412))
        assertEquals(370, calculateResponsiveDrawerWidthDp(597))
        assertEquals(372, calculateResponsiveDrawerWidthDp(800))
    }

    @Test
    fun formatConversationCountLabel_usesSafeCountsAndSingularGrammar() {
        assertEquals("0 chats", formatConversationCountLabel(-3))
        assertEquals("0 chats", formatConversationCountLabel(0))
        assertEquals("1 chat", formatConversationCountLabel(1))
        assertEquals("2 chats", formatConversationCountLabel(2))
        assertEquals("24 chats", formatConversationCountLabel(24))
    }

    @Test
    fun normalizeDrawerConversationTitle_trimsAndReplacesEmptyOrLegacyTitles() {
        assertEquals("New conversation", normalizeDrawerConversationTitle(""))
        assertEquals("New conversation", normalizeDrawerConversationTitle("   "))
        assertEquals("New conversation", normalizeDrawerConversationTitle("محادثة جديدة"))
        assertEquals("Planning notes", normalizeDrawerConversationTitle("  Planning notes  "))
        assertEquals("أفكار المشروع", normalizeDrawerConversationTitle("  أفكار المشروع  "))
    }

    @Test
    fun resolveConversationRecencyBucket_classifiesUtcCalendarDaysAndInvalidTimestamps() {
        assertEquals(ConversationRecencyBucket.TODAY, resolveConversationRecencyBucket(timestampAtDaysAgo(0), nowMillis, utc))
        assertEquals(ConversationRecencyBucket.YESTERDAY, resolveConversationRecencyBucket(timestampAtDaysAgo(1), nowMillis, utc))
        assertEquals(ConversationRecencyBucket.PREVIOUS_7_DAYS, resolveConversationRecencyBucket(timestampAtDaysAgo(3), nowMillis, utc))
        assertEquals(ConversationRecencyBucket.PREVIOUS_7_DAYS, resolveConversationRecencyBucket(timestampAtDaysAgo(7), nowMillis, utc))
        assertEquals(ConversationRecencyBucket.OLDER, resolveConversationRecencyBucket(timestampAtDaysAgo(8), nowMillis, utc))
        assertEquals(
            ConversationRecencyBucket.OLDER,
            resolveConversationRecencyBucket(0L, nowMillis, utc)
        )
        assertEquals(
            ConversationRecencyBucket.OLDER,
            resolveConversationRecencyBucket(-1L, nowMillis, utc)
        )
    }

    @Test
    fun groupConversationsByRecency_ordersBucketsOmitsEmptyGroupsAndPreservesWithinGroupOrder() {
        val input = listOf(
            conversation("older-first", timestampAtDaysAgo(8)),
            conversation("today-first", timestampAtDaysAgo(0)),
            conversation("three-days", timestampAtDaysAgo(3)),
            conversation("yesterday", timestampAtDaysAgo(1)),
            conversation("seven-days", timestampAtDaysAgo(7)),
            conversation("invalid-older", 0L),
            conversation("today-second", timestampAtDaysAgo(0))
        )

        val groups = groupConversationsByRecency(input, nowMillis, utc)

        assertEquals(
            listOf(
                ConversationRecencyBucket.TODAY,
                ConversationRecencyBucket.YESTERDAY,
                ConversationRecencyBucket.PREVIOUS_7_DAYS,
                ConversationRecencyBucket.OLDER
            ),
            groups.map { it.bucket }
        )
        assertEquals(
            listOf("today-first", "today-second"),
            groups[0].conversations.map { it.id }
        )
        assertEquals(listOf("yesterday"), groups[1].conversations.map { it.id })
        assertEquals(
            listOf("three-days", "seven-days"),
            groups[2].conversations.map { it.id }
        )
        assertEquals(
            listOf("older-first", "invalid-older"),
            groups[3].conversations.map { it.id }
        )

        val onlyToday = groupConversationsByRecency(
            listOf(conversation("single-today", timestampAtDaysAgo(0))),
            nowMillis,
            utc
        )
        assertEquals(listOf(ConversationRecencyBucket.TODAY), onlyToday.map { it.bucket })
    }

    @Test
    fun formatDrawerRelativeTimestamp_formatsRecentAndCalendarDatesInUtc() {
        assertEquals("", formatDrawerRelativeTimestamp(0L, nowMillis, utc))
        assertEquals("", formatDrawerRelativeTimestamp(-10L, nowMillis, utc))
        assertEquals("Now", formatDrawerRelativeTimestamp(nowMillis - 30_000L, nowMillis, utc))
        assertEquals("12m", formatDrawerRelativeTimestamp(nowMillis - 12L * 60_000L, nowMillis, utc))
        assertEquals("2h", formatDrawerRelativeTimestamp(nowMillis - 2L * 3_600_000L, nowMillis, utc))
        assertEquals(
            "Yesterday",
            formatDrawerRelativeTimestamp(utcMillis(2026, Calendar.DECEMBER, 30, 12, 0), nowMillis, utc)
        )
        assertEquals(
            "Dec 20",
            formatDrawerRelativeTimestamp(utcMillis(2026, Calendar.DECEMBER, 20, 9, 0), nowMillis, utc)
        )
        assertEquals(
            "Nov 15, 25",
            formatDrawerRelativeTimestamp(utcMillis(2025, Calendar.NOVEMBER, 15, 9, 0), nowMillis, utc)
        )
    }

    @Test
    fun buildDrawerHighlightedText_blankAndNonMatchingQueriesHaveNoSpanStyles() {
        val blank = buildDrawerHighlightedText("ZUNO chat", "  ", Color.Yellow)
        assertEquals("ZUNO chat", blank.text)
        assertTrue(blank.spanStyles.isEmpty())

        val nonMatching = buildDrawerHighlightedText("ZUNO chat", "Gemini", Color.Yellow)
        assertEquals("ZUNO chat", nonMatching.text)
        assertTrue(nonMatching.spanStyles.isEmpty())
    }

    @Test
    fun buildDrawerHighlightedText_highlightsRepeatedEnglishAndArabicMatchesCaseInsensitively() {
        val highlight = Color(0xFFFFC107)

        val english = buildDrawerHighlightedText("ZUNO zuno", "zUnO", highlight)
        assertEquals("ZUNO zuno", english.text)
        assertEquals(listOf(0 to 4, 5 to 9), english.spanStyles.map { it.start to it.end })
        assertTrue(english.spanStyles.all { it.item.background == highlight })

        val arabic = buildDrawerHighlightedText("مرحبا مرحبا", "مرحبا", highlight)
        assertEquals("مرحبا مرحبا", arabic.text)
        assertEquals(listOf(0 to 5, 6 to 11), arabic.spanStyles.map { it.start to it.end })
        assertTrue(arabic.spanStyles.all { it.item.background == highlight })
    }

    private fun timestampAtDaysAgo(daysAgo: Int): Long {
        val calendar = Calendar.getInstance(utc).apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, -daysAgo)
            set(Calendar.HOUR_OF_DAY, 10)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return calendar.timeInMillis
    }

    private fun conversation(id: String, updatedAt: Long) = ConversationEntity(
        id = id,
        title = id,
        createdAt = updatedAt,
        updatedAt = updatedAt
    )

    private fun utcMillis(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
        Calendar.getInstance(utc).apply {
            clear()
            set(year, month, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
}
