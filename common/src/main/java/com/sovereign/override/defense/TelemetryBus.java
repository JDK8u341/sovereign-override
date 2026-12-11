package com.sovereign.override.defense;

import com.sovereign.override.SovereignConstants;
import com.sovereign.override.core.SovereignStateManager;
import com.sovereign.override.network.S2CTelemetryPacket;
import com.sovereign.override.platform.Services;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Central event bus converting low-level security interceptions into throttled, high-impact
 * client HUD feedback and Sovereign Override energy charges.
 */
public final class TelemetryBus {
    private static final long THROTTLE_WINDOW_MS = 500L;
    private static final Map<String, ThrottleBucket> THROTTLE_MAP = new ConcurrentHashMap<>();
    private static final AtomicLong TOTAL_INTERCEPTS = new AtomicLong(0L);

    private TelemetryBus() {}

    public static void reportIntercept(ServerPlayer player, TelemetryType type, String detail, CallerInspector.CallerOrigin origin, float chargeReward) {
        TOTAL_INTERCEPTS.incrementAndGet();
        if (origin != null) {
            ThreatIntelligence.learnHostileCaller(origin);
        }
        if (player == null) {
            return;
        }

        String source = origin != null ? origin.displayTag() : "External";
        String key = player.getUUID() + "|" + type.name() + "|" + source;
        long now = System.currentTimeMillis();

        ThrottleBucket bucket = THROTTLE_MAP.computeIfAbsent(key, ignored -> new ThrottleBucket());
        int suppressedSinceLast;
        synchronized (bucket) {
            bucket.count++;
            if (now - bucket.lastSentMs < THROTTLE_WINDOW_MS) {
                return;
            }
            suppressedSinceLast = bucket.count;
            bucket.count = 0;
            bucket.lastSentMs = now;
        }

        if (chargeReward > 0.0F) {
            SovereignStateManager.addOverrideCharge(player, chargeReward);
        }

        String formatted = detail + " <- " + source;
        SovereignConstants.LOGGER.debug("[{}] {} (x{})", type.badge(), formatted, suppressedSinceLast);
        Services.PLATFORM.sendToPlayer(player, new S2CTelemetryPacket(type, formatted, suppressedSinceLast));
    }

    public static void reportAction(ServerPlayer player, TelemetryType type, String detail) {
        if (player == null) {
            return;
        }
        Services.PLATFORM.sendToPlayer(player, new S2CTelemetryPacket(type, detail, 1));
    }

    public static long getTotalIntercepts() {
        return TOTAL_INTERCEPTS.get();
    }

    public static void clear() {
        THROTTLE_MAP.clear();
        TOTAL_INTERCEPTS.set(0L);
    }

    private static final class ThrottleBucket {
        long lastSentMs = 0L;
        int count = 0;
    }
}
