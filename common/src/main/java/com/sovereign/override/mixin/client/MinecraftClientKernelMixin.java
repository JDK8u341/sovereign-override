package com.sovereign.override.mixin.client;

import com.sovereign.override.client.SovereignClientState;
import com.sovereign.override.client.vfx.SovereignVfxManager;
import com.sovereign.override.defense.CallerInspector;
import com.sovereign.override.defense.KernelGuard;
import com.sovereign.override.defense.TelemetryType;
import net.minecraft.CrashReport;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Supplier;

/**
 * Layer 0 Client Kernel Shield:
 * Neutralizes external horror mods calling Minecraft.stop() or Minecraft.delayCrash() to fake-crash the game.
 */
@Mixin(value = Minecraft.class, priority = 2147483000)
public abstract class MinecraftClientKernelMixin {

    @Inject(method = "stop", at = @At("HEAD"), cancellable = true)
    private void sovereign$blockMaliciousClientStop(CallbackInfo ci) {
        CallerInspector.CallerOrigin origin = KernelGuard.checkUntrustedLifecycleCall();
        if (origin != null) {
            SovereignVfxManager.triggerJumpscareShatter("KERNEL EXIT // DENIED");
            SovereignClientState.pushTelemetry(TelemetryType.BLOCKED_KERNEL_EXIT,
                    "Blocked Minecraft.stop() <- " + origin.displayTag(), 1);
            ci.cancel();
        }
    }

    @Inject(method = "delayCrash", at = @At("HEAD"), cancellable = true)
    private void sovereign$blockMaliciousDelayCrash(CrashReport crashReport, CallbackInfo ci) {
        CallerInspector.CallerOrigin origin = KernelGuard.checkUntrustedLifecycleCall();
        if (origin != null) {
            SovereignVfxManager.triggerJumpscareShatter("FAKE CRASH // DENIED");
            SovereignClientState.pushTelemetry(TelemetryType.BLOCKED_KERNEL_EXIT,
                    "Blocked delayCrash() <- " + origin.displayTag(), 1);
            ci.cancel();
        }
    }

    @Inject(method = "delayCrashRaw", at = @At("HEAD"), cancellable = true)
    private void sovereign$blockMaliciousDelayCrashRaw(CrashReport crashReport, CallbackInfo ci) {
        CallerInspector.CallerOrigin origin = KernelGuard.checkUntrustedLifecycleCall();
        if (origin != null) {
            SovereignVfxManager.triggerJumpscareShatter("FAKE CRASH // DENIED");
            SovereignClientState.pushTelemetry(TelemetryType.BLOCKED_KERNEL_EXIT,
                    "Blocked delayCrashRaw() <- " + origin.displayTag(), 1);
            ci.cancel();
        }
    }
}
