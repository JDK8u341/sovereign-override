package com.sovereign.override.defense;

public enum TelemetryType {
    BLOCKED_KILL("拦截致命攻击", true),
    BLOCKED_HEALTH_TAMPER("拦截篡改血量", true),
    BLOCKED_ENTITY_REMOVE("拦截抹除实体", true),
    BLOCKED_GAMEMODE_FORCE("拦截强切模式", true),
    BLOCKED_DISCONNECT("内核锁死 · 驳回踢出", true),
    BLOCKED_KERNEL_EXIT("内核拦截 · 驳回强退", true),
    BLOCKED_INVENTORY_WIPE("拦截清空背包", true),
    BLOCKED_DEBUFF("负面效果已净化", false),
    BLOCKED_JUMPSCARE("覆写拦截 · 已粉碎", true),
    PRIVILEGE_STRIPPED("底层特权已剥离", false),
    AI_HIJACKED("AI 已被骇入支配", false),
    CODE_PARRY("代码弹反", false),
    ORBITAL_LOCK("天基智能光矛", false),
    WRATH_OF_HEAVEN("天道的怒火", true),
    ENTITY_PURGED("概念抹除完成", true),
    RESPAWN_SUPPRESSED("概念封印 · 压制复活", false),
    REALITY_ROLLBACK("现实快照回滚", false),
    LAST_STAND_REVOKED("死亡状态已驳回", true),
    ASCEND_ACTIVATED("降临协议 · 已启动", false),
    ASCEND_DISENGAGED("降临协议 · 已待机", false);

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
