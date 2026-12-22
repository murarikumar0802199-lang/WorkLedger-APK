package com.example.data

import java.util.Calendar
import java.util.Locale

/**
 * Lightweight, immutable calendar date safe on API 24+ without desugaring.
 * month is 1-based (1 = Jan, 12 = Dec). day is 1-based.
 */
data class AppDate(val year: Int, val month: Int, val day: Int) : Comparable<AppDate> {

  fun toIso(): String = String.format(Locale.US, "%04d-%02d-%02d", year, month, day)

  /** Day of week where 0 = Sunday, 1 = Monday, ..., 6 = Saturday. */
  fun dayOfWeekSunZero(): Int {
    val cal = toCalendar()
    return cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
  }

  fun isWeekend(): Boolean {
    val dow = dayOfWeekSunZero()
    return dow == 0 || dow == 6
  }

  fun shortLabel(): String = "$day ${DateUtil.monthShortName(month)}"

  fun fullLabel(): String = "$day ${DateUtil.monthShortName(month)} $year"

  fun plusDays(days: Int): AppDate {
    val cal = toCalendar()
    cal.add(Calendar.DAY_OF_MONTH, days)
    return fromCalendar(cal)
  }

  fun toEpochMillis(): Long = toCalendar().timeInMillis

  private fun toCalendar(): Calendar = Calendar.getInstance().apply {
    set(Calendar.YEAR, year)
    set(Calendar.MONTH, month - 1)
    set(Calendar.DAY_OF_MONTH, day)
    set(Calendar.HOUR_OF_DAY, 12)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
  }

  override fun compareTo(other: AppDate): Int {
    if (year != other.year) return year.compareTo(other.year)
    if (month != other.month) return month.compareTo(other.month)
    return day.compareTo(other.day)
  }

  companion object {
    fun today(): AppDate = fromCalendar(Calendar.getInstance())

    fun fromCalendar(cal: Calendar): AppDate = AppDate(
      year = cal.get(Calendar.YEAR),
      month = cal.get(Calendar.MONTH) + 1,
      day = cal.get(Calendar.DAY_OF_MONTH),
    )

    fun fromEpochMillis(millis: Long): AppDate {
      val cal = Calendar.getInstance().apply { timeInMillis = millis }
      return fromCalendar(cal)
    }

    fun parse(iso: String): AppDate? {
      if (iso.length != 10 || iso[4] != '-' || iso[7] != '-') return null
      val y = iso.substring(0, 4).toIntOrNull() ?: return null
      val m = iso.substring(5, 7).toIntOrNull() ?: return null
      val d = iso.substring(8, 10).toIntOrNull() ?: return null
      if (m !in 1..12) return null
      if (d !in 1..DateUtil.daysInMonth(y, m)) return null
      return AppDate(y, m, d)
    }
  }
}

object DateUtil {
  private val SHORT_MONTHS = arrayOf(
    "Jan", "Feb", "Mar", "Apr", "May", "Jun",
    "Jul", "Aug", "Sep", "Oct", "Nov", "Dec",
  )

  private val FULL_MONTHS = arrayOf(
    "January", "February", "March", "April", "May", "June",
    "July", "August", "September", "October", "November", "December",
  )

  val DAY_HEADERS = listOf("SUN", "MON", "TUE", "WED", "THU", "FRI", "SAT")

  fun monthShortName(month: Int): String = SHORT_MONTHS.getOrElse(month - 1) { "Jan" }

  fun monthFullName(month: Int): String = FULL_MONTHS.getOrElse(month - 1) { "January" }

  fun isLeapYear(year: Int): Boolean =
    (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)

  fun daysInMonth(year: Int, month: Int): Int = when (month) {
    1, 3, 5, 7, 8, 10, 12 -> 31
    4, 6, 9, 11 -> 30
    2 -> if (isLeapYear(year)) 29 else 28
    else -> 30
  }

  fun startOfMonth(year: Int, month: Int): AppDate = AppDate(year, month, 1)

  fun endOfMonth(year: Int, month: Int): AppDate = AppDate(year, month, daysInMonth(year, month))

  fun startOfYear(year: Int): AppDate = AppDate(year, 1, 1)

  fun endOfYear(year: Int): AppDate = AppDate(year, 12, 31)

  fun daysBetweenInclusive(start: AppDate, end: AppDate): Int {
    if (start > end) return 0
    val diffMs = end.toEpochMillis() - start.toEpochMillis()
    return (diffMs / (24L * 60L * 60L * 1000L)).toInt() + 1
  }

  fun iterateDays(start: AppDate, end: AppDate): List<AppDate> {
    if (start > end) return emptyList()
    val result = mutableListOf<AppDate>()
    var current = start
    var guard = 0
    while (current <= end && guard < 4000) {
      result.add(current)
      current = current.plusDays(1)
      guard++
    }
    return result
  }

  fun shiftMonth(year: Int, month: Int, delta: Int): Pair<Int, Int> {
    val totalMonths = year * 12 + (month - 1) + delta
    val newYear = totalMonths / 12
    val newMonth = (totalMonths % 12) + 1
    return if (newMonth <= 0) (newYear - 1) to (newMonth + 12) else newYear to newMonth
  }
}
