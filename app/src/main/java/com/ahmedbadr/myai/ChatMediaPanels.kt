package com.ahmedbadr.myai

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ahmedbadr.myai.gemini.GeminiAudioUnderstandingClient
import com.ahmedbadr.myai.gemini.GeminiDocumentAttachmentStore
import com.ahmedbadr.myai.gemini.GeminiImageAttachmentStore
import com.ahmedbadr.myai.gemini.ModelCapability
import com.ahmedbadr.myai.gemini.StoredGeminiDocument
import com.ahmedbadr.myai.gemini.StoredGeminiImage
import com.ahmedbadr.myai.gemini.VoiceStatus
import com.ahmedbadr.myai.ui.components.ZunoCard
import com.ahmedbadr.myai.ui.components.ZunoDestructiveButton
import com.ahmedbadr.myai.ui.components.ZunoPrimaryButton
import com.ahmedbadr.myai.ui.components.ZunoTonalButton
import com.ahmedbadr.myai.ui.theme.ZunoDesignTokens
import com.ahmedbadr.myai.ui.theme.tabularNums

internal fun formatAudioInstructionCounter(length: Int, maxChars: Int = GeminiAudioUnderstandingClient.MAX_INSTRUCTION_CHARS): String {
    val safeLength = length.coerceAtLeast(0)
    val safeMax = maxChars.coerceAtLeast(1)
    return "$safeLength/$safeMax"
}

internal fun appendLiveTranscript(current: String, next: String): String {
    if (next.isBlank()) return current
    return if (current.isBlank()) next else "$current\n$next"
}

/**
 * UI state to discard when Live Voice cannot proceed to session startup.
 * This does not represent or stop an already-started voice session.
 */
data class LiveVoiceLaunchState(
    val isConnecting: Boolean,
    val conversationId: String?
) {
    fun afterForegroundExit(): LiveVoiceLaunchState =
        copy(isConnecting = false, conversationId = null)
}

@Composable
private fun ZunoPanelCard(
    highlighted: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val borderColor by animateColorAsState(
        targetValue = if (highlighted) MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
        else ZunoDesignTokens.SubtleBorder,
        animationSpec = tween(180),
        label = "zunoPanelCardBorder"
    )
    ZunoCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        borderColor = borderColor,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp),
        verticalSpacing = 8.dp,
        content = content
    )
}

@Composable
internal fun SelectedImagesPanel(
    selectedImages: List<StoredGeminiImage>,
    imageStore: GeminiImageAttachmentStore,
    onRemoveImage: (Int, StoredGeminiImage) -> Unit
) {
    var previewImage by remember { mutableStateOf<StoredGeminiImage?>(null) }
    if (selectedImages.isNotEmpty()) {
        ZunoPanelCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text("Images to send (${selectedImages.size})", style = MaterialTheme.typography.titleSmall)
            }
            val scrollState = rememberScrollState()
            val fadeColor = MaterialTheme.colorScheme.surfaceContainerLow
            Box(Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(scrollState),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    selectedImages.forEachIndexed { index, image ->
                        Box(modifier = Modifier.size(width = 76.dp, height = 76.dp)) {
                            Surface(
                                onClick = { previewImage = image },
                                modifier = Modifier.fillMaxSize(),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, ZunoDesignTokens.SubtleBorder)
                            ) {
                                ImageAttachmentThumbnail(image, imageStore, size = 76.dp, cornerRadius = 14.dp)
                            }
                            Surface(
                                modifier = Modifier.align(Alignment.BottomStart).padding(4.dp),
                                shape = ZunoDesignTokens.PillShape,
                                color = Color.Black.copy(alpha = 0.68f)
                            ) {
                                Text(
                                    formatBytes(image.sizeBytes),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                    style = MaterialTheme.typography.labelSmall.tabularNums(),
                                    color = Color.White,
                                    maxLines = 1
                                )
                            }
                            IconButton(
                                onClick = { onRemoveImage(index, image) },
                                modifier = Modifier.align(Alignment.TopEnd).minimumInteractiveComponentSize().size(38.dp)
                            ) {
                                Surface(
                                    modifier = Modifier.size(22.dp),
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.68f)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Remove image", modifier = Modifier.size(14.dp), tint = Color.White)
                                    }
                                }
                            }
                        }
                    }
                }
                if (scrollState.canScrollBackward) {
                    Box(Modifier.align(Alignment.CenterStart).width(16.dp).fillMaxHeight()
                        .background(Brush.horizontalGradient(listOf(fadeColor, Color.Transparent))))
                }
                if (scrollState.canScrollForward) {
                    Box(Modifier.align(Alignment.CenterEnd).width(16.dp).fillMaxHeight()
                        .background(Brush.horizontalGradient(listOf(Color.Transparent, fadeColor))))
                }
            }
        }
    }
    previewImage?.let { preview ->
        ImageAttachmentLightboxDialog(image = preview, imageStore = imageStore, onDismiss = { previewImage = null })
    }
}


@Composable
internal fun SelectedDocumentsPanel(
    selectedDocuments: List<StoredGeminiDocument>,
    capability: ModelCapability,
    onRemoveDocument: (Int, StoredGeminiDocument) -> Unit
) {
    if (selectedDocuments.isNotEmpty()) {
        ZunoPanelCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text("Documents to send (${selectedDocuments.size})", style = MaterialTheme.typography.titleSmall)
            }
            selectedDocuments.forEachIndexed { index, doc ->
                val supported = GeminiDocumentAttachmentStore.isSupportedByCapability(doc, capability)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        modifier = Modifier.size(width = 44.dp, height = 36.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = if (supported) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f),
                        border = if (supported) null else BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                doc.category.badgeLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (supported) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        Text(doc.displayName, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(formatBytes(doc.sizeBytes), style = MaterialTheme.typography.bodySmall.tabularNums(), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (!supported) {
                            Text(
                                "Not supported by ${capability.displayName} — switch model or remove",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    IconButton(
                        modifier = Modifier.minimumInteractiveComponentSize().size(40.dp),
                        onClick = { onRemoveDocument(index, doc) }
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Remove document", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
internal fun SelectedAudioPanel(
    selectedAudioFile: AudioFileSelection?,
    audioInstruction: String,
    isTranscribing: Boolean,
    isAnalyzingAudio: Boolean,
    isSending: Boolean,
    isLiveVoiceConnecting: Boolean,
    hasLiveVoiceSession: Boolean,
    hasSelectedAccount: Boolean,
    audioAnalysisError: String?,
    audioAnalysisResult: String?,
    onAudioInstructionChange: (String) -> Unit,
    onTranscribe: () -> Unit,
    onAnalyze: () -> Unit,
    onRemoveAudio: () -> Unit,
    onAddAnalysisToChat: (String) -> Unit,
    onDiscardAnalysis: () -> Unit,
    onDismissAudioAnalysisError: () -> Unit = {}
) {
    val audioBusy = isTranscribing || isAnalyzingAudio
    val audioStatus = if (isTranscribing) {
        "Uploading audio and transcribing with Gemini Transcribe 1..."
    } else {
        "Uploading audio and analyzing with Gemini 3.5 Flash-Lite..."
    }
    if (selectedAudioFile != null) {
        val audioFile = selectedAudioFile
        ZunoPanelCard(highlighted = audioBusy) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.AudioFile, contentDescription = null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(audioFile.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${formatBytes(audioFile.size)} · ${audioFile.mimeType} · up to 8 hours",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    modifier = Modifier.minimumInteractiveComponentSize().size(40.dp),
                    enabled = !audioBusy,
                    onClick = onRemoveAudio
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Remove audio", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            OutlinedTextField(
                value = audioInstruction,
                onValueChange = { onAudioInstructionChange(it.take(GeminiAudioUnderstandingClient.MAX_INSTRUCTION_CHARS)) },
                modifier = Modifier.fillMaxWidth(),
                enabled = !isAnalyzingAudio && !isTranscribing && !hasLiveVoiceSession && !isLiveVoiceConnecting,
                shape = RoundedCornerShape(14.dp),
                colors = zunoOutlinedTextFieldColors(),
                label = { Text("What should ZUNO do with this audio?") },
                textStyle = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content),
                supportingText = {
                    if (audioInstruction.isNotEmpty()) {
                        Text(
                            formatAudioInstructionCounter(audioInstruction.length, GeminiAudioUnderstandingClient.MAX_INSTRUCTION_CHARS),
                            modifier = Modifier.fillMaxWidth(),
                            style = MaterialTheme.typography.labelSmall.tabularNums(),
                            textAlign = androidx.compose.ui.text.style.TextAlign.End
                        )
                    } else {
                        Text("Ask a question, request a summary, translation, or key points.")
                    }
                },
                maxLines = 3
            )
            if (audioBusy) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.primary)
                    Text(audioStatus, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ZunoPrimaryButton(
                    text = "Transcribe",
                    icon = Icons.Rounded.Description,
                    enabled = hasSelectedAccount && !audioBusy && !isSending && !hasLiveVoiceSession && !isLiveVoiceConnecting,
                    onClick = onTranscribe
                )
                ZunoTonalButton(
                    text = "Analyze audio",
                    icon = Icons.Rounded.AutoAwesome,
                    enabled = hasSelectedAccount && !audioBusy && !isSending && !hasLiveVoiceSession && !isLiveVoiceConnecting && audioInstruction.isNotBlank(),
                    onClick = onAnalyze
                )
            }
        }
    } else if (audioBusy) {
        ZunoPanelCard(highlighted = true) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.primary)
                Text(audioStatus, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
    audioAnalysisError?.let { ZunoStatusBanner(message = it, tone = ZunoBannerTone.ERROR, onDismiss = onDismissAudioAnalysisError) }
    audioAnalysisResult?.let { result ->
        ZunoPanelCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text("Audio analysis", style = MaterialTheme.typography.titleSmall)
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, ZunoDesignTokens.SubtleBorder)
            ) {
                Box(Modifier.fillMaxWidth().heightIn(max = 220.dp)
                    .verticalScroll(rememberScrollState()).padding(10.dp)) {
                    SelectionContainer {
                        Text(
                            result,
                            style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Content),
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ZunoPrimaryButton(
                    text = "Add to chat",
                    icon = Icons.Rounded.Add,
                    enabled = !isSending,
                    onClick = { onAddAnalysisToChat(result) }
                )
                TextButton(onClick = onDiscardAnalysis, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant)) {
                    Text("Discard")
                }
            }
        }
    }
}

internal fun formatLiveVoiceContextBadge(messageCount: Int): String {
    val safe = messageCount.coerceAtLeast(0)
    return if (safe == 1) "Chat context · 1 msg" else "Chat context · $safe msgs"
}

@Composable
private fun LiveMediaPulseDot(color: Color) {
    val transition = rememberInfiniteTransition(label = "liveMediaPulse")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(850), RepeatMode.Reverse),
        label = "liveMediaPulseAlpha"
    )
    Box(Modifier.size(7.dp).alpha(alpha).background(color, CircleShape))
}

@Composable
internal fun LiveTranscriptionPanel(
    hasLiveSession: Boolean,
    liveTranscript: String,
    liveTranscriptionError: String?,
    liveTranscriptionDiagnostic: String?,
    isLiveConnecting: Boolean,
    isLiveTranscribing: Boolean,
    liveLanguageCode: String?,
    liveInterim: String,
    isSending: Boolean,
    onStop: () -> Unit,
    onAddToChat: (String) -> Unit,
    onDiscard: () -> Unit,
    canReconnect: Boolean = false,
    onReconnect: () -> Unit = {}
) {
    if (hasLiveSession || isLiveConnecting || liveTranscript.isNotBlank() || liveTranscriptionError != null || liveTranscriptionDiagnostic != null) {
        ZunoPanelCard(highlighted = hasLiveSession) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val statusColor = when {
                    isLiveTranscribing -> MaterialTheme.colorScheme.error
                    isLiveConnecting -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                }
                if (isLiveTranscribing || isLiveConnecting) LiveMediaPulseDot(statusColor)
                else Box(Modifier.size(7.dp).background(statusColor, CircleShape))
                Spacer(Modifier.width(8.dp))
                Text("Live transcription", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                if (!hasLiveSession) {
                    IconButton(onClick = onDiscard, modifier = Modifier.minimumInteractiveComponentSize().size(40.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Dismiss transcription", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            when {
                isLiveConnecting -> Text("Connecting to Gemini Transcribe Live 1...", style = MaterialTheme.typography.bodySmall)
                isLiveTranscribing -> Text("Listening · Speak now · " + (liveLanguageCode ?: "detecting language"), style = MaterialTheme.typography.bodySmall)
                else -> Text("Stopped", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (liveInterim.isNotBlank() || liveTranscript.isNotBlank()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, ZunoDesignTokens.SubtleBorder)
                ) {
                    Box(Modifier.fillMaxWidth().heightIn(max = 180.dp).verticalScroll(rememberScrollState()).padding(10.dp)) {
                        val transcriptContent: @Composable () -> Unit = {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                liveTranscript.takeIf { it.isNotBlank() }?.let {
                                    Text(it, style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content), overflow = TextOverflow.Ellipsis)
                                }
                                liveInterim.takeIf { it.isNotBlank() }?.let {
                                    Text(
                                        it,
                                        style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content, fontStyle = FontStyle.Italic),
                                        color = MaterialTheme.colorScheme.secondary,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        if (!isLiveTranscribing && !isLiveConnecting) SelectionContainer { transcriptContent() }
                        else transcriptContent()
                    }
                }
            }
            liveTranscriptionDiagnostic?.let { diagnostic ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, ZunoDesignTokens.SubtleBorder)
                ) {
                    Text(
                        "Connection diagnostics: $diagnostic",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            liveTranscriptionError?.let {
                ZunoStatusBanner(
                    message = it,
                    tone = ZunoBannerTone.ERROR,
                    actionLabel = if (!hasLiveSession && !isLiveConnecting && canReconnect) "Reconnect" else null,
                    onAction = if (!hasLiveSession && !isLiveConnecting && canReconnect) onReconnect else null
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (hasLiveSession) ZunoDestructiveButton(text = "Stop", icon = Icons.Rounded.Stop, onClick = onStop)
                if (liveTranscript.isNotBlank() && !hasLiveSession) {
                    ZunoPrimaryButton(text = "Add to chat", icon = Icons.Rounded.Add, enabled = !isSending, onClick = { onAddToChat(liveTranscript) })
                    TextButton(onClick = onDiscard, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant)) {
                        Text("Discard")
                    }
                }
            }
        }
    }
}

@Composable
internal fun LiveVoicePanel(
    hasLiveVoiceSession: Boolean,
    liveVoiceInputText: String,
    liveVoiceAssistantText: String,
    liveVoiceError: String?,
    isLiveVoiceConnecting: Boolean,
    liveVoiceStatus: VoiceStatus,
    liveVoiceInputInterim: String,
    liveVoiceMuted: Boolean,
    onToggleMute: () -> Unit,
    onEndCall: () -> Unit,
    onDismiss: () -> Unit = {},
    attachedContextMessageCount: Int = 0,
    canReconnect: Boolean = false,
    onReconnect: () -> Unit = {}
) {
    if (hasLiveVoiceSession || isLiveVoiceConnecting || liveVoiceInputText.isNotBlank() || liveVoiceAssistantText.isNotBlank() || liveVoiceError != null) {
        ZunoPanelCard(highlighted = hasLiveVoiceSession) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val statusColor = when {
                    isLiveVoiceConnecting || liveVoiceStatus == VoiceStatus.CONNECTING || liveVoiceStatus == VoiceStatus.SPEAKING -> MaterialTheme.colorScheme.primary
                    liveVoiceStatus == VoiceStatus.LISTENING -> ZunoDesignTokens.StatusSuccess
                    liveVoiceStatus == VoiceStatus.MUTED -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                }
                if (liveVoiceStatus in setOf(VoiceStatus.LISTENING, VoiceStatus.SPEAKING, VoiceStatus.CONNECTING)) LiveMediaPulseDot(statusColor)
                else Box(Modifier.size(7.dp).background(statusColor, CircleShape))
                Spacer(Modifier.width(8.dp))
                Text("Live voice · Gemini 3.8 Live", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                if (!hasLiveVoiceSession) {
                    IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize().size(40.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Dismiss live voice", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (attachedContextMessageCount > 0) {
                Surface(
                    shape = ZunoDesignTokens.PillShape,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                ) {
                    Row(Modifier.padding(horizontal = 9.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = formatLiveVoiceContextBadge(attachedContextMessageCount),
                            style = MaterialTheme.typography.labelSmall.tabularNums(),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            Text(
                when {
                    isLiveVoiceConnecting || liveVoiceStatus == VoiceStatus.CONNECTING -> "Connecting..."
                    liveVoiceStatus == VoiceStatus.LISTENING -> "Listening · Speak naturally"
                    liveVoiceStatus == VoiceStatus.SPEAKING -> "Gemini is speaking"
                    liveVoiceStatus == VoiceStatus.MUTED -> "Microphone muted"
                    liveVoiceStatus == VoiceStatus.STOPPING -> "Ending call..."
                    else -> "Stopped"
                },
                style = MaterialTheme.typography.bodySmall
            )
            if (liveVoiceInputInterim.isNotBlank() || liveVoiceInputText.isNotBlank() || liveVoiceAssistantText.isNotBlank()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, ZunoDesignTokens.SubtleBorder)
                ) {
                    Box(Modifier.fillMaxWidth().heightIn(max = 180.dp).verticalScroll(rememberScrollState()).padding(10.dp)) {
                        val transcriptContent: @Composable () -> Unit = {
                            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                val hasUserTurn = liveVoiceInputText.isNotBlank() || liveVoiceInputInterim.isNotBlank()
                                val hasAssistantTurn = liveVoiceAssistantText.isNotBlank()
                                if (hasUserTurn) {
                                    Surface(shape = ZunoDesignTokens.PillShape, color = MaterialTheme.colorScheme.secondaryContainer) {
                                        Text("You", modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSecondaryContainer, fontWeight = FontWeight.SemiBold)
                                    }
                                    liveVoiceInputText.takeIf { it.isNotBlank() }?.let {
                                        Text(it.takeLast(900), style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content), overflow = TextOverflow.Ellipsis)
                                    }
                                    liveVoiceInputInterim.takeIf { it.isNotBlank() }?.let {
                                        Text(it, style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content, fontStyle = FontStyle.Italic), color = MaterialTheme.colorScheme.secondary, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                if (hasUserTurn && hasAssistantTurn) HorizontalDivider(color = ZunoDesignTokens.HairlineDivider)
                                if (hasAssistantTurn) {
                                    Surface(shape = ZunoDesignTokens.PillShape, color = MaterialTheme.colorScheme.primaryContainer) {
                                        Text("Gemini", modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.SemiBold)
                                    }
                                    Text(liveVoiceAssistantText.takeLast(900), style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content), overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                        if (!hasLiveVoiceSession && !isLiveVoiceConnecting) SelectionContainer { transcriptContent() }
                        else transcriptContent()
                    }
                }
            }
            liveVoiceError?.let {
                ZunoStatusBanner(
                    message = it,
                    tone = ZunoBannerTone.ERROR,
                    actionLabel = if (!hasLiveVoiceSession && !isLiveVoiceConnecting && canReconnect) "Reconnect" else null,
                    onAction = if (!hasLiveVoiceSession && !isLiveVoiceConnecting && canReconnect) onReconnect else null
                )
            }
            if (hasLiveVoiceSession) {
                val muteContainerColor by animateColorAsState(
                    targetValue = if (liveVoiceMuted) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f) else Color.Transparent,
                    animationSpec = tween(180), label = "liveVoiceMuteContainer"
                )
                val muteContentColor by animateColorAsState(
                    targetValue = if (liveVoiceMuted) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                    animationSpec = tween(180), label = "liveVoiceMuteContent"
                )
                val muteBorderColor by animateColorAsState(
                    targetValue = if (liveVoiceMuted) MaterialTheme.colorScheme.error.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant,
                    animationSpec = tween(180), label = "liveVoiceMuteBorder"
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onToggleMute,
                        shape = ZunoDesignTokens.PillShape,
                        border = BorderStroke(1.dp, muteBorderColor),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = muteContainerColor, contentColor = muteContentColor)
                    ) {
                        Icon(if (liveVoiceMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (liveVoiceMuted) "Unmute" else "Mute")
                    }
                    ZunoDestructiveButton(text = "End call", icon = Icons.Rounded.CallEnd, onClick = onEndCall)
                }
            }
        }
    }
}

@Composable
internal fun TranscriptionResultPanel(
    transcriptionError: String?,
    transcriptionResult: String?,
    isSending: Boolean,
    isTranscribing: Boolean,
    onAddToChat: (String) -> Unit,
    onDiscard: () -> Unit,
    onDismissTranscriptionError: () -> Unit = {}
) {
    transcriptionError?.let { ZunoStatusBanner(message = it, tone = ZunoBannerTone.ERROR, onDismiss = onDismissTranscriptionError) }
    transcriptionResult?.let { transcript ->
        ZunoPanelCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text("Transcription preview", style = MaterialTheme.typography.titleSmall)
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, ZunoDesignTokens.SubtleBorder)
            ) {
                Box(Modifier.fillMaxWidth().heightIn(max = 220.dp).verticalScroll(rememberScrollState()).padding(10.dp)) {
                    SelectionContainer {
                        Text(transcript, style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Content), overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ZunoPrimaryButton(text = "Add to chat", icon = Icons.Rounded.Add, enabled = !isSending && !isTranscribing, onClick = { onAddToChat(transcript) })
                TextButton(onClick = onDiscard, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant)) {
                    Text("Discard")
                }
            }
        }
    }
}
