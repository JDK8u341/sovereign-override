package com.sovereign.override.combat;

import com.sovereign.override.SovereignConstants;
import com.sovereign.override.core.SovereignFeature;
import com.sovereign.override.core.SovereignInternalContext;
import com.sovereign.override.core.SovereignPermissions;
import com.sovereign.override.core.SovereignStateManager;
import com.sovereign.override.core.TimeDilationManager;
import com.sovereign.override.defense.SovereignDamageEngine;
import com.sovereign.override.defense.TelemetryBus;
import com.sovereign.override.defense.TelemetryType;
import com.sovereign.override.defense.ThreatIntelligence;
import com.sovereign.override.network.S2CVfxPacket;
import com.sovereign.override.platform.Services;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Dual-Track Last-Stand "Death-Shatter" System:
 * Even while playing normally in DORMANT survival horror mode, when a lethal blow (or Hardcore Revival
 * downed state!) strikes an authorized player, time freezes to 0.05x for 3.0 seconds with a dramatic prompt:
 *   [CRITICAL THREAT DETECTED // PRESS R TO REVOKE REALITY]
 * Pressing R shatters the death overlay, rescues from Hardcore Revival, heals 100%, blasts attackers back,
 * and bursts directly into Ascended Sovereign Mode. Ignoring it lets death resolve naturally!
 */
public final class LastStandSystem {
    private static final long WINDOW_TICKS = 65L; // ~3.25 seconds
    private static final long COOLDOWN_MS = 12_000L;
    private static final Map<UUID, Long> LAST_TRIGGER_MS = new ConcurrentHashMap<>();

    private LastStandSystem() {}

    /**
     * Attempts to catch a lethal blow on a DORMANT authorized player and open the Last-Stand window.
     * Returns true if lethal damage was intercepted into the Last-Stand emergency window.
     */
    public static boolean tryInterceptLethalBlow(ServerPlayer player) {
        if (player == null || SovereignStateManager.isAscended(player)) {
            return false;
        }
        if (!SovereignPermissions.canUse(player, SovereignFeature.ASCEND)) {
            return false;
        }
        SovereignStateManager.PlayerSovereignData data = SovereignStateManager.getOrCreate(player.getUUID());
        if (data.lastStandWindowActive) {
            return true; // Still inside the 3s decision window!
        }

        long now = System.currentTimeMillis();
        long prev = LAST_TRIGGER_MS.getOrDefault(player.getUUID(), 0L);
        if (now - prev < COOLDOWN_MS) {
            return false;
        }
        LAST_TRIGGER_MS.put(player.getUUID(), now);

        data.lastStandWindowActive = true;
        data.lastStandExpiresAtTick = player.level().getGameTime() + WINDOW_TICKS;

        SovereignInternalContext.runTrusted(() -> player.setHealth(1.0F));
        TimeDilationManager.recomputeEmitter(player, data);
        SovereignStateManager.syncToClient(player);

        Services.PLATFORM.sendToPlayer(player, S2CVfxPacket.simple(
                S2CVfxPacket.VfxType.LAST_STAND_PROMPT,
                player.getX(), player.getY() + 1.0, player.getZ(),
                0, 0, 0, 1.0F, (int) WINDOW_TICKS
        ));
        return true;
    }

    /**
     * Called when the player slams R during the Last-Stand emergency window (or while downed by Hardcore Revival!).
     */
    public static void triggerRevokeReality(ServerPlayer player) {
        if (player == null || !SovereignPermissions.canUse(player, SovereignFeature.ASCEND)) {
            return;
        }
        SovereignStateManager.PlayerSovereignData data = SovereignStateManager.getOrCreate(player.getUUID());
        boolean wasLastStand = data.lastStandWindowActive || tryRescueHardcoreRevival(player);
        data.lastStandWindowActive = false;

        // Ascend immediately + full heal + purge effects + shatter blast!
        SovereignStateManager.setAscended(player, true);
        SovereignStateManager.addOverrideCharge(player, 50.0F);
        TimeDilationManager.recomputeEmitter(player, data);

        ServerLevel level = player.serverLevel();
        AABB blast = player.getBoundingBox().inflate(12.0D);
        for (Entity e : level.getEntities(player, blast,
                ent -> ent instanceof LivingEntity && !(ent instanceof Player) && !ThreatIntelligence.isProtectedFriendly(ent))) {
            Vec3 away = e.position().subtract(player.position());
            Vec3 push = away.lengthSqr() > 1.0E-4 ? away.normalize().scale(2.4).add(0, 0.7, 0) : new Vec3(0, 1.0, 0);
            SovereignDamageEngine.applySovereignDamage(level, e, player, 25.0F, push);
        }

        Services.PLATFORM.sendToTrackingAndSelf(player, S2CVfxPacket.simple(
                S2CVfxPacket.VfxType.LAST_STAND_SHATTER,
                player.getX(), player.getY() + 1.0, player.getZ(),
                0, 0, 0, 14.0F, wasLastStand ? 1 : 0
        ));

        TelemetryBus.reportAction(player, TelemetryType.LAST_STAND_REVOKED,
                "LETHAL STATE OVERRIDDEN :: REALITY RECLAIMED");
    }

    public static void tickServer(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            SovereignStateManager.PlayerSovereignData data = SovereignStateManager.getOrCreate(player.getUUID());
            if (!data.lastStandWindowActive) {
                // Also passively watch Hardcore Revival knocked-out state on Zombie Invade 100 Days!
                if (!data.ascended && isHardcoreRevivalKnockedOut(player)) {
                    tryInterceptLethalBlow(player);
                }
                continue;
            }
            if (player.level().getGameTime() >= data.lastStandExpiresAtTick) {
                // Player chose NOT to press R -> accept authentic survival death cleanly!
                data.lastStandWindowActive = false;
                TimeDilationManager.recomputeEmitter(player, data);
                SovereignStateManager.syncToClient(player);
                SovereignInternalContext.runTrusted(() -> player.hurt(player.damageSources().genericKill(), Float.MAX_VALUE));
            }
        }
    }

    /**
     * Soft reflection integration for Hardcore Revival (Zombie Invade 100 Days):
     * detects knocked-out state and revives the player cleanly without compile-time dependency.
     */
    private static boolean isHardcoreRevivalKnockedOut(ServerPlayer player) {
        if (!Services.PLATFORM.isModLoaded("hardcorerevival")) {
            return false;
        }
        try {
            Class<?> mgr = Class.forName("net.blay09.mods.hardcorerevival.HardcoreRevivalManager");
            Method getRevivalData = mgr.getMethod("getRevivalData", Player.class);
            Object revivalData = getRevivalData.invoke(null, player);
            if (revivalData != null) {
                Method isKnockedOut = revivalData.getClass().getMethod("isKnockedOut");
                Object res = isKnockedOut.invoke(revivalData);
                return Boolean.TRUE.equals(res);
            }
        } catch (Throwable ignored) {
            // Soft compat — ignore if version differs
        }
        return false;
    }

    private static boolean tryRescueHardcoreRevival(ServerPlayer player) {
        if (!Services.PLATFORM.isModLoaded("hardcorerevival")) {
            return false;
        }
        try {
            Class<?> mgr = Class.forName("net.blay09.mods.hardcorerevival.HardcoreRevivalManager");
            Method wakeup = mgr.getMethod("wakeup", Player.class, boolean.class);
            wakeup.invoke(null, player, true);
            return true;
        } catch (Throwable t) {
            SovereignConstants.LOGGER.debug("HardcoreRevival wakeup compat skipped: {}", t.getMessage());
            return false;
        }
    }

    public static void clearAll() {
        LAST_TRIGGER_MS.clear();
    }
}
