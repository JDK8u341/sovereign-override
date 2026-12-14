package com.sovereign.override.mixin.client;

import com.mojang.blaze3d.platform.Window;
import com.sovereign.override.client.SovereignClientState;
import com.sovereign.override.defense.CallerInspector;
import com.sovereign.override.defense.KernelGuard;
import com.sovereign.override.defense.TelemetryType;
import com.sovereign.override.defense.ThreatIntelligence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Layer 0 OS Window Shield:
 * Stops meta-horror mods from hijacking your game window title while allowing launcher/modpack branding mods.
 */
@Mixin(value = Window.class, priority = 2147483000)
public abstract class WindowKernelMixin {

    @Inject(method = "setTitle", at = @At("HEAD"), cancellable = true)
    private void sovereign$blockHostileWindowTitleHijack(String title, CallbackInfo ci) {
        if (!KernelGuard.isKernelGuardEnabled()) {
            return;
        }
        CallerInspector.CallerOrigin origin = CallerInspector.identifyExternalCaller();
        if (ThreatIntelligence.isKnownOrLearnedHostileCaller(origin)) {
            SovereignClientState.pushTelemetry(TelemetryType.BLOCKED_KERNEL_EXIT,
                    "Blocked Window.setTitle() <- " + origin.displayTag(), 1);
            ci.cancel();
        }
    }
}
