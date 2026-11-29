package com.prashant.prepvault.ui.revise

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.prashant.prepvault.ui.components.EmptyState
import com.prashant.prepvault.ui.components.HeroCard
import com.prashant.prepvault.ui.components.Tag
import com.prashant.prepvault.ui.components.appViewModel
import com.prashant.prepvault.ui.components.openLink
import com.prashant.prepvault.ui.dsa.difficultyLabel
import com.prashant.prepvault.ui.theme.Accent
import com.prashant.prepvault.ui.theme.colors
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReviseSessionScreen(source: String, id: Long, deep: Boolean, onClose: () -> Unit) {
    val viewModel = appViewModel("revise-$source-$id") {
        ReviseSessionViewModel(it.container.repository, source, id, deep)
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    // One extra page at the end for the summary.
    val pager = rememberPagerState { if (state.cards.isEmpty()) 0 else state.cards.size + 1 }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(state.title, style = MaterialTheme.typography.titleMedium)
                        if (state.cards.isNotEmpty()) {
                            val shown = (pager.currentPage + 1).coerceAtMost(state.cards.size)
                            Text(
                                "$shown / ${state.cards.size} · ${state.gotIt} got it · ${state.shaky} shaky",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                navigationIcon = { IconButton(onClick = onClose) { Icon(Icons.Filled.Close, contentDescription = "Close") } },
                actions = {
                    TextButton(onClick = { viewModel.setDeep(!state.deep) }) { Text(if (state.deep) "Deep" else "Rapid") }
                },
            )
        },
    ) { padding ->
        if (state.loading) return@Scaffold
        if (state.cards.isEmpty()) {
            Column(Modifier.padding(padding).fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                EmptyState(
                    if (source == ReviseSource.APPLICATION) {
                        "Nothing to revise.\nAdd focus subjects to this application, or topics to those subjects."
                    } else {
                        "Nothing to revise here yet."
                    },
                    Modifier.weight(1f),
                )
                Button(onClick = onClose, modifier = Modifier.padding(24.dp)) { Text("Close") }
            }
            return@Scaffold
        }
        Column(Modifier.padding(padding).fillMaxSize()) {
            LinearProgressIndicator(
                progress = { state.answers.size.toFloat() / state.cards.size },
                modifier = Modifier.fillMaxWidth(),
            )
            HorizontalPager(state = pager, modifier = Modifier.weight(1f), key = { page ->
                state.cards.getOrNull(page)?.key ?: "summary"
            }) { page ->
                val card = state.cards.getOrNull(page)
                if (card == null) {
                    Summary(state, onClose)
                } else {
                    CardPage(
                        card = card,
                        deep = state.deep,
                        answer = state.answers[page],
                        onLink = { openLink(context, it) },
                        onAnswer = { gotIt ->
                            viewModel.answer(page, gotIt)
                            scope.launch { pager.animateScrollToPage(page + 1) }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun CardPage(
    card: ReviseCard,
    deep: Boolean,
    answer: Boolean?,
    onLink: (String) -> Unit,
    onAnswer: (Boolean) -> Unit,
) {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        ElevatedCard(Modifier.fillMaxWidth().weight(1f)) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when (card) {
                    is ReviseCard.TopicCard -> TopicContent(card, deep, onLink)
                    is ReviseCard.ProblemCard -> ProblemContent(card, onLink)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        if (answer != null) {
            Text(
                if (answer) "Marked: Got it" else "Marked: Shaky",
                style = MaterialTheme.typography.titleMedium,
                color = (if (answer) Accent.GREEN else Accent.RED).colors.color,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            )
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val shaky = Accent.RED.colors
                val gotIt = Accent.GREEN.colors
                Button(
                    onClick = { onAnswer(false) },
                    colors = ButtonDefaults.buttonColors(containerColor = shaky.container, contentColor = shaky.onContainer),
                    modifier = Modifier.weight(1f).height(56.dp),
                ) {
                    Text("Shaky")
                }
                Button(
                    onClick = { onAnswer(true) },
                    colors = ButtonDefaults.buttonColors(containerColor = gotIt.container, contentColor = gotIt.onContainer),
                    modifier = Modifier.weight(1f).height(56.dp),
                ) {
                    Text("Got it")
                }
            }
        }
    }
}

@Composable
private fun TopicContent(card: ReviseCard.TopicCard, deep: Boolean, onLink: (String) -> Unit) {
    val t = card.topic
    Tag(card.subjectName, Accent.forId(t.subjectId))
    Text(t.title, style = MaterialTheme.typography.headlineSmall)
    Text(t.oneLiner, style = MaterialTheme.typography.titleMedium)
    if (deep) {
        HorizontalDivider()
        Text(
            t.shortNotes.ifBlank { "No short notes for this topic." },
            style = MaterialTheme.typography.bodyLarge,
            color = if (t.shortNotes.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
        )
    }
    Tag("Confidence ${t.confidence}/5", Accent.forConfidence(t.confidence))
    if (t.driveLink.isNotBlank()) {
        LinkButton("Open in Drive") { onLink(t.driveLink) }
    }
}

@Composable
private fun ProblemContent(card: ReviseCard.ProblemCard, onLink: (String) -> Unit) {
    val p = card.problem
    Tag("DSA · ${p.pattern.ifBlank { "No pattern" }}", Accent.TEAL)
    Text(p.title, style = MaterialTheme.typography.headlineSmall)
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Tag(difficultyLabel(p.difficulty), Accent.forDifficulty(p.difficulty))
        Tag("Confidence ${p.confidence}/5", Accent.forConfidence(p.confidence))
    }
    if (p.platform.isNotBlank()) {
        Text(p.platform, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Text(
        p.insight.ifBlank { "No insight saved. Recall the approach before opening it." },
        style = MaterialTheme.typography.titleMedium,
    )
    if (p.link.isNotBlank()) {
        LinkButton("Open problem") { onLink(p.link) }
    }
}

@Composable
private fun LinkButton(label: String, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick) {
        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(label)
    }
}

@Composable
private fun Summary(state: ReviseSessionUiState, onClose: () -> Unit) {
    val skipped = state.cards.size - state.answers.size
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        HeroCard {
            Text("Session done", style = MaterialTheme.typography.headlineMedium)
            Text("${state.gotIt} got it · ${state.shaky} shaky · $skipped skipped", style = MaterialTheme.typography.titleMedium)
        }
        Text(
            "Shaky cards come back tomorrow. Got-it cards move to a longer interval.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Button(onClick = onClose) { Text("Close") }
    }
}
