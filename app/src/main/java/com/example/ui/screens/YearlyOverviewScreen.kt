package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppDate
import com.example.data.AttendanceRecord
import com.example.data.DateUtil
import com.example.data.DayDuration
import com.example.data.LeaveType
import com.example.data.SummaryCalculator
import com.example.data.YearlyFilter
import com.example.ui.theme.AllFilterColor
import com.example.ui.theme.EmergencyColor
import com.example.ui.theme.HolidayColor
import com.example.ui.theme.OvertimeColor
import com.example.ui.theme.SickColor
import com.example.ui.theme.TardyColor
import com.example.ui.theme.VacationColor
import com.example.ui.theme.WeekendTextColor

@Composable
fun YearlyOverviewScreen(
  year: Int,
  attendanceMap: Map<String, AttendanceRecord>,
  activeFilter: YearlyFilter,
  onSelectFilter: (YearlyFilter) -> Unit,
  onOpenMonth: (Int, Int) -> Unit,
) {
  val yearSummary = remember(year, attendanceMap) {
    SummaryCalculator.computeAttendance(
      startDate = DateUtil.startOfYear(year),
      endDate = DateUtil.endOfYear(year),
      attendanceMap = attendanceMap,
    )
  }

  val filterCountLabel = remember(activeFilter, yearSummary) {
    when (activeFilter) {
      YearlyFilter.ALL -> "${SummaryCalculator.formatDays(yearSummary.vacationDays + yearSummary.sickDays + yearSummary.emergencyDays)} leaves • ${SummaryCalculator.formatHours(yearSummary.overtimeHours)} OT"
      YearlyFilter.VACATION -> "${SummaryCalculator.formatDays(yearSummary.vacationDays)} vacation days in $year"
      YearlyFilter.SICK -> "${SummaryCalculator.formatDays(yearSummary.sickDays)} sick days in $year"
      YearlyFilter.EMERGENCY -> "${SummaryCalculator.formatDays(yearSummary.emergencyDays)} emergency days in $year"
      YearlyFilter.OVERTIME -> "${SummaryCalculator.formatHours(yearSummary.overtimeHours)} overtime (${yearSummary.overtimeDaysCount} days)"
      YearlyFilter.TARDY -> "${yearSummary.tardyMinutes}m tardy (${yearSummary.tardyCount} days)"
      YearlyFilter.HOLIDAY -> "${SummaryCalculator.formatDays(yearSummary.holidayDays)} holidays in $year"
    }
  }

  Row(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background),
  ) {
    // Left main 3x4 grid of all 12 months + active filter summary chip
    Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
      // Compact active filter indicator bar
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = filterColor(activeFilter).copy(alpha = 0.14f),
        ) {
          Text(
            text = "${activeFilter.label}: $filterCountLabel",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = filterColor(activeFilter),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 8.dp, end = 6.dp, top = 2.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        items(12) { index ->
          val month = index + 1
          MiniMonthCard(
            year = year,
            month = month,
            attendanceMap = attendanceMap,
            activeFilter = activeFilter,
            onClick = { onOpenMonth(year, month) },
          )
        }
      }
    }

    // Right-side clickable vertical color-coded filter tabs (Screen 1 reference)
    VerticalFilterStrip(
      activeFilter = activeFilter,
      onSelectFilter = onSelectFilter,
    )
  }
}

@Composable
private fun VerticalFilterStrip(
  activeFilter: YearlyFilter,
  onSelectFilter: (YearlyFilter) -> Unit,
) {
  Column(
    modifier = Modifier
      .width(42.dp)
      .fillMaxHeight()
      .background(MaterialTheme.colorScheme.surface)
      .border(width = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
      .verticalScroll(rememberScrollState())
      .padding(vertical = 4.dp, horizontal = 3.dp),
    verticalArrangement = Arrangement.spacedBy(4.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    YearlyFilter.entries.forEach { filter ->
      val selected = filter == activeFilter
      val color = filterColor(filter)
      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .height(66.dp)
          .clip(RoundedCornerShape(8.dp))
          .clickable { onSelectFilter(filter) }
          .testTag("yearly_filter_${filter.name.lowercase()}"),
        shape = RoundedCornerShape(8.dp),
        color = if (selected) color else color.copy(alpha = 0.14f),
        border = if (selected) BorderStroke(1.5.dp, color) else null,
      ) {
        Column(
          modifier = Modifier.fillMaxSize().padding(2.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center,
        ) {
          // Display crisp abbreviated vertical letters stacked or tight horizontal badge
          Text(
            text = when (filter) {
              YearlyFilter.ALL -> "ALL"
              YearlyFilter.VACATION -> "VAC"
              YearlyFilter.SICK -> "SCK"
              YearlyFilter.EMERGENCY -> "EMG"
              YearlyFilter.OVERTIME -> "OT"
              YearlyFilter.TARDY -> "TRD"
              YearlyFilter.HOLIDAY -> "HOL"
            },
            color = if (selected) Color.White else color,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            textAlign = TextAlign.Center,
          )
          Spacer(Modifier.height(2.dp))
          Text(
            text = when (filter) {
              YearlyFilter.ALL -> "•"
              YearlyFilter.VACATION -> "V"
              YearlyFilter.SICK -> "S"
              YearlyFilter.EMERGENCY -> "E"
              YearlyFilter.OVERTIME -> "O"
              YearlyFilter.TARDY -> "T"
              YearlyFilter.HOLIDAY -> "H"
            },
            color = if (selected) Color.White.copy(alpha = 0.85f) else color.copy(alpha = 0.7f),
            fontSize = 8.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
          )
        }
      }
    }
  }
}

@Composable
private fun MiniMonthCard(
  year: Int,
  month: Int,
  attendanceMap: Map<String, AttendanceRecord>,
  activeFilter: YearlyFilter,
  onClick: () -> Unit,
) {
  val today = remember { AppDate.today() }
  val isCurrentMonth = today.year == year && today.month == month
  val firstDow = remember(year, month) { AppDate(year, month, 1).dayOfWeekSunZero() }
  val daysInMonth = remember(year, month) { DateUtil.daysInMonth(year, month) }

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .testTag("mini_month_${year}_$month"),
    shape = RoundedCornerShape(10.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(
      width = if (isCurrentMonth) 1.5.dp else 0.75.dp,
      color = if (isCurrentMonth) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
    ),
    shadowElevation = if (isCurrentMonth) 2.dp else 0.dp,
  ) {
    Column(modifier = Modifier.padding(horizontal = 4.dp, vertical = 5.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = DateUtil.monthShortName(month),
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.Bold,
          color = if (isCurrentMonth) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
        )
        // Compact marker count for active filter inside this month
        val monthHits = remember(year, month, attendanceMap, activeFilter) {
          var count = 0
          for (d in 1..daysInMonth) {
            val rec = attendanceMap[AppDate(year, month, d).toIso()]
            if (SummaryCalculator.matchesYearlyFilter(rec, activeFilter)) count++
          }
          count
        }
        if (monthHits > 0) {
          Text(
            text = "$monthHits",
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            color = filterColor(activeFilter),
          )
        }
      }

      Spacer(Modifier.height(2.dp))

      // Tiny S M T W T F S header row
      Row(modifier = Modifier.fillMaxWidth()) {
        val initials = listOf("S", "M", "T", "W", "T", "F", "S")
        initials.forEachIndexed { idx, ch ->
          Text(
            text = ch,
            modifier = Modifier.weight(1f),
            fontSize = 6.5.sp,
            textAlign = TextAlign.Center,
            fontWeight = FontWeight.SemiBold,
            color = if (idx == 0 || idx == 6) WeekendTextColor else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Spacer(Modifier.height(1.dp))

      val totalCells = firstDow + daysInMonth
      val rows = (totalCells + 6) / 7
      for (r in 0 until rows) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(vertical = 0.5.dp),
          horizontalArrangement = Arrangement.spacedBy(0.5.dp),
        ) {
          for (c in 0 until 7) {
            val dayNum = r * 7 + c - firstDow + 1
            if (dayNum in 1..daysInMonth) {
              val date = AppDate(year, month, dayNum)
              val rec = attendanceMap[date.toIso()]
              val isToday = date == today
              MiniDayCell(
                dayNum = dayNum,
                isWeekend = c == 0 || c == 6,
                isToday = isToday,
                record = rec,
                activeFilter = activeFilter,
                modifier = Modifier.weight(1f).aspectRatio(0.95f),
              )
            } else {
              Spacer(modifier = Modifier.weight(1f).aspectRatio(0.95f))
            }
          }
        }
      }
    }
  }
}

@Composable
private fun MiniDayCell(
  dayNum: Int,
  isWeekend: Boolean,
  isToday: Boolean,
  record: AttendanceRecord?,
  activeFilter: YearlyFilter,
  modifier: Modifier = Modifier,
) {
  val matches = activeFilter == YearlyFilter.ALL || SummaryCalculator.matchesYearlyFilter(record, activeFilter)
  val showLeave = record != null && record.parsedLeaveType != LeaveType.NONE &&
    (activeFilter == YearlyFilter.ALL ||
      (activeFilter == YearlyFilter.VACATION && record.parsedLeaveType == LeaveType.VACATION) ||
      (activeFilter == YearlyFilter.SICK && record.parsedLeaveType == LeaveType.SICK) ||
      (activeFilter == YearlyFilter.EMERGENCY && record.parsedLeaveType == LeaveType.EMERGENCY))
  val showHoliday = record?.parsedHolidayDuration != null &&
    (activeFilter == YearlyFilter.ALL || activeFilter == YearlyFilter.HOLIDAY)
  val showOvertime = (record?.overtimeHours ?: 0.0) > 0.0 &&
    (activeFilter == YearlyFilter.ALL || activeFilter == YearlyFilter.OVERTIME)
  val showTardy = (record?.tardyMinutes ?: 0) > 0 &&
    (activeFilter == YearlyFilter.ALL || activeFilter == YearlyFilter.TARDY)

  val fillColor = when {
    showLeave && record?.parsedLeaveType == LeaveType.VACATION -> VacationColor
    showLeave && record?.parsedLeaveType == LeaveType.SICK -> SickColor
    showLeave && record?.parsedLeaveType == LeaveType.EMERGENCY -> EmergencyColor
    else -> Color.Transparent
  }
  val isHalfLeave = showLeave && record?.parsedLeaveDuration == DayDuration.HALF
  val textColor = when {
    showLeave && !isHalfLeave -> Color.White
    isWeekend -> WeekendTextColor
    else -> MaterialTheme.colorScheme.onSurface
  }

  Box(
    modifier = modifier
      .alpha(if (matches) 1f else 0.22f)
      .clip(RoundedCornerShape(2.dp))
      .then(
        if (showHoliday) Modifier.border(1.2.dp, HolidayColor, RoundedCornerShape(2.dp))
        else if (isToday) Modifier.border(0.9.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(2.dp))
        else Modifier,
      ),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      if (fillColor != Color.Transparent) {
        if (isHalfLeave) {
          drawRect(color = fillColor, topLeft = Offset.Zero, size = Size(size.width * 0.52f, size.height))
        } else {
          drawRect(color = fillColor)
        }
      }
      if (showOvertime) {
        val tri = Path().apply {
          moveTo(size.width, size.height)
          lineTo(size.width * 0.48f, size.height)
          lineTo(size.width, size.height * 0.48f)
          close()
        }
        drawPath(tri, OvertimeColor)
      }
      if (showTardy) {
        val tri = Path().apply {
          moveTo(0f, 0f)
          lineTo(size.width * 0.5f, 0f)
          lineTo(0f, size.height * 0.5f)
          close()
        }
        drawPath(tri, TardyColor)
      }
    }
    Text(
      text = "$dayNum",
      fontSize = 6.2.sp,
      fontWeight = if (showLeave || showHoliday || isToday) FontWeight.Bold else FontWeight.Normal,
      color = textColor,
      lineHeight = 7.sp,
    )
  }
}

private fun filterColor(filter: YearlyFilter): Color = when (filter) {
  YearlyFilter.ALL -> AllFilterColor
  YearlyFilter.VACATION -> VacationColor
  YearlyFilter.SICK -> SickColor
  YearlyFilter.EMERGENCY -> EmergencyColor
  YearlyFilter.OVERTIME -> OvertimeColor
  YearlyFilter.TARDY -> TardyColor
  YearlyFilter.HOLIDAY -> HolidayColor
}
