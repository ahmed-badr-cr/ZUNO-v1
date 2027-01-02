package com.ahmedbadr.myai.app

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Stable
import com.ahmedbadr.myai.ContextCheckpointStore
import com.ahmedbadr.myai.TtsAudioPlayer
import com.ahmedbadr.myai.data.local.MyAiDatabase
import com.ahmedbadr.myai.data.repository.LocalDataRepository
import com.ahmedbadr.myai.data.repository.MemorySuggestionGenerator
import com.ahmedbadr.myai.data.repository.SecureApiAccountRepository
import com.ahmedbadr.myai.gemini.GeminiAudioUnderstandingClient
import com.ahmedbadr.myai.gemini.GeminiChatRepository
import com.ahmedbadr.myai.gemini.GeminiDocumentAttachmentStore
import com.ahmedbadr.myai.gemini.GeminiImageAttachmentStore
import com.ahmedbadr.myai.gemini.GeminiLiveTranscriptionClient
import com.ahmedbadr.myai.gemini.GeminiLiveVoiceClient
import com.ahmedbadr.myai.gemini.GeminiTranscriptionClient
import com.ahmedbadr.myai.gemini.GeminiTtsClient
import com.ahmedbadr.myai.gemini.ModelUsageTracker
import com.ahmedbadr.myai.gemini.SmartApiPool
import com.ahmedbadr.myai.security.ApiKeyVault
import com.ahmedbadr.myai.swarm.CustomSquadStore
import com.ahmedbadr.myai.swarm.SwarmBlackBoxStore
import com.ahmedbadr.myai.swarm.SwarmPendingRetryStore
import com.ahmedbadr.myai.swarm.SwarmPreferencesStore

@Stable
internal class ZunoAppContainer(context: Context) {
    val database: MyAiDatabase = MyAiDatabase.getInstance(context)
    val localData: LocalDataRepository = LocalDataRepository(database)
    val accountRepository: SecureApiAccountRepository = SecureApiAccountRepository(database, ApiKeyVault(context))
    val usageTracker: ModelUsageTracker = ModelUsageTracker(context)
    val smartApiPool: SmartApiPool = SmartApiPool(context)
    val imageStore: GeminiImageAttachmentStore = GeminiImageAttachmentStore(context)
    val documentStore: GeminiDocumentAttachmentStore = GeminiDocumentAttachmentStore(context)
    val contextCheckpointStore: ContextCheckpointStore = ContextCheckpointStore(context)
    val chatRepository: GeminiChatRepository = GeminiChatRepository(localData, accountRepository, usageTracker, imageStore = imageStore, apiPool = smartApiPool, documentStore = documentStore, contextCheckpointStore = contextCheckpointStore)
    val transcriptionClient: GeminiTranscriptionClient = GeminiTranscriptionClient()
    val audioUnderstandingClient: GeminiAudioUnderstandingClient = GeminiAudioUnderstandingClient()
    val ttsClient: GeminiTtsClient = GeminiTtsClient()
    val liveTranscriptionClient: GeminiLiveTranscriptionClient = GeminiLiveTranscriptionClient()
    val liveVoiceClient: GeminiLiveVoiceClient = GeminiLiveVoiceClient(context)
    val ttsPlayer: TtsAudioPlayer = TtsAudioPlayer(context)
    val conversationPreferences: SharedPreferences = context.getSharedPreferences("my_ai_preferences", 0)
    val memorySuggestionGenerator: MemorySuggestionGenerator = MemorySuggestionGenerator()
    val swarmPreferencesStore: SwarmPreferencesStore = SwarmPreferencesStore(context)
    val swarmBlackBoxStore: SwarmBlackBoxStore = SwarmBlackBoxStore(context)
    val customSquadStore: CustomSquadStore = CustomSquadStore(context)
    val swarmPendingRetryStore: SwarmPendingRetryStore = SwarmPendingRetryStore(context)
}
