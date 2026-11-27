package com.prashant.prepvault.ui.interviews

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.prashant.prepvault.data.ApplicationStatus
import com.prashant.prepvault.data.RoundNames
import com.prashant.prepvault.ui.components.BackButton
import com.prashant.prepvault.ui.components.SectionLabel
import com.prashant.prepvault.ui.components.appViewModel
import com.prashant.prepvault.ui.components.applicationStatusLabel

/** Add or edit an application. [onSaved] gets the id and whether it was new. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ApplicationEditScreen(applicationId: Long, onBack: () -> Unit, onSaved: (id: Long, isNew: Boolean) -> Unit) {
    val viewModel = appViewModel("application-edit-$applicationId") { ApplicationEditViewModel(it.container, applicationId) }
    val form by viewModel.form.collectAsStateWithLifecycle()

    LaunchedEffect(form.savedId) { form.savedId?.let { onSaved(it, form.isNew) } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (form.isNew) "New application" else "Edit application") },
                navigationIcon = { BackButton(onBack) },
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
            if (form.isNew) {
                Text(
                    "Starts with rounds: ${RoundNames.DEFAULTS.joinToString(" > ")}. Add, rename, reorder or remove them later.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                SectionLabel("Overall status")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ApplicationStatus.all.forEach { s ->
                        FilterChip(
                            selected = form.status == s,
                            onClick = { viewModel.update { it.copy(status = s) } },
                            label = { Text(applicationStatusLabel(s)) },
                        )
                    }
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
}
