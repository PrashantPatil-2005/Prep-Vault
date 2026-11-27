package com.prashant.prepvault.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.net.toUri

/**
 * Opens a URL with ACTION_VIEW. Google Drive links are claimed by the Drive app via
 * app links, so they open there when it is installed, otherwise in the browser.
 */
fun openLink(context: Context, url: String) {
    val trimmed = url.trim()
    if (trimmed.isEmpty()) return
    val full = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) trimmed else "https://$trimmed"
    val intent = Intent(Intent.ACTION_VIEW, full.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "No app can open this link", Toast.LENGTH_SHORT).show()
    }
}
