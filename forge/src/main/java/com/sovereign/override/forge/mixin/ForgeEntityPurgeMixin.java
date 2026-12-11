package com.sovereign.override.forge.mixin;

import com.sovereign.override.defense.EntityControlRegistry;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Forge-specific Layer 2 Seal:
 * Blocks Forge's Entity.onRemovedFromWorld() callback during Sovereign Hard Purge,
 * neutralizing horror mods that trigger resurrection or crash hooks inside onRemovedFromWorld().
 */
@Mixin(value = Entity.class, priority = 2147483000)
public abstract class ForgeEntityPurgeMixin {

    @Inject(method = "onRemovedFromWorld", at = @At("HEAD"), cancellable = true, remap = false)
    private void sovereign$suppressOnRemovedFromWorldDuringPurge(CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        if (EntityControlRegistry.isPurging(self.getUUID())) {
            ci.cancel();
        }
    }
}
