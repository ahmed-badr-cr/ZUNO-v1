package com.ahmedbadr.myai.gemini

import com.ahmedbadr.myai.RetryContext
import com.ahmedbadr.myai.security.ApiKeyVault
import kotlinx.coroutines.CancellationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GeminiChatRepositoryPolicyTest {
    @Test
    fun skipsOnlyMissingOrCorruptStoredCredentials() {
        assertTrue(
            isRecoverableApiKeyReadFailure(
                ApiKeyVault.MissingApiKeyException("missing")
            )
        )
        assertTrue(
            isRecoverableApiKeyReadFailure(
                ApiKeyVault.CorruptApiKeyException("corrupt")
            )
        )
    }

    @Test
    fun doesNotTreatCancellationOrUnrelatedFailuresAsCredentialRotation() {
        assertFalse(isRecoverableApiKeyReadFailure(CancellationException("cancelled")))
        assertFalse(isRecoverableApiKeyReadFailure(NoSuchElementException("account missing")))
        assertFalse(isRecoverableApiKeyReadFailure(IllegalArgumentException("invalid account reference")))
        assertFalse(isRecoverableApiKeyReadFailure(IllegalStateException("database unavailable")))
        assertFalse(isRecoverableApiKeyReadFailure(IllegalStateException("unexpected failure")))
    }
    @Test
    fun retryContextDefaultsPersistedUserTurnAndPreservesFlagsOnCopy() {
        val flags = ChatFeatureFlags(
            googleSearchEnabled = true,
            urlContextEnabled = true,
            youtubeUnderstandingEnabled = true
        )
        val context = RetryContext(
            conversationId = "conversation",
            accountId = "account",
            modelId = "gemini-3.5-flash-lite",
            message = "retry this",
            settings = ModelCapabilityRegistry.defaultSettings("gemini-3.5-flash-lite"),
            featureFlags = flags
        )

        assertTrue(context.userMessagePersisted)
        val earlyFailure = context.copy(userMessagePersisted = false)
        assertFalse(earlyFailure.userMessagePersisted)
        assertEquals(flags, earlyFailure.featureFlags)
        assertEquals(flags, context.copy(message = "edited").featureFlags)
    }

    @Test
    fun groundingMetadataEncodesAndDecodesForPartialMessagePersistence() {
        val metadata = GeminiGroundingMetadata(
            sources = listOf(
                GroundingSource(
                    title = "Gemini documentation",
                    uri = "https://ai.google.dev/gemini-api/docs",
                    kind = GroundingSourceKind.WEB_SEARCH
                )
            ),
            searchQueries = listOf("Gemini API streaming")
        )

        val encoded = GeminiGroundingMetadata.encodeForMessageMetadata(metadata)
        assertNotNull(encoded)
        assertEquals(metadata, GeminiGroundingMetadata.decodeFromMessageMetadata(encoded))
        assertNull(GeminiGroundingMetadata.encodeForMessageMetadata(null))
    }

}
