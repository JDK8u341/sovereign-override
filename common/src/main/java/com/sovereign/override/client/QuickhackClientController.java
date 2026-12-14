package com.sovereign.override.client;

import com.sovereign.override.client.audio.SovereignAudioEngine;
import com.sovereign.override.core.QuickhackProtocol;
import com.sovereign.override.defense.ThreatIntelligence;
import com.sovereign.override.network.C2SQuickhackPacket;
import com.sovereign.override.platform.Services;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Client-side Diegetic Spatial Quickhack Session Controller.
 * Hold LEFT ALT -> enters 0.05x Bullet-Time, locks onto crosshair entity (magnetic 64m scan)
 * or sky/world context, scroll to select protocols, Left-Click to queue up to 4 combo steps,
 * Right-Click to pop last step, release LEFT ALT to detonate sequentially!
 */
public final class QuickhackClientController {
    public static final int MAX_COMBO_QUEUE = 4;

    private static boolean active = false;
    private static int lockedEntityId = -1;
    private static int selectedIndex = 0;
    private static boolean unsealSubmenuOpen = false;
    private static int submenuSelectedIndex = 0;
    private static final List<QuickhackProtocol> QUEUED_COMBO = new ArrayList<>();

    private QuickhackClientController() {}

    public static boolean isActive() {
        return active;
    }

    public static int getLockedEntityId() {
        return lockedEntityId;
    }

    public static int getSelectedIndex() {
        return selectedIndex;
    }

    public static boolean isUnsealSubmenuOpen() {
        return unsealSubmenuOpen && lockedEntityId < 0;
    }

    public static int getSubmenuSelectedIndex() {
        return submenuSelectedIndex;
    }

    public static List<QuickhackProtocol> getQueuedCombo() {
        return Collections.unmodifiableList(QUEUED_COMBO);
    }

    public static int getCurrentOptionCount() {
        if (lockedEntityId >= 0) {
            return QuickhackProtocol.entityProtocols().length;
        }
        if (unsealSubmenuOpen) {
            // Row 0 = Unseal All, Rows 1..N = individual sealed species
            return 1 + SovereignClientState.getQuarantinedTypes().size();
        }
        return QuickhackProtocol.worldDirectives().length;
    }

    public static void updateHoldState(boolean isKeyDown) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.screen != null) {
            if (active) {
                cancelSession();
            }
            return;
        }

        if (isKeyDown && !active) {
            beginSession(mc);
        } else if (isKeyDown) {
            refreshTargetLock(mc);
        } else if (active) {
            commitAndReleaseSession();
        }
    }

    private static void beginSession(Minecraft mc) {
        active = true;
        unsealSubmenuOpen = false;
        submenuSelectedIndex = 0;
        QUEUED_COMBO.clear();
        selectedIndex = 0;
        lockedEntityId = -1;
        refreshTargetLock(mc);
        Services.PLATFORM.sendToServer(new C2SQuickhackPacket(C2SQuickhackPacket.Mode.BEGIN_HOLD, lockedEntityId, List.of()));
        SovereignAudioEngine.play(SovereignAudioEngine.Sfx.BULLET_TIME_ENTER);
    }

    private static void refreshTargetLock(Minecraft mc) {
        if (unsealSubmenuOpen) {
            if (SovereignClientState.getQuarantinedTypes().isEmpty()) {
                unsealSubmenuOpen = false;
                submenuSelectedIndex = 0;
            }
            return;
        }
        // Keep current entity lock once player has queued protocols for it so combo building never slips!
        if (!QUEUED_COMBO.isEmpty() && lockedEntityId >= 0) {
            Entity existing = mc.level.getEntity(lockedEntityId);
            if (existing != null && !existing.isRemoved()) {
                return;
            }
        }
        Entity candidate = findMagneticTarget(mc, 64.0D);
        int nextId = candidate != null ? candidate.getId() : -1;
        if (nextId != lockedEntityId) {
            lockedEntityId = nextId;
            selectedIndex = 0;
            QUEUED_COMBO.clear();
        }
    }

    private static void commitAndReleaseSession() {
        active = false;
        SovereignAudioEngine.play(SovereignAudioEngine.Sfx.BULLET_TIME_EXIT);

        if (lockedEntityId >= 0) {
            List<QuickhackProtocol> toRun = new ArrayList<>(QUEUED_COMBO);
            // If player tapped/held and released without clicking queue, do NOT fire blindly unless they queued or selected?
            // Actually, if queue is empty, cleanly close without misfire; if queue has items, detonate chain!
            if (!toRun.isEmpty()) {
                Services.PLATFORM.sendToServer(new C2SQuickhackPacket(
                        C2SQuickhackPacket.Mode.EXECUTE_CHAIN, lockedEntityId, toRun));
                SovereignAudioEngine.play(SovereignAudioEngine.Sfx.QUICKHACK_UPLOAD);
            } else {
                Services.PLATFORM.sendToServer(new C2SQuickhackPacket(
                        C2SQuickhackPacket.Mode.END_HOLD, -1, List.of()));
            }
        } else {
            Services.PLATFORM.sendToServer(new C2SQuickhackPacket(
                    C2SQuickhackPacket.Mode.END_HOLD, -1, List.of()));
        }

        QUEUED_COMBO.clear();
        lockedEntityId = -1;
        selectedIndex = 0;
        unsealSubmenuOpen = false;
        submenuSelectedIndex = 0;
    }

    public static void cancelSession() {
        if (!active) {
            return;
        }
        active = false;
        unsealSubmenuOpen = false;
        submenuSelectedIndex = 0;
        QUEUED_COMBO.clear();
        lockedEntityId = -1;
        selectedIndex = 0;
        Services.PLATFORM.sendToServer(new C2SQuickhackPacket(C2SQuickhackPacket.Mode.END_HOLD, -1, List.of()));
    }

    public static boolean handleMouseScroll(double scrollDelta) {
        if (!active) {
            return false;
        }
        int total = getCurrentOptionCount();
        if (total == 0) {
            return true;
        }
        int dir = scrollDelta > 0 ? -1 : 1;
        if (isUnsealSubmenuOpen()) {
            submenuSelectedIndex = Math.floorMod(submenuSelectedIndex + dir, total);
        } else {
            selectedIndex = Math.floorMod(selectedIndex + dir, total);
        }
        SovereignAudioEngine.play(SovereignAudioEngine.Sfx.QUICKHACK_SELECT);
        return true;
    }

    public static boolean handleMouseClick(int button, int action) {
        if (!active) {
            return false;
        }
        // Only respond on press (action == 1)
        if (action != 1) {
            return true;
        }

        // Handle Level-2 Granular Unseal Submenu!
        if (isUnsealSubmenuOpen()) {
            if (button == 1) { // Right-Click: collapse submenu back to Level-1!
                unsealSubmenuOpen = false;
                submenuSelectedIndex = 0;
                SovereignAudioEngine.play(SovereignAudioEngine.Sfx.QUICKHACK_SELECT);
                return true;
            }
            if (button == 0) { // Left-Click: unseal all (row 0) or specific species (row 1..N)
                List<String> sealed = SovereignClientState.getQuarantinedTypes();
                if (submenuSelectedIndex == 0) {
                    Services.PLATFORM.sendToServer(new C2SQuickhackPacket(
                            C2SQuickhackPacket.Mode.WORLD_DIRECTIVE, -1, List.of(QuickhackProtocol.CLEAR_QUARANTINE)));
                    unsealSubmenuOpen = false;
                    active = false;
                } else {
                    int idx = submenuSelectedIndex - 1;
                    if (idx >= 0 && idx < sealed.size()) {
                        Services.PLATFORM.sendToServer(new C2SQuickhackPacket(
                                C2SQuickhackPacket.Mode.UNSEAL_SPECIES, -1, List.of(), sealed.get(idx)));
                        // Keep submenu open if more species remain so you can pick multiple cleanly!
                        if (sealed.size() <= 1) {
                            unsealSubmenuOpen = false;
                            active = false;
                        } else {
                            submenuSelectedIndex = Math.min(submenuSelectedIndex, sealed.size() - 1);
                        }
                    }
                }
                SovereignAudioEngine.play(SovereignAudioEngine.Sfx.QUICKHACK_UPLOAD);
                return true;
            }
            return true;
        }

        int total = getCurrentOptionCount();
        if (selectedIndex < 0 || selectedIndex >= total) {
            return true;
        }

        if (button == 0) { // Left Click: Queue protocol (entity) OR open submenu / execute world directive!
            if (lockedEntityId >= 0) {
                QuickhackProtocol chosen = QuickhackProtocol.entityProtocols()[selectedIndex];
                if (QUEUED_COMBO.size() < MAX_COMBO_QUEUE) {
                    QUEUED_COMBO.add(chosen);
                    SovereignAudioEngine.play(SovereignAudioEngine.Sfx.QUICKHACK_UPLOAD);
                }
            } else {
                QuickhackProtocol chosen = QuickhackProtocol.worldDirectives()[selectedIndex];
                if (chosen == QuickhackProtocol.CLEAR_QUARANTINE) {
                    if (!SovereignClientState.getQuarantinedTypes().isEmpty()) {
                        unsealSubmenuOpen = true;
                        submenuSelectedIndex = 0;
                        SovereignAudioEngine.play(SovereignAudioEngine.Sfx.QUICKHACK_SELECT);
                    } else {
                        SovereignAudioEngine.play(SovereignAudioEngine.Sfx.QUICKHACK_SELECT);
                    }
                    return true;
                }
                Services.PLATFORM.sendToServer(new C2SQuickhackPacket(
                        C2SQuickhackPacket.Mode.WORLD_DIRECTIVE, -1, List.of(chosen)));
                SovereignAudioEngine.play(SovereignAudioEngine.Sfx.QUICKHACK_UPLOAD);
                active = false;
                QUEUED_COMBO.clear();
                selectedIndex = 0;
            }
            return true;
        } else if (button == 1) { // Right Click: Pop last queued combo step
            if (!QUEUED_COMBO.isEmpty()) {
                QUEUED_COMBO.remove(QUEUED_COMBO.size() - 1);
                SovereignAudioEngine.play(SovereignAudioEngine.Sfx.QUICKHACK_SELECT);
            }
            return true;
        }
        return false;
    }

    @Nullable
    public static Entity findMagneticTarget(Minecraft mc, double maxRange) {
        if (mc.player == null || mc.level == null) {
            return null;
        }
        // Direct crosshair hit first
        Entity direct = SovereignKeyActions.findClientCrosshairEntity(maxRange);
        if (direct != null) {
            return direct;
        }
        // Soft cone magnetic snap (within 7 degrees of crosshair) for effortless horror targeting in darkness!
        Vec3 eye = mc.player.getEyePosition(1.0F);
        Vec3 look = mc.player.getLookAngle().normalize();
        AABB search = mc.player.getBoundingBox().inflate(maxRange);

        Entity best = null;
        double bestScore = 0.992; // cos(~7.2 deg)
        for (Entity e : mc.level.getEntities(mc.player, search, ent -> ent instanceof LivingEntity && ent.isAlive() && !ent.isSpectator())) {
            Vec3 toEntity = e.getBoundingBox().getCenter().subtract(eye);
            double dist = toEntity.length();
            if (dist > maxRange || dist < 0.5) {
                continue;
            }
            double dot = look.dot(toEntity.scale(1.0 / dist));
            // Slightly prioritize known horror threats inside the cone
            double bonus = ThreatIntelligence.isAutoThreat(e, mc.player) ? 0.004 : 0.0;
            if (dot + bonus > bestScore) {
                bestScore = dot + bonus;
                best = e;
            }
        }
        return best;
    }
}
