package com.sovereign.override.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.sovereign.override.config.SovereignConfig;
import com.sovereign.override.core.SovereignFeature;
import com.sovereign.override.core.SovereignPermissions;
import com.sovereign.override.core.SovereignStateManager;
import com.sovereign.override.defense.EntityControlRegistry;
import com.sovereign.override.defense.SovereignDamageEngine;
import com.sovereign.override.defense.TelemetryBus;
import com.sovereign.override.defense.TelemetryType;
import com.sovereign.override.defense.ThreatIntelligence;
import com.sovereign.override.platform.Services;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.Map;

public final class SovereignCommands {
    private SovereignCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("sovereign")
                .requires(src -> !(src.getEntity() instanceof ServerPlayer sp) || SovereignPermissions.isAuthorizedPlayer(sp))
                .then(Commands.literal("ascend")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            if (!SovereignPermissions.canUse(player, SovereignFeature.ASCEND)) {
                                ctx.getSource().sendFailure(Component.translatable("message.sovereign_override.denied"));
                                return 0;
                            }
                            boolean active = SovereignStateManager.toggleAscend(player);
                            TelemetryBus.reportAction(player,
                                    active ? TelemetryType.ASCEND_ACTIVATED : TelemetryType.ASCEND_DISENGAGED,
                                    active ? "STEALTH SOVEREIGNTY ENGAGED" : "RETURNED TO DORMANT MODE");
                            ctx.getSource().sendSuccess(() -> Component.literal("[SOVEREIGN] Ascended = " + active)
                                    .withStyle(active ? ChatFormatting.AQUA : ChatFormatting.GRAY), false);
                            return 1;
                        }))
                .then(Commands.literal("dummy")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            ServerLevel level = player.serverLevel();
                            EntityType<?> type = Services.PLATFORM.getTestHorrorDummyType();
                            Entity dummy = type.create(level);
                            if (dummy == null) {
                                return 0;
                            }
                            Vec3 pos = player.position().add(player.getLookAngle().scale(4.0));
                            dummy.moveTo(pos.x, player.getY(), pos.z, player.getYRot() + 180.0F, 0.0F);
                            boolean added = level.addFreshEntity(dummy);
                            ctx.getSource().sendSuccess(() -> Component.literal(added
                                    ? "[SOVEREIGN] Spawned TestHorrorDummy (immune to vanilla hurt & /kill, attempts setHealth(0) & fake-ban)."
                                    : "[SOVEREIGN] Spawn suppressed by active Quarantine! Run /sovereign quarantine clear first.")
                                    .withStyle(added ? ChatFormatting.RED : ChatFormatting.YELLOW), false);
                            return added ? 1 : 0;
                        }))
                .then(Commands.literal("strip")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            if (!SovereignPermissions.canUse(player, SovereignFeature.DEPRIVILEGE)) {
                                return 0;
                            }
                            Entity target = findLookedAtEntity(player, 48.0D);
                            if (target == null) {
                                ctx.getSource().sendFailure(Component.literal("[SOVEREIGN] No entity in crosshair."));
                                return 0;
                            }
                            EntityControlRegistry.stripPrivileges(target, player);
                            ctx.getSource().sendSuccess(() -> Component.literal("[SOVEREIGN] Stripped privileges from " + target.getName().getString())
                                    .withStyle(ChatFormatting.AQUA), false);
                            return 1;
                        }))
                .then(Commands.literal("strike")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            Entity target = findLookedAtEntity(player, 48.0D);
                            if (target == null) {
                                ctx.getSource().sendFailure(Component.literal("[SOVEREIGN] No entity in crosshair."));
                                return 0;
                            }
                            Vec3 kb = target.position().subtract(player.position()).normalize().scale(1.2).add(0, 0.4, 0);
                            SovereignDamageEngine.applySovereignDamage(player.serverLevel(), target, player, 35.0F, kb);
                            return 1;
                        }))
                .then(Commands.literal("hijack")
                        .then(Commands.literal("freeze").executes(ctx -> runHijack(ctx.getSource(), EntityControlRegistry.HijackMode.FREEZE)))
                        .then(Commands.literal("flee").executes(ctx -> runHijack(ctx.getSource(), EntityControlRegistry.HijackMode.PANIC_FLEE)))
                        .then(Commands.literal("infight").executes(ctx -> runHijack(ctx.getSource(), EntityControlRegistry.HijackMode.INFIGHT)))
                        .then(Commands.literal("suspend").executes(ctx -> runHijack(ctx.getSource(), EntityControlRegistry.HijackMode.GRAVITY_SUSPEND)))
                        .then(Commands.literal("release").executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            Entity target = findLookedAtEntity(player, 48.0D);
                            if (target != null) {
                                EntityControlRegistry.releaseHijack(target.getUUID());
                                ctx.getSource().sendSuccess(() -> Component.literal("[SOVEREIGN] Released hijack on " + target.getName().getString()), false);
                                return 1;
                            }
                            return 0;
                        })))
                .then(Commands.literal("purge")
                        .executes(ctx -> runPurge(ctx.getSource(), EntityControlRegistry.defaultQuarantineSeconds()))
                        .then(Commands.argument("quarantineSeconds", IntegerArgumentType.integer(0, 86400))
                                .executes(ctx -> runPurge(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "quarantineSeconds")))))
                .then(Commands.literal("quarantine")
                        .then(Commands.literal("list").executes(ctx -> {
                            Map<ResourceLocation, EntityControlRegistry.QuarantineEntry> map = EntityControlRegistry.getQuarantinedTypes();
                            if (map.isEmpty()) {
                                ctx.getSource().sendSuccess(() -> Component.literal("[SOVEREIGN] Quarantine list is empty.").withStyle(ChatFormatting.GRAY), false);
                            } else {
                                map.forEach((id, entry) -> {
                                    long remainSec = Math.max(0L, (entry.expiresAtEpochMs - System.currentTimeMillis()) / 1000L);
                                    ctx.getSource().sendSuccess(() -> Component.literal(" - " + id + " | " + remainSec + "s left | suppressed x" + entry.suppressedCount.get())
                                            .withStyle(ChatFormatting.RED), false);
                                });
                            }
                            return 1;
                        }))
                        .then(Commands.literal("clear").executes(ctx -> {
                            EntityControlRegistry.clearQuarantine();
                            ctx.getSource().sendSuccess(() -> Component.literal("[SOVEREIGN] Cleared all Quarantine entries.").withStyle(ChatFormatting.AQUA), false);
                            return 1;
                        })))
                .then(Commands.literal("reload")
                        .executes(ctx -> {
                            SovereignConfig.loadAll();
                            ctx.getSource().sendSuccess(() -> Component.literal("[SOVEREIGN] Reloaded config/sovereign_override/.").withStyle(ChatFormatting.AQUA), false);
                            return 1;
                        }))
                .then(Commands.literal("status")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            ctx.getSource().sendSuccess(() -> Component.literal(
                                    "[SOVEREIGN] Platform=" + Services.PLATFORM.getPlatformName()
                                            + " | RenderEnv=" + Services.PLATFORM.detectRenderEnvironmentSummary()
                                            + " | Ascended=" + SovereignStateManager.isAscended(player)
                                            + " | StealthCreative=" + player.isCreative()
                                            + " | TotalIntercepts=" + TelemetryBus.getTotalIntercepts()
                                            + " | LearnedHostileMods=" + ThreatIntelligence.getLearnedHostileNamespaces().size()
                                            + " | Quarantined=" + EntityControlRegistry.getQuarantinedTypes().size()
                            ).withStyle(ChatFormatting.AQUA), false);
                            return 1;
                        }))
        );
    }

    private static int runHijack(CommandSourceStack source, EntityControlRegistry.HijackMode mode) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        if (!SovereignPermissions.canUse(player, SovereignFeature.AI_HIJACK)) {
            return 0;
        }
        Entity target = findLookedAtEntity(player, 48.0D);
        if (target == null) {
            source.sendFailure(Component.literal("[SOVEREIGN] No entity in crosshair."));
            return 0;
        }
        EntityControlRegistry.hijackEntity(target, mode, player, 240);
        source.sendSuccess(() -> Component.literal("[SOVEREIGN] Hijacked " + target.getName().getString() + " -> " + mode.name())
                .withStyle(ChatFormatting.AQUA), false);
        return 1;
    }

    private static int runPurge(CommandSourceStack source, int quarantineSeconds) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        if (!SovereignPermissions.canUse(player, SovereignFeature.EXECUTION)) {
            return 0;
        }
        Entity target = findLookedAtEntity(player, 48.0D);
        if (target == null) {
            source.sendFailure(Component.literal("[SOVEREIGN] No entity in crosshair."));
            return 0;
        }
        EntityControlRegistry.hardPurge(player.serverLevel(), target, player, quarantineSeconds);
        return 1;
    }

    @Nullable
    public static Entity findLookedAtEntity(ServerPlayer player, double maxRange) {
        Vec3 eye = player.getEyePosition(1.0F);
        Vec3 look = player.getLookAngle();
        Vec3 end = eye.add(look.scale(maxRange));
        AABB searchBox = player.getBoundingBox().expandTowards(look.scale(maxRange)).inflate(1.5D);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(
                player.level(), player, eye, end, searchBox,
                e -> !e.isSpectator() && e.isAlive() && e != player
        );
        return hit != null ? hit.getEntity() : null;
    }
}
