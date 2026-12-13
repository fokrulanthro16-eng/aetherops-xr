package com.aetherops.xr.engine

import com.aetherops.xr.domain.AgentRole
import com.aetherops.xr.domain.AgentTraceStep
import com.aetherops.xr.domain.AuditReceipt
import com.aetherops.xr.domain.LlmSettings
import com.aetherops.xr.domain.OrchestrationState
import com.aetherops.xr.domain.ScenarioDefinition
import com.aetherops.xr.domain.ScenarioId
import com.aetherops.xr.domain.ScenarioStepTemplate
import com.aetherops.xr.domain.WarRoomUiState
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Coordinates multi-agent scenario streaming, hybrid LLM enrichment, chaos anomaly injection,
 * deterministic SHA-256 audit receipts, and Human-in-the-Loop governance transitions.
 */
class MultiAgentOrchestrator(
    dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val llmClient: OpenAiCompatibleClient = OpenAiCompatibleClient(),
    private val stepDelayMs: Long = 950L,
) {
    private val scope = CoroutineScope(SupervisorJob() + dispatcher)
    private val _uiState = MutableStateFlow(WarRoomUiState())
    val uiState: StateFlow<WarRoomUiState> = _uiState.asStateFlow()

    private var activeJob: Job? = null
    private var lastHash: String = DeterministicHash.GENESIS_HASH

    fun startScenario(scenarioId: ScenarioId) {
        val scenario = ScenarioCatalog.byId(scenarioId)
        activeJob?.cancel()
        lastHash = DeterministicHash.GENESIS_HASH

        _uiState.update { current ->
            current.copy(
                orchestrationState = OrchestrationState.REASONING,
                activeScenario = scenario,
                activeAgent = AgentRole.PLANNER,
                selectedAgent = AgentRole.PLANNER,
                traceLogs = emptyList(),
                auditReceipt = null,
                isPaused = false,
                isStreaming = true,
                engineStatusNote = if (current.llmSettings.useLiveLlm && current.llmSettings.apiKey.isNotBlank()) {
                    "Hybrid Live LLM (${current.llmSettings.modelName}) + SHA-256 Audit Active"
                } else {
                    "Deterministic Multi-Agent Simulation Active"
                },
            )
        }

        activeJob = scope.launch {
            for (template in scenario.steps) {
                waitWhilePaused()
                _uiState.update { it.copy(activeAgent = template.agentRole) }

                val settings = _uiState.value.llmSettings
                val resolved = llmClient.enrichStep(settings, scenario, template) ?: template

                if (stepDelayMs > 0L) {
                    delay(stepDelayMs)
                }
                waitWhilePaused()

                appendTraceStep(scenario, resolved)
            }

            _uiState.update { current ->
                current.copy(
                    isStreaming = false,
                    activeAgent = AgentRole.EXECUTOR,
                )
            }
        }
    }

    fun injectAnomaly() {
        val currentScenario = _uiState.value.activeScenario ?: ScenarioCatalog.byId(ScenarioId.CLOUD_INCIDENT)
        activeJob?.cancel()

        val anomalyTemplate = currentScenario.anomalyInjectionStep
        _uiState.update {
            it.copy(
                activeScenario = currentScenario,
                orchestrationState = OrchestrationState.ANOMALY_ALERT,
                activeAgent = anomalyTemplate.agentRole,
                selectedAgent = anomalyTemplate.agentRole,
                isPaused = false,
                isStreaming = false,
                auditReceipt = null,
                engineStatusNote = "ANOMALY INJECTED: Awaiting HITL Governance Gate",
            )
        }
        appendTraceStep(currentScenario, anomalyTemplate)
    }

    fun approveGate() {
        finalizeDecision(
            decision = OrchestrationState.APPROVED,
            phase = "HITL APPROVED",
            toolCall = "governance.hitl_signoff(decision=\"APPROVE\", quorum=\"1/1\")",
            reasoning = "Human operator signed execution gate. Cryptographic SHA-256 audit receipt sealed.",
            riskScore = 0.08f,
        )
    }

    fun quarantineGate() {
        finalizeDecision(
            decision = OrchestrationState.QUARANTINED,
            phase = "HITL QUARANTINE",
            toolCall = "governance.hitl_quarantine(decision=\"ISOLATE\", containment=\"STRICT\")",
            reasoning = "Human operator quarantined orchestration graph. All egress and actuation tokens revoked.",
            riskScore = 0.02f,
        )
    }

    fun togglePause() {
        _uiState.update { current ->
            val nextPaused = !current.isPaused
            current.copy(
                isPaused = nextPaused,
                engineStatusNote = if (nextPaused) "Orchestration Paused" else "Orchestration Resumed",
            )
        }
    }

    fun selectAgent(role: AgentRole?) {
        _uiState.update { it.copy(selectedAgent = role) }
    }

    fun resetLayout() {
        _uiState.update {
            it.copy(
                layoutResetNonce = it.layoutResetNonce + 1,
                selectedAgent = AgentRole.PLANNER,
                engineStatusNote = "3D Topology Layout Reset",
            )
        }
    }

    fun resetSession() {
        activeJob?.cancel()
        lastHash = DeterministicHash.GENESIS_HASH
        _uiState.update {
            it.copy(
                orchestrationState = OrchestrationState.IDLE,
                activeScenario = null,
                activeAgent = null,
                selectedAgent = AgentRole.PLANNER,
                traceLogs = emptyList(),
                auditReceipt = null,
                isPaused = false,
                isStreaming = false,
                layoutResetNonce = it.layoutResetNonce + 1,
                engineStatusNote = "War Room Reset to IDLE",
            )
        }
    }

    fun updateLlmSettings(settings: LlmSettings) {
        _uiState.update {
            it.copy(
                llmSettings = settings,
                engineStatusNote = if (settings.useLiveLlm && settings.apiKey.isNotBlank()) {
                    "Live LLM Configured (${settings.modelName})"
                } else {
                    "Deterministic Offline Engine Active"
                },
            )
        }
    }

    fun updateSpaceState(isFullSpace: Boolean, spaceStateLabel: String) {
        _uiState.update {
            it.copy(
                isFullSpace = isFullSpace,
                spaceStateLabel = spaceStateLabel,
            )
        }
    }

    private fun finalizeDecision(
        decision: OrchestrationState,
        phase: String,
        toolCall: String,
        reasoning: String,
        riskScore: Float,
    ) {
        activeJob?.cancel()
        val scenario = _uiState.value.activeScenario ?: ScenarioCatalog.byId(ScenarioId.CLOUD_INCIDENT)
        val decisionTemplate = ScenarioStepTemplate(
            agentRole = AgentRole.EXECUTOR,
            phase = phase,
            toolCall = toolCall,
            reasoning = reasoning,
            confidenceScore = 1.0f,
            riskScore = riskScore,
            isAnomaly = decision == OrchestrationState.QUARANTINED,
        )

        appendTraceStep(scenario, decisionTemplate)

        val logs = _uiState.value.traceLogs
        val peakRisk = logs.maxOfOrNull { it.riskScore } ?: riskScore
        val meanConfidence = if (logs.isEmpty()) 1f else logs.map { it.confidenceScore }.average().toFloat()
        val digest = DeterministicHash.computeReceiptHash(
            scenarioId = scenario.id.name,
            decision = decision,
            lastStepHash = lastHash,
            stepCount = logs.size,
            peakRiskScore = peakRisk,
        )
        val settings = _uiState.value.llmSettings
        val mode = if (settings.useLiveLlm && settings.apiKey.isNotBlank()) {
            "Hybrid (${settings.modelName})"
        } else {
            "Deterministic Offline"
        }

        val receipt = AuditReceipt(
            receiptId = "AR-${digest.take(8).uppercase(Locale.US)}",
            scenarioTitle = scenario.title,
            decision = decision,
            sha256Digest = digest,
            stepCount = logs.size,
            peakRiskScore = peakRisk,
            meanConfidence = meanConfidence,
            engineMode = mode,
            timestampUtc = utcTimestamp(),
        )

        _uiState.update {
            it.copy(
                activeScenario = scenario,
                orchestrationState = decision,
                activeAgent = null,
                isPaused = false,
                isStreaming = false,
                auditReceipt = receipt,
                engineStatusNote = "Receipt ${receipt.receiptId} sealed (${decision.label})",
            )
        }
    }

    private fun appendTraceStep(
        scenario: ScenarioDefinition,
        template: ScenarioStepTemplate,
    ) {
        _uiState.update { current ->
            val seq = current.traceLogs.size + 1
            val stepHash = DeterministicHash.computeStepHash(
                previousHash = lastHash,
                scenarioId = scenario.id.name,
                sequence = seq,
                role = template.agentRole,
                toolCall = template.toolCall,
                reasoning = template.reasoning,
                riskScore = template.riskScore,
            )
            lastHash = stepHash

            val step = AgentTraceStep(
                id = "${scenario.id.name}-$seq",
                sequence = seq,
                timestampLabel = localClockLabel(),
                agentRole = template.agentRole,
                phase = template.phase,
                toolCall = template.toolCall,
                reasoning = template.reasoning,
                confidenceScore = template.confidenceScore,
                riskScore = template.riskScore,
                isAnomaly = template.isAnomaly,
                sha256Hash = stepHash,
            )
            current.copy(traceLogs = current.traceLogs + step)
        }
    }

    private suspend fun waitWhilePaused() {
        while (_uiState.value.isPaused) {
            delay(80L)
        }
    }

    private fun localClockLabel(): String {
        val fmt = SimpleDateFormat("HH:mm:ss", Locale.US)
        return fmt.format(Date())
    }

    private fun utcTimestamp(): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return fmt.format(Date())
    }

    companion object {
        val shared: MultiAgentOrchestrator by lazy { MultiAgentOrchestrator() }
    }
}
