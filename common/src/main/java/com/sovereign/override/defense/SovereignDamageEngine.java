package com.sovereign.override.defense;

import com.sovereign.override.core.SovereignInternalContext;
import com.sovereign.override.mixin.accessor.LivingEntityAccessor;
import net.minecraft.network.protocol.game.ClientboundHurtAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * Unstoppable Sovereign Damage Pipeline:
 * Completely bypasses subclass-overridden hurt(), isInvulnerableTo(), and setHealth() by mutating
 * LivingEntity's SynchedEntityData DATA_HEALTH_ID directly and syncing hurt animation + knockback.
 */
public final class SovereignDamageEngine {
    private SovereignDamageEngine() {}

    public static void applySovereignDamage(ServerLevel level, Entity target, @Nullable ServerPlayer attacker, float damage, Vec3 knockback) {
        if (target == null || target.isRemoved()) {
            return;
        }
        if (!EntityControlRegistry.isStripped(target.getUUID())) {
            EntityControlRegistry.stripPrivileges(target, attacker);
        }

        SovereignInternalContext.runTrusted(() -> {
            if (target instanceof LivingEntity living) {
                float currentHp = living.getEntityData().get(LivingEntityAccessor.sovereign$getDataHealthId());
                float nextHp = Math.max(0.0F, currentHp - damage);
                living.getEntityData().set(LivingEntityAccessor.sovereign$getDataHealthId(), nextHp);

                living.hurtTime = 10;
                living.hurtDuration = 10;
                living.invulnerableTime = 0;

                // Broadcast crisp red-flash hurt animation to clients
                ClientboundHurtAnimationPacket hurtAnim = new ClientboundHurtAnimationPacket(living);
                for (ServerPlayer sp : level.players()) {
                    if (sp.distanceToSqr(living) < 128 * 128) {
                        sp.connection.send(hurtAnim);
                    }
                }

                // Direct velocity knockback ignoring knockback-resistance overrides
                if (knockback != null && knockback.lengthSqr() > 1.0E-6) {
                    living.setDeltaMovement(living.getDeltaMovement().add(knockback));
                    living.hurtMarked = true;
                    living.hasImpulse = true;
                }

                if (nextHp <= 0.0F) {
                    // Combat kills NEVER ban species respawning (0s quarantine, only silent 0.5s anti-death-clone guard)
                    EntityControlRegistry.hardPurge(level, living, attacker, 0);
                }
            } else {
                // Non-living hostile entity (e.g. malicious projectile / custom scripted horror entity)
                EntityControlRegistry.hardPurge(level, target, attacker, 0);
            }
        });
    }
}
