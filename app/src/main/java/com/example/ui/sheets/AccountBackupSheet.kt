package com.example.ui.sheets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppConfig
import com.example.ui.theme.ExpenseColor
import com.example.ui.theme.OvertimeColor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountBackupSheet(
  guest: Boolean,
  userEmail: String?,
  userName: String?,
  isSyncing: Boolean,
  lastSyncedMillis: Long?,
  totalRecordsCount: Int,
  currentCurrencyCode: String,
  adPreviewEnabled: Boolean,
  onSyncNow: () -> Unit,
  onExportJson: () -> Unit,
  onImportJson: () -> Unit,
  onSelectCurrency: (String, String) -> Unit,
  onToggleAdPreview: () -> Unit,
  onSignOut: () -> Unit,
  onDismiss: () -> Unit,
) {
  var confirmSignOut by remember { mutableStateOf(false) }

  val lastSyncLabel = remember(lastSyncedMillis) {
    if (lastSyncedMillis == null) "Live auto-sync active"
    else {
      val sdf = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
      "Last verified: ${sdf.format(Date(lastSyncedMillis))}"
    }
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Text(if(guest) "Device settings & backup" else "Google Account & Backup", style = MaterialTheme.typography.headlineSmall)

      // Profile & Cloud Sync Status Card
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
              modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Filled.AccountCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp),
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = if(guest) "Saved on this phone" else userName?.takeIf { it.isNotBlank() } ?: "Google Account",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = if(guest) "Sign in opens separate Google account data." else userEmail ?: "Connected",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(Icons.Filled.CloudDone, contentDescription = null, tint = OvertimeColor, modifier = Modifier.size(16.dp))
            Text(
              text = if (guest) "Local data • $totalRecordsCount records" else "$lastSyncLabel • $totalRecordsCount records",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          if (!guest) Button(
            onClick = onSyncNow,
            enabled = !isSyncing,
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sync_now_button"),
          ) {
            if (isSyncing) {
              CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
              Spacer(Modifier.width(8.dp))
              Text("Verifying Cloud Backup…")
            } else {
              Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(8.dp))
              Text("Verify & Sync Cloud Backup")
            }
          }
        }
      }

      // Local JSON Backup & Restore
      Text("Local JSON Backup (Offline Safe)", style = MaterialTheme.typography.titleSmall)
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
          onClick = onExportJson,
          modifier = Modifier.weight(1f).height(48.dp).testTag("export_json_button"),
        ) {
          Icon(Icons.Filled.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Export JSON", maxLines = 1)
        }
        OutlinedButton(
          onClick = onImportJson,
          modifier = Modifier.weight(1f).height(48.dp).testTag("import_json_button"),
        ) {
          Icon(Icons.Filled.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Restore JSON", maxLines = 1)
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      // Currency Selector
      Text("Default Currency", style = MaterialTheme.typography.titleSmall)
      Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        AppConfig.SUPPORTED_CURRENCIES.forEach { option ->
          FilterChip(
            selected = currentCurrencyCode == option.code,
            onClick = { onSelectCurrency(option.code, option.symbol) },
            label = { Text("${option.code} ${option.symbol}", maxLines = 1) },
          )
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      // Optional Future Ad Slot Preview toggle
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text("Preview Future Ad Banner Slot", style = MaterialTheme.typography.titleSmall)
          Text(
            "Disabled by default. Shows reserved bottom banner zone without overlapping UI.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Spacer(Modifier.width(12.dp))
        Switch(
          checked = adPreviewEnabled,
          onCheckedChange = { onToggleAdPreview() },
        )
      }

      if (!guest) OutlinedButton(
        onClick = { confirmSignOut = true },
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .padding(bottom = 0.dp)
          .testTag("sign_out_button"),
      ) {
        Icon(Icons.Filled.Logout, contentDescription = null, tint = ExpenseColor, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("Sign Out", color = ExpenseColor)
      }

      Spacer(Modifier.height(12.dp))
    }
  }

  if (confirmSignOut) {
    AlertDialog(
      onDismissRequest = { confirmSignOut = false },
      title = { Text("Sign out of WorkLedger?") },
      text = { Text("This will switch to local data. Sign in again to see your account entries and tasks.") },
      confirmButton = {
        TextButton(
          onClick = {
            confirmSignOut = false
            onSignOut()
          },
        ) {
          Text("Sign Out", color = ExpenseColor)
        }
      },
      dismissButton = {
        TextButton(onClick = { confirmSignOut = false }) { Text("Cancel") }
      },
    )
  }
}
