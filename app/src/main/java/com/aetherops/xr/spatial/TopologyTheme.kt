package com.aetherops.xr.spatial

import androidx.compose.ui.graphics.Color
import com.aetherops.xr.domain.AgentRole
import com.aetherops.xr.domain.OrchestrationState
import com.pico.spatial.core.math.Color4

/**
 * Shared visual tokens mapping orchestration governance states and autonomous agent roles
 * to both Compose SpatialUI colors and PICO ECS Color4 material/light values.
 */
object TopologyTheme {
    val DeepSpaceBg = Color(0xFF070B14)
    val PanelSurface = Color(0xCC0D1424)
    val CardSurface = Color(0xB8141E33)
    val CardBorder = Color(0x4438BDF8)
    val TextPrimary = Color(0xFFF1F5F9)
    val TextSecondary = Color(0xFF94A3B8)

    val CyanAccent = Color(0xFF38BDF8)
    val VioletAccent = Color(0xFFA78BFA)
    val AmberAccent = Color(0xFFF59E0B)
    val EmeraldAccent = Color(0xFF34D399)
    val CrimsonAlert = Color(0xFFEF4444)

    fun stateColor(state: OrchestrationState): Color = when (state) {
        OrchestrationState.IDLE -> CyanAccent
        OrchestrationState.REASONING -> Color(0xFF60A5FA)
        OrchestrationState.ANOMALY_ALERT -> CrimsonAlert
        OrchestrationState.QUARANTINED -> AmberAccent
        OrchestrationState.APPROVED -> EmeraldAccent
    }

    fun stateColor4(state: OrchestrationState): Color4 = stateColor(state).toColor4()

    fun stateEmissiveColor4(state: OrchestrationState, pulse: Float = 1.0f): Color4 {
        val base = stateColor(state)
        val gain = when (state) {
            OrchestrationState.IDLE -> 0.45f
            OrchestrationState.REASONING -> 0.75f
            OrchestrationState.ANOMALY_ALERT -> 1.15f
            OrchestrationState.QUARANTINED -> 0.85f
            OrchestrationState.APPROVED -> 0.90f
        } * pulse
        return Color4(base.red * gain, base.green * gain, base.blue * gain, 1f)
    }

    fun agentColor(role: AgentRole): Color = Color(role.accentHex)

    fun agentColor4(role: AgentRole): Color4 = agentColor(role).toColor4()

    fun Color.toColor4(): Color4 = Color4(red, green, blue, alpha)
}
