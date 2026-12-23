package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class LeaveType(val label: String) {
  NONE("None"),
  VACATION("Vacation"),
  SICK("Sick"),
  EMERGENCY("Emergency");

  companion object {
    fun safeParse(raw: String?): LeaveType =
      entries.firstOrNull { it.name == raw } ?: NONE
  }
}

enum class DayDuration(val label: String, val units: Double) {
  FULL("Full day", 1.0),
  HALF("Half day", 0.5);

  companion object {
    fun safeParse(raw: String?): DayDuration =
      entries.firstOrNull { it.name == raw } ?: FULL
  }
}

enum class WorkplaceType(val label: String) {
  NONE("None"),
  OFFICE("Office"),
  HOME("Home"),
  COWORK("Co-work"),
  FIELD("Field"),
  TRIP("Trip");

  companion object {
    fun safeParse(raw: String?): WorkplaceType =
      entries.firstOrNull { it.name == raw } ?: NONE
  }
}

enum class FinanceType(val label: String) {
  INCOME("Income"),
  EXPENSE("Expense");

  companion object {
    fun safeParse(raw: String?): FinanceType =
      entries.firstOrNull { it.name == raw } ?: EXPENSE
  }
}

enum class LendingDirection(val label: String) {
  LENT("Lent (To Receive)"),
  BORROWED("Borrowed (To Pay)");

  companion object {
    fun safeParse(raw: String?): LendingDirection =
      entries.firstOrNull { it.name == raw } ?: LENT
  }
}

enum class LendingStatus(val label: String) {
  PENDING("Pending"),
  SETTLED("Settled");

  companion object {
    fun safeParse(raw: String?): LendingStatus =
      entries.firstOrNull { it.name == raw } ?: PENDING
  }
}

enum class CalendarBrush(val label: String) {
  VACATION("Vacation"),
  SICK("Sick"),
  EMERGENCY("Emergency"),
  HOLIDAY("Holiday"),
  OVERTIME("Overtime"),
  TARDY("Tardy"),
  WORKPLACE("Workplace"),
  NOTES("Notes"),
}

enum class YearlyFilter(val label: String) {
  ALL("ALL"),
  VACATION("Vacation"),
  SICK("Sick"),
  EMERGENCY("Emergency"),
  OVERTIME("Overtime"),
  TARDY("Tardy"),
  HOLIDAY("Holiday"),
}

enum class AppTab(val label: String) {
  YEAR("Year"),
  MONTH("Month"),
  FINANCE("Finance"),
  TASKS("Tasks"),
  ANALYTICS("Analytics"),
}

enum class DateRangeMode(val label: String) {
  MONTHLY("Monthly"),
  YEARLY("Yearly"),
  CUSTOM("Custom"),
}

@Keep
@IgnoreExtraProperties
data class AttendanceRecord(
  @DocumentId val id: String = "",
  val userId: String = "",
  val date: String = "",
  val leaveType: String = LeaveType.NONE.name,
  val leaveDuration: String = DayDuration.FULL.name,
  val holiday: String = "NONE", // NONE, FULL, HALF
  val overtimeHours: Double = 0.0,
  val tardyMinutes: Int = 0,
  val workplace: String = WorkplaceType.NONE.name,
  val note: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val parsedLeaveType: LeaveType get() = LeaveType.safeParse(leaveType)
  val parsedLeaveDuration: DayDuration get() = DayDuration.safeParse(leaveDuration)
  val parsedHolidayDuration: DayDuration?
    get() = when (holiday) {
      "FULL" -> DayDuration.FULL
      "HALF" -> DayDuration.HALF
      else -> null
    }
  val parsedWorkplace: WorkplaceType get() = WorkplaceType.safeParse(workplace)

  fun hasAnyData(): Boolean =
    parsedLeaveType != LeaveType.NONE ||
      parsedHolidayDuration != null ||
      overtimeHours > 0.0 ||
      tardyMinutes > 0 ||
      parsedWorkplace != WorkplaceType.NONE ||
      note.isNotBlank()
}

@Keep
@IgnoreExtraProperties
data class FinanceEntry(
  @DocumentId val id: String = "",
  val userId: String = "",
  val date: String = "",
  val type: String = FinanceType.EXPENSE.name,
  val category: String = "Other",
  val amount: Double = 0.0,
  val note: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val parsedType: FinanceType get() = FinanceType.safeParse(type)
}

@Keep
@IgnoreExtraProperties
data class LendingEntry(
  @DocumentId val id: String = "",
  val userId: String = "",
  val date: String = "",
  val direction: String = LendingDirection.LENT.name,
  val personName: String = "",
  val amount: Double = 0.0,
  val dueDate: String = "",
  val note: String = "",
  val status: String = LendingStatus.PENDING.name,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val parsedDirection: LendingDirection get() = LendingDirection.safeParse(direction)
  val parsedStatus: LendingStatus get() = LendingStatus.safeParse(status)
}

@Keep
@IgnoreExtraProperties
data class UserSettings(
  @DocumentId val id: String = "settings",
  val userId: String = "",
  val currencyCode: String = AppConfig.DEFAULT_CURRENCY_CODE,
  val currencySymbol: String = AppConfig.DEFAULT_CURRENCY_SYMBOL,
  val defaultWorkHoursPerDay: Double = AppConfig.DEFAULT_WORK_HOURS_PER_DAY,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}

data class AttendanceSummary(
  val startDate: AppDate,
  val endDate: AppDate,
  val vacationDays: Double,
  val sickDays: Double,
  val emergencyDays: Double,
  val holidayDays: Double,
  val overtimeHours: Double,
  val tardyMinutes: Int,
  val tardyCount: Int,
  val overtimeDaysCount: Int,
  val workDays: Double,
  val scheduledWorkDays: Double,
  val attendanceRatePercent: Double,
  val workplaceCounts: Map<WorkplaceType, Int>,
  val notesCount: Int,
)

data class PeriodFinanceBucket(
  val label: String,
  val income: Double,
  val expense: Double,
)

data class FinanceSummary(
  val totalIncome: Double,
  val totalExpense: Double,
  val netBalance: Double,
  val pendingLent: Double,
  val pendingBorrowed: Double,
  val settledLent: Double,
  val settledBorrowed: Double,
  val incomeCount: Int,
  val expenseCount: Int,
  val expenseByCategory: Map<String, Double>,
  val periodBuckets: List<PeriodFinanceBucket>,
)

data class CombinedReport(
  val attendance: AttendanceSummary,
  val finance: FinanceSummary,
)
