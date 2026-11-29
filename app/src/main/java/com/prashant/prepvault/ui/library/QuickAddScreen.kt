package com.prashant.prepvault.ui.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.prashant.prepvault.PrepVaultApp
import com.prashant.prepvault.data.QuickAdd
import com.prashant.prepvault.ui.components.BackButton
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** Paste many "Title - one-liner" lines into one subject. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickAddScreen(subjectId: Long, onDone: () -> Unit) {
    val container = (LocalContext.current.applicationContext as PrepVaultApp).container
    val existing by remember(subjectId) {
        container.repository.observeTopics(subjectId).map { list -> list.map { it.title } }
    }.collectAsStateWithLifecycle(emptyList())
    var text by rememberSaveable { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }
    val result = remember(text, existing) { QuickAdd.parse(text, existing) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Quick add") },
                navigationIcon = { BackButton(onDone) },
                actions = {
                    TextButton(
                        enabled = result.entries.isNotEmpty() && !saving,
                        onClick = {
                            saving = true
                            val entries = result.entries
                            container.appScope.launch { container.repository.quickAddTopics(subjectId, entries) }
                            onDone()
                        },
                    ) { Text("Add ${result.entries.size}") }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).imePadding().fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                "One topic per line: Title - one sentence to remember",
                style = MaterialTheme.typography.bodyMedium,
            )
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text("Deadlock - four conditions must all hold\nPaging - memory split into fixed frames") },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth().weight(1f),
            )
            val notes = listOfNotNull(
                "${result.entries.size} ready",
                result.invalid.takeIf { it > 0 }?.let { "$it without \" - \"" },
                result.duplicates.takeIf { it > 0 }?.let { "$it already there" },
            ).joinToString(" · ")
            Text(
                notes,
                style = MaterialTheme.typography.labelLarge,
                color = if (result.invalid > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            )
        }
    }
}
