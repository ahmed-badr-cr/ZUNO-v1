package com.ahmedbadr.myai.app

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.ahmedbadr.myai.gemini.ModelCapabilityRegistry
import com.ahmedbadr.myai.gemini.ModelSafetySetting
import com.ahmedbadr.myai.swarm.CustomSquad
import com.ahmedbadr.myai.swarm.SwarmConfig
import com.ahmedbadr.myai.swarm.SwarmExtractedDocument
import com.ahmedbadr.myai.swarm.SwarmPreflightReadiness
import com.ahmedbadr.myai.swarm.SwarmRunTrace
import com.ahmedbadr.myai.swarm.builtInCustomSquads
import com.ahmedbadr.myai.swarm.toSwarmModelDescriptor
import kotlinx.coroutines.flow.MutableStateFlow

@Stable
internal class SwarmAgentUiState {
    val availableSwarmModels = ModelCapabilityRegistry.chatModels.map { it.toSwarmModelDescriptor() }
    var swarmConfig by mutableStateOf(SwarmConfig())
    var agentAttachedDocuments by mutableStateOf<List<SwarmExtractedDocument>>(emptyList())
    var isExtractingAgentDocument by mutableStateOf(false)
    var agentDocumentError by mutableStateOf<String?>(null)
    var customSquads by mutableStateOf<List<CustomSquad>>(builtInCustomSquads())
    var showCustomSquadsSheet by mutableStateOf(false)
    var editingCustomSquad by mutableStateOf<CustomSquad?>(null)
    val swarmConfigPersistFlow = MutableStateFlow<SwarmConfig?>(null)
    var isMutatingCustomSquad by mutableStateOf(false)
    var showCustomSquadEditor by mutableStateOf(false)
    val activeCustomSquad: CustomSquad
        get() = customSquads.firstOrNull { it.id == swarmConfig.selectedCustomSquadId }
            ?: customSquads.firstOrNull()
            ?: builtInCustomSquads().first()
    var customAgentSafetySettings by mutableStateOf<List<ModelSafetySetting>>(emptyList())
    var showAgentSettingsSheet by mutableStateOf(false)
    var inspectedSwarmTrace by mutableStateOf<SwarmRunTrace?>(null)
    var conversationSwarmTraces by mutableStateOf<Map<String, SwarmRunTrace>>(emptyMap())
    var escalateTargetMessageId by mutableStateOf<String?>(null)
    var pendingMarkdownSaveContent by mutableStateOf<String?>(null)
    var markdownExportLoading by mutableStateOf(false)
    var swarmNotificationWarning by mutableStateOf<String?>(null)
    var swarmReadyKeysCount by mutableStateOf(0)
    var swarmReadiness by mutableStateOf<SwarmPreflightReadiness?>(null)
}
