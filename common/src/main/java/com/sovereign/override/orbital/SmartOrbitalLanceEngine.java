package com.sovereign.override.orbital;

import com.sovereign.override.config.SovereignConfig;
import com.sovereign.override.core.SovereignFeature;
import com.sovereign.override.core.SovereignPermissions;
import com.sovereign.override.defense.EntityControlRegistry;
import com.sovereign.override.defense.RealitySnapshotManager;
import com.sovereign.override.defense.SovereignDamageEngine;
import com.sovereign.override.defense.TelemetryBus;
import com.sovereign.override.defense.TelemetryType;
import com.sovereign.override.defense.ThreatIntelligence;
import com.sovereign.override.network.S2COrbitalBeamPacket;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Predicate;

/**
 * Smart Orbital Weapon ("SMART_ORBITAL_LANCE" & "WRATH_OF_HEAVEN"):
 * 1) Descends at a thrilling, eye-readable speed (~28 blocks/sec) along obstacle-weaving 3D refraction waypoints.
 * 2) When completely obstructed or explicitly authorized -> escalates to "Wrath of Heaven" (crimson-gold),
 *    carving a crisp geometric hexagonal bore at readable speed while recording blocks for Reality Rollback
 *    and protecting player container BlockEntities!
 * 3) At the terminal node, pauses 0.25s for a Prism Halo bloom, then splits into 3-10 surgical MIRV beams
 *    striking all marked/nearby threats simultaneously!
 */
public final class SmartOrbitalLanceEngine {
    private static final float SURGICAL_SPEED_BPT = 1.55F; // ~31 blocks/sec (fast yet trackable!)
    private static final float WRATH_SPEED_BPT = 1.35F;    // ~27 blocks/sec (visceral readable clearing!)
    private static final int PRISM_BLOOM_TICKS = 5;        // 0.25s terminal split pause

    private static final AtomicInteger NEXT_BEAM_ID = new AtomicInteger(1);
    private static final List<ActiveOrbitalBeam> ACTIVE_BEAMS = new CopyOnWriteArrayList<>();

    private SmartOrbitalLanceEngine() {}

    private static final class ActiveOrbitalBeam {
        final int beamId;
        final ServerLevel level;
        final UUID ownerUuid;
        final boolean wrathMode;
        final float speedBpt;
        final List<Vec3> spine;
        final double totalSpineLength;
        final List<UUID> splitTargetUuids;
        final List<Vec3> splitFallbackPositions;

        double traveled = 0.0;
        int bloomTicksLeft = PRISM_BLOOM_TICKS;
        boolean reachedTerminal = false;

        ActiveOrbitalBeam(int beamId, ServerLevel level, UUID ownerUuid, boolean wrathMode, float speedBpt,
                          List<Vec3> spine, List<UUID> splitTargetUuids, List<Vec3> splitFallbackPositions) {
            this.beamId = beamId;
            this.level = level;
            this.ownerUuid = ownerUuid;
            this.wrathMode = wrathMode;
            this.speedBpt = speedBpt;
            this.spine = spine;
            this.totalSpineLength = computePolylineLength(spine);
            this.splitTargetUuids = splitTargetUuids;
            this.splitFallbackPositions = splitFallbackPositions;
        }
    }

    public static void launchSmartLance(ServerPlayer player, Entity primaryTarget, boolean forceWrath) {
        if (player == null || primaryTarget == null || primaryTarget.isRemoved()) {
            return;
        }
        SovereignFeature req = forceWrath ? SovereignFeature.WRATH_OF_HEAVEN : SovereignFeature.ORBITAL_LANCE;
        if (!SovereignPermissions.canUse(player, req)) {
            return;
        }
        ServerLevel level = player.serverLevel();
        Vec3 targetCenter = primaryTarget.getBoundingBox().getCenter();
        Vec3 terminalNode = targetCenter.add(0.0, Math.max(3.5, primaryTarget.getBbHeight() + 2.5), 0.0);

        // Choose sky/high-portal entry point above player/target
        Vec3 skyOrigin = findOrbitalOrigin(level, player.position(), targetCenter);

        Predicate<BlockPos> isBlocked = pos -> !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
        OrbitalPathPlanner.PlanResult plan = OrbitalPathPlanner.planTrajectory(skyOrigin, terminalNode, isBlocked, forceWrath);
        boolean wrathMode = plan.wrathModeRequired() && SovereignPermissions.canUse(player, SovereignFeature.WRATH_OF_HEAVEN);

        // Collect primary + nearby threats for terminal MIRV multi-beam split (up to 10 beams for hordes!)
        List<Entity> splitEntities = collectSplitTargets(level, player, primaryTarget, wrathMode ? 12 : 7);
        List<UUID> targetUuids = new ArrayList<>();
        List<Vec3> splitPositions = new ArrayList<>();
        for (Entity e : splitEntities) {
            targetUuids.add(e.getUUID());
            splitPositions.add(e.getBoundingBox().getCenter());
        }

        if (wrathMode) {
            RealitySnapshotManager.beginSnapshot(level);
            TelemetryBus.reportAction(player, TelemetryType.WRATH_OF_HEAVEN,
                    plan.obstructed()
                            ? "OBSTRUCTION DETECTED :: EXECUTING WRATH OF HEAVEN (" + splitEntities.size() + " TARGETS)"
                            : "WRATH OF HEAVEN AUTHORIZED (" + splitEntities.size() + " TARGETS)");
        } else {
            TelemetryBus.reportAction(player, TelemetryType.ORBITAL_LOCK,
                    "SMART GUIDED LANCE (" + plan.spineWaypoints().size() + " NODES -> " + splitEntities.size() + " SPLIT)");
        }

        int beamId = NEXT_BEAM_ID.getAndIncrement();
        float speed = wrathMode ? WRATH_SPEED_BPT : SURGICAL_SPEED_BPT;

        ActiveOrbitalBeam active = new ActiveOrbitalBeam(
                beamId, level, player.getUUID(), wrathMode, speed,
                plan.spineWaypoints(), targetUuids, splitPositions
        );
        ACTIVE_BEAMS.add(active);

        // Broadcast full synchronized trajectory to player & all nearby LAN/Co-op teammates!
        S2COrbitalBeamPacket packet = new S2COrbitalBeamPacket(beamId, wrathMode, speed, plan.spineWaypoints(), splitPositions);
        for (ServerPlayer viewer : level.players()) {
            if (viewer.distanceToSqr(targetCenter) <= 160.0 * 160.0) {
                Services.PLATFORM.sendToPlayer(viewer, packet);
            }
        }
    }

    public static void tickServer(MinecraftServer server) {
        if (ACTIVE_BEAMS.isEmpty()) {
            return;
        }
        Iterator<ActiveOrbitalBeam> it = ACTIVE_BEAMS.iterator();
        while (it.hasNext()) {
            ActiveOrbitalBeam beam = it.next();
            ServerPlayer owner = server.getPlayerList().getPlayer(beam.ownerUuid);

            if (!beam.reachedTerminal) {
                double prevDist = beam.traveled;
                beam.traveled = Math.min(beam.totalSpineLength, beam.traveled + beam.speedBpt);
                Vec3 headPos = sampleAlongPolyline(beam.spine, beam.traveled);

                if (beam.wrathMode) {
                    carveWrathBoreSegment(beam.level, owner, sampleAlongPolyline(beam.spine, prevDist), headPos);
                }

                if (beam.traveled >= beam.totalSpineLength - 0.05) {
                    beam.reachedTerminal = true;
                }
            } else {
                if (--beam.bloomTicksLeft <= 0) {
                    detonateTerminalMirvSplit(beam, owner);
                    ACTIVE_BEAMS.remove(beam);
                }
            }
        }
    }

    private static void carveWrathBoreSegment(ServerLevel level, ServerPlayer owner, Vec3 from, Vec3 to) {
        boolean protectContainers = SovereignConfig.server().protectPlayerContainersFromWrath;
        int minY = level.getMinBuildHeight() + 4;
        int radius = 2;

        int steps = Math.max(1, (int) Math.ceil(from.distanceTo(to)));
        for (int s = 0; s <= steps; s++) {
            Vec3 center = from.lerp(to, steps == 0 ? 1.0 : (double) s / steps);
            BlockPos origin = BlockPos.containing(center);

            for (int dx = -radius; dx <= radius; dx++) {
                for (int dy = -radius; dy <= radius; dy++) {
                    for (int dz = -radius; dz <= radius; dz++) {
                        // Crisp geometric octagonal/cylindrical bore cross-section!
                        if (dx * dx + dy * dy + dz * dz > radius * radius + 1) {
                            continue;
                        }
                        BlockPos bp = origin.offset(dx, dy, dz);
                        if (bp.getY() < minY) {
                            continue;
                        }
                        BlockState state = level.getBlockState(bp);
                        if (state.isAir() || state.getBlock() == Blocks.BEDROCK) {
                            continue;
                        }
                        if (protectContainers && level.getBlockEntity(bp) != null) {
                            continue;
                        }
                        RealitySnapshotManager.recordBlockBeforeChange(level, bp, state);
                        level.setBlock(bp, Blocks.AIR.defaultBlockState(), 3);
                        if ((dx + dy + dz) % 2 == 0) {
                            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state),
                                    bp.getX() + 0.5, bp.getY() + 0.5, bp.getZ() + 0.5,
                                    3, 0.25, 0.25, 0.25, 0.16);
                        }
                    }
                }
            }

            // Searing shockwave damage along the advancing beam path
            AABB pathBox = new AABB(center, center).inflate(3.5);
            for (Entity victim : level.getEntities(owner, pathBox,
                    e -> e instanceof LivingEntity && !(e instanceof Player) && !ThreatIntelligence.isProtectedFriendly(e))) {
                SovereignDamageEngine.applySovereignDamage(level, victim, owner, 45.0F, new Vec3(0, 0.4, 0));
            }
        }
    }

    private static void detonateTerminalMirvSplit(ActiveOrbitalBeam beam, ServerPlayer owner) {
        float directDamage = beam.wrathMode ? 180.0F : 95.0F;
        double aoeRadius = beam.wrathMode ? 14.0 : 4.5;

        for (int i = 0; i < beam.splitTargetUuids.size(); i++) {
            UUID uid = beam.splitTargetUuids.get(i);
            Entity target = beam.level.getEntity(uid);
            Vec3 impactPos = (target != null && !target.isRemoved())
                    ? target.getBoundingBox().getCenter()
                    : beam.splitFallbackPositions.get(i);

            if (target != null && !target.isRemoved()) {
                EntityControlRegistry.stripPrivileges(target, null);
                SovereignDamageEngine.applySovereignDamage(beam.level, target, owner, directDamage, new Vec3(0, 0.8, 0));
            }

            // Massive Wrath of Heaven AoE purge wave around each terminal split impact!
            AABB aoe = new AABB(impactPos, impactPos).inflate(aoeRadius);
            for (Entity nearby : beam.level.getEntities(owner, aoe,
                    e -> e instanceof LivingEntity && !(e instanceof Player) && !ThreatIntelligence.isProtectedFriendly(e))) {
                Vec3 push = nearby.position().subtract(impactPos);
                Vec3 dir = push.lengthSqr() > 1.0E-4 ? push.normalize() : new Vec3(0, 1, 0);
                SovereignDamageEngine.applySovereignDamage(beam.level, nearby, owner,
                        beam.wrathMode ? 85.0F : 30.0F, dir.scale(beam.wrathMode ? 2.2 : 1.1).add(0, 0.5, 0));
            }

            // Precision terminal crater clean-up in Wrath mode (still respects container protection & snapshot!)
            if (beam.wrathMode) {
                carveWrathBoreSegment(beam.level, owner, impactPos.add(0, 1.5, 0), impactPos);
            }

            beam.level.sendParticles(ParticleTypes.END_ROD,
                    impactPos.x, impactPos.y, impactPos.z,
                    beam.wrathMode ? 48 : 24, 1.2, 1.2, 1.2, 0.25);
        }
    }

    private static List<Entity> collectSplitTargets(ServerLevel level, ServerPlayer player, Entity primary, int maxTargets) {
        List<Entity> result = new ArrayList<>();
        result.add(primary);
        AABB scan = primary.getBoundingBox().inflate(22.0D);
        List<LivingEntity> nearbyThreats = level.getEntitiesOfClass(LivingEntity.class, scan,
                e -> e != primary && e != player && e.isAlive() && ThreatIntelligence.isAutoThreat(e, player));
        nearbyThreats.sort(Comparator.comparingDouble(e -> e.distanceToSqr(primary)));
        for (LivingEntity e : nearbyThreats) {
            if (result.size() >= maxTargets) {
                break;
            }
            result.add(e);
        }
        return result;
    }

    private static Vec3 findOrbitalOrigin(ServerLevel level, Vec3 playerPos, Vec3 targetPos) {
        // Prefer an elevated vantage point above the target; if underground/Backrooms, pick an open air pocket above player/target
        Vec3 idealSky = new Vec3(targetPos.x + 6.0, Math.min(level.getMaxBuildHeight() - 4, targetPos.y + 38.0), targetPos.z - 6.0);
        if (level.getBlockState(BlockPos.containing(idealSky)).isAir()) {
            return idealSky;
        }
        // In caves / Backrooms indoor ceilings: open a high-altitude spatial portal in the highest open space above the player!
        BlockPos playerBlock = BlockPos.containing(playerPos);
        for (int dy = 18; dy >= 4; dy--) {
            BlockPos check = playerBlock.above(dy);
            if (level.getBlockState(check).isAir()) {
                return new Vec3(check.getX() + 0.5, check.getY() + 0.5, check.getZ() + 0.5);
            }
        }
        return idealSky;
    }

    public static double computePolylineLength(List<Vec3> pts) {
        double len = 0.0;
        for (int i = 1; i < pts.size(); i++) {
            len += pts.get(i - 1).distanceTo(pts.get(i));
        }
        return Math.max(0.01, len);
    }

    public static Vec3 sampleAlongPolyline(List<Vec3> pts, double dist) {
        if (pts.isEmpty()) {
            return Vec3.ZERO;
        }
        if (pts.size() == 1 || dist <= 0.0) {
            return pts.get(0);
        }
        double acc = 0.0;
        for (int i = 1; i < pts.size(); i++) {
            Vec3 a = pts.get(i - 1);
            Vec3 b = pts.get(i);
            double seg = a.distanceTo(b);
            if (acc + seg >= dist && seg > 1.0E-5) {
                return a.lerp(b, (dist - acc) / seg);
            }
            acc += seg;
        }
        return pts.get(pts.size() - 1);
    }

    public static void clearAll() {
        ACTIVE_BEAMS.clear();
    }
}
