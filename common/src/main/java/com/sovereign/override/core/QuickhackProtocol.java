package com.sovereign.override.core;

/**
 * Context-sensitive Diegetic Spatial Quickhack Protocols.
 * Replaces cluttered 2D ClickGUI windows with focused 3D world-space protocol stacks.
 */
public enum QuickhackProtocol {
    // --- Entity-Targeted Protocols (queueable up to 4 chained combos!) ---
    DEPRIVILEGE(TargetContext.ENTITY, "DEPRIVILEGE", "protocol.sovereign_override.deprivilege", false, SovereignFeature.DEPRIVILEGE),
    HIJACK_FREEZE(TargetContext.ENTITY, "AI::FREEZE", "protocol.sovereign_override.hijack_freeze", false, SovereignFeature.AI_HIJACK),
    HIJACK_FLEE(TargetContext.ENTITY, "AI::PANIC_FLEE", "protocol.sovereign_override.hijack_flee", false, SovereignFeature.AI_HIJACK),
    HIJACK_INFIGHT(TargetContext.ENTITY, "AI::INFIGHT", "protocol.sovereign_override.hijack_infight", false, SovereignFeature.AI_HIJACK),
    GRAV_SLAM(TargetContext.ENTITY, "GRAV::SLAM", "protocol.sovereign_override.grav_slam", false, SovereignFeature.SANDEVISTAN),
    ORBITAL_LANCE(TargetContext.ENTITY, "ORBITAL::LANCE", "protocol.sovereign_override.orbital_lance", false, SovereignFeature.ORBITAL_LANCE),
    WRATH_OF_HEAVEN(TargetContext.ENTITY, "WRATH::HEAVEN", "protocol.sovereign_override.wrath_of_heaven", true, SovereignFeature.WRATH_OF_HEAVEN),
    EXECUTION_PURGE(TargetContext.ENTITY, "EXEC::PURGE", "protocol.sovereign_override.execution_purge", true, SovereignFeature.EXECUTION),

    // --- Sky / Open-Air Self & World Directives (instant execute/toggle) ---
    TRUE_SIGHT_SWEEP(TargetContext.WORLD, "REALITY::SCAN", "protocol.sovereign_override.true_sight_sweep", false, SovereignFeature.ASCEND),
    TOGGLE_PHASE_WALK(TargetContext.WORLD, "PHASE::WALK", "protocol.sovereign_override.phase_walk", false, SovereignFeature.SANDEVISTAN),
    TOGGLE_SANDEVISTAN(TargetContext.WORLD, "SANDEVISTAN", "protocol.sovereign_override.sandevistan", false, SovereignFeature.SANDEVISTAN),
    TOGGLE_STEALTH_FLIGHT(TargetContext.WORLD, "SOVEREIGN::FLIGHT", "protocol.sovereign_override.stealth_flight", false, SovereignFeature.ASCEND),
    REALITY_ROLLBACK(TargetContext.WORLD, "REALITY::ROLLBACK", "protocol.sovereign_override.reality_rollback", false, SovereignFeature.REALITY_ROLLBACK),
    TRACE_RECENT_HOSTILE(TargetContext.WORLD, "TRACE::SMITE", "protocol.sovereign_override.trace_hostile", true, SovereignFeature.ORBITAL_LANCE);

    public enum TargetContext {
        ENTITY,
        WORLD
    }

    private final TargetContext context;
    private final String codeTag;
    private final String translationKey;
    private final boolean crimson;
    private final SovereignFeature requiredFeature;

    QuickhackProtocol(TargetContext context, String codeTag, String translationKey, boolean crimson, SovereignFeature requiredFeature) {
        this.context = context;
        this.codeTag = codeTag;
        this.translationKey = translationKey;
        this.crimson = crimson;
        this.requiredFeature = requiredFeature;
    }

    public TargetContext context() {
        return context;
    }

    public String codeTag() {
        return codeTag;
    }

    public String translationKey() {
        return translationKey;
    }

    public boolean isCrimson() {
        return crimson;
    }

    public SovereignFeature requiredFeature() {
        return requiredFeature;
    }

    public static QuickhackProtocol[] entityProtocols() {
        return new QuickhackProtocol[]{
                DEPRIVILEGE, HIJACK_FREEZE, HIJACK_FLEE, HIJACK_INFIGHT,
                GRAV_SLAM, ORBITAL_LANCE, WRATH_OF_HEAVEN, EXECUTION_PURGE
        };
    }

    public static QuickhackProtocol[] worldDirectives() {
        return new QuickhackProtocol[]{
                TRUE_SIGHT_SWEEP, TOGGLE_PHASE_WALK, TOGGLE_SANDEVISTAN,
                TOGGLE_STEALTH_FLIGHT, REALITY_ROLLBACK, TRACE_RECENT_HOSTILE
        };
    }
}
