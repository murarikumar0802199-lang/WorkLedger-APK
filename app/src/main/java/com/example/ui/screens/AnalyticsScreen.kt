package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.DonutLarge
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppDate
import com.example.data.CombinedReport
import com.example.data.DateRangeMode
import com.example.data.DateUtil
import com.example.data.PeriodFinanceBucket
import com.example.data.SummaryCalculator
import com.example.data.WorkplaceType
import com.example.ui.components.AppDatePickerDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.BorrowedColor
import com.example.ui.theme.EmergencyColor
import com.example.ui.theme.ExpenseColor
import com.example.ui.theme.HolidayColor
import com.example.ui.theme.IncomeColor
import com.example.ui.theme.LentColor
import com.example.ui.theme.OvertimeColor
import com.example.ui.theme.ProWorkplaceColor
import com.example.ui.theme.SickColor
import com.example.ui.theme.TardyColor
import com.example.ui.theme.VacationColor
import com.example.ui.theme.WorkplaceCoworkColor
import com.example.ui.theme.WorkplaceFieldColor
import com.example.ui.theme.WorkplaceHomeColor
import com.example.ui.theme.WorkplaceOfficeColor
import com.example.ui.theme.WorkplaceTripColor
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun AnalyticsScreen(
  mode: DateRangeMode,
  activeYear: Int,
  activeMonth: Int,
  customStart: AppDate,
  customEnd: AppDate,
  report: CombinedReport,
  currencySymbol: String,
  onChangeMode: (DateRangeMode) -> Unit,
  onChangeCustomRange: (AppDate, AppDate) -> Unit,
) {
  var pickStart by remember { mutableStateOf(false) }
  var pickEnd by remember { mutableStateOf(false) }

  val windowLabel = when (mode) {
    DateRangeMode.MONTHLY -> "${DateUtil.monthFullName(activeMonth)} $activeYear"
    DateRangeMode.YEARLY -> "Full Year $activeYear"
    DateRangeMode.CUSTOM -> "${customStart.shortLabel()} – ${customEnd.fullLabel()}"
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 12.dp, vertical = 10.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Mode Switcher: Monthly / Yearly / Custom
    Surface(
      modifier = Modifier.fillMaxWidth().height(48.dp),
      shape = RoundedCornerShape(12.dp),
      color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
      Row(
        modifier = Modifier.fillMaxSize().padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        DateRangeMode.entries.forEach { m ->
          val selected = mode == m
          Box(
            modifier = Modifier
              .weight(1f)
              .fillMaxSize()
              .clip(RoundedCornerShape(9.dp))
              .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
              .clickable { onChangeMode(m) }
              .testTag("analytics_mode_${m.name.lowercase()}"),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = m.label,
              style = MaterialTheme.typography.labelLarge,
              color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
            )
          }
        }
      }
    }

    if (mode == DateRangeMode.CUSTOM) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedButton(
          onClick = { pickStart = true },
          modifier = Modifier.weight(1f).height(48.dp),
        ) {
          Icon(Icons.Filled.DateRange, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("From: ${customStart.shortLabel()}", maxLines = 1, fontSize = 12.sp)
        }
        OutlinedButton(
          onClick = { pickEnd = true },
          modifier = Modifier.weight(1f).height(48.dp),
        ) {
          Icon(Icons.Filled.DateRange, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("To: ${customEnd.shortLabel()}", maxLines = 1, fontSize = 12.sp)
        }
      }
    } else {
      Text(
        text = windowLabel,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 4.dp),
      )
    }

    // Top Summary KPI Grid (2x2)
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      KpiCard(
        title = "Overtime",
        value = SummaryCalculator.formatHours(report.attendance.overtimeHours),
        subtitle = "${report.attendance.overtimeDaysCount} days logged",
        icon = Icons.Filled.Schedule,
        accent = OvertimeColor,
        modifier = Modifier.weight(1f),
      )
      KpiCard(
        title = "Tardy",
        value = "${report.attendance.tardyMinutes}m",
        subtitle = "${report.attendance.tardyCount} late entries",
        icon = Icons.Filled.Timer,
        accent = TardyColor,
        modifier = Modifier.weight(1f),
      )
    }
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      KpiCard(
        title = "Net Balance",
        value = SummaryCalculator.formatCurrencyCompact(report.finance.netBalance, currencySymbol),
        subtitle = "In ${SummaryCalculator.formatCurrencyCompact(report.finance.totalIncome, currencySymbol)}",
        icon = Icons.Filled.TrendingUp,
        accent = if (report.finance.netBalance >= 0) IncomeColor else ExpenseColor,
        modifier = Modifier.weight(1f),
      )
      KpiCard(
        title = "Attendance",
        value = "${report.attendance.attendanceRatePercent.roundToInt()}%",
        subtitle = "${SummaryCalculator.formatDays(report.attendance.workDays)} work days",
        icon = Icons.Filled.Verified,
        accent = VacationColor,
        modifier = Modifier.weight(1f),
      )
    }

    // Chart 1: Leaves & Attendance Bar Chart
    LeavesBarChartCard(
      vacationDays = report.attendance.vacationDays,
      sickDays = report.attendance.sickDays,
      emergencyDays = report.attendance.emergencyDays,
      holidayDays = report.attendance.holidayDays,
    )

    // Chart 2: Workplace (PRO) Donut Chart
    WorkplaceDonutChartCard(
      workplaceCounts = report.attendance.workplaceCounts,
    )

    // Chart 3: Income & Spend Graph Card
    IncomeSpendChartCard(
      buckets = report.finance.periodBuckets,
      totalIncome = report.finance.totalIncome,
      totalExpense = report.finance.totalExpense,
      pendingLent = report.finance.pendingLent,
      pendingBorrowed = report.finance.pendingBorrowed,
      currencySymbol = currencySymbol,
    )

    Spacer(Modifier.height(10.dp))
  }

  if (pickStart) {
    AppDatePickerDialog(
      initialDate = customStart,
      onDismiss = { pickStart = false },
      onConfirm = {
        onChangeCustomRange(it, customEnd)
        pickStart = false
      },
    )
  }
  if (pickEnd) {
    AppDatePickerDialog(
      initialDate = customEnd,
      onDismiss = { pickEnd = false },
      onConfirm = {
        onChangeCustomRange(customStart, it)
        pickEnd = false
      },
    )
  }
}

@Composable
private fun KpiCard(
  title: String,
  value: String,
  subtitle: String,
  icon: ImageVector,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
        )
        Box(
          modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(accent.copy(alpha = 0.14f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(16.dp),
          )
        }
      }
      Text(
        text = value,
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
        color = accent,
        maxLines = 1,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun LeavesBarChartCard(
  vacationDays: Double,
  sickDays: Double,
  emergencyDays: Double,
  holidayDays: Double,
) {
  val items = listOf(
    Triple("Vacation", vacationDays, VacationColor),
    Triple("Sick", sickDays, SickColor),
    Triple("Emergency", emergencyDays, EmergencyColor),
    Triple("Holiday", holidayDays, HolidayColor),
  )
  val total = items.sumOf { it.second }
  val maxVal = max(1.0, items.maxOf { it.second })

  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Leaves & Attendance",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = "${SummaryCalculator.formatDays(total)} days",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      if (total <= 0.0) {
        EmptyStateCard(
          icon = Icons.Filled.BarChart,
          title = "No leave or holiday entries",
          message = "Mark days on the Month calendar to see your bar chart update live.",
        )
      } else {
        val trackColor = MaterialTheme.colorScheme.surfaceVariant
        Row(
          modifier = Modifier.fillMaxWidth().height(168.dp),
          horizontalArrangement = Arrangement.SpaceEvenly,
          verticalAlignment = Alignment.Bottom,
        ) {
          items.forEach { (label, value, color) ->
            val ratio = (value / maxVal).toFloat().coerceIn(0f, 1f)
            Column(
              modifier = Modifier.weight(1f),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Bottom,
            ) {
              Text(
                text = SummaryCalculator.formatDays(value),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = color,
              )
              Spacer(Modifier.height(4.dp))
              Canvas(
                modifier = Modifier
                  .width(34.dp)
                  .height(114.dp),
              ) {
                drawRoundRect(
                  color = trackColor,
                  cornerRadius = CornerRadius(10f, 10f),
                )
                if (ratio > 0f) {
                  val barH = max(12f, size.height * ratio)
                  drawRoundRect(
                    color = color,
                    topLeft = Offset(0f, size.height - barH),
                    size = Size(size.width, barH),
                    cornerRadius = CornerRadius(10f, 10f),
                  )
                }
              }
              Spacer(Modifier.height(6.dp))
              Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
                textAlign = TextAlign.Center,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun WorkplaceDonutChartCard(
  workplaceCounts: Map<WorkplaceType, Int>,
) {
  val slices = listOf(
    Triple(WorkplaceType.OFFICE, workplaceCounts[WorkplaceType.OFFICE] ?: 0, WorkplaceOfficeColor),
    Triple(WorkplaceType.HOME, workplaceCounts[WorkplaceType.HOME] ?: 0, WorkplaceHomeColor),
    Triple(WorkplaceType.COWORK, workplaceCounts[WorkplaceType.COWORK] ?: 0, WorkplaceCoworkColor),
    Triple(WorkplaceType.FIELD, workplaceCounts[WorkplaceType.FIELD] ?: 0, WorkplaceFieldColor),
    Triple(WorkplaceType.TRIP, workplaceCounts[WorkplaceType.TRIP] ?: 0, WorkplaceTripColor),
  )
  val total = slices.sumOf { it.second }

  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = "Workplace",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(6.dp))
              .background(ProWorkplaceColor.copy(alpha = 0.16f))
              .padding(horizontal = 6.dp, vertical = 2.dp),
          ) {
            Text(
              text = "PRO",
              fontSize = 9.sp,
              fontWeight = FontWeight.Bold,
              color = ProWorkplaceColor,
            )
          }
        }
        Text(
          text = "$total tagged days",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      if (total == 0) {
        EmptyStateCard(
          icon = Icons.Filled.DonutLarge,
          title = "No workplace tags yet",
          message = "Use the PRO Workplace button on the Month screen to tag Office, Home, Co-work, Field, or Trip.",
        )
      } else {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          Box(
            modifier = Modifier.size(136.dp),
            contentAlignment = Alignment.Center,
          ) {
            val emptyRingColor = MaterialTheme.colorScheme.surfaceVariant
            Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
              val strokeWidth = 22.dp.toPx()
              drawArc(
                color = emptyRingColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokeWidth),
              )
              var startAngle = -90f
              slices.filter { it.second > 0 }.forEach { (_, count, color) ->
                val sweep = (count.toFloat() / total.toFloat()) * 360f
                drawArc(
                  color = color,
                  startAngle = startAngle,
                  sweepAngle = max(2f, sweep - 2f),
                  useCenter = false,
                  style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
                )
                startAngle += sweep
              }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text(
                text = "$total",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = "days",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            slices.forEach { (type, count, color) ->
              val pct = if (total > 0) ((count * 100.0) / total).roundToInt() else 0
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Box(
                    modifier = Modifier
                      .size(10.dp)
                      .clip(CircleShape)
                      .background(color),
                  )
                  Text(
                    text = type.label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                  )
                }
                Text(
                  text = "$count ($pct%)",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun IncomeSpendChartCard(
  buckets: List<PeriodFinanceBucket>,
  totalIncome: Double,
  totalExpense: Double,
  pendingLent: Double,
  pendingBorrowed: Double,
  currencySymbol: String,
) {
  val hasData = totalIncome > 0.0 || totalExpense > 0.0
  val maxVal = max(1.0, buckets.maxOfOrNull { max(it.income, it.expense) } ?: 1.0)

  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Income & Spend",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          LegendDot("In", IncomeColor)
          LegendDot("Out", ExpenseColor)
        }
      }

      if (!hasData) {
        EmptyStateCard(
          icon = Icons.Filled.ShowChart,
          title = "No income or spend data yet",
          message = "Log daily transactions in the Finance tab to populate this chart.",
        )
      } else {
        val barTrack = MaterialTheme.colorScheme.surfaceVariant
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .height(150.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.Bottom,
        ) {
          buckets.forEach { b ->
            val inRatio = (b.income / maxVal).toFloat().coerceIn(0f, 1f)
            val exRatio = (b.expense / maxVal).toFloat().coerceIn(0f, 1f)
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Bottom,
              modifier = Modifier.width(if (buckets.size <= 5) 56.dp else 40.dp),
            ) {
              Canvas(modifier = Modifier.fillMaxWidth().height(118.dp)) {
                val barW = (size.width - 8f) / 2f
                drawRoundRect(
                  color = barTrack,
                  topLeft = Offset(0f, 0f),
                  size = Size(barW, size.height),
                  cornerRadius = CornerRadius(6f, 6f),
                )
                drawRoundRect(
                  color = barTrack,
                  topLeft = Offset(barW + 8f, 0f),
                  size = Size(barW, size.height),
                  cornerRadius = CornerRadius(6f, 6f),
                )
                if (inRatio > 0f) {
                  val h = max(8f, size.height * inRatio)
                  drawRoundRect(
                    color = IncomeColor,
                    topLeft = Offset(0f, size.height - h),
                    size = Size(barW, h),
                    cornerRadius = CornerRadius(6f, 6f),
                  )
                }
                if (exRatio > 0f) {
                  val h = max(8f, size.height * exRatio)
                  drawRoundRect(
                    color = ExpenseColor,
                    topLeft = Offset(barW + 8f, size.height - h),
                    size = Size(barW, h),
                    cornerRadius = CornerRadius(6f, 6f),
                  )
                }
              }
              Spacer(Modifier.height(4.dp))
              Text(
                text = b.label,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
              )
            }
          }
        }
      }

      // Totals & Lending Highlight Strip
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        SummaryPill(
          label = "Total In",
          value = SummaryCalculator.formatCurrency(totalIncome, currencySymbol),
          color = IncomeColor,
          modifier = Modifier.weight(1f),
        )
        SummaryPill(
          label = "Total Out",
          value = SummaryCalculator.formatCurrency(totalExpense, currencySymbol),
          color = ExpenseColor,
          modifier = Modifier.weight(1f),
        )
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        SummaryPill(
          label = "Pending Receive",
          value = SummaryCalculator.formatCurrency(pendingLent, currencySymbol),
          color = LentColor,
          modifier = Modifier.weight(1f),
        )
        SummaryPill(
          label = "Pending Pay",
          value = SummaryCalculator.formatCurrency(pendingBorrowed, currencySymbol),
          color = BorrowedColor,
          modifier = Modifier.weight(1f),
        )
      }
    }
  }
}

@Composable
private fun LegendDot(label: String, color: Color) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Box(
      modifier = Modifier
        .size(8.dp)
        .clip(CircleShape)
        .background(color),
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
private fun SummaryPill(
  label: String,
  value: String,
  color: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(10.dp),
    color = color.copy(alpha = 0.1f),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
      )
      Text(
        text = value,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}
