package com.sovereign.override.core;

public enum SovereignFeature {
    ASCEND("ascend"),
    DEPRIVILEGE("deprivilege"),
    AI_HIJACK("ai_hijack"),
    SANDEVISTAN("sandevistan"),
    EXECUTION("execution"),
    ORBITAL_LANCE("orbital_lance"),
    WRATH_OF_HEAVEN("wrath_of_heaven"),
    REALITY_ROLLBACK("reality_rollback"),
    KERNEL_GUARD("kernel_guard");

    private final String key;

    SovereignFeature(String key) {
        this.key = key;
    }

    public String key() {
        return key;
    }
}
