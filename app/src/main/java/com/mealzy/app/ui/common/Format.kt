package com.mealzy.app.ui.common

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** 1500 -> "1,500" */
fun formatInt(n: Int): String = String.format(Locale.US, "%,d", n)

/** At most two decimals: 1.0 -> "1", 0.5 -> "0.5", 0.25 -> "0.25" */
fun formatNumber(v: Double): String =
    String.format(Locale.US, "%.2f", v).trimEnd('0').trimEnd('.')

private val fullDate = DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.ENGLISH)
private val shortDate = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH)
private val shortDateYear = DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.ENGLISH)

/** "December 10, 2026" */
fun formatFullDate(date: LocalDate): String = date.format(fullDate)

/** "Thu, Dec 10, 2026" */
fun formatShortDate(date: LocalDate): String = date.format(shortDateYear)

/** "Today", or "Thu, Dec 10" (with the year when it isn't the current year). */
fun dayLabel(date: LocalDate, today: LocalDate): String = when {
    date == today -> "Today"
    date.year == today.year -> date.format(shortDate)
    else -> formatShortDate(date)
}
