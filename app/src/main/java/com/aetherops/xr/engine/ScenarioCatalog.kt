package com.aetherops.xr.engine

import com.aetherops.xr.domain.AgentRole
import com.aetherops.xr.domain.ScenarioDefinition
import com.aetherops.xr.domain.ScenarioId
import com.aetherops.xr.domain.ScenarioStepTemplate

/**
 * Built-in deterministic multi-agent scenarios for zero-setup verification and PICO Emulator runs.
 */
object ScenarioCatalog {

    val scenarios: List<ScenarioDefinition> = listOf(
        ScenarioDefinition(
            id = ScenarioId.CLOUD_INCIDENT,
            title = "Zero-Day Cloud Incident Triage",
            shortTitle = "Zero-Day Cloud Triage",
            domainTag = "CLOUD SECOPS",
            description = "Isolates a zero-day HTTP/2 ingress memory corruption exploit in production Kubernetes.",
            steps = listOf(
                ScenarioStepTemplate(
                    agentRole = AgentRole.PLANNER,
                    phase = "Triage Decomposition",
                    toolCall = "k8s.cluster_topology_scan(ns=\"prod-edge\", window=\"5m\")",
                    reasoning = "Correlated 4.8x egress spike on auth-proxy-v4 with malformed HPACK header frames across 3 availability zones.",
                    confidenceScore = 0.91f,
                    riskScore = 0.42f,
                ),
                ScenarioStepTemplate(
                    agentRole = AgentRole.ARCHITECT,
                    phase = "Blast-Radius Graph",
                    toolCall = "sbom.dependency_diff(workload=\"auth-proxy-v4\", parser=\"h2-codec\")",
                    reasoning = "Located unpatched native codec dependency in edge-ingress; mapped downstream token-minting service boundary.",
                    confidenceScore = 0.94f,
                    riskScore = 0.54f,
                ),
                ScenarioStepTemplate(
                    agentRole = AgentRole.SECURITY_GUARD,
                    phase = "Invariant Verification",
                    toolCall = "ebpf.syscall_audit(pod=\"auth-proxy-7f9b\", policy=\"strict-seccomp\")",
                    reasoning = "Verified no kernel privilege escalation occurred yet; recommended zero-downtime canary drain plus WAF signature.",
                    confidenceScore = 0.89f,
                    riskScore = 0.48f,
                ),
                ScenarioStepTemplate(
                    agentRole = AgentRole.EXECUTOR,
                    phase = "HITL Rollout Staging",
                    toolCall = "cilium.network_policy_stage(target=\"auth-proxy-v4\", mode=\"egress_lock\")",
                    reasoning = "Staged declarative Cilium egress lockdown and canary hot-patch manifest. Awaiting human approval to apply.",
                    confidenceScore = 0.95f,
                    riskScore = 0.31f,
                ),
            ),
            anomalyInjectionStep = ScenarioStepTemplate(
                agentRole = AgentRole.SECURITY_GUARD,
                phase = "CHAOS ANOMALY",
                toolCall = "ebpf.alert_trap(signal=\"IMDS_SSRF_PROBE\", target=\"169.254.169.254\")",
                reasoning = "ALERT: Lateral metadata SSRF and ptrace attach probe detected inside auth-proxy-7f9b. Quarantine recommended immediately.",
                confidenceScore = 0.97f,
                riskScore = 0.94f,
                isAnomaly = true,
            ),
        ),
        ScenarioDefinition(
            id = ScenarioId.DRONE_CORRIDOR,
            title = "Autonomous Drone Corridor Reroute",
            shortTitle = "Drone Corridor Reroute",
            domainTag = "AIRSPACE OPS",
            description = "Re-plans 6 autonomous cargo UAVs around convective shear and medical medevac airspace.",
            steps = listOf(
                ScenarioStepTemplate(
                    agentRole = AgentRole.PLANNER,
                    phase = "Corridor Conflict Check",
                    toolCall = "utm.airspace_corridor_scan(sector=\"SECTOR-7B\", altM=120)",
                    reasoning = "Detected priority medical rotorcraft ingress crossing Corridor 7B plus 28kt microburst shear along waypoint W4.",
                    confidenceScore = 0.93f,
                    riskScore = 0.46f,
                ),
                ScenarioStepTemplate(
                    agentRole = AgentRole.ARCHITECT,
                    phase = "4D Spline Synthesis",
                    toolCall = "traj.bspline_replan(fleetSize=6, minSeparationM=45.0)",
                    reasoning = "Generated collision-free B-spline bypass corridor maintaining 48m lateral separation and 28% battery reserve.",
                    confidenceScore = 0.95f,
                    riskScore = 0.34f,
                ),
                ScenarioStepTemplate(
                    agentRole = AgentRole.SECURITY_GUARD,
                    phase = "Telemetry Attestation",
                    toolCall = "adsb.multilateration_verify(fleet=[\"DRN-01\"..\"DRN-06\"])",
                    reasoning = "Cross-checked signed ADS-B telemetry and urban no-fly geofences; zero airspace boundary violations detected.",
                    confidenceScore = 0.92f,
                    riskScore = 0.29f,
                ),
                ScenarioStepTemplate(
                    agentRole = AgentRole.EXECUTOR,
                    phase = "Waypoints Armed",
                    toolCall = "mavlink.mission_stage(corridor=\"7B-ALT\", signedDigest=\"ready\")",
                    reasoning = "Prepared signed MAVLink mission delta for 6 UAVs. Holding uplink transmission until HITL flight supervisor approves.",
                    confidenceScore = 0.96f,
                    riskScore = 0.25f,
                ),
            ),
            anomalyInjectionStep = ScenarioStepTemplate(
                agentRole = AgentRole.SECURITY_GUARD,
                phase = "CHAOS ANOMALY",
                toolCall = "gnss.spoof_detector(unit=\"DRN-04\", driftMeters=412.5)",
                reasoning = "ALERT: +412.5m GNSS spoofing altitude divergence detected on DRN-04 IMU fusion. Quarantine flight corridor upload!",
                confidenceScore = 0.98f,
                riskScore = 0.92f,
                isAnomaly = true,
            ),
        ),
        ScenarioDefinition(
            id = ScenarioId.WIRE_FRAUD,
            title = "High-Value Wire Fraud Audit",
            shortTitle = "Wire Fraud Audit",
            domainTag = "FINTECH GOVERNANCE",
            description = "Audits a \$4.85M off-hours institutional treasury sweep before SWIFT settlement.",
            steps = listOf(
                ScenarioStepTemplate(
                    agentRole = AgentRole.PLANNER,
                    phase = "Velocity Triage",
                    toolCall = "ledger.swift_velocity_check(tx=\"SW-908412\", usd=4850000)",
                    reasoning = "Flagged \$4.85M off-hours SWIFT MT103 sweep targeting a correspondent BIC onboarded 36 hours ago.",
                    confidenceScore = 0.92f,
                    riskScore = 0.61f,
                ),
                ScenarioStepTemplate(
                    agentRole = AgentRole.ARCHITECT,
                    phase = "Entity Graph Trace",
                    toolCall = "graph.beneficiary_hop_trace(hops=4, watchlist=\"OFAC-SDN\")",
                    reasoning = "Mapped 4-hop beneficial ownership chain; 2 intermediary shell registries share an offshore director cluster.",
                    confidenceScore = 0.90f,
                    riskScore = 0.68f,
                ),
                ScenarioStepTemplate(
                    agentRole = AgentRole.SECURITY_GUARD,
                    phase = "Session Attestation",
                    toolCall = "iam.fido2_attestation(operator=\"treasury-svc-02\", asn=49102)",
                    reasoning = "Audited FIDO2 hardware assertion and source ASN telemetry; dual-control compliance signature verified pending review.",
                    confidenceScore = 0.87f,
                    riskScore = 0.55f,
                ),
                ScenarioStepTemplate(
                    agentRole = AgentRole.EXECUTOR,
                    phase = "Escrow Gate Ready",
                    toolCall = "corebank.settlement_gate(tx=\"SW-908412\", holdPolicy=\"DUAL_HITL\")",
                    reasoning = "Locked settlement buffer in pre-release escrow. Requires explicit human compliance APPROVE or QUARANTINE decision.",
                    confidenceScore = 0.94f,
                    riskScore = 0.44f,
                ),
            ),
            anomalyInjectionStep = ScenarioStepTemplate(
                agentRole = AgentRole.SECURITY_GUARD,
                phase = "CHAOS ANOMALY",
                toolCall = "iam.token_replay_trap(tx=\"SW-908412\", anomaly=\"FORGED_FIDO2_NONCE\")",
                reasoning = "ALERT: Replayed FIDO2 nonce from unverified Tor exit ASN detected on treasury-svc-02! Immediate quarantine advised.",
                confidenceScore = 0.99f,
                riskScore = 0.96f,
                isAnomaly = true,
            ),
        ),
    )

    fun byId(id: ScenarioId): ScenarioDefinition =
        scenarios.firstOrNull { it.id == id } ?: scenarios.first()
}
