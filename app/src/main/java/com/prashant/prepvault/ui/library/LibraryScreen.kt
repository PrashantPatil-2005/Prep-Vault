package com.prashant.prepvault.ui.library

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.prashant.prepvault.data.SubjectRules
import com.prashant.prepvault.data.SubjectWithCounts
import com.prashant.prepvault.ui.components.ConfirmDialog
import com.prashant.prepvault.ui.components.LetterAvatar
import com.prashant.prepvault.ui.components.Tag
import com.prashant.prepvault.ui.theme.Accent

@Composable
fun LibraryScreen(
    onOpenSubject: (Long) -> Unit,
    onSearch: () -> Unit,
    viewModel: LibraryViewModel = viewModel(factory = LibraryViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var adding by rememberSaveable { mutableStateOf(false) }
    var renaming by remember { mutableStateOf<SubjectWithCounts?>(null) }
    var deleting by remember { mutableStateOf<SubjectWithCounts?>(null) }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.padding(start = 16.dp, end = 8.dp, top = 24.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Library", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
            IconButton(onClick = onSearch) { Icon(Icons.Filled.Search, contentDescription = "Search") }
            IconButton(onClick = { adding = true }, enabled = !state.loading) {
                Icon(Icons.Filled.Add, contentDescription = "Add subject")
            }
        }
        if (state.loading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(state.subjects, key = { it.id }) { subject ->
                    SubjectRow(
                        subject,
                        onClick = { onOpenSubject(subject.id) },
                        onRename = { renaming = subject },
                        onDelete = { deleting = subject },
                    )
                }
            }
        }
    }

    if (adding) {
        SubjectNameDialog(
            title = "New subject",
            confirmLabel = "Add",
            initial = "",
            existing = state.subjects.map { it.name },
            onConfirm = viewModel::addSubject,
            onDismiss = { adding = false },
        )
    }
    renaming?.let { subject ->
        SubjectNameDialog(
            title = "Rename subject",
            confirmLabel = "Save",
            initial = subject.name,
            existing = state.subjects.filter { it.id != subject.id }.map { it.name },
            onConfirm = { viewModel.renameSubject(subject.id, it) },
            onDismiss = { renaming = null },
        )
    }
    deleting?.let { subject ->
        ConfirmDialog(
            title = "Delete ${subject.name}?",
            text = if (subject.topicCount == 0) {
                "This subject has no topics."
            } else {
                "Its ${subject.topicCount} topic(s) will be deleted too. This can't be undone."
            },
            onConfirm = { viewModel.deleteSubject(subject.id) },
            onDismiss = { deleting = null },
        )
    }
}

@Composable
private fun SubjectNameDialog(
    title: String,
    confirmLabel: String,
    initial: String,
    existing: List<String>,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    // Cursor starts after the existing name, so renaming means backspacing and typing.
    var field by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(initial, TextRange(initial.length)))
    }
    val name = field.text
    val error = SubjectRules.nameError(name, existing)
    // Don't complain before anything is typed.
    val shownError = error.takeIf { name.isNotEmpty() }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = field,
                onValueChange = { field = it },
                label = { Text("Name") },
                singleLine = true,
                isError = shownError != null,
                supportingText = shownError?.let { { Text(it) } },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier.focusRequester(focus),
            )
        },
        confirmButton = {
            TextButton(onClick = { onDismiss(); onConfirm(name) }, enabled = error == null) { Text(confirmLabel) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun SubjectRow(subject: SubjectWithCounts, onClick: () -> Unit, onRename: () -> Unit, onDelete: () -> Unit) {
    val topics = if (subject.topicCount == 1) "1 topic" else "${subject.topicCount} topics"
    var menu by remember { mutableStateOf(false) }
    val locked = SubjectRules.isLocked(subject.name)
    ElevatedCard(
        Modifier.fillMaxWidth().combinedClickable(onClick = onClick, onLongClick = { if (!locked) menu = true }),
    ) {
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            DropdownMenuItem(text = { Text("Rename") }, onClick = { menu = false; onRename() })
            DropdownMenuItem(text = { Text("Delete") }, onClick = { menu = false; onDelete() })
        }
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LetterAvatar(subject.name, Accent.forId(subject.id))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(subject.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    if (subject.isTemplated) "$topics · templated" else topics,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (subject.dueCount > 0) {
                Tag("${subject.dueCount} due", Accent.ORANGE)
            }
        }
    }
}
