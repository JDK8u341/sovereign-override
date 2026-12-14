package com.sovereign.override.mixin.client;

import com.sovereign.override.client.SovereignClientState;
import com.sovereign.override.client.vfx.SovereignVfxManager;
import com.sovereign.override.core.SovereignInternalContext;
import com.sovereign.override.defense.CallerInspector;
import com.sovereign.override.defense.TelemetryType;
import com.sovereign.override.defense.ThreatIntelligence;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Layer 3 Anti-Camera-Hijack Shield:
 * Blocks horror mods from forcibly yanking your crosshair onto a jumpscare monster's face while Ascended,
 * turning every blocked camera lock into a crimson [CAMERA LOCK // DENIED] glass shatter!
 */
@Mixin(value = Entity.class, priority = 2147482000)
public abstract class CameraLockDefenseMixin {

    @Inject(method = "setYRot", at = @At("HEAD"), cancellable = true)
    private void sovereign$blockForcedYaw(float yRot, CallbackInfo ci) {
        if (SovereignInternalContext.isTrusted() || !SovereignClientState.isAscended()) {
            return;
        }
        if ((Object) this instanceof LocalPlayer) {
            CallerInspector.CallerOrigin origin = CallerInspector.identifyExternalCaller();
            if (ThreatIntelligence.isKnownOrLearnedHostileCaller(origin)) {
                SovereignVfxManager.triggerJumpscareShatter("CAMERA LOCK // DENIED");
                SovereignClientState.pushTelemetry(TelemetryType.BLOCKED_JUMPSCARE,
                        "Blocked forced camera turn <- " + origin.displayTag(), 1);
                ci.cancel();
            }
        }
    }

    @Inject(method = "setXRot", at = @At("HEAD"), cancellable = true)
    private void sovereign$blockForcedPitch(float xRot, CallbackInfo ci) {
        if (SovereignInternalContext.isTrusted() || !SovereignClientState.isAscended()) {
            return;
        }
        if ((Object) this instanceof LocalPlayer) {
            CallerInspector.CallerOrigin origin = CallerInspector.identifyExternalCaller();
            if (ThreatIntelligence.isKnownOrLearnedHostileCaller(origin)) {
                SovereignVfxManager.triggerJumpscareShatter("CAMERA LOCK // DENIED");
                ci.cancel();
            }
        }
    }
}
