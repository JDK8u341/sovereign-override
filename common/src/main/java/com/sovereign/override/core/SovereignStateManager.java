package com.sovereign.override.core;

import com.sovereign.override.network.S2CStateSyncPacket;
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

    public static boolean isProtectedFromCatastrophic(Player player) {
        // Passive Layer 0/1 catastrophic protection (anti-disconnect/fake-ban) for authorized players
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
        if (active) {
            SovereignInternalContext.runTrusted(() -> {
                if (player.getHealth() < player.getMaxHealth()) {
                    player.setHealth(player.getMaxHealth());
                }
                player.removeAllEffects();
                player.clearFire();
                player.setAirSupply(player.getMaxAirSupply());
            });
            data.ascendedGameTime = player.level().getGameTime();
        } else {
            data.phaseWalk = false;
            data.sandevistanActive = false;
        }
        syncToClient(player);
    }

    public static void syncToClient(ServerPlayer player) {
        PlayerSovereignData data = getOrCreate(player.getUUID());
        Services.PLATFORM.sendToPlayer(player, new S2CStateSyncPacket(
                data.ascended,
                data.phaseWalk,
                data.sandevistanActive,
                data.overrideCharge
        ));
    }

    public static void addOverrideCharge(ServerPlayer player, float delta) {
        PlayerSovereignData data = getOrCreate(player.getUUID());
        data.overrideCharge = Math.max(0.0F, Math.min(100.0F, data.overrideCharge + delta));
        syncToClient(player);
    }

    public static void clearPlayer(UUID uuid) {
        PLAYER_STATES.remove(uuid);
    }

    public static void clearAll() {
        PLAYER_STATES.clear();
    }

    public static final class PlayerSovereignData {
        public volatile boolean ascended = false;
        public volatile boolean phaseWalk = false;
        public volatile boolean sandevistanActive = false;
        public volatile float overrideCharge = 0.0F;
        public volatile long ascendedGameTime = 0L;
    }
}
