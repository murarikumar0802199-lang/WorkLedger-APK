package com.example.ui.sheets

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppDate
import com.example.data.AttendanceRecord
import com.example.data.DateRangeMode
import com.example.data.DateUtil
import com.example.data.FinanceEntry
import com.example.data.LendingEntry
import com.example.data.SummaryCalculator
import com.example.ui.components.AppDatePickerDialog
import com.example.ui.theme.BorrowedColor
import com.example.ui.theme.EmergencyColor
import com.example.ui.theme.ExpenseColor
import com.example.ui.theme.HolidayColor
import com.example.ui.theme.IncomeColor
import com.example.ui.theme.LentColor
import com.example.ui.theme.OvertimeColor
import com.example.ui.theme.SickColor
import com.example.ui.theme.TardyColor
import com.example.ui.theme.VacationColor
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportSheet(
  activeYear: Int,
  activeMonth: Int,
  initialStart: AppDate,
  initialEnd: AppDate,
  currencySymbol: String,
  attendanceMap: Map<String, AttendanceRecord>,
  financeEntries: List<FinanceEntry>,
  lendingEntries: List<LendingEntry>,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  var mode by remember { mutableStateOf(DateRangeMode.MONTHLY) }
  var customStart by remember { mutableStateOf(initialStart) }
  var customEnd by remember { mutableStateOf(initialEnd) }
  var pickStart by remember { mutableStateOf(false) }
  var pickEnd by remember { mutableStateOf(false) }

  val (start, end) = when (mode) {
    DateRangeMode.MONTHLY -> DateUtil.startOfMonth(activeYear, activeMonth) to DateUtil.endOfMonth(activeYear, activeMonth)
    DateRangeMode.YEARLY -> DateUtil.startOfYear(activeYear) to DateUtil.endOfYear(activeYear)
    DateRangeMode.CUSTOM -> if (customStart <= customEnd) customStart to customEnd else customEnd to customStart
  }

  val report = remember(start, end, attendanceMap, financeEntries, lendingEntries, mode) {
    SummaryCalculator.computeReport(start, end, attendanceMap, financeEntries, lendingEntries, mode)
  }

  val rangeTitle = when (mode) {
    DateRangeMode.MONTHLY -> "${DateUtil.monthFullName(activeMonth)} $activeYear"
    DateRangeMode.YEARLY -> "Full Year $activeYear"
    DateRangeMode.CUSTOM -> "${start.fullLabel()} – ${end.fullLabel()}"
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 6.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text("Report & Summary", style = MaterialTheme.typography.headlineSmall)
          Text(rangeTitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        IconButton(onClick = onDismiss) {
          Icon(Icons.Filled.Close, contentDescription = "Close report")
        }
      }

      // Range mode pills
      Surface(
        modifier = Modifier.fillMaxWidth().height(48.dp),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
      ) {
        Row(modifier = Modifier.fillMaxSize().padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          DateRangeMode.entries.forEach { m ->
            val selected = mode == m
            Box(
              modifier = Modifier
                .weight(1f)
                .fillMaxSize()
                .clip(RoundedCornerShape(9.dp))
                .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
                .clickable { mode = m }
                .testTag("report_mode_${m.name.lowercase()}"),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = m.label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      if (mode == DateRangeMode.CUSTOM) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedButton(onClick = { pickStart = true }, modifier = Modifier.weight(1f).height(48.dp)) {
            Icon(Icons.Filled.DateRange, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Start: ${start.shortLabel()}", maxLines = 1)
          }
          OutlinedButton(onClick = { pickEnd = true }, modifier = Modifier.weight(1f).height(48.dp)) {
            Icon(Icons.Filled.DateRange, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("End: ${end.shortLabel()}", maxLines = 1)
          }
        }
      }

      // Attendance Summary Card
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Attendance Summary", style = MaterialTheme.typography.titleMedium)
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          ReportRow("Vacation", "${SummaryCalculator.formatDays(report.attendance.vacationDays)} days", VacationColor)
          ReportRow("Sick", "${SummaryCalculator.formatDays(report.attendance.sickDays)} days", SickColor)
          ReportRow("Emergency", "${SummaryCalculator.formatDays(report.attendance.emergencyDays)} days", EmergencyColor)
          ReportRow("Holiday", "${SummaryCalculator.formatDays(report.attendance.holidayDays)} days", HolidayColor)
          ReportRow("Overtime", SummaryCalculator.formatHours(report.attendance.overtimeHours), OvertimeColor)
          ReportRow("Tardy", "${report.attendance.tardyMinutes} min (${report.attendance.tardyCount}x)", TardyColor)
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          ReportRow("Work days", "${SummaryCalculator.formatDays(report.attendance.workDays)} days", MaterialTheme.colorScheme.primary)
          ReportRow("Attendance rate", "${report.attendance.attendanceRatePercent.roundToInt()}%", MaterialTheme.colorScheme.primary)
        }
      }

      // Finance & Lending Summary Card
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Income, Expense & Lending", style = MaterialTheme.typography.titleMedium)
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          ReportRow("Total Income", SummaryCalculator.formatCurrency(report.finance.totalIncome, currencySymbol), IncomeColor)
          ReportRow("Total Expense", SummaryCalculator.formatCurrency(report.finance.totalExpense, currencySymbol), ExpenseColor)
          ReportRow(
            "Net Balance",
            SummaryCalculator.formatCurrency(report.finance.netBalance, currencySymbol),
            if (report.finance.netBalance >= 0) IncomeColor else ExpenseColor,
          )
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          ReportRow("Pending Lent (Receive)", SummaryCalculator.formatCurrency(report.finance.pendingLent, currencySymbol), LentColor)
          ReportRow("Pending Borrowed (Pay)", SummaryCalculator.formatCurrency(report.finance.pendingBorrowed, currencySymbol), BorrowedColor)
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Button(
          onClick = {
            val text = buildString {
              appendLine("WorkLedger Summary ($rangeTitle)")
              appendLine("-----------------------------")
              appendLine("Vacation: ${SummaryCalculator.formatDays(report.attendance.vacationDays)} days")
              appendLine("Sick: ${SummaryCalculator.formatDays(report.attendance.sickDays)} days")
              appendLine("Emergency: ${SummaryCalculator.formatDays(report.attendance.emergencyDays)} days")
              appendLine("Holiday: ${SummaryCalculator.formatDays(report.attendance.holidayDays)} days")
              appendLine("Overtime: ${SummaryCalculator.formatHours(report.attendance.overtimeHours)}")
              appendLine("Tardy: ${report.attendance.tardyMinutes} min")
              appendLine("Work days: ${SummaryCalculator.formatDays(report.attendance.workDays)}")
              appendLine("Attendance rate: ${report.attendance.attendanceRatePercent.roundToInt()}%")
              appendLine()
              appendLine("Income: ${SummaryCalculator.formatCurrency(report.finance.totalIncome, currencySymbol)}")
              appendLine("Expense: ${SummaryCalculator.formatCurrency(report.finance.totalExpense, currencySymbol)}")
              appendLine("Net: ${SummaryCalculator.formatCurrency(report.finance.netBalance, currencySymbol)}")
              appendLine("Pending Lent (To Receive): ${SummaryCalculator.formatCurrency(report.finance.pendingLent, currencySymbol)}")
              appendLine("Pending Borrowed (To Pay): ${SummaryCalculator.formatCurrency(report.finance.pendingBorrowed, currencySymbol)}")
            }
            val intent = Intent(Intent.ACTION_SEND).apply {
              type = "text/plain"
              putExtra(Intent.EXTRA_SUBJECT, "WorkLedger Summary - $rangeTitle")
              putExtra(Intent.EXTRA_TEXT, text)
            }
            context.startActivity(Intent.createChooser(intent, "Share Report"))
          },
          modifier = Modifier.fillMaxWidth().height(50.dp).testTag("share_report_button"),
        ) {
          Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text("Share Summary")
        }
      }
    }
  }

  if (pickStart) {
    AppDatePickerDialog(
      initialDate = start,
      onDismiss = { pickStart = false },
      onConfirm = { customStart = it; pickStart = false },
    )
  }
  if (pickEnd) {
    AppDatePickerDialog(
      initialDate = end,
      onDismiss = { pickEnd = false },
      onConfirm = { customEnd = it; pickEnd = false },
    )
  }
}

@Composable
private fun ReportRow(label: String, value: String, color: Color) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      text = value,
      style = MaterialTheme.typography.titleSmall,
      fontWeight = FontWeight.Bold,
      color = color,
    )
  }
}
