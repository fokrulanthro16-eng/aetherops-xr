package com.aetherops.xr.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aetherops.xr.domain.LlmSettings
import com.aetherops.xr.domain.WarRoomUiState
import com.aetherops.xr.spatial.TopologyTheme
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.ButtonDefaults
import com.pico.spatial.ui.design.Switch
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.design.TextField
import com.pico.spatial.ui.design.windows.SpatialPopup
import com.pico.spatial.ui.design.windows.Toolbar

/**
 * Floating bottom SpatialUI Toolbar anchored beneath the main 3D War Room container.
 * Provides Pause/Resume, Chaos trigger, 3D Layout Reset, Session Reset, Space toggle,
 * and Hybrid Live LLM API endpoint configuration popup.
 */
@Composable
fun FloatingControlBar(
    uiState: WarRoomUiState,
    onTogglePause: () -> Unit,
    onInjectAnomaly: () -> Unit,
    onResetLayout: () -> Unit,
    onResetSession: () -> Unit,
    onToggleFullSpace: () -> Unit,
    onUpdateLlmSettings: (LlmSettings) -> Unit,
) {
    var showLlmPopup by remember { mutableStateOf(false) }

    Toolbar(cornerSize = 24.dp) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(
                onClick = onTogglePause,
                enabled = uiState.isStreaming,
                size = ButtonDefaults.Small,
            ) {
                Text(if (uiState.isPaused) "Resume" else "Pause", fontSize = 12.sp)
            }

            Button(
                onClick = onInjectAnomaly,
                size = ButtonDefaults.Small,
                colors = ButtonDefaults.buttonColors(
                    containerColor = TopologyTheme.CrimsonAlert.copy(alpha = 0.25f),
                    contentColor = TopologyTheme.CrimsonAlert,
                ),
            ) {
                Text("Chaos", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }

            Button(
                onClick = onResetLayout,
                size = ButtonDefaults.Small,
            ) {
                Text("Reset Orbit", fontSize = 12.sp)
            }

            Button(
                onClick = onResetSession,
                size = ButtonDefaults.Small,
            ) {
                Text("Reset All", fontSize = 12.sp)
            }

            Button(
                onClick = onToggleFullSpace,
                size = ButtonDefaults.Small,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (uiState.isFullSpace) {
                        TopologyTheme.VioletAccent.copy(alpha = 0.30f)
                    } else {
                        TopologyTheme.CyanAccent.copy(alpha = 0.22f)
                    },
                    contentColor = TopologyTheme.TextPrimary,
                ),
            ) {
                Text(if (uiState.isFullSpace) "Shared Space" else "Full Space", fontSize = 12.sp)
            }

            Box {
                Button(
                    onClick = { showLlmPopup = !showLlmPopup },
                    size = ButtonDefaults.Small,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (uiState.llmSettings.useLiveLlm && uiState.llmSettings.apiKey.isNotBlank()) {
                            TopologyTheme.EmeraldAccent.copy(alpha = 0.28f)
                        } else {
                            Color(0x44334155)
                        },
                        contentColor = TopologyTheme.TextPrimary,
                    ),
                ) {
                    Text(
                        if (uiState.llmSettings.useLiveLlm) "LLM: Hybrid" else "LLM: Offline",
                        fontSize = 12.sp,
                    )
                }

                if (showLlmPopup) {
                    LlmConfigSpatialPopup(
                        initialSettings = uiState.llmSettings,
                        onDismiss = { showLlmPopup = false },
                        onSave = { updated ->
                            onUpdateLlmSettings(updated)
                            showLlmPopup = false
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun LlmConfigSpatialPopup(
    initialSettings: LlmSettings,
    onDismiss: () -> Unit,
    onSave: (LlmSettings) -> Unit,
) {
    var useLive by remember(initialSettings) { mutableStateOf(initialSettings.useLiveLlm) }
    var endpoint by remember(initialSettings) { mutableStateOf(initialSettings.endpointUrl) }
    var model by remember(initialSettings) { mutableStateOf(initialSettings.modelName) }
    var apiKey by remember(initialSettings) { mutableStateOf(initialSettings.apiKey) }

    SpatialPopup(
        onDismissRequest = onDismiss,
        defaultMinWidth = Dp.Unspecified,
        defaultMinHeight = Dp.Unspecified,
    ) {
        Column(
            modifier = Modifier
                .width(420.dp)
                .background(Color(0xEE0B1220), RoundedCornerShape(18.dp))
                .border(1.dp, TopologyTheme.CyanAccent.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Hybrid LLM Engine Settings",
                color = TopologyTheme.TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "Optional OpenAI / Gemini-compatible endpoint. Falls back seamlessly to deterministic offline engine when disabled or offline.",
                color = TopologyTheme.TextSecondary,
                fontSize = 11.sp,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Enable Live LLM Enrichment", color = TopologyTheme.TextPrimary, fontSize = 13.sp)
                Switch(checked = useLive, onCheckedChange = { useLive = it })
            }
            TextField(
                value = endpoint,
                onValueChange = { endpoint = it },
                placeholder = { Text("https://api.openai.com/v1/chat/completions") },
            )
            TextField(
                value = model,
                onValueChange = { model = it },
                placeholder = { Text("gpt-4o-mini") },
            )
            TextField(
                value = apiKey,
                onValueChange = { apiKey = it },
                placeholder = { Text("Bearer API Key (kept in memory only)") },
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            ) {
                Button(onClick = onDismiss, size = ButtonDefaults.Small) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        onSave(
                            LlmSettings(
                                useLiveLlm = useLive,
                                endpointUrl = endpoint.trim(),
                                apiKey = apiKey.trim(),
                                modelName = model.trim().ifBlank { "gpt-4o-mini" },
                            )
                        )
                    },
                    size = ButtonDefaults.Small,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TopologyTheme.CyanAccent.copy(alpha = 0.3f),
                        contentColor = TopologyTheme.TextPrimary,
                    ),
                ) {
                    Text("Apply")
                }
            }
        }
    }
}
