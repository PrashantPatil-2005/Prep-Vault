package com.prashant.prepvault.ui.settings

import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.prashant.prepvault.notify.NotificationHelper
import com.prashant.prepvault.ui.components.BackButton
import com.prashant.prepvault.ui.components.ConfirmDialog
import com.prashant.prepvault.ui.components.SectionLabel
import com.prashant.prepvault.ui.components.appViewModel
import com.prashant.prepvault.ui.components.formatTime
import java.time.LocalDate

private enum class TimeTarget { DAILY, DSA }

@Composable
private fun SettingRow(
    title: String,
    subtitle: String,
    trailing: String? = null,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    val base = Modifier.fillMaxWidth()
    Row(
        (if (onClick != null) base.clickable(enabled = enabled, onClick = onClick) else base)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (trailing != null) {
            Text(trailing, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit, onDebug: () -> Unit) {
    val viewModel = appViewModel { SettingsViewModel(it.container) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    var editing by remember { mutableStateOf<TimeTarget?>(null) }
    var confirmImport by remember { mutableStateOf<android.net.Uri?>(null) }
    var versionTaps by remember { mutableIntStateOf(0) }
    val notificationsOn = NotificationHelper.canPost(context)

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri?.let(viewModel::export)
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        confirmImport = uri
    }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            viewModel.messageShown()
        }
    }

    val version = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "?"
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Settings") }, navigationIcon = { BackButton(onBack) }) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(Modifier.padding(padding).verticalScroll(rememberScrollState())) {
            if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())

            SectionLabel("Notifications", Modifier.padding(start = 16.dp, top = 16.dp))
            if (!notificationsOn) {
                SettingRow("Notifications are off", "Tap to allow them in system settings") {
                    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    } else {
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:${context.packageName}"))
                    }
                    context.startActivity(intent)
                }
            }
            SettingRow(
                "Daily one-liner", "A topic to remember, every morning",
                trailing = formatTime(state.dailyHour, state.dailyMinute),
            ) { editing = TimeTarget.DAILY }
            SettingRow(
                "DSA reminder", "Only when problems are due",
                trailing = formatTime(state.dsaHour, state.dsaMinute),
            ) { editing = TimeTarget.DSA }
            SettingRow("Interview alerts", "3 days before at 7 PM, the day before at 8 PM, and 2 hours before")

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            SectionLabel("Backup", Modifier.padding(start = 16.dp, top = 8.dp))
            SettingRow("Export to JSON", "Save everything to a file you choose (e.g. Drive or Downloads)", enabled = !state.busy) {
                exportLauncher.launch("prepvault-backup-${LocalDate.now()}.json")
            }
            SettingRow("Import from JSON", "Replaces all current data with the backup", enabled = !state.busy) {
                importLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream"))
            }

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            // Tap the version 5 times: hidden notification debug screen.
            SettingRow("Version", version) {
                versionTaps++
                if (versionTaps >= 5) {
                    versionTaps = 0
                    onDebug()
                }
            }
        }
    }

    editing?.let { target ->
        val (h, m) = if (target == TimeTarget.DAILY) state.dailyHour to state.dailyMinute else state.dsaHour to state.dsaMinute
        val picker = rememberTimePickerState(h, m, android.text.format.DateFormat.is24HourFormat(context))
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(if (target == TimeTarget.DAILY) "Daily one-liner time" else "DSA reminder time") },
            text = { TimePicker(state = picker) },
            confirmButton = {
                TextButton(onClick = {
                    if (target == TimeTarget.DAILY) viewModel.setDailyTime(picker.hour, picker.minute)
                    else viewModel.setDsaTime(picker.hour, picker.minute)
                    editing = null
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Cancel") } },
        )
    }

    confirmImport?.let { uri ->
        ConfirmDialog(
            title = "Replace all data?",
            text = "Everything currently in PrepVault will be replaced by the backup. Export first if you want to keep it.",
            confirmLabel = "Import",
            onConfirm = { viewModel.import(uri) },
            onDismiss = { confirmImport = null },
        )
    }
}
