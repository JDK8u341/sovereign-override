package com.sovereign.override.mixin.client;

import com.sovereign.override.client.SovereignClientState;
import com.sovereign.override.client.vfx.SovereignVfxManager;
import com.sovereign.override.config.SovereignConfig;
import com.sovereign.override.defense.TelemetryType;
import com.sovereign.override.defense.ThreatIntelligence;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Layer 3 Jumpscare & Hostile Fullscreen Overlay Breaker:
 * Catches fullscreen jumpscare/blood textures blitted from hostile/horror mod namespaces while Ascended,
 * cancels the jumpscare texture, and shatters it across the screen with [JUMPSCARE // DENIED]!
 */
@Mixin(value = GuiGraphics.class, priority = 2147482000)
public abstract class GuiGraphicsJumpscareMixin {

    @Inject(method = "blit(Lnet/minecraft/resources/ResourceLocation;IIFFIIII)V", at = @At("HEAD"), cancellable = true)
    private void sovereign$shatterHostileFullscreenOverlay(ResourceLocation texture, int x, int y,
                                                           float uOffset, float vOffset,
                                                           int width, int height,
                                                           int textureWidth, int textureHeight,
                                                           CallbackInfo ci) {
        if (sovereign$isHostileFullscreen(texture, width, height)) {
            ci.cancel();
        }
    }

    @Inject(method = "blit(Lnet/minecraft/resources/ResourceLocation;IIIIFFIIII)V", at = @At("HEAD"), cancellable = true)
    private void sovereign$shatterHostileScaledFullscreenOverlay(ResourceLocation texture, int x, int y,
                                                                 int width, int height,
                                                                 float uOffset, float vOffset,
                                                                 int uWidth, int vHeight,
                                                                 int textureWidth, int textureHeight,
                                                                 CallbackInfo ci) {
        if (sovereign$isHostileFullscreen(texture, width, height)) {
            ci.cancel();
        }
    }

    private static boolean sovereign$isHostileFullscreen(ResourceLocation texture, int width, int height) {
        if (texture == null || !SovereignClientState.isAscended() || !SovereignClientState.isTrueSight()) {
            return false;
        }
        String ns = texture.getNamespace();
        if ("minecraft".equals(ns) || "sovereign_override".equals(ns)) {
            return false;
        }
        Minecraft mc = Minecraft.getInstance();
        int sw = mc.getWindow().getGuiScaledWidth();
        int sh = mc.getWindow().getGuiScaledHeight();
        if (width < sw * 0.65 || height < sh * 0.65) {
            return false;
        }
        if (SovereignConfig.server().knownHostileNamespaces.contains(ns)
                || ThreatIntelligence.getLearnedHostileNamespaces().contains(ns)) {
            SovereignVfxManager.triggerJumpscareShatter("JUMPSCARE // DENIED");
            SovereignClientState.pushTelemetry(TelemetryType.BLOCKED_JUMPSCARE,
                    "Shattered overlay " + texture.getNamespace() + ":" + texture.getPath(), 1);
            return true;
        }
        return false;
    }
}
