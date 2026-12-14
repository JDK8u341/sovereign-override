package com.sovereign.override.network;

import com.sovereign.override.SovereignConstants;
import com.sovereign.override.core.SovereignFeature;
import com.sovereign.override.core.SovereignPermissions;
import com.sovereign.override.core.SovereignStateManager;
import com.sovereign.override.defense.EntityControlRegistry;
import com.sovereign.override.defense.SovereignDamageEngine;
import com.sovereign.override.defense.TelemetryBus;
import com.sovereign.override.defense.TelemetryType;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public record C2SActionPacket(Action action, int targetEntityId, int extraArg) implements SovereignPacket {
    public static final ResourceLocation ID = SovereignConstants.id("c2s_action");

    public enum Action {
        TOGGLE_ASCEND,
        STRIP_TARGET,
        HIJACK_FREEZE,
        HIJACK_FLEE,
        HIJACK_INFIGHT,
        HARD_PURGE_TARGET,
        SOVEREIGN_STRIKE
    }

    @Override
    public ResourceLocation id() {
        return ID;
    }

    @Override
    public void encode(FriendlyByteBuf buf) {
        buf.writeEnum(action);
        buf.writeVarInt(targetEntityId);
        buf.writeVarInt(extraArg);
    }

    public static C2SActionPacket decode(FriendlyByteBuf buf) {
        return new C2SActionPacket(buf.readEnum(Action.class), buf.readVarInt(), buf.readVarInt());
    }

    public void handleServer(ServerPlayer player) {
        if (player == null) {
            return;
        }
        ServerLevel level = player.serverLevel();
        switch (action) {
            case TOGGLE_ASCEND -> {
                if (!SovereignPermissions.canUse(player, SovereignFeature.ASCEND)) {
                    return;
                }
                boolean nowActive = SovereignStateManager.toggleAscend(player);
                TelemetryBus.reportAction(player,
                        nowActive ? TelemetryType.ASCEND_ACTIVATED : TelemetryType.ASCEND_DISENGAGED,
                        nowActive ? "伪装神权态已启动（对外保持生存模式）" : "已退出降临，恢复常态探索");
            }
            case STRIP_TARGET -> {
                if (!SovereignPermissions.canUse(player, SovereignFeature.DEPRIVILEGE)) {
                    return;
                }
                Entity target = level.getEntity(targetEntityId);
                if (target != null) {
                    EntityControlRegistry.stripPrivileges(target, player);
                }
            }
            case HIJACK_FREEZE -> handleHijack(player, level, EntityControlRegistry.HijackMode.FREEZE);
            case HIJACK_FLEE -> handleHijack(player, level, EntityControlRegistry.HijackMode.PANIC_FLEE);
            case HIJACK_INFIGHT -> handleHijack(player, level, EntityControlRegistry.HijackMode.INFIGHT);
            case HARD_PURGE_TARGET -> {
                if (!SovereignPermissions.canUse(player, SovereignFeature.EXECUTION)) {
                    return;
                }
                Entity target = level.getEntity(targetEntityId);
                if (target != null) {
                    // Quick V-key purge erases THIS target cleanly without banning species unless extraArg > 0
                    int quarantine = Math.max(0, extraArg);
                    EntityControlRegistry.hardPurge(level, target, player, quarantine);
                    if (quarantine > 0) {
                        SovereignStateManager.syncToClient(player);
                    }
                }
            }
            case SOVEREIGN_STRIKE -> {
                if (!SovereignStateManager.isAscended(player) || !SovereignPermissions.canUse(player, SovereignFeature.DEPRIVILEGE)) {
                    return;
                }
                Entity target = level.getEntity(targetEntityId);
                if (target != null && target.distanceToSqr(player) <= 144.0) {
                    Vec3 kb = target.position().subtract(player.position()).normalize().scale(1.1).add(0, 0.35, 0);
                    SovereignDamageEngine.applySovereignDamage(level, target, player, 18.0F, kb);
                }
            }
        }
    }

    private void handleHijack(ServerPlayer player, ServerLevel level, EntityControlRegistry.HijackMode mode) {
        if (!SovereignPermissions.canUse(player, SovereignFeature.AI_HIJACK)) {
            return;
        }
        Entity target = level.getEntity(targetEntityId);
        if (target != null) {
            int duration = extraArg > 0 ? extraArg : 200;
            EntityControlRegistry.hijackEntity(target, mode, player, duration);
        }
    }
}
