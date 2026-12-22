package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppConfig
import com.example.data.AppDate
import com.example.data.DateUtil
import com.example.data.FinanceEntry
import com.example.data.FinanceType
import com.example.data.LendingDirection
import com.example.data.LendingEntry
import com.example.data.LendingStatus
import com.example.data.SummaryCalculator
import com.example.ui.components.AppDatePickerDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.BorrowedColor
import com.example.ui.theme.BorrowedTint
import com.example.ui.theme.ExpenseColor
import com.example.ui.theme.ExpenseTint
import com.example.ui.theme.IncomeColor
import com.example.ui.theme.IncomeTint
import com.example.ui.theme.LentColor
import com.example.ui.theme.LentTint
import com.example.ui.theme.OvertimeColor

@Composable
fun FinanceScreen(
  year: Int,
  month: Int,
  currencySymbol: String,
  financeEntries: List<FinanceEntry>,
  lendingEntries: List<LendingEntry>,
  onSaveFinance: (FinanceEntry, () -> Unit) -> Unit,
  onDeleteFinance: (String) -> Unit,
  onSaveLending: (LendingEntry, () -> Unit) -> Unit,
  onToggleLendingStatus: (LendingEntry) -> Unit,
  onDeleteLending: (String) -> Unit,
) {
  var subTab by remember { mutableIntStateOf(0) } // 0 = Transactions, 1 = Lending Ledger
  var txFilter by remember { mutableStateOf("ALL") }
  var lendFilter by remember { mutableStateOf("ALL") }
  var editingFinance by remember { mutableStateOf<FinanceEntry?>(null) }
  var showFinanceSheet by remember { mutableStateOf(false) }
  var editingLending by remember { mutableStateOf<LendingEntry?>(null) }
  var showLendingSheet by remember { mutableStateOf(false) }
  var deleteFinanceTarget by remember { mutableStateOf<FinanceEntry?>(null) }
  var deleteLendingTarget by remember { mutableStateOf<LendingEntry?>(null) }

  val monthStart = remember(year, month) { DateUtil.startOfMonth(year, month) }
  val monthEnd = remember(year, month) { DateUtil.endOfMonth(year, month) }

  val summary = remember(year, month, financeEntries, lendingEntries) {
    SummaryCalculator.computeFinance(
      startDate = monthStart,
      endDate = monthEnd,
      financeEntries = financeEntries,
      lendingEntries = lendingEntries,
      mode = com.example.data.DateRangeMode.MONTHLY,
    )
  }

  val allTimePendingLent = remember(lendingEntries) {
    lendingEntries.filter { it.parsedDirection == LendingDirection.LENT && it.parsedStatus == LendingStatus.PENDING }
      .sumOf { it.amount }
  }
  val allTimePendingBorrowed = remember(lendingEntries) {
    lendingEntries.filter { it.parsedDirection == LendingDirection.BORROWED && it.parsedStatus == LendingStatus.PENDING }
      .sumOf { it.amount }
  }

  val visibleTransactions = remember(financeEntries, year, month, txFilter) {
    val prefix = String.format("%04d-%02d-", year, month)
    financeEntries
      .filter { it.date.startsWith(prefix) }
      .filter {
        when (txFilter) {
          "INCOME" -> it.parsedType == FinanceType.INCOME
          "EXPENSE" -> it.parsedType == FinanceType.EXPENSE
          else -> true
        }
      }
  }

  val visibleLending = remember(lendingEntries, lendFilter) {
    lendingEntries.filter {
      when (lendFilter) {
        "PENDING" -> it.parsedStatus == LendingStatus.PENDING
        "SETTLED" -> it.parsedStatus == LendingStatus.SETTLED
        "LENT" -> it.parsedDirection == LendingDirection.LENT
        "BORROWED" -> it.parsedDirection == LendingDirection.BORROWED
        else -> true
      }
    }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background),
  ) {
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 88.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      // Monthly Cashflow Summary Card
      item {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(18.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline),
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "${DateUtil.monthShortName(month)} $year Summary",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = "Net: ${SummaryCalculator.formatCurrency(summary.netBalance, currencySymbol)}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (summary.netBalance >= 0) IncomeColor else ExpenseColor,
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              MiniFinanceTile(
                label = "Income",
                value = SummaryCalculator.formatCurrencyCompact(summary.totalIncome, currencySymbol),
                color = IncomeColor,
                bg = IncomeTint,
                modifier = Modifier.weight(1f),
              )
              MiniFinanceTile(
                label = "Expense",
                value = SummaryCalculator.formatCurrencyCompact(summary.totalExpense, currencySymbol),
                color = ExpenseColor,
                bg = ExpenseTint,
                modifier = Modifier.weight(1f),
              )
              MiniFinanceTile(
                label = "To Receive",
                value = SummaryCalculator.formatCurrencyCompact(allTimePendingLent, currencySymbol),
                color = LentColor,
                bg = LentTint,
                modifier = Modifier.weight(1f),
              )
              MiniFinanceTile(
                label = "To Pay",
                value = SummaryCalculator.formatCurrencyCompact(allTimePendingBorrowed, currencySymbol),
                color = BorrowedColor,
                bg = BorrowedTint,
                modifier = Modifier.weight(1f),
              )
            }
          }
        }
      }

      // Segmented switcher: Transactions vs Lending Ledger
      item {
        Surface(
          modifier = Modifier.fillMaxWidth().height(48.dp),
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceVariant,
        ) {
          Row(
            modifier = Modifier.fillMaxSize().padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            listOf("Transactions", "Lending Ledger").forEachIndexed { idx, title ->
              val selected = subTab == idx
              Box(
                modifier = Modifier
                  .weight(1f)
                  .fillMaxSize()
                  .clip(RoundedCornerShape(9.dp))
                  .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
                  .clickable { subTab = idx }
                  .testTag("finance_subtab_$idx"),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = title,
                  style = MaterialTheme.typography.labelLarge,
                  color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                )
              }
            }
          }
        }
      }

      // Filter Chips Row
      item {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          if (subTab == 0) {
            listOf("ALL" to "All", "INCOME" to "Income", "EXPENSE" to "Expense").forEach { (key, label) ->
              FilterChip(
                selected = txFilter == key,
                onClick = { txFilter = key },
                label = { Text(label, maxLines = 1) },
              )
            }
          } else {
            listOf(
              "ALL" to "All",
              "PENDING" to "Pending",
              "LENT" to "To Receive",
              "BORROWED" to "To Pay",
              "SETTLED" to "Settled",
            ).forEach { (key, label) ->
              FilterChip(
                selected = lendFilter == key,
                onClick = { lendFilter = key },
                label = { Text(label, maxLines = 1) },
              )
            }
          }
        }
      }

      // List Content
      if (subTab == 0) {
        if (visibleTransactions.isEmpty()) {
          item {
            EmptyStateCard(
              icon = Icons.Filled.ReceiptLong,
              title = "No transactions for ${DateUtil.monthShortName(month)} $year",
              message = "Tap + Add to log daily income or expenses.",
            )
          }
        } else {
          items(visibleTransactions, key = { it.id.ifBlank { it.hashCode().toString() } }) { entry ->
            FinanceRowCard(
              entry = entry,
              currencySymbol = currencySymbol,
              onEdit = {
                editingFinance = entry
                showFinanceSheet = true
              },
              onDelete = { deleteFinanceTarget = entry },
            )
          }
        }
      } else {
        if (visibleLending.isEmpty()) {
          item {
            EmptyStateCard(
              icon = Icons.Filled.Handshake,
              title = "No lending or borrowing entries",
              message = "Tap + Add to track money given to or owed by people.",
            )
          }
        } else {
          items(visibleLending, key = { it.id.ifBlank { it.hashCode().toString() } }) { entry ->
            LendingRowCard(
              entry = entry,
              currencySymbol = currencySymbol,
              onToggleStatus = { onToggleLendingStatus(entry) },
              onEdit = {
                editingLending = entry
                showLendingSheet = true
              },
              onDelete = { deleteLendingTarget = entry },
            )
          }
        }
      }
    }

    // FAB for Adding Transactions / Lending Entries
    FloatingActionButton(
      onClick = {
        if (subTab == 0) {
          editingFinance = null
          showFinanceSheet = true
        } else {
          editingLending = null
          showLendingSheet = true
        }
      },
      containerColor = MaterialTheme.colorScheme.primary,
      contentColor = Color.White,
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .padding(16.dp)
        .testTag("finance_add_fab"),
    ) {
      Icon(Icons.Filled.Add, contentDescription = if (subTab == 0) "Add transaction" else "Add lending entry")
    }
  }

  // Sheets & Delete Confirmations
  if (showFinanceSheet) {
    FinanceEditorSheet(
      initial = editingFinance,
      defaultDate = AppDate.today(),
      currencySymbol = currencySymbol,
      onDismiss = { showFinanceSheet = false },
      onSave = { entry ->
        onSaveFinance(entry) { showFinanceSheet = false }
      },
    )
  }

  if (showLendingSheet) {
    LendingEditorSheet(
      initial = editingLending,
      defaultDate = AppDate.today(),
      currencySymbol = currencySymbol,
      onDismiss = { showLendingSheet = false },
      onSave = { entry ->
        onSaveLending(entry) { showLendingSheet = false }
      },
    )
  }

  deleteFinanceTarget?.let { target ->
    AlertDialog(
      onDismissRequest = { deleteFinanceTarget = null },
      title = { Text("Delete transaction?") },
      text = {
        Text("Remove ${target.category} (${SummaryCalculator.formatCurrency(target.amount, currencySymbol)}) on ${target.date}?")
      },
      confirmButton = {
        TextButton(
          onClick = {
            onDeleteFinance(target.id)
            deleteFinanceTarget = null
          },
        ) {
          Text("Delete", color = ExpenseColor)
        }
      },
      dismissButton = {
        TextButton(onClick = { deleteFinanceTarget = null }) {
          Text("Cancel")
        }
      },
    )
  }

  deleteLendingTarget?.let { target ->
    AlertDialog(
      onDismissRequest = { deleteLendingTarget = null },
      title = { Text("Delete ledger entry?") },
      text = {
        Text("Remove ${target.personName} (${SummaryCalculator.formatCurrency(target.amount, currencySymbol)})?")
      },
      confirmButton = {
        TextButton(
          onClick = {
            onDeleteLending(target.id)
            deleteLendingTarget = null
          },
        ) {
          Text("Delete", color = ExpenseColor)
        }
      },
      dismissButton = {
        TextButton(onClick = { deleteLendingTarget = null }) {
          Text("Cancel")
        }
      },
    )
  }
}

@Composable
private fun MiniFinanceTile(
  label: String,
  value: String,
  color: Color,
  bg: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(10.dp),
    color = bg,
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = value,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        color = color,
        maxLines = 1,
        softWrap = false,
      )
      Text(
        text = label,
        fontSize = 9.5.sp,
        color = Color(0xFF334155),
        maxLines = 1,
        softWrap = false,
      )
    }
  }
}

@Composable
private fun FinanceRowCard(
  entry: FinanceEntry,
  currencySymbol: String,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  val isIncome = entry.parsedType == FinanceType.INCOME
  val accent = if (isIncome) IncomeColor else ExpenseColor
  val tint = if (isIncome) IncomeTint else ExpenseTint

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onEdit),
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier
          .size(40.dp)
          .clip(CircleShape)
          .background(tint),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = if (isIncome) Icons.Filled.ArrowDownward else Icons.Filled.ArrowUpward,
          contentDescription = entry.parsedType.label,
          tint = accent,
          modifier = Modifier.size(20.dp),
        )
      }
      Spacer(Modifier.width(10.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = entry.category,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = if (entry.note.isNotBlank()) "${entry.date} • ${entry.note}" else entry.date,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Spacer(Modifier.width(6.dp))
      Text(
        text = "${if (isIncome) "+" else "-"}${SummaryCalculator.formatCurrency(entry.amount, currencySymbol)}",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = accent,
        maxLines = 1,
      )
      IconButton(onClick = onDelete) {
        Icon(
          imageVector = Icons.Filled.DeleteOutline,
          contentDescription = "Delete transaction",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(20.dp),
        )
      }
    }
  }
}

@Composable
private fun LendingRowCard(
  entry: LendingEntry,
  currencySymbol: String,
  onToggleStatus: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  val isLent = entry.parsedDirection == LendingDirection.LENT
  val isPending = entry.parsedStatus == LendingStatus.PENDING
  val accent = if (isLent) LentColor else BorrowedColor
  val tint = if (isLent) LentTint else BorrowedTint

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onEdit),
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 8.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(tint),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.AccountBalanceWallet,
            contentDescription = entry.parsedDirection.label,
            tint = accent,
            modifier = Modifier.size(20.dp),
          )
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = entry.personName,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = (if (isLent) "To receive" else "To pay") +
              " • ${entry.date}" +
              if (entry.dueDate.isNotBlank()) " (Due ${entry.dueDate})" else "",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Spacer(Modifier.width(6.dp))
        Text(
          text = SummaryCalculator.formatCurrency(entry.amount, currencySymbol),
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = accent,
          maxLines = 1,
        )
        IconButton(onClick = onDelete) {
          Icon(
            imageVector = Icons.Filled.DeleteOutline,
            contentDescription = "Delete ledger entry",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
          )
        }
      }
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(start = 50.dp, end = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = entry.note.ifBlank { "Tap to edit details" },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.weight(1f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.width(8.dp))
        Surface(
          modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onToggleStatus),
          shape = RoundedCornerShape(10.dp),
          color = if (isPending) Color(0xFFFEF3E2) else Color(0xFFE7F6EC),
          border = BorderStroke(1.dp, if (isPending) BorrowedColor else OvertimeColor),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = if (isPending) Icons.Filled.HourglassTop else Icons.Filled.CheckCircle,
              contentDescription = null,
              tint = if (isPending) BorrowedColor else OvertimeColor,
              modifier = Modifier.size(14.dp),
            )
            Text(
              text = if (isPending) "Pending" else "Settled",
              fontSize = 11.sp,
              fontWeight = FontWeight.SemiBold,
              color = if (isPending) BorrowedColor else OvertimeColor,
              maxLines = 1,
            )
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FinanceEditorSheet(
  initial: FinanceEntry?,
  defaultDate: AppDate,
  currencySymbol: String,
  onDismiss: () -> Unit,
  onSave: (FinanceEntry) -> Unit,
) {
  var type by remember { mutableStateOf(initial?.parsedType ?: FinanceType.EXPENSE) }
  var date by remember { mutableStateOf(initial?.date?.let { AppDate.parse(it) } ?: defaultDate) }
  var category by remember { mutableStateOf(initial?.category ?: "Food") }
  var amountText by remember { mutableStateOf(initial?.amount?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() } ?: "") }
  var note by remember { mutableStateOf(initial?.note ?: "") }
  var error by remember { mutableStateOf<String?>(null) }
  var showDatePicker by remember { mutableStateOf(false) }

  val categories = if (type == FinanceType.INCOME) AppConfig.INCOME_CATEGORIES else AppConfig.EXPENSE_CATEGORIES

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = if (initial == null) "Add Transaction" else "Edit Transaction",
        style = MaterialTheme.typography.titleLarge,
      )

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FinanceType.entries.forEach { t ->
          val selected = type == t
          val color = if (t == FinanceType.INCOME) IncomeColor else ExpenseColor
          Surface(
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .clip(RoundedCornerShape(12.dp))
              .clickable {
                type = t
                category = if (t == FinanceType.INCOME) "Salary" else "Food"
              },
            shape = RoundedCornerShape(12.dp),
            color = if (selected) color else MaterialTheme.colorScheme.surfaceVariant,
          ) {
            Box(contentAlignment = Alignment.Center) {
              Text(
                text = t.label,
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }
        }
      }

      OutlinedTextField(
        value = amountText,
        onValueChange = { amountText = it; error = null },
        label = { Text("Amount ($currencySymbol)") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("finance_amount_input"),
      )

      OutlinedButton(
        onClick = { showDatePicker = true },
        modifier = Modifier.fillMaxWidth().height(48.dp),
      ) {
        Icon(Icons.Filled.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("Date: ${date.fullLabel()}")
      }

      Text("Category", style = MaterialTheme.typography.labelLarge)
      Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        categories.forEach { cat ->
          FilterChip(
            selected = category == cat,
            onClick = { category = cat },
            label = { Text(cat, maxLines = 1) },
          )
        }
      }

      OutlinedTextField(
        value = note,
        onValueChange = { note = it.take(500) },
        label = { Text("Note (optional)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )

      if (error != null) {
        Text(error.orEmpty(), color = ExpenseColor, style = MaterialTheme.typography.bodySmall)
      }

      Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).height(48.dp)) {
          Text("Cancel")
        }
        Button(
          onClick = {
            val parsed = amountText.trim().toDoubleOrNull()
            if (parsed == null || parsed <= 0.0) {
              error = "Enter a valid positive amount."
              return@Button
            }
            onSave(
              FinanceEntry(
                id = initial?.id ?: "",
                date = date.toIso(),
                type = type.name,
                category = category,
                amount = parsed,
                note = note.trim(),
              ),
            )
          },
          modifier = Modifier.weight(1f).height(48.dp).testTag("finance_save_button"),
        ) {
          Text("Save")
        }
      }
    }
  }

  if (showDatePicker) {
    AppDatePickerDialog(
      initialDate = date,
      onDismiss = { showDatePicker = false },
      onConfirm = {
        date = it
        showDatePicker = false
      },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LendingEditorSheet(
  initial: LendingEntry?,
  defaultDate: AppDate,
  currencySymbol: String,
  onDismiss: () -> Unit,
  onSave: (LendingEntry) -> Unit,
) {
  var direction by remember { mutableStateOf(initial?.parsedDirection ?: LendingDirection.LENT) }
  var status by remember { mutableStateOf(initial?.parsedStatus ?: LendingStatus.PENDING) }
  var personName by remember { mutableStateOf(initial?.personName ?: "") }
  var amountText by remember { mutableStateOf(initial?.amount?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() } ?: "") }
  var date by remember { mutableStateOf(initial?.date?.let { AppDate.parse(it) } ?: defaultDate) }
  var dueDate by remember { mutableStateOf(initial?.dueDate?.let { AppDate.parse(it) }) }
  var note by remember { mutableStateOf(initial?.note ?: "") }
  var error by remember { mutableStateOf<String?>(null) }
  var showDatePicker by remember { mutableStateOf(false) }
  var showDuePicker by remember { mutableStateOf(false) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = if (initial == null) "Add Lending / Borrowing" else "Edit Ledger Entry",
        style = MaterialTheme.typography.titleLarge,
      )

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        LendingDirection.entries.forEach { d ->
          val selected = direction == d
          val color = if (d == LendingDirection.LENT) LentColor else BorrowedColor
          Surface(
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .clip(RoundedCornerShape(12.dp))
              .clickable { direction = d },
            shape = RoundedCornerShape(12.dp),
            color = if (selected) color else MaterialTheme.colorScheme.surfaceVariant,
          ) {
            Box(contentAlignment = Alignment.Center) {
              Text(
                text = if (d == LendingDirection.LENT) "Lent (Receive)" else "Borrowed (Pay)",
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
              )
            }
          }
        }
      }

      OutlinedTextField(
        value = personName,
        onValueChange = { personName = it.take(80); error = null },
        label = { Text("Person Name") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("lending_person_input"),
      )

      OutlinedTextField(
        value = amountText,
        onValueChange = { amountText = it; error = null },
        label = { Text("Amount ($currencySymbol)") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("lending_amount_input"),
      )

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
          onClick = { showDatePicker = true },
          modifier = Modifier.weight(1f).height(48.dp),
        ) {
          Text("Date: ${date.shortLabel()}", maxLines = 1, fontSize = 12.sp)
        }
        OutlinedButton(
          onClick = { showDuePicker = true },
          modifier = Modifier.weight(1f).height(48.dp),
        ) {
          Text(dueDate?.let { "Due: ${it.shortLabel()}" } ?: "Due Date (Opt)", maxLines = 1, fontSize = 12.sp)
        }
      }

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        LendingStatus.entries.forEach { st ->
          FilterChip(
            selected = status == st,
            onClick = { status = st },
            label = { Text(st.label) },
          )
        }
      }

      OutlinedTextField(
        value = note,
        onValueChange = { note = it.take(500) },
        label = { Text("Note (optional)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )

      if (error != null) {
        Text(error.orEmpty(), color = ExpenseColor, style = MaterialTheme.typography.bodySmall)
      }

      Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).height(48.dp)) {
          Text("Cancel")
        }
        Button(
          onClick = {
            if (personName.trim().isBlank()) {
              error = "Enter the person's name."
              return@Button
            }
            val parsed = amountText.trim().toDoubleOrNull()
            if (parsed == null || parsed <= 0.0) {
              error = "Enter a valid positive amount."
              return@Button
            }
            onSave(
              LendingEntry(
                id = initial?.id ?: "",
                date = date.toIso(),
                direction = direction.name,
                personName = personName.trim(),
                amount = parsed,
                dueDate = dueDate?.toIso() ?: "",
                note = note.trim(),
                status = status.name,
              ),
            )
          },
          modifier = Modifier.weight(1f).height(48.dp).testTag("lending_save_button"),
        ) {
          Text("Save")
        }
      }
    }
  }

  if (showDatePicker) {
    AppDatePickerDialog(
      initialDate = date,
      onDismiss = { showDatePicker = false },
      onConfirm = { date = it; showDatePicker = false },
    )
  }

  if (showDuePicker) {
    AppDatePickerDialog(
      initialDate = dueDate ?: date,
      onDismiss = { showDuePicker = false },
      onConfirm = { dueDate = it; showDuePicker = false },
    )
  }
}
