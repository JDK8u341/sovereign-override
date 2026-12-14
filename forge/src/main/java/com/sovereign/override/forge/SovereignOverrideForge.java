package com.sovereign.override.forge;

import com.sovereign.override.SovereignConstants;
import com.sovereign.override.SovereignOverrideCommon;
import com.sovereign.override.command.SovereignCommands;
import com.sovereign.override.entity.TestHorrorDummyEntity;
import com.sovereign.override.forge.network.ForgeNetworkHandler;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(SovereignConstants.MOD_ID)
public final class SovereignOverrideForge {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, SovereignConstants.MOD_ID);

    public static final RegistryObject<EntityType<TestHorrorDummyEntity>> TEST_HORROR_DUMMY =
            ENTITY_TYPES.register("test_horror_dummy", () ->
                    EntityType.Builder.<TestHorrorDummyEntity>of(TestHorrorDummyEntity::new, MobCategory.MONSTER)
                            .sized(0.75F, 2.2F)
                            .clientTrackingRange(10)
                            .build(SovereignConstants.id("test_horror_dummy").toString()));

    public SovereignOverrideForge() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ENTITY_TYPES.register(modBus);
        modBus.addListener(this::onEntityAttributes);

        ForgeNetworkHandler.register();
        SovereignOverrideCommon.init();

        IEventBus forgeBus = MinecraftForge.EVENT_BUS;
        forgeBus.addListener(this::onRegisterCommands);
        forgeBus.addListener(this::onServerTick);
        forgeBus.addListener(this::onPlayerLogin);
        forgeBus.addListener(this::onPlayerLogout);
        forgeBus.addListener(this::onServerStopping);
    }

    private void onEntityAttributes(EntityAttributeCreationEvent event) {
        event.put(TEST_HORROR_DUMMY.get(), TestHorrorDummyEntity.createAttributes().build());
    }

    private void onRegisterCommands(RegisterCommandsEvent event) {
        SovereignCommands.register(event.getDispatcher());
    }

    private void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            SovereignOverrideCommon.onServerTick(event.getServer());
        }
    }

    private void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            SovereignOverrideCommon.onPlayerJoin(sp);
        }
    }

    private void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            SovereignOverrideCommon.onPlayerLeave(sp);
        }
    }

    private void onServerStopping(ServerStoppingEvent event) {
        SovereignOverrideCommon.onServerStopping();
    }
}
