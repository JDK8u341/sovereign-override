package com.sovereign.override.combat;

import com.sovereign.override.core.SovereignFeature;
import com.sovereign.override.core.SovereignInternalContext;
import com.sovereign.override.core.SovereignPermissions;
import com.sovereign.override.core.SovereignStateManager;
import com.sovereign.override.defense.EntityControlRegistry;
import com.sovereign.override.defense.SovereignDamageEngine;
import com.sovereign.override.defense.TelemetryBus;
import com.sovereign.override.defense.TelemetryType;
import com.sovereign.override.defense.ThreatIntelligence;
import com.sovereign.override.network.S2CVfxPacket;
import com.sovereign.override.platform.Services;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * High-Speed Cyber-Melee Executioner Engine:
 * - 3-hit Vector Slash Combos with frontal horde cleave + wall-slam shockwaves (non-griefing rubble VFX)
 * - ShadowStep Blink (instant backstab behind locked threat or 14m directional dash)
 * - Code Parry Shockwave & Projectile Reflection
 * - Point-Blank Wireframe Execution + Hard Purge + Quarantine
 * - Gravity Hoist & Ground Slam
 */
public final class CombatActionEngine {
    private static final List<PendingWallSlam> WALL_SLAMS = new CopyOnWriteArrayList<>();
    private static final List<PendingGravSlam> GRAV_SLAMS = new CopyOnWriteArrayList<>();

    private CombatActionEngine() {}

    private static final class PendingWallSlam {
        final ServerLevel level;
        final UUID entityUuid;
        final UUID attackerUuid;
        int ticksRemaining;

        PendingWallSlam(ServerLevel level, UUID entityUuid, UUID attackerUuid, int ticks) {
            this.level = level;
            this.entityUuid = entityUuid;
            this.attackerUuid = attackerUuid;
            this.ticksRemaining = ticks;
        }
    }

    private static final class PendingGravSlam {
        final ServerLevel level;
        final UUID entityUuid;
        final UUID attackerUuid;
        int ticksUntilDrop;
        boolean dropping;
        int dropTicksRemaining;

        PendingGravSlam(ServerLevel level, UUID entityUuid, UUID attackerUuid, int hoistTicks) {
            this.level = level;
            this.entityUuid = entityUuid;
            this.attackerUuid = attackerUuid;
            this.ticksUntilDrop = hoistTicks;
            this.dropping = false;
            this.dropTicksRemaining = 24;
        }
    }

    public static void performVectorSlash(ServerPlayer player, int primaryTargetId, int requestedComboStep) {
        if (player == null || !SovereignStateManager.isAscended(player)
                || !SovereignPermissions.canUse(player, SovereignFeature.DEPRIVILEGE)) {
            return;
        }
        ServerLevel level = player.serverLevel();
        SovereignStateManager.PlayerSovereignData data = SovereignStateManager.getOrCreate(player.getUUID());
        long now = System.currentTimeMillis();
        if (now - data.lastMeleeMs > 1100L) {
            data.meleeComboStep = 0;
        } else {
            data.meleeComboStep = (data.meleeComboStep + 1) % 3;
        }
        data.lastMeleeMs = now;
        int step = data.meleeComboStep;

        Vec3 eye = player.getEyePosition(1.0F);
        Vec3 look = player.getLookAngle().normalize();

        // Emit razor-sharp 3D geometric slash arc to player & LAN teammates
        Services.PLATFORM.sendToTrackingAndSelf(player, S2CVfxPacket.simple(
                S2CVfxPacket.VfxType.VECTOR_SLASH_ARC,
                eye.x + look.x * 1.4, eye.y + look.y * 1.4 - 0.15, eye.z + look.z * 1.4,
                look.x, look.y, look.z,
                step == 2 ? 3.8F : 2.9F,
                step
        ));

        float baseDamage = switch (step) {
            case 0 -> 22.0F;
            case 1 -> 28.0F;
            default -> 42.0F; // 3rd-hit heavy finisher cleave!
        };
        double kbPower = (step == 2) ? 2.15 : 1.25;

        // Collect primary target + frontal cone horde targets (up to 8 targets for Zombie Invade 100 Days hordes!)
        AABB cleaveBox = player.getBoundingBox().expandTowards(look.scale(7.5)).inflate(3.2);
        List<Entity> candidates = level.getEntities(player, cleaveBox, e -> {
            if (!(e instanceof LivingEntity) || !e.isAlive() || e instanceof Player) {
                return false;
            }
            if (e.getId() == primaryTargetId) {
                return true;
            }
            if (ThreatIntelligence.isProtectedFriendly(e)) {
                return false;
            }
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            double dist = to.length();
            return dist <= 7.5 && (dist < 1.8 || look.dot(to.scale(1.0 / dist)) > 0.35);
        });

        int hitCount = 0;
        for (Entity target : candidates) {
            if (hitCount >= 8) {
                break;
            }
            Vec3 dir = target.position().subtract(player.position());
            Vec3 horiz = new Vec3(dir.x, 0, dir.z);
            Vec3 kbDir = horiz.lengthSqr() > 1.0E-4 ? horiz.normalize() : new Vec3(look.x, 0, look.z).normalize();
            Vec3 kb = kbDir.scale(kbPower).add(0, step == 2 ? 0.55 : 0.3, 0);

            SovereignDamageEngine.applySovereignDamage(level, target, player, baseDamage, kb);
            if (!target.isRemoved() && step >= 1) {
                WALL_SLAMS.add(new PendingWallSlam(level, target.getUUID(), player.getUUID(), 12));
            }
            hitCount++;
        }

        if (hitCount > 0) {
            SovereignStateManager.addOverrideCharge(player, Math.min(18.0F, hitCount * 4.0F));
        }
    }

    public static void performShadowStepBlink(ServerPlayer player, int lockedTargetId) {
        if (player == null || !SovereignPermissions.canUse(player, SovereignFeature.SANDEVISTAN)) {
            return;
        }
        if (!SovereignStateManager.isAscended(player)) {
            if (!SovereignPermissions.canUse(player, SovereignFeature.ASCEND)) {
                return;
            }
            SovereignStateManager.setAscended(player, true);
        }

        ServerLevel level = player.serverLevel();
        Vec3 start = player.position();
        Vec3 dest;
        float targetYaw = player.getYRot();
        float targetPitch = player.getXRot();

        Entity locked = lockedTargetId >= 0 ? level.getEntity(lockedTargetId) : null;
        if (locked != null && !locked.isRemoved() && locked.distanceToSqr(player) <= 32.0 * 32.0) {
            // Instant backstab behind monster's facing direction!
            Vec3 mobLook = locked.getLookAngle();
            Vec3 behindDir = new Vec3(-mobLook.x, 0, -mobLook.z);
            if (behindDir.lengthSqr() < 1.0E-4) {
                behindDir = locked.position().subtract(player.position());
                behindDir = new Vec3(behindDir.x, 0, behindDir.z);
            }
            behindDir = behindDir.lengthSqr() > 1.0E-4 ? behindDir.normalize() : new Vec3(0, 0, 1);
            Vec3 candidate = locked.position().add(behindDir.scale(2.1));
            dest = findSafeBlinkLanding(level, candidate, SovereignStateManager.isPhaseWalking(player));

            // Turn player smoothly toward the monster's back!
            Vec3 faceMob = locked.getBoundingBox().getCenter().subtract(dest.add(0, player.getEyeHeight(), 0)).normalize();
            targetYaw = (float) Math.toDegrees(Math.atan2(-faceMob.x, faceMob.z));
            targetPitch = (float) Math.toDegrees(-Math.asin(Math.max(-1.0, Math.min(1.0, faceMob.y))));
        } else {
            // Directional 14-block cyber-dash
            Vec3 eye = player.getEyePosition(1.0F);
            Vec3 look = player.getLookAngle().normalize();
            double range = 14.0;
            if (SovereignStateManager.isPhaseWalking(player)) {
                dest = start.add(look.scale(range));
            } else {
                Vec3 end = eye.add(look.scale(range));
                BlockHitResult clip = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
                if (clip.getType() == HitResult.Type.BLOCK) {
                    dest = clip.getLocation().subtract(look.scale(0.85));
                } else {
                    dest = start.add(look.scale(range));
                }
                dest = findSafeBlinkLanding(level, dest, false);
            }
        }

        Vec3 finalDest = dest;
        float finalYaw = targetYaw;
        float finalPitch = targetPitch;
        SovereignInternalContext.runTrusted(() -> {
            player.fallDistance = 0.0F;
            player.teleportTo(level, finalDest.x, finalDest.y, finalDest.z, finalYaw, finalPitch);
        });

        Services.PLATFORM.sendToTrackingAndSelf(player, S2CVfxPacket.simple(
                S2CVfxPacket.VfxType.BLINK_TRAIL,
                start.x, start.y + 1.0, start.z,
                finalDest.x, finalDest.y + 1.0, finalDest.z,
                1.0F, 0
        ));
    }

    public static void performParryOrExecution(ServerPlayer player, int targetEntityId) {
        if (player == null) {
            return;
        }
        if (!SovereignStateManager.isAscended(player)) {
            if (!SovereignPermissions.canUse(player, SovereignFeature.ASCEND)) {
                return;
            }
            SovereignStateManager.setAscended(player, true);
        }

        ServerLevel level = player.serverLevel();
        Entity target = targetEntityId >= 0 ? level.getEntity(targetEntityId) : null;

        // If directly targeting a monster within 24 blocks -> Point-Blank Execution!
        if (target != null && !target.isRemoved() && !(target instanceof Player)
                && target.distanceToSqr(player) <= 24.0 * 24.0
                && SovereignPermissions.canUse(player, SovereignFeature.EXECUTION)) {
            performPointBlankExecution(player, target);
            return;
        }

        // Otherwise unleash Perfect Code Parry Shockwave!
        SovereignStateManager.PlayerSovereignData data = SovereignStateManager.getOrCreate(player.getUUID());
        data.parryWindowUntilMs = System.currentTimeMillis() + 500L;

        Services.PLATFORM.sendToTrackingAndSelf(player, S2CVfxPacket.simple(
                S2CVfxPacket.VfxType.PARRY_SHOCKWAVE,
                player.getX(), player.getY() + 1.0, player.getZ(),
                0, 0, 0, 8.5F, 0
        ));

        AABB radius = player.getBoundingBox().inflate(8.5D);
        int parried = 0;
        for (Entity e : level.getEntities(player, radius, ent -> ent != player && ent.isAlive())) {
            if (e instanceof Projectile proj) {
                // Reflect projectiles at 2.5x speed!
                Vec3 reversed = proj.getDeltaMovement().scale(-2.5);
                if (reversed.lengthSqr() < 0.5) {
                    reversed = player.getLookAngle().scale(2.5);
                }
                proj.setDeltaMovement(reversed);
                proj.hurtMarked = true;
                parried++;
            } else if (e instanceof LivingEntity && !(e instanceof Player) && !ThreatIntelligence.isProtectedFriendly(e)) {
                EntityControlRegistry.stripPrivileges(e, null);
                Vec3 push = e.position().subtract(player.position()).normalize().scale(2.2).add(0, 0.65, 0);
                SovereignDamageEngine.applySovereignDamage(level, e, player, 24.0F, push);
                WALL_SLAMS.add(new PendingWallSlam(level, e.getUUID(), player.getUUID(), 12));
                parried++;
            }
        }
        if (parried > 0) {
            SovereignStateManager.addOverrideCharge(player, 30.0F);
            TelemetryBus.reportAction(player, TelemetryType.CODE_PARRY, "REFLECTED " + parried + " HOSTILE VECTORS");
        }
    }

    public static void performPointBlankExecution(ServerPlayer player, Entity target) {
        if (player == null || target == null || target.isRemoved() || target instanceof Player) {
            return;
        }
        if (!SovereignPermissions.canUse(player, SovereignFeature.EXECUTION)) {
            return;
        }
        ServerLevel level = player.serverLevel();
        Vec3 start = player.position();
        Vec3 targetPos = target.position();

        // Flash right in front of the monster (2.1 blocks away, locking gaze onto its core)
        Vec3 fromTarget = start.subtract(targetPos);
        Vec3 horiz = new Vec3(fromTarget.x, 0, fromTarget.z);
        Vec3 approachDir = horiz.lengthSqr() > 1.0E-4 ? horiz.normalize() : new Vec3(0, 0, 1);
        Vec3 landing = findSafeBlinkLanding(level, targetPos.add(approachDir.scale(2.1)), SovereignStateManager.isPhaseWalking(player));

        Vec3 lookAtTarget = target.getBoundingBox().getCenter().subtract(landing.add(0, player.getEyeHeight(), 0)).normalize();
        float yaw = (float) Math.toDegrees(Math.atan2(-lookAtTarget.x, lookAtTarget.z));
        float pitch = (float) Math.toDegrees(-Math.asin(Math.max(-1.0, Math.min(1.0, lookAtTarget.y))));

        SovereignInternalContext.runTrusted(() -> {
            player.fallDistance = 0.0F;
            player.teleportTo(level, landing.x, landing.y, landing.z, yaw, pitch);
        });

        Services.PLATFORM.sendToTrackingAndSelf(player, S2CVfxPacket.simple(
                S2CVfxPacket.VfxType.BLINK_TRAIL,
                start.x, start.y + 1.0, start.z,
                landing.x, landing.y + 1.0, landing.z,
                1.2F, 1
        ));

        // Emit collapsing crimson-white wireframe cage & rising voxel shatter VFX!
        Services.PLATFORM.sendToTrackingAndSelf(target, S2CVfxPacket.simple(
                S2CVfxPacket.VfxType.EXECUTION_COLLAPSE,
                target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(),
                target.getBbWidth(), target.getBbHeight(), 0.0,
                Math.max(1.0F, Math.max(target.getBbWidth(), target.getBbHeight())),
                player.getId()
        ));

        // Execute unstoppable Layer 2 hard purge + anti-resurrection Quarantine!
        EntityControlRegistry.hardPurge(level, target, player, EntityControlRegistry.defaultQuarantineSeconds());
    }

    public static void startGravitySlam(ServerPlayer player, Entity target) {
        if (player == null || target == null || target.isRemoved() || target instanceof Player) {
            return;
        }
        EntityControlRegistry.hijackEntity(target, EntityControlRegistry.HijackMode.GRAVITY_SUSPEND, player, 18);
        GRAV_SLAMS.add(new PendingGravSlam(player.serverLevel(), target.getUUID(), player.getUUID(), 12));
    }

    public static void tickServer(MinecraftServer server) {
        // 1. Tick Wall-Slam physics checks
        if (!WALL_SLAMS.isEmpty()) {
            Iterator<PendingWallSlam> it = WALL_SLAMS.iterator();
            while (it.hasNext()) {
                PendingWallSlam slam = it.next();
                Entity ent = slam.level.getEntity(slam.entityUuid);
                if (ent == null || ent.isRemoved() || --slam.ticksRemaining <= 0) {
                    WALL_SLAMS.remove(slam);
                    continue;
                }
                if (ent.horizontalCollision) {
                    ServerPlayer attacker = server.getPlayerList().getPlayer(slam.attackerUuid);
                    // Non-griefing realistic rubble burst off the wall!
                    BlockPos hitPos = ent.blockPosition().relative(ent.getDirection());
                    BlockState wallState = slam.level.getBlockState(hitPos);
                    if (!wallState.isAir()) {
                        slam.level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, wallState),
                                ent.getX(), ent.getY() + ent.getBbHeight() * 0.5, ent.getZ(),
                                28, 0.6, 0.6, 0.6, 0.22);
                    }
                    SovereignDamageEngine.applySovereignDamage(slam.level, ent, attacker, 20.0F, Vec3.ZERO);
                    Services.PLATFORM.sendToTrackingAndSelf(ent, S2CVfxPacket.simple(
                            S2CVfxPacket.VfxType.WALL_SLAM_BURST,
                            ent.getX(), ent.getY() + ent.getBbHeight() * 0.5, ent.getZ(),
                            0, 0, 0, 2.6F, 0
                    ));
                    WALL_SLAMS.remove(slam);
                }
            }
        }

        // 2. Tick Gravity Hoist -> Ground Slam
        if (!GRAV_SLAMS.isEmpty()) {
            Iterator<PendingGravSlam> it = GRAV_SLAMS.iterator();
            while (it.hasNext()) {
                PendingGravSlam gs = it.next();
                Entity ent = gs.level.getEntity(gs.entityUuid);
                if (ent == null || ent.isRemoved()) {
                    GRAV_SLAMS.remove(gs);
                    continue;
                }
                if (!gs.dropping) {
                    if (--gs.ticksUntilDrop <= 0) {
                        gs.dropping = true;
                        EntityControlRegistry.releaseHijack(ent.getUUID());
                        SovereignInternalContext.runTrusted(() -> {
                            ent.setNoGravity(false);
                            ent.setDeltaMovement(0.0, -2.6, 0.0);
                            ent.hurtMarked = true;
                        });
                    }
                } else {
                    if (ent.onGround() || ent.verticalCollision || --gs.dropTicksRemaining <= 0) {
                        ServerPlayer attacker = server.getPlayerList().getPlayer(gs.attackerUuid);
                        BlockState floorState = gs.level.getBlockState(ent.blockPosition().below());
                        if (!floorState.isAir()) {
                            gs.level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, floorState),
                                    ent.getX(), ent.getY() + 0.2, ent.getZ(),
                                    40, 1.4, 0.3, 1.4, 0.25);
                        }
                        AABB impact = ent.getBoundingBox().inflate(5.5D, 2.5D, 5.5D);
                        for (Entity victim : gs.level.getEntities(ent, impact,
                                e -> e instanceof LivingEntity && !(e instanceof Player) && !ThreatIntelligence.isProtectedFriendly(e))) {
                            Vec3 radial = victim.position().subtract(ent.position()).normalize().scale(1.2).add(0, 0.5, 0);
                            SovereignDamageEngine.applySovereignDamage(gs.level, victim, attacker, 28.0F, radial);
                        }
                        SovereignDamageEngine.applySovereignDamage(gs.level, ent, attacker, 45.0F, Vec3.ZERO);
                        Services.PLATFORM.sendToTrackingAndSelf(ent, S2CVfxPacket.simple(
                                S2CVfxPacket.VfxType.GRAV_SLAM_IMPACT,
                                ent.getX(), ent.getY() + 0.1, ent.getZ(),
                                0, 0, 0, 6.0F, 0
                        ));
                        GRAV_SLAMS.remove(gs);
                    }
                }
            }
        }
    }

    private static Vec3 findSafeBlinkLanding(ServerLevel level, Vec3 candidate, boolean allowInsideBlocks) {
        if (allowInsideBlocks) {
            return candidate;
        }
        BlockPos base = BlockPos.containing(candidate);
        for (int dy = 0; dy <= 3; dy++) {
            BlockPos check = base.above(dy);
            if (level.getBlockState(check).getCollisionShape(level, check).isEmpty()
                    && level.getBlockState(check.above()).getCollisionShape(level, check.above()).isEmpty()) {
                return new Vec3(candidate.x, check.getY(), candidate.z);
            }
        }
        return candidate;
    }

    public static void clearAll() {
        WALL_SLAMS.clear();
        GRAV_SLAMS.clear();
    }
}
