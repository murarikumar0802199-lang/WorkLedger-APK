package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOutUser
import com.example.data.AppDate
import com.example.data.AppTab
import com.example.data.DateUtil
import com.example.data.WorkLedgerRepository
import com.example.data.DeviceLedger
import com.example.data.LOCAL_PROFILE
import com.example.auth.onGoogleSignInClicked
import com.example.ui.WorkLedgerViewModel
import com.example.ui.components.AdBannerSlot
import com.example.ui.components.WorkLedgerBottomBar
import com.example.ui.components.WorkLedgerTopBar
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.FinanceScreen
import com.example.ui.screens.MonthlyCalendarScreen
import com.example.ui.screens.YearlyOverviewScreen
import com.example.ui.sheets.AccountBackupSheet
import com.example.ui.sheets.DayEditorSheetHost
import com.example.ui.sheets.ReportSheet
import com.example.ui.theme.WorkLedgerTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
  var taskRequest by mutableStateOf<Pair<String, Long>?>(null)
  private fun checkTaskIntent(input: android.content.Intent) {
    val date = input.getStringExtra("taskDate") ?: return
    val formatter = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
    formatter.isLenient = false
    if (date.length == 10 && runCatching { formatter.format(formatter.parse(date)!!) }.getOrNull() == date)
      taskRequest = date to System.nanoTime()
  }
  override fun onNewIntent(intent: android.content.Intent) {
    super.onNewIntent(intent)
    checkTaskIntent(intent)
  }
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    if (savedInstanceState == null) checkTaskIntent(intent)
    enableEdgeToEdge()
    setContent {
      WorkLedgerTheme {
        WorkLedgerRootApp()
      }
    }
  }
}

@Composable
private fun WorkLedgerRootApp() {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }
  var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

  DisposableEffect(Unit) {
    val listener = FirebaseAuth.AuthStateListener { auth ->
      currentUser = auth.currentUser
    }
    Firebase.auth.addAuthStateListener(listener)
    onDispose { Firebase.auth.removeAuthStateListener(listener) }
  }

  // Firebase restores existing sessions. Only the button should open the account picker.
  val user = currentUser
  var busy by remember { mutableStateOf(false) }
  var verifying by remember { mutableStateOf(false) }
  var loginError by remember { mutableStateOf<String?>(null) }
  var usedButton by remember { mutableStateOf(false) }
  fun startLogin(explicit: Boolean) {
    if (busy || user != null) return
    loginError = null
    busy = true
    verifying = false
    usedButton = explicit
    onGoogleSignInClicked(context,credentialManager,
      onAuthSuccess={
        busy=false
        currentUser=Firebase.auth.currentUser
        android.widget.Toast.makeText(context,"Google से लॉगिन सफल",android.widget.Toast.LENGTH_LONG).show()
      },
      onAuthError={ busy=false; loginError=it },
      scope=scope,
      explicitButton=explicit,
      onVerifying={ verifying=true })
  }
  if (user == null) loginError?.let { message ->
    AlertDialog(onDismissRequest={loginError=null},title={ Text("Google Sign-in") },
      text={ Text(message) },
      confirmButton={ TextButton(onClick={startLogin(!usedButton)}) { Text("दूसरा तरीका आज़माएँ") } },
      dismissButton={ TextButton(onClick={loginError=null}) { Text("बंद करें") } })
  }
  if (busy && verifying && user == null) {
    androidx.compose.material3.LinearProgressIndicator()
  }
  key(user?.uid ?: LOCAL_PROFILE) {
      WorkLedgerDashboard(
        user = user,
        busy = busy,
        onLogin = { startLogin(false) },
        onSignOut = {
          signOutUser(
            credentialManager = credentialManager,
            scope = scope,
            onSignOutComplete = { currentUser = null },
          )
        },
      )
  }
}

@Composable
internal fun WorkLedgerDashboard(
  user: FirebaseUser?,
  busy: Boolean,
  onLogin: () -> Unit,
  onSignOut: () -> Unit,
) {
  val context = LocalContext.current
  val profile = user?.uid ?: LOCAL_PROFILE
  val vm: WorkLedgerViewModel = viewModel(
    key = profile,
    factory = viewModelFactory {
      initializer { WorkLedgerViewModel(if(user == null) DeviceLedger(context.applicationContext) else WorkLedgerRepository(context.applicationContext)) }
    },
  )

  val state by vm.uiState.collectAsStateWithLifecycle()
  val activity = context as? MainActivity
  val request = activity?.taskRequest
  var taskDate by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<String?>(null) }
  LaunchedEffect(profile) { if(user != null) context.stopTasks(LOCAL_PROFILE); context.syncTasks(profile) }
  LaunchedEffect(request) {
    if (request != null) {
      taskDate = request.first
      vm.selectTab(AppTab.TASKS)
      activity?.taskRequest = null
    }
  }
  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(vm) {
    vm.messages.collect { message ->
      snackbarHostState.showSnackbar(message)
    }
  }

  // Zero-permission SAF JSON Export launcher
  val exportLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/json"),
  ) { uri ->
    if (uri != null) {
      val json = vm.buildBackupJson()
      try {
        context.contentResolver.openOutputStream(uri)?.use { stream ->
          stream.write(json.toByteArray(Charsets.UTF_8))
        }
        vm.emitMessage("Backup JSON exported successfully")
      } catch (e: Exception) {
        vm.emitMessage("Export failed: ${e.localizedMessage ?: "Could not write file"}")
      }
    }
  }

  // Zero-permission SAF JSON Import launcher
  val importLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
  ) { uri ->
    if (uri != null) {
      try {
        val text = context.contentResolver.openInputStream(uri)?.use { stream ->
          stream.bufferedReader(Charsets.UTF_8).readText()
        }.orEmpty()
        if (text.isNotBlank()) {
          vm.stageImportJson(text)
        } else {
          vm.emitMessage("Selected backup file is empty")
        }
      } catch (e: Exception) {
        vm.emitMessage("Import failed: ${e.localizedMessage ?: "Could not read file"}")
      }
    }
  }

  // Back button handling for overlays and sub-tabs
  BackHandler(enabled = state.showReportSheet || state.showAccountSheet || state.activeDayEditor != null || state.activeTab != AppTab.YEAR) {
    when {
      state.activeDayEditor != null -> vm.closeDayEditor()
      state.showReportSheet -> vm.toggleReportSheet(false)
      state.showAccountSheet -> vm.toggleAccountSheet(false)
      state.activeTab != AppTab.YEAR -> vm.selectTab(AppTab.YEAR)
    }
  }

  val topTitle = when (state.activeTab) {
    AppTab.TASKS -> "Daily Tasks"
    AppTab.YEAR -> "${state.activeYear}"
    AppTab.MONTH -> "${DateUtil.monthShortName(state.activeMonth)} ${state.activeYear}"
    AppTab.FINANCE -> "Finance"
    AppTab.ANALYTICS -> "Analytics"
  }
  val topSubtitle = when (state.activeTab) {
    AppTab.TASKS -> "Progress & reminders"
    AppTab.YEAR -> "Yearly Overview"
    AppTab.MONTH -> "Tap a date to mark"
    AppTab.FINANCE -> "${DateUtil.monthShortName(state.activeMonth)} ${state.activeYear} • ${state.currencySymbol}"
    AppTab.ANALYTICS -> "Live KPIs & Charts"
  }
  val onPrev: (() -> Unit)? = when (state.activeTab) {
    AppTab.TASKS -> null
    AppTab.YEAR -> { { vm.shiftYear(-1) } }
    AppTab.MONTH, AppTab.FINANCE -> { { vm.shiftMonth(-1) } }
    AppTab.ANALYTICS -> null
  }
  val onNext: (() -> Unit)? = when (state.activeTab) {
    AppTab.TASKS -> null
    AppTab.YEAR -> { { vm.shiftYear(1) } }
    AppTab.MONTH, AppTab.FINANCE -> { { vm.shiftMonth(1) } }
    AppTab.ANALYTICS -> null
  }

  val triggerExport = {
    val fileName = "workledger_backup_${AppDate.today().toIso()}.json"
    exportLauncher.launch(fileName)
  }
  val triggerImport = {
    importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
  }

  Scaffold(
    topBar = {
      WorkLedgerTopBar(
        title = topTitle,
        subtitle = topSubtitle,
        onPrev = onPrev,
        onNext = onNext,
        isSignedIn = user != null,
        onLogin = onLogin,
        loginBusy = busy,
        isSyncing = state.isSyncing,
        adPreviewEnabled = state.adSlotPreviewEnabled,
        onOpenReport = { vm.toggleReportSheet(true) },
        onOpenAccount = { vm.toggleAccountSheet(true) },
        onJumpToday = { vm.jumpToToday() },
        onExportJson = triggerExport,
        onImportJson = triggerImport,
        onToggleAdPreview = { vm.toggleAdSlotPreview() },
      )
    },
    bottomBar = {
      Column {
        AdBannerSlot(enabled = state.adSlotPreviewEnabled)
        WorkLedgerBottomBar(
          activeTab = state.activeTab,
        onSelectTab = { taskDate = null; vm.selectTab(it) },
        )
      }
    },
    snackbarHost = { SnackbarHost(snackbarHostState) },
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
    ) {
      when (state.activeTab) {
        AppTab.TASKS -> DailyTasks(profile,taskDate)
        AppTab.YEAR -> YearlyOverviewScreen(
          year = state.activeYear,
          attendanceMap = state.attendanceMap,
          activeFilter = state.yearlyFilter,
          onSelectFilter = { vm.setYearlyFilter(it) },
          onOpenMonth = { y, m -> vm.openMonth(y, m) },
        )

        AppTab.MONTH -> MonthlyCalendarScreen(
          year = state.activeYear,
          month = state.activeMonth,
          selectedDate = state.selectedDate,
          activeBrush = state.activeBrush,
          activeDuration = state.activeDuration,
          attendanceMap = state.attendanceMap,
          financeEntries = state.financeList,
          onShiftMonth = { vm.shiftMonth(it) },
          onSelectBrush = { vm.setActiveBrush(it) },
          onSelectDuration = { vm.setActiveDuration(it) },
          onDateTap = { vm.onDateTapped(it) },
          onDateLongPressOrDetails = { date -> vm.openDayEditor(date, com.example.ui.EditorKind.DAY_DETAILS) },
        )

        AppTab.FINANCE -> FinanceScreen(
          year = state.activeYear,
          month = state.activeMonth,
          currencySymbol = state.currencySymbol,
          financeEntries = state.financeList,
          lendingEntries = state.lendingList,
          onSaveFinance = { entry, onDone -> vm.saveFinanceEntry(entry, onDone) },
          onDeleteFinance = { vm.deleteFinanceEntry(it) },
          onSaveLending = { entry, onDone -> vm.saveLendingEntry(entry, onDone) },
          onToggleLendingStatus = { vm.toggleLendingStatus(it) },
          onDeleteLending = { vm.deleteLendingEntry(it) },
        )

        AppTab.ANALYTICS -> AnalyticsScreen(
          mode = state.analyticsMode,
          activeYear = state.activeYear,
          activeMonth = state.activeMonth,
          customStart = state.customStart,
          customEnd = state.customEnd,
          report = state.activeReport,
          currencySymbol = state.currencySymbol,
          onChangeMode = { vm.setAnalyticsMode(it) },
          onChangeCustomRange = { s, e -> vm.setCustomRange(s, e) },
        )
      }
    }
  }

  // Modal Sheets
  state.activeDayEditor?.let { editor ->
    DayEditorSheetHost(
      editorState = editor,
      existing = state.attendanceMap[editor.date.toIso()],
      onDismiss = { vm.closeDayEditor() },
      onSaveOvertime = { d, h -> vm.saveOvertime(d, h) },
      onSaveTardy = { d, m -> vm.saveTardy(d, m) },
      onSaveWorkplace = { d, w -> vm.saveWorkplace(d, w) },
      onSaveNote = { d, n -> vm.saveNote(d, n) },
      onSwitchKind = { kind -> vm.openDayEditor(editor.date, kind) },
      onClearDay = { d -> vm.clearDayRecord(d) },
    )
  }

  if (state.showReportSheet) {
    ReportSheet(
      activeYear = state.activeYear,
      activeMonth = state.activeMonth,
      initialStart = state.customStart,
      initialEnd = state.customEnd,
      currencySymbol = state.currencySymbol,
      attendanceMap = state.attendanceMap,
      financeEntries = state.financeList,
      lendingEntries = state.lendingList,
      onDismiss = { vm.toggleReportSheet(false) },
    )
  }

  if (state.showAccountSheet) {
    AccountBackupSheet(
      guest = user == null,
      userEmail = user?.email,
      userName = user?.displayName,
      isSyncing = state.isSyncing,
      lastSyncedMillis = state.lastSyncedMillis,
      totalRecordsCount = state.attendanceMap.size + state.financeList.size + state.lendingList.size,
      currentCurrencyCode = state.settings.currencyCode,
      adPreviewEnabled = state.adSlotPreviewEnabled,
      onSyncNow = { vm.syncNow() },
      onExportJson = triggerExport,
      onImportJson = triggerImport,
      onSelectCurrency = { code, symbol -> vm.updateCurrency(code, symbol) },
      onToggleAdPreview = { vm.toggleAdSlotPreview() },
      onSignOut = {
        vm.toggleAccountSheet(false)
          context.stopTasks(profile)
          onSignOut()
      },
      onDismiss = { vm.toggleAccountSheet(false) },
    )
  }

  // Explicit confirmation dialog before restoring a JSON backup
  state.pendingImportPayload?.let { payload ->
    AlertDialog(
      onDismissRequest = { vm.dismissPendingImport() },
      title = { Text("Restore backup?") },
      text = {
        Text(
          "This backup contains ${payload.attendance.size} attendance days, " +
            "${payload.finance.size} transactions, and ${payload.lending.size} lending entries. " +
            (if(user==null) "Matching entries on this device will be updated." else "Matching dates/entries will be updated in your cloud account."),
        )
      },
      confirmButton = {
        TextButton(onClick = { vm.confirmImportBackup() }) {
          Text("Restore Now")
        }
      },
      dismissButton = {
        TextButton(onClick = { vm.dismissPendingImport() }) {
          Text("Cancel")
        }
      },
    )
  }
}
