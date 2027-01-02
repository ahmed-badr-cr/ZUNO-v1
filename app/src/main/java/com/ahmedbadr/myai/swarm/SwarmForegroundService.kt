package com.ahmedbadr.myai.swarm

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.ahmedbadr.myai.MainActivity
import com.ahmedbadr.myai.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

internal data class SwarmBackgroundNotificationModel(
    val title: String,
    val body: String,
    val progressDone: Int,
    val progressTotal: Int,
    val isIndeterminate: Boolean,
    val isTerminal: Boolean
)

internal fun shouldKeepSwarmScreenAwake(isSwarmRunning: Boolean, isBackgroundServiceActive: Boolean): Boolean =
    isSwarmRunning && !isBackgroundServiceActive

internal fun shouldPostBackgroundStatusNotification(canPostNotifications: Boolean, isAppInForeground: Boolean): Boolean =
    canPostNotifications && !isAppInForeground

internal fun buildPlanApprovalAlertNotificationModel(
    state: SwarmExecutionState
): SwarmBackgroundNotificationModel = SwarmBackgroundNotificationModel(
    title = "ZUNO Agent · Plan ready for approval",
    body = "Tap to review and approve the ${state.recipe.name.lowercase().replace('_', ' ')} plan so Swarm can continue.",
    progressTotal = 0,
    progressDone = 0,
    isIndeterminate = false,
    isTerminal = false
)

internal fun buildTimeoutNotificationModel(): SwarmBackgroundNotificationModel =
    SwarmBackgroundNotificationModel(
        title = "ZUNO Agent · Background time limit",
        body = "Stopped by Android background time limit. Tap to open ZUNO and retry.",
        progressTotal = 0,
        progressDone = 0,
        isIndeterminate = false,
        isTerminal = true
    )

internal fun isTerminalSwarmPhase(phase: SwarmExecutionPhase): Boolean =
    phase == SwarmExecutionPhase.COMPLETED ||
        phase == SwarmExecutionPhase.CANCELLED ||
        phase == SwarmExecutionPhase.FAILED ||
        phase == SwarmExecutionPhase.IDLE

internal fun buildSwarmNotificationModel(
    state: SwarmExecutionState
): SwarmBackgroundNotificationModel {
    val recipeLabel = when (state.recipe) {
        SwarmRecipe.DEEP_RESEARCH -> "Deep Analysis"
        SwarmRecipe.WAR_ROOM -> "War Room"
        SwarmRecipe.BEST_OF_N -> "Best-of-N"
        SwarmRecipe.CUSTOM_SQUAD -> state.customSquadName?.takeIf { it.isNotBlank() } ?: "Custom Squad"
        SwarmRecipe.MAP_REDUCE -> "Map-Reduce"
    }
    val total = state.lanes.size
    val done = state.lanes.count {
        it.status == SwarmLaneStatus.COMPLETED ||
            it.status == SwarmLaneStatus.SKIPPED ||
            it.status == SwarmLaneStatus.FAILED ||
            it.status == SwarmLaneStatus.FILTERED_SAFETY
    }
    val running = state.lanes.count { it.status == SwarmLaneStatus.RUNNING }
    val terminal = isTerminalSwarmPhase(state.phase)
    val title = when (state.phase) {
        SwarmExecutionPhase.COMPLETED -> "ZUNO Agent · $recipeLabel complete"
        SwarmExecutionPhase.CANCELLED -> "ZUNO Agent · $recipeLabel stopped"
        SwarmExecutionPhase.FAILED -> "ZUNO Agent · $recipeLabel failed"
        SwarmExecutionPhase.AWAITING_PLAN_APPROVAL -> "ZUNO Agent · Plan ready for review"
        else -> "ZUNO Agent · $recipeLabel"
    }
    val body = when (state.phase) {
        SwarmExecutionPhase.COMPLETED ->
            "${state.totalCalls} calls · ${state.totalTokens} tokens" +
                (if (state.hedgedWinCount > 0) " · ${state.hedgedWinCount} hedged" else "")
        SwarmExecutionPhase.FAILED ->
            state.errorMessage?.takeIf { it.isNotBlank() }?.take(120) ?: "Swarm run failed"
        SwarmExecutionPhase.CANCELLED -> "Run stopped"
        SwarmExecutionPhase.AWAITING_PLAN_APPROVAL -> "Open ZUNO to approve or edit the plan angles."
        else -> state.statusLabel.ifBlank { state.phase.name } +
            (if (total > 0) " · $done/$total lanes" + (if (running > 0) " ($running active)" else "") else "") +
            (if (state.hedgedWinCount > 0) " · ${state.hedgedWinCount} hedged" else "")
    }
    return SwarmBackgroundNotificationModel(
        title = title,
        body = body,
        progressDone = done,
        progressTotal = total,
        isIndeterminate = !terminal && total == 0,
        isTerminal = terminal
    )
}

internal object SwarmBackgroundRunBridge {
    private val lock = Any()
    private val _activeState = MutableStateFlow<SwarmExecutionState?>(null)
    val activeState: StateFlow<SwarmExecutionState?> = _activeState.asStateFlow()

    private var activeRunId: String? = null
    private var stopCallback: ((SwarmStopReason) -> Unit)? = null
    private val _isBackgroundServiceActive = MutableStateFlow(false)
    val isBackgroundServiceActive: StateFlow<Boolean> = _isBackgroundServiceActive.asStateFlow()
    private var appInForeground: Boolean = false
    private var activeConversationId: String? = null
    private var lastConversationId: String? = null

    fun onRunStarted(
        runId: String,
        initialState: SwarmExecutionState,
        onStopRequested: (SwarmStopReason) -> Unit,
        conversationId: String? = null
    ) {
        synchronized(lock) {
            activeRunId = runId
            stopCallback = onStopRequested
            _activeState.value = initialState
            _isBackgroundServiceActive.value = false
            activeConversationId = conversationId?.takeIf(String::isNotBlank)
            if (activeConversationId != null) lastConversationId = activeConversationId
        }
    }

    fun onStateChanged(runId: String, state: SwarmExecutionState) {
        synchronized(lock) {
            if (activeRunId == runId && state.phase != SwarmExecutionPhase.IDLE) _activeState.value = state
        }
    }

    fun onRunFinished(runId: String, finalState: SwarmExecutionState? = null) {
        synchronized(lock) {
            if (activeRunId == runId) {
                _activeState.value = finalState
                activeRunId = null
                stopCallback = null
                activeConversationId = null
                _isBackgroundServiceActive.value = false
            }
        }
    }

    fun setConversationId(runId: String, conversationId: String?) {
        synchronized(lock) {
            if (activeRunId == runId && !conversationId.isNullOrBlank()) {
                activeConversationId = conversationId
                lastConversationId = conversationId
            }
        }
    }

    fun targetConversationId(): String? = synchronized(lock) { activeConversationId ?: lastConversationId }

    fun markStartRequested(runId: String) {
        synchronized(lock) {
            if (activeRunId == runId) _isBackgroundServiceActive.value = true
        }
    }

    fun markForegroundAttached() {
        synchronized(lock) {
            _isBackgroundServiceActive.value = activeRunId != null
        }
    }

    fun markForegroundDetached() {
        synchronized(lock) { _isBackgroundServiceActive.value = false }
    }

    fun setAppInForeground(inForeground: Boolean) {
        synchronized(lock) { appInForeground = inForeground }
    }

    fun isAppInForeground(): Boolean = synchronized(lock) { appInForeground }

    fun clearIfActive() {
        synchronized(lock) {
            activeRunId = null
            stopCallback = null
            activeConversationId = null
            _isBackgroundServiceActive.value = false
            _activeState.value = null
        }
    }

    fun hasActiveRun(): Boolean = synchronized(lock) { activeRunId != null }

    fun requestStop(reason: SwarmStopReason = SwarmStopReason.USER_STOP): Boolean {
        val callback = synchronized(lock) {
            stopCallback.also { stopCallback = null }
        } ?: return false
        runCatching { callback(reason) }
        return true
    }

    fun resetForTests() {
        synchronized(lock) {
            activeRunId = null
            stopCallback = null
            activeConversationId = null
            lastConversationId = null
            appInForeground = false
            _isBackgroundServiceActive.value = false
            _activeState.value = null
        }
    }
}

internal class SwarmForegroundService : Service() {
    companion object {
        const val CHANNEL_ID_PROGRESS = "zuno_swarm_progress"
        const val CHANNEL_ID_STATUS = "zuno_swarm_status"
        const val NOTIFICATION_ID_ONGOING = 4401
        const val NOTIFICATION_ID_COMPLETION = 4402
        const val ACTION_START_OR_SYNC = "com.ahmedbadr.myai.swarm.ACTION_START_OR_SYNC"
        const val ACTION_STOP_SWARM = "com.ahmedbadr.myai.swarm.ACTION_STOP_SWARM"
        const val EXTRA_CONVERSATION_ID = "com.ahmedbadr.myai.swarm.EXTRA_CONVERSATION_ID"

        fun canPostNotifications(context: Context): Boolean =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED

        fun startSafely(context: Context): Boolean {
            val intent = Intent(context, SwarmForegroundService::class.java)
                .setAction(ACTION_START_OR_SYNC)
            return runCatching {
                ContextCompat.startForegroundService(context, intent)
                true
            }.getOrDefault(false)
        }

        fun stopSafely(context: Context) {
            runCatching {
                context.getSystemService(NotificationManager::class.java)?.cancel(NOTIFICATION_ID_ONGOING)
                context.stopService(Intent(context, SwarmForegroundService::class.java))
            }
        }

        fun cancelStatusNotifications(context: Context) {
            runCatching { context.getSystemService(NotificationManager::class.java)?.cancel(NOTIFICATION_ID_COMPLETION) }
        }

        fun buildNotificationSettingsIntent(context: Context): Intent {
            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            } else {
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
            }
            return intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    @Volatile private var isStopping = false
    private var collectorJob: Job? = null
    private var lastRenderedModel: SwarmBackgroundNotificationModel? = null
    private var alertedPlanApprovalRunId: String? = null
    private val notificationManager: NotificationManager?
        get() = getSystemService(NotificationManager::class.java)

    private fun stopForegroundAndSelf(startId: Int? = null) {
        SwarmBackgroundRunBridge.markForegroundDetached()
        isStopping = true
        collectorJob?.cancel()
        collectorJob = null
        runCatching { ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE) }
        runCatching { notificationManager?.cancel(NOTIFICATION_ID_ONGOING) }
        if (startId != null) stopSelf(startId) else stopSelf()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            notificationManager?.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID_PROGRESS,
                    "Swarm progress",
                    NotificationManager.IMPORTANCE_LOW
                ).apply { setShowBadge(false) }
            )
            notificationManager?.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID_STATUS,
                    "Swarm status",
                    NotificationManager.IMPORTANCE_DEFAULT
                )
            )
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP_SWARM) {
            SwarmBackgroundRunBridge.requestStop(SwarmStopReason.USER_STOP)
            SwarmBackgroundRunBridge.markForegroundDetached()
            stopForegroundAndSelf(startId)
            return START_NOT_STICKY
        }

        notificationManager?.cancel(NOTIFICATION_ID_COMPLETION)
        alertedPlanApprovalRunId = null
        isStopping = false
        val model = SwarmBackgroundRunBridge.activeState.value
            ?.let(::buildSwarmNotificationModel)
            ?: SwarmBackgroundNotificationModel(
                "ZUNO Agent",
                "Running Swarm in background...",
                0,
                0,
                isIndeterminate = true,
                isTerminal = false
            )
        val notification = buildOngoingNotification(model)
        val foregroundStarted = runCatching {
            val fgType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            } else {
                0
            }
            ServiceCompat.startForeground(this, NOTIFICATION_ID_ONGOING, notification, fgType)
            lastRenderedModel = model
        }.isSuccess
        if (!foregroundStarted) {
            SwarmBackgroundRunBridge.markForegroundDetached()
            stopSelf(startId)
            return START_NOT_STICKY
        }
        SwarmBackgroundRunBridge.markForegroundAttached()

        if (!SwarmBackgroundRunBridge.hasActiveRun()) {
            val finishedState = SwarmBackgroundRunBridge.activeState.value
            if (finishedState != null &&
                (finishedState.phase == SwarmExecutionPhase.COMPLETED ||
                    finishedState.phase == SwarmExecutionPhase.FAILED)
            ) {
                maybePostStatusNotification(buildSwarmNotificationModel(finishedState))
            }
            stopForegroundAndSelf(startId)
            return START_NOT_STICKY
        }
        ensureStateCollector()
        return START_NOT_STICKY
    }

    private fun maybePostStatusNotification(model: SwarmBackgroundNotificationModel) {
        if (shouldPostBackgroundStatusNotification(
                canPostNotifications(this),
                SwarmBackgroundRunBridge.isAppInForeground()
            )
        ) {
            notificationManager?.notify(NOTIFICATION_ID_COMPLETION, buildCompletionNotification(model))
        }
    }

    private fun ensureStateCollector() {
        if (isStopping || collectorJob?.isActive == true) return
        collectorJob = serviceScope.launch {
            SwarmBackgroundRunBridge.activeState.collect { state ->
                if (isStopping) return@collect
                if (state == null) {
                    stopForegroundAndSelf()
                    return@collect
                }
                if (state.phase == SwarmExecutionPhase.IDLE && SwarmBackgroundRunBridge.hasActiveRun()) {
                    return@collect
                }
                val rendered = buildSwarmNotificationModel(state)
                if (rendered.isTerminal) {
                    if (state.phase == SwarmExecutionPhase.COMPLETED ||
                        state.phase == SwarmExecutionPhase.FAILED
                    ) {
                        maybePostStatusNotification(rendered)
                    }
                    stopForegroundAndSelf()
                } else if (!isStopping && SwarmBackgroundRunBridge.hasActiveRun()) {
                    if (state.phase == SwarmExecutionPhase.AWAITING_PLAN_APPROVAL) {
                        if (alertedPlanApprovalRunId != state.runId) {
                            alertedPlanApprovalRunId = state.runId
                            maybePostStatusNotification(buildPlanApprovalAlertNotificationModel(state))
                        }
                    } else if (alertedPlanApprovalRunId == state.runId) {
                        alertedPlanApprovalRunId = null
                        notificationManager?.cancel(NOTIFICATION_ID_COMPLETION)
                    }
                    if (rendered != lastRenderedModel) {
                        lastRenderedModel = rendered
                        if (canPostNotifications(this@SwarmForegroundService)) {
                            notificationManager?.notify(
                                NOTIFICATION_ID_ONGOING,
                                buildOngoingNotification(rendered)
                            )
                        }
                    }
                }
            }
        }
    }

    private fun buildOngoingNotification(model: SwarmBackgroundNotificationModel): Notification {
        val builder = androidx.core.app.NotificationCompat.Builder(this, CHANNEL_ID_PROGRESS)
            .setSmallIcon(R.drawable.ic_zuno_tile)
            .setContentTitle(model.title)
            .setContentText(model.body)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setContentIntent(openMainActivityPendingIntent())
            .addAction(0, "Stop", stopSwarmPendingIntent())
        if (!model.isTerminal) {
            builder.setProgress(
                model.progressTotal,
                model.progressDone.coerceAtMost(model.progressTotal),
                model.isIndeterminate
            )
        }
        return builder.build()
    }

    private fun buildCompletionNotification(model: SwarmBackgroundNotificationModel): Notification =
        androidx.core.app.NotificationCompat.Builder(this, CHANNEL_ID_STATUS)
            .setSmallIcon(R.drawable.ic_zuno_tile)
            .setContentTitle(model.title)
            .setContentText(model.body)
            .setAutoCancel(true)
            .setContentIntent(openMainActivityPendingIntent())
            .build()

    private fun openMainActivityPendingIntent(): PendingIntent {
        val intent = Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        SwarmBackgroundRunBridge.targetConversationId()?.takeIf(String::isNotBlank)?.let {
            intent.putExtra(EXTRA_CONVERSATION_ID, it)
        }
        return PendingIntent.getActivity(
            this,
            4403,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun stopSwarmPendingIntent(): PendingIntent {
        val intent = Intent(this, SwarmForegroundService::class.java).setAction(ACTION_STOP_SWARM)
        return PendingIntent.getService(
            this,
            4404,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun handleTimeout(startId: Int) {
        SwarmBackgroundRunBridge.requestStop(SwarmStopReason.BACKGROUND_TIMEOUT)
        maybePostStatusNotification(buildTimeoutNotificationModel())
        stopForegroundAndSelf(startId)
    }

    override fun onTimeout(startId: Int) {
        handleTimeout(startId)
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        handleTimeout(startId)
    }

    override fun onDestroy() {
        SwarmBackgroundRunBridge.markForegroundDetached()
        isStopping = true
        collectorJob?.cancel()
        serviceScope.cancel()
        runCatching { notificationManager?.cancel(NOTIFICATION_ID_ONGOING) }
        super.onDestroy()
    }
}
