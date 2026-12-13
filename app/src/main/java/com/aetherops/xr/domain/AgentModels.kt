package com.aetherops.xr.domain

/**
 * Autonomous agent roles orbiting the central 3D Command Core.
 */
enum class AgentRole(
    val displayName: String,
    val shortCode: String,
    val orbitAngleDeg: Float,
    val orbitRadiusMeters: Float,
    val accentHex: Long,
    val responsibility: String,
) {
    PLANNER(
        displayName = "Planner",
        shortCode = "PLN",
        orbitAngleDeg = 0f,
        orbitRadiusMeters = 0.62f,
        accentHex = 0xFF38BDF8,
        responsibility = "Decomposes mission objectives, telemetry scope, and execution DAGs."
    ),
    ARCHITECT(
        displayName = "Architect",
        shortCode = "ARC",
        orbitAngleDeg = 90f,
        orbitRadiusMeters = 0.62f,
        accentHex = 0xFFA78BFA,
        responsibility = "Synthesizes structural remediation plans, dependencies, and topology constraints."
    ),
    SECURITY_GUARD(
        displayName = "Security Guard",
        shortCode = "SEC",
        orbitAngleDeg = 180f,
        orbitRadiusMeters = 0.62f,
        accentHex = 0xFFF59E0B,
        responsibility = "Audits policy invariants, anomaly vectors, and adversarial blast radius."
    ),
    EXECUTOR(
        displayName = "Executor",
        shortCode = "EXE",
        orbitAngleDeg = 270f,
        orbitRadiusMeters = 0.62f,
        accentHex = 0xFF34D399,
        responsibility = "Stages verifiable actuation payloads gated behind Human-in-the-Loop sign-off."
    ),
}

/**
 * State-driven visual and governance states shared between the 3D ECS stage and SpatialUI panels.
 */
enum class OrchestrationState(
    val label: String,
    val summary: String,
) {
    IDLE("IDLE", "Awaiting mission scenario launch."),
    REASONING("REASONING", "Multi-agent deliberation graph actively streaming."),
    ANOMALY_ALERT("ANOMALY ALERT", "Critical policy / adversarial anomaly detected. HITL review required."),
    QUARANTINED("QUARANTINED", "Execution payload isolated and locked by operator."),
    APPROVED("APPROVED", "Governance gate cleared and signed with SHA-256 receipt."),
}

/**
 * Supported flagship mission scenarios.
 */
enum class ScenarioId {
    CLOUD_INCIDENT,
    DRONE_CORRIDOR,
    WIRE_FRAUD,
}

data class ScenarioStepTemplate(
    val agentRole: AgentRole,
    val phase: String,
    val toolCall: String,
    val reasoning: String,
    val confidenceScore: Float,
    val riskScore: Float,
    val isAnomaly: Boolean = false,
)

data class ScenarioDefinition(
    val id: ScenarioId,
    val title: String,
    val shortTitle: String,
    val domainTag: String,
    val description: String,
    val steps: List<ScenarioStepTemplate>,
    val anomalyInjectionStep: ScenarioStepTemplate,
)

data class AgentTraceStep(
    val id: String,
    val sequence: Int,
    val timestampLabel: String,
    val agentRole: AgentRole,
    val phase: String,
    val toolCall: String,
    val reasoning: String,
    val confidenceScore: Float,
    val riskScore: Float,
    val isAnomaly: Boolean,
    val sha256Hash: String,
)

data class AuditReceipt(
    val receiptId: String,
    val scenarioTitle: String,
    val decision: OrchestrationState,
    val sha256Digest: String,
    val stepCount: Int,
    val peakRiskScore: Float,
    val meanConfidence: Float,
    val engineMode: String,
    val timestampUtc: String,
)

data class LlmSettings(
    val useLiveLlm: Boolean = false,
    val endpointUrl: String = "https://api.openai.com/v1/chat/completions",
    val apiKey: String = "",
    val modelName: String = "gpt-4o-mini",
)

data class WarRoomUiState(
    val orchestrationState: OrchestrationState = OrchestrationState.IDLE,
    val activeScenario: ScenarioDefinition? = null,
    val activeAgent: AgentRole? = null,
    val selectedAgent: AgentRole? = AgentRole.PLANNER,
    val traceLogs: List<AgentTraceStep> = emptyList(),
    val auditReceipt: AuditReceipt? = null,
    val isPaused: Boolean = false,
    val isStreaming: Boolean = false,
    val isFullSpace: Boolean = false,
    val spaceStateLabel: String = "SHARED_SPACE",
    val layoutResetNonce: Int = 0,
    val llmSettings: LlmSettings = LlmSettings(),
    val engineStatusNote: String = "Deterministic Offline Engine Ready",
)
