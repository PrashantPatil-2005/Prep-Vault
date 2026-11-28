package com.prashant.prepvault.ui.dsa

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.prashant.prepvault.data.Difficulty
import com.prashant.prepvault.data.Problem
import com.prashant.prepvault.ui.components.ConfidenceSlider
import com.prashant.prepvault.ui.components.SectionLabel

fun difficultyLabel(d: Int): String = when (d) {
    Difficulty.EASY -> "Easy"
    Difficulty.HARD -> "Hard"
    else -> "Medium"
}

/**
 * Add (problem = null) or edit a problem in a bottom sheet. Only title is required.
 * For an existing problem the confidence slider saves on release ([onConfidence]), like topics.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProblemSheet(
    problem: Problem?,
    patternOptions: List<String>,
    onSave: (Problem) -> Unit,
    onDelete: (Problem) -> Unit,
    onConfidence: (Problem, Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val base = problem ?: Problem(title = "", solved = true)
    var title by rememberSaveable { mutableStateOf(base.title) }
    var link by rememberSaveable { mutableStateOf(base.link) }
    var platform by rememberSaveable { mutableStateOf(base.platform) }
    var pattern by rememberSaveable { mutableStateOf(base.pattern) }
    var difficulty by rememberSaveable { mutableIntStateOf(base.difficulty) }
    var insight by rememberSaveable { mutableStateOf(base.insight) }
    var solved by rememberSaveable { mutableStateOf(base.solved) }
    var confidence by rememberSaveable { mutableIntStateOf(base.confidence) }
    var patternMenu by rememberSaveable { mutableStateOf(false) }

    // Open fully expanded: start Hidden (per the 1.5 API) and skip the half-height state.
    val sheetState = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.PartiallyExpanded))
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            Modifier
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(if (problem == null) "Add problem" else "Edit problem", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title *") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = link,
                onValueChange = { link = it },
                label = { Text("Link") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = platform,
                onValueChange = { platform = it },
                label = { Text("Platform") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            // Free text with a dropdown of known patterns.
            Box {
                OutlinedTextField(
                    value = pattern,
                    onValueChange = { pattern = it },
                    label = { Text("Pattern") },
                    singleLine = true,
                    trailingIcon = {
                        IconButton(onClick = { patternMenu = true }) {
                            Icon(Icons.Filled.ArrowDropDown, contentDescription = "Pick a pattern")
                        }
                    },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.fillMaxWidth(),
                )
                DropdownMenu(
                    expanded = patternMenu,
                    onDismissRequest = { patternMenu = false },
                    modifier = Modifier.heightIn(max = 320.dp),
                ) {
                    patternOptions.forEach { option ->
                        DropdownMenuItem(text = { Text(option) }, onClick = { pattern = option; patternMenu = false })
                    }
                }
            }
            SectionLabel("Difficulty")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(Difficulty.EASY, Difficulty.MEDIUM, Difficulty.HARD).forEach { d ->
                    FilterChip(selected = difficulty == d, onClick = { difficulty = d }, label = { Text(difficultyLabel(d)) })
                }
            }
            ConfidenceSlider(confidence) { value ->
                confidence = value
                if (problem != null) onConfidence(problem, value)
            }
            OutlinedTextField(
                value = insight,
                onValueChange = { insight = it },
                label = { Text("Key insight") },
                supportingText = { Text("The trick that cracks it. Shown on the revise card.") },
                minLines = 2,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = solved, onCheckedChange = { solved = it })
                Text("Solved")
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (problem != null) {
                    TextButton(onClick = { onDelete(problem); onDismiss() }) {
                        Text("Delete", color = MaterialTheme.colorScheme.error)
                    }
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onDismiss) { Text("Cancel") }
                Button(
                    enabled = title.isNotBlank(),
                    onClick = {
                        onSave(
                            base.copy(
                                title = title.trim(),
                                link = link.trim(),
                                platform = platform.trim().ifEmpty { "LeetCode" },
                                pattern = pattern.trim(),
                                difficulty = difficulty,
                                insight = insight.trim(),
                                solved = solved,
                                confidence = confidence,
                            )
                        )
                        onDismiss()
                    },
                ) { Text("Save") }
            }
        }
    }
}
