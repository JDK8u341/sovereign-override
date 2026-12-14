package com.sovereign.override.defense;

public enum TelemetryType {
    BLOCKED_KILL("INTERCEPTED", true),
    BLOCKED_HEALTH_TAMPER("INTERCEPTED", true),
    BLOCKED_ENTITY_REMOVE("INTERCEPTED", true),
    BLOCKED_GAMEMODE_FORCE("INTERCEPTED", true),
    BLOCKED_DISCONNECT("KERNEL_LOCK", true),
    BLOCKED_KERNEL_EXIT("KERNEL_BREACH_DENIED", true),
    BLOCKED_INVENTORY_WIPE("INTERCEPTED", true),
    BLOCKED_DEBUFF("PURGED", false),
    BLOCKED_JUMPSCARE("OVERRIDE // DENIED", true),
    PRIVILEGE_STRIPPED("PRIVILEGE REVOKED", false),
    AI_HIJACKED("AI SUBJUGATED", false),
    CODE_PARRY("CODE PARRY", false),
    ORBITAL_LOCK("ORBITAL LANCE", false),
    WRATH_OF_HEAVEN("WRATH OF HEAVEN", true),
    ENTITY_PURGED("ENTITY ERASED", true),
    RESPAWN_SUPPRESSED("CONTAINMENT", false),
    REALITY_ROLLBACK("REALITY REWIND", false),
    LAST_STAND_REVOKED("DEATH REVOKED", true),
    ASCEND_ACTIVATED("PROTOCOL: ASCEND", false),
    ASCEND_DISENGAGED("PROTOCOL: STANDBY", false);

    private final String badge;
    private final boolean crimsonAlert;

    TelemetryType(String badge, boolean crimsonAlert) {
        this.badge = badge;
        this.crimsonAlert = crimsonAlert;
    }

    public String badge() {
        return badge;
    }

    public boolean isCrimsonAlert() {
        return crimsonAlert;
    }
}
