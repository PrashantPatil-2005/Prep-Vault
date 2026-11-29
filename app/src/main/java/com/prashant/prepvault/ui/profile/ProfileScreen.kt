package com.prashant.prepvault.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.prashant.prepvault.data.Profile
import com.prashant.prepvault.data.ProfileRules
import com.prashant.prepvault.data.ReminderSchedule
import com.prashant.prepvault.ui.components.BackButton
import com.prashant.prepvault.ui.components.DatePickerOnlyDialog
import com.prashant.prepvault.ui.components.HeroCard
import com.prashant.prepvault.ui.components.formatDate

/**
 * Welcome screen on first open ([initial] == null, no way back) and the profile editor
 * from Settings. Only the name is required.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(initial: Profile?, onSave: (Profile) -> Unit, onBack: (() -> Unit)? = null) {
    var name by rememberSaveable { mutableStateOf(initial?.name.orEmpty()) }
    var organisation by rememberSaveable { mutableStateOf(initial?.organisation.orEmpty()) }
    var targetRole by rememberSaveable { mutableStateOf(initial?.targetRole.orEmpty()) }
    var goalDate by rememberSaveable { mutableStateOf(initial?.goalDate) }
    var picking by rememberSaveable { mutableStateOf(false) }
    val words = KeyboardOptions(capitalization = KeyboardCapitalization.Words)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (initial == null) "Welcome to PrepVault" else "Your profile") },
                navigationIcon = { if (onBack != null) BackButton(onBack) },
            )
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (initial == null) {
                HeroCard {
                    Text(
                        "Tell the app who you are. It stays on this phone; there is no account.",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Name *") },
                singleLine = true,
                isError = name.trim().length > ProfileRules.MAX_NAME_LENGTH,
                keyboardOptions = words,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = organisation,
                onValueChange = { organisation = it },
                label = { Text("College or company") },
                singleLine = true,
                keyboardOptions = words,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = targetRole,
                onValueChange = { targetRole = it },
                label = { Text("Target role, e.g. SDE") },
                singleLine = true,
                keyboardOptions = words,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { picking = true }, modifier = Modifier.weight(1f)) {
                    Text(goalDate?.let { "Goal: ${formatDate(it)}" } ?: "Placement / goal date")
                }
                if (goalDate != null) TextButton(onClick = { goalDate = null }) { Text("Clear") }
            }
            Button(
                enabled = ProfileRules.isValidName(name),
                onClick = {
                    onSave(Profile(name.trim(), organisation.trim(), targetRole.trim(), goalDate))
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(if (initial == null) "Get started" else "Save") }
        }
    }

    if (picking) {
        DatePickerOnlyDialog(
            initial = goalDate ?: ReminderSchedule.startOfDay(System.currentTimeMillis()),
            onDismiss = { picking = false },
            onPicked = { goalDate = it; picking = false },
        )
    }
}
