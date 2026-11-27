package com.prashant.prepvault.ui.interviews

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.prashant.prepvault.AppContainer
import com.prashant.prepvault.data.ApplicationStatus
import com.prashant.prepvault.data.Round
import com.prashant.prepvault.data.RoundFlow
import com.prashant.prepvault.data.RoundStatus
import com.prashant.prepvault.ui.components.DateTimePickerDialog
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** A recorded result that can still be undone. [before] is the exact snapshot to restore. */
data class ResultEvent(
    val token: Long,
    val message: String,
    val before: RoundFlow.State,
    /** Round to offer scheduling for after the Undo window, if any. */
    val next: Round?,
)

/**
 * Cleared / Not cleared with Undo. Writes run on the app scope so they finish even if the
 * screen closes. Used by the Interviews list and the application detail screen.
 */
class RoundResultHandler(private val container: AppContainer) {
    private val repository = container.repository
    private val reminders = container.reminders
    private val scope = container.appScope

    private val _event = MutableStateFlow<ResultEvent?>(null)
    val event: StateFlow<ResultEvent?> = _event.asStateFlow()

    private val _askSchedule = MutableStateFlow<Round?>(null)
    val askSchedule: StateFlow<Round?> = _askSchedule.asStateFlow()

    fun record(roundId: Long, cleared: Boolean) {
        scope.launch {
            val (before, after) = repository.setRoundStatus(
                roundId, if (cleared) RoundStatus.CLEARED else RoundStatus.NOT_CLEARED,
            ) ?: return@launch
            reminders.syncApplication(after)
            val round = before.rounds.first { it.id == roundId }
            val next = if (cleared && after.application.status == ApplicationStatus.IN_PROGRESS) {
                RoundFlow.currentRound(after.rounds)?.takeIf { it.status == RoundStatus.NOT_SCHEDULED }
            } else {
                null
            }
            val outcome = when {
                !cleared -> "${round.name} not cleared · application rejected"
                after.application.status == ApplicationStatus.OFFER -> "${round.name} cleared · offer!"
                else -> "${round.name} cleared"
            }
            _event.value = ResultEvent(System.nanoTime(), outcome, before, next)
        }
    }

    /** Restores the snapshot exactly and re-syncs alerts. The schedule prompt is skipped. */
    fun undo(event: ResultEvent) {
        _event.value = null
        scope.launch {
            repository.saveState(event.before)
            reminders.syncApplication(event.before)
        }
    }

    /** Undo window closed without Undo: offer to schedule the next round. */
    fun windowClosed(event: ResultEvent) {
        if (_event.value?.token == event.token) _event.value = null
        _askSchedule.value = event.next
    }

    fun schedule(round: Round, dateTime: Long) {
        _askSchedule.value = null
        scope.launch {
            repository.scheduleRound(round.id, dateTime)
            repository.state(round.applicationId)?.let(reminders::syncApplication)
        }
    }

    fun later() {
        _askSchedule.value = null
    }

    companion object {
        const val UNDO_WINDOW_MS = 5_000L
    }
}

/** Snackbar with Undo for ~5 s, then the "Schedule <next round>?" prompt. */
@Composable
fun RoundResultEffects(handler: RoundResultHandler, snackbar: SnackbarHostState) {
    val event by handler.event.collectAsStateWithLifecycle()
    val ask by handler.askSchedule.collectAsStateWithLifecycle()
    var picking by remember { mutableStateOf<Round?>(null) }

    LaunchedEffect(event?.token) {
        val e = event ?: return@LaunchedEffect
        snackbar.currentSnackbarData?.dismiss()
        // Indefinite + timeout gives a ~5 s window (Short is 4 s, Long is 10 s).
        val result = withTimeoutOrNull(RoundResultHandler.UNDO_WINDOW_MS) {
            snackbar.showSnackbar(e.message, actionLabel = "Undo", duration = SnackbarDuration.Indefinite)
        }
        if (result == null) snackbar.currentSnackbarData?.dismiss()
        if (result == SnackbarResult.ActionPerformed) handler.undo(e) else handler.windowClosed(e)
    }

    ask?.let { round ->
        AlertDialog(
            onDismissRequest = handler::later,
            title = { Text("Schedule ${round.name}?") },
            text = { Text("Pick the date and time now, or do it later from the application.") },
            confirmButton = { TextButton(onClick = { picking = round; handler.later() }) { Text("Pick date & time") } },
            dismissButton = { TextButton(onClick = handler::later) { Text("Later") } },
        )
    }

    picking?.let { round ->
        DateTimePickerDialog(
            initial = null,
            onDismiss = { picking = null },
            onPicked = { millis ->
                picking = null
                handler.schedule(round, millis)
            },
        )
    }
}

/** Small helper so both screens can tick "now" for Result pending and countdowns. */
@Composable
fun rememberNow(periodMs: Long = 30_000): Long {
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(periodMs) {
        while (true) {
            delay(periodMs)
            now = System.currentTimeMillis()
        }
    }
    return now
}
