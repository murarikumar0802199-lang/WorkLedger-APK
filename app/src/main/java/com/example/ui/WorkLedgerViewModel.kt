package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppConfig
import com.example.data.AppDate
import com.example.data.AppTab
import com.example.data.AttendanceRecord
import com.example.data.BackupPayload
import com.example.data.CalendarBrush
import com.example.data.CombinedReport
import com.example.data.DateRangeMode
import com.example.data.DateUtil
import com.example.data.DayDuration
import com.example.data.FinanceEntry
import com.example.data.JsonBackupHelper
import com.example.data.LeaveType
import com.example.data.LendingEntry
import com.example.data.SummaryCalculator
import com.example.data.UiState
import com.example.data.UserSettings
import com.example.data.WorkLedgerRepository
import com.example.data.WorkplaceType
import com.example.data.YearlyFilter
import com.example.data.friendlyFirestoreMessage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class EditorModalState(
  val date: AppDate,
  val kind: EditorKind,
)

enum class EditorKind {
  OVERTIME,
  TARDY,
  WORKPLACE,
  NOTES,
  DAY_DETAILS,
}

data class WorkLedgerUiState(
  val activeTab: AppTab = AppTab.YEAR,
  val activeYear: Int = AppDate.today().year,
  val activeMonth: Int = AppDate.today().month,
  val selectedDate: AppDate = AppDate.today(),
  val yearlyFilter: YearlyFilter = YearlyFilter.ALL,
  val activeBrush: CalendarBrush = CalendarBrush.VACATION,
  val activeDuration: DayDuration = DayDuration.FULL,
  val analyticsMode: DateRangeMode = DateRangeMode.MONTHLY,
  val customStart: AppDate = DateUtil.startOfMonth(AppDate.today().year, AppDate.today().month),
  val customEnd: AppDate = DateUtil.endOfMonth(AppDate.today().year, AppDate.today().month),
  val adSlotPreviewEnabled: Boolean = AppConfig.AD_SLOT_ENABLED,
  val showReportSheet: Boolean = false,
  val showAccountSheet: Boolean = false,
  val activeDayEditor: EditorModalState? = null,
  val isSyncing: Boolean = false,
  val lastSyncedMillis: Long? = null,
  val pendingImportPayload: BackupPayload? = null,
  val attendanceState: UiState<Map<String, AttendanceRecord>> = UiState.Loading,
  val financeState: UiState<List<FinanceEntry>> = UiState.Loading,
  val lendingState: UiState<List<LendingEntry>> = UiState.Loading,
  val settings: UserSettings = UserSettings(),
  val hasCloudSettings: Boolean = false,
) {
  val attendanceMap: Map<String, AttendanceRecord>
    get() = (attendanceState as? UiState.Success)?.data.orEmpty()

  val financeList: List<FinanceEntry>
    get() = (financeState as? UiState.Success)?.data.orEmpty()

  val lendingList: List<LendingEntry>
    get() = (lendingState as? UiState.Success)?.data.orEmpty()

  val currencySymbol: String get() = settings.currencySymbol.ifBlank { AppConfig.DEFAULT_CURRENCY_SYMBOL }

  val isAnyError: Boolean
    get() = attendanceState is UiState.Error || financeState is UiState.Error || lendingState is UiState.Error

  val activeDateWindow: Pair<AppDate, AppDate>
    get() = when (analyticsMode) {
      DateRangeMode.MONTHLY -> DateUtil.startOfMonth(activeYear, activeMonth) to DateUtil.endOfMonth(activeYear, activeMonth)
      DateRangeMode.YEARLY -> DateUtil.startOfYear(activeYear) to DateUtil.endOfYear(activeYear)
      DateRangeMode.CUSTOM -> if (customStart <= customEnd) customStart to customEnd else customEnd to customStart
    }

  val activeReport: CombinedReport
    get() {
      val (start, end) = activeDateWindow
      return SummaryCalculator.computeReport(
        startDate = start,
        endDate = end,
        attendanceMap = attendanceMap,
        financeEntries = financeList,
        lendingEntries = lendingList,
        mode = analyticsMode,
      )
    }

  val monthReport: CombinedReport
    get() = SummaryCalculator.computeReport(
      startDate = DateUtil.startOfMonth(activeYear, activeMonth),
      endDate = DateUtil.endOfMonth(activeYear, activeMonth),
      attendanceMap = attendanceMap,
      financeEntries = financeList,
      lendingEntries = lendingList,
      mode = DateRangeMode.MONTHLY,
    )

  val yearReport: CombinedReport
    get() = SummaryCalculator.computeReport(
      startDate = DateUtil.startOfYear(activeYear),
      endDate = DateUtil.endOfYear(activeYear),
      attendanceMap = attendanceMap,
      financeEntries = financeList,
      lendingEntries = lendingList,
      mode = DateRangeMode.YEARLY,
    )
}

class WorkLedgerViewModel(
  private val repository: WorkLedgerRepository,
) : ViewModel() {

  private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 16)
  val messages: SharedFlow<String> = _messages.asSharedFlow()

  private val _navState = MutableStateFlow(WorkLedgerUiState())

  private val attendanceFlow: StateFlow<UiState<Map<String, AttendanceRecord>>> =
    repository.observeAttendance()
      .map<List<AttendanceRecord>, UiState<Map<String, AttendanceRecord>>> { list ->
        UiState.Success(list.associateBy { it.date.ifBlank { it.id } })
      }
      .catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        emit(UiState.Error(friendlyFirestoreMessage(firestoreError ?: error)))
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

  private val financeFlow: StateFlow<UiState<List<FinanceEntry>>> =
    repository.observeFinance()
      .map<List<FinanceEntry>, UiState<List<FinanceEntry>>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        emit(UiState.Error(friendlyFirestoreMessage(firestoreError ?: error)))
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

  private val lendingFlow: StateFlow<UiState<List<LendingEntry>>> =
    repository.observeLending()
      .map<List<LendingEntry>, UiState<List<LendingEntry>>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        emit(UiState.Error(friendlyFirestoreMessage(firestoreError ?: error)))
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

  private val settingsFlow: StateFlow<UserSettings?> =
    repository.observeSettings()
      .catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        emit(null)
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

  val uiState: StateFlow<WorkLedgerUiState> = combine(
    _navState,
    attendanceFlow,
    financeFlow,
    lendingFlow,
    settingsFlow,
  ) { nav, att, fin, lend, settings ->
    nav.copy(
      attendanceState = att,
      financeState = fin,
      lendingState = lend,
      settings = settings ?: nav.settings,
      hasCloudSettings = settings != null,
    )
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), WorkLedgerUiState())

  private val _isRefreshing = MutableStateFlow(false)
  val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

  fun selectTab(tab: AppTab) {
    _navState.value = _navState.value.copy(activeTab = tab)
  }

  fun shiftYear(delta: Int) {
    val next = (_navState.value.activeYear + delta).coerceIn(2000, 2100)
    _navState.value = _navState.value.copy(activeYear = next)
  }

  fun shiftMonth(delta: Int) {
    val (y, m) = DateUtil.shiftMonth(_navState.value.activeYear, _navState.value.activeMonth, delta)
    _navState.value = _navState.value.copy(activeYear = y.coerceIn(2000, 2100), activeMonth = m)
  }

  fun openMonth(year: Int, month: Int) {
    _navState.value = _navState.value.copy(
      activeYear = year.coerceIn(2000, 2100),
      activeMonth = month.coerceIn(1, 12),
      activeTab = AppTab.MONTH,
    )
  }

  fun jumpToToday() {
    val today = AppDate.today()
    _navState.value = _navState.value.copy(
      activeYear = today.year,
      activeMonth = today.month,
      selectedDate = today,
    )
  }

  fun setYearlyFilter(filter: YearlyFilter) {
    _navState.value = _navState.value.copy(yearlyFilter = filter)
  }

  fun setActiveBrush(brush: CalendarBrush) {
    _navState.value = _navState.value.copy(activeBrush = brush)
    val selected = _navState.value.selectedDate
    // Open editor immediately for detail brushes so tapping the bottom button feels instant
    when (brush) {
      CalendarBrush.OVERTIME -> openDayEditor(selected, EditorKind.OVERTIME)
      CalendarBrush.TARDY -> openDayEditor(selected, EditorKind.TARDY)
      CalendarBrush.WORKPLACE -> openDayEditor(selected, EditorKind.WORKPLACE)
      CalendarBrush.NOTES -> openDayEditor(selected, EditorKind.NOTES)
      else -> Unit
    }
  }

  fun setActiveDuration(duration: DayDuration) {
    _navState.value = _navState.value.copy(activeDuration = duration)
  }

  fun setAnalyticsMode(mode: DateRangeMode) {
    val current = _navState.value
    val (s, e) = when (mode) {
      DateRangeMode.MONTHLY -> DateUtil.startOfMonth(current.activeYear, current.activeMonth) to DateUtil.endOfMonth(current.activeYear, current.activeMonth)
      DateRangeMode.YEARLY -> DateUtil.startOfYear(current.activeYear) to DateUtil.endOfYear(current.activeYear)
      DateRangeMode.CUSTOM -> current.customStart to current.customEnd
    }
    _navState.value = current.copy(analyticsMode = mode, customStart = s, customEnd = e)
  }

  fun setCustomRange(start: AppDate, end: AppDate) {
    val safeStart = if (start <= end) start else end
    val safeEnd = if (start <= end) end else start
    _navState.value = _navState.value.copy(
      analyticsMode = DateRangeMode.CUSTOM,
      customStart = safeStart,
      customEnd = safeEnd,
    )
  }

  fun toggleReportSheet(show: Boolean) {
    _navState.value = _navState.value.copy(showReportSheet = show)
  }

  fun toggleAccountSheet(show: Boolean) {
    _navState.value = _navState.value.copy(showAccountSheet = show)
  }

  fun openDayEditor(date: AppDate, kind: EditorKind) {
    _navState.value = _navState.value.copy(
      selectedDate = date,
      activeDayEditor = EditorModalState(date = date, kind = kind),
    )
  }

  fun closeDayEditor() {
    _navState.value = _navState.value.copy(activeDayEditor = null)
  }

  fun toggleAdSlotPreview() {
    val next = !_navState.value.adSlotPreviewEnabled
    _navState.value = _navState.value.copy(adSlotPreviewEnabled = next)
    emitMessage(if (next) "Future ad banner preview enabled" else "Future ad banner slot collapsed")
  }

  fun onDateTapped(date: AppDate) {
    val current = uiState.value
    _navState.value = _navState.value.copy(selectedDate = date)
    val iso = date.toIso()
    val existing = current.attendanceMap[iso]
    val base = existing ?: AttendanceRecord(date = iso)
    val existsInCloud = existing != null

    when (val brush = current.activeBrush) {
      CalendarBrush.VACATION, CalendarBrush.SICK, CalendarBrush.EMERGENCY -> {
        val targetLeave = when (brush) {
          CalendarBrush.VACATION -> LeaveType.VACATION
          CalendarBrush.SICK -> LeaveType.SICK
          else -> LeaveType.EMERGENCY
        }
        val targetDuration = current.activeDuration
        val updated = if (base.parsedLeaveType == targetLeave && base.parsedLeaveDuration == targetDuration) {
          // Toggle off on repeat tap with same brush & duration
          base.copy(leaveType = LeaveType.NONE.name, leaveDuration = DayDuration.FULL.name)
        } else {
          base.copy(leaveType = targetLeave.name, leaveDuration = targetDuration.name)
        }
        saveAttendanceAsync(updated, existsInCloud)
      }
      CalendarBrush.HOLIDAY -> {
        val target = current.activeDuration.name // FULL or HALF
        val updated = if (base.holiday == target) {
          base.copy(holiday = "NONE")
        } else {
          base.copy(holiday = target)
        }
        saveAttendanceAsync(updated, existsInCloud)
      }
      CalendarBrush.OVERTIME -> openDayEditor(date, EditorKind.OVERTIME)
      CalendarBrush.TARDY -> openDayEditor(date, EditorKind.TARDY)
      CalendarBrush.WORKPLACE -> openDayEditor(date, EditorKind.WORKPLACE)
      CalendarBrush.NOTES -> openDayEditor(date, EditorKind.NOTES)
    }
  }

  fun saveOvertime(date: AppDate, hours: Double) {
    val iso = date.toIso()
    val existing = uiState.value.attendanceMap[iso]
    val updated = (existing ?: AttendanceRecord(date = iso)).copy(overtimeHours = hours.coerceIn(0.0, 24.0))
    saveAttendanceAsync(updated, existing != null) {
      closeDayEditor()
      emitMessage(if (hours > 0) "Saved ${SummaryCalculator.formatHours(hours)} overtime on ${date.shortLabel()}" else "Cleared overtime on ${date.shortLabel()}")
    }
  }

  fun saveTardy(date: AppDate, minutes: Int) {
    val iso = date.toIso()
    val existing = uiState.value.attendanceMap[iso]
    val updated = (existing ?: AttendanceRecord(date = iso)).copy(tardyMinutes = minutes.coerceIn(0, 1440))
    saveAttendanceAsync(updated, existing != null) {
      closeDayEditor()
      emitMessage(if (minutes > 0) "Saved ${minutes}m tardy on ${date.shortLabel()}" else "Cleared tardy on ${date.shortLabel()}")
    }
  }

  fun saveWorkplace(date: AppDate, workplace: WorkplaceType) {
    val iso = date.toIso()
    val existing = uiState.value.attendanceMap[iso]
    val updated = (existing ?: AttendanceRecord(date = iso)).copy(workplace = workplace.name)
    saveAttendanceAsync(updated, existing != null) {
      closeDayEditor()
      emitMessage(
        if (workplace == WorkplaceType.NONE) "Cleared workplace on ${date.shortLabel()}"
        else "Workplace set to ${workplace.label} on ${date.shortLabel()}",
      )
    }
  }

  fun saveNote(date: AppDate, note: String) {
    val iso = date.toIso()
    val existing = uiState.value.attendanceMap[iso]
    val updated = (existing ?: AttendanceRecord(date = iso)).copy(note = note.trim().take(1000))
    saveAttendanceAsync(updated, existing != null) {
      closeDayEditor()
      emitMessage(if (note.isNotBlank()) "Note saved for ${date.shortLabel()}" else "Note cleared for ${date.shortLabel()}")
    }
  }

  fun clearDayRecord(date: AppDate) {
    val iso = date.toIso()
    val existing = uiState.value.attendanceMap[iso] ?: run {
      closeDayEditor()
      return
    }
    val cleared = existing.copy(
      leaveType = LeaveType.NONE.name,
      leaveDuration = DayDuration.FULL.name,
      holiday = "NONE",
      overtimeHours = 0.0,
      tardyMinutes = 0,
      workplace = WorkplaceType.NONE.name,
      note = "",
    )
    saveAttendanceAsync(cleared, true) {
      closeDayEditor()
      emitMessage("Cleared all entries for ${date.shortLabel()}")
    }
  }

  private fun saveAttendanceAsync(
    record: AttendanceRecord,
    existsInCloud: Boolean,
    onSuccess: (() -> Unit)? = null,
  ) {
    viewModelScope.launch {
      repository.saveAttendance(record, existsInCloud)
        .onSuccess {
          _navState.value = _navState.value.copy(lastSyncedMillis = System.currentTimeMillis())
          onSuccess?.invoke()
        }
        .onFailure { emitMessage(friendlyFirestoreMessage(it)) }
    }
  }

  fun saveFinanceEntry(entry: FinanceEntry, onSaved: () -> Unit = {}) {
    viewModelScope.launch {
      repository.saveFinanceEntry(entry)
        .onSuccess {
          _navState.value = _navState.value.copy(lastSyncedMillis = System.currentTimeMillis())
          emitMessage("${entry.parsedType.label} saved")
          onSaved()
        }
        .onFailure { emitMessage(friendlyFirestoreMessage(it)) }
    }
  }

  fun deleteFinanceEntry(entryId: String) {
    viewModelScope.launch {
      repository.deleteFinanceEntry(entryId)
        .onSuccess { emitMessage("Transaction deleted") }
        .onFailure { emitMessage(friendlyFirestoreMessage(it)) }
    }
  }

  fun saveLendingEntry(entry: LendingEntry, onSaved: () -> Unit = {}) {
    viewModelScope.launch {
      repository.saveLendingEntry(entry)
        .onSuccess {
          _navState.value = _navState.value.copy(lastSyncedMillis = System.currentTimeMillis())
          emitMessage("Ledger entry saved")
          onSaved()
        }
        .onFailure { emitMessage(friendlyFirestoreMessage(it)) }
    }
  }

  fun toggleLendingStatus(entry: LendingEntry) {
    viewModelScope.launch {
      repository.toggleLendingStatus(entry)
        .onSuccess { emitMessage("Status updated") }
        .onFailure { emitMessage(friendlyFirestoreMessage(it)) }
    }
  }

  fun deleteLendingEntry(entryId: String) {
    viewModelScope.launch {
      repository.deleteLendingEntry(entryId)
        .onSuccess { emitMessage("Ledger entry deleted") }
        .onFailure { emitMessage(friendlyFirestoreMessage(it)) }
    }
  }

  fun updateCurrency(code: String, symbol: String) {
    val current = uiState.value
    val next = current.settings.copy(currencyCode = code, currencySymbol = symbol)
    _navState.value = _navState.value.copy(settings = next)
    viewModelScope.launch {
      repository.saveSettings(next, current.hasCloudSettings)
        .onSuccess { emitMessage("Currency updated to $code ($symbol)") }
        .onFailure { emitMessage(friendlyFirestoreMessage(it)) }
    }
  }

  fun syncNow() {
    viewModelScope.launch {
      _navState.value = _navState.value.copy(isSyncing = true)
      repository.verifyCloudSync()
        .onSuccess { total ->
          _navState.value = _navState.value.copy(
            isSyncing = false,
            lastSyncedMillis = System.currentTimeMillis(),
          )
          emitMessage("Cloud backup verified ($total records synced)")
        }
        .onFailure { err ->
          _navState.value = _navState.value.copy(isSyncing = false)
          emitMessage(friendlyFirestoreMessage(err))
        }
    }
  }

  fun buildBackupJson(): String {
    val s = uiState.value
    return JsonBackupHelper.serialize(
      settings = s.settings,
      attendance = s.attendanceMap.values.sortedBy { it.date },
      finance = s.financeList,
      lending = s.lendingList,
    )
  }

  fun stageImportJson(jsonText: String) {
    JsonBackupHelper.parse(jsonText)
      .onSuccess { payload ->
        _navState.value = _navState.value.copy(pendingImportPayload = payload)
      }
      .onFailure { err ->
        emitMessage("Invalid backup file: ${err.localizedMessage ?: "Could not parse JSON"}")
      }
  }

  fun dismissPendingImport() {
    _navState.value = _navState.value.copy(pendingImportPayload = null)
  }

  fun confirmImportBackup() {
    val current = uiState.value
    val payload = current.pendingImportPayload ?: return
    _navState.value = _navState.value.copy(pendingImportPayload = null, isSyncing = true)
    viewModelScope.launch {
      repository.restoreBackup(
        payload = payload,
        existingAttendanceDates = current.attendanceMap.keys,
        existingFinanceIds = current.financeList.map { it.id }.toSet(),
        existingLendingIds = current.lendingList.map { it.id }.toSet(),
        hasExistingSettings = current.hasCloudSettings,
      ).onSuccess { restored ->
        _navState.value = _navState.value.copy(
          isSyncing = false,
          lastSyncedMillis = System.currentTimeMillis(),
        )
        emitMessage("Restored $restored records from JSON backup")
      }.onFailure { err ->
        _navState.value = _navState.value.copy(isSyncing = false)
        emitMessage("Restore failed: ${friendlyFirestoreMessage(err)}")
      }
    }
  }

  fun emitMessage(text: String) {
    _messages.tryEmit(text)
  }
}
