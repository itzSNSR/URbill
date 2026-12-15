package com.snsr.urbill.model

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/*
 * Date filters and ordering for History.
 *
 * A saved bill carries its own business day as `yyyy-MM-dd` (`Bill.localDate`), written in the
 * shop's local zone when the bill was saved. Filters compare that stored text, never the phone's
 * current zone, so a bill does not move between days when the owner travels. A bill with no saved
 * date (an old import that only knew "Today") matches no date filter: it is never given an invented
 * date. It stays visible under "All time".
 */
object HistoryFilter {

    val DATE_KEYS = listOf("all", "today", "yesterday", "week", "month", "custom")

    fun dateLabel(key: String): String = when (key) {
        "today" -> "Today"
        "yesterday" -> "Yesterday"
        "week" -> "This week"
        "month" -> "This month"
        "custom" -> "Custom date range"
        else -> "All time"
    }

    /** Parses a stored business date. Blank or malformed text returns null. */
    fun parse(text: String): LocalDate? = try {
        if (text.isBlank()) null else LocalDate.parse(text)
    } catch (_: Exception) {
        null
    }

    /**
     * True when a bill's stored date falls inside the selected filter.
     *
     * "This week" is the current Monday to Sunday. "This month" is the current calendar month. A
     * custom range includes both end days and accepts an open start or end.
     */
    fun inRange(
        localDate: String,
        key: String,
        from: String = "",
        to: String = "",
        today: LocalDate = LocalDate.now()
    ): Boolean {
        if (key == "all" || key.isBlank()) return true
        val day = parse(localDate) ?: return false
        return when (key) {
            "today" -> day == today
            "yesterday" -> day == today.minusDays(1)
            "week" -> {
                val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                day >= monday && day <= monday.plusDays(6)
            }
            "month" -> day.year == today.year && day.monthValue == today.monthValue
            "custom" -> {
                val start = parse(from)
                val end = parse(to)
                if (start == null && end == null) true
                else (start == null || day >= start) && (end == null || day <= end)
            }
            else -> true
        }
    }

    /**
     * The stored ISO date as the owner reads it: 2026-12-14 becomes 14/12/2026.
     *
     * Storage stays ISO so comparisons and sorting never depend on the display format. A blank or
     * malformed value is returned unchanged, so an old import is never given a fake date.
     */
    fun displayDate(iso: String): String {
        val day = parse(iso) ?: return iso
        return "%02d/%02d/%04d".format(day.dayOfMonth, day.monthValue, day.year)
    }

    /** A short human note for the History header, for example "Today · 3 bills". */
    fun rangeHint(key: String, from: String, to: String): String = when (key) {
        "today", "yesterday", "week", "month", "all" -> dateLabel(key)
        "custom" -> if (from.isNotBlank() && to.isNotBlank()) "${displayDate(from)} → ${displayDate(to)}"
        else if (from.isNotBlank()) "From ${displayDate(from)}"
        else if (to.isNotBlank()) "Until ${displayDate(to)}"
        else "Custom date range"
        else -> ""
    }

    /**
     * Validates a custom range. Returns an error message, or null when it can be applied.
     *
     * Both ends are optional, but at least one must be a real date, and the start cannot be after
     * the end. A future date is allowed: an owner may look ahead at a planned range.
     */
    fun rangeProblem(from: String, to: String): String? {
        if (from.isBlank() && to.isBlank()) return "Choose a start or an end date"
        val start = if (from.isBlank()) null else parse(from) ?: return "The start date is not a valid date"
        val end = if (to.isBlank()) null else parse(to) ?: return "The end date is not a valid date"
        if (start != null && end != null && start.isAfter(end)) return "The start date is after the end date"
        return null
    }

    /**
     * Deterministic order.
     *
     * Newest and oldest sort by the saved creation time, then by sequence and bill number, so two
     * bills saved in the same millisecond always keep one order. Amount sorts keep the same
     * tiebreakers instead of leaving equal totals in list order, which changes after an edit.
     */
    fun sort(bills: List<Bill>, sort: String): List<Bill> = when (sort) {
        "old" -> bills.sortedWith(
            compareBy<Bill> { it.createdAtMs }.thenBy { it.seq }.thenBy { it.no }
        )
        "high" -> bills.sortedWith(
            compareByDescending<Bill> { it.totalPaise }.thenByDescending { it.createdAtMs }.thenBy { it.no }
        )
        "low" -> bills.sortedWith(
            compareBy<Bill> { it.totalPaise }.thenByDescending { it.createdAtMs }.thenBy { it.no }
        )
        else -> bills.sortedWith(
            compareByDescending<Bill> { it.createdAtMs }.thenByDescending { it.seq }.thenByDescending { it.no }
        )
    }
}
