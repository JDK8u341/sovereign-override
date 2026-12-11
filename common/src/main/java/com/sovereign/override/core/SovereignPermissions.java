package com.sovereign.override.core;

import com.sovereign.override.config.SovereignConfig;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class SovereignPermissions {
    private SovereignPermissions() {}

    public static boolean canUse(ServerPlayer player, SovereignFeature feature) {
        if (player == null) {
            return false;
        }
        SovereignConfig.ServerPolicy policy = SovereignConfig.server();
        if (!policy.isFeatureEnabled(feature)) {
            return false;
        }
        return isAuthorizedPlayer(player);
    }

    public static boolean isAuthorizedPlayer(ServerPlayer player) {
        if (player == null) {
            return false;
        }
        SovereignConfig.ServerPolicy policy = SovereignConfig.server();
        MinecraftServer server = player.getServer();

        if (policy.allowSingleplayerOwner && server != null && server.isSingleplayerOwner(player.getGameProfile())) {
            return true;
        }
        if (policy.allowAllOps && player.hasPermissions(policy.requiredOpLevel)) {
            return true;
        }
        String name = player.getGameProfile().getName();
        String uuid = player.getUUID().toString();
        return policy.playerWhitelist.contains(name) || policy.playerWhitelist.contains(uuid);
    }
}
