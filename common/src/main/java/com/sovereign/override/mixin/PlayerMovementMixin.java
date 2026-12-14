package com.sovereign.override.mixin;

import com.sovereign.override.client.SovereignClientState;
import com.sovereign.override.core.SovereignStateManager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Enables Stealth Phase-Walk (noclip through caves/Backrooms/skyscrapers) and
 * Zero-Inertia Sovereign Flight WITHOUT touching vanilla GameType.CREATIVE or abilities.mayfly!
 */
@Mixin(value = Player.class, priority = 2147482000)
public abstract class PlayerMovementMixin {

    @Inject(method = "tick", at = @At("HEAD"))
    private void sovereign$applyPhaseWalkAndStealthFlight(CallbackInfo ci) {
        Player self = (Player) (Object) this;
        boolean ascended = self.level().isClientSide() ? SovereignClientState.isAscended() : SovereignStateManager.isAscended(self);
        if (!ascended) {
            return;
        }
        boolean phaseWalk = self.level().isClientSide() ? SovereignClientState.isPhaseWalk() : SovereignStateManager.isPhaseWalking(self);
        boolean stealthFlight = self.level().isClientSide() ? SovereignClientState.isStealthFlight() : SovereignStateManager.isStealthFlying(self);

        self.fallDistance = 0.0F;

        if (phaseWalk) {
            self.noPhysics = true;
            self.setOnGround(false);
        }

        if (stealthFlight || phaseWalk) {
            Vec3 vel = self.getDeltaMovement();
            double speed = self.isSprinting() ? 1.15 : 0.65;
            double vy = 0.0;
            if (self.isShiftKeyDown()) {
                vy = -speed * 0.75;
            } else if (vel.y > 0.15) {
                vy = speed * 0.75;
            }
            // Dampen vertical gravity cleanly while preserving responsive WASD momentum
            self.setDeltaMovement(vel.x * 0.92, vy, vel.z * 0.92);
        }
    }
}
