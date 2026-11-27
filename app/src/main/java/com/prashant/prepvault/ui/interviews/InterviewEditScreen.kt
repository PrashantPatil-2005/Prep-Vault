package com.prashant.prepvault.ui.interviews

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.prashant.prepvault.data.InterviewRound
import com.prashant.prepvault.data.InterviewStatus
import com.prashant.prepvault.ui.components.BackButton
import com.prashant.prepvault.ui.components.SectionLabel
import com.prashant.prepvault.ui.components.appViewModel
import com.prashant.prepvault.ui.components.interviewStatusLabel
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun InterviewEditScreen(interviewId: Long, onDone: () -> Unit) {
    val viewModel = appViewModel("interview-edit-$interviewId") { InterviewEditViewModel(it.container, interviewId) }
    val form by viewModel.form.collectAsStateWithLifecycle()
    var showDate by remember { mutableStateOf(false) }
    var showTime by remember { mutableStateOf(false) }
    val is24h = android.text.format.DateFormat.is24HourFormat(LocalContext.current)

    LaunchedEffect(form.saved) { if (form.saved) onDone() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (form.isNew) "New interview" else "Edit interview") },
                navigationIcon = { BackButton(onDone) },
                actions = { TextButton(onClick = viewModel::save, enabled = form.canSave) { Text("Save") } },
            )
        },
    ) { padding ->
        if (form.loading) return@Scaffold
        Column(
            Modifier.padding(padding).imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = form.company,
                onValueChange = { v -> viewModel.update { it.copy(company = v) } },
                label = { Text("Company *") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = form.role,
                onValueChange = { v -> viewModel.update { it.copy(role = v) } },
                label = { Text("Role") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier.fillMaxWidth(),
            )

            SectionLabel("Date and time")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { showDate = true }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.CalendarMonth, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(form.date.format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy")))
                }
                OutlinedButton(onClick = { showTime = true }) {
                    Icon(Icons.Filled.Schedule, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(form.time.format(DateTimeFormatter.ofPattern(if (is24h) "HH:mm" else "h:mm a")))
                }
            }

            SectionLabel("Round")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                InterviewRound.all.forEach { r ->
                    FilterChip(
                        selected = form.round == r,
                        onClick = { viewModel.update { it.copy(round = r) } },
                        label = { Text(r) },
                    )
                }
            }

            SectionLabel("Status")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    InterviewStatus.UPCOMING, InterviewStatus.DONE, InterviewStatus.SELECTED, InterviewStatus.REJECTED,
                ).forEach { s ->
                    FilterChip(
                        selected = form.status == s,
                        onClick = { viewModel.update { it.copy(status = s) } },
                        label = { Text(interviewStatusLabel(s)) },
                    )
                }
            }

            SectionLabel("Focus subjects")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                form.subjects.forEach { subject ->
                    FilterChip(
                        selected = subject.id in form.focus,
                        onClick = { viewModel.toggleFocus(subject.id) },
                        label = { Text(subject.name) },
                    )
                }
            }

            OutlinedTextField(
                value = form.jdLink,
                onValueChange = { v -> viewModel.update { it.copy(jdLink = v) } },
                label = { Text("JD link") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = form.notes,
                onValueChange = { v -> viewModel.update { it.copy(notes = v) } },
                label = { Text("Notes") },
                minLines = 4,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    if (showDate) {
        // DatePicker works in UTC millis at midnight.
        val state = rememberDatePickerState(
            initialSelectedDateMillis = form.date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { showDate = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { millis ->
                        val date = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        viewModel.update { it.copy(date = date) }
                    }
                    showDate = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showDate = false }) { Text("Cancel") } },
        ) {
            DatePicker(state = state)
        }
    }

    if (showTime) {
        val state = rememberTimePickerState(form.time.hour, form.time.minute, is24h)
        AlertDialog(
            onDismissRequest = { showTime = false },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.update { it.copy(time = LocalTime.of(state.hour, state.minute)) }
                    showTime = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showTime = false }) { Text("Cancel") } },
            text = { TimePicker(state = state) },
        )
    }
}
