package com.sovereign.override.client;

import com.sovereign.override.defense.ThreatIntelligence;
import com.sovereign.override.network.C2SActionPacket;
import com.sovereign.override.network.C2SCombatPacket;
import com.sovereign.override.platform.Services;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

public final class SovereignKeyActions {
    private static int clientComboStep = 0;
    private static long lastSlashMs = 0L;

    private SovereignKeyActions() {}

    public static void triggerAscendOrRevokeLastStand() {
        if (SovereignClientState.isLastStandActive()) {
            Services.PLATFORM.sendToServer(new C2SCombatPacket(C2SCombatPacket.Action.LAST_STAND_REVOKE, -1, 0));
            return;
        }
        Services.PLATFORM.sendToServer(new C2SActionPacket(C2SActionPacket.Action.TOGGLE_ASCEND, -1, 0));
    }

    public static void triggerShadowStepBlink() {
        Entity locked = QuickhackClientController.findMagneticTarget(Minecraft.getInstance(), 32.0D);
        int id = locked != null ? locked.getId() : -1;
        Services.PLATFORM.sendToServer(new C2SCombatPacket(C2SCombatPacket.Action.SHADOW_STEP_BLINK, id, 0));
    }

    public static void triggerParryOrExecution() {
        Entity target = findClientCrosshairEntity(24.0D);
        int id = target != null ? target.getId() : -1;
        Services.PLATFORM.sendToServer(new C2SCombatPacket(C2SCombatPacket.Action.PARRY_OR_EXECUTE, id, 0));
    }

    /**
     * Unleashes a crisp 3-hit geometric Vector Slash when Ascended and attacking a mob or swinging in open air
     * (never steals left-click while mining a block!).
     */
    public static boolean tryTriggerVectorSlash() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || !SovereignClientState.isAscended()) {
            return false;
        }
        // Respect mining blocks when close and pointing directly at a block (unless a threat is right in front of us!)
        Entity crosshairMob = findClientCrosshairEntity(7.5D);
        if (crosshairMob == null && mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.BLOCK) {
            return false;
        }
        long now = System.currentTimeMillis();
        if (now - lastSlashMs < 180L) {
            return crosshairMob != null;
        }
        if (now - lastSlashMs > 1100L) {
            clientComboStep = 0;
        } else {
            clientComboStep = (clientComboStep + 1) % 3;
        }
        lastSlashMs = now;

        // Only consume left-click if targeting a living entity or if a hostile threat is within melee cleave range
        boolean threatNearby = crosshairMob != null || hasNearbyThreatInCone(mc, 7.5D);
        if (!threatNearby) {
            return false;
        }
        int targetId = crosshairMob != null ? crosshairMob.getId() : -1;
        Services.PLATFORM.sendToServer(new C2SCombatPacket(C2SCombatPacket.Action.VECTOR_SLASH, targetId, clientComboStep));
        mc.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        return true;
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

    private static boolean hasNearbyThreatInCone(Minecraft mc, double range) {
        Vec3 eye = mc.player.getEyePosition(1.0F);
        Vec3 look = mc.player.getLookAngle().normalize();
        AABB box = mc.player.getBoundingBox().expandTowards(look.scale(range)).inflate(2.5D);
        for (Entity e : mc.level.getEntities(mc.player, box, ent -> ent instanceof LivingEntity && ent.isAlive() && ThreatIntelligence.isAutoThreat(ent, mc.player))) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            if (to.length() <= range && look.dot(to.normalize()) > 0.35) {
                return true;
            }
        }
        return false;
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
