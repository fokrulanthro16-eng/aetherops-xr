package com.aetherops.xr.content

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.aetherops.xr.domain.OrchestrationState
import com.aetherops.xr.engine.MultiAgentOrchestrator
import com.aetherops.xr.spatial.AETHEROPS_FULLSPACE_STAGE_ID
import com.aetherops.xr.spatial.AgentTopologySpatialView
import com.aetherops.xr.spatial.TopologyTheme
import com.aetherops.xr.ui.FloatingControlBar
import com.aetherops.xr.ui.LeftMissionConsolePanel
import com.aetherops.xr.ui.RightGovernanceAuditPanel
import com.pico.spatial.core.container.SpaceState
import com.pico.spatial.core.container.getSelfSpaceState
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.design.windows.Subwindow
import com.pico.spatial.ui.design.windows.SubwindowPlacement
import com.pico.spatial.ui.foundation.geometry.NormalizedPoint3D
import com.pico.spatial.ui.foundation.geometry.Rotation3D
import com.pico.spatial.ui.foundation.geometry.RotationAxis3D
import com.pico.spatial.ui.platform.ability.UpperLimbRenderMode
import com.pico.spatial.ui.platform.containers.LocalSpatialNavigator
import com.pico.spatial.ui.platform.containers.OpenStageResult
import com.pico.spatial.ui.platform.containers.StageStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Main multi-window SpatialUI War Room cockpit hosted in DefaultWindowContainer.
 *
 * Composes:
 * - Center window: 3D ECS holographic agent topology stage + live status HUD
 * - Left Subwindow: Mission & Chaos Console + Shared/Full Space toggle + 3D Node Inspector
 * - Right Subwindow: Live trace logs, SHA-256 receipts, and APPROVE / QUARANTINE HITL buttons
 * - Bottom Toolbar: Floating Control Bar with Pause, Chaos, Reset, Space toggle & LLM settings
 */
@Composable
fun HomeStage(
    orchestrator: MultiAgentOrchestrator = MultiAgentOrchestrator.shared,
) {
    val uiState by orchestrator.uiState.collectAsState()
    val context = LocalContext.current
    val navigator = LocalSpatialNavigator.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    val syncSpaceState: () -> Unit = {
        val currentSpace = runCatching { context.getSelfSpaceState() }.getOrDefault(SpaceState.SHARED_SPACE)
        orchestrator.updateSpaceState(
            isFullSpace = currentSpace == SpaceState.FULL_SPACE,
            spaceStateLabel = currentSpace.name,
        )
    }

    val setFullSpaceEnabled: (Boolean) -> Unit = { enableFull ->
        scope.launch {
            if (enableFull) {
                val result = navigator.openStage(
                    id = AETHEROPS_FULLSPACE_STAGE_ID,
                    style = StageStyle.Mixed,
                    upperLimbRenderMode = UpperLimbRenderMode.Visible,
                )
                if (result is OpenStageResult.Allowed) {
                    orchestrator.updateSpaceState(
                        isFullSpace = true,
                        spaceStateLabel = SpaceState.FULL_SPACE.name,
                    )
                } else {
                    syncSpaceState()
                }
            } else {
                navigator.closeStage()
                orchestrator.updateSpaceState(
                    isFullSpace = false,
                    spaceStateLabel = SpaceState.SHARED_SPACE.name,
                )
            }
        }
    }

    LaunchedEffect(Unit) {
        syncSpaceState()
    }

    // Close any open Full Space Stage when the main WindowContainer is destroyed.
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_DESTROY) {
                scope.launch(Dispatchers.Main.immediate) {
                    navigator.closeStage()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val stateColor = TopologyTheme.stateColor(uiState.orchestrationState)

    // Left angled spatial cockpit panel
    Subwindow(
        placement = SubwindowPlacement.Left,
        rotation3D = Rotation3D(
            degree = 14f,
            axis = RotationAxis3D.Y,
            pivot = NormalizedPoint3D.Right,
        ),
    ) {
        LeftMissionConsolePanel(
            uiState = uiState,
            onLaunchScenario = { orchestrator.startScenario(it) },
            onInjectAnomaly = { orchestrator.injectAnomaly() },
            onToggleFullSpace = setFullSpaceEnabled,
            onSelectAgent = { orchestrator.selectAgent(it) },
        )
    }

    // Right angled spatial governance & audit panel
    Subwindow(
        placement = SubwindowPlacement.Right,
        rotation3D = Rotation3D(
            degree = -14f,
            axis = RotationAxis3D.Y,
            pivot = NormalizedPoint3D.Left,
        ),
    ) {
        RightGovernanceAuditPanel(
            uiState = uiState,
            onApproveGate = { orchestrator.approveGate() },
            onQuarantineGate = { orchestrator.quarantineGate() },
        )
    }

    // Floating bottom control bar
    FloatingControlBar(
        uiState = uiState,
        onTogglePause = { orchestrator.togglePause() },
        onInjectAnomaly = { orchestrator.injectAnomaly() },
        onResetLayout = { orchestrator.resetLayout() },
        onResetSession = { orchestrator.resetSession() },
        onToggleFullSpace = { setFullSpaceEnabled(!uiState.isFullSpace) },
        onUpdateLlmSettings = { orchestrator.updateLlmSettings(it) },
    )

    // Center 3D Topology Window
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x99060A14), RoundedCornerShape(22.dp))
            .border(1.dp, stateColor.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Top HUD Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(TopologyTheme.CardSurface, RoundedCornerShape(14.dp))
                .border(1.dp, TopologyTheme.CardBorder, RoundedCornerShape(14.dp))
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "AETHEROPS XR · MULTI-AGENT SPATIAL WAR ROOM",
                    color = TopologyTheme.TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = uiState.engineStatusNote,
                    color = TopologyTheme.TextSecondary,
                    fontSize = 11.sp,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(stateColor)
                )
                Text(
                    text = uiState.orchestrationState.label,
                    color = stateColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        // Center 3D ECS Holographic Stage (moves to FullSpace Stage when Full Space is active)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Color(0x6604070F), RoundedCornerShape(18.dp))
                .border(1.dp, Color(0x3338BDF8), RoundedCornerShape(18.dp)),
        ) {
            if (uiState.isFullSpace) {
                Column(
                    modifier = Modifier.align(Alignment.Center).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "FULL SPACE STAGE ACTIVE",
                        color = TopologyTheme.VioletAccent,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "The 3D ECS Agent Topology Stage is projected into room-scale Mixed Reality space. Use the Left/Right cockpit wings or the Stage HUD to inspect nodes and seal HITL decisions.",
                        color = TopologyTheme.TextSecondary,
                        fontSize = 13.sp,
                    )
                }
            } else {
                AgentTopologySpatialView(
                    uiState = uiState,
                    isFullSpaceStage = false,
                    onSelectAgent = { orchestrator.selectAgent(it) },
                    modifier = Modifier.fillMaxSize(),
                )
            }

            // Bottom-left mini telemetry hint
            val hint = when (uiState.orchestrationState) {
                OrchestrationState.ANOMALY_ALERT -> "Tap Security Guard or APPROVE / QUARANTINE on Right Console"
                else -> "Tap any orbiting 3D agent node to inspect tool telemetry"
            }
            Text(
                text = hint,
                color = TopologyTheme.TextSecondary,
                fontSize = 11.sp,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp)
                    .background(Color(0xAA080D18), RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            )
        }
    }
}
