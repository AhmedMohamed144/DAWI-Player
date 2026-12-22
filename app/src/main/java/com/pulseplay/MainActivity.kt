package com.pulseplay

import android.os.Bundle
import android.graphics.Color
import android.content.Intent
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import com.pulseplay.ui.PulsePlayApp
import com.pulseplay.ui.theme.PulsePlayTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class MainActivity : AppCompatActivity() {
    private var deepLinkRequest by mutableStateOf<DeepLinkRequest?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        deepLinkRequest = DeepLinkRequest.from(intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { false },
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { false },
        )
        setContent {
            PulsePlayTheme {
                PulsePlayApp(
                    deepLink = deepLinkRequest,
                    onDeepLinkConsumed = { request ->
                        if (deepLinkRequest?.id == request.id) deepLinkRequest = null
                    },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        deepLinkRequest = DeepLinkRequest.from(intent)
    }
}
