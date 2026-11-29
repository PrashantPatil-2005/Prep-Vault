package com.prashant.prepvault.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import com.prashant.prepvault.ui.theme.Accent
import com.prashant.prepvault.ui.theme.HeroGradient
import com.prashant.prepvault.ui.theme.OnHero
import com.prashant.prepvault.ui.theme.colors

/** Small colored label. Always carries text, so color is never the only signal. */
@Composable
fun Tag(text: String, accent: Accent, modifier: Modifier = Modifier) {
    val colors = accent.colors
    Surface(modifier = modifier, color = colors.container, contentColor = colors.onContainer, shape = MaterialTheme.shapes.small) {
        Text(text, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
    }
}

/** Colored square with the first letter of [name]. */
@Composable
fun LetterAvatar(name: String, accent: Accent, modifier: Modifier = Modifier) {
    val colors = accent.colors
    Surface(modifier.size(44.dp), color = colors.container, contentColor = colors.onContainer, shape = MaterialTheme.shapes.small) {
        Box(contentAlignment = Alignment.Center) {
            Text(name.trim().take(1).uppercase(), style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
fun AccentProgress(progress: Float, accent: Accent, modifier: Modifier = Modifier) {
    // Neutral track: a tinted one reads as already filled in dark mode.
    LinearProgressIndicator(
        progress = { progress },
        color = accent.colors.color,
        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        modifier = modifier.fillMaxWidth(),
    )
}

/** Gradient card for the single most important action on a screen. */
@Composable
fun HeroCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    CompositionLocalProvider(LocalContentColor provides OnHero) {
        Column(
            modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.large)
                .background(Brush.linearGradient(HeroGradient))
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            content = content,
        )
    }
}
