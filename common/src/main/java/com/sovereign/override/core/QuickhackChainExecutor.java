package com.sovereign.override.core;

import com.sovereign.override.combat.CombatActionEngine;
import com.sovereign.override.defense.EntityControlRegistry;
import com.sovereign.override.defense.RealitySnapshotManager;
import com.sovereign.override.defense.TelemetryBus;
import com.sovereign.override.defense.TelemetryType;
import com.sovereign.override.defense.ThreatIntelligence;
import com.sovereign.override.network.S2CVfxPacket;
import com.sovereign.override.orbital.SmartOrbitalLanceEngine;
import com.sovereign.override.platform.Services;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;

import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Server-side Quickhack Protocol Chain Sequencer.
 * Executes queued 1-4 step protocol combos with crisp 8-tick (0.4s) cinematic cadence
 * so players watch each stage detonate sequentially (e.g. Deprivilege -> Grav Slam -> Orbital Lance).
 */
public final class QuickhackChainExecutor {
    private static final int TICKS_BETWEEN_STEPS = 8;
    private static final List<ActiveChain> ACTIVE_CHAINS = new CopyOnWriteArrayList<>();

    private QuickhackChainExecutor() {}

    private static final class ActiveChain {
        final UUID playerUuid;
        final int targetEntityId;
        final Deque<QuickhackProtocol> queue;
        int ticksUntilNext = 0;

        ActiveChain(UUID playerUuid, int targetEntityId, List<QuickhackProtocol> steps) {
            this.playerUuid = playerUuid;
            this.targetEntityId = targetEntityId;
            this.queue = new ArrayDeque<>(steps);
        }
    }

    public static void enqueueEntityChain(ServerPlayer player, int targetEntityId, List<QuickhackProtocol> steps) {
        if (player == null || steps == null || steps.isEmpty()) {
            return;
        }
        // Auto-ascend if authorized and player initiates a Quickhack directly from Dormant!
        if (!SovereignStateManager.isAscended(player) && SovereignPermissions.canUse(player, SovereignFeature.ASCEND)) {
            SovereignStateManager.setAscended(player, true);
        }
        ACTIVE_CHAINS.add(new ActiveChain(player.getUUID(), targetEntityId, steps));
    }

    public static void tickServer(MinecraftServer server) {
        if (ACTIVE_CHAINS.isEmpty()) {
            return;
        }
        Iterator<ActiveChain> it = ACTIVE_CHAINS.iterator();
        while (it.hasNext()) {
            ActiveChain chain = it.next();
            if (chain.ticksUntilNext > 0) {
                chain.ticksUntilNext--;
                continue;
            }
            ServerPlayer player = server.getPlayerList().getPlayer(chain.playerUuid);
            if (player == null || chain.queue.isEmpty()) {
                ACTIVE_CHAINS.remove(chain);
                continue;
            }
            QuickhackProtocol next = chain.queue.pollFirst();
            if (next != null) {
                executeEntityProtocol(player, chain.targetEntityId, next);
            }
            if (chain.queue.isEmpty()) {
                ACTIVE_CHAINS.remove(chain);
            } else {
                chain.ticksUntilNext = TICKS_BETWEEN_STEPS;
            }
        }
    }

    public static void executeEntityProtocol(ServerPlayer player, int targetEntityId, QuickhackProtocol protocol) {
        if (!SovereignPermissions.canUse(player, protocol.requiredFeature())) {
            return;
        }
        ServerLevel level = player.serverLevel();
        Entity target = level.getEntity(targetEntityId);
        if (target == null || target.isRemoved()) {
            return;
        }

        switch (protocol) {
            case DEPRIVILEGE -> {
                EntityControlRegistry.stripPrivileges(target, player);
                Services.PLATFORM.sendToTrackingAndSelf(target, S2CVfxPacket.simple(
                        S2CVfxPacket.VfxType.PRIVILEGE_SHATTER,
                        target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(),
                        0, 0, 0, Math.max(1.2F, target.getBbWidth() * 1.4F), 0
                ));
            }
            case HIJACK_FREEZE -> EntityControlRegistry.hijackEntity(target, EntityControlRegistry.HijackMode.FREEZE, player, 240);
            case HIJACK_FLEE -> EntityControlRegistry.hijackEntity(target, EntityControlRegistry.HijackMode.PANIC_FLEE, player, 240);
            case HIJACK_INFIGHT -> EntityControlRegistry.hijackEntity(target, EntityControlRegistry.HijackMode.INFIGHT, player, 300);
            case GRAV_SLAM -> CombatActionEngine.startGravitySlam(player, target);
            case ORBITAL_LANCE -> SmartOrbitalLanceEngine.launchSmartLance(player, target, false);
            case WRATH_OF_HEAVEN -> SmartOrbitalLanceEngine.launchSmartLance(player, target, true);
            case EXECUTION_PURGE -> CombatActionEngine.performPointBlankExecution(player, target);
            case SEAL_SPECIES -> {
                EntityControlRegistry.hardPurge(level, target, player, EntityControlRegistry.defaultQuarantineSeconds());
                SovereignStateManager.syncToClient(player);
            }
            default -> executeWorldDirective(player, protocol);
        }
    }

    public static void executeWorldDirective(ServerPlayer player, QuickhackProtocol protocol) {
        if (player == null || !SovereignPermissions.canUse(player, protocol.requiredFeature())) {
            return;
        }
        switch (protocol) {
            case TRUE_SIGHT_SWEEP -> {
                if (!SovereignStateManager.isAscended(player)) {
                    SovereignStateManager.setAscended(player, true);
                } else {
                    SovereignInternalContext.runTrusted(() -> {
                        player.removeAllEffects();
                        player.clearFire();
                    });
                    SovereignStateManager.getOrCreate(player.getUUID()).trueSight = true;
                    SovereignStateManager.syncToClient(player);
                    Services.PLATFORM.sendToTrackingAndSelf(player, S2CVfxPacket.simple(
                            S2CVfxPacket.VfxType.REALITY_SCAN_WAVE,
                            player.getX(), player.getY() + 1.0, player.getZ(),
                            0, 0, 0, 64.0F, 0
                    ));
                }
                TelemetryBus.reportAction(player, TelemetryType.ASCEND_ACTIVATED, "现实重构波释放 · 黑雾与异常着色器已净化");
            }
            case TOGGLE_PHASE_WALK -> {
                boolean enabled = SovereignStateManager.togglePhaseWalk(player);
                TelemetryBus.reportAction(player, TelemetryType.ASCEND_ACTIVATED,
                        "相位穿墙 · " + (enabled ? "已开启" : "已关闭"));
            }
            case TOGGLE_SANDEVISTAN -> {
                boolean enabled = SovereignStateManager.toggleSandevistan(player);
                TelemetryBus.reportAction(player, TelemetryType.ASCEND_ACTIVATED,
                        "斯安威斯坦 0.2x · " + (enabled ? "已启动" : "已关闭"));
            }
            case TOGGLE_STEALTH_FLIGHT -> {
                boolean enabled = SovereignStateManager.toggleStealthFlight(player);
                TelemetryBus.reportAction(player, TelemetryType.ASCEND_ACTIVATED,
                        "主权浮空 · " + (enabled ? "已启动" : "已关闭"));
            }
            case REALITY_ROLLBACK -> {
                int restored = RealitySnapshotManager.rollbackLatest(player.serverLevel(), player);
                TelemetryBus.reportAction(player, TelemetryType.REALITY_ROLLBACK,
                        restored > 0 ? "已时光倒流复原 " + restored + " 个方块" : "当前没有可回滚的地形快照");
            }
            case CLEAR_QUARANTINE -> {
                int cleared = EntityControlRegistry.clearQuarantine();
                SovereignStateManager.syncToClient(player);
                TelemetryBus.reportAction(player, TelemetryType.RESPAWN_SUPPRESSED,
                        cleared > 0 ? "已解除全部 " + cleared + " 项物种封印，怪物恢复正常刷新" : "当前没有任何封印中的物种");
            }
            case TRACE_RECENT_HOSTILE -> {
                ServerLevel level = player.serverLevel();
                SovereignStateManager.PlayerSovereignData data = SovereignStateManager.getOrCreate(player.getUUID());
                Entity target = data.lastHostileEntityUuid != null ? level.getEntity(data.lastHostileEntityUuid) : null;
                if (target == null || target.isRemoved()) {
                    // Fallback: find nearest detected auto-threat within 64 blocks!
                    AABB box = player.getBoundingBox().inflate(64.0D);
                    target = level.getEntitiesOfClass(LivingEntity.class, box,
                                    e -> ThreatIntelligence.isAutoThreat(e, player))
                            .stream()
                            .min(Comparator.comparingDouble(e -> e.distanceToSqr(player)))
                            .orElse(null);
                }
                if (target != null) {
                    SmartOrbitalLanceEngine.launchSmartLance(player, target, false);
                } else {
                    TelemetryBus.reportAction(player, TelemetryType.ORBITAL_LOCK, "64 格范围内未探测到敌对信号");
                }
            }
            default -> {}
        }
    }

    public static void clearAll() {
        ACTIVE_CHAINS.clear();
    }
}
