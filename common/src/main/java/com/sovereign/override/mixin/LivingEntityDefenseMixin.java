package com.sovereign.override.mixin;

import com.sovereign.override.core.SovereignInternalContext;
import com.sovereign.override.core.SovereignStateManager;
import com.sovereign.override.defense.CallerInspector;
import com.sovereign.override.defense.TelemetryBus;
import com.sovereign.override.defense.TelemetryType;
import com.sovereign.override.defense.ThreatIntelligence;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = LivingEntity.class, priority = 2147483000)
public abstract class LivingEntityDefenseMixin {

    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
    private void sovereign$blockHurt(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (SovereignInternalContext.isTrusted()) {
            return;
        }
        if ((Object) this instanceof Player player && SovereignStateManager.isAscended(player)) {
            if (source.getEntity() != null) {
                ThreatIntelligence.learnHostileEntity(source.getEntity());
            }
            if (player instanceof ServerPlayer sp) {
                CallerInspector.CallerOrigin origin = CallerInspector.identifyExternalCaller();
                TelemetryBus.reportIntercept(sp, TelemetryType.BLOCKED_KILL,
                        "hurt(" + String.format("%.1f", amount) + ")", origin, 4.0F);
            }
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "setHealth", at = @At("HEAD"), cancellable = true)
    private void sovereign$blockSetHealth(float health, CallbackInfo ci) {
        if (SovereignInternalContext.isTrusted()) {
            return;
        }
        if ((Object) this instanceof Player player && SovereignStateManager.isAscended(player)) {
            if (health < player.getHealth() || health <= 0.0F) {
                if (player instanceof ServerPlayer sp) {
                    CallerInspector.CallerOrigin origin = CallerInspector.identifyExternalCaller();
                    TelemetryBus.reportIntercept(sp, TelemetryType.BLOCKED_HEALTH_TAMPER,
                            "setHealth(" + String.format("%.1f", health) + ")", origin, 10.0F);
                }
                ci.cancel();
            }
        }
    }

    @Inject(method = "die", at = @At("HEAD"), cancellable = true)
    private void sovereign$blockDie(DamageSource source, CallbackInfo ci) {
        if (SovereignInternalContext.isTrusted()) {
            return;
        }
        if ((Object) this instanceof Player player && SovereignStateManager.isAscended(player)) {
            SovereignInternalContext.runTrusted(() -> player.setHealth(player.getMaxHealth()));
            if (player instanceof ServerPlayer sp) {
                CallerInspector.CallerOrigin origin = CallerInspector.identifyExternalCaller();
                TelemetryBus.reportIntercept(sp, TelemetryType.BLOCKED_KILL, "die()", origin, 15.0F);
            }
            ci.cancel();
        }
    }

    @Inject(method = "kill", at = @At("HEAD"), cancellable = true)
    private void sovereign$blockLivingKill(CallbackInfo ci) {
        if (SovereignInternalContext.isTrusted()) {
            return;
        }
        if ((Object) this instanceof Player player && SovereignStateManager.isAscended(player)) {
            if (player instanceof ServerPlayer sp) {
                CallerInspector.CallerOrigin origin = CallerInspector.identifyExternalCaller();
                TelemetryBus.reportIntercept(sp, TelemetryType.BLOCKED_KILL, "LivingEntity.kill()", origin, 15.0F);
            }
            ci.cancel();
        }
    }

    @Inject(method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z",
            at = @At("HEAD"), cancellable = true)
    private void sovereign$blockHostileDebuff(MobEffectInstance effectInstance, Entity source, CallbackInfoReturnable<Boolean> cir) {
        if (SovereignInternalContext.isTrusted() || effectInstance == null) {
            return;
        }
        if ((Object) this instanceof Player player && SovereignStateManager.isAscended(player)) {
            if (!effectInstance.getEffect().isBeneficial()) {
                if (player instanceof ServerPlayer sp) {
                    CallerInspector.CallerOrigin origin = CallerInspector.identifyExternalCaller();
                    TelemetryBus.reportIntercept(sp, TelemetryType.BLOCKED_DEBUFF,
                            "effect(" + effectInstance.getEffect().getDescriptionId() + ")", origin, 3.0F);
                }
                cir.setReturnValue(false);
            }
        }
    }
}
