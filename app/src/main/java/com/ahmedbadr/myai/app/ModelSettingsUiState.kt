package com.ahmedbadr.myai.app

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.ahmedbadr.myai.PoolAccountHealthUi
import com.ahmedbadr.myai.PoolAggregateUsageSummary
import com.ahmedbadr.myai.gemini.ModelGenerationSettings
import com.ahmedbadr.myai.gemini.ModelSafetySetting
import com.ahmedbadr.myai.gemini.ModelUsageSnapshot

@Stable
internal class PoolHealthUiHolder {
    var poolHealthRefreshTrigger by mutableStateOf(0)
    var selectedUsageSnapshot by mutableStateOf<ModelUsageSnapshot?>(null)
    var poolUsageSummary by mutableStateOf<PoolAggregateUsageSummary?>(null)
    var poolHealthAccounts by mutableStateOf<List<PoolAccountHealthUi>>(emptyList())
    var poolHealthNowMillis by mutableStateOf(System.currentTimeMillis())
    var showDiscardModelChangesDialog by mutableStateOf(false)
}

@Stable
internal class ModelSettingsFormState(initial: ModelGenerationSettings) {
    var thinkingLevel by mutableStateOf(initial.thinkingLevel)
    var maxOutputTokensText by mutableStateOf(initial.maxOutputTokens.toString())
    var temperatureText by mutableStateOf(initial.temperature?.toString().orEmpty())
    var topPText by mutableStateOf(initial.topP?.toString().orEmpty())
    var topKText by mutableStateOf(initial.topK?.toString().orEmpty())
    var systemInstructionText by mutableStateOf(initial.systemInstruction)
    var stopSequencesText by mutableStateOf(initial.stopSequences.joinToString("\n"))
    var seedText by mutableStateOf(initial.seed?.toString().orEmpty())
    var presencePenaltyText by mutableStateOf(initial.presencePenalty?.toString().orEmpty())
    var frequencyPenaltyText by mutableStateOf(initial.frequencyPenalty?.toString().orEmpty())
    var thinkingBudgetText by mutableStateOf(initial.thinkingBudget?.toString().orEmpty())
    var includeThoughts by mutableStateOf(initial.includeThoughts)
    var creativity by mutableStateOf(initial.creativity)
    var safetySettings by mutableStateOf(initial.safetySettings)
}
