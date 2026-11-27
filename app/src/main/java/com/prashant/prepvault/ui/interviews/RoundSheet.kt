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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.prashant.prepvault.data.Round
import com.prashant.prepvault.data.RoundFlow
import com.prashant.prepvault.data.RoundNames
import com.prashant.prepvault.data.RoundStatus
import com.prashant.prepvault.ui.components.ConfirmDialog
import com.prashant.prepvault.ui.components.DateTimePickerDialog
import com.prashant.prepvault.ui.components.SectionLabel
import com.prashant.prepvault.ui.components.formatDateTime
import com.prashant.prepvault.ui.components.roundStatusLabel

/**
 * Add (round.id == 0) or edit a round: name with quick picks, status, date-time, notes,
 * move up/down and delete. Opens fully expanded.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RoundSheet(
    round: Round,
    isFirst: Boolean,
    isLast: Boolean,
    onSave: (Round) -> Unit,
    onMove: (Int) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    val isNew = round.id == 0L
    var name by rememberSaveable { mutableStateOf(round.name) }
    var custom by rememberSaveable { mutableStateOf(round.name.isNotEmpty() && round.name !in RoundNames.QUICK_PICKS) }
    var status by rememberSaveable { mutableIntStateOf(round.status) }
    var dateTime by rememberSaveable { mutableStateOf(round.dateTime) }
    var notes by rememberSaveable { mutableStateOf(round.notes) }
    var picking by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    val sheetState = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.PartiallyExpanded))
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            Modifier.imePadding().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (isNew) "Add round" else "Edit round", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                if (!isNew) {
                    IconButton(onClick = { onMove(-1) }, enabled = !isFirst) {
                        Icon(Icons.Filled.ArrowUpward, contentDescription = "Move up")
                    }
                    IconButton(onClick = { onMove(1) }, enabled = !isLast) {
                        Icon(Icons.Filled.ArrowDownward, contentDescription = "Move down")
                    }
                }
            }

            SectionLabel("Name")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RoundNames.QUICK_PICKS.forEach { pick ->
                    FilterChip(
                        selected = !custom && name == pick,
                        onClick = { name = pick; custom = false },
                        label = { Text(pick) },
                    )
                }
                FilterChip(selected = custom, onClick = { custom = true }, label = { Text("Custom") })
            }
            if (custom || name.isNotEmpty() && name !in RoundNames.QUICK_PICKS) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; custom = true },
                    label = { Text("Round name") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            SectionLabel("Date and time")
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { picking = true }, modifier = Modifier.weight(1f)) {
                    Text(dateTime?.let(::formatDateTime) ?: "Set date & time")
                }
                if (dateTime != null) TextButton(onClick = { dateTime = null }) { Text("Clear") }
            }

            if (!isNew) {
                SectionLabel("Status")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RoundStatus.all.forEach { s ->
                        FilterChip(selected = status == s, onClick = { status = s }, label = { Text(roundStatusLabel(s)) })
                    }
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes") },
                minLines = 2,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth(),
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!isNew) {
                    TextButton(onClick = { confirmDelete = true }) {
                        Text("Delete", color = MaterialTheme.colorScheme.error)
                    }
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onDismiss) { Text("Cancel") }
                Button(
                    enabled = name.isNotBlank(),
                    onClick = {
                        // Date and status stay consistent: a date makes NOT_SCHEDULED -> SCHEDULED and back.
                        val edited = RoundFlow.withDate(round.copy(name = name.trim(), status = status, notes = notes.trim()), dateTime)
                        onSave(edited)
                        onDismiss()
                    },
                ) { Text("Save") }
            }
        }
    }

    if (picking) {
        DateTimePickerDialog(
            initial = dateTime,
            onDismiss = { picking = false },
            onPicked = { dateTime = it; picking = false },
        )
    }
    if (confirmDelete) {
        ConfirmDialog(
            title = "Delete round?",
            text = "\"${round.name}\" and its reminders will be removed.",
            onConfirm = { onDelete(); onDismiss() },
            onDismiss = { confirmDelete = false },
        )
    }
}
