package com.sovereign.override.core;

/**
 * Context-sensitive Diegetic Spatial Quickhack Protocols.
 * Replaces cluttered 2D ClickGUI windows with focused 3D world-space protocol stacks.
 */
public enum QuickhackProtocol {
    // --- Entity-Targeted Protocols (queueable up to 4 chained combos!) ---
    DEPRIVILEGE(TargetContext.ENTITY, "底层剥权", "protocol.sovereign_override.deprivilege", false, SovereignFeature.DEPRIVILEGE),
    HIJACK_FREEZE(TargetContext.ENTITY, "AI定身", "protocol.sovereign_override.hijack_freeze", false, SovereignFeature.AI_HIJACK),
    HIJACK_FLEE(TargetContext.ENTITY, "恐惧逃窜", "protocol.sovereign_override.hijack_flee", false, SovereignFeature.AI_HIJACK),
    HIJACK_INFIGHT(TargetContext.ENTITY, "挑拨互殴", "protocol.sovereign_override.hijack_infight", false, SovereignFeature.AI_HIJACK),
    GRAV_SLAM(TargetContext.ENTITY, "引力砸击", "protocol.sovereign_override.grav_slam", false, SovereignFeature.SANDEVISTAN),
    ORBITAL_LANCE(TargetContext.ENTITY, "天基光矛", "protocol.sovereign_override.orbital_lance", false, SovereignFeature.ORBITAL_LANCE),
    WRATH_OF_HEAVEN(TargetContext.ENTITY, "天道的怒火", "protocol.sovereign_override.wrath_of_heaven", true, SovereignFeature.WRATH_OF_HEAVEN),
    EXECUTION_PURGE(TargetContext.ENTITY, "贴脸处决", "protocol.sovereign_override.execution_purge", true, SovereignFeature.EXECUTION),
    SEAL_SPECIES(TargetContext.ENTITY, "概念封印", "protocol.sovereign_override.seal_species", true, SovereignFeature.EXECUTION),

    // --- Sky / Open-Air Self & World Directives (instant execute/toggle) ---
    TRUE_SIGHT_SWEEP(TargetContext.WORLD, "现实重构波", "protocol.sovereign_override.true_sight_sweep", false, SovereignFeature.ASCEND),
    TOGGLE_PHASE_WALK(TargetContext.WORLD, "相位穿墙", "protocol.sovereign_override.phase_walk", false, SovereignFeature.SANDEVISTAN),
    TOGGLE_SANDEVISTAN(TargetContext.WORLD, "斯安威斯坦", "protocol.sovereign_override.sandevistan", false, SovereignFeature.SANDEVISTAN),
    TOGGLE_STEALTH_FLIGHT(TargetContext.WORLD, "主权浮空", "protocol.sovereign_override.stealth_flight", false, SovereignFeature.ASCEND),
    REALITY_ROLLBACK(TargetContext.WORLD, "现实回滚", "protocol.sovereign_override.reality_rollback", false, SovereignFeature.REALITY_ROLLBACK),
    CLEAR_QUARANTINE(TargetContext.WORLD, "解除封印", "protocol.sovereign_override.clear_quarantine", false, SovereignFeature.EXECUTION),
    TRACE_RECENT_HOSTILE(TargetContext.WORLD, "溯源反杀", "protocol.sovereign_override.trace_hostile", true, SovereignFeature.ORBITAL_LANCE);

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
                GRAV_SLAM, ORBITAL_LANCE, WRATH_OF_HEAVEN, EXECUTION_PURGE, SEAL_SPECIES
        };
    }

    public static QuickhackProtocol[] worldDirectives() {
        return new QuickhackProtocol[]{
                TRUE_SIGHT_SWEEP, TOGGLE_PHASE_WALK, TOGGLE_SANDEVISTAN,
                TOGGLE_STEALTH_FLIGHT, REALITY_ROLLBACK, CLEAR_QUARANTINE, TRACE_RECENT_HOSTILE
        };
    }
}
