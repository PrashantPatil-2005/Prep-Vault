package com.prashant.prepvault

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.prashant.prepvault.ui.PrepVaultNavHost
import com.prashant.prepvault.ui.theme.PrepVaultTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PrepVaultTheme {
                PrepVaultNavHost()
            }
        }
    }
}
