package com.sovereign.override.mixin;

import com.sovereign.override.defense.CallerInspector;
import com.sovereign.override.defense.KernelGuard;
import com.sovereign.override.defense.TelemetryBus;
import com.sovereign.override.defense.TelemetryType;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Layer 0 Server Kernel Shield:
 * Prevents meta-horror mods from killing your singleplayer IntegratedServer via server.halt(false).
 */
@Mixin(value = MinecraftServer.class, priority = 2147483000)
public abstract class MinecraftServerKernelMixin {

    @Inject(method = "halt", at = @At("HEAD"), cancellable = true)
    private void sovereign$blockMaliciousServerHalt(boolean waitForServer, CallbackInfo ci) {
        CallerInspector.CallerOrigin origin = KernelGuard.checkUntrustedLifecycleCall();
        if (origin != null) {
            MinecraftServer self = (MinecraftServer) (Object) this;
            for (ServerPlayer sp : self.getPlayerList().getPlayers()) {
                TelemetryBus.reportIntercept(sp, TelemetryType.BLOCKED_KERNEL_EXIT,
                        "Blocked MinecraftServer.halt()", origin, 100.0F);
            }
            ci.cancel();
        }
    }
}
