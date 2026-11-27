package com.prashant.prepvault.ui.components

import androidx.compose.runtime.Composable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.prashant.prepvault.PrepVaultApp

/**
 * Creates a ViewModel from the AppContainer without Hilt.
 * [key] separates instances that take arguments (for example one per topic id).
 */
@Composable
inline fun <reified VM : ViewModel> appViewModel(
    key: String? = null,
    crossinline create: (PrepVaultApp) -> VM,
): VM = viewModel(
    key = key,
    factory = viewModelFactory {
        initializer { create(this[APPLICATION_KEY] as PrepVaultApp) }
    },
)
