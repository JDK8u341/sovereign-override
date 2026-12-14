package com.sovereign.override.fabric;

import com.sovereign.override.SovereignConstants;
import com.sovereign.override.SovereignOverrideCommon;
import com.sovereign.override.command.SovereignCommands;
import com.sovereign.override.entity.TestHorrorDummyEntity;
import com.sovereign.override.network.C2SActionPacket;
import com.sovereign.override.network.C2SCombatPacket;
import com.sovereign.override.network.C2SQuickhackPacket;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public final class SovereignOverrideFabric implements ModInitializer {
    public static final EntityType<TestHorrorDummyEntity> TEST_HORROR_DUMMY = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            SovereignConstants.id("test_horror_dummy"),
            FabricEntityTypeBuilder.create(MobCategory.MONSTER, TestHorrorDummyEntity::new)
                    .dimensions(EntityDimensions.fixed(0.75F, 2.2F))
                    .trackRangeChunks(10)
                    .build()
    );

    @Override
    public void onInitialize() {
        FabricDefaultAttributeRegistry.register(TEST_HORROR_DUMMY, TestHorrorDummyEntity.createAttributes());
        SovereignOverrideCommon.init();

        ServerPlayNetworking.registerGlobalReceiver(C2SActionPacket.ID, (server, player, handler, buf, responseSender) -> {
            C2SActionPacket packet = C2SActionPacket.decode(buf);
            server.execute(() -> packet.handleServer(player));
        });
        ServerPlayNetworking.registerGlobalReceiver(C2SQuickhackPacket.ID, (server, player, handler, buf, responseSender) -> {
            C2SQuickhackPacket packet = C2SQuickhackPacket.decode(buf);
            server.execute(() -> packet.handleServer(player));
        });
        ServerPlayNetworking.registerGlobalReceiver(C2SCombatPacket.ID, (server, player, handler, buf, responseSender) -> {
            C2SCombatPacket packet = C2SCombatPacket.decode(buf);
            server.execute(() -> packet.handleServer(player));
        });

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                SovereignCommands.register(dispatcher));

        ServerTickEvents.END_SERVER_TICK.register(SovereignOverrideCommon::onServerTick);

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
                SovereignOverrideCommon.onPlayerJoin(handler.getPlayer()));

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                SovereignOverrideCommon.onPlayerLeave(handler.getPlayer()));

        ServerLifecycleEvents.SERVER_STOPPING.register(server ->
                SovereignOverrideCommon.onServerStopping());
    }
}
