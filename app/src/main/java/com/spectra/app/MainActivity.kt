package com.spectra.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.IntentCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class SpectraShortcut {
    SCAN_NOW,
    CREATE_QR,
}

class MainActivity : AppCompatActivity() {

    private val incomingSharedImage = MutableStateFlow<Uri?>(null)
    private val incomingShortcut = MutableStateFlow<SpectraShortcut?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        handleIncomingIntent(intent)
        val container = (application as SpectraApplication).container
        setContent {
            SpectraApp(
                container = container,
                sharedImageUriFlow = incomingSharedImage.asStateFlow(),
                onSharedImageConsumed = { incomingSharedImage.value = null },
                shortcutFlow = incomingShortcut.asStateFlow(),
                onShortcutConsumed = { incomingShortcut.value = null },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        when (intent.action) {
            Intent.ACTION_SEND -> {
                if (intent.type?.startsWith("image/") == true) {
                    val streamUri = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                        ?: intent.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
                    if (streamUri != null) {
                        incomingSharedImage.value = streamUri
                    }
                }
            }
            ACTION_SHORTCUT_SCAN -> incomingShortcut.value = SpectraShortcut.SCAN_NOW
            ACTION_SHORTCUT_CREATE -> incomingShortcut.value = SpectraShortcut.CREATE_QR
        }
    }

    companion object {
        const val ACTION_SHORTCUT_SCAN = "com.spectra.app.ACTION_SHORTCUT_SCAN"
        const val ACTION_SHORTCUT_CREATE = "com.spectra.app.ACTION_SHORTCUT_CREATE"
    }
}
