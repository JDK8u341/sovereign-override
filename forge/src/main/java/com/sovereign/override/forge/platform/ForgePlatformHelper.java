package com.sovereign.override.forge.platform;

import com.sovereign.override.forge.SovereignOverrideForge;
import com.sovereign.override.forge.network.ForgeNetworkHandler;
import com.sovereign.override.network.SovereignPacket;
import com.sovereign.override.platform.IPlatformHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLLoader;
import net.minecraftforge.fml.loading.FMLPaths;

import java.nio.file.Path;

public final class ForgePlatformHelper implements IPlatformHelper {
    @Override
    public String getPlatformName() {
        return "Forge";
    }

    @Override
    public boolean isModLoaded(String modId) {
        return ModList.get().isLoaded(modId);
    }

    @Override
    public boolean isDevelopmentEnvironment() {
        return !FMLLoader.isProduction();
    }

    @Override
    public Path getConfigDirectory() {
        return FMLPaths.CONFIGDIR.get();
    }

    @Override
    public void sendToPlayer(ServerPlayer player, SovereignPacket packet) {
        ForgeNetworkHandler.sendToPlayer(player, packet);
    }

    @Override
    public void sendToServer(SovereignPacket packet) {
        ForgeNetworkHandler.sendToServer(packet);
    }

    @Override
    public void sendToTrackingAndSelf(Entity entity, SovereignPacket packet) {
        ForgeNetworkHandler.sendToTrackingAndSelf(entity, packet);
    }

    @Override
    public EntityType<?> getTestHorrorDummyType() {
        return SovereignOverrideForge.TEST_HORROR_DUMMY.get();
    }
}
