package com.prashant.prepvault.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Slider
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.prashant.prepvault.data.Spaced
import kotlin.math.roundToInt

/**
 * 1..5 confidence slider shared by topics and DSA problems. The label follows the thumb;
 * [onChange] is called only when the finger is lifted.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfidenceSlider(confidence: Int, onChange: (Int) -> Unit) {
    // SliderState-based Slider (Material 3 1.5): the state holds value, steps and range.
    val state = rememberSliderState(
        confidence.toFloat(),
        Spaced.MAX_CONFIDENCE - Spaced.MIN_CONFIDENCE - 1,
        Spaced.MIN_CONFIDENCE.toFloat()..Spaced.MAX_CONFIDENCE.toFloat(),
    )
    // Keep in sync when confidence changes elsewhere (e.g. a revise session).
    LaunchedEffect(confidence) { state.value = confidence.toFloat() }
    Column {
        SectionLabel("Confidence: ${state.value.roundToInt()}/5")
        Slider(
            state,
            onValueChange = { state.value = it },
            onValueChangeFinished = { onChange(state.value.roundToInt()) },
        )
    }
}
