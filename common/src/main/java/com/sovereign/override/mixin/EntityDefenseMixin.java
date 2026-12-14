package com.sovereign.override.mixin;

import com.sovereign.override.client.SovereignClientState;
import com.sovereign.override.core.SovereignInternalContext;
import com.sovereign.override.core.SovereignStateManager;
import com.sovereign.override.defense.CallerInspector;
import com.sovereign.override.defense.EntityControlRegistry;
import com.sovereign.override.defense.TelemetryBus;
import com.sovereign.override.defense.TelemetryType;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = Entity.class, priority = 2147483000)
public abstract class EntityDefenseMixin {

    @Inject(method = "kill", at = @At("HEAD"), cancellable = true)
    private void sovereign$blockEntityKill(CallbackInfo ci) {
        if (SovereignInternalContext.isTrusted()) {
            return;
        }
        if ((Object) this instanceof Player player && SovereignStateManager.isAscended(player)) {
            if (player instanceof ServerPlayer sp) {
                CallerInspector.CallerOrigin origin = CallerInspector.identifyExternalCaller();
                TelemetryBus.reportIntercept(sp, TelemetryType.BLOCKED_KILL, "Entity.kill()", origin, 15.0F);
            }
            ci.cancel();
        }
    }

    @Inject(method = "remove", at = @At("HEAD"), cancellable = true)
    private void sovereign$blockEntityRemove(Entity.RemovalReason reason, CallbackInfo ci) {
        if (SovereignInternalContext.isTrusted()) {
            return;
        }
        if (reason != Entity.RemovalReason.KILLED && reason != Entity.RemovalReason.DISCARDED) {
            return;
        }
        if ((Object) this instanceof Player player && SovereignStateManager.isAscended(player)) {
            if (player instanceof ServerPlayer sp) {
                CallerInspector.CallerOrigin origin = CallerInspector.identifyExternalCaller();
                TelemetryBus.reportIntercept(sp, TelemetryType.BLOCKED_ENTITY_REMOVE,
                        "Entity.remove(" + reason.name() + ")", origin, 20.0F);
            }
            ci.cancel();
        }
    }

    @Inject(method = "setRemoved", at = @At("HEAD"), cancellable = true)
    private void sovereign$blockSetRemoved(Entity.RemovalReason reason, CallbackInfo ci) {
        if (SovereignInternalContext.isTrusted()) {
            return;
        }
        if (reason != Entity.RemovalReason.KILLED && reason != Entity.RemovalReason.DISCARDED) {
            return;
        }
        if ((Object) this instanceof Player player && SovereignStateManager.isAscended(player)) {
            if (player instanceof ServerPlayer sp) {
                CallerInspector.CallerOrigin origin = CallerInspector.identifyExternalCaller();
                TelemetryBus.reportIntercept(sp, TelemetryType.BLOCKED_ENTITY_REMOVE,
                        "Entity.setRemoved(" + reason.name() + ")", origin, 20.0F);
            }
            ci.cancel();
        }
    }

    @Inject(method = "isInvulnerableTo", at = @At("HEAD"), cancellable = true)
    private void sovereign$overrideStrippedInvulnerability(DamageSource source, CallbackInfoReturnable<Boolean> cir) {
        Entity self = (Entity) (Object) this;
        if (EntityControlRegistry.isStripped(self.getUUID())) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "isInWall", at = @At("HEAD"), cancellable = true)
    private void sovereign$preventSuffocationDuringPhaseWalk(CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof Player player) {
            boolean phaseWalk = player.level().isClientSide()
                    ? SovereignClientState.isPhaseWalk()
                    : SovereignStateManager.isPhaseWalking(player);
            if (phaseWalk) {
                cir.setReturnValue(false);
            }
        }
    }
}
