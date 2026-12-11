package com.sovereign.override.core;

import java.util.function.Supplier;

/**
 * Thread-local trusted execution context so Sovereign Override's own internal mutations
 * (e.g. stripping health from a locked horror mob or restoring player state) bypass our own Mixin guards.
 */
public final class SovereignInternalContext {
    private static final ThreadLocal<Integer> TRUSTED_DEPTH = ThreadLocal.withInitial(() -> 0);

    private SovereignInternalContext() {}

    public static boolean isTrusted() {
        return TRUSTED_DEPTH.get() > 0;
    }

    public static void runTrusted(Runnable action) {
        TRUSTED_DEPTH.set(TRUSTED_DEPTH.get() + 1);
        try {
            action.run();
        } finally {
            int next = TRUSTED_DEPTH.get() - 1;
            if (next <= 0) {
                TRUSTED_DEPTH.remove();
            } else {
                TRUSTED_DEPTH.set(next);
            }
        }
    }

    public static <T> T supplyTrusted(Supplier<T> supplier) {
        TRUSTED_DEPTH.set(TRUSTED_DEPTH.get() + 1);
        try {
            return supplier.get();
        } finally {
            int next = TRUSTED_DEPTH.get() - 1;
            if (next <= 0) {
                TRUSTED_DEPTH.remove();
            } else {
                TRUSTED_DEPTH.set(next);
            }
        }
    }
}
