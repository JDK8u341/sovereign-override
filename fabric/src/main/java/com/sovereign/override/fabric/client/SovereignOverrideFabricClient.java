package com.sovereign.override.fabric.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.sovereign.override.client.QuickhackClientController;
import com.sovereign.override.client.SovereignClientState;
import com.sovereign.override.client.SovereignKeyActions;
import com.sovereign.override.client.TelemetryHudRenderer;
import com.sovereign.override.client.TestHorrorDummyRenderer;
import com.sovereign.override.client.vfx.SovereignWorldRenderer;
import com.sovereign.override.fabric.SovereignOverrideFabric;
import com.sovereign.override.network.S2COrbitalBeamPacket;
import com.sovereign.override.network.S2CStateSyncPacket;
import com.sovereign.override.network.S2CTelemetryPacket;
import com.sovereign.override.network.S2CVfxPacket;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

public final class SovereignOverrideFabricClient implements ClientModInitializer {
    private static KeyMapping keyAscend;
    private static KeyMapping keyQuickhack;
    private static KeyMapping keyBlink;
    private static KeyMapping keyParryExec;
    private static KeyMapping keyStrip;
    private static KeyMapping keyPurge;

    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(SovereignOverrideFabric.TEST_HORROR_DUMMY, TestHorrorDummyRenderer::new);

        keyAscend = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.sovereign_override.ascend", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, "key.categories.sovereign_override"));
        keyQuickhack = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.sovereign_override.quickhack", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_ALT, "key.categories.sovereign_override"));
        keyBlink = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.sovereign_override.blink", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_X, "key.categories.sovereign_override"));
        keyParryExec = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.sovereign_override.parry_exec", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_C, "key.categories.sovereign_override"));
        keyStrip = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.sovereign_override.strip", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, "key.categories.sovereign_override"));
        keyPurge = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.sovereign_override.purge", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, "key.categories.sovereign_override"));

        ClientPlayNetworking.registerGlobalReceiver(S2CStateSyncPacket.ID, (client, handler, buf, responseSender) -> {
            S2CStateSyncPacket packet = S2CStateSyncPacket.decode(buf);
            client.execute(packet::handleClient);
        });
        ClientPlayNetworking.registerGlobalReceiver(S2CTelemetryPacket.ID, (client, handler, buf, responseSender) -> {
            S2CTelemetryPacket packet = S2CTelemetryPacket.decode(buf);
            client.execute(packet::handleClient);
        });
        ClientPlayNetworking.registerGlobalReceiver(S2CVfxPacket.ID, (client, handler, buf, responseSender) -> {
            S2CVfxPacket packet = S2CVfxPacket.decode(buf);
            client.execute(packet::handleClient);
        });
        ClientPlayNetworking.registerGlobalReceiver(S2COrbitalBeamPacket.ID, (client, handler, buf, responseSender) -> {
            S2COrbitalBeamPacket packet = S2COrbitalBeamPacket.decode(buf);
            client.execute(packet::handleClient);
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) {
                return;
            }
            QuickhackClientController.updateHoldState(keyQuickhack.isDown());

            while (keyAscend.consumeClick()) {
                SovereignKeyActions.triggerAscendOrRevokeLastStand();
            }
            while (keyBlink.consumeClick()) {
                SovereignKeyActions.triggerShadowStepBlink();
            }
            while (keyParryExec.consumeClick()) {
                SovereignKeyActions.triggerParryOrExecution();
            }
            while (keyStrip.consumeClick()) {
                SovereignKeyActions.triggerStripCrosshairTarget();
            }
            while (keyPurge.consumeClick()) {
                SovereignKeyActions.triggerPurgeCrosshairTarget();
            }
        });

        // Zero-FBO-hijack 3D world render hook (compatible with Veil / Sodium / Iris / EntityCulling!)
        WorldRenderEvents.AFTER_TRANSLUCENT.register(ctx ->
                SovereignWorldRenderer.renderWorldEffects(ctx.matrixStack(), ctx.projectionMatrix(), ctx.camera(), ctx.tickDelta()));

        HudRenderCallback.EVENT.register(TelemetryHudRenderer::render);

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> SovereignClientState.reset());
    }
}
