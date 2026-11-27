package com.prashant.prepvault.ui.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.prashant.prepvault.ui.components.BackButton
import com.prashant.prepvault.ui.components.appViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopicEditScreen(subjectId: Long, topicId: Long, onDone: () -> Unit) {
    val viewModel = appViewModel("topic-edit-$subjectId-$topicId") {
        TopicEditViewModel(it.container.repository, subjectId, topicId)
    }
    val form by viewModel.form.collectAsStateWithLifecycle()

    LaunchedEffect(form.saved) { if (form.saved) onDone() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (form.isNew) "New topic · ${form.subjectName}" else "Edit topic") },
                navigationIcon = { BackButton(onDone) },
                actions = {
                    TextButton(onClick = viewModel::save, enabled = form.canSave) { Text("Save") }
                },
            )
        },
    ) { padding ->
        if (form.loading) return@Scaffold
        Column(
            Modifier
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = form.title,
                onValueChange = { v -> viewModel.update { it.copy(title = v) } },
                label = { Text("Title *") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = form.oneLiner,
                onValueChange = { v -> viewModel.update { it.copy(oneLiner = v) } },
                label = { Text("One-liner *") },
                supportingText = { Text("One sentence to remember. Shown in notifications and Rapid mode.") },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = form.shortNotes,
                onValueChange = { v -> viewModel.update { it.copy(shortNotes = v) } },
                label = { Text("Short notes (optional)") },
                supportingText = { Text("5-10 bullets, one per line. Shown in Deep mode.") },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                minLines = 5,
                modifier = Modifier.fillMaxWidth().heightIn(min = 140.dp),
            )
            OutlinedTextField(
                value = form.driveLink,
                onValueChange = { v -> viewModel.update { it.copy(driveLink = v) } },
                label = { Text("Google Drive link (optional)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
