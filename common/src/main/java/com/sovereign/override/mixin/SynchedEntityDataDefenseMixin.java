package com.sovereign.override.mixin;

import com.sovereign.override.core.SovereignInternalContext;
import com.sovereign.override.core.SovereignStateManager;
import com.sovereign.override.defense.CallerInspector;
import com.sovereign.override.defense.TelemetryBus;
import com.sovereign.override.defense.TelemetryType;
import com.sovereign.override.mixin.accessor.LivingEntityAccessor;
import com.sovereign.override.mixin.accessor.SynchedEntityDataAccessor;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Intercepts direct SynchedEntityData health mutations used by extreme horror mods
 * that bypass LivingEntity.setHealth() completely.
 */
@Mixin(value = SynchedEntityData.class, priority = 2147483000)
public abstract class SynchedEntityDataDefenseMixin {

    @Inject(method = "set(Lnet/minecraft/network/syncher/EntityDataAccessor;Ljava/lang/Object;Z)V",
            at = @At("HEAD"), cancellable = true)
    private <T> void sovereign$blockDirectHealthWrite(EntityDataAccessor<T> key, T value, boolean force, CallbackInfo ci) {
        if (SovereignInternalContext.isTrusted()) {
            return;
        }
        if (key != LivingEntityAccessor.sovereign$getDataHealthId() || !(value instanceof Float newHp)) {
            return;
        }
        Entity entity = ((SynchedEntityDataAccessor) this).sovereign$getEntity();
        if (entity instanceof Player player && SovereignStateManager.isAscended(player)) {
            if (newHp < player.getHealth() || newHp <= 0.0F) {
                if (player instanceof ServerPlayer sp) {
                    CallerInspector.CallerOrigin origin = CallerInspector.identifyExternalCaller();
                    TelemetryBus.reportIntercept(sp, TelemetryType.BLOCKED_HEALTH_TAMPER,
                            "SynchedEntityData[HP=" + String.format("%.1f", newHp) + "]", origin, 12.0F);
                }
                ci.cancel();
            }
        }
    }
}
