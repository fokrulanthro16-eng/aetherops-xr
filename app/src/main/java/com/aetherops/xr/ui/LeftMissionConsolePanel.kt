package com.aetherops.xr.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aetherops.xr.domain.AgentRole
import com.aetherops.xr.domain.OrchestrationState
import com.aetherops.xr.domain.ScenarioDefinition
import com.aetherops.xr.domain.ScenarioId
import com.aetherops.xr.domain.WarRoomUiState
import com.aetherops.xr.engine.ScenarioCatalog
import com.aetherops.xr.spatial.TopologyTheme
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.ButtonDefaults
import com.pico.spatial.ui.design.Switch
import com.pico.spatial.ui.design.Text

/**
 * Left cockpit Subwindow: Mission Scenario launcher, Chaos Anomaly injection,
 * Shared/Full Space mode toggle, and tapped 3D Agent inspector readout.
 */
@Composable
fun LeftMissionConsolePanel(
    uiState: WarRoomUiState,
    onLaunchScenario: (ScenarioId) -> Unit,
    onInjectAnomaly: () -> Unit,
    onToggleFullSpace: (Boolean) -> Unit,
    onSelectAgent: (AgentRole) -> Unit,
    modifier: Modifier = Modifier,
) {
    val stateColor = TopologyTheme.stateColor(uiState.orchestrationState)
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(TopologyTheme.PanelSurface, RoundedCornerShape(20.dp))
            .border(1.dp, TopologyTheme.CardBorder, RoundedCornerShape(20.dp))
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Console header
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "MISSION & CHAOS CONSOLE",
                color = TopologyTheme.CyanAccent,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "AetherOps XR Cockpit",
                color = TopologyTheme.TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(stateColor)
                )
                Text(
                    text = "${uiState.orchestrationState.label} · ${uiState.spaceStateLabel}",
                    color = stateColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        // Shared Space <-> Full Space toggle
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(TopologyTheme.CardSurface, RoundedCornerShape(14.dp))
                .border(1.dp, TopologyTheme.CardBorder, RoundedCornerShape(14.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Full Space Stage",
                        color = TopologyTheme.TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = if (uiState.isFullSpace) {
                            "Stage open · Mixed MR topology"
                        } else {
                            "Shared Space · Multi-window cockpit"
                        },
                        color = TopologyTheme.TextSecondary,
                        fontSize = 11.sp,
                    )
                }
                Switch(
                    checked = uiState.isFullSpace,
                    onCheckedChange = onToggleFullSpace,
                )
            }
        }

        // Flagship Scenarios
        Text(
            text = "MISSION SCENARIOS",
            color = TopologyTheme.TextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
        )
        ScenarioCatalog.scenarios.forEach { scenario ->
            ScenarioCard(
                scenario = scenario,
                isActive = uiState.activeScenario?.id == scenario.id,
                onClick = { onLaunchScenario(scenario.id) },
            )
        }

        // Chaos Engineering Trigger
        Button(
            onClick = onInjectAnomaly,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = TopologyTheme.CrimsonAlert.copy(alpha = 0.22f),
                contentColor = TopologyTheme.CrimsonAlert,
            ),
        ) {
            Text(
                text = "INJECT CHAOS ANOMALY",
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
            )
        }

        // Tapped Agent Inspector
        val inspected = uiState.selectedAgent ?: AgentRole.PLANNER
        val inspectedColor = TopologyTheme.agentColor(inspected)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(TopologyTheme.CardSurface, RoundedCornerShape(14.dp))
                .border(1.dp, inspectedColor.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "3D NODE INSPECTOR",
                color = TopologyTheme.TextSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                AgentRole.entries.forEach { role ->
                    val active = role == inspected
                    val chipColor = TopologyTheme.agentColor(role)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (active) chipColor.copy(alpha = 0.24f) else Color(0x331E293B))
                            .border(
                                1.dp,
                                if (active) chipColor else Color(0x33475569),
                                RoundedCornerShape(8.dp),
                            )
                            .clickable { onSelectAgent(role) }
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = role.shortCode,
                            color = if (active) chipColor else TopologyTheme.TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
            Text(
                text = "${inspected.displayName} (${inspected.shortCode})",
                color = inspectedColor,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = inspected.responsibility,
                color = TopologyTheme.TextPrimary,
                fontSize = 11.sp,
                lineHeight = 15.sp,
            )
            val latestForAgent = uiState.traceLogs.lastOrNull { it.agentRole == inspected }
            if (latestForAgent != null) {
                Text(
                    text = "Last tool: ${latestForAgent.toolCall}",
                    color = TopologyTheme.CyanAccent,
                    fontSize = 10.sp,
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
    }
}

@Composable
private fun ScenarioCard(
    scenario: ScenarioDefinition,
    isActive: Boolean,
    onClick: () -> Unit,
) {
    val borderColor = if (isActive) TopologyTheme.CyanAccent else TopologyTheme.CardBorder
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (isActive) Color(0xCC13263F) else TopologyTheme.CardSurface)
            .border(if (isActive) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = scenario.domainTag,
                color = TopologyTheme.CyanAccent,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
            )
            if (isActive) {
                Text(
                    text = "RUNNING",
                    color = TopologyTheme.EmeraldAccent,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        Text(
            text = scenario.shortTitle,
            color = TopologyTheme.TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = scenario.description,
            color = TopologyTheme.TextSecondary,
            fontSize = 11.sp,
            lineHeight = 14.sp,
        )
    }
}
