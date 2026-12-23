package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.data.*
import com.example.ui.AuthScreen
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[35],qualifiers="w411dp-h890dp")
class LedgerAndroidTest {
    @get:Rule val ui = createComposeRule()
    private val date = AppDate(2026,12,23)
    private val iso = date.toIso()
    private val record = AttendanceRecord(date=iso,leaveType="SICK",leaveDuration="HALF",overtimeHours=2.0,tardyMinutes=10)
    private val money = listOf(FinanceEntry(date=iso,type="INCOME",amount=500.0),FinanceEntry(date=iso,amount=120.0),FinanceEntry(date="2027-01-01",amount=400.0))
    private val loans = listOf(LendingEntry(date=iso,personName="A",amount=60.0),LendingEntry(date=iso,personName="B",direction="BORROWED",status="SETTLED",amount=50.0))
    @Test fun googleButtonAndClient() {
        val c = ApplicationProvider.getApplicationContext<Context>()
        assertTrue(c.getString(R.string.default_web_client_id).endsWith(".apps.googleusercontent.com"))
        ui.setContent { AuthScreen(onAuthSuccess={}) }
        ui.onNodeWithTag("google_sign_in_button").assertIsEnabled().assertHasClickAction()
    }
    @Test fun report() {
        val r = SummaryCalculator.computeReport(date,date,mapOf(iso to record),money,loans)
        assertEquals(0.5,r.attendance.sickDays,0.001)
        assertEquals(2.0,r.attendance.overtimeHours,0.001)
        assertEquals(10,r.attendance.tardyMinutes)
        assertEquals(380.0,r.finance.netBalance,0.001)
        assertEquals(60.0,r.finance.pendingLent,0.001)
        assertEquals(50.0,r.finance.settledBorrowed,0.001)
    }
    @Test fun jsonBackup() {
        val data = JsonBackupHelper.serialize(UserSettings(),listOf(record),money,loans)
        val b = JsonBackupHelper.parse(data).getOrThrow()
        assertEquals(iso,b.attendance.single().date)
        assertEquals(3,b.finance.size)
        assertEquals(2,b.lending.size)
        assertTrue(JsonBackupHelper.parse("invalid").isFailure)
    }
    @Test fun createCompleteReopenDelete() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        // Robolectric does not always run the AndroidX Startup provider.
        if (runCatching { androidx.work.WorkManager.getInstance(context) }.isFailure) {
            androidx.work.WorkManager.initialize(context, androidx.work.Configuration.Builder().build())
        }
        ui.setContent { DailyTasks("test-only",iso) }
        ui.onNode(hasSetTextAction()).performTextInput("Test task")
        ui.onNodeWithText("+ काम जोड़ें").performClick()
        ui.onNodeWithText("पूरा हुआ").performScrollTo().performClick()
        ui.onNodeWithText("फिर खोलें").performScrollTo().performClick()
        ui.onNodeWithText("हटाएँ").performScrollTo().performClick()
        ui.onNode(hasText("हटाएँ") and hasAnyAncestor(isDialog())).performClick()
        ui.onNodeWithText("Test task").assertDoesNotExist()
    }
}