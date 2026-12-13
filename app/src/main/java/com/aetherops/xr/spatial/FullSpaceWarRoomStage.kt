package com.aetherops.xr.spatial

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aetherops.xr.domain.OrchestrationState
import com.aetherops.xr.engine.MultiAgentOrchestrator
import com.pico.spatial.core.container.SpaceState
import com.pico.spatial.core.container.getSelfSpaceState
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.ButtonDefaults
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.platform.containers.LocalSpatialNavigator
import kotlinx.coroutines.launch

const val AETHEROPS_FULLSPACE_STAGE_ID = "AetherOpsFullSpaceStage"

/**
 * Full-Space immersive Stage rendering the unbounded 3D ECS holographic agent topology
 * along with an inline spatial command overlay to return to Shared Space or trigger HITL gates.
 */
@Composable
fun FullSpaceWarRoomStage(
    orchestrator: MultiAgentOrchestrator = MultiAgentOrchestrator.shared,
) {
    val uiState by orchestrator.uiState.collectAsState()
    val navigator = LocalSpatialNavigator.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    PicoTheme {
        Box(modifier = Modifier.fillMaxSize().background(Color.Transparent)) {
            AgentTopologySpatialView(
                uiState = uiState,
                isFullSpaceStage = true,
                onSelectAgent = { orchestrator.selectAgent(it) },
                modifier = Modifier.fillMaxSize(),
            )

            // Compact spatial HUD banner at top-center of Full Space Stage.
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 24.dp)
                    .background(Color(0xCC090E1A), RoundedCornerShape(18.dp))
                    .border(
                        1.dp,
                        TopologyTheme.stateColor(uiState.orchestrationState).copy(alpha = 0.65f),
                        RoundedCornerShape(18.dp),
                    )
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "AETHEROPS XR · FULL SPACE TOPOLOGY STAGE",
                    color = TopologyTheme.TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "${uiState.orchestrationState.label} · ${uiState.engineStatusNote}",
                    color = TopologyTheme.stateColor(uiState.orchestrationState),
                    fontSize = 13.sp,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { orchestrator.injectAnomaly() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TopologyTheme.CrimsonAlert.copy(alpha = 0.25f),
                            contentColor = TopologyTheme.CrimsonAlert,
                        ),
                    ) {
                        Text("Inject Anomaly")
                    }
                    Button(
                        onClick = { orchestrator.approveGate() },
                        enabled = uiState.orchestrationState == OrchestrationState.REASONING ||
                            uiState.orchestrationState == OrchestrationState.ANOMALY_ALERT,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TopologyTheme.EmeraldAccent.copy(alpha = 0.25f),
                            contentColor = TopologyTheme.EmeraldAccent,
                        ),
                    ) {
                        Text("APPROVE")
                    }
                    Button(
                        onClick = { orchestrator.quarantineGate() },
                        enabled = uiState.orchestrationState == OrchestrationState.REASONING ||
                            uiState.orchestrationState == OrchestrationState.ANOMALY_ALERT,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TopologyTheme.AmberAccent.copy(alpha = 0.25f),
                            contentColor = TopologyTheme.AmberAccent,
                        ),
                    ) {
                        Text("QUARANTINE")
                    }
                    Button(
                        onClick = {
                            scope.launch {
                                navigator.closeStage()
                                orchestrator.updateSpaceState(
                                    isFullSpace = false,
                                    spaceStateLabel = runCatching { context.getSelfSpaceState().name }
                                        .getOrDefault(SpaceState.SHARED_SPACE.name),
                                )
                            }
                        },
                    ) {
                        Text("Return to Shared Space")
                    }
                }
            }
        }
    }
}
