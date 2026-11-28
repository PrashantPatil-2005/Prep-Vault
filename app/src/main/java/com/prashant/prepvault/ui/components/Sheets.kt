package com.prashant.prepvault.ui.components

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable

/**
 * Bottom sheet that opens fully expanded (no half-height state).
 *
 * The second argument of rememberBottomSheetState lists the ENABLED states, not skipped ones:
 * it must contain the initial value (Hidden) and Expanded, otherwise the sheet crashes on open.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun rememberExpandedSheetState(): SheetState =
    rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded))
