package com.aetherops.xr.engine

import com.aetherops.xr.domain.AgentRole
import com.aetherops.xr.domain.OrchestrationState
import java.security.MessageDigest

/**
 * Deterministic SHA-256 hash chain utility for agent trace steps and HITL governance receipts.
 */
object DeterministicHash {
    const val GENESIS_HASH = "0000000000000000000000000000000000000000000000000000000000000000"

    fun sha256Hex(payload: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(payload.toByteArray(Charsets.UTF_8))
        val hex = StringBuilder(digest.size * 2)
        for (byte in digest) {
            val v = byte.toInt() and 0xFF
            hex.append(HEX_CHARS[v ushr 4])
            hex.append(HEX_CHARS[v and 0x0F])
        }
        return hex.toString()
    }

    fun computeStepHash(
        previousHash: String,
        scenarioId: String,
        sequence: Int,
        role: AgentRole,
        toolCall: String,
        reasoning: String,
        riskScore: Float,
    ): String {
        val canonical = buildString {
            append(previousHash)
            append('|').append(scenarioId)
            append('|').append(sequence)
            append('|').append(role.name)
            append('|').append(toolCall)
            append('|').append(reasoning)
            append('|').append(String.format(java.util.Locale.US, "%.4f", riskScore))
        }
        return sha256Hex(canonical)
    }

    fun computeReceiptHash(
        scenarioId: String,
        decision: OrchestrationState,
        lastStepHash: String,
        stepCount: Int,
        peakRiskScore: Float,
    ): String {
        val canonical = buildString {
            append("AETHEROPS_RECEIPT_V1")
            append('|').append(scenarioId)
            append('|').append(decision.name)
            append('|').append(lastStepHash)
            append('|').append(stepCount)
            append('|').append(String.format(java.util.Locale.US, "%.4f", peakRiskScore))
        }
        return sha256Hex(canonical)
    }

    private const val HEX_CHARS = "0123456789abcdef"
}
