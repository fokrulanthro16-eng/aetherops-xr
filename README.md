# AetherOps XR

**AetherOps XR** is a native Kotlin **3D Multi-Agent AI Spatial War Room** built for **PICO OS 6** using the **PICO Spatial SDK (`com.pico.spatial:bom:6.3.4`)**. It visualizes autonomous multi-agent reasoning in real time as an interactive 3D Entity-Component-System (ECS) holographic topology surrounded by a multi-window SpatialUI governance cockpit with Human-in-the-Loop (HITL) approval gates and SHA-256 audit receipts.

---

## Core Capabilities

- **3D ECS Holographic Agent Topology (`AgentTopologyStage.kt`)**:
  - Central **Command Core** (`CoreSphere` + wireframe `CommandCoreCage` + dual orbital `Torus` rings + dynamic `PointLightComponent` and `DirectionalLightComponent`).
  - Four orbiting autonomous agent nodes (`Planner`, `Architect`, `Security Guard`, `Executor`) rendered with distinct 3D meshes, halo rings, radial capsule tethers, and per-frame `SceneEvents.Update` animations driven by `OrchestrationState` (`IDLE`, `REASONING`, `ANOMALY_ALERT`, `QUARANTINED`, `APPROVED`).
  - Floating 3D `AttachmentPanel` telemetry badges and spatial tap-to-inspect (`detectSpatialTapGesture`) on any 3D agent node or the Command Core.
- **Multi-Window SpatialUI Cockpit (`HomeStage.kt`, `ui/*`)**:
  - **Center Window (`DefaultWindowContainer`)**: Hosts the live status HUD and embedded 3D `AgentTopologySpatialView` in Shared Space.
  - **Left Wing (`SubwindowPlacement.Left`, angled +14°)**: `LeftMissionConsolePanel` with scenario launcher, Shared Space / Full Space toggle, Chaos Anomaly injector, and 3D Node Inspector.
  - **Right Wing (`SubwindowPlacement.Right`, angled -14°)**: `RightGovernanceAuditPanel` streaming live `AgentTraceStep` cards, SHA-256 hash chain digests, sealed `AuditReceipt` summary, and `APPROVE` / `QUARANTINE` HITL controls.
  - **Bottom Control Bar (`Toolbar`)**: `FloatingControlBar` with `Pause`/`Resume`, `Chaos`, `Reset Orbit`, `Reset All`, `Shared Space`/`Full Space` toggle, and an in-memory `SpatialPopup` for configuring an optional OpenAI/Gemini-compatible LLM endpoint.
- **Room-Scale Full Space Stage (`FullSpaceWarRoomStage.kt`)**:
  - Transitions smoothly from Shared Space to an unbounded room-scale Mixed Reality `Stage` (`AetherOpsFullSpaceStage`) via `LocalSpatialNavigator.openStage(...)` with `StageStyle.Mixed` and `UpperLimbRenderMode.Visible`, complete with an inline HUD for anomaly injection, HITL sign-off, and returning to Shared Space.
- **Hybrid Multi-Agent Engine & SHA-256 Audit Chain (`MultiAgentOrchestrator.kt`, `DeterministicHash.kt`, `OpenAiCompatibleClient.kt`)**:
  - Works out of the box offline using three built-in deterministic mission scenarios (`Zero-Day Cloud Incident Triage`, `Autonomous Drone Corridor Reroute`, `High-Value Wire Fraud Audit`), or optionally enriches step reasoning via any OpenAI/Gemini-compatible `/v1/chat/completions` endpoint with automatic offline fallback.
  - Links every trace step into a SHA-256 hash chain (`DeterministicHash.computeStepHash`) and seals the operator's final `APPROVE` or `QUARANTINE` decision into a verifiable `AuditReceipt`.

---

## Architecture

```text
app/src/main/java/com/aetherops/xr/
├── Main.kt                         # Entry point registering DefaultWindowContainer & Full Space Stage
├── platform/
│   ├── SpatialApplication.kt       # Application class launching mainApp()
│   └── LaunchActivity.kt           # SpatialLaunchActivity host
├── domain/
│   └── AgentModels.kt              # AgentRole, OrchestrationState, ScenarioDefinition, WarRoomUiState
├── engine/
│   ├── MultiAgentOrchestrator.kt   # StateFlow orchestration, pause/reset, chaos injection, HITL gates
│   ├── ScenarioCatalog.kt          # 3 deterministic flagship scenarios + chaos anomaly templates
│   ├── OpenAiCompatibleClient.kt   # Optional REST enrichment via HttpURLConnection + org.json
│   └── DeterministicHash.kt        # SHA-256 trace chain and AuditReceipt digest computation
├── spatial/
│   ├── AgentTopologyStage.kt       # 3D ECS Command Core, orbiting agents, tethers, AttachmentPanels
│   ├── FullSpaceWarRoomStage.kt    # Full Space Stage wrapper with spatial HITL HUD
│   └── TopologyTheme.kt            # Color palette and Color4 state mappings
├── content/
│   └── HomeStage.kt                # Multi-window SpatialUI cockpit & space-state lifecycle wiring
└── ui/
    ├── LeftMissionConsolePanel.kt  # Scenario cards, Space toggle, Chaos button, 3D Node Inspector
    ├── RightGovernanceAuditPanel.kt# Live trace stream, AuditReceipt card, APPROVE / QUARANTINE gates
    └── FloatingControlBar.kt       # Bottom SpatialUI Toolbar & Hybrid LLM Settings SpatialPopup
```

---

## PICO Spatial SDK 6.3 Features Used

- **App & Window Containers**: `SpatialAppScope`, `DefaultWindowContainer`, `Stage`, `Subwindow` (`SubwindowPlacement.Left` / `Right` with `Rotation3D`), `Toolbar`, `SpatialPopup`, and `PicoTheme`.
- **Space Management**: `LocalSpatialNavigator` (`openStage`, `closeStage`, `OpenStageResult.Allowed`), `StageStyle.Mixed`, `UpperLimbRenderMode.Visible`, and `context.getSelfSpaceState()` (`SpaceState.SHARED_SPACE` / `FULL_SPACE`).
- **3D ECS & Spatial Interaction**: `SpatialView`, `Entity`, `ModelEntity`, `MeshResource` (`createSphere`, `createBox`, `createCone`, `createCylinder`, `createTorus`, `createCapsule`), `PhysicallyBasedMaterial`, `UnlitMaterial` (`BlendingMode.TRANSPARENT`, `BlendingMode.ADD`, `PolygonFillMode.LINE`), `TransformComponent`, `DirectionalLightComponent`, `PointLightComponent`, `InteractableComponent`, `HoverEffectComponent`, `CollisionComponent`, `SceneEvents.Update`, `AttachmentPanel` (`AttachmentPanelStyle`), `detectSpatialTapGesture`, and `SpatialBuild.isSpatialPlatform()` (with a 2D interactive preview fallback for non-spatial environments).
- **Manifest Spatial Metadata**: Configured `pico.spatial.windowcontainer.*` attributes (`id`, `style`, `defaultsize="1360x820"`, `resizetype`, `worldscaletype`, `materialbackground`) plus 3D/SDF spatial launcher icon metadata (`icon.3d.list`, `icon.sdf.list`).

---

## Running on PICO Emulator / PICO OS 6 Device

### Prerequisites

- **Android Studio** (AGP `8.13.2`, Kotlin `2.1.20`, Compile/Target/Min SDK `35`, `arm64-v8a` ABI)
- **PICO OS 6 Emulator** (via PICO Developer Tools / Android Emulator) or a physical PICO headset running **PICO OS 6**
- Network access to Maven Central, Google Maven, and `https://artifact.bytedance.com/repository/Volcengine` for resolving `com.pico.spatial:bom:6.3.4`

### Build & Launch Steps

1. Clone the repository and open the root folder in Android Studio (or build from terminal):
   ```bash
   git clone https://github.com/fokrulanthro16-eng/aetherops-xr.git
   cd aetherops-xr
   ./gradlew assembleDebug
   ```
2. Start the **PICO OS 6 Emulator** and verify ADB connectivity:
   ```bash
   adb devices
   ```
3. Install and launch the debug APK on the emulator/headset:
   ```bash
   ./gradlew installDebug
   adb shell am start -n com.aetherops.xr/.platform.LaunchActivity
   ```
4. **(Optional) Live LLM Mode**: Click **`LLM: Offline`** in the bottom floating toolbar inside the cockpit to enter an OpenAI-compatible or Gemini-compatible endpoint URL, model name, and Bearer API key (stored in memory only). Without an API key, all scenarios run deterministically offline.

---

## License

Licensed under the **MIT License**. See [LICENSE](LICENSE) for details.
