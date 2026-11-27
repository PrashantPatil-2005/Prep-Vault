package com.prashant.prepvault.ui.settings

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.prashant.prepvault.PrepVaultApp
import com.prashant.prepvault.notify.NotificationHelper
import com.prashant.prepvault.ui.components.BackButton
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/**
 * Hidden screen: queue each notification to fire 1 minute from now.
 * Reached by long-pressing the "Revise" header, or tapping the version in Settings 5 times.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebugNotificationsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as PrepVaultApp
    val reminders = app.container.reminders
    val scope = rememberCoroutineScope()
    var log by remember { mutableStateOf("") }
    val reminderList by app.container.repository.observeReminders().collectAsStateWithLifecycle(emptyList())

    fun queued(name: String) {
        val at = LocalTime.now().plusMinutes(1).format(DateTimeFormatter.ofPattern("h:mm:ss a"))
        log = "$name queued, fires around $at.\n$log"
        Toast.makeText(context, "$name in ~1 min. You can lock the phone.", Toast.LENGTH_SHORT).show()
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Debug notifications") }, navigationIcon = { BackButton(onBack) }) },
    ) { padding ->
        Column(
            Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!NotificationHelper.canPost(context)) {
                Text(
                    "Notifications are blocked for PrepVault. Allow them in system settings first.",
                    color = MaterialTheme.colorScheme.error,
                )
            }
            Text(
                "Each button fires its notification once, 1 minute from now. Real schedules are not changed.",
                style = MaterialTheme.typography.bodyMedium,
            )
            // One button per reminder (built-in and custom), from the live table.
            reminderList.forEach { r ->
                FilledTonalButton(onClick = { reminders.debugReminder(r.id); queued(r.title) }, Modifier.fillMaxWidth()) {
                    Text("${r.title} in 1 min")
                }
            }
            FilledTonalButton(
                onClick = {
                    scope.launch {
                        val round = app.container.repository.closestScheduledRound()
                        if (round == null) {
                            Toast.makeText(context, "Schedule a round first", Toast.LENGTH_SHORT).show()
                        } else {
                            reminders.debugRound(round.roundId)
                            queued("Round alert (${round.company} · ${round.name})")
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Round alert in 1 min") }
            if (log.isNotEmpty()) {
                Text(log, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
