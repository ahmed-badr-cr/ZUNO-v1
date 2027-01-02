package com.ahmedbadr.myai

import android.os.Bundle
import android.os.Build
import android.content.Intent
import android.graphics.Color as AndroidColor
import androidx.activity.ComponentActivity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.ahmedbadr.myai.swarm.SwarmBackgroundRunBridge
import com.ahmedbadr.myai.swarm.SwarmForegroundService

internal class IncomingShareViewModel : ViewModel() {
    var pendingSharePayload by mutableStateOf<IncomingSharePayload?>(null)
}

internal class SwarmNotificationTargetViewModel : ViewModel() {
    var pendingConversationId by mutableStateOf<String?>(null)
}

class MainActivity : ComponentActivity() {
    private val shareViewModel: IncomingShareViewModel by lazy {
        ViewModelProvider(this)[IncomingShareViewModel::class.java]
    }

    private val swarmTargetViewModel: SwarmNotificationTargetViewModel by lazy {
        ViewModelProvider(this)[SwarmNotificationTargetViewModel::class.java]
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
            window.isStatusBarContrastEnforced = false
        }
        QuickSettingsTileManager.ensureEnabled(this)
        handleIncomingIntent(intent)
        setContent {
            MyAiApp(
                incomingShare = shareViewModel.pendingSharePayload,
                onConsumeIncomingShare = { consumedId ->
                    if (shareViewModel.pendingSharePayload?.id == consumedId) {
                        shareViewModel.pendingSharePayload = null
                    }
                },
                pendingSwarmConversationId = swarmTargetViewModel.pendingConversationId,
                onConsumePendingSwarmConversationId = { consumedConvId ->
                    if (swarmTargetViewModel.pendingConversationId == consumedConvId) {
                        swarmTargetViewModel.pendingConversationId = null
                    }
                }
            )
        }
    }

    override fun onStart() {
        super.onStart()
        SwarmBackgroundRunBridge.setAppInForeground(true)
        SwarmForegroundService.cancelStatusNotifications(this)
    }

    override fun onStop() {
        SwarmBackgroundRunBridge.setAppInForeground(false)
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        val swarmConversationId = intent.getStringExtra(SwarmForegroundService.EXTRA_CONVERSATION_ID)
            ?.takeIf(String::isNotBlank)
        if (swarmConversationId != null) {
            swarmTargetViewModel.pendingConversationId = swarmConversationId
            intent.removeExtra(SwarmForegroundService.EXTRA_CONVERSATION_ID)
        }
        if (intent.action == ZunoQuickSettingsTileService.ACTION_LAUNCH_FROM_QUICK_TILE) {
            intent.action = Intent.ACTION_MAIN
            return
        }
        val payload = extractIncomingShare(intent, contentResolver)
        if (payload != null) {
            shareViewModel.pendingSharePayload = payload
            intent.action = Intent.ACTION_MAIN
        }
    }
}
