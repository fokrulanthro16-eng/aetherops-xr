package com.aetherops.xr.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aetherops.xr.domain.AgentTraceStep
import com.aetherops.xr.domain.AuditReceipt
import com.aetherops.xr.domain.OrchestrationState
import com.aetherops.xr.domain.WarRoomUiState
import com.aetherops.xr.spatial.TopologyTheme
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.ButtonDefaults
import com.pico.spatial.ui.design.Text
import java.util.Locale

/**
 * Right cockpit Subwindow: Live multi-agent reasoning trace stream, cryptographic SHA-256
 * audit receipt card, and Human-in-the-Loop APPROVE / QUARANTINE governance gate controls.
 */
@Composable
fun RightGovernanceAuditPanel(
    uiState: WarRoomUiState,
    onApproveGate: () -> Unit,
    onQuarantineGate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    LaunchedEffect(uiState.traceLogs.size) {
        if (uiState.traceLogs.isNotEmpty()) {
            listState.animateScrollToItem(uiState.traceLogs.lastIndex)
        }
    }

    val gateActionable = uiState.orchestrationState == OrchestrationState.REASONING ||
        uiState.orchestrationState == OrchestrationState.ANOMALY_ALERT

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(TopologyTheme.PanelSurface, RoundedCornerShape(20.dp))
            .border(1.dp, TopologyTheme.CardBorder, RoundedCornerShape(20.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = "LIVE TRACE & HITL GOVERNANCE",
                    color = TopologyTheme.VioletAccent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "SHA-256 Audit Ledger",
                    color = TopologyTheme.TextPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Text(
                text = "${uiState.traceLogs.size} steps",
                color = TopologyTheme.TextSecondary,
                fontSize = 11.sp,
            )
        }

        // Scrollable live trace stream
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Color(0x66060A12), RoundedCornerShape(14.dp))
                .border(1.dp, Color(0x3338BDF8), RoundedCornerShape(14.dp))
                .padding(8.dp),
        ) {
            if (uiState.traceLogs.isEmpty()) {
                Column(
                    modifier = Modifier.align(Alignment.Center).padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "No Telemetry Stream Yet",
                        color = TopologyTheme.TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Launch any mission scenario from the Left Console to stream multi-agent reasoning & SHA-256 hashes.",
                        color = TopologyTheme.TextSecondary,
                        fontSize = 11.sp,
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(uiState.traceLogs, key = { it.id }) { step ->
                        TraceStepCard(step = step)
                    }
                }
            }
        }

        // Sealed SHA-256 Audit Receipt (when Approved or Quarantined)
        uiState.auditReceipt?.let { receipt ->
            AuditReceiptCard(receipt = receipt)
        }

        // Human-in-the-Loop Governance Gate Buttons
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = if (uiState.orchestrationState == OrchestrationState.ANOMALY_ALERT) {
                    "ANOMALY DETECTED — HUMAN SIGN-OFF REQUIRED"
                } else {
                    "HUMAN-IN-THE-LOOP EXECUTION GATE"
                },
                color = if (uiState.orchestrationState == OrchestrationState.ANOMALY_ALERT) {
                    TopologyTheme.CrimsonAlert
                } else {
                    TopologyTheme.TextSecondary
                },
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onApproveGate,
                    enabled = gateActionable,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TopologyTheme.EmeraldAccent.copy(alpha = 0.24f),
                        contentColor = TopologyTheme.EmeraldAccent,
                    ),
                ) {
                    Text(
                        text = "APPROVE",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Button(
                    onClick = onQuarantineGate,
                    enabled = gateActionable,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TopologyTheme.AmberAccent.copy(alpha = 0.24f),
                        contentColor = TopologyTheme.AmberAccent,
                    ),
                ) {
                    Text(
                        text = "QUARANTINE",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun TraceStepCard(step: AgentTraceStep) {
    val roleColor = if (step.isAnomaly) TopologyTheme.CrimsonAlert else TopologyTheme.agentColor(step.agentRole)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (step.isAnomaly) Color(0x44EF4444) else TopologyTheme.CardSurface,
                RoundedCornerShape(10.dp),
            )
            .border(
                1.dp,
                roleColor.copy(alpha = if (step.isAnomaly) 0.85f else 0.40f),
                RoundedCornerShape(10.dp),
            )
            .padding(9.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "#${step.sequence} ${step.agentRole.shortCode} · ${step.phase}",
                color = roleColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = step.timestampLabel,
                color = TopologyTheme.TextSecondary,
                fontSize = 10.sp,
            )
        }
        Text(
            text = step.toolCall,
            color = TopologyTheme.CyanAccent,
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace,
        )
        Text(
            text = step.reasoning,
            color = TopologyTheme.TextPrimary,
            fontSize = 11.sp,
            lineHeight = 14.sp,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            val conf = String.format(Locale.US, "%.0f%%", step.confidenceScore * 100f)
            val risk = String.format(Locale.US, "%.2f", step.riskScore)
            Text(
                text = "Conf $conf · Risk $risk",
                color = if (step.riskScore >= 0.75f) TopologyTheme.CrimsonAlert else TopologyTheme.TextSecondary,
                fontSize = 10.sp,
            )
            Text(
                text = "sha256:${step.sha256Hash.take(12)}…",
                color = TopologyTheme.TextSecondary,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
            )
        }
    }
}

@Composable
private fun AuditReceiptCard(receipt: AuditReceipt) {
    val decisionColor = TopologyTheme.stateColor(receipt.decision)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(decisionColor.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
            .border(1.2.dp, decisionColor.copy(alpha = 0.75f), RoundedCornerShape(12.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "RECEIPT ${receipt.receiptId}",
                color = decisionColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = receipt.decision.label,
                color = decisionColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        Text(
            text = "${receipt.scenarioTitle} · ${receipt.stepCount} steps · ${receipt.engineMode}",
            color = TopologyTheme.TextPrimary,
            fontSize = 10.sp,
        )
        Text(
            text = "Peak Risk: ${String.format(Locale.US, "%.2f", receipt.peakRiskScore)} · Mean Conf: ${String.format(Locale.US, "%.0f%%", receipt.meanConfidence * 100f)} · ${receipt.timestampUtc}",
            color = TopologyTheme.TextSecondary,
            fontSize = 10.sp,
        )
        Text(
            text = receipt.sha256Digest,
            color = TopologyTheme.TextPrimary,
            fontSize = 9.sp,
            fontFamily = FontFamily.Monospace,
        )
    }
}
