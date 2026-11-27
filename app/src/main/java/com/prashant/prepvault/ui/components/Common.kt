package com.prashant.prepvault.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.prashant.prepvault.data.TopicStatus
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun BackButton(onBack: () -> Unit) {
    IconButton(onClick = onBack) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
    }
}

@Composable
fun EmptyState(text: String, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Text(
            text,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String = "Delete",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = { TextButton(onClick = { onDismiss(); onConfirm() }) { Text(confirmLabel) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
    }
}

fun statusLabel(status: Int): String = when (status) {
    TopicStatus.LEARNING -> "Learning"
    TopicStatus.DONE -> "Done"
    else -> "Not started"
}

private val dateFormat = DateTimeFormatter.ofPattern("EEE, d MMM yyyy")
private val dateTimeFormat = DateTimeFormatter.ofPattern("EEE, d MMM yyyy · h:mm a")
private val timeFormat = DateTimeFormatter.ofPattern("h:mm a")

fun formatDate(millis: Long): String =
    Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).format(dateFormat)

fun formatDateTime(millis: Long): String =
    Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).format(dateTimeFormat)

fun formatTime(hour: Int, minute: Int): String =
    java.time.LocalTime.of(hour, minute).format(timeFormat)

/** "in 2d 5h", "in 3h 20m", "in 12m", or "started 1h ago" once the time has passed. */
fun formatCountdown(target: Long, now: Long = System.currentTimeMillis()): String {
    val diff = target - now
    val totalMinutes = kotlin.math.abs(diff) / 60_000
    val days = totalMinutes / (60 * 24)
    val hours = (totalMinutes / 60) % 24
    val minutes = totalMinutes % 60
    val text = when {
        days > 0 -> "${days}d ${hours}h"
        hours > 0 -> "${hours}h ${minutes}m"
        else -> "${minutes}m"
    }
    return if (diff >= 0) "in $text" else "started $text ago"
}

fun interviewStatusLabel(status: Int): String = when (status) {
    com.prashant.prepvault.data.InterviewStatus.DONE -> "Done"
    com.prashant.prepvault.data.InterviewStatus.SELECTED -> "Selected"
    com.prashant.prepvault.data.InterviewStatus.REJECTED -> "Rejected"
    else -> "Upcoming"
}
