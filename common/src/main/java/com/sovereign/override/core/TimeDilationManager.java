package com.sovereign.override.core;

import com.sovereign.override.defense.ThreatIntelligence;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Selective Server-Side Bullet-Time Engine (LAN / Co-op safe!).
 * Slows non-player hostile entities and projectiles around authorized players without
 * freezing other players' clients or crashing server TPS.
 */
public final class TimeDilationManager {
    public static final int QUICKHACK_DIVISOR = 20;   // 0.05x bullet-time while holding Quickhack
    public static final int SANDEVISTAN_DIVISOR = 5;  // 0.20x combat Sandevistan slow-mo
    private static final double QUICKHACK_RADIUS_SQ = 64.0 * 64.0;
    private static final double SANDEVISTAN_RADIUS_SQ = 48.0 * 48.0;

    private static final Map<UUID, Integer> ACTIVE_EMITTERS = new ConcurrentHashMap<>();

    private TimeDilationManager() {}

    public static void setQuickhackHold(ServerPlayer player, boolean holding) {
        if (player == null) {
            return;
        }
        SovereignStateManager.PlayerSovereignData data = SovereignStateManager.getOrCreate(player.getUUID());
        data.quickhackHolding = holding;
        recomputeEmitter(player, data);
    }

    public static void setSandevistan(ServerPlayer player, boolean active) {
        if (player == null) {
            return;
        }
        SovereignStateManager.PlayerSovereignData data = SovereignStateManager.getOrCreate(player.getUUID());
        data.sandevistanActive = active;
        recomputeEmitter(player, data);
        SovereignStateManager.syncToClient(player);
    }

    public static void recomputeEmitter(ServerPlayer player, SovereignStateManager.PlayerSovereignData data) {
        int divisor = 1;
        if (data.lastStandWindowActive || data.quickhackHolding) {
            divisor = QUICKHACK_DIVISOR;
        } else if (data.ascended && data.sandevistanActive) {
            divisor = SANDEVISTAN_DIVISOR;
        }

        if (divisor > 1) {
            ACTIVE_EMITTERS.put(player.getUUID(), divisor);
        } else {
            ACTIVE_EMITTERS.remove(player.getUUID());
        }
    }

    /**
     * Called from ServerLevelControlMixin.tickNonPassenger.
     * Returns true when this entity's tick should be skipped due to an active bullet-time field.
     */
    public static boolean shouldDilateEntityTick(ServerLevel level, Entity entity) {
        if (ACTIVE_EMITTERS.isEmpty() || entity == null || entity instanceof Player) {
            return false;
        }
        int strongestDivisor = 1;
        for (Map.Entry<UUID, Integer> entry : ACTIVE_EMITTERS.entrySet()) {
            int div = entry.getValue();
            if (div <= strongestDivisor) {
                continue;
            }
            Player emitter = level.getPlayerByUUID(entry.getKey());
            if (emitter == null || !emitter.isAlive()) {
                continue;
            }
            double maxDistSq = (div >= QUICKHACK_DIVISOR) ? QUICKHACK_RADIUS_SQ : SANDEVISTAN_RADIUS_SQ;
            if (entity.distanceToSqr(emitter) > maxDistSq) {
                continue;
            }
            // During Quickhack/Last-Stand freeze-frame, slow ALL nearby non-player mobs & projectiles.
            // During Sandevistan combat, protect friendly animals/villagers/pets so world feels smooth!
            if (div >= QUICKHACK_DIVISOR || entity instanceof Projectile || !ThreatIntelligence.isProtectedFriendly(entity)) {
                strongestDivisor = div;
            }
        }

        if (strongestDivisor <= 1) {
            return false;
        }
        // Deterministically allow 1 out of N ticks using entity ID offset so mobs don't all stutter on the same tick
        long slot = (level.getGameTime() + Math.abs(entity.getId())) % strongestDivisor;
        return slot != 0L;
    }

    public static void clearPlayer(UUID uuid) {
        ACTIVE_EMITTERS.remove(uuid);
    }

    public static void clearAll() {
        ACTIVE_EMITTERS.clear();
    }
}
