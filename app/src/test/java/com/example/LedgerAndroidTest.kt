package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.data.*
import kotlinx.coroutines.runBlocking
import com.example.auth.completeGoogleLogin
import com.example.auth.googleRequest
import kotlinx.coroutines.flow.first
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
        if (runCatching { androidx.work.WorkManager.getInstance(c) }.isFailure) {
            androidx.work.WorkManager.initialize(c, androidx.work.Configuration.Builder().build())
        }
        var taps = 0
        ui.setContent { WorkLedgerDashboard(null,false,{ taps++ },{}) }
        ui.onNodeWithTag("nav_tab_year").assertExists()
        ui.onNodeWithTag("nav_tab_tasks").performClick()
        ui.onNodeWithText("+ काम जोड़ें").assertExists()
        ui.onNodeWithTag("google_sign_in_button").performClick()
        ui.runOnIdle { assertEquals(1,taps) }
        ui.onNodeWithTag("google_sign_in_button").assertIsEnabled().assertHasClickAction()
    }
    @Test fun localRecordsSurviveRestart() = runBlocking {
        val c = ApplicationProvider.getApplicationContext<Context>()
        val store = DeviceLedger(c)
        store.saveAttendance(record,false).getOrThrow()
        store.saveFinanceEntry(money[0]).getOrThrow()
        store.saveFinanceEntry(money[1]).getOrThrow()
        store.saveLendingEntry(loans[0]).getOrThrow()
        val fresh = DeviceLedger(c)
        assertEquals(iso,fresh.observeAttendance().first().single().date)
        val entries = fresh.observeFinance().first()
        assertEquals(2,entries.size)
        val loan = fresh.observeLending().first().single()
        fresh.toggleLendingStatus(loan).getOrThrow()
        assertEquals("SETTLED",fresh.observeLending().first().single().status)
        fresh.deleteFinanceEntry(entries.first().id).getOrThrow()
        assertEquals(1,fresh.observeFinance().first().size)
        fresh.deleteLendingEntry(loan.id).getOrThrow()
        assertTrue(fresh.observeLending().first().isEmpty())
    }
    @Test fun successfulAccountExchange() = runBlocking {
        var checked = false
        val result = completeGoogleLogin({ "fake-test-token" }, { checked && it=="fake-test-token" }, { checked=true })
        assertNull(result)
    }
    @Test fun failedExchangeIsVisible() = runBlocking {
        assertTrue(completeGoogleLogin({"test"},{false},{})!!.startsWith("FIREBASE_SESSION"))
        assertTrue(completeGoogleLogin({"test"},{throw com.google.firebase.auth.FirebaseAuthException("ERROR_INVALID_CREDENTIAL","test")},{})!!.contains("ERROR_INVALID_CREDENTIAL"))
        assertTrue(completeGoogleLogin({""},{true},{})!!.startsWith("GOOGLE_TOKEN"))
        assertTrue(completeGoogleLogin({throw androidx.credentials.exceptions.GetCredentialCancellationException("closed")},{true},{})!!.contains("GOOGLE_CANCELLED"))
    }
    @Test fun bothGooglePickersUseWebClient() {
        val id=ApplicationProvider.getApplicationContext<Context>().getString(R.string.default_web_client_id)
        val first=googleRequest(id,false).credentialOptions.single() as com.google.android.libraries.identity.googleid.GetGoogleIdOption
        assertFalse(first.filterByAuthorizedAccounts)
        assertEquals(id, first.serverClientId)
        val alt=googleRequest(id,true).credentialOptions.single() as com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
        assertEquals(id,alt.serverClientId)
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