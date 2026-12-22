package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BeachAccess
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.HomeWork
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppDate
import com.example.data.AttendanceRecord
import com.example.data.CalendarBrush
import com.example.data.DateUtil
import com.example.data.DayDuration
import com.example.data.FinanceEntry
import com.example.data.LeaveType
import com.example.data.SummaryCalculator
import com.example.data.WorkplaceType
import com.example.ui.theme.EmergencyColor
import com.example.ui.theme.HolidayColor
import com.example.ui.theme.OvertimeColor
import com.example.ui.theme.ProNotesColor
import com.example.ui.theme.ProWorkplaceColor
import com.example.ui.theme.SickColor
import com.example.ui.theme.TardyColor
import com.example.ui.theme.VacationColor
import com.example.ui.theme.WeekendColumnDark
import com.example.ui.theme.WeekendColumnLight
import com.example.ui.theme.WeekendTextColor

@Composable
fun MonthlyCalendarScreen(
  year: Int,
  month: Int,
  selectedDate: AppDate,
  activeBrush: CalendarBrush,
  activeDuration: DayDuration,
  attendanceMap: Map<String, AttendanceRecord>,
  financeEntries: List<FinanceEntry>,
  onShiftMonth: (Int) -> Unit,
  onSelectBrush: (CalendarBrush) -> Unit,
  onSelectDuration: (DayDuration) -> Unit,
  onDateTap: (AppDate) -> Unit,
  onDateLongPressOrDetails: (AppDate) -> Unit,
) {
  val today = remember { AppDate.today() }
  val firstDow = remember(year, month) { AppDate(year, month, 1).dayOfWeekSunZero() }
  val daysInMonth = remember(year, month) { DateUtil.daysInMonth(year, month) }
  val datesWithFinance = remember(year, month, financeEntries) {
    val prefix = String.format("%04d-%02d-", year, month)
    financeEntries.filter { it.date.startsWith(prefix) }.map { it.date }.toSet()
  }
  val weekendTint = if (isSystemInDarkTheme()) WeekendColumnDark else WeekendColumnLight

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background),
  ) {
    // Scrollable header + SUN-SAT calendar grid
    Column(
      modifier = Modifier
        .weight(1f)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 8.dp, vertical = 6.dp),
    ) {
      // Large Month Header Banner + Full/Half-day Toggle
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(
            onClick = { onShiftMonth(-1) },
            modifier = Modifier.testTag("month_prev_button"),
          ) {
            Icon(Icons.Filled.ChevronLeft, contentDescription = "Previous month")
          }
          Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              text = "${DateUtil.monthShortName(month)} $year",
              style = MaterialTheme.typography.headlineMedium,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
            )
            Text(
              text = "Active: ${activeBrush.label}" +
                if (activeBrush in setOf(
                    CalendarBrush.VACATION,
                    CalendarBrush.SICK,
                    CalendarBrush.EMERGENCY,
                    CalendarBrush.HOLIDAY,
                  )
                ) " • ${activeDuration.label}" else "",
              style = MaterialTheme.typography.labelSmall,
              color = brushAccentColor(activeBrush),
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          IconButton(
            onClick = { onShiftMonth(1) },
            modifier = Modifier.testTag("month_next_button"),
          ) {
            Icon(Icons.Filled.ChevronRight, contentDescription = "Next month")
          }
        }
      }

      Spacer(Modifier.height(8.dp))

      // Full-day vs Half-day segmented pill bar + Details quick button
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        DurationPillBar(
          activeDuration = activeDuration,
          onSelect = onSelectDuration,
          modifier = Modifier.weight(1f),
        )
        Surface(
          modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable { onDateLongPressOrDetails(selectedDate) }
            .testTag("day_details_button"),
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Box(
            modifier = Modifier.padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "${selectedDate.shortLabel()} info",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.primary,
              maxLines = 1,
              softWrap = false,
            )
          }
        }
      }

      Spacer(Modifier.height(8.dp))

      // Calendar Card with SUN–SAT headers and shaded weekend columns
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline),
      ) {
        Column(modifier = Modifier.padding(4.dp)) {
          Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
            DateUtil.DAY_HEADERS.forEachIndexed { idx, label ->
              val isWeekend = idx == 0 || idx == 6
              Text(
                text = label,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (isWeekend) WeekendTextColor else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
              )
            }
          }

          val totalCells = firstDow + daysInMonth
          val rows = (totalCells + 6) / 7
          for (r in 0 until rows) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
              for (c in 0 until 7) {
                val dayNum = r * 7 + c - firstDow + 1
                val isWeekend = c == 0 || c == 6
                if (dayNum in 1..daysInMonth) {
                  val date = AppDate(year, month, dayNum)
                  val iso = date.toIso()
                  MonthlyDateCell(
                    dayNum = dayNum,
                    isWeekend = isWeekend,
                    weekendTint = weekendTint,
                    isToday = date == today,
                    isSelected = date == selectedDate,
                    record = attendanceMap[iso],
                    hasFinance = iso in datesWithFinance,
                    onClick = { onDateTap(date) },
                    modifier = Modifier
                      .weight(1f)
                      .padding(vertical = 2.dp),
                  )
                } else {
                  Box(
                    modifier = Modifier
                      .weight(1f)
                      .height(62.dp)
                      .padding(vertical = 2.dp)
                      .clip(RoundedCornerShape(8.dp))
                      .background(if (isWeekend) weekendTint.copy(alpha = 0.5f) else Color.Transparent),
                  )
                }
              }
            }
          }
        }
      }
    }

    // Fixed Bottom 2x4 Action Button Grid (Guaranteed non-truncated labels like "Holiday")
    Surface(
      modifier = Modifier.fillMaxWidth(),
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 2.dp,
      shadowElevation = 4.dp,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          ActionBrushButton(
            brush = CalendarBrush.VACATION,
            label = "Vacation",
            icon = Icons.Filled.BeachAccess,
            accentColor = VacationColor,
            selected = activeBrush == CalendarBrush.VACATION,
            isPro = false,
            onClick = { onSelectBrush(CalendarBrush.VACATION) },
            modifier = Modifier.weight(1f),
          )
          ActionBrushButton(
            brush = CalendarBrush.SICK,
            label = "Sick",
            icon = Icons.Filled.MedicalServices,
            accentColor = SickColor,
            selected = activeBrush == CalendarBrush.SICK,
            isPro = false,
            onClick = { onSelectBrush(CalendarBrush.SICK) },
            modifier = Modifier.weight(1f),
          )
          ActionBrushButton(
            brush = CalendarBrush.EMERGENCY,
            label = "Emergency",
            icon = Icons.Filled.Warning,
            accentColor = EmergencyColor,
            selected = activeBrush == CalendarBrush.EMERGENCY,
            isPro = false,
            onClick = { onSelectBrush(CalendarBrush.EMERGENCY) },
            modifier = Modifier.weight(1f),
          )
          ActionBrushButton(
            brush = CalendarBrush.HOLIDAY,
            label = "Holiday",
            icon = Icons.Filled.Celebration,
            accentColor = HolidayColor,
            selected = activeBrush == CalendarBrush.HOLIDAY,
            isPro = false,
            onClick = { onSelectBrush(CalendarBrush.HOLIDAY) },
            modifier = Modifier.weight(1f),
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          ActionBrushButton(
            brush = CalendarBrush.OVERTIME,
            label = "Overtime",
            icon = Icons.Filled.Schedule,
            accentColor = OvertimeColor,
            selected = activeBrush == CalendarBrush.OVERTIME,
            isPro = false,
            onClick = { onSelectBrush(CalendarBrush.OVERTIME) },
            modifier = Modifier.weight(1f),
          )
          ActionBrushButton(
            brush = CalendarBrush.TARDY,
            label = "Tardy",
            icon = Icons.Filled.Timer,
            accentColor = TardyColor,
            selected = activeBrush == CalendarBrush.TARDY,
            isPro = false,
            onClick = { onSelectBrush(CalendarBrush.TARDY) },
            modifier = Modifier.weight(1f),
          )
          ActionBrushButton(
            brush = CalendarBrush.WORKPLACE,
            label = "Workplace",
            icon = Icons.Filled.HomeWork,
            accentColor = ProWorkplaceColor,
            selected = activeBrush == CalendarBrush.WORKPLACE,
            isPro = true,
            onClick = { onSelectBrush(CalendarBrush.WORKPLACE) },
            modifier = Modifier.weight(1f),
          )
          ActionBrushButton(
            brush = CalendarBrush.NOTES,
            label = "Notes",
            icon = Icons.Filled.EditNote,
            accentColor = ProNotesColor,
            selected = activeBrush == CalendarBrush.NOTES,
            isPro = true,
            onClick = { onSelectBrush(CalendarBrush.NOTES) },
            modifier = Modifier.weight(1f),
          )
        }
      }
    }
  }
}

@Composable
private fun DurationPillBar(
  activeDuration: DayDuration,
  onSelect: (DayDuration) -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.height(48.dp),
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surfaceVariant,
  ) {
    Row(
      modifier = Modifier.fillMaxSize().padding(4.dp),
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      DayDuration.entries.forEach { duration ->
        val selected = duration == activeDuration
        val bg by animateColorAsState(
          if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
          label = "duration_bg",
        )
        Box(
          modifier = Modifier
            .weight(1f)
            .fillMaxSize()
            .clip(RoundedCornerShape(9.dp))
            .background(bg)
            .clickable { onSelect(duration) }
            .testTag("duration_pill_${duration.name.lowercase()}"),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = duration.label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false,
          )
        }
      }
    }
  }
}

@Composable
private fun MonthlyDateCell(
  dayNum: Int,
  isWeekend: Boolean,
  weekendTint: Color,
  isToday: Boolean,
  isSelected: Boolean,
  record: AttendanceRecord?,
  hasFinance: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val leave = record?.parsedLeaveType ?: LeaveType.NONE
  val isHalfLeave = leave != LeaveType.NONE && record?.parsedLeaveDuration == DayDuration.HALF
  val holidayDur = record?.parsedHolidayDuration
  val otHours = record?.overtimeHours ?: 0.0
  val tardyMin = record?.tardyMinutes ?: 0
  val hasWorkplace = (record?.parsedWorkplace ?: WorkplaceType.NONE) != WorkplaceType.NONE
  val hasNote = !record?.note.isNullOrBlank()

  val leaveFill = when (leave) {
    LeaveType.VACATION -> VacationColor
    LeaveType.SICK -> SickColor
    LeaveType.EMERGENCY -> EmergencyColor
    LeaveType.NONE -> Color.Transparent
  }

  val baseBg = if (isWeekend) weekendTint else MaterialTheme.colorScheme.surface
  val borderColor = when {
    holidayDur != null -> HolidayColor
    isSelected -> MaterialTheme.colorScheme.primary
    isToday -> MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
    else -> MaterialTheme.colorScheme.outlineVariant
  }
  val borderWidth = when {
    holidayDur != null -> 2.8.dp
    isSelected -> 2.dp
    isToday -> 1.5.dp
    else -> 0.8.dp
  }

  val textColor = when {
    leave != LeaveType.NONE && !isHalfLeave -> Color.White
    isWeekend -> WeekendTextColor
    else -> MaterialTheme.colorScheme.onSurface
  }

  Box(
    modifier = modifier
      .height(62.dp)
      .clip(RoundedCornerShape(8.dp))
      .background(baseBg)
      .border(borderWidth, borderColor, RoundedCornerShape(8.dp))
      .clickable(onClick = onClick)
      .testTag("date_cell_$dayNum"),
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      // Half-day holiday subtle red left band
      if (holidayDur == DayDuration.HALF && leaveFill == Color.Transparent) {
        drawRect(
          color = HolidayColor.copy(alpha = 0.16f),
          topLeft = Offset.Zero,
          size = Size(size.width * 0.5f, size.height),
        )
      }
      // Leave color fill (Full or Half exact 50% fill)
      if (leaveFill != Color.Transparent) {
        if (isHalfLeave) {
          drawRect(
            color = leaveFill,
            topLeft = Offset.Zero,
            size = Size(size.width * 0.5f, size.height),
          )
        } else {
          drawRect(color = leaveFill)
        }
      }
      // Tardy Grey top-left corner triangle
      if (tardyMin > 0) {
        val tri = Path().apply {
          moveTo(0f, 0f)
          lineTo(size.width * 0.56f, 0f)
          lineTo(0f, size.height * 0.44f)
          close()
        }
        drawPath(tri, TardyColor)
      }
      // Overtime Green bottom-right corner triangle
      if (otHours > 0.0) {
        val tri = Path().apply {
          moveTo(size.width, size.height)
          lineTo(size.width * 0.42f, size.height)
          lineTo(size.width, size.height * 0.52f)
          close()
        }
        drawPath(tri, OvertimeColor)
      }
    }

    // Top-left tardy minutes text
    if (tardyMin > 0) {
      Text(
        text = "$tardyMin",
        color = Color.White,
        fontSize = 8.sp,
        fontWeight = FontWeight.Bold,
        lineHeight = 9.sp,
        modifier = Modifier
          .align(Alignment.TopStart)
          .padding(start = 3.dp, top = 2.dp),
        maxLines = 1,
      )
    }

    // Center Day Numeral (with crisp subtle halo if half-day)
    Box(
      modifier = Modifier
        .align(Alignment.Center)
        .padding(top = 1.dp),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = "$dayNum",
        fontSize = 16.sp,
        fontWeight = if (leave != LeaveType.NONE || holidayDur != null || isToday) FontWeight.Bold else FontWeight.SemiBold,
        color = if (isHalfLeave) MaterialTheme.colorScheme.onSurface else textColor,
        maxLines = 1,
      )
    }

    // Top-right mini dots for Workplace / Note / Finance
    if (hasWorkplace || hasNote || hasFinance) {
      Row(
        modifier = Modifier
          .align(Alignment.TopEnd)
          .padding(end = 3.dp, top = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        if (hasWorkplace) {
          Box(
            modifier = Modifier
              .size(5.dp)
              .clip(CircleShape)
              .background(if (leave != LeaveType.NONE && !isHalfLeave) Color.White else ProWorkplaceColor),
          )
        }
        if (hasNote) {
          Box(
            modifier = Modifier
              .size(5.dp)
              .clip(CircleShape)
              .background(if (leave != LeaveType.NONE && !isHalfLeave) Color(0xFFFFE082) else ProNotesColor),
          )
        }
        if (hasFinance) {
          Box(
            modifier = Modifier
              .size(5.dp)
              .clip(CircleShape)
              .background(if (leave != LeaveType.NONE && !isHalfLeave) Color(0xFFA7F3D0) else Color(0xFFE06D3B)),
          )
        }
      }
    }

    // Bottom-right overtime hours label
    if (otHours > 0.0) {
      Text(
        text = SummaryCalculator.formatHoursCompact(otHours),
        color = Color.White,
        fontSize = 8.5.sp,
        fontWeight = FontWeight.Bold,
        lineHeight = 9.sp,
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .padding(end = 3.dp, bottom = 2.dp),
        maxLines = 1,
      )
    }

    // Bottom-left tiny half/hol indicator
    if (isHalfLeave) {
      Text(
        text = "½",
        color = Color.White,
        fontSize = 8.5.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
          .align(Alignment.BottomStart)
          .padding(start = 3.dp, bottom = 1.dp),
      )
    } else if (holidayDur == DayDuration.HALF) {
      Text(
        text = "H½",
        color = HolidayColor,
        fontSize = 7.5.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
          .align(Alignment.BottomStart)
          .padding(start = 3.dp, bottom = 2.dp),
      )
    }
  }
}

@Composable
private fun ActionBrushButton(
  brush: CalendarBrush,
  label: String,
  icon: ImageVector,
  accentColor: Color,
  selected: Boolean,
  isPro: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier
      .height(58.dp)
      .clip(RoundedCornerShape(12.dp))
      .clickable(onClick = onClick)
      .testTag("brush_button_${brush.name.lowercase()}"),
    shape = RoundedCornerShape(12.dp),
    color = if (selected) accentColor else accentColor.copy(alpha = 0.11f),
    border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) accentColor else accentColor.copy(alpha = 0.35f)),
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 2.dp, vertical = 4.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = if (selected) Color.White else accentColor,
          modifier = Modifier.size(16.dp),
        )
        if (isPro) {
          Spacer(Modifier.width(2.dp))
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(4.dp))
              .background(if (selected) Color.White.copy(alpha = 0.25f) else accentColor.copy(alpha = 0.2f))
              .padding(horizontal = 3.dp, vertical = 0.5.dp),
          ) {
            Text(
              text = "PRO",
              fontSize = 6.5.sp,
              fontWeight = FontWeight.Bold,
              color = if (selected) Color.White else accentColor,
              lineHeight = 8.sp,
              maxLines = 1,
              softWrap = false,
            )
          }
        }
      }
      Spacer(Modifier.height(3.dp))
      // Engineered sizing so "Emergency" and "Holiday" NEVER clip or wrap awkwardly
      Text(
        text = label,
        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
        fontSize = 10.sp,
        fontWeight = FontWeight.SemiBold,
        lineHeight = 12.sp,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Visible,
        textAlign = TextAlign.Center,
      )
    }
  }
}

private fun brushAccentColor(brush: CalendarBrush): Color = when (brush) {
  CalendarBrush.VACATION -> VacationColor
  CalendarBrush.SICK -> SickColor
  CalendarBrush.EMERGENCY -> EmergencyColor
  CalendarBrush.HOLIDAY -> HolidayColor
  CalendarBrush.OVERTIME -> OvertimeColor
  CalendarBrush.TARDY -> TardyColor
  CalendarBrush.WORKPLACE -> ProWorkplaceColor
  CalendarBrush.NOTES -> ProNotesColor
}
