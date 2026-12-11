package com.sovereign.override.mixin;

import com.sovereign.override.defense.EntityControlRegistry;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Layer 2 Caller-Side Control:
 * Intercepts entity ticking and entity spawning at ServerLevel before any horror subclass code executes.
 */
@Mixin(value = ServerLevel.class, priority = 2147483000)
public abstract class ServerLevelControlMixin {

    @Inject(method = "tickNonPassenger", at = @At("HEAD"), cancellable = true)
    private void sovereign$hijackEntityTick(Entity entity, CallbackInfo ci) {
        if (EntityControlRegistry.handleServerEntityTick((ServerLevel) (Object) this, entity)) {
            ci.cancel();
        }
    }

    @Inject(method = "addFreshEntity", at = @At("HEAD"), cancellable = true)
    private void sovereign$quarantineAddFreshEntity(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (EntityControlRegistry.shouldSuppressSpawn((ServerLevel) (Object) this, entity)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "addEntity", at = @At("HEAD"), cancellable = true)
    private void sovereign$quarantineAddEntity(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (EntityControlRegistry.shouldSuppressSpawn((ServerLevel) (Object) this, entity)) {
            cir.setReturnValue(false);
        }
    }
}
