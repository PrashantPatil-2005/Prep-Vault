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
 * 1..5 confidence slider shared by topics and DSA problems. It never saves anything:
 * [onValueChange] updates the caller's draft, and the caller writes it when Save is tapped.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfidenceSlider(value: Int, onValueChange: (Int) -> Unit) {
    // SliderState-based Slider (Material 3 1.5): the state holds value, steps and range.
    val state = rememberSliderState(
        value.toFloat(),
        Spaced.MAX_CONFIDENCE - Spaced.MIN_CONFIDENCE - 1,
        Spaced.MIN_CONFIDENCE.toFloat()..Spaced.MAX_CONFIDENCE.toFloat(),
    )
    // Follow the caller (Cancel, or confidence changed by a revise session).
    LaunchedEffect(value) { if (state.value.roundToInt() != value) state.value = value.toFloat() }
    Column {
        SectionLabel("Confidence: ${state.value.roundToInt()}/5")
        Slider(
            state,
            onValueChange = {
                state.value = it
                onValueChange(it.roundToInt())
            },
        )
    }
}
