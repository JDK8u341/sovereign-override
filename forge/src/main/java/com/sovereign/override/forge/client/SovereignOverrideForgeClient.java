package com.sovereign.override.forge.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.sovereign.override.SovereignConstants;
import com.sovereign.override.client.QuickhackClientController;
import com.sovereign.override.client.SovereignClientState;
import com.sovereign.override.client.SovereignKeyActions;
import com.sovereign.override.client.TelemetryHudRenderer;
import com.sovereign.override.client.TestHorrorDummyRenderer;
import com.sovereign.override.client.vfx.SovereignWorldRenderer;
import com.sovereign.override.forge.SovereignOverrideForge;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

public final class SovereignOverrideForgeClient {
    private static KeyMapping keyAscend;
    private static KeyMapping keyQuickhack;
    private static KeyMapping keyBlink;
    private static KeyMapping keyParryExec;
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
            keyQuickhack = new KeyMapping("key.sovereign_override.quickhack", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_ALT, "key.categories.sovereign_override");
            keyBlink = new KeyMapping("key.sovereign_override.blink", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_X, "key.categories.sovereign_override");
            keyParryExec = new KeyMapping("key.sovereign_override.parry_exec", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_C, "key.categories.sovereign_override");
            keyStrip = new KeyMapping("key.sovereign_override.strip", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, "key.categories.sovereign_override");
            keyPurge = new KeyMapping("key.sovereign_override.purge", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, "key.categories.sovereign_override");
            event.register(keyAscend);
            event.register(keyQuickhack);
            event.register(keyBlink);
            event.register(keyParryExec);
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
            if (keyQuickhack != null) {
                QuickhackClientController.updateHoldState(keyQuickhack.isDown());
            }
            if (keyAscend != null) {
                while (keyAscend.consumeClick()) {
                    SovereignKeyActions.triggerAscendOrRevokeLastStand();
                }
            }
            if (keyBlink != null) {
                while (keyBlink.consumeClick()) {
                    SovereignKeyActions.triggerShadowStepBlink();
                }
            }
            if (keyParryExec != null) {
                while (keyParryExec.consumeClick()) {
                    SovereignKeyActions.triggerParryOrExecution();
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
        public static void onRenderLevelStage(RenderLevelStageEvent event) {
            if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
                SovereignWorldRenderer.renderWorldEffects(
                        event.getPoseStack(),
                        event.getProjectionMatrix(),
                        event.getCamera(),
                        event.getPartialTick()
                );
            }
        }

        @SubscribeEvent
        public static void onClientDisconnect(ClientPlayerNetworkEvent.LoggingOut event) {
            SovereignClientState.reset();
        }
    }
}
