package com.sovereign.override.platform;

import com.sovereign.override.network.SovereignPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

import java.nio.file.Path;

public interface IPlatformHelper {
    String getPlatformName();

    boolean isModLoaded(String modId);

    boolean isDevelopmentEnvironment();

    Path getConfigDirectory();

    void sendToPlayer(ServerPlayer player, SovereignPacket packet);

    void sendToServer(SovereignPacket packet);

    void sendToTrackingAndSelf(Entity entity, SovereignPacket packet);

    EntityType<?> getTestHorrorDummyType();

    default String detectRenderEnvironmentSummary() {
        StringBuilder sb = new StringBuilder();
        boolean sodium = isModLoaded("sodium") || isModLoaded("embeddium") || isModLoaded("rubidium");
        boolean iris = isModLoaded("iris") || isModLoaded("oculus");
        boolean veil = isModLoaded("veil");
        boolean culling = isModLoaded("entityculling");
        boolean enhancedVisuals = isModLoaded("enhancedvisuals");
        boolean hardcoreRevival = isModLoaded("hardcorerevival");

        if (sodium) sb.append("Sodium/Embeddium ");
        if (iris) sb.append("Iris/Oculus ");
        if (veil) sb.append("Veil ");
        if (culling) sb.append("EntityCulling ");
        if (enhancedVisuals) sb.append("EnhancedVisuals ");
        if (hardcoreRevival) sb.append("HardcoreRevival ");
        return sb.length() == 0 ? "Vanilla-Render" : sb.toString().trim();
    }
}
