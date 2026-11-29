package com.prashant.prepvault.ui.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.prashant.prepvault.backup.AutoBackupFiles
import com.prashant.prepvault.data.ContentPack
import com.prashant.prepvault.data.Reminder
import com.prashant.prepvault.data.ReminderSchedule
import com.prashant.prepvault.notify.NotificationHelper
import com.prashant.prepvault.ui.components.ConfirmDialog
import com.prashant.prepvault.ui.components.BackButton
import com.prashant.prepvault.ui.components.SectionLabel
import com.prashant.prepvault.ui.components.appViewModel
import com.prashant.prepvault.ui.components.formatDateTime
import java.time.LocalDate

/** System folder picker limited to on-device storage, so auto backup stays offline. */
private object LocalFolderContract : ActivityResultContracts.OpenDocumentTree() {
    override fun createIntent(context: Context, input: Uri?): Intent =
        super.createIntent(context, input).putExtra(Intent.EXTRA_LOCAL_ONLY, true)
}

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

@Composable
private fun ReminderRow(reminder: Reminder, onClick: () -> Unit, onToggle: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(reminder.title, style = MaterialTheme.typography.bodyLarge)
            Text(reminderSummary(reminder), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(reminderNext(reminder), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        }
        Switch(checked = reminder.enabled, onCheckedChange = onToggle)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit, onDebug: () -> Unit, onProfile: () -> Unit) {
    val viewModel = appViewModel { SettingsViewModel(it.container) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val reminders by viewModel.reminderList.collectAsStateWithLifecycle()
    val linkOptions by viewModel.linkOptions.collectAsStateWithLifecycle()
    val autoBackup by viewModel.autoBackup.collectAsStateWithLifecycle()
    var enableAfterPick by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    var editing by remember { mutableStateOf<Reminder?>(null) }
    var confirmImport by remember { mutableStateOf<android.net.Uri?>(null) }
    var versionTaps by remember { mutableIntStateOf(0) }
    val pendingContent by viewModel.pendingContent.collectAsStateWithLifecycle()
    val contentLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(viewModel::previewContentFile)
    }
    val notificationsOn = NotificationHelper.canPost(context)

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri?.let(viewModel::export)
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        confirmImport = uri
    }

    val folderLauncher = rememberLauncherForActivityResult(LocalFolderContract) { uri ->
        if (uri != null) viewModel.setBackupFolder(uri, enableAfterPick)
        enableAfterPick = false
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

            SettingRow("Profile", "Your name, target role and goal date", onClick = onProfile)

            Row(Modifier.padding(start = 16.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                SectionLabel("Reminders", Modifier.weight(1f))
                IconButton(onClick = {
                    editing = Reminder(title = "", startDate = ReminderSchedule.startOfDay(System.currentTimeMillis()))
                }) { Icon(Icons.Filled.Add, contentDescription = "Add reminder") }
            }
            reminders.forEach { r ->
                ReminderRow(r, onClick = { editing = r }, onToggle = { on -> viewModel.setEnabled(r, on) })
            }
            Text(
                "Reminders can arrive a few minutes late; Android batches background work to save battery.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
            SettingRow("Interview alerts", "3 days before at 7 PM, the day before at 8 PM, and 2 hours before each scheduled round")

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            SectionLabel("Study content", Modifier.padding(start = 16.dp, top = 8.dp))
            SettingRow(
                "Add starter content",
                "Core CS topics and 75 classic DSA problems. Only adds what is missing.",
                enabled = !state.busy,
            ) { viewModel.previewStarterContent() }
            SettingRow("Import content file", "Add your own topics from a text file", enabled = !state.busy) {
                contentLauncher.launch(arrayOf("text/*", "application/octet-stream"))
            }

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            SectionLabel("Backup", Modifier.padding(start = 16.dp, top = 8.dp))
            SettingRow("Export to JSON", "Save everything to a file you choose (e.g. Drive or Downloads)", enabled = !state.busy) {
                exportLauncher.launch("prepvault-backup-${LocalDate.now()}.json")
            }
            SettingRow("Import from JSON", "Replaces all current data with the backup", enabled = !state.busy) {
                importLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream"))
            }

            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Auto backup", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        "Once a day; keeps the newest ${AutoBackupFiles.KEEP} files",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = autoBackup.enabled,
                    onCheckedChange = { on ->
                        if (on && autoBackup.folderUri == null) {
                            enableAfterPick = true
                            folderLauncher.launch(null)
                        } else {
                            viewModel.setAutoBackup(on)
                        }
                    },
                )
            }
            SettingRow("Choose folder", autoBackup.folderUri?.let(viewModel::folderLabel) ?: "Not chosen") {
                folderLauncher.launch(null)
            }
            SettingRow("Last backup", autoBackup.status.lastSuccessAt?.let(::formatDateTime) ?: "Never")
            autoBackup.status.lastError?.let { error ->
                Text(
                    "Last attempt failed: $error",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
            SettingRow(
                "Back up now",
                if (autoBackup.folderUri == null) "Choose a folder first" else "Save a backup to the chosen folder",
                enabled = !state.busy && autoBackup.folderUri != null,
            ) { viewModel.backUpNow() }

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

    editing?.let { r ->
        ReminderSheet(
            reminder = r,
            linkOptions = linkOptions,
            onSave = viewModel::saveReminder,
            onDelete = { viewModel.deleteReminder(r) },
            onDismiss = { editing = null },
        )
    }

    pendingContent?.let { pending ->
        val plan = pending.plan
        val lines = listOfNotNull(
            "${plan.topics.size} topics and ${plan.problems.size} problems.",
            plan.newSubjects.takeIf { it.isNotEmpty() }?.let { "New subjects: ${it.joinToString()}." },
            plan.duplicates.takeIf { it > 0 }?.let { "$it already there, skipped." },
            plan.invalid.takeIf { it > 0 }?.let { "$it lines couldn't be read." },
            plan.topics.takeIf { it.isNotEmpty() }
                ?.let { "About ${ContentPack.NEW_PER_DAY} new topics come due each day." },
            plan.problems.takeIf { it.isNotEmpty() }
                ?.let { "Problems wait in the DSA list until you mark them solved." },
        )
        ConfirmDialog(
            title = "Add study content?",
            text = lines.joinToString("\n"),
            confirmLabel = "Add",
            onConfirm = { viewModel.addContent(pending) },
            onDismiss = viewModel::dismissContent,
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
