package com.sovereign.override.forge.network;

import com.sovereign.override.SovereignConstants;
import com.sovereign.override.network.C2SActionPacket;
import com.sovereign.override.network.C2SCombatPacket;
import com.sovereign.override.network.C2SQuickhackPacket;
import com.sovereign.override.network.S2COrbitalBeamPacket;
import com.sovereign.override.network.S2CStateSyncPacket;
import com.sovereign.override.network.S2CTelemetryPacket;
import com.sovereign.override.network.S2CVfxPacket;
import com.sovereign.override.network.SovereignPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

public final class ForgeNetworkHandler {
    private static final String PROTOCOL_VERSION = "3";
    private static SimpleChannel channel;

    private ForgeNetworkHandler() {}

    public static void register() {
        channel = NetworkRegistry.newSimpleChannel(
                SovereignConstants.id("main"),
                () -> PROTOCOL_VERSION,
                PROTOCOL_VERSION::equals,
                PROTOCOL_VERSION::equals
        );

        int id = 0;
        channel.registerMessage(id++, C2SActionPacket.class, C2SActionPacket::encode, C2SActionPacket::decode,
                (pkt, ctxSupplier) -> {
                    var ctx = ctxSupplier.get();
                    ctx.enqueueWork(() -> {
                        ServerPlayer sender = ctx.getSender();
                        if (sender != null) pkt.handleServer(sender);
                    });
                    ctx.setPacketHandled(true);
                }, Optional.of(NetworkDirection.PLAY_TO_SERVER));

        channel.registerMessage(id++, C2SQuickhackPacket.class, C2SQuickhackPacket::encode, C2SQuickhackPacket::decode,
                (pkt, ctxSupplier) -> {
                    var ctx = ctxSupplier.get();
                    ctx.enqueueWork(() -> {
                        ServerPlayer sender = ctx.getSender();
                        if (sender != null) pkt.handleServer(sender);
                    });
                    ctx.setPacketHandled(true);
                }, Optional.of(NetworkDirection.PLAY_TO_SERVER));

        channel.registerMessage(id++, C2SCombatPacket.class, C2SCombatPacket::encode, C2SCombatPacket::decode,
                (pkt, ctxSupplier) -> {
                    var ctx = ctxSupplier.get();
                    ctx.enqueueWork(() -> {
                        ServerPlayer sender = ctx.getSender();
                        if (sender != null) pkt.handleServer(sender);
                    });
                    ctx.setPacketHandled(true);
                }, Optional.of(NetworkDirection.PLAY_TO_SERVER));

        channel.registerMessage(id++, S2CStateSyncPacket.class, S2CStateSyncPacket::encode, S2CStateSyncPacket::decode,
                (pkt, ctxSupplier) -> {
                    var ctx = ctxSupplier.get();
                    ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> pkt::handleClient));
                    ctx.setPacketHandled(true);
                }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        channel.registerMessage(id++, S2CTelemetryPacket.class, S2CTelemetryPacket::encode, S2CTelemetryPacket::decode,
                (pkt, ctxSupplier) -> {
                    var ctx = ctxSupplier.get();
                    ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> pkt::handleClient));
                    ctx.setPacketHandled(true);
                }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        channel.registerMessage(id++, S2CVfxPacket.class, S2CVfxPacket::encode, S2CVfxPacket::decode,
                (pkt, ctxSupplier) -> {
                    var ctx = ctxSupplier.get();
                    ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> pkt::handleClient));
                    ctx.setPacketHandled(true);
                }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        channel.registerMessage(id++, S2COrbitalBeamPacket.class, S2COrbitalBeamPacket::encode, S2COrbitalBeamPacket::decode,
                (pkt, ctxSupplier) -> {
                    var ctx = ctxSupplier.get();
                    ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> pkt::handleClient));
                    ctx.setPacketHandled(true);
                }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    public static void sendToPlayer(ServerPlayer player, SovereignPacket packet) {
        if (channel != null) {
            channel.send(PacketDistributor.PLAYER.with(() -> player), packet);
        }
    }

    public static void sendToServer(SovereignPacket packet) {
        if (channel != null) {
            channel.sendToServer(packet);
        }
    }

    public static void sendToTrackingAndSelf(Entity entity, SovereignPacket packet) {
        if (channel != null) {
            channel.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> entity), packet);
        }
    }
}
