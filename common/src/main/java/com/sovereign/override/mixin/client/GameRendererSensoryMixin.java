package com.sovereign.override.mixin.client;

import com.sovereign.override.client.SovereignClientState;
import com.sovereign.override.client.vfx.SovereignVfxManager;
import com.sovereign.override.platform.Services;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.PostChain;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import javax.annotation.Nullable;
import java.lang.reflect.Method;

/**
 * Layer 3 Visual & Camera Punch Engine:
 * - Applies crisp micro-FOV punch during Parries, Executions, and Orbital Strikes
 * - Suspends horror-mod vanilla PostChain shaders (VHS/Insanity) while TrueSight is active WITHOUT touching Iris/Oculus!
 * - Soft-clears EnhancedVisuals blinding blood/blur overlays via reflection when Ascended + TrueSight!
 */
@Mixin(value = GameRenderer.class, priority = 2147482000)
public abstract class GameRendererSensoryMixin {
    @Shadow
    @Nullable
    PostChain postEffect;

    @Shadow
    private boolean effectActive;

    @Unique
    private long sovereign$lastEvClearMs = 0L;

    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void sovereign$applyPunchFov(Camera camera, float partialTicks, boolean useFovSetting, CallbackInfoReturnable<Double> cir) {
        float mult = SovereignVfxManager.getCurrentCameraFovMultiplier();
        if (mult < 0.999F) {
            cir.setReturnValue(cir.getReturnValue() * mult);
        }
    }

    @Inject(method = "render", at = @At("HEAD"))
    private void sovereign$suspendHorrorShadersAndBlood(float partialTicks, long nanoTime, boolean renderLevel, CallbackInfo ci) {
        if (!SovereignClientState.isAscended() || !SovereignClientState.isTrueSight()) {
            return;
        }
        // Suspend vanilla PostChain injected by horror mods (NEVER touches Iris/Oculus shaderpacks!)
        if (this.postEffect != null && this.effectActive) {
            this.effectActive = false;
        }
        // Soft-clear EnhancedVisuals blood/blur screen clutter (Backrooms: Found Footage & Zombie Invade 100 Days!)
        long now = System.currentTimeMillis();
        if (now - sovereign$lastEvClearMs > 250L && Services.PLATFORM.isModLoaded("enhancedvisuals")) {
            sovereign$lastEvClearMs = now;
            sovereign$tryClearEnhancedVisuals();
        }
    }

    @Unique
    private static void sovereign$tryClearEnhancedVisuals() {
        try {
            Class<?> vm = Class.forName("team.creative.enhancedvisuals.client.VisualManager");
            Method clear = vm.getMethod("clearParticles");
            clear.invoke(null);
        } catch (Throwable ignored) {
            // Soft compatibility — silently ignore if version API differs
        }
    }
}
