package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.UUID

interface LedgerStore {
  fun observeAttendance(): Flow<List<AttendanceRecord>>
  fun observeFinance(): Flow<List<FinanceEntry>>
  fun observeLending(): Flow<List<LendingEntry>>
  fun observeSettings(): Flow<UserSettings?>
  suspend fun saveAttendance(record: AttendanceRecord, existsInCloud: Boolean): Result<Unit>
  suspend fun saveFinanceEntry(entry: FinanceEntry): Result<Unit>
  suspend fun deleteFinanceEntry(entryId: String): Result<Unit>
  suspend fun saveLendingEntry(entry: LendingEntry): Result<Unit>
  suspend fun toggleLendingStatus(entry: LendingEntry): Result<Unit>
  suspend fun deleteLendingEntry(entryId: String): Result<Unit>
  suspend fun saveSettings(settings: UserSettings, existsInCloud: Boolean): Result<Unit>
  suspend fun verifyCloudSync(): Result<Int>
  suspend fun restoreBackup(
    payload: BackupPayload,
    existingAttendanceDates: Set<String>,
    existingFinanceIds: Set<String>,
    existingLendingIds: Set<String>,
    hasExistingSettings: Boolean,
  ): Result<Int>
}

const val LOCAL_PROFILE = "guest:device"

class DeviceLedger(context: Context) : LedgerStore {
  private val prefs = context.getSharedPreferences("device_ledger_v1", Context.MODE_PRIVATE)
  private val lock = Mutex()
  private val state = MutableStateFlow(prefs.getString("data", null))
  private fun read(raw: String?) = if (raw == null)
    BackupPayload(1,0L,UserSettings(),emptyList(),emptyList(),emptyList())
    else JsonBackupHelper.parse(raw).getOrThrow()
  private fun <T> observe(select: (BackupPayload) -> T) =
    state.map { select(read(it)) }.distinctUntilChanged().flowOn(Dispatchers.IO)
  override fun observeAttendance() = observe { it.attendance }
  override fun observeFinance() = observe { it.finance.sortedByDescending { e -> e.date } }
  override fun observeLending() = observe { it.lending.sortedByDescending { e -> e.date } }
  override fun observeSettings() = observe { it.settings }
  private suspend fun write(change: (BackupPayload) -> BackupPayload) = withContext(Dispatchers.IO) {
    lock.withLock {
      runCatching {
        val next = change(read(state.value))
        val raw = JsonBackupHelper.serialize(next.settings,next.attendance,next.finance,next.lending)
        check(prefs.edit().putString("data",raw).commit()) { "Device storage unavailable" }
        state.value = raw
      }
    }
  }
  private fun String.stable() = ifBlank { UUID.randomUUID().toString() }
  override suspend fun saveAttendance(record: AttendanceRecord, existsInCloud: Boolean) = write {
    it.copy(attendance=it.attendance.filterNot { a -> a.date==record.date } + listOfNotNull(record.takeIf { a -> a.hasAnyData() }))
  }
  override suspend fun saveFinanceEntry(entry: FinanceEntry) = write {
    require(entry.amount.isFinite() && entry.amount>0)
    it.copy(finance=it.finance.filterNot { e -> e.id==entry.id } + entry.copy(id=entry.id.stable()))
  }
  override suspend fun deleteFinanceEntry(entryId: String) = write {
    it.copy(finance=it.finance.filterNot { e -> e.id==entryId })
  }
  override suspend fun saveLendingEntry(entry: LendingEntry) = write {
    require(entry.personName.isNotBlank() && entry.amount.isFinite() && entry.amount>0)
    it.copy(lending=it.lending.filterNot { e -> e.id==entry.id } + entry.copy(id=entry.id.stable()))
  }
  override suspend fun toggleLendingStatus(entry: LendingEntry) = write {
    it.copy(lending=it.lending.map { e -> if (e.id!=entry.id) e else e.copy(status=if(e.status=="PENDING") "SETTLED" else "PENDING") })
  }
  override suspend fun deleteLendingEntry(entryId: String) = write {
    it.copy(lending=it.lending.filterNot { e -> e.id==entryId })
  }
  override suspend fun saveSettings(settings: UserSettings, existsInCloud: Boolean) = write { it.copy(settings=settings) }
  override suspend fun verifyCloudSync(): Result<Int> = Result.failure(IllegalStateException("Sign in for cloud backup"))
  override suspend fun restoreBackup(
    payload: BackupPayload,
    existingAttendanceDates: Set<String>,
    existingFinanceIds: Set<String>,
    existingLendingIds: Set<String>,
    hasExistingSettings: Boolean,
  ): Result<Int> = write { old ->
    val incomingMoney = payload.finance.map { it.copy(id=it.id.stable()) }
    val incomingLoans = payload.lending.map { it.copy(id=it.id.stable()) }
    old.copy(settings=payload.settings,
      attendance=(payload.attendance+old.attendance).distinctBy { it.date },
      finance=(incomingMoney+old.finance).distinctBy { it.id },
      lending=(incomingLoans+old.lending).distinctBy { it.id })
  }.map { payload.attendance.size+payload.finance.size+payload.lending.size }
}
