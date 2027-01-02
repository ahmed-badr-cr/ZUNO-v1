package com.ahmedbadr.myai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ZunoFatalCrashLoggerTest {

    @Test
    fun formatReportIncludesVerifyErrorCauseSuppressedStackAndLogcat() {
        val failure = VerifyError("ART rejected class verification")
        failure.initCause(IllegalStateException("nested linkage failure"))
        failure.addSuppressed(IllegalArgumentException("suppressed diagnostic"))

        val report = formatFatalCrashReport(
            threadName = "main",
            isMainThread = true,
            throwable = failure,
            timestampUtc = "2027-01-02T12:00:00Z",
            appVersion = "1.2.3 (42)",
            deviceSummary = "Example Device; Android 14 (SDK 34); ABI arm64-v8a",
            logcatTail = "FATAL EXCEPTION: main"
        )

        assertTrue(report.contains("Throwable[0]: java.lang.VerifyError"))
        assertTrue(report.contains("Message[0]: ART rejected class verification"))
        assertTrue(report.contains("LocalizedMessage[0]: ART rejected class verification"))
        assertTrue(report.contains("Throwable[1]: java.lang.IllegalStateException"))
        assertTrue(report.contains("Message[1]: nested linkage failure"))
        assertTrue(report.contains("Suppressed[0.0]: java.lang.IllegalArgumentException: suppressed diagnostic"))
        assertTrue(report.contains("--- STACK TRACE ---"))
        assertTrue(report.contains("java.lang.VerifyError: ART rejected class verification"))
        assertTrue(report.contains("--- LOGCAT TAIL ---"))
        assertTrue(report.contains("FATAL EXCEPTION: main"))
        assertTrue(report.contains("MainThread=true"))
    }

    @Test
    fun redactsProviderAndBearerSecretsButPreservesDiagnostics() {
        val input = "VerifyError: verifier detail at Example.kt:17 " +
            "AIzaSyA12345678901234567890 sk-1234567890abcdef " +
            "Authorization: authorizationSecretValue123 Bearer bearerSecretValue123 " +
            "x-goog-api-key: googleSecretValue123 " +
            "https://example.test/path?key=querySecretValue123"

        val redacted = redactCrashReportSecrets(input)

        assertFalse(redacted.contains("AIzaSyA12345678901234567890"))
        assertFalse(redacted.contains("sk-1234567890abcdef"))
        assertFalse(redacted.contains("bearerSecretValue123"))
        assertFalse(redacted.contains("authorizationSecretValue123"))
        assertFalse(redacted.contains("googleSecretValue123"))
        assertFalse(redacted.contains("querySecretValue123"))
        assertTrue(redacted.contains("VerifyError: verifier detail at Example.kt:17"))
        assertTrue(redacted.contains("[REDACTED_KEY]"))
        assertTrue(redacted.contains("Bearer [REDACTED]"))
        assertTrue(redacted.contains("x-goog-api-key: [REDACTED]"))
        assertTrue(redacted.contains("?key=[REDACTED]"))
    }

    @Test
    fun causeTraversalIsCycleSafeAndBoundedToEightLevels() {
        val first = LinkedCause("first")
        val second = LinkedCause("second")
        first.next = second
        second.next = first

        val report = formatFatalCrashReport(
            threadName = "worker",
            isMainThread = false,
            throwable = first,
            timestampUtc = "2027-01-02T12:00:00Z",
            appVersion = "test",
            deviceSummary = "test-device",
            logcatTail = null
        )

        assertTrue(report.contains("Message[0]: first"))
        assertTrue(report.contains("Message[1]: second"))
        assertEquals(1, Regex("Throwable\\[0\\]:").findAll(report).count())
        assertEquals(1, Regex("Throwable\\[1\\]:").findAll(report).count())
        assertFalse(report.contains("Throwable[2]:"))
    }

    @Test
    fun filterLogcatLinesForPidKeepsOnlyCurrentProcessAndDropsBanners() {
        val raw = """
            12-31 09:36:40.456 28645 28645 E AndroidRuntime: FATAL EXCEPTION: main
            --------- beginning of crash
            01-02 13:45:08.100 31022 31022 E AndroidRuntime: FATAL EXCEPTION: main
            01-02 13:45:08.101 31022 31030 W Zuno: current process warning
            01-02 13:45:08.102 28645 28645 E AndroidRuntime: stale crash detail
        """.trimIndent()

        val filtered = filterLogcatLinesForPid(raw, 31022)

        assertTrue(filtered.contains("31022 31022 E AndroidRuntime"))
        assertTrue(filtered.contains("31022 31030 W Zuno"))
        assertFalse(filtered.contains("28645"))
        assertFalse(filtered.contains("beginning of crash"))
        assertEquals(2, filtered.lines().size)
    }

    @Test
    fun filterLogcatLinesForPidReturnsEmptyWhenNoPidMatches() {
        val raw = """
            12-31 09:36:40.456 28645 28645 E AndroidRuntime: old crash
            --------- beginning of crash
        """.trimIndent()

        assertEquals("", filterLogcatLinesForPid(raw, 31022))
    }

    private class LinkedCause(message: String) : RuntimeException(message) {
        var next: Throwable? = null
        override val cause: Throwable? get() = next
    }
}
