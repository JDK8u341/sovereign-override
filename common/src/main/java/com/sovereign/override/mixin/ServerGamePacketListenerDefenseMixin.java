package com.sovereign.override.mixin;

import com.sovereign.override.core.SovereignInternalContext;
import com.sovereign.override.core.SovereignStateManager;
import com.sovereign.override.defense.CallerInspector;
import com.sovereign.override.defense.TelemetryBus;
import com.sovereign.override.defense.TelemetryType;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Passive Kernel-Level Shield against singleplayer fake-bans & malicious disconnects
 * (e.g. The Broken Script kicking the player out of their own singleplayer world).
 */
@Mixin(value = ServerGamePacketListenerImpl.class, priority = 2147483000)
public abstract class ServerGamePacketListenerDefenseMixin {
    @Shadow
    public ServerPlayer player;

    @Inject(method = "disconnect", at = @At("HEAD"), cancellable = true)
    private void sovereign$blockMaliciousDisconnect(Component reason, CallbackInfo ci) {
        if (SovereignInternalContext.isTrusted()) {
            return;
        }
        if (SovereignStateManager.isProtectedFromCatastrophic(player)) {
            CallerInspector.CallerOrigin origin = CallerInspector.identifyExternalCaller();
            // Normal vanilla quit / timeout / server shutdown originates from net.minecraft.*
            if (!"minecraft".equals(origin.inferredPackage())) {
                TelemetryBus.reportIntercept(player, TelemetryType.BLOCKED_DISCONNECT,
                        "disconnect(\"" + reason.getString() + "\")", origin, 100.0F);
                ci.cancel();
            }
        }
    }
}
