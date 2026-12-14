package com.sovereign.override.defense;

import com.sovereign.override.SovereignConstants;
import com.sovereign.override.config.SovereignConfig;
import com.sovereign.override.core.SovereignInternalContext;
import com.sovereign.override.mixin.accessor.EntityAccessor;
import com.sovereign.override.mixin.accessor.ServerLevelAccessor;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.entity.EntityInLevelCallback;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Layer 2 Authority Engine:
 * - DEPRIVILEGE: strips invulnerability / lock-HP / anti-knockback privileges from horror entities
 * - AI_HIJACK: hijacks entities at ServerLevel.tickNonPassenger HEAD (bypassing custom mob AI/tick!)
 * - CONCEPTUAL PURGE: hard-removes entities from ServerLevel storages without invoking overridden remove/discard!
 * - QUARANTINE: suppresses static-hook respawns at ServerLevel.addFreshEntity HEAD!
 */
public final class EntityControlRegistry {
    public enum HijackMode {
        FREEZE,
        PANIC_FLEE,
        INFIGHT,
        GRAVITY_SUSPEND
    }

    public static final class HijackState {
        public final HijackMode mode;
        public final UUID controllerPlayer;
        public final long expiresAtGameTime;
        public final double anchorX;
        public final double anchorY;
        public final double anchorZ;

        public HijackState(HijackMode mode, UUID controllerPlayer, long expiresAtGameTime, Vec3 anchor) {
            this.mode = mode;
            this.controllerPlayer = controllerPlayer;
            this.expiresAtGameTime = expiresAtGameTime;
            this.anchorX = anchor.x;
            this.anchorY = anchor.y;
            this.anchorZ = anchor.z;
        }
    }

    public static final class QuarantineEntry {
        public final ResourceLocation entityTypeId;
        public final long expiresAtEpochMs;
        public final AtomicInteger suppressedCount = new AtomicInteger(0);
        public volatile long lastNotifiedMs = 0L;
        @Nullable
        public final UUID lastExecutor;

        public QuarantineEntry(ResourceLocation entityTypeId, long expiresAtEpochMs, @Nullable UUID lastExecutor) {
            this.entityTypeId = entityTypeId;
            this.expiresAtEpochMs = expiresAtEpochMs;
            this.lastExecutor = lastExecutor;
        }
    }

    private static final Set<UUID> STRIPPED_ENTITIES = ConcurrentHashMap.newKeySet();
    private static final Map<UUID, HijackState> HIJACKED_ENTITIES = new ConcurrentHashMap<>();
    private static final Set<UUID> PURGING_ENTITIES = ConcurrentHashMap.newKeySet();
    // Silent 0.5s micro-guard preventing cursed mobs from spawning clones inside remove()/onRemovedFromWorld()
    private static final Map<ResourceLocation, Long> SILENT_CLONE_GUARD = new ConcurrentHashMap<>();
    private static final Map<ResourceLocation, QuarantineEntry> QUARANTINED_TYPES = new ConcurrentHashMap<>();

    private EntityControlRegistry() {}

    public static void stripPrivileges(Entity target, @Nullable ServerPlayer executor) {
        if (target == null || target instanceof Player) {
            return;
        }
        STRIPPED_ENTITIES.add(target.getUUID());
        ThreatIntelligence.learnHostileEntity(target);
        SovereignInternalContext.runTrusted(() -> {
            target.setInvulnerable(false);
            target.setInvisible(false);
            target.setGlowingTag(true);
            if (target instanceof LivingEntity living) {
                living.invulnerableTime = 0;
            }
        });
        if (executor != null) {
            ResourceLocation key = EntityType.getKey(target.getType());
            TelemetryBus.reportAction(executor, TelemetryType.PRIVILEGE_STRIPPED,
                    (key != null ? key.getPath() : target.getName().getString()) + " · 无敌特权已粉碎");
        }
    }

    public static boolean isStripped(UUID uuid) {
        return STRIPPED_ENTITIES.contains(uuid);
    }

    public static void hijackEntity(Entity target, HijackMode mode, ServerPlayer controller, int durationTicks) {
        if (target == null || target instanceof Player) {
            return;
        }
        stripPrivileges(target, null);
        long expiry = target.level().getGameTime() + Math.max(20, durationTicks);
        HIJACKED_ENTITIES.put(target.getUUID(), new HijackState(mode, controller.getUUID(), expiry, target.position().add(0, 2.5, 0)));
        ResourceLocation key = EntityType.getKey(target.getType());
        String modeZh = switch (mode) {
            case FREEZE -> "原地颤抖定身";
            case PANIC_FLEE -> "恐惧抱头逃窜";
            case INFIGHT -> "挑拨互殴";
            case GRAVITY_SUSPEND -> "反重力悬空";
        };
        TelemetryBus.reportAction(controller, TelemetryType.AI_HIJACKED,
                (key != null ? key.getPath() : target.getName().getString()) + " → " + modeZh);
    }

    public static void releaseHijack(UUID uuid) {
        HIJACKED_ENTITIES.remove(uuid);
    }

    public static boolean isHijacked(UUID uuid) {
        return HIJACKED_ENTITIES.containsKey(uuid);
    }

    public static boolean isPurging(UUID uuid) {
        return PURGING_ENTITIES.contains(uuid);
    }

    /**
     * Called at ServerLevel.tickNonPassenger HEAD.
     * Returns true if Sovereign Override hijacked/consumed this entity's tick (original entity.tick() MUST be skipped).
     */
    public static boolean handleServerEntityTick(ServerLevel level, Entity entity) {
        if (entity instanceof Player) {
            return false;
        }
        UUID uuid = entity.getUUID();
        if (PURGING_ENTITIES.contains(uuid)) {
            return true;
        }

        HijackState state = HIJACKED_ENTITIES.get(uuid);
        if (state == null) {
            return false;
        }

        if (level.getGameTime() > state.expiresAtGameTime) {
            HIJACKED_ENTITIES.remove(uuid);
            return false;
        }

        SovereignInternalContext.runTrusted(() -> runHijackBehavior(level, entity, state));
        return true;
    }

    private static void runHijackBehavior(ServerLevel level, Entity entity, HijackState state) {
        entity.setInvulnerable(false);
        entity.setInvisible(false);

        switch (state.mode) {
            case FREEZE -> {
                // Tremble helplessly in place; completely skips monster's own tick/AI!
                entity.setDeltaMovement(Vec3.ZERO);
                entity.hurtMarked = true;
                float jitter = (level.getGameTime() % 2 == 0) ? 5.0F : -5.0F;
                entity.setYRot(entity.getYRot() + jitter);
                if (entity instanceof LivingEntity living) {
                    living.setYHeadRot(entity.getYRot());
                }
            }
            case GRAVITY_SUSPEND -> {
                Vec3 toAnchor = new Vec3(state.anchorX - entity.getX(), state.anchorY - entity.getY(), state.anchorZ - entity.getZ());
                entity.setDeltaMovement(toAnchor.scale(0.25));
                entity.hurtMarked = true;
                entity.setNoGravity(true);
                entity.hasImpulse = true;
                entity.setPos(entity.getX() + entity.getDeltaMovement().x,
                        entity.getY() + entity.getDeltaMovement().y,
                        entity.getZ() + entity.getDeltaMovement().z);
            }
            case PANIC_FLEE -> {
                Player controller = level.getPlayerByUUID(state.controllerPlayer);
                Vec3 awayDir;
                if (controller != null) {
                    Vec3 diff = entity.position().subtract(controller.position());
                    awayDir = new Vec3(diff.x, 0, diff.z);
                    if (awayDir.lengthSqr() < 1.0E-4) {
                        awayDir = new Vec3(1, 0, 0);
                    }
                    awayDir = awayDir.normalize();
                } else {
                    awayDir = new Vec3(Math.cos(level.getGameTime() * 0.2), 0, Math.sin(level.getGameTime() * 0.2));
                }
                double speed = 0.45;
                Vec3 vel = new Vec3(awayDir.x * speed, entity.onGround() ? 0.08 : -0.25, awayDir.z * speed);
                entity.setDeltaMovement(vel);
                entity.move(net.minecraft.world.entity.MoverType.SELF, vel);
                float fleeYaw = (float) (Math.toDegrees(Math.atan2(-awayDir.x, awayDir.z)));
                entity.setYRot(fleeYaw);
                if (entity instanceof LivingEntity living) {
                    living.setYHeadRot(fleeYaw);
                }
                entity.hurtMarked = true;
            }
            case INFIGHT -> {
                if (entity instanceof Mob mob) {
                    AABB box = entity.getBoundingBox().inflate(24.0);
                    List<LivingEntity> others = level.getEntitiesOfClass(LivingEntity.class, box,
                            e -> e != entity && !(e instanceof Player) && !ThreatIntelligence.isProtectedFriendly(e));
                    if (!others.isEmpty()) {
                        LivingEntity foe = others.get(0);
                        mob.setTarget(foe);
                        Vec3 toward = foe.position().subtract(entity.position());
                        double dist = toward.length();
                        if (dist > 1.8) {
                            Vec3 step = toward.normalize().scale(0.38);
                            entity.move(net.minecraft.world.entity.MoverType.SELF, new Vec3(step.x, entity.onGround() ? 0.05 : -0.2, step.z));
                        } else if (level.getGameTime() % 10 == 0) {
                            SovereignDamageEngine.applySovereignDamage(level, foe, null, 8.0F, toward.normalize().scale(0.7));
                        }
                    }
                }
            }
        }
    }

    /**
     * Layer 2 Conceptual Erasure:
     * Completely bypasses subclass-overridden Entity.remove() / discard() / kill() / onRemovedFromWorld().
     */
    public static void hardPurge(ServerLevel level, Entity target, @Nullable ServerPlayer executor, int quarantineSeconds) {
        if (target == null || target instanceof Player) {
            return;
        }
        UUID uuid = target.getUUID();
        ResourceLocation typeId = EntityType.getKey(target.getType());

        // 1. Freeze immediately before any removal callback can fire
        PURGING_ENTITIES.add(uuid);
        STRIPPED_ENTITIES.remove(uuid);
        HIJACKED_ENTITIES.remove(uuid);
        ThreatIntelligence.learnHostileEntity(target);

        // 2. Always apply a silent 500ms anti-death-clone guard so cursed remove() hooks can't clone on death,
        //    and ONLY register long-term species Quarantine when explicitly requested (quarantineSeconds > 0)!
        if (typeId != null && !"minecraft:player".equals(typeId.toString())) {
            SILENT_CLONE_GUARD.put(typeId, System.currentTimeMillis() + 500L);
            if (quarantineSeconds > 0) {
                long expiresAt = System.currentTimeMillis() + (quarantineSeconds * 1000L);
                QUARANTINED_TYPES.put(typeId, new QuarantineEntry(typeId, expiresAt, executor != null ? executor.getUUID() : null));
            }
        }

        // Visual burst on server (Phase 3 will add full wireframe collapse S2C VFX)
        level.sendParticles(ParticleTypes.END_ROD, target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(),
                24, target.getBbWidth() * 0.5, target.getBbHeight() * 0.4, target.getBbWidth() * 0.5, 0.12);

        SovereignInternalContext.runTrusted(() -> {
            try {
                // 3. Eject passengers & stop riding without triggering custom overrides where avoidable
                target.stopRiding();
                target.ejectPassengers();

                // 4. Directly set removalReason via Mixin Accessor (skips overridden Entity.remove / discard!)
                EntityAccessor entityAccessor = (EntityAccessor) target;
                entityAccessor.sovereign$setRemovalReason(Entity.RemovalReason.DISCARDED);

                // 5. Remove from ServerLevel's EntityTickList directly
                ServerLevelAccessor levelAccessor = (ServerLevelAccessor) level;
                levelAccessor.sovereign$getEntityTickList().remove(target);

                // 6. Invoke levelCallback.onRemove directly to unlink from PersistentEntitySectionManager & ChunkMap
                EntityInLevelCallback callback = entityAccessor.sovereign$getLevelCallback();
                if (callback != null && callback != EntityInLevelCallback.NULL) {
                    callback.onRemove(Entity.RemovalReason.DISCARDED);
                    entityAccessor.sovereign$setLevelCallback(EntityInLevelCallback.NULL);
                }

                // 7. Force-broadcast removal packet to all clients in this dimension
                ClientboundRemoveEntitiesPacket removePacket = new ClientboundRemoveEntitiesPacket(target.getId());
                for (ServerPlayer sp : level.players()) {
                    sp.connection.send(removePacket);
                }
            } catch (Throwable t) {
                SovereignConstants.LOGGER.error("Hard purge fallback triggered for {}", target, t);
            } finally {
                PURGING_ENTITIES.remove(uuid);
            }
        });

        if (executor != null) {
            String name = typeId != null ? typeId.getPath() : target.getName().getString();
            if (quarantineSeconds > 0) {
                TelemetryBus.reportAction(executor, TelemetryType.ENTITY_PURGED, name + " · 已手动封印 " + quarantineSeconds + "秒（指天可一键解封）");
            } else {
                TelemetryBus.reportAction(executor, TelemetryType.ENTITY_PURGED, name + " · 已彻底抹除");
            }
        }
    }

    /**
     * Called at ServerLevel.addFreshEntity / PersistentEntitySectionManager.addNewEntity HEAD.
     * Returns true if this entity type is currently blocked by the 0.5s silent clone-guard or manual Quarantine.
     */
    public static boolean shouldSuppressSpawn(ServerLevel level, Entity entity) {
        if (entity == null || entity instanceof Player || SovereignInternalContext.isTrusted()) {
            return false;
        }
        ResourceLocation typeId = EntityType.getKey(entity.getType());
        if (typeId == null) {
            return false;
        }
        long now = System.currentTimeMillis();

        // 1) Silent 500ms micro-guard against death-hook clone exploits (NEVER notifies or spams!)
        Long cloneGuardUntil = SILENT_CLONE_GUARD.get(typeId);
        if (cloneGuardUntil != null) {
            if (now <= cloneGuardUntil) {
                return true;
            }
            SILENT_CLONE_GUARD.remove(typeId);
        }

        // 2) Manual long-term species Quarantine (strictly non-spammy: notifies at most once per 30s!)
        QuarantineEntry entry = QUARANTINED_TYPES.get(typeId);
        if (entry == null) {
            return false;
        }
        if (now > entry.expiresAtEpochMs) {
            QUARANTINED_TYPES.remove(typeId);
            return false;
        }

        int count = entry.suppressedCount.incrementAndGet();
        if (entry.lastExecutor != null && (entry.lastNotifiedMs == 0L || now - entry.lastNotifiedMs > 30_000L)) {
            entry.lastNotifiedMs = now;
            ServerPlayer executor = level.getServer().getPlayerList().getPlayer(entry.lastExecutor);
            if (executor != null) {
                TelemetryBus.reportAction(executor, TelemetryType.RESPAWN_SUPPRESSED,
                        typeId.getPath() + " 封印生效中（已静默拦截 x" + count + "）");
            }
        }
        return true;
    }

    public static Map<ResourceLocation, QuarantineEntry> getQuarantinedTypes() {
        long now = System.currentTimeMillis();
        QUARANTINED_TYPES.entrySet().removeIf(e -> now > e.getValue().expiresAtEpochMs);
        return Collections.unmodifiableMap(QUARANTINED_TYPES);
    }

    public static List<String> getQuarantinedTypeIds() {
        long now = System.currentTimeMillis();
        QUARANTINED_TYPES.entrySet().removeIf(e -> now > e.getValue().expiresAtEpochMs);
        return QUARANTINED_TYPES.keySet().stream()
                .map(ResourceLocation::toString)
                .sorted()
                .toList();
    }

    public static boolean unsealEntityType(ResourceLocation typeId) {
        if (typeId == null) {
            return false;
        }
        SILENT_CLONE_GUARD.remove(typeId);
        return QUARANTINED_TYPES.remove(typeId) != null;
    }

    public static int getQuarantinedCount() {
        long now = System.currentTimeMillis();
        QUARANTINED_TYPES.entrySet().removeIf(e -> now > e.getValue().expiresAtEpochMs);
        return QUARANTINED_TYPES.size();
    }

    public static int clearQuarantine() {
        int removed = QUARANTINED_TYPES.size();
        QUARANTINED_TYPES.clear();
        SILENT_CLONE_GUARD.clear();
        return removed;
    }

    public static int defaultQuarantineSeconds() {
        return SovereignConfig.server().defaultQuarantineSeconds;
    }

    public static void clearAll() {
        STRIPPED_ENTITIES.clear();
        HIJACKED_ENTITIES.clear();
        PURGING_ENTITIES.clear();
        SILENT_CLONE_GUARD.clear();
        QUARANTINED_TYPES.clear();
    }
}
