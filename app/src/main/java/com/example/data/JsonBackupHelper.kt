package com.example.data

import org.json.JSONArray
import org.json.JSONObject

data class BackupPayload(
  val schemaVersion: Int,
  val exportedAtMillis: Long,
  val settings: UserSettings,
  val attendance: List<AttendanceRecord>,
  val finance: List<FinanceEntry>,
  val lending: List<LendingEntry>,
)

/**
 * Pure org.json serializer/deserializer for safe local JSON backup & restore.
 */
object JsonBackupHelper {

  fun serialize(
    settings: UserSettings,
    attendance: List<AttendanceRecord>,
    finance: List<FinanceEntry>,
    lending: List<LendingEntry>,
  ): String {
    val root = JSONObject()
    root.put("app", AppConfig.APP_NAME)
    root.put("schemaVersion", AppConfig.BACKUP_SCHEMA_VERSION)
    root.put("exportedAtMillis", System.currentTimeMillis())

    root.put(
      "settings",
      JSONObject().apply {
        put("currencyCode", settings.currencyCode)
        put("currencySymbol", settings.currencySymbol)
        put("defaultWorkHoursPerDay", settings.defaultWorkHoursPerDay)
      },
    )

    val attendanceArray = JSONArray()
    attendance.forEach { rec ->
      attendanceArray.put(
        JSONObject().apply {
          put("date", rec.date)
          put("leaveType", rec.leaveType)
          put("leaveDuration", rec.leaveDuration)
          put("holiday", rec.holiday)
          put("overtimeHours", rec.overtimeHours)
          put("tardyMinutes", rec.tardyMinutes)
          put("workplace", rec.workplace)
          put("note", rec.note)
        },
      )
    }
    root.put("attendance", attendanceArray)

    val financeArray = JSONArray()
    finance.forEach { entry ->
      financeArray.put(
        JSONObject().apply {
          put("id", entry.id)
          put("date", entry.date)
          put("type", entry.type)
          put("category", entry.category)
          put("amount", entry.amount)
          put("note", entry.note)
        },
      )
    }
    root.put("finance", financeArray)

    val lendingArray = JSONArray()
    lending.forEach { entry ->
      lendingArray.put(
        JSONObject().apply {
          put("id", entry.id)
          put("date", entry.date)
          put("direction", entry.direction)
          put("personName", entry.personName)
          put("amount", entry.amount)
          put("dueDate", entry.dueDate)
          put("note", entry.note)
          put("status", entry.status)
        },
      )
    }
    root.put("lending", lendingArray)

    return root.toString(2)
  }

  fun parse(jsonText: String): Result<BackupPayload> = runCatching {
    val root = JSONObject(jsonText)
    val schemaVersion = root.optInt("schemaVersion", 1)
    require(schemaVersion in 1..10) { "Unsupported backup file version: $schemaVersion" }
    val exportedAtMillis = root.optLong("exportedAtMillis", 0L)

    val settingsObj = root.optJSONObject("settings")
    val settings = UserSettings(
      currencyCode = settingsObj?.optString("currencyCode", AppConfig.DEFAULT_CURRENCY_CODE)
        ?.takeIf { it.length in 3..5 } ?: AppConfig.DEFAULT_CURRENCY_CODE,
      currencySymbol = settingsObj?.optString("currencySymbol", AppConfig.DEFAULT_CURRENCY_SYMBOL)
        ?.takeIf { it.length in 1..5 } ?: AppConfig.DEFAULT_CURRENCY_SYMBOL,
      defaultWorkHoursPerDay = settingsObj?.optDouble("defaultWorkHoursPerDay", AppConfig.DEFAULT_WORK_HOURS_PER_DAY)
        ?.takeIf { !it.isNaN() && it in 0.5..24.0 } ?: AppConfig.DEFAULT_WORK_HOURS_PER_DAY,
    )

    val attendance = mutableListOf<AttendanceRecord>()
    val attendanceArray = root.optJSONArray("attendance") ?: JSONArray()
    for (i in 0 until attendanceArray.length()) {
      val obj = attendanceArray.getJSONObject(i)
      val date = obj.optString("date", "")
      if (AppDate.parse(date) == null) continue
      val holidayRaw = obj.optString("holiday", "NONE")
      val safeHoliday = if (holidayRaw in setOf("NONE", "FULL", "HALF")) holidayRaw else "NONE"
      attendance.add(
        AttendanceRecord(
          id = date,
          date = date,
          leaveType = LeaveType.safeParse(obj.optString("leaveType", "NONE")).name,
          leaveDuration = DayDuration.safeParse(obj.optString("leaveDuration", "FULL")).name,
          holiday = safeHoliday,
          overtimeHours = obj.optDouble("overtimeHours", 0.0).coerceIn(0.0, 24.0),
          tardyMinutes = obj.optInt("tardyMinutes", 0).coerceIn(0, 1440),
          workplace = WorkplaceType.safeParse(obj.optString("workplace", "NONE")).name,
          note = obj.optString("note", "").take(1000),
        ),
      )
    }

    val finance = mutableListOf<FinanceEntry>()
    val financeArray = root.optJSONArray("finance") ?: JSONArray()
    for (i in 0 until financeArray.length()) {
      val obj = financeArray.getJSONObject(i)
      val date = obj.optString("date", "")
      val amount = obj.optDouble("amount", 0.0)
      if (AppDate.parse(date) == null || amount.isNaN() || amount <= 0.0) continue
      val category = obj.optString("category", "Other").trim().ifBlank { "Other" }.take(50)
      val id = sanitizeId(obj.optString("id", ""))
      finance.add(
        FinanceEntry(
          id = id,
          date = date,
          type = FinanceType.safeParse(obj.optString("type", "EXPENSE")).name,
          category = category,
          amount = amount.coerceAtMost(1_000_000_000.0),
          note = obj.optString("note", "").take(500),
        ),
      )
    }

    val lending = mutableListOf<LendingEntry>()
    val lendingArray = root.optJSONArray("lending") ?: JSONArray()
    for (i in 0 until lendingArray.length()) {
      val obj = lendingArray.getJSONObject(i)
      val date = obj.optString("date", "")
      val person = obj.optString("personName", "").trim().take(80)
      val amount = obj.optDouble("amount", 0.0)
      if (AppDate.parse(date) == null || person.isBlank() || amount.isNaN() || amount <= 0.0) continue
      val dueDateRaw = obj.optString("dueDate", "")
      val safeDueDate = if (AppDate.parse(dueDateRaw) != null) dueDateRaw else ""
      val id = sanitizeId(obj.optString("id", ""))
      lending.add(
        LendingEntry(
          id = id,
          date = date,
          direction = LendingDirection.safeParse(obj.optString("direction", "LENT")).name,
          personName = person,
          amount = amount.coerceAtMost(1_000_000_000.0),
          dueDate = safeDueDate,
          note = obj.optString("note", "").take(500),
          status = LendingStatus.safeParse(obj.optString("status", "PENDING")).name,
        ),
      )
    }

    BackupPayload(
      schemaVersion = schemaVersion,
      exportedAtMillis = exportedAtMillis,
      settings = settings,
      attendance = attendance,
      finance = finance,
      lending = lending,
    )
  }

  private fun sanitizeId(raw: String): String {
    val cleaned = raw.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(64)
    return cleaned
  }
}
