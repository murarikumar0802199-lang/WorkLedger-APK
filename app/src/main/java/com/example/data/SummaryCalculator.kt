package com.example.data

import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Single Source of Truth pure computation engine for Yearly, Monthly, Custom Range,
 * Reports, and Analytics KPI/Chart figures.
 */
object SummaryCalculator {

  fun computeReport(
    startDate: AppDate,
    endDate: AppDate,
    attendanceMap: Map<String, AttendanceRecord>,
    financeEntries: List<FinanceEntry>,
    lendingEntries: List<LendingEntry>,
    mode: DateRangeMode = DateRangeMode.MONTHLY,
  ): CombinedReport {
    val safeStart = if (startDate <= endDate) startDate else endDate
    val safeEnd = if (startDate <= endDate) endDate else startDate
    val attendance = computeAttendance(safeStart, safeEnd, attendanceMap)
    val finance = computeFinance(safeStart, safeEnd, financeEntries, lendingEntries, mode)
    return CombinedReport(attendance = attendance, finance = finance)
  }

  fun computeAttendance(
    startDate: AppDate,
    endDate: AppDate,
    attendanceMap: Map<String, AttendanceRecord>,
  ): AttendanceSummary {
    var vacationDays = 0.0
    var sickDays = 0.0
    var emergencyDays = 0.0
    var holidayDays = 0.0
    var overtimeHours = 0.0
    var tardyMinutes = 0
    var tardyCount = 0
    var overtimeDaysCount = 0
    var notesCount = 0
    var scheduledWeekdays = 0.0
    var deductedFromWorkdays = 0.0

    val workplaceCounts = linkedMapOf(
      WorkplaceType.OFFICE to 0,
      WorkplaceType.HOME to 0,
      WorkplaceType.COWORK to 0,
      WorkplaceType.FIELD to 0,
      WorkplaceType.TRIP to 0,
    )

    val days = DateUtil.iterateDays(startDate, endDate)
    for (day in days) {
      val iso = day.toIso()
      val rec = attendanceMap[iso]
      val isWeekday = !day.isWeekend()

      if (isWeekday) {
        scheduledWeekdays += 1.0
      }

      if (rec != null) {
        val leave = rec.parsedLeaveType
        val leaveUnits = if (leave != LeaveType.NONE) rec.parsedLeaveDuration.units else 0.0
        when (leave) {
          LeaveType.VACATION -> vacationDays += leaveUnits
          LeaveType.SICK -> sickDays += leaveUnits
          LeaveType.EMERGENCY -> emergencyDays += leaveUnits
          LeaveType.NONE -> Unit
        }

        val holidayUnits = rec.parsedHolidayDuration?.units ?: 0.0
        holidayDays += holidayUnits

        if (isWeekday) {
          deductedFromWorkdays += (leaveUnits + holidayUnits).coerceAtMost(1.0)
        }

        if (rec.overtimeHours > 0.0) {
          overtimeHours += rec.overtimeHours
          overtimeDaysCount++
        }

        if (rec.tardyMinutes > 0) {
          tardyMinutes += rec.tardyMinutes
          tardyCount++
        }

        val wp = rec.parsedWorkplace
        if (wp != WorkplaceType.NONE) {
          workplaceCounts[wp] = (workplaceCounts[wp] ?: 0) + 1
        }

        if (rec.note.isNotBlank()) {
          notesCount++
        }
      }
    }

    val effectiveScheduled = max(0.0, scheduledWeekdays - holidayDays.coerceAtMost(scheduledWeekdays))
    val workDays = max(0.0, scheduledWeekdays - deductedFromWorkdays)
    val rate = if (effectiveScheduled > 0.0) {
      ((workDays / effectiveScheduled) * 100.0).coerceIn(0.0, 100.0)
    } else {
      100.0
    }

    return AttendanceSummary(
      startDate = startDate,
      endDate = endDate,
      vacationDays = vacationDays,
      sickDays = sickDays,
      emergencyDays = emergencyDays,
      holidayDays = holidayDays,
      overtimeHours = overtimeHours,
      tardyMinutes = tardyMinutes,
      tardyCount = tardyCount,
      overtimeDaysCount = overtimeDaysCount,
      workDays = workDays,
      scheduledWorkDays = scheduledWeekdays,
      attendanceRatePercent = rate,
      workplaceCounts = workplaceCounts,
      notesCount = notesCount,
    )
  }

  fun computeFinance(
    startDate: AppDate,
    endDate: AppDate,
    financeEntries: List<FinanceEntry>,
    lendingEntries: List<LendingEntry>,
    mode: DateRangeMode,
  ): FinanceSummary {
    val startIso = startDate.toIso()
    val endIso = endDate.toIso()

    var totalIncome = 0.0
    var totalExpense = 0.0
    var incomeCount = 0
    var expenseCount = 0
    val expenseByCat = mutableMapOf<String, Double>()

    val filteredFinance = financeEntries.filter { it.date in startIso..endIso }
    for (entry in filteredFinance) {
      when (entry.parsedType) {
        FinanceType.INCOME -> {
          totalIncome += entry.amount
          incomeCount++
        }
        FinanceType.EXPENSE -> {
          totalExpense += entry.amount
          expenseCount++
          expenseByCat[entry.category] = (expenseByCat[entry.category] ?: 0.0) + entry.amount
        }
      }
    }

    var pendingLent = 0.0
    var pendingBorrowed = 0.0
    var settledLent = 0.0
    var settledBorrowed = 0.0

    val filteredLending = lendingEntries.filter { it.date in startIso..endIso }
    for (entry in filteredLending) {
      when (entry.parsedDirection) {
        LendingDirection.LENT -> {
          if (entry.parsedStatus == LendingStatus.PENDING) pendingLent += entry.amount
          else settledLent += entry.amount
        }
        LendingDirection.BORROWED -> {
          if (entry.parsedStatus == LendingStatus.PENDING) pendingBorrowed += entry.amount
          else settledBorrowed += entry.amount
        }
      }
    }

    val buckets = buildPeriodBuckets(startDate, endDate, filteredFinance, mode)

    return FinanceSummary(
      totalIncome = totalIncome,
      totalExpense = totalExpense,
      netBalance = totalIncome - totalExpense,
      pendingLent = pendingLent,
      pendingBorrowed = pendingBorrowed,
      settledLent = settledLent,
      settledBorrowed = settledBorrowed,
      incomeCount = incomeCount,
      expenseCount = expenseCount,
      expenseByCategory = expenseByCat,
      periodBuckets = buckets,
    )
  }

  private fun buildPeriodBuckets(
    startDate: AppDate,
    endDate: AppDate,
    entries: List<FinanceEntry>,
    mode: DateRangeMode,
  ): List<PeriodFinanceBucket> {
    if (mode == DateRangeMode.YEARLY || DateUtil.daysBetweenInclusive(startDate, endDate) > 62) {
      val byMonth = linkedMapOf<String, Pair<Double, Double>>()
      if (startDate.year == endDate.year) {
        for (m in startDate.month..endDate.month) {
          byMonth[DateUtil.monthShortName(m)] = 0.0 to 0.0
        }
      }
      for (entry in entries) {
        val d = AppDate.parse(entry.date) ?: continue
        val key = if (startDate.year == endDate.year) {
          DateUtil.monthShortName(d.month)
        } else {
          "${DateUtil.monthShortName(d.month)} ${d.year % 100}"
        }
        val prev = byMonth[key] ?: (0.0 to 0.0)
        byMonth[key] = if (entry.parsedType == FinanceType.INCOME) {
          (prev.first + entry.amount) to prev.second
        } else {
          prev.first to (prev.second + entry.amount)
        }
      }
      return byMonth.entries.map { PeriodFinanceBucket(it.key, it.value.first, it.value.second) }
    } else {
      // Weekly buckets W1..W5 for monthly/short ranges
      val weekTotals = Array(5) { 0.0 to 0.0 }
      for (entry in entries) {
        val d = AppDate.parse(entry.date) ?: continue
        val idx = ((d.day - 1) / 7).coerceIn(0, 4)
        val prev = weekTotals[idx]
        weekTotals[idx] = if (entry.parsedType == FinanceType.INCOME) {
          (prev.first + entry.amount) to prev.second
        } else {
          prev.first to (prev.second + entry.amount)
        }
      }
      val totalWeeks = if (DateUtil.daysInMonth(startDate.year, startDate.month) > 28) 5 else 4
      return (0 until totalWeeks).map { i ->
        PeriodFinanceBucket("W${i + 1}", weekTotals[i].first, weekTotals[i].second)
      }
    }
  }

  fun matchesYearlyFilter(rec: AttendanceRecord?, filter: YearlyFilter): Boolean {
    if (rec == null || !rec.hasAnyData()) return false
    return when (filter) {
      YearlyFilter.ALL -> true
      YearlyFilter.VACATION -> rec.parsedLeaveType == LeaveType.VACATION
      YearlyFilter.SICK -> rec.parsedLeaveType == LeaveType.SICK
      YearlyFilter.EMERGENCY -> rec.parsedLeaveType == LeaveType.EMERGENCY
      YearlyFilter.OVERTIME -> rec.overtimeHours > 0.0
      YearlyFilter.TARDY -> rec.tardyMinutes > 0
      YearlyFilter.HOLIDAY -> rec.parsedHolidayDuration != null
    }
  }

  fun formatHours(hours: Double): String {
    if (hours <= 0.0) return "0h"
    val rounded = (hours * 10.0).roundToInt() / 10.0
    return if (rounded % 1.0 == 0.0) "${rounded.toInt()}h" else String.format(Locale.US, "%.1fh", rounded)
  }

  fun formatHoursCompact(hours: Double): String {
    val rounded = (hours * 10.0).roundToInt() / 10.0
    return if (rounded % 1.0 == 0.0) "${rounded.toInt()}" else String.format(Locale.US, "%.1f", rounded)
  }

  fun formatDays(days: Double): String {
    val rounded = (days * 10.0).roundToInt() / 10.0
    return if (rounded % 1.0 == 0.0) "${rounded.toInt()}" else String.format(Locale.US, "%.1f", rounded)
  }

  fun formatCurrency(amount: Double, symbol: String): String {
    val absVal = abs(amount)
    val nf = NumberFormat.getNumberInstance(Locale("en", "IN"))
    nf.minimumFractionDigits = if (absVal % 1.0 == 0.0) 0 else 2
    nf.maximumFractionDigits = 2
    val sign = if (amount < 0.0) "-" else ""
    return "$sign$symbol${nf.format(absVal)}"
  }

  fun formatCurrencyCompact(amount: Double, symbol: String): String {
    val absVal = abs(amount)
    val sign = if (amount < 0.0) "-" else ""
    return when {
      absVal >= 100000.0 -> "$sign$symbol${String.format(Locale.US, "%.1fL", absVal / 100000.0)}"
      absVal >= 1000.0 -> "$sign$symbol${String.format(Locale.US, "%.1fk", absVal / 1000.0)}"
      else -> "$sign$symbol${absVal.roundToInt()}"
    }
  }
}
