package com.sovereign.override.core;

import com.sovereign.override.defense.EntityControlRegistry;
import com.sovereign.override.network.S2CStateSyncPacket;
import com.sovereign.override.network.S2CVfxPacket;
import com.sovereign.override.platform.Services;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks Stealth Sovereign State per player.
 * IMPORTANT: Never toggles vanilla GameType.CREATIVE so anti-creative horror mods cannot detect god-mode.
 */
public final class SovereignStateManager {
    private static final Map<UUID, PlayerSovereignData> PLAYER_STATES = new ConcurrentHashMap<>();

    private SovereignStateManager() {}

    public static PlayerSovereignData getOrCreate(UUID uuid) {
        return PLAYER_STATES.computeIfAbsent(uuid, ignored -> new PlayerSovereignData());
    }

    public static boolean isAscended(Player player) {
        if (player == null) {
            return false;
        }
        PlayerSovereignData data = PLAYER_STATES.get(player.getUUID());
        return data != null && data.ascended;
    }

    public static boolean isPhaseWalking(Player player) {
        if (player == null) {
            return false;
        }
        PlayerSovereignData data = PLAYER_STATES.get(player.getUUID());
        return data != null && data.ascended && data.phaseWalk;
    }

    public static boolean isStealthFlying(Player player) {
        if (player == null) {
            return false;
        }
        PlayerSovereignData data = PLAYER_STATES.get(player.getUUID());
        return data != null && data.ascended && data.stealthFlight;
    }

    public static boolean isTrueSightActive(Player player) {
        if (player == null) {
            return false;
        }
        PlayerSovereignData data = PLAYER_STATES.get(player.getUUID());
        return data != null && data.ascended && data.trueSight;
    }

    public static boolean isInLastStandWindow(Player player) {
        if (player == null) {
            return false;
        }
        PlayerSovereignData data = PLAYER_STATES.get(player.getUUID());
        return data != null && data.lastStandWindowActive;
    }

    public static boolean isProtectedFromCatastrophic(Player player) {
        if (player == null) {
            return false;
        }
        if (player instanceof ServerPlayer sp) {
            return SovereignPermissions.canUse(sp, SovereignFeature.KERNEL_GUARD);
        }
        return isAscended(player);
    }

    public static boolean toggleAscend(ServerPlayer player) {
        if (!SovereignPermissions.canUse(player, SovereignFeature.ASCEND)) {
            return false;
        }
        PlayerSovereignData data = getOrCreate(player.getUUID());
        setAscended(player, !data.ascended);
        return data.ascended;
    }

    public static void setAscended(ServerPlayer player, boolean active) {
        PlayerSovereignData data = getOrCreate(player.getUUID());
        data.ascended = active;
        data.lastStandWindowActive = false;
        if (active) {
            data.trueSight = true;
            SovereignInternalContext.runTrusted(() -> {
                if (player.getHealth() < player.getMaxHealth()) {
                    player.setHealth(player.getMaxHealth());
                }
                player.removeAllEffects();
                player.clearFire();
                player.setAirSupply(player.getMaxAirSupply());
                player.fallDistance = 0.0F;
            });
            data.ascendedGameTime = player.level().getGameTime();
            // Emit expanding Reality Scan Sphere VFX to player & nearby LAN teammates!
            Services.PLATFORM.sendToTrackingAndSelf(player, S2CVfxPacket.simple(
                    S2CVfxPacket.VfxType.REALITY_SCAN_WAVE,
                    player.getX(), player.getY() + 1.0, player.getZ(),
                    0.0, 0.0, 0.0, 64.0F, 0
            ));
        } else {
            data.phaseWalk = false;
            data.stealthFlight = false;
            data.sandevistanActive = false;
            data.quickhackHolding = false;
            data.trueSight = false;
            TimeDilationManager.recomputeEmitter(player, data);
        }
        syncToClient(player);
    }

    public static boolean togglePhaseWalk(ServerPlayer player) {
        PlayerSovereignData data = getOrCreate(player.getUUID());
        if (!data.ascended) {
            setAscended(player, true);
        }
        data.phaseWalk = !data.phaseWalk;
        if (data.phaseWalk) {
            data.stealthFlight = true;
        }
        syncToClient(player);
        return data.phaseWalk;
    }

    public static boolean toggleStealthFlight(ServerPlayer player) {
        PlayerSovereignData data = getOrCreate(player.getUUID());
        if (!data.ascended) {
            setAscended(player, true);
        }
        data.stealthFlight = !data.stealthFlight;
        syncToClient(player);
        return data.stealthFlight;
    }

    public static boolean toggleSandevistan(ServerPlayer player) {
        PlayerSovereignData data = getOrCreate(player.getUUID());
        if (!data.ascended) {
            setAscended(player, true);
        }
        TimeDilationManager.setSandevistan(player, !data.sandevistanActive);
        return data.sandevistanActive;
    }

    public static void syncToClient(ServerPlayer player) {
        PlayerSovereignData data = getOrCreate(player.getUUID());
        Services.PLATFORM.sendToPlayer(player, new S2CStateSyncPacket(
                data.ascended,
                data.phaseWalk,
                data.sandevistanActive,
                data.stealthFlight,
                data.trueSight,
                data.lastStandWindowActive,
                data.overrideCharge,
                EntityControlRegistry.getQuarantinedTypeIds()
        ));
    }

    public static void addOverrideCharge(ServerPlayer player, float delta) {
        PlayerSovereignData data = getOrCreate(player.getUUID());
        data.overrideCharge = Math.max(0.0F, Math.min(100.0F, data.overrideCharge + delta));
        syncToClient(player);
    }

    public static void recordRecentAttacker(ServerPlayer player, UUID attackerUuid) {
        if (player == null || attackerUuid == null) {
            return;
        }
        PlayerSovereignData data = getOrCreate(player.getUUID());
        data.lastHostileEntityUuid = attackerUuid;
        data.lastHostileTimestampMs = System.currentTimeMillis();
    }

    public static void clearPlayer(UUID uuid) {
        PLAYER_STATES.remove(uuid);
        TimeDilationManager.clearPlayer(uuid);
    }

    public static void clearAll() {
        PLAYER_STATES.clear();
        TimeDilationManager.clearAll();
    }

    public static final class PlayerSovereignData {
        public volatile boolean ascended = false;
        public volatile boolean phaseWalk = false;
        public volatile boolean stealthFlight = false;
        public volatile boolean sandevistanActive = false;
        public volatile boolean quickhackHolding = false;
        public volatile boolean trueSight = false;
        public volatile boolean lastStandWindowActive = false;
        public volatile long lastStandExpiresAtTick = 0L;
        public volatile float overrideCharge = 0.0F;
        public volatile long ascendedGameTime = 0L;
        public volatile int meleeComboStep = 0;
        public volatile long lastMeleeMs = 0L;
        public volatile long parryWindowUntilMs = 0L;
        public volatile UUID lastHostileEntityUuid = null;
        public volatile long lastHostileTimestampMs = 0L;
    }
}
