package com.example.model

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

object DateUtils {
  private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
  private val monthFormat = SimpleDateFormat("yyyy-MM", Locale.US).apply { isLenient = false }
  private val monthTitleFormat = SimpleDateFormat("MMMM yyyy", Locale.US)
  private val shortMonthTitleFormat = SimpleDateFormat("MMM yyyy", Locale.US)
  private val fullDateFormat = SimpleDateFormat("EEE, MMM d", Locale.US)
  private val shortDayLabelFormat = SimpleDateFormat("d", Locale.US)
  private val weekdayShortFormat = SimpleDateFormat("EEE", Locale.US)
  private val monthDayFormat = SimpleDateFormat("MMM d", Locale.US)

  fun todayDateKey(): String = dateKeyFromCalendar(Calendar.getInstance())

  fun currentMonthKey(): String = monthKeyFromCalendar(Calendar.getInstance())

  fun dateKeyFromMillis(millis: Long): String {
    val cal = Calendar.getInstance().apply { timeInMillis = millis }
    return dateKeyFromCalendar(cal)
  }

  fun millisFromDateKey(dateKey: String): Long {
    val cal = calendarFromDateKey(dateKey)
    return cal.timeInMillis
  }

  fun monthKeyOf(dateKey: String): String =
    if (dateKey.length >= 7) dateKey.substring(0, 7) else currentMonthKey()

  fun shiftDay(dateKey: String, deltaDays: Int): String {
    val cal = calendarFromDateKey(dateKey)
    cal.add(Calendar.DAY_OF_MONTH, deltaDays)
    return dateKeyFromCalendar(cal)
  }

  fun shiftMonth(monthKey: String, deltaMonths: Int): String {
    val cal = calendarFromMonthKey(monthKey)
    cal.add(Calendar.MONTH, deltaMonths)
    return monthKeyFromCalendar(cal)
  }

  fun daysInMonth(monthKey: String): Int {
    val cal = calendarFromMonthKey(monthKey)
    return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
  }

  fun allDateKeysInMonth(monthKey: String): List<String> {
    val cal = calendarFromMonthKey(monthKey)
    val maxDays = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    return (1..maxDays).map { day ->
      cal.set(Calendar.DAY_OF_MONTH, day)
      dateKeyFromCalendar(cal)
    }
  }

  fun trailingDateKeys(endDateKey: String, count: Int): List<String> {
    if (count <= 0) return emptyList()
    return (-(count - 1)..0).map { offset -> shiftDay(endDateKey, offset) }
  }

  fun remainingDaysInMonth(monthKey: String, todayKey: String = todayDateKey()): Int {
    val totalDays = daysInMonth(monthKey)
    val currentMonth = monthKeyOf(todayKey)
    return when {
      monthKey < currentMonth -> 0
      monthKey > currentMonth -> totalDays
      else -> {
        val todayDay = calendarFromDateKey(todayKey).get(Calendar.DAY_OF_MONTH)
        (totalDays - todayDay + 1).coerceAtLeast(1)
      }
    }
  }

  fun elapsedDaysInMonth(monthKey: String, todayKey: String = todayDateKey()): Int {
    val totalDays = daysInMonth(monthKey)
    val currentMonth = monthKeyOf(todayKey)
    return when {
      monthKey < currentMonth -> totalDays
      monthKey > currentMonth -> 1
      else -> calendarFromDateKey(todayKey).get(Calendar.DAY_OF_MONTH).coerceAtLeast(1)
    }
  }

  fun formatMonthTitle(monthKey: String): String =
    monthTitleFormat.format(calendarFromMonthKey(monthKey).time)

  fun formatShortMonthTitle(monthKey: String): String =
    shortMonthTitleFormat.format(calendarFromMonthKey(monthKey).time)

  fun formatFriendlyDate(dateKey: String, todayKey: String = todayDateKey()): String {
    if (dateKey == todayKey) return "Today"
    if (dateKey == shiftDay(todayKey, -1)) return "Yesterday"
    return fullDateFormat.format(calendarFromDateKey(dateKey).time)
  }

  fun formatFullDate(dateKey: String): String =
    fullDateFormat.format(calendarFromDateKey(dateKey).time)

  fun formatDayNumber(dateKey: String): String =
    shortDayLabelFormat.format(calendarFromDateKey(dateKey).time)

  fun formatWeekdayShort(dateKey: String): String =
    weekdayShortFormat.format(calendarFromDateKey(dateKey).time)

  fun formatMonthDay(dateKey: String): String =
    monthDayFormat.format(calendarFromDateKey(dateKey).time)

  fun formatCurrency(cents: Long, includeDecimals: Boolean = true): String {
    val format = NumberFormat.getCurrencyInstance(Locale.US)
    if (!includeDecimals && cents % 100L == 0L) {
      format.maximumFractionDigits = 0
      format.minimumFractionDigits = 0
    } else {
      format.maximumFractionDigits = 2
      format.minimumFractionDigits = 2
    }
    val sign = if (cents < 0) "-" else ""
    return "$sign${format.format(abs(cents) / 100.0)}"
  }

  fun formatCompactCurrency(cents: Long): String {
    val dollars = cents / 100.0
    return when {
      abs(dollars) >= 1000.0 -> String.format(Locale.US, "$%.1fk", dollars / 1000.0)
      cents % 100L == 0L -> String.format(Locale.US, "$%.0f", dollars)
      else -> String.format(Locale.US, "$%.2f", dollars)
    }
  }

  private fun calendarFromDateKey(dateKey: String): Calendar {
    val parsed = runCatching { synchronized(dateFormat) { dateFormat.parse(dateKey) } }.getOrNull()
    return Calendar.getInstance().apply {
      if (parsed != null) time = parsed
      set(Calendar.HOUR_OF_DAY, 12)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }
  }

  private fun calendarFromMonthKey(monthKey: String): Calendar {
    val parsed = runCatching { synchronized(monthFormat) { monthFormat.parse(monthKey) } }.getOrNull()
    return Calendar.getInstance().apply {
      if (parsed != null) time = parsed
      set(Calendar.DAY_OF_MONTH, 1)
      set(Calendar.HOUR_OF_DAY, 12)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }
  }

  private fun dateKeyFromCalendar(cal: Calendar): String =
    synchronized(dateFormat) { dateFormat.format(cal.time) }

  private fun monthKeyFromCalendar(cal: Calendar): String =
    synchronized(monthFormat) { monthFormat.format(cal.time) }
}
