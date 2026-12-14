package com.sovereign.override.mixin;

import com.sovereign.override.core.SovereignInternalContext;
import com.sovereign.override.core.SovereignStateManager;
import com.sovereign.override.defense.CallerInspector;
import com.sovereign.override.defense.TelemetryBus;
import com.sovereign.override.defense.TelemetryType;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ServerPlayer.class, priority = 2147483000)
public abstract class ServerPlayerDefenseMixin {

    @Inject(method = "setGameMode", at = @At("HEAD"), cancellable = true)
    private void sovereign$blockForcedGameMode(GameType gameMode, CallbackInfoReturnable<Boolean> cir) {
        if (SovereignInternalContext.isTrusted()) {
            return;
        }
        ServerPlayer self = (ServerPlayer) (Object) this;
        if (SovereignStateManager.isAscended(self)) {
            CallerInspector.CallerOrigin origin = CallerInspector.identifyExternalCaller();
            // Allow vanilla /gamemode commands initiated by Minecraft itself; block external mod coercion!
            if (!"minecraft".equals(origin.inferredPackage())) {
                TelemetryBus.reportIntercept(self, TelemetryType.BLOCKED_GAMEMODE_FORCE,
                        "拦截强切游戏模式(" + gameMode.getShortDisplayName().getString() + ")", origin, 8.0F);
                cir.setReturnValue(false);
            }
        }
    }
}
