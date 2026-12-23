package com.example.ui.components

import androidx.compose.material.icons.filled.CheckCircle

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CalendarViewMonth
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.ViewDay
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CalendarViewMonth
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppConfig
import com.example.data.AppDate
import com.example.data.AppTab
import com.example.ui.theme.OvertimeColor

@Composable
fun WorkLedgerTopBar(
  title: String,
  subtitle: String? = null,
  onPrev: (() -> Unit)? = null,
  onNext: (() -> Unit)? = null,
  isSignedIn: Boolean,
  onLogin: () -> Unit,
  loginBusy: Boolean,
  isSyncing: Boolean,
  adPreviewEnabled: Boolean,
  onOpenReport: () -> Unit,
  onOpenAccount: () -> Unit,
  onJumpToday: () -> Unit,
  onExportJson: () -> Unit,
  onImportJson: () -> Unit,
  onToggleAdPreview: () -> Unit,
) {
  var menuExpanded by remember { mutableStateOf(false) }

  Surface(
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 1.dp,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.statusBarsPadding()) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .height(58.dp)
          .padding(start = 8.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (onPrev != null) {
          IconButton(
            onClick = onPrev,
            modifier = Modifier.testTag("header_prev_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.ChevronLeft,
              contentDescription = "Previous",
              tint = MaterialTheme.colorScheme.onSurface,
            )
          }
        } else {
          Spacer(Modifier.width(8.dp))
        }

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (!subtitle.isNullOrBlank()) {
            Text(
              text = subtitle,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        if (onNext != null) {
          IconButton(
            onClick = onNext,
            modifier = Modifier.testTag("header_next_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.ChevronRight,
              contentDescription = "Next",
              tint = MaterialTheme.colorScheme.onSurface,
            )
          }
        }

        IconButton(
          onClick = onOpenReport,
          modifier = Modifier.testTag("open_report_button"),
        ) {
          Icon(
            imageVector = Icons.Outlined.Assessment,
            contentDescription = "Open Report & Summary",
            tint = MaterialTheme.colorScheme.primary,
          )
        }

        if (isSignedIn) IconButton(
          onClick = onOpenAccount,
          modifier = Modifier.testTag("open_account_button"),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Filled.AccountCircle,
              contentDescription = "Google Account & Cloud Backup",
              tint = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.size(26.dp),
            )
            if (isSignedIn) {
              Box(
                modifier = Modifier
                  .align(Alignment.BottomEnd)
                  .size(9.dp)
                  .clip(CircleShape)
                  .background(if (isSyncing) Color(0xFFD9A11E) else OvertimeColor),
              )
            }
          }
        }

        Box {
          IconButton(
            onClick = { menuExpanded = true },
            modifier = Modifier.testTag("more_menu_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.MoreVert,
              contentDescription = "More options",
              tint = MaterialTheme.colorScheme.onSurface,
            )
          }
          DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
          ) {
            if (!isSignedIn) DropdownMenuItem(
              text = { Text("Device settings & backup") },
              onClick = { menuExpanded=false; onOpenAccount() },
            )
            DropdownMenuItem(
              text = { Text("Jump to Today") },
              leadingIcon = { Icon(Icons.Filled.Today, contentDescription = null) },
              onClick = {
                menuExpanded = false
                onJumpToday()
              },
            )
            DropdownMenuItem(
              text = { Text("Export Backup (JSON)") },
              leadingIcon = { Icon(Icons.Filled.FileUpload, contentDescription = null) },
              onClick = {
                menuExpanded = false
                onExportJson()
              },
            )
            DropdownMenuItem(
              text = { Text("Restore Backup (JSON)") },
              leadingIcon = { Icon(Icons.Filled.FileDownload, contentDescription = null) },
              onClick = {
                menuExpanded = false
                onImportJson()
              },
            )
            DropdownMenuItem(
              text = {
                Text(if (adPreviewEnabled) "Hide Ad Slot Preview" else "Preview Future Ad Slot")
              },
              leadingIcon = { Icon(Icons.Filled.ViewDay, contentDescription = null) },
              onClick = {
                menuExpanded = false
                onToggleAdPreview()
              },
            )
            DropdownMenuItem(
              text = { Text("Report & Custom Range") },
              leadingIcon = { Icon(Icons.Filled.Assessment, contentDescription = null) },
              onClick = {
                menuExpanded = false
                onOpenReport()
              },
            )
          }
        }
        if (!isSignedIn) androidx.compose.material3.TextButton(
          onClick = onLogin, enabled = !loginBusy,
          contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal=6.dp),
          modifier = Modifier.testTag("google_sign_in_button")
        ) { Text(if (loginBusy) "…" else "Sign in", maxLines=1) }
      }
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
  }
}

@Composable
fun WorkLedgerBottomBar(
  activeTab: AppTab,
  onSelectTab: (AppTab) -> Unit,
) {
  NavigationBar(
    containerColor = MaterialTheme.colorScheme.surface,
    tonalElevation = 2.dp,
    windowInsets = WindowInsets.navigationBars,
  ) {
    AppTab.entries.forEach { tab ->
      val selected = tab == activeTab
      val icon = when (tab) {
        AppTab.YEAR -> if (selected) Icons.Filled.CalendarViewMonth else Icons.Outlined.CalendarViewMonth
        AppTab.MONTH -> if (selected) Icons.Filled.CalendarMonth else Icons.Outlined.CalendarMonth
        AppTab.FINANCE -> if (selected) Icons.Filled.Savings else Icons.Outlined.Savings
        AppTab.ANALYTICS -> if (selected) Icons.Filled.Insights else Icons.Outlined.Insights
          AppTab.TASKS -> Icons.Filled.CheckCircle
      }
      NavigationBarItem(
        selected = selected,
        onClick = { onSelectTab(tab) },
        modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
        icon = { Icon(icon, contentDescription = tab.label) },
        label = {
          Text(
            text = tab.label,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
          )
        },
        colors = NavigationBarItemDefaults.colors(
          selectedIconColor = MaterialTheme.colorScheme.primary,
          selectedTextColor = MaterialTheme.colorScheme.primary,
          indicatorColor = MaterialTheme.colorScheme.primaryContainer,
          unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
          unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
      )
    }
  }
}

/**
 * Isolated, collapsible, disabled-by-default AdMob banner reservation slot.
 * Never overlaps buttons, bottom navigation, or scrollable content.
 */
@Composable
fun AdBannerSlot(enabled: Boolean) {
  AnimatedVisibility(visible = enabled) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 4.dp),
      shape = RoundedCornerShape(10.dp),
      color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .height(50.dp)
          .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
      ) {
        Text(
          text = "RESERVED AD SLOT • ${AppConfig.ADMOB_BANNER_UNIT_ID}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
fun EmptyStateCard(
  icon: ImageVector,
  title: String,
  message: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
  ) {
    Column(
      modifier = Modifier.padding(20.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(30.dp),
      )
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
      )
      Text(
        text = message,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppDatePickerDialog(
  initialDate: AppDate,
  onDismiss: () -> Unit,
  onConfirm: (AppDate) -> Unit,
) {
  val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialDate.toEpochMillis())
  DatePickerDialog(
    onDismissRequest = onDismiss,
    confirmButton = {
      TextButton(
        onClick = {
          val millis = pickerState.selectedDateMillis
          if (millis != null) {
            onConfirm(AppDate.fromEpochMillis(millis))
          } else {
            onDismiss()
          }
        },
      ) {
        Text("Select")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel")
      }
    },
  ) {
    DatePicker(state = pickerState)
  }
}
