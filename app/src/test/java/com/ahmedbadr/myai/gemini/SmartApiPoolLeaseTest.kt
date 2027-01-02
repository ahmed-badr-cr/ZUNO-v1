package com.ahmedbadr.myai.gemini

import com.ahmedbadr.myai.data.local.entity.ApiAccountEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private class LeaseTestKeyValueStore : PoolKeyValueStore {
    private val values = mutableMapOf<String, String>()

    override fun getBoolean(key: String, defaultValue: Boolean): Boolean =
        values[key]?.toBooleanStrictOrNull() ?: defaultValue

    override fun putBoolean(key: String, value: Boolean) {
        values[key] = value.toString()
    }

    override fun getString(key: String): String? = values[key]

    override fun putString(key: String, value: String) {
        values[key] = value
    }

    override fun putStringSync(key: String, value: String): Boolean {
        values[key] = value
        return true
    }

    override fun allKeys(): Set<String> = values.keys.toSet()

    override fun removeKeys(keys: Set<String>) {
        keys.forEach(values::remove)
    }
}

class SmartApiPoolLeaseTest {
    private class Fixture {
        var nowMillis = 1_000_000L
        val pool = SmartApiPool(LeaseTestKeyValueStore()) { nowMillis }

        fun account(id: String, default: Boolean = false) = ApiAccountEntity(
            id = id,
            accountLabel = "Account $id",
            projectLabel = "Project $id",
            secureKeyAlias = "alias-$id",
            isDefault = default,
            createdAt = 1L,
            updatedAt = 1L
        )

        fun usage(
            requestsToday: Int = 0,
            requestsLastMinute: Int = 0,
            tokensLastMinute: Long = 0L
        ) = ModelUsageSnapshot(
            requestsLastMinute = requestsLastMinute,
            requestsToday = requestsToday,
            tokensLastMinute = tokensLastMinute,
            tokensToday = 0L,
            hasTokenUsageData = true
        )
    }

    @Test
    fun acquireFairShareLeaseAssignsDistinctKeysAtomicallyAndReleasesOnFinish() {
        val fixture = Fixture()
        val modelId = "gemini-3.8-flash"
        val accounts = listOf(
            fixture.account("a"),
            fixture.account("b"),
            fixture.account("c")
        )

        val leases = accounts.mapIndexed { index, _ ->
            fixture.pool.acquireFairShareLease(
                accounts = accounts,
                modelId = modelId,
                agentId = "agent-$index",
                runId = "run-main"
            )!!
        }

        assertEquals(3, leases.map { it.account.id }.distinct().size)
        assertEquals(3, fixture.pool.activeLeaseCount(modelId))
        assertNull(
            fixture.pool.acquireFairShareLease(
                accounts, modelId, agentId = "agent-overflow", runId = "run-extra"
            )
        )

        assertTrue(fixture.pool.releaseLease(leases.first().lease.leaseId))
        assertEquals(2, fixture.pool.activeLeaseCount(modelId))
        val replacement = fixture.pool.acquireFairShareLease(
            accounts, modelId, agentId = "agent-replacement", runId = "run-main"
        )
        assertTrue(replacement != null)
        assertEquals(3, fixture.pool.activeLeaseCount(modelId))
        assertEquals(3, fixture.pool.releaseAllLeasesForRun("run-main"))
        assertEquals(0, fixture.pool.activeLeaseCount())
        assertFalse(fixture.pool.releaseLease(leases.first().lease.leaseId))
    }

    @Test
    fun acquireFairShareLeaseRespectsMinuteSaturationBeforeDailyUsage() {
        val fixture = Fixture()
        val modelId = "custom-model"
        val accountA = fixture.account("a")
        val accountB = fixture.account("b")
        val usage = mapOf(
            "a" to fixture.usage(requestsToday = 1, requestsLastMinute = 15),
            "b" to fixture.usage(requestsToday = 5)
        )

        val lease = fixture.pool.acquireFairShareLease(
            accounts = listOf(accountA, accountB),
            modelId = modelId,
            agentId = "agent",
            runId = "run",
            usageByAccountId = usage,
            dailyLimit = 20,
            rpmLimit = 15,
            tpmLimit = 250_000
        )

        assertEquals("b", lease?.account?.id)
    }

    @Test
    fun acquireFairShareLeaseRespectsLruAcrossSequentialCyclesIncludingSameMillisecond() {
        val fixture = Fixture()
        val modelId = "custom-model"
        val accounts = listOf(fixture.account("a"), fixture.account("b"))

        val first = fixture.pool.acquireFairShareLease(
            accounts, modelId, agentId = "agent-a", runId = "run-a"
        )!!
        assertEquals("a", first.account.id)
        fixture.pool.releaseLease(first.lease.leaseId)

        val second = fixture.pool.acquireFairShareLease(
            accounts,
            modelId,
            agentId = "agent-b",
            runId = "run-b",
            excludedAccountIds = setOf("a")
        )!!
        assertEquals("b", second.account.id)
        fixture.pool.releaseLease(second.lease.leaseId)

        val third = fixture.pool.acquireFairShareLease(
            accounts, modelId, agentId = "agent-c", runId = "run-c"
        )
        assertEquals("a", third?.account?.id)
    }

    @Test
    fun acquireFairShareLeaseExpiresStaleLeasesAfterTtl() {
        val fixture = Fixture()
        val accounts = listOf(fixture.account("only"))
        val first = fixture.pool.acquireFairShareLease(
            accounts,
            "custom-model",
            agentId = "agent",
            runId = "run",
            leaseTtlMillis = 60_000L
        )!!

        fixture.nowMillis += 30_000L
        assertNull(
            fixture.pool.acquireFairShareLease(
                accounts, "custom-model", agentId = "agent-2", runId = "run-2"
            )
        )

        fixture.nowMillis += 30_001L
        val afterExpiry = fixture.pool.acquireFairShareLease(
            accounts, "custom-model", agentId = "agent-3", runId = "run-3"
        )
        assertTrue(afterExpiry != null)
        assertEquals(1, fixture.pool.activeLeaseCount())
        assertEquals(1, fixture.pool.releaseAllLeasesForRun("run-3"))
        assertFalse(fixture.pool.releaseLease(first.lease.leaseId))
    }

    @Test
    fun acquireFairShareLeaseExcludesBlockedAndExcludedAccounts() {
        val fixture = Fixture()
        val modelId = "custom-model"
        val blocked = fixture.account("blocked")
        val excluded = fixture.account("excluded")
        val available = fixture.account("available")
        fixture.pool.recordFailure(blocked.id, modelId, httpStatus = 429)

        val lease = fixture.pool.acquireFairShareLease(
            accounts = listOf(blocked, excluded, available),
            modelId = modelId,
            agentId = "agent",
            runId = "run",
            excludedAccountIds = setOf("excluded")
        )

        assertEquals("available", lease?.account?.id)
    }

    @Test
    fun acquireFairShareLeaseRespectsSoftVsStrictChatReserveAndReadyCount() {
        val fixture = Fixture()
        val modelId = "custom-model"
        val accountA = fixture.account("a")
        val accountB = fixture.account("b")
        val accounts = listOf(accountA, accountB)
        val usage = mapOf(
            "a" to fixture.usage(requestsToday = 18),
            "b" to fixture.usage(requestsToday = 19)
        )

        assertEquals(
            2,
            fixture.pool.countReadyAccountsForSwarm(
                accounts, modelId, usageByAccountId = usage,
                reservePolicy = PoolReservePolicy.SOFT, dailyLimit = 20
            )
        )
        val softLease = fixture.pool.acquireFairShareLease(
            accounts, modelId, agentId = "soft-agent", runId = "soft-run",
            usageByAccountId = usage, reservePolicy = PoolReservePolicy.SOFT,
            dailyLimit = 20
        )
        assertEquals("a", softLease?.account?.id)
        assertTrue(softLease?.usedReserveTier == true)

        assertNull(
            fixture.pool.acquireFairShareLease(
                accounts, modelId, agentId = "strict-agent", runId = "strict-run",
                usageByAccountId = usage, reservePolicy = PoolReservePolicy.STRICT,
                dailyLimit = 20
            )
        )
        assertEquals(
            0,
            fixture.pool.countReadyAccountsForSwarm(
                accounts, modelId, usageByAccountId = usage,
                reservePolicy = PoolReservePolicy.STRICT, dailyLimit = 20
            )
        )
    }

    @Test
    fun acquireFairShareLeaseAndReadyCountRespectDisabledPoolMode() {
        val fixture = Fixture()
        val preferred = fixture.account("preferred", default = true)
        val other = fixture.account("other")
        val accounts = listOf(preferred, other)
        val modelId = "custom-model"
        fixture.pool.setEnabled(false)

        assertEquals(
            1,
            fixture.pool.countReadyAccountsForSwarm(accounts, modelId)
        )
        val lease = fixture.pool.acquireFairShareLease(
            accounts, modelId, agentId = "agent", runId = "run"
        )!!
        assertEquals("preferred", lease.account.id)
        assertNull(
            fixture.pool.acquireFairShareLease(
                accounts, modelId, agentId = "agent-2", runId = "run-2"
            )
        )
        fixture.pool.releaseLease(lease.lease.leaseId)

        fixture.pool.recordFailure(preferred.id, modelId, httpStatus = 429)
        assertNull(
            fixture.pool.acquireFairShareLease(
                accounts, modelId, agentId = "agent-3", runId = "run-3"
            )
        )
        assertEquals(0, fixture.pool.countReadyAccountsForSwarm(accounts, modelId))
    }

    @Test
    fun acquireHedgeSpareLeaseSkipsMinuteSaturatedAccountsAndRespectsPrimarySpareFloor() {
        val fixture = Fixture()
        val primary = fixture.account("primary", default = true)
        val saturatedSpare = fixture.account("saturatedSpare")
        val coolSpare = fixture.account("coolSpare")
        val coolSpare2 = fixture.account("coolSpare2")
        val modelId = "custom-hedge-model"
        val accounts = listOf(primary, saturatedSpare)
        val usage = mutableMapOf(
            "primary" to fixture.usage(),
            "saturatedSpare" to fixture.usage(requestsLastMinute = 5)
        )

        assertNull(
            fixture.pool.acquireHedgeSpareLease(
                accounts, modelId, "hedge", "run",
                usageByAccountId = usage,
                excludedAccountIds = setOf("primary"),
                dailyLimit = null, rpmLimit = 5, tpmLimit = null,
                minPrimarySpareAfterAcquire = 0
            )
        )

        usage["coolSpare"] = fixture.usage()
        val threeAccounts = accounts + coolSpare
        assertNull(
            fixture.pool.acquireHedgeSpareLease(
                threeAccounts, modelId, "hedge", "run",
                usageByAccountId = usage,
                excludedAccountIds = setOf("primary"),
                dailyLimit = null, rpmLimit = 5, tpmLimit = null,
                minPrimarySpareAfterAcquire = 1
            )
        )

        usage["coolSpare2"] = fixture.usage()
        val acquired = fixture.pool.acquireHedgeSpareLease(
            threeAccounts + coolSpare2, modelId, "hedge", "run",
            usageByAccountId = usage,
            excludedAccountIds = setOf("primary"),
            dailyLimit = null, rpmLimit = 5, tpmLimit = null,
            minPrimarySpareAfterAcquire = 1
        )
        assertTrue(acquired?.account?.id in setOf("coolSpare", "coolSpare2"))
        assertFalse(acquired?.account?.id == "saturatedSpare")
    }

    @Test
    fun streamingJudgeLeaseTtlExceedsStreamReadTimeoutAndStaysActivePastDefaultTtl() {
        val fixture = Fixture()
        val modelId = "custom-streaming-judge"
        val account = fixture.account("only")
        assertEquals(210_000L, SmartApiPool.STREAMING_JUDGE_LEASE_TTL_MILLIS)
        assertTrue(SmartApiPool.STREAMING_JUDGE_LEASE_TTL_MILLIS > 180_000L)

        fixture.pool.acquireFairShareLease(
            listOf(account), modelId, "judge", "stream-run",
            leaseTtlMillis = SmartApiPool.STREAMING_JUDGE_LEASE_TTL_MILLIS,
            dailyLimit = null, rpmLimit = null, tpmLimit = null
        )
        fixture.nowMillis += 150_000L
        assertEquals(1, fixture.pool.activeLeaseCount(modelId))
        fixture.nowMillis += 61_000L
        assertEquals(0, fixture.pool.activeLeaseCount(modelId))
    }

    @Test
    fun countSwarmReadinessReportsLocallyExhaustedTierAndRecoversAfterCooldownReset() {
        val fixture = Fixture()
        val modelId = "custom-readiness-model"
        val a1 = fixture.account("a1", default = true)
        val a2 = fixture.account("a2")
        val accounts = listOf(a1, a2)
        val usage = mapOf(
            "a1" to fixture.usage(requestsToday = 20),
            "a2" to fixture.usage(requestsToday = 20)
        )

        val soft = fixture.pool.countSwarmReadiness(
            accounts, modelId, usageByAccountId = usage,
            reservePolicy = PoolReservePolicy.SOFT,
            dailyLimit = 20, rpmLimit = null, tpmLimit = null
        )
        assertEquals(2, soft.readyCount)
        assertEquals(0, soft.primaryCount)
        assertEquals(0, soft.reserveCount)
        assertEquals(2, soft.locallyExhaustedCount)
        assertTrue(soft.allReadyAreLocallyExhausted)

        val strict = fixture.pool.countSwarmReadiness(
            accounts, modelId, usageByAccountId = usage,
            reservePolicy = PoolReservePolicy.STRICT,
            dailyLimit = 20, rpmLimit = null, tpmLimit = null
        )
        assertEquals(0, strict.readyCount)
        assertFalse(strict.allReadyAreLocallyExhausted)

        fixture.pool.setEnabled(false)
        fixture.pool.recordFailure(a1.id, modelId, httpStatus = 429)
        assertEquals(0, fixture.pool.countSwarmReadiness(
            accounts, modelId, dailyLimit = 20, rpmLimit = null, tpmLimit = null
        ).readyCount)
        assertTrue(fixture.pool.clearCooldowns(a1.id))
        assertEquals(1, fixture.pool.countSwarmReadiness(
            accounts, modelId, dailyLimit = 20, rpmLimit = null, tpmLimit = null
        ).readyCount)
    }

}
