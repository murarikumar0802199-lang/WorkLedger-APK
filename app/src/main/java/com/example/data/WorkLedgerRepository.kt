package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.firestore.persistentCacheSettings
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class WorkLedgerRepository(private val db: FirebaseFirestore) : LedgerStore {

  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id),
    ).also { instance ->
      // Best-effort offline cache configuration; ignore if already initialized
      try {
        instance.firestoreSettings = firestoreSettings {
          setLocalCacheSettings(persistentCacheSettings {})
        }
      } catch (_: Exception) {
      }
    },
  )

  private val auth = Firebase.auth

  private fun requireUserId(): String =
    auth.currentUser?.uid
      ?: throw IllegalStateException("Please sign in with Google to access your WorkLedger data.")

  private fun userDoc(uid: String) = db.collection("users").document(uid)

  override fun observeAttendance(): Flow<List<AttendanceRecord>> = flow {
    val uid = requireUserId()
    val path = "users/$uid/attendance"
    emitAll(
      userDoc(uid).collection("attendance")
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            AttendanceRecord::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          )
        }
        .catch { error ->
          logStreamErrorIfActive(uid, error, OperationType.LIST, path)
          throw error
        },
    )
  }

  override fun observeFinance(): Flow<List<FinanceEntry>> = flow {
    val uid = requireUserId()
    val path = "users/$uid/finance"
    emitAll(
      userDoc(uid).collection("finance")
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            FinanceEntry::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          ).sortedWith(compareByDescending<FinanceEntry> { it.date }.thenByDescending { it.createdAt?.seconds ?: 0L })
        }
        .catch { error ->
          logStreamErrorIfActive(uid, error, OperationType.LIST, path)
          throw error
        },
    )
  }

  override fun observeLending(): Flow<List<LendingEntry>> = flow {
    val uid = requireUserId()
    val path = "users/$uid/lending"
    emitAll(
      userDoc(uid).collection("lending")
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            LendingEntry::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          ).sortedWith(
            compareBy<LendingEntry> { if (it.parsedStatus == LendingStatus.PENDING) 0 else 1 }
              .thenByDescending { it.date },
          )
        }
        .catch { error ->
          logStreamErrorIfActive(uid, error, OperationType.LIST, path)
          throw error
        },
    )
  }

  override fun observeSettings(): Flow<UserSettings?> = flow {
    val uid = requireUserId()
    val path = "users/$uid/profile/settings"
    emitAll(
      userDoc(uid).collection("profile").document("settings")
        .snapshots()
        .map { snapshot ->
          if (snapshot.exists()) {
            snapshot.toObject(
              UserSettings::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
          } else {
            null
          }
        }
        .catch { error ->
          logStreamErrorIfActive(uid, error, OperationType.GET, path)
          throw error
        },
    )
  }

  override suspend fun saveAttendance(record: AttendanceRecord, existsInCloud: Boolean): Result<Unit> {
    var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/attendance/${record.date}"
    return try {
      val uid = requireUserId()
      require(AppDate.parse(record.date) != null) { "Invalid date format: ${record.date}" }
      val docRef = userDoc(uid).collection("attendance").document(record.date)
      path = docRef.path

      if (!record.hasAnyData()) {
        if (existsInCloud) {
          docRef.delete().await()
        }
        return Result.success(Unit)
      }

      val safeOt = record.overtimeHours.coerceIn(0.0, 24.0)
      val safeTardy = record.tardyMinutes.coerceIn(0, 1440)
      val safeNote = record.note.trim().take(1000)
      val safeHoliday = if (record.holiday in setOf("NONE", "FULL", "HALF")) record.holiday else "NONE"

      if (existsInCloud) {
        docRef.update(
          mapOf(
            "leaveType" to LeaveType.safeParse(record.leaveType).name,
            "leaveDuration" to DayDuration.safeParse(record.leaveDuration).name,
            "holiday" to safeHoliday,
            "overtimeHours" to safeOt,
            "tardyMinutes" to safeTardy,
            "workplace" to WorkplaceType.safeParse(record.workplace).name,
            "note" to safeNote,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        ).await()
      } else {
        docRef.set(
          mapOf(
            "userId" to uid,
            "date" to record.date,
            "leaveType" to LeaveType.safeParse(record.leaveType).name,
            "leaveDuration" to DayDuration.safeParse(record.leaveDuration).name,
            "holiday" to safeHoliday,
            "overtimeHours" to safeOt,
            "tardyMinutes" to safeTardy,
            "workplace" to WorkplaceType.safeParse(record.workplace).name,
            "note" to safeNote,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, if (existsInCloud) OperationType.UPDATE else OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  override suspend fun saveFinanceEntry(entry: FinanceEntry): Result<Unit> {
    var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/finance"
    return try {
      val uid = requireUserId()
      require(AppDate.parse(entry.date) != null) { "Please pick a valid date." }
      val safeAmount = entry.amount.coerceAtMost(1_000_000_000.0)
      require(!safeAmount.isNaN() && safeAmount > 0.0) { "Amount must be greater than zero." }
      val safeCategory = entry.category.trim().ifBlank { "Other" }.take(50)
      val safeNote = entry.note.trim().take(500)
      val isUpdate = entry.id.isNotBlank()
      val docId = if (isUpdate) entry.id else "fin_${UUID.randomUUID().toString().replace("-", "").take(20)}"
      val docRef = userDoc(uid).collection("finance").document(docId)
      path = docRef.path

      if (isUpdate) {
        docRef.update(
          mapOf(
            "date" to entry.date,
            "type" to FinanceType.safeParse(entry.type).name,
            "category" to safeCategory,
            "amount" to safeAmount,
            "note" to safeNote,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        ).await()
      } else {
        docRef.set(
          mapOf(
            "userId" to uid,
            "date" to entry.date,
            "type" to FinanceType.safeParse(entry.type).name,
            "category" to safeCategory,
            "amount" to safeAmount,
            "note" to safeNote,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  override suspend fun deleteFinanceEntry(entryId: String): Result<Unit> {
    var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/finance/$entryId"
    return try {
      val uid = requireUserId()
      require(entryId.isNotBlank()) { "Entry ID is missing." }
      val docRef = userDoc(uid).collection("finance").document(entryId)
      path = docRef.path
      docRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  override suspend fun saveLendingEntry(entry: LendingEntry): Result<Unit> {
    var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/lending"
    return try {
      val uid = requireUserId()
      require(AppDate.parse(entry.date) != null) { "Please pick a valid date." }
      val safePerson = entry.personName.trim().take(80)
      require(safePerson.isNotBlank()) { "Person name is required." }
      val safeAmount = entry.amount.coerceAtMost(1_000_000_000.0)
      require(!safeAmount.isNaN() && safeAmount > 0.0) { "Amount must be greater than zero." }
      val safeDueDate = if (entry.dueDate.isNotBlank() && AppDate.parse(entry.dueDate) != null) entry.dueDate else ""
      val safeNote = entry.note.trim().take(500)
      val isUpdate = entry.id.isNotBlank()
      val docId = if (isUpdate) entry.id else "lend_${UUID.randomUUID().toString().replace("-", "").take(20)}"
      val docRef = userDoc(uid).collection("lending").document(docId)
      path = docRef.path

      if (isUpdate) {
        docRef.update(
          mapOf(
            "date" to entry.date,
            "direction" to LendingDirection.safeParse(entry.direction).name,
            "personName" to safePerson,
            "amount" to safeAmount,
            "dueDate" to safeDueDate,
            "note" to safeNote,
            "status" to LendingStatus.safeParse(entry.status).name,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        ).await()
      } else {
        docRef.set(
          mapOf(
            "userId" to uid,
            "date" to entry.date,
            "direction" to LendingDirection.safeParse(entry.direction).name,
            "personName" to safePerson,
            "amount" to safeAmount,
            "dueDate" to safeDueDate,
            "note" to safeNote,
            "status" to LendingStatus.safeParse(entry.status).name,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  override suspend fun toggleLendingStatus(entry: LendingEntry): Result<Unit> {
    var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/lending/${entry.id}"
    return try {
      val uid = requireUserId()
      val nextStatus = if (entry.parsedStatus == LendingStatus.PENDING) LendingStatus.SETTLED else LendingStatus.PENDING
      val docRef = userDoc(uid).collection("lending").document(entry.id)
      path = docRef.path
      docRef.update(
        mapOf(
          "status" to nextStatus.name,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  override suspend fun deleteLendingEntry(entryId: String): Result<Unit> {
    var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/lending/$entryId"
    return try {
      val uid = requireUserId()
      require(entryId.isNotBlank()) { "Entry ID is missing." }
      val docRef = userDoc(uid).collection("lending").document(entryId)
      path = docRef.path
      docRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  override suspend fun saveSettings(settings: UserSettings, existsInCloud: Boolean): Result<Unit> {
    var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/profile/settings"
    return try {
      val uid = requireUserId()
      val docRef = userDoc(uid).collection("profile").document("settings")
      path = docRef.path
      val safeHours = settings.defaultWorkHoursPerDay.coerceIn(0.5, 24.0)
      if (existsInCloud) {
        docRef.update(
          mapOf(
            "currencyCode" to settings.currencyCode.take(5),
            "currencySymbol" to settings.currencySymbol.take(5),
            "defaultWorkHoursPerDay" to safeHours,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        ).await()
      } else {
        docRef.set(
          mapOf(
            "userId" to uid,
            "currencyCode" to settings.currencyCode.take(5),
            "currencySymbol" to settings.currencySymbol.take(5),
            "defaultWorkHoursPerDay" to safeHours,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  /**
   * Forces a cloud sync check so the user gets immediate feedback on their backup status.
   */
  override suspend fun verifyCloudSync(): Result<Int> {
    var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/attendance"
    return try {
      val uid = requireUserId()
      path = "users/$uid/attendance"
      val aCount = userDoc(uid).collection("attendance").get().await().size()
      val fCount = userDoc(uid).collection("finance").get().await().size()
      val lCount = userDoc(uid).collection("lending").get().await().size()
      Result.success(aCount + fCount + lCount)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.LIST, path)
      Result.failure(e)
    }
  }

  /**
   * Restores a parsed JSON backup into Firestore cleanly using batched writes.
   * Preserves existing createdAt on docs that already exist.
   */
  override suspend fun restoreBackup(
    payload: BackupPayload,
    existingAttendanceDates: Set<String>,
    existingFinanceIds: Set<String>,
    existingLendingIds: Set<String>,
    hasExistingSettings: Boolean,
  ): Result<Int> {
    var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
    return try {
      val uid = requireUserId()
      path = "users/$uid"
      var count = 0

      // Save settings first
      saveSettings(payload.settings, hasExistingSettings).getOrThrow()

      // Attendance
      payload.attendance.forEach { rec ->
        if (rec.hasAnyData()) {
          saveAttendance(rec, existsInCloud = rec.date in existingAttendanceDates).getOrThrow()
          count++
        }
      }

      // Finance
      payload.finance.forEach { entry ->
        val exists = entry.id.isNotBlank() && entry.id in existingFinanceIds
        val prepared = if (exists) entry else entry.copy(id = "")
        saveFinanceEntry(prepared).getOrThrow()
        count++
      }

      // Lending
      payload.lending.forEach { entry ->
        val exists = entry.id.isNotBlank() && entry.id in existingLendingIds
        val prepared = if (exists) entry else entry.copy(id = "")
        saveLendingEntry(prepared).getOrThrow()
        count++
      }

      Result.success(count)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  private fun logStreamErrorIfActive(
    uid: String,
    error: Throwable,
    op: OperationType,
    path: String,
  ) {
    val firestoreError = generateSequence(error) { it.cause }
      .filterIsInstance<FirebaseFirestoreException>()
      .firstOrNull()
    if (firestoreError == null && error is CancellationException) return
    val toLog = firestoreError ?: (error as? Exception) ?: return
    if (auth.currentUser?.uid == uid) {
      handleFirestoreError(toLog, op, path)
    }
  }
}
