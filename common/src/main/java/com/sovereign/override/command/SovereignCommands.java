package com.sovereign.override.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.sovereign.override.combat.CombatActionEngine;
import com.sovereign.override.config.SovereignConfig;
import com.sovereign.override.core.SovereignFeature;
import com.sovereign.override.core.SovereignPermissions;
import com.sovereign.override.core.SovereignStateManager;
import com.sovereign.override.defense.EntityControlRegistry;
import com.sovereign.override.defense.RealitySnapshotManager;
import com.sovereign.override.defense.SovereignDamageEngine;
import com.sovereign.override.defense.TelemetryBus;
import com.sovereign.override.defense.TelemetryType;
import com.sovereign.override.network.S2CVfxPacket;
import com.sovereign.override.orbital.SmartOrbitalLanceEngine;
import com.sovereign.override.platform.Services;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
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
                                    active ? "伪装神权态已启动（对外保持生存模式）" : "已退出降临，恢复常态探索");
                            ctx.getSource().sendSuccess(() -> Component.literal("[主权覆写] 降临协议状态：" + (active ? "已开启" : "已关闭"))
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
                                    ? "[主权覆写] 已召唤恶霸测试靶怪（免疫原版伤害与 /kill，定时尝试直写血量秒杀、清背包与假封禁）。"
                                    : "[主权覆写] 生成已被概念封印拦截！请先执行 /sovereign quarantine clear 解除封印。")
                                    .withStyle(added ? ChatFormatting.RED : ChatFormatting.YELLOW), false);
                            return added ? 1 : 0;
                        }))
                .then(Commands.literal("strip")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            if (!SovereignPermissions.canUse(player, SovereignFeature.DEPRIVILEGE)) {
                                return 0;
                            }
                            Entity target = findLookedAtEntity(player, 64.0D);
                            if (target == null) {
                                ctx.getSource().sendFailure(Component.literal("[主权覆写] 准星未瞄准任何目标实体。"));
                                return 0;
                            }
                            EntityControlRegistry.stripPrivileges(target, player);
                            return 1;
                        }))
                .then(Commands.literal("strike")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            Entity target = findLookedAtEntity(player, 48.0D);
                            if (target == null) {
                                ctx.getSource().sendFailure(Component.literal("[主权覆写] 准星未瞄准任何目标实体。"));
                                return 0;
                            }
                            Vec3 kb = target.position().subtract(player.position()).normalize().scale(1.4).add(0, 0.4, 0);
                            SovereignDamageEngine.applySovereignDamage(player.serverLevel(), target, player, 35.0F, kb);
                            return 1;
                        }))
                .then(Commands.literal("execute")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            Entity target = findLookedAtEntity(player, 48.0D);
                            if (target == null) {
                                ctx.getSource().sendFailure(Component.literal("[主权覆写] 准星未瞄准任何目标实体。"));
                                return 0;
                            }
                            CombatActionEngine.performPointBlankExecution(player, target);
                            return 1;
                        }))
                .then(Commands.literal("orbital")
                        .executes(ctx -> runOrbital(ctx.getSource(), false))
                        .then(Commands.literal("wrath").executes(ctx -> runOrbital(ctx.getSource(), true))))
                .then(Commands.literal("rollback")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            if (!SovereignPermissions.canUse(player, SovereignFeature.REALITY_ROLLBACK)) {
                                return 0;
                            }
                            int restored = RealitySnapshotManager.rollbackLatest(player.serverLevel(), player);
                            ctx.getSource().sendSuccess(() -> Component.literal("[主权覆写] 现实快照回滚完成，已复原 " + restored + " 个方块。")
                                    .withStyle(ChatFormatting.AQUA), false);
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
                                ctx.getSource().sendSuccess(() -> Component.literal("[主权覆写] 已解除对 " + target.getName().getString() + " 的 AI 支配。"), false);
                                return 1;
                            }
                            return 0;
                        })))
                .then(Commands.literal("purge")
                        .executes(ctx -> runPurge(ctx.getSource(), 0))
                        .then(Commands.argument("quarantineSeconds", IntegerArgumentType.integer(0, 86400))
                                .executes(ctx -> runPurge(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "quarantineSeconds")))))
                .then(Commands.literal("quarantine")
                        .then(Commands.literal("list").executes(ctx -> {
                            Map<ResourceLocation, EntityControlRegistry.QuarantineEntry> map = EntityControlRegistry.getQuarantinedTypes();
                            if (map.isEmpty()) {
                                ctx.getSource().sendSuccess(() -> Component.literal("[主权覆写] 当前概念封印列表为空。").withStyle(ChatFormatting.GRAY), false);
                            } else {
                                map.forEach((id, entry) -> {
                                    long remainSec = Math.max(0L, (entry.expiresAtEpochMs - System.currentTimeMillis()) / 1000L);
                                    ctx.getSource().sendSuccess(() -> Component.literal(" - " + id + " | 剩余 " + remainSec + " 秒 | 已压制复活 x" + entry.suppressedCount.get())
                                            .withStyle(ChatFormatting.RED), false);
                                });
                            }
                            return 1;
                        }))
                        .then(Commands.literal("unseal")
                                .then(Commands.argument("species", ResourceLocationArgument.id())
                                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(EntityControlRegistry.getQuarantinedTypeIds(), builder))
                                        .executes(ctx -> {
                                            ResourceLocation id = ResourceLocationArgument.getId(ctx, "species");
                                            boolean removed = EntityControlRegistry.unsealEntityType(id);
                                            if (ctx.getSource().getEntity() instanceof ServerPlayer sp) {
                                                SovereignStateManager.syncToClient(sp);
                                            }
                                            if (removed) {
                                                ctx.getSource().sendSuccess(() -> Component.literal("[主权覆写] 已精准解封物种：" + id + "，该物种已恢复正常刷新。").withStyle(ChatFormatting.AQUA), false);
                                                return 1;
                                            }
                                            ctx.getSource().sendFailure(Component.literal("[主权覆写] 未在封印列表中找到物种：" + id));
                                            return 0;
                                        })))
                        .then(Commands.literal("clear").executes(ctx -> {
                            int cleared = EntityControlRegistry.clearQuarantine();
                            if (ctx.getSource().getEntity() instanceof ServerPlayer sp) {
                                SovereignStateManager.syncToClient(sp);
                            }
                            ctx.getSource().sendSuccess(() -> Component.literal("[主权覆写] 已解除全部 " + cleared + " 项概念封印，怪物恢复正常刷新。").withStyle(ChatFormatting.AQUA), false);
                            return 1;
                        })))
                .then(Commands.literal("theme")
                        .then(Commands.literal("cyan").executes(ctx -> setTheme(ctx.getSource(), "DUAL_CYAN_CRIMSON", "星穹青 + 手术刀红")))
                        .then(Commands.literal("gold").executes(ctx -> setTheme(ctx.getSource(), "DUAL_GOLD_CRIMSON", "神权流金 + 手术刀红")))
                        .then(Commands.literal("blackwall").executes(ctx -> setTheme(ctx.getSource(), "BLACKWALL_CRIMSON", "赛博黑墙猩红"))))
                .then(Commands.literal("testshatter")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            Services.PLATFORM.sendToPlayer(player, S2CVfxPacket.simple(
                                    S2CVfxPacket.VfxType.JUMPSCARE_SHATTER,
                                    player.getX(), player.getY(), player.getZ(), 0, 0, 0, 1.0F, 0
                            ));
                            return 1;
                        }))
                .then(Commands.literal("reload")
                        .executes(ctx -> {
                            SovereignConfig.loadAll();
                            ctx.getSource().sendSuccess(() -> Component.literal("[主权覆写] 已重载 config/sovereign_override/ 配置文件。").withStyle(ChatFormatting.AQUA), false);
                            return 1;
                        }))
                .then(Commands.literal("status")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            ctx.getSource().sendSuccess(() -> Component.literal(
                                    "[主权覆写] 加载器=" + Services.PLATFORM.getPlatformName()
                                            + " | 渲染环境=" + Services.PLATFORM.detectRenderEnvironmentSummary()
                                            + " | 降临态=" + (SovereignStateManager.isAscended(player) ? "已开启" : "待机")
                                            + " | 对外创造标识=" + (player.isCreative() ? "是" : "否(伪装生存)")
                                            + " | 累计拦截=" + TelemetryBus.getTotalIntercepts()
                                            + " | 地形快照=" + RealitySnapshotManager.pendingSnapshotCount(player.serverLevel().dimension())
                                            + " | 封印数=" + EntityControlRegistry.getQuarantinedTypes().size()
                            ).withStyle(ChatFormatting.AQUA), false);
                            return 1;
                        }))
        );
    }

    private static int runOrbital(CommandSourceStack source, boolean wrath) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        Entity target = findLookedAtEntity(player, 96.0D);
        if (target == null) {
            source.sendFailure(Component.literal("[主权覆写] 96 格内未瞄准任何目标实体。"));
            return 0;
        }
        SmartOrbitalLanceEngine.launchSmartLance(player, target, wrath);
        return 1;
    }

    private static int setTheme(CommandSourceStack source, String preset, String labelZh) {
        SovereignConfig.client().themePreset = preset;
        SovereignConfig.saveClientTheme();
        source.sendSuccess(() -> Component.literal("[主权覆写] 视觉主题已切换为：" + labelZh).withStyle(ChatFormatting.AQUA), false);
        return 1;
    }

    private static int runHijack(CommandSourceStack source, EntityControlRegistry.HijackMode mode) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        if (!SovereignPermissions.canUse(player, SovereignFeature.AI_HIJACK)) {
            return 0;
        }
        Entity target = findLookedAtEntity(player, 64.0D);
        if (target == null) {
            source.sendFailure(Component.literal("[主权覆写] 准星未瞄准任何目标实体。"));
            return 0;
        }
        EntityControlRegistry.hijackEntity(target, mode, player, 240);
        return 1;
    }

    private static int runPurge(CommandSourceStack source, int quarantineSeconds) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        if (!SovereignPermissions.canUse(player, SovereignFeature.EXECUTION)) {
            return 0;
        }
        Entity target = findLookedAtEntity(player, 64.0D);
        if (target == null) {
            source.sendFailure(Component.literal("[主权覆写] 准星未瞄准任何目标实体。"));
            return 0;
        }
        EntityControlRegistry.hardPurge(player.serverLevel(), target, player, quarantineSeconds);
        SovereignStateManager.syncToClient(player);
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
