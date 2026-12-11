package com.sovereign.override.client;

import com.sovereign.override.network.C2SActionPacket;
import com.sovereign.override.platform.Services;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

public final class SovereignKeyActions {
    private SovereignKeyActions() {}

    public static void triggerToggleAscend() {
        Services.PLATFORM.sendToServer(new C2SActionPacket(C2SActionPacket.Action.TOGGLE_ASCEND, -1, 0));
    }

    public static void triggerStripCrosshairTarget() {
        Entity target = findClientCrosshairEntity(48.0D);
        if (target != null) {
            Services.PLATFORM.sendToServer(new C2SActionPacket(C2SActionPacket.Action.STRIP_TARGET, target.getId(), 0));
        }
    }

    public static void triggerPurgeCrosshairTarget() {
        Entity target = findClientCrosshairEntity(48.0D);
        if (target != null) {
            Services.PLATFORM.sendToServer(new C2SActionPacket(C2SActionPacket.Action.HARD_PURGE_TARGET, target.getId(), -1));
        }
    }

    public static void triggerStrikeCrosshairTarget() {
        if (!SovereignClientState.isAscended()) {
            return;
        }
        Entity target = findClientCrosshairEntity(10.0D);
        if (target != null) {
            Services.PLATFORM.sendToServer(new C2SActionPacket(C2SActionPacket.Action.SOVEREIGN_STRIKE, target.getId(), 0));
        }
    }

    @Nullable
    public static Entity findClientCrosshairEntity(double maxRange) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            return null;
        }
        Vec3 eye = mc.player.getEyePosition(1.0F);
        Vec3 look = mc.player.getLookAngle();
        Vec3 end = eye.add(look.scale(maxRange));
        AABB box = mc.player.getBoundingBox().expandTowards(look.scale(maxRange)).inflate(1.5D);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(
                mc.level, mc.player, eye, end, box,
                e -> !e.isSpectator() && e.isAlive() && e != mc.player
        );
        return hit != null ? hit.getEntity() : null;
    }
}
