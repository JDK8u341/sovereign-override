package com.sovereign.override;

import com.sovereign.override.config.SovereignConfig;
import com.sovereign.override.core.SovereignStateManager;
import com.sovereign.override.defense.EntityControlRegistry;
import com.sovereign.override.defense.TelemetryBus;
import com.sovereign.override.defense.ThreatIntelligence;
import com.sovereign.override.platform.Services;
import net.minecraft.server.level.ServerPlayer;

public final class SovereignOverrideCommon {
    private SovereignOverrideCommon() {}

    public static void init() {
        SovereignConfig.loadAll();
        SovereignConstants.LOGGER.info("{} initialized on {} [RenderEnv: {}]",
                SovereignConstants.MOD_NAME,
                Services.PLATFORM.getPlatformName(),
                Services.PLATFORM.detectRenderEnvironmentSummary());
    }

    public static void onPlayerJoin(ServerPlayer player) {
        SovereignStateManager.syncToClient(player);
    }

    public static void onPlayerLeave(ServerPlayer player) {
        SovereignStateManager.clearPlayer(player.getUUID());
    }

    public static void onServerStopping() {
        SovereignStateManager.clearAll();
        EntityControlRegistry.clearAll();
        TelemetryBus.clear();
        ThreatIntelligence.clearLearned();
    }
}
