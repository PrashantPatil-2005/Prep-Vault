package com.prashant.prepvault

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import com.prashant.prepvault.notify.DeepLink
import com.prashant.prepvault.ui.PrepVaultNavHost
import com.prashant.prepvault.ui.theme.PrepVaultTheme

class MainActivity : ComponentActivity() {
    /** Set when a notification opens the app; the nav host consumes and clears it. */
    private val pendingLink = mutableStateOf<DeepLink?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Only on a fresh start, so rotating the screen doesn't re-open the link.
        if (savedInstanceState == null) pendingLink.value = DeepLink.from(intent)
        setContent {
            PrepVaultTheme {
                PrepVaultNavHost(
                    deepLink = pendingLink.value,
                    onDeepLinkHandled = { pendingLink.value = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        DeepLink.from(intent)?.let { pendingLink.value = it }
    }
}
