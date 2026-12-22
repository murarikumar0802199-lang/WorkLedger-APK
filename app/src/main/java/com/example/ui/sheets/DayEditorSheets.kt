package com.example.ui.sheets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AppDate
import com.example.data.AttendanceRecord
import com.example.data.LeaveType
import com.example.data.SummaryCalculator
import com.example.data.WorkplaceType
import com.example.ui.EditorKind
import com.example.ui.EditorModalState
import com.example.ui.theme.ExpenseColor
import com.example.ui.theme.OvertimeColor
import com.example.ui.theme.ProNotesColor
import com.example.ui.theme.ProWorkplaceColor
import com.example.ui.theme.TardyColor
import com.example.ui.theme.WorkplaceCoworkColor
import com.example.ui.theme.WorkplaceFieldColor
import com.example.ui.theme.WorkplaceHomeColor
import com.example.ui.theme.WorkplaceOfficeColor
import com.example.ui.theme.WorkplaceTripColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayEditorSheetHost(
  editorState: EditorModalState,
  existing: AttendanceRecord?,
  onDismiss: () -> Unit,
  onSaveOvertime: (AppDate, Double) -> Unit,
  onSaveTardy: (AppDate, Int) -> Unit,
  onSaveWorkplace: (AppDate, WorkplaceType) -> Unit,
  onSaveNote: (AppDate, String) -> Unit,
  onSwitchKind: (EditorKind) -> Unit,
  onClearDay: (AppDate) -> Unit,
) {
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
  ) {
    when (editorState.kind) {
      EditorKind.OVERTIME -> OvertimeEditorContent(
        date = editorState.date,
        initialHours = existing?.overtimeHours ?: 0.0,
        onDismiss = onDismiss,
        onSave = { onSaveOvertime(editorState.date, it) },
      )
      EditorKind.TARDY -> TardyEditorContent(
        date = editorState.date,
        initialMinutes = existing?.tardyMinutes ?: 0,
        onDismiss = onDismiss,
        onSave = { onSaveTardy(editorState.date, it) },
      )
      EditorKind.WORKPLACE -> WorkplaceEditorContent(
        date = editorState.date,
        initial = existing?.parsedWorkplace ?: WorkplaceType.NONE,
        onDismiss = onDismiss,
        onSelect = { onSaveWorkplace(editorState.date, it) },
      )
      EditorKind.NOTES -> NoteEditorContent(
        date = editorState.date,
        initial = existing?.note.orEmpty(),
        onDismiss = onDismiss,
        onSave = { onSaveNote(editorState.date, it) },
      )
      EditorKind.DAY_DETAILS -> DayDetailsContent(
        date = editorState.date,
        record = existing,
        onSwitchKind = onSwitchKind,
        onClearDay = { onClearDay(editorState.date) },
        onDismiss = onDismiss,
      )
    }
  }
}

@Composable
private fun OvertimeEditorContent(
  date: AppDate,
  initialHours: Double,
  onDismiss: () -> Unit,
  onSave: (Double) -> Unit,
) {
  var text by remember {
    mutableStateOf(
      if (initialHours > 0.0) SummaryCalculator.formatHoursCompact(initialHours) else "",
    )
  }
  var error by remember { mutableStateOf<String?>(null) }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 20.dp, vertical = 10.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Text(
      text = "Overtime • ${date.fullLabel()}",
      style = MaterialTheme.typography.titleLarge,
      color = OvertimeColor,
    )
    Text(
      text = "Pick a quick preset or enter exact overtime hours (0–24).",
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Row(
      modifier = Modifier.horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      listOf("1", "1.5", "2", "3", "4", "5", "8").forEach { preset ->
        FilterChip(
          selected = text == preset,
          onClick = { text = preset; error = null },
          label = { Text("${preset}h") },
        )
      }
    }

    OutlinedTextField(
      value = text,
      onValueChange = { text = it; error = null },
      label = { Text("Overtime hours") },
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("overtime_hours_input"),
    )

    if (error != null) {
      Text(error.orEmpty(), color = ExpenseColor, style = MaterialTheme.typography.bodySmall)
    }

    Row(
      modifier = Modifier.fillMaxWidth().padding(bottom = 18.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      OutlinedButton(onClick = { onSave(0.0) }, modifier = Modifier.weight(1f).height(48.dp)) {
        Text("Clear")
      }
      Button(
        onClick = {
          val valHours = if (text.isBlank()) 0.0 else text.trim().toDoubleOrNull()
          if (valHours == null || valHours < 0.0 || valHours > 24.0) {
            error = "Enter a valid number between 0 and 24."
            return@Button
          }
          onSave(valHours)
        },
        modifier = Modifier.weight(1f).height(48.dp).testTag("overtime_save_button"),
      ) {
        Text("Save")
      }
    }
  }
}

@Composable
private fun TardyEditorContent(
  date: AppDate,
  initialMinutes: Int,
  onDismiss: () -> Unit,
  onSave: (Int) -> Unit,
) {
  var text by remember { mutableStateOf(if (initialMinutes > 0) initialMinutes.toString() else "") }
  var error by remember { mutableStateOf<String?>(null) }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 20.dp, vertical = 10.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Text(
      text = "Tardy • ${date.fullLabel()}",
      style = MaterialTheme.typography.titleLarge,
      color = TardyColor,
    )
    Text(
      text = "Pick minutes late or enter an exact value (0–1440).",
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Row(
      modifier = Modifier.horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      listOf(5, 10, 15, 20, 30, 45, 60).forEach { mins ->
        FilterChip(
          selected = text == mins.toString(),
          onClick = { text = mins.toString(); error = null },
          label = { Text("${mins}m") },
        )
      }
    }

    OutlinedTextField(
      value = text,
      onValueChange = { text = it; error = null },
      label = { Text("Minutes late") },
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("tardy_minutes_input"),
    )

    if (error != null) {
      Text(error.orEmpty(), color = ExpenseColor, style = MaterialTheme.typography.bodySmall)
    }

    Row(
      modifier = Modifier.fillMaxWidth().padding(bottom = 18.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      OutlinedButton(onClick = { onSave(0) }, modifier = Modifier.weight(1f).height(48.dp)) {
        Text("Clear")
      }
      Button(
        onClick = {
          val mins = if (text.isBlank()) 0 else text.trim().toIntOrNull()
          if (mins == null || mins < 0 || mins > 1440) {
            error = "Enter a valid integer between 0 and 1440."
            return@Button
          }
          onSave(mins)
        },
        modifier = Modifier.weight(1f).height(48.dp).testTag("tardy_save_button"),
      ) {
        Text("Save")
      }
    }
  }
}

@Composable
private fun WorkplaceEditorContent(
  date: AppDate,
  initial: WorkplaceType,
  onDismiss: () -> Unit,
  onSelect: (WorkplaceType) -> Unit,
) {
  val options = listOf(
    WorkplaceType.OFFICE to WorkplaceOfficeColor,
    WorkplaceType.HOME to WorkplaceHomeColor,
    WorkplaceType.COWORK to WorkplaceCoworkColor,
    WorkplaceType.FIELD to WorkplaceFieldColor,
    WorkplaceType.TRIP to WorkplaceTripColor,
  )

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 20.dp, vertical = 10.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Text(
      text = "PRO Workplace • ${date.fullLabel()}",
      style = MaterialTheme.typography.titleLarge,
      color = ProWorkplaceColor,
    )
    options.forEach { (type, color) ->
      val selected = initial == type
      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .height(50.dp)
          .clip(RoundedCornerShape(12.dp))
          .clickable { onSelect(type) },
        shape = RoundedCornerShape(12.dp),
        color = if (selected) color else color.copy(alpha = 0.1f),
        border = BorderStroke(1.dp, if (selected) color else color.copy(alpha = 0.35f)),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 16.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        ) {
          Text(
            text = type.label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
          )
          if (selected) {
            Text(
              text = "Selected",
              style = MaterialTheme.typography.labelMedium,
              color = Color.White,
            )
          }
        }
      }
    }
    Row(
      modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 18.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      OutlinedButton(
        onClick = { onSelect(WorkplaceType.NONE) },
        modifier = Modifier.weight(1f).height(48.dp),
      ) {
        Text("Clear Tag")
      }
      OutlinedButton(
        onClick = onDismiss,
        modifier = Modifier.weight(1f).height(48.dp),
      ) {
        Text("Close")
      }
    }
  }
}

@Composable
private fun NoteEditorContent(
  date: AppDate,
  initial: String,
  onDismiss: () -> Unit,
  onSave: (String) -> Unit,
) {
  var text by remember { mutableStateOf(initial) }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 20.dp, vertical = 10.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Text(
      text = "PRO Notes • ${date.fullLabel()}",
      style = MaterialTheme.typography.titleLarge,
      color = ProNotesColor,
    )
    OutlinedTextField(
      value = text,
      onValueChange = { text = it.take(1000) },
      label = { Text("Daily note, shift log, or reminder") },
      minLines = 4,
      maxLines = 8,
      supportingText = { Text("${text.length}/1000") },
      modifier = Modifier.fillMaxWidth().testTag("daily_note_input"),
    )
    Row(
      modifier = Modifier.fillMaxWidth().padding(bottom = 18.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      OutlinedButton(onClick = { onSave("") }, modifier = Modifier.weight(1f).height(48.dp)) {
        Text("Clear")
      }
      Button(
        onClick = { onSave(text) },
        modifier = Modifier.weight(1f).height(48.dp).testTag("daily_note_save_button"),
      ) {
        Text("Save Note")
      }
    }
  }
}

@Composable
private fun DayDetailsContent(
  date: AppDate,
  record: AttendanceRecord?,
  onSwitchKind: (EditorKind) -> Unit,
  onClearDay: () -> Unit,
  onDismiss: () -> Unit,
) {
  var confirmClear by remember { mutableStateOf(false) }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 20.dp, vertical = 10.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Text(text = date.fullLabel(), style = MaterialTheme.typography.titleLarge)

    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(14.dp),
      color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
    ) {
      Column(
        modifier = Modifier.padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        val leaveText = if (record != null && record.parsedLeaveType != LeaveType.NONE) {
          "${record.parsedLeaveType.label} (${record.parsedLeaveDuration.label})"
        } else "None"
        val holText = record?.parsedHolidayDuration?.let { "Holiday (${it.label})" } ?: "No"
        DetailRow("Leave", leaveText)
        DetailRow("Holiday", holText)
        DetailRow("Overtime", SummaryCalculator.formatHours(record?.overtimeHours ?: 0.0))
        DetailRow("Tardy", "${record?.tardyMinutes ?: 0} min")
        DetailRow("Workplace", record?.parsedWorkplace?.label ?: "None")
        DetailRow("Note", record?.note?.ifBlank { "—" } ?: "—")
      }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedButton(onClick = { onSwitchKind(EditorKind.OVERTIME) }, modifier = Modifier.weight(1f).height(48.dp)) {
        Text("Overtime", maxLines = 1)
      }
      OutlinedButton(onClick = { onSwitchKind(EditorKind.TARDY) }, modifier = Modifier.weight(1f).height(48.dp)) {
        Text("Tardy", maxLines = 1)
      }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedButton(onClick = { onSwitchKind(EditorKind.WORKPLACE) }, modifier = Modifier.weight(1f).height(48.dp)) {
        Text("Workplace", maxLines = 1)
      }
      OutlinedButton(onClick = { onSwitchKind(EditorKind.NOTES) }, modifier = Modifier.weight(1f).height(48.dp)) {
        Text("Notes", maxLines = 1)
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 18.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      if (record != null && record.hasAnyData()) {
        OutlinedButton(
          onClick = { confirmClear = true },
          modifier = Modifier.weight(1f).height(48.dp),
        ) {
          Text("Clear Day", color = ExpenseColor)
        }
      }
      Button(onClick = onDismiss, modifier = Modifier.weight(1f).height(48.dp)) {
        Text("Done")
      }
    }
  }

  if (confirmClear) {
    AlertDialog(
      onDismissRequest = { confirmClear = false },
      title = { Text("Clear ${date.shortLabel()}?") },
      text = { Text("This will remove leave, holiday, overtime, tardy, workplace, and notes for this day.") },
      confirmButton = {
        TextButton(
          onClick = {
            confirmClear = false
            onClearDay()
          },
        ) {
          Text("Clear", color = ExpenseColor)
        }
      },
      dismissButton = {
        TextButton(onClick = { confirmClear = false }) { Text("Cancel") }
      },
    )
  }
}

@Composable
private fun DetailRow(label: String, value: String) {
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
    Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.height(0.dp))
    Text(
      value,
      style = MaterialTheme.typography.bodySmall,
      fontWeight = FontWeight.SemiBold,
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}
