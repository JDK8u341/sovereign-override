package com.sovereign.override.forge.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.sovereign.override.SovereignConstants;
import com.sovereign.override.client.SovereignClientState;
import com.sovereign.override.client.SovereignKeyActions;
import com.sovereign.override.client.TelemetryHudRenderer;
import com.sovereign.override.client.TestHorrorDummyRenderer;
import com.sovereign.override.forge.SovereignOverrideForge;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

public final class SovereignOverrideForgeClient {
    private static KeyMapping keyAscend;
    private static KeyMapping keyStrip;
    private static KeyMapping keyPurge;

    private SovereignOverrideForgeClient() {}

    @Mod.EventBusSubscriber(modid = SovereignConstants.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class ModBusEvents {
        @SubscribeEvent
        public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(SovereignOverrideForge.TEST_HORROR_DUMMY.get(), TestHorrorDummyRenderer::new);
        }

        @SubscribeEvent
        public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
            keyAscend = new KeyMapping("key.sovereign_override.ascend", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, "key.categories.sovereign_override");
            keyStrip = new KeyMapping("key.sovereign_override.strip", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, "key.categories.sovereign_override");
            keyPurge = new KeyMapping("key.sovereign_override.purge", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, "key.categories.sovereign_override");
            event.register(keyAscend);
            event.register(keyStrip);
            event.register(keyPurge);
        }

        @SubscribeEvent
        public static void onRegisterOverlays(RegisterGuiOverlaysEvent event) {
            event.registerAboveAll("telemetry_hud", (gui, guiGraphics, partialTick, screenWidth, screenHeight) ->
                    TelemetryHudRenderer.render(guiGraphics, partialTick));
        }
    }

    @Mod.EventBusSubscriber(modid = SovereignConstants.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static final class ForgeBusEvents {
        @SubscribeEvent
        public static void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END || Minecraft.getInstance().player == null) {
                return;
            }
            if (keyAscend != null) {
                while (keyAscend.consumeClick()) {
                    SovereignKeyActions.triggerToggleAscend();
                }
            }
            if (keyStrip != null) {
                while (keyStrip.consumeClick()) {
                    SovereignKeyActions.triggerStripCrosshairTarget();
                }
            }
            if (keyPurge != null) {
                while (keyPurge.consumeClick()) {
                    SovereignKeyActions.triggerPurgeCrosshairTarget();
                }
            }
        }

        @SubscribeEvent
        public static void onClientDisconnect(ClientPlayerNetworkEvent.LoggingOut event) {
            SovereignClientState.reset();
        }
    }
}
