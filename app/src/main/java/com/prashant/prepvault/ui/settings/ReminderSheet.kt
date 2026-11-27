package com.prashant.prepvault.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.prashant.prepvault.data.LinkType
import com.prashant.prepvault.data.Reminder
import com.prashant.prepvault.data.ReminderSchedule
import com.prashant.prepvault.data.RepeatType
import com.prashant.prepvault.ui.components.ConfirmDialog
import com.prashant.prepvault.ui.components.DatePickerOnlyDialog
import com.prashant.prepvault.ui.components.SectionLabel
import com.prashant.prepvault.ui.components.TimePickerOnlyDialog
import com.prashant.prepvault.ui.components.formatDate
import java.time.DayOfWeek

private fun repeatLabel(t: Int) = when (t) {
    RepeatType.ONCE -> "Once"
    RepeatType.WEEKDAYS -> "Weekdays"
    RepeatType.EVERY_N_DAYS -> "Every N days"
    else -> "Daily"
}

private fun linkLabel(t: Int) = when (t) {
    LinkType.SUBJECT -> "Subject"
    LinkType.TOPIC -> "Topic"
    LinkType.APPLICATION -> "Application"
    else -> "None"
}

/**
 * Add (reminder.id == 0) or edit a reminder. Built-ins: title, link and delete are locked
 * (their content is dynamic); time, repeat and enabled are editable. Opens fully expanded.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReminderSheet(
    reminder: Reminder,
    linkOptions: Map<Int, List<LinkOption>>,
    onSave: (Reminder) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    val builtIn = reminder.isBuiltIn
    var title by rememberSaveable { mutableStateOf(reminder.title) }
    var repeat by rememberSaveable { mutableIntStateOf(reminder.repeatType) }
    var mask by rememberSaveable { mutableIntStateOf(reminder.weekdaysMask) }
    var interval by rememberSaveable { mutableStateOf(reminder.intervalDays.toString()) }
    var startDate by rememberSaveable { mutableLongStateOf(reminder.startDate) }
    var minutes by rememberSaveable { mutableIntStateOf(reminder.timeMinutes) }
    var linkType by rememberSaveable { mutableIntStateOf(reminder.linkType) }
    var linkId by rememberSaveable { mutableLongStateOf(reminder.linkId) }
    var enabled by rememberSaveable { mutableStateOf(reminder.enabled) }
    var pickTime by rememberSaveable { mutableStateOf(false) }
    var pickDate by rememberSaveable { mutableStateOf(false) }
    var linkMenu by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    val n = interval.toIntOrNull() ?: 0
    val valid = title.isNotBlank() &&
        (repeat != RepeatType.WEEKDAYS || mask != 0) &&
        (repeat != RepeatType.EVERY_N_DAYS || n in 1..365) &&
        (linkType == LinkType.NONE || linkId != 0L)

    val sheetState = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.PartiallyExpanded))
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            Modifier.imePadding().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (reminder.id == 0L) "New reminder" else "Edit reminder",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                )
                Text("On", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(end = 8.dp))
                Switch(checked = enabled, onCheckedChange = { enabled = it })
            }

            if (builtIn) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    "Built-in reminder: its text is picked for you each time.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            SectionLabel("Repeat")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RepeatType.all.forEach { t ->
                    FilterChip(selected = repeat == t, onClick = { repeat = t }, label = { Text(repeatLabel(t)) })
                }
            }
            when (repeat) {
                RepeatType.WEEKDAYS -> FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DayOfWeek.entries.forEach { d ->
                        FilterChip(
                            selected = ReminderSchedule.isSet(mask, d),
                            onClick = { mask = mask xor ReminderSchedule.bit(d) },
                            label = { Text(shortDayName(d)) },
                        )
                    }
                }
                RepeatType.EVERY_N_DAYS -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = interval,
                        onValueChange = { v -> interval = v.filter(Char::isDigit).take(3) },
                        label = { Text("Every N days") },
                        singleLine = true,
                        isError = n !in 1..365,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedButton(onClick = { pickDate = true }) { Text("From ${formatDate(startDate)}") }
                }
                RepeatType.ONCE -> OutlinedButton(onClick = { pickDate = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("On ${formatDate(startDate)}")
                }
            }

            SectionLabel("Time")
            OutlinedButton(onClick = { pickTime = true }, modifier = Modifier.fillMaxWidth()) { Text(reminderTime(minutes)) }

            if (!builtIn) {
                SectionLabel("Open when tapped")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LinkType.all.forEach { t ->
                        FilterChip(
                            selected = linkType == t,
                            onClick = { if (linkType != t) { linkType = t; linkId = 0 } },
                            label = { Text(linkLabel(t)) },
                        )
                    }
                }
                if (linkType != LinkType.NONE) {
                    val options = linkOptions[linkType].orEmpty()
                    val chosen = options.firstOrNull { it.id == linkId }
                    Box {
                        OutlinedButton(onClick = { linkMenu = true }, enabled = options.isNotEmpty(), modifier = Modifier.fillMaxWidth()) {
                            Text(chosen?.label ?: if (options.isEmpty()) "Nothing to link yet" else "Choose ${linkLabel(linkType).lowercase()}")
                        }
                        DropdownMenu(expanded = linkMenu, onDismissRequest = { linkMenu = false }, modifier = Modifier.heightIn(max = 360.dp)) {
                            options.forEach { o ->
                                DropdownMenuItem(text = { Text(o.label) }, onClick = { linkId = o.id; linkMenu = false })
                            }
                        }
                    }
                } else {
                    Text(
                        "Tapping opens Home.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!builtIn && reminder.id != 0L) {
                    TextButton(onClick = { confirmDelete = true }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onDismiss) { Text("Cancel") }
                Button(
                    enabled = valid,
                    onClick = {
                        onSave(
                            reminder.copy(
                                title = title.trim(),
                                repeatType = repeat,
                                weekdaysMask = mask,
                                intervalDays = if (repeat == RepeatType.EVERY_N_DAYS) n else reminder.intervalDays.coerceAtLeast(1),
                                startDate = startDate,
                                timeMinutes = minutes,
                                linkType = if (builtIn) reminder.linkType else linkType,
                                linkId = when {
                                    builtIn -> reminder.linkId
                                    linkType == LinkType.NONE -> 0
                                    else -> linkId
                                },
                                enabled = enabled,
                            )
                        )
                        onDismiss()
                    },
                ) { Text("Save") }
            }
        }
    }

    if (pickTime) {
        TimePickerOnlyDialog(minutes, onDismiss = { pickTime = false }, onPicked = { minutes = it; pickTime = false })
    }
    if (pickDate) {
        DatePickerOnlyDialog(startDate, onDismiss = { pickDate = false }, onPicked = { startDate = it; pickDate = false })
    }
    if (confirmDelete) {
        ConfirmDialog(
            title = "Delete reminder?",
            text = "\"${reminder.title}\" will stop and be removed.",
            onConfirm = { onDelete(); onDismiss() },
            onDismiss = { confirmDelete = false },
        )
    }
}
