package com.sovereign.override.mixin.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.sovereign.override.client.SovereignClientState;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.FogRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Layer 3 TrueSight Fog Override:
 * Strips forced pitch-black cave/Backrooms darkness fog and Darkness/Blindness fog while Ascended + TrueSight,
 * cleanly compatible with Sodium/Embeddium, Iris/Oculus, and Veil.
 */
@Mixin(value = FogRenderer.class, priority = 2147482000)
public abstract class FogRendererSensoryMixin {

    @Inject(method = "setupFog", at = @At("TAIL"))
    private static void sovereign$clearHorrorFog(Camera camera, FogRenderer.FogMode fogMode, float farPlaneDistance,
                                                 boolean isFoggy, float partialTick, CallbackInfo ci) {
        if (SovereignClientState.isAscended() && SovereignClientState.isTrueSight()) {
            RenderSystem.setShaderFogStart(Math.max(64.0F, farPlaneDistance * 0.85F));
            RenderSystem.setShaderFogEnd(Math.max(128.0F, farPlaneDistance * 1.25F));
        }
    }
}
