package com.aetherops.xr

import com.aetherops.xr.domain.AgentRole
import com.aetherops.xr.domain.OrchestrationState
import com.aetherops.xr.domain.ScenarioId
import com.aetherops.xr.engine.DeterministicHash
import com.aetherops.xr.engine.MultiAgentOrchestrator
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MultiAgentOrchestratorTest {

    @Test
    fun deterministicHashChainProduces64CharSha256Hex() {
        val h1 = DeterministicHash.computeStepHash(
            previousHash = DeterministicHash.GENESIS_HASH,
            scenarioId = ScenarioId.CLOUD_INCIDENT.name,
            sequence = 1,
            role = AgentRole.PLANNER,
            toolCall = "k8s.scan()",
            reasoning = "OK",
            riskScore = 0.25f,
        )
        val h2 = DeterministicHash.computeStepHash(
            previousHash = DeterministicHash.GENESIS_HASH,
            scenarioId = ScenarioId.CLOUD_INCIDENT.name,
            sequence = 1,
            role = AgentRole.PLANNER,
            toolCall = "k8s.scan()",
            reasoning = "OK",
            riskScore = 0.25f,
        )
        assertEquals(64, h1.length)
        assertEquals(h1, h2)
    }

    @Test
    fun scenarioStreamsThenInjectAnomalyAndQuarantineWorks() {
        val orchestrator = MultiAgentOrchestrator(
            dispatcher = Dispatchers.Unconfined,
            stepDelayMs = 0L,
        )
        orchestrator.startScenario(ScenarioId.CLOUD_INCIDENT)

        val afterStream = orchestrator.uiState.value
        assertEquals(OrchestrationState.REASONING, afterStream.orchestrationState)
        assertEquals(4, afterStream.traceLogs.size)

        orchestrator.injectAnomaly()
        val afterAnomaly = orchestrator.uiState.value
        assertEquals(OrchestrationState.ANOMALY_ALERT, afterAnomaly.orchestrationState)
        assertEquals(5, afterAnomaly.traceLogs.size)
        assertTrue(afterAnomaly.traceLogs.last().isAnomaly)

        orchestrator.quarantineGate()
        val afterQuarantine = orchestrator.uiState.value
        assertEquals(OrchestrationState.QUARANTINED, afterQuarantine.orchestrationState)
        assertNotNull(afterQuarantine.auditReceipt)
        assertEquals(64, afterQuarantine.auditReceipt!!.sha256Digest.length)
    }

    @Test
    fun approveGateSealsAuditReceipt() {
        val orchestrator = MultiAgentOrchestrator(
            dispatcher = Dispatchers.Unconfined,
            stepDelayMs = 0L,
        )
        orchestrator.startScenario(ScenarioId.WIRE_FRAUD)
        orchestrator.approveGate()

        val state = orchestrator.uiState.value
        assertEquals(OrchestrationState.APPROVED, state.orchestrationState)
        assertNotNull(state.auditReceipt)
        assertEquals(OrchestrationState.APPROVED, state.auditReceipt!!.decision)
    }
}
