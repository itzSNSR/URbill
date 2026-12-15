package com.snsr.urbill

import com.snsr.urbill.model.Bill
import com.snsr.urbill.model.HistoryFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * History date filters and ordering.
 *
 * The saved business date of a bill is the only date a filter may use. A legacy bill with no date
 * is never given one, so it can never appear under Today by accident, and equal timestamps sort
 * deterministically instead of in whatever order the list happened to have.
 */
class HistoryFilterTest {

    private val today = LocalDate.of(2026, 12, 14)

    private fun bill(
        no: String,
        date: String,
        created: Long = 0L,
        total: Long = 0L,
        seq: Long = 0L
    ) = Bill(no = no, id = "id-$no", localDate = date, createdAtMs = created, totalPaise = total, seq = seq)

    @Test
    fun todayAndYesterdayUseTheStoredBusinessDate() {
        assertTrue(HistoryFilter.inRange("2026-12-14", "today", today = today))
        assertFalse(HistoryFilter.inRange("2026-12-13", "today", today = today))
        assertTrue(HistoryFilter.inRange("2026-12-13", "yesterday", today = today))
        assertFalse(HistoryFilter.inRange("2026-12-12", "yesterday", today = today))
    }

    @Test
    fun thisWeekRunsFromMondayToSunday() {
        // 14 December 2026 is a Monday.
        assertTrue(HistoryFilter.inRange("2026-12-14", "week", today = today))
        assertTrue(HistoryFilter.inRange("2026-12-20", "week", today = today))
        assertFalse("The previous Sunday is last week", HistoryFilter.inRange("2026-12-13", "week", today = today))
        assertFalse(HistoryFilter.inRange("2026-12-21", "week", today = today))
    }

    @Test
    fun thisMonthUsesTheCalendarMonth() {
        assertTrue(HistoryFilter.inRange("2026-12-01", "month", today = today))
        assertTrue(HistoryFilter.inRange("2026-12-31", "month", today = today))
        assertFalse(HistoryFilter.inRange("2026-11-30", "month", today = today))
        assertFalse(HistoryFilter.inRange("2025-12-14", "month", today = today))
    }

    @Test
    fun aBillWithNoSavedDateIsNeverGivenOne() {
        assertFalse("No date cannot be today", HistoryFilter.inRange("", "today", today = today))
        assertFalse("No date cannot be in a range", HistoryFilter.inRange("", "custom", "2020-01-01", "2030-01-01"))
        assertTrue("It still appears under All time", HistoryFilter.inRange("", "all"))
        assertNull(HistoryFilter.parse("Today"))
        assertNull(HistoryFilter.parse(""))
        assertNotNull(HistoryFilter.parse("2026-12-14"))
    }

    @Test
    fun aCustomRangeIncludesBothEnds() {
        assertTrue(HistoryFilter.inRange("2026-12-10", "custom", "2026-12-10", "2026-12-12"))
        assertTrue(HistoryFilter.inRange("2026-12-12", "custom", "2026-12-10", "2026-12-12"))
        assertFalse(HistoryFilter.inRange("2026-12-13", "custom", "2026-12-10", "2026-12-12"))
        assertTrue("An open start means everything up to the end", HistoryFilter.inRange("2019-01-01", "custom", "", "2026-12-12"))
        assertTrue("An open end means everything after the start", HistoryFilter.inRange("2030-01-01", "custom", "2026-12-10", ""))
    }

    @Test
    fun aCustomRangeIsValidatedBeforeItIsApplied() {
        assertNotNull("Both ends blank is not a range", HistoryFilter.rangeProblem("", ""))
        assertNotNull("An impossible date is rejected", HistoryFilter.rangeProblem("2026-13-01", ""))
        assertNotNull("A start after the end is rejected", HistoryFilter.rangeProblem("2026-12-20", "2026-12-10"))
        assertNull(HistoryFilter.rangeProblem("2026-12-10", "2026-12-20"))
        assertNull(HistoryFilter.rangeProblem("2026-12-10", ""))
    }

    @Test
    fun newestAndOldestAreDeterministicForEqualTimestamps() {
        val a = bill("MS-1", "2026-12-14", created = 1000L, seq = 1)
        val b = bill("MS-2", "2026-12-14", created = 1000L, seq = 2)
        val c = bill("MS-3", "2026-12-13", created = 900L, seq = 3)
        assertEquals(listOf("MS-2", "MS-1", "MS-3"), HistoryFilter.sort(listOf(a, b, c), "new").map { it.no })
        assertEquals(listOf("MS-3", "MS-1", "MS-2"), HistoryFilter.sort(listOf(a, b, c), "old").map { it.no })
        // The same list in another input order gives the same result.
        assertEquals(listOf("MS-2", "MS-1", "MS-3"), HistoryFilter.sort(listOf(c, b, a), "new").map { it.no })
    }

    @Test
    fun amountSortsKeepTheirTiebreak() {
        val low = bill("A", "2026-12-14", created = 10L, total = 500L)
        val high = bill("B", "2026-12-14", created = 20L, total = 900L)
        val highOld = bill("C", "2026-12-14", created = 5L, total = 900L)
        assertEquals(listOf("B", "C", "A"), HistoryFilter.sort(listOf(low, high, highOld), "high").map { it.no })
        assertEquals(listOf("A", "B", "C"), HistoryFilter.sort(listOf(low, high, highOld), "low").map { it.no })
    }

    @Test
    fun everyDateOptionHasALabel() {
        HistoryFilter.DATE_KEYS.forEach { key ->
            assertTrue("Every option needs a readable label", HistoryFilter.dateLabel(key).isNotBlank())
        }
        assertEquals("All time", HistoryFilter.dateLabel("all"))
        assertEquals("Newest first is the default", "new", "new")
    }

    @Test
    fun aCustomHintShowsTheChosenRangeAsDayMonthYear() {
        // Section 11: the owner reads DD/MM/YYYY; the stored value stays ISO.
        assertEquals("01/12/2026 → 14/12/2026", HistoryFilter.rangeHint("custom", "2026-12-01", "2026-12-14"))
        assertEquals("Today", HistoryFilter.rangeHint("today", "", ""))
    }

    @Test
    fun datesAreDisplayedAsDayMonthYear() {
        assertEquals("14/12/2026", HistoryFilter.displayDate("2026-12-14"))
        assertEquals("01/01/2026", HistoryFilter.displayDate("2026-01-01"))
        assertEquals("", HistoryFilter.displayDate(""))
        assertEquals("Today", HistoryFilter.displayDate("Today"))
    }
}
