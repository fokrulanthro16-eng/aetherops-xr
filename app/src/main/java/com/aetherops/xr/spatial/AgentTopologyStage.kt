package com.aetherops.xr.spatial

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aetherops.xr.domain.AgentRole
import com.aetherops.xr.domain.OrchestrationState
import com.aetherops.xr.domain.WarRoomUiState
import com.aetherops.xr.spatial.TopologyTheme.toColor4
import com.pico.spatial.core.ecs.Axis
import com.pico.spatial.core.ecs.CollisionComponent
import com.pico.spatial.core.ecs.DirectionalLightComponent
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.HoverEffectComponent
import com.pico.spatial.core.ecs.InteractableComponent
import com.pico.spatial.core.ecs.ModelEntity
import com.pico.spatial.core.ecs.PointLightComponent
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.event.SceneEvents
import com.pico.spatial.core.ecs.resource.BlendingMode
import com.pico.spatial.core.ecs.resource.BoxOption
import com.pico.spatial.core.ecs.resource.CapsuleOption
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.ecs.resource.PhysicallyBasedMaterial
import com.pico.spatial.core.ecs.resource.PhysicsMaterialResource
import com.pico.spatial.core.ecs.resource.PolygonFillMode
import com.pico.spatial.core.ecs.resource.ShapeResource
import com.pico.spatial.core.ecs.resource.SphereOption
import com.pico.spatial.core.ecs.resource.UnlitMaterial
import com.pico.spatial.core.lifecycle.Cancellable
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.core.platform.SpatialBuild
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.content.AttachmentPanelStyle
import com.pico.spatial.ui.foundation.content.SpatialView
import com.pico.spatial.ui.foundation.gesture.TargetEntity
import com.pico.spatial.ui.foundation.gesture.detectSpatialTapGesture
import com.pico.spatial.ui.platform.Material
import kotlin.math.cos
import kotlin.math.sin

private const val CORE_ENTITY_NAME = "COMMAND_CORE"
private const val AGENT_NAME_PREFIX = "AGENT_"

private data class AgentNodeRig(
    val role: AgentRole,
    val root: Entity,
    val bodyMesh: ModelEntity,
    val bodyMaterial: PhysicallyBasedMaterial,
    val haloRing: ModelEntity,
    val haloMaterial: UnlitMaterial,
    val tether: ModelEntity,
    val tetherMaterial: UnlitMaterial,
)

private class TopologySceneRig(
    val stageRoot: Entity = Entity(),
    val coreRoot: Entity = Entity().apply { setName(CORE_ENTITY_NAME) },
    val coreMaterial: PhysicallyBasedMaterial = PhysicallyBasedMaterial.create(),
    val coreCageMaterial: UnlitMaterial = UnlitMaterial.create(),
    val outerRingMaterial: UnlitMaterial = UnlitMaterial.create(BlendingMode.TRANSLUCENT),
    val innerRingMaterial: UnlitMaterial = UnlitMaterial.create(BlendingMode.TRANSLUCENT),
    var coreSphere: ModelEntity? = null,
    var coreCage: ModelEntity? = null,
    var outerRing: ModelEntity? = null,
    var innerRing: ModelEntity? = null,
    var corePointLight: Entity? = null,
    val agents: MutableMap<AgentRole, AgentNodeRig> = mutableMapOf(),
    var elapsedSec: Float = 0f,
    var orbitPhaseRad: Float = 0f,
)

/**
 * 3D ECS holographic agent topology stage built natively on PICO SpatialView and ECS primitives.
 *
 * Hosts the central Command Core, orbital rings, 4 orbiting autonomous agents (Planner, Architect,
 * Security Guard, Executor), live holographic tethers, per-frame SceneEvents.Update animations,
 * floating 3D AttachmentPanel telemetry badges, and spatial tap-to-inspect interaction.
 */
@Composable
fun AgentTopologySpatialView(
    uiState: WarRoomUiState,
    isFullSpaceStage: Boolean,
    onSelectAgent: (AgentRole) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val rig = remember { TopologySceneRig() }
    var latestState by remember { mutableStateOf(uiState) }
    latestState = uiState

    var updateSubscription by remember { mutableStateOf<Cancellable?>(null) }
    var lastResetNonce by remember { mutableStateOf(uiState.layoutResetNonce) }
    var corePulseReadout by remember { mutableFloatStateOf(1f) }

    LaunchedEffect(uiState.layoutResetNonce) {
        if (uiState.layoutResetNonce != lastResetNonce) {
            lastResetNonce = uiState.layoutResetNonce
            rig.orbitPhaseRad = 0f
            rig.elapsedSec = 0f
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            updateSubscription?.cancel()
            updateSubscription = null
            rig.stageRoot.destroy(true)
        }
    }

    if (!SpatialBuild.isSpatialPlatform()) {
        // Fallback preview for non-spatial previews while keeping ECS logic intact on PICO OS 6.
        NonSpatialFallbackStage(
            uiState = uiState,
            onSelectAgent = onSelectAgent,
            modifier = modifier,
        )
        return
    }

    val stageAnchor = if (isFullSpaceStage) {
        Vector3(0f, 1.32f, -1.65f)
    } else {
        Vector3(0f, -0.02f, 0.05f)
    }
    val stageScale = if (isFullSpaceStage) 1.35f else 0.44f

    Box(modifier = modifier) {
        SpatialView(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectSpatialTapGesture(context = context, targetedToEntity = TargetEntity.any()) { tap ->
                        val role = resolveTappedAgent(tap.targetEntity)
                        if (role != null) {
                            onSelectAgent(role)
                        } else if (isDescendantOf(tap.targetEntity, CORE_ENTITY_NAME)) {
                            // Tapping Command Core focuses the active or default Planner agent.
                            onSelectAgent(latestState.activeAgent ?: AgentRole.PLANNER)
                        }
                    }
                },
            attachments = {
                AttachmentPanel(
                    id = "core_hud",
                    style = AttachmentPanelStyle(
                        backgroundMaterial = Material.Thin,
                        cornerRadius = 16.dp,
                    ),
                ) {
                    CoreTelemetryBadge(
                        uiState = latestState,
                        pulseScale = corePulseReadout,
                    )
                }
                AgentRole.entries.forEach { role ->
                    AttachmentPanel(
                        id = "badge_${role.name}",
                        style = AttachmentPanelStyle(
                            backgroundMaterial = Material.Thin,
                            cornerRadius = 12.dp,
                        ),
                    ) {
                        AgentFloatingBadge(
                            role = role,
                            isActive = latestState.activeAgent == role,
                            isSelected = latestState.selectedAgent == role,
                            isAnomalyAlert = latestState.orchestrationState == OrchestrationState.ANOMALY_ALERT &&
                                role == AgentRole.SECURITY_GUARD,
                            onClick = { onSelectAgent(role) },
                        )
                    }
                }
            },
            initial = { content, attachments ->
                rig.stageRoot.components[TransformComponent::class.java]?.apply {
                    setPosition(stageAnchor)
                    setScaleVector(Vector3(stageScale))
                }

                // Scene key directional light + dynamic core point light.
                val keyLight = Entity().apply {
                    setName("KeyLight")
                    components.set(DirectionalLightComponent(Color4(0.82f, 0.90f, 1.0f, 1f), 1400f))
                    components[TransformComponent::class.java]?.setEulerAngles(EulerAngles(-35f, 25f, 0f))
                }
                val pointLight = Entity().apply {
                    setName("CorePointLight")
                    components.set(PointLightComponent(TopologyTheme.stateColor4(latestState.orchestrationState), 3200f, 3.2f))
                    components[TransformComponent::class.java]?.setPosition(Vector3(0f, 0.12f, 0f))
                }
                rig.corePointLight = pointLight
                rig.stageRoot.addChild(keyLight)
                rig.stageRoot.addChild(pointLight)

                // Command Core hierarchy.
                rig.coreMaterial.apply {
                    setBaseColor(TopologyTheme.stateColor4(latestState.orchestrationState))
                    setEmissiveColor(TopologyTheme.stateEmissiveColor4(latestState.orchestrationState))
                    setMetallic(0.85f)
                    setRoughness(0.18f)
                }
                val coreSphere = ModelEntity(
                    MeshResource.createSphere(SphereOption(0.115f).setName("CommandCoreSphere")),
                    rig.coreMaterial,
                ).apply {
                    setName("CoreSphere")
                    components.set(InteractableComponent())
                    components.set(HoverEffectComponent())
                    components.set(
                        CollisionComponent(
                            collisionShape = listOf(ShapeResource.createSphere(0.14f)),
                            physicsMaterial = PhysicsMaterialResource(),
                        )
                    )
                }
                rig.coreSphere = coreSphere
                rig.coreRoot.addChild(coreSphere)

                rig.coreCageMaterial.apply {
                    setBaseColor(TopologyTheme.stateColor4(latestState.orchestrationState))
                    setPolygonFillMode(PolygonFillMode.LINE)
                }
                val coreCage = ModelEntity(
                    MeshResource.createBox(
                        BoxOption(Vector3(0.25f)).setCornerRadius(0.04f).setName("CommandCoreCage")
                    ),
                    rig.coreCageMaterial,
                )
                rig.coreCage = coreCage
                rig.coreRoot.addChild(coreCage)

                rig.outerRingMaterial.apply {
                    setBaseColor(Color4(0.22f, 0.74f, 0.97f, 0.55f))
                    setOpacity(0.60f)
                }
                val outerRing = ModelEntity(
                    MeshResource.createTorus(0.62f, 0.0075f),
                    rig.outerRingMaterial,
                ).apply {
                    components[TransformComponent::class.java]?.setEulerAngles(EulerAngles(90f, 0f, 0f))
                }
                rig.outerRing = outerRing
                rig.stageRoot.addChild(outerRing)

                rig.innerRingMaterial.apply {
                    setBaseColor(Color4(0.65f, 0.55f, 0.98f, 0.70f))
                    setOpacity(0.75f)
                }
                val innerRing = ModelEntity(
                    MeshResource.createTorus(0.29f, 0.006f),
                    rig.innerRingMaterial,
                ).apply {
                    components[TransformComponent::class.java]?.setEulerAngles(EulerAngles(68f, 18f, 0f))
                }
                rig.innerRing = innerRing
                rig.stageRoot.addChild(innerRing)

                attachments.entity("core_hud")?.let { hud ->
                    hud.components[TransformComponent::class.java]?.setPosition(Vector3(0f, 0.25f, 0f))
                    rig.coreRoot.addChild(hud)
                }
                rig.stageRoot.addChild(rig.coreRoot)

                // Four orbiting autonomous agent nodes + radial holographic tethers.
                rig.agents.clear()
                AgentRole.entries.forEach { role ->
                    val agentRoot = Entity().apply {
                        setName("$AGENT_NAME_PREFIX${role.name}")
                    }
                    val bodyMat = PhysicallyBasedMaterial.create().apply {
                        setBaseColor(TopologyTheme.agentColor4(role))
                        setEmissiveColor(TopologyTheme.agentColor4(role))
                        setMetallic(0.72f)
                        setRoughness(0.22f)
                    }
                    val mesh = createAgentMesh(role)
                    val bodyMesh = ModelEntity(mesh, bodyMat).apply {
                        setName("$AGENT_NAME_PREFIX${role.name}_MESH")
                        components.set(InteractableComponent())
                        components.set(HoverEffectComponent())
                        components.set(
                            CollisionComponent(
                                collisionShape = listOf(ShapeResource.createSphere(0.115f)),
                                physicsMaterial = PhysicsMaterialResource(),
                            )
                        )
                    }
                    agentRoot.addChild(bodyMesh)

                    val haloMat = UnlitMaterial.create(BlendingMode.TRANSLUCENT).apply {
                        setBaseColor(TopologyTheme.agentColor4(role))
                        setOpacity(0.45f)
                    }
                    val haloRing = ModelEntity(
                        MeshResource.createTorus(0.105f, 0.0055f),
                        haloMat,
                    ).apply {
                        components[TransformComponent::class.java]?.setEulerAngles(EulerAngles(90f, 0f, 0f))
                    }
                    agentRoot.addChild(haloRing)

                    val tetherMat = UnlitMaterial.create(BlendingMode.TRANSLUCENT).apply {
                        setBaseColor(TopologyTheme.agentColor4(role))
                        setOpacity(0.42f)
                    }
                    val tether = ModelEntity(
                        MeshResource.createCapsule(
                            CapsuleOption(role.orbitRadiusMeters, 0.0045f)
                                .setAxis(Axis.X)
                                .setName("Tether_${role.name}")
                        ),
                        tetherMat,
                    )
                    rig.stageRoot.addChild(tether)

                    attachments.entity("badge_${role.name}")?.let { badgeEntity ->
                        badgeEntity.components[TransformComponent::class.java]?.setPosition(Vector3(0f, 0.145f, 0f))
                        agentRoot.addChild(badgeEntity)
                    }

                    rig.stageRoot.addChild(agentRoot)
                    rig.agents[role] = AgentNodeRig(
                        role = role,
                        root = agentRoot,
                        bodyMesh = bodyMesh,
                        bodyMaterial = bodyMat,
                        haloRing = haloRing,
                        haloMaterial = haloMat,
                        tether = tether,
                        tetherMaterial = tetherMat,
                    )
                }

                content.addEntity(rig.stageRoot)

                // Register per-frame animation loop via SceneEvents.Update.
                updateSubscription?.cancel()
                updateSubscription = content.subscribe(SceneEvents.Update::class.java) { event ->
                    animateTopologyFrame(
                        rig = rig,
                        state = latestState,
                        deltaTime = event.deltaTime.coerceIn(0.001f, 0.05f),
                        onPulseUpdate = { corePulseReadout = it },
                    )
                }
            },
            update = { _, _ ->
                // Re-sync anchor transform when switching between Shared Space and Full Space.
                rig.stageRoot.components[TransformComponent::class.java]?.apply {
                    setPosition(stageAnchor)
                    setScaleVector(Vector3(stageScale))
                }
            },
        )
    }
}

private fun createAgentMesh(role: AgentRole): MeshResource = when (role) {
    AgentRole.PLANNER -> MeshResource.createSphere(SphereOption(0.068f).setName("Mesh_Planner"))
    AgentRole.ARCHITECT -> MeshResource.createBox(
        BoxOption(Vector3(0.115f)).setCornerRadius(0.025f).setName("Mesh_Architect")
    )
    AgentRole.SECURITY_GUARD -> MeshResource.createCone(0.145f, 0.072f)
    AgentRole.EXECUTOR -> MeshResource.createCylinder(0.135f, 0.055f)
}

private fun animateTopologyFrame(
    rig: TopologySceneRig,
    state: WarRoomUiState,
    deltaTime: Float,
    onPulseUpdate: (Float) -> Unit,
) {
    rig.elapsedSec += deltaTime
    val t = rig.elapsedSec

    val orbitSpeedRad = when (state.orchestrationState) {
        OrchestrationState.IDLE -> 0.24f
        OrchestrationState.REASONING -> if (state.isPaused) 0.06f else 0.78f
        OrchestrationState.ANOMALY_ALERT -> 1.35f
        OrchestrationState.QUARANTINED -> 0.04f
        OrchestrationState.APPROVED -> 0.36f
    }
    rig.orbitPhaseRad += orbitSpeedRad * deltaTime

    val pulse = when (state.orchestrationState) {
        OrchestrationState.ANOMALY_ALERT -> 1.0f + 0.16f * sin(t * 9.0f)
        OrchestrationState.REASONING -> 1.0f + 0.07f * sin(t * 4.5f)
        OrchestrationState.APPROVED -> 1.0f + 0.05f * sin(t * 2.5f)
        else -> 1.0f + 0.03f * sin(t * 1.8f)
    }
    onPulseUpdate(pulse)

    val stateColor4 = TopologyTheme.stateColor4(state.orchestrationState)
    val stateEmissive = TopologyTheme.stateEmissiveColor4(state.orchestrationState, pulse)

    rig.coreMaterial.apply {
        setBaseColor(stateColor4)
        setEmissiveColor(stateEmissive)
    }
    rig.coreCageMaterial.setBaseColor(stateColor4)
    rig.outerRingMaterial.setBaseColor(stateColor4)
    rig.corePointLight?.components?.get(PointLightComponent::class.java)?.color = stateColor4

    rig.coreSphere?.components?.get(TransformComponent::class.java)?.apply {
        setScaleVector(Vector3(pulse))
        setEulerAngles(EulerAngles(t * 22f, t * 40f, 0f))
    }
    rig.coreCage?.components?.get(TransformComponent::class.java)?.apply {
        val cageSpin = if (state.orchestrationState == OrchestrationState.ANOMALY_ALERT) 95f else 28f
        setEulerAngles(EulerAngles(-t * cageSpin * 0.6f, -t * cageSpin, t * 15f))
    }
    rig.innerRing?.components?.get(TransformComponent::class.java)?.apply {
        setEulerAngles(EulerAngles(68f + 10f * sin(t * 1.4f), t * 34f, 0f))
    }

    rig.agents.values.forEach { node ->
        val baseAngleRad = Math.toRadians(node.role.orbitAngleDeg.toDouble()).toFloat()
        val angleRad = baseAngleRad + rig.orbitPhaseRad
        val r = node.role.orbitRadiusMeters
        val x = cos(angleRad) * r
        val z = sin(angleRad) * r
        val bob = 0.038f * sin(t * 2.2f + baseAngleRad)

        val isActive = state.activeAgent == node.role
        val isSelected = state.selectedAgent == node.role
        val isAlertTarget = state.orchestrationState == OrchestrationState.ANOMALY_ALERT &&
            node.role == AgentRole.SECURITY_GUARD

        val nodeScale = when {
            isAlertTarget -> 1.34f + 0.14f * sin(t * 11f)
            isActive -> 1.26f + 0.06f * sin(t * 5f)
            isSelected -> 1.18f
            else -> 0.96f
        }

        node.root.components[TransformComponent::class.java]?.setPosition(Vector3(x, bob, z))
        node.bodyMesh.components[TransformComponent::class.java]?.apply {
            setScaleVector(Vector3(nodeScale))
            setEulerAngles(EulerAngles(0f, t * (if (isActive) 75f else 28f), 0f))
        }

        val accent = if (isAlertTarget) TopologyTheme.CrimsonAlert.toColor4() else TopologyTheme.agentColor4(node.role)
        val emissiveGain = when {
            isAlertTarget -> 1.3f
            isActive -> 1.0f
            isSelected -> 0.78f
            state.orchestrationState == OrchestrationState.QUARANTINED -> 0.3f
            else -> 0.45f
        }
        node.bodyMaterial.apply {
            setBaseColor(accent)
            setEmissiveColor(Color4(accent.red * emissiveGain, accent.green * emissiveGain, accent.blue * emissiveGain, 1f))
        }

        node.haloRing.components[TransformComponent::class.java]?.apply {
            val haloScale = if (isSelected || isActive || isAlertTarget) 1.32f else 0.95f
            setScaleVector(Vector3(haloScale))
            setEulerAngles(EulerAngles(90f + 12f * sin(t * 2f + baseAngleRad), t * 45f, 0f))
        }
        node.haloMaterial.apply {
            setBaseColor(accent)
            setOpacity(if (isSelected || isActive || isAlertTarget) 0.92f else 0.35f)
        }

        // Align radial holographic tether from origin (Command Core) to orbiting agent node.
        val angleDeg = Math.toDegrees(angleRad.toDouble()).toFloat()
        node.tether.components[TransformComponent::class.java]?.apply {
            setPosition(Vector3(x * 0.5f, bob * 0.5f, z * 0.5f))
            setEulerAngles(EulerAngles(0f, -angleDeg, 0f))
        }
        node.tetherMaterial.apply {
            setBaseColor(if (isAlertTarget) TopologyTheme.CrimsonAlert.toColor4() else accent)
            setOpacity(if (isActive || isAlertTarget) 0.90f else 0.32f)
        }
    }
}

private fun resolveTappedAgent(entity: Entity?): AgentRole? {
    var cursor = entity
    while (cursor != null) {
        val name = cursor.getName()
        if (name.startsWith(AGENT_NAME_PREFIX)) {
            val roleName = name.removePrefix(AGENT_NAME_PREFIX).substringBefore("_MESH")
            return AgentRole.entries.firstOrNull { it.name == roleName }
        }
        cursor = cursor.getParent()
    }
    return null
}

private fun isDescendantOf(entity: Entity?, ancestorName: String): Boolean {
    var cursor = entity
    while (cursor != null) {
        if (cursor.getName() == ancestorName) return true
        cursor = cursor.getParent()
    }
    return false
}

@Composable
private fun CoreTelemetryBadge(
    uiState: WarRoomUiState,
    pulseScale: Float,
) {
    val stateColor = TopologyTheme.stateColor(uiState.orchestrationState)
    Column(
        modifier = Modifier
            .background(Color(0xDD0B1220), RoundedCornerShape(14.dp))
            .border(1.2.dp, stateColor.copy(alpha = 0.75f), RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size((8 * pulseScale.coerceIn(0.9f, 1.25f)).dp)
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
        Text(
            text = uiState.activeScenario?.shortTitle ?: "AetherOps Command Core",
            color = TopologyTheme.TextPrimary,
            fontSize = 11.sp,
        )
    }
}

@Composable
private fun AgentFloatingBadge(
    role: AgentRole,
    isActive: Boolean,
    isSelected: Boolean,
    isAnomalyAlert: Boolean,
    onClick: () -> Unit,
) {
    val accent = if (isAnomalyAlert) TopologyTheme.CrimsonAlert else TopologyTheme.agentColor(role)
    val borderColor = when {
        isAnomalyAlert -> TopologyTheme.CrimsonAlert
        isSelected -> Color.White
        isActive -> accent
        else -> accent.copy(alpha = 0.45f)
    }
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xE00C1322))
            .border(if (isSelected || isActive) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(accent)
        )
        Column {
            Text(
                text = "${role.shortCode} · ${role.displayName}",
                color = TopologyTheme.TextPrimary,
                fontSize = 11.sp,
                fontWeight = if (isSelected || isActive) FontWeight.Bold else FontWeight.Medium,
            )
            val status = when {
                isAnomalyAlert -> "ALERT"
                isActive -> "ACTIVE"
                isSelected -> "INSPECTED"
                else -> "STANDBY"
            }
            Text(
                text = status,
                color = accent,
                fontSize = 9.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun NonSpatialFallbackStage(
    uiState: WarRoomUiState,
    onSelectAgent: (AgentRole) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .background(TopologyTheme.DeepSpaceBg, RoundedCornerShape(18.dp))
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CoreTelemetryBadge(uiState = uiState, pulseScale = 1f)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AgentRole.entries.forEach { role ->
                    AgentFloatingBadge(
                        role = role,
                        isActive = uiState.activeAgent == role,
                        isSelected = uiState.selectedAgent == role,
                        isAnomalyAlert = uiState.orchestrationState == OrchestrationState.ANOMALY_ALERT &&
                            role == AgentRole.SECURITY_GUARD,
                        onClick = { onSelectAgent(role) },
                    )
                }
            }
        }
    }
}
