package com.prashant.prepvault.ui.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.prashant.prepvault.PrepVaultApp
import com.prashant.prepvault.data.Problem
import com.prashant.prepvault.data.Search
import com.prashant.prepvault.ui.components.BackButton
import com.prashant.prepvault.ui.components.SectionLabel
import com.prashant.prepvault.ui.components.appViewModel
import com.prashant.prepvault.ui.dsa.DsaViewModel
import com.prashant.prepvault.ui.dsa.ProblemSheet
import kotlinx.coroutines.flow.combine

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    onBack: () -> Unit,
    onOpenSubject: (Long) -> Unit,
    onOpenTopic: (Long) -> Unit,
    onOpenApplication: (Long) -> Unit,
) {
    val repository = (LocalContext.current.applicationContext as PrepVaultApp).container.repository
    // Problems are opened in their usual edit sheet, so reuse the DSA ViewModel for saving.
    val dsa = appViewModel { DsaViewModel(it.container.repository) }
    val dsaState by dsa.uiState.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var editing by remember { mutableStateOf<Problem?>(null) }
    val focus = remember { FocusRequester() }

    val data by remember {
        combine(
            repository.observeSubjects(),
            repository.observeAllTopics(),
            repository.observeProblems(),
            repository.observeApplicationsWithRounds(),
        ) { s, t, p, a -> { q: String -> Search.run(q, s, t, p, a) } }
    }.collectAsStateWithLifecycle({ _: String -> Search.Results() })
    val results = data(query)

    LaunchedEffect(Unit) { focus.requestFocus() }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Search") }, navigationIcon = { BackButton(onBack) }) },
    ) { padding ->
        Column(Modifier.padding(padding).imePadding().fillMaxSize()) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Topics, problems, companies") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).focusRequester(focus),
            )
            if (query.isNotBlank() && results.isEmpty) {
                Text("Nothing found.", modifier = Modifier.padding(16.dp))
            }
            LazyColumn(Modifier.fillMaxSize()) {
                section("Subjects", results.subjects, { "s${it.id}" }) {
                    Result(it.name, "Subject") { onOpenSubject(it.id) }
                }
                section("Topics", results.topics, { "t${it.id}" }) {
                    Result(it.title, it.oneLiner) { onOpenTopic(it.id) }
                }
                section("Problems", results.problems, { "p${it.id}" }) {
                    Result(it.title, listOf(it.pattern, it.platform).filter { s -> s.isNotBlank() }.joinToString(" · ")) {
                        editing = it
                    }
                }
                section("Applications", results.applications, { "a${it.application.id}" }) {
                    Result(it.application.company, it.application.role) { onOpenApplication(it.application.id) }
                }
            }
        }
    }

    editing?.let { problem ->
        ProblemSheet(
            problem = problem,
            patternOptions = dsaState.patternOptions,
            onSave = dsa::save,
            onDelete = dsa::delete,
            onDismiss = { editing = null },
        )
    }
}

private fun <T> LazyListScope.section(
    title: String,
    list: List<T>,
    key: (T) -> String,
    row: @Composable (T) -> Unit,
) {
    if (list.isEmpty()) return
    item(key = "header-$title") { SectionLabel(title, Modifier.padding(start = 16.dp, top = 12.dp)) }
    items(list, key = key) { row(it) }
}

@Composable
private fun Result(title: String, subtitle: String, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        if (subtitle.isNotBlank()) {
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}
