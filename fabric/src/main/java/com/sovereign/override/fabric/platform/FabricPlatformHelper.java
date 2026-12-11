package com.sovereign.override.fabric.platform;

import com.sovereign.override.fabric.SovereignOverrideFabric;
import com.sovereign.override.network.SovereignPacket;
import com.sovereign.override.platform.IPlatformHelper;
import io.netty.buffer.Unpooled;
import net.fabricmc.api.EnvType;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

import java.nio.file.Path;

public final class FabricPlatformHelper implements IPlatformHelper {
    @Override
    public String getPlatformName() {
        return "Fabric";
    }

    @Override
    public boolean isModLoaded(String modId) {
        return FabricLoader.getInstance().isModLoaded(modId);
    }

    @Override
    public boolean isDevelopmentEnvironment() {
        return FabricLoader.getInstance().isDevelopmentEnvironment();
    }

    @Override
    public Path getConfigDirectory() {
        return FabricLoader.getInstance().getConfigDir();
    }

    @Override
    public void sendToPlayer(ServerPlayer player, SovereignPacket packet) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        packet.encode(buf);
        ServerPlayNetworking.send(player, packet.id(), buf);
    }

    @Override
    public void sendToServer(SovereignPacket packet) {
        if (FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT) {
            FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
            packet.encode(buf);
            ClientPlayNetworking.send(packet.id(), buf);
        }
    }

    @Override
    public void sendToTrackingAndSelf(Entity entity, SovereignPacket packet) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        packet.encode(buf);
        for (ServerPlayer player : PlayerLookup.tracking(entity)) {
            ServerPlayNetworking.send(player, packet.id(), new FriendlyByteBuf(buf.copy()));
        }
        if (entity instanceof ServerPlayer self) {
            ServerPlayNetworking.send(self, packet.id(), new FriendlyByteBuf(buf.copy()));
        }
    }

    @Override
    public EntityType<?> getTestHorrorDummyType() {
        return SovereignOverrideFabric.TEST_HORROR_DUMMY;
    }
}
