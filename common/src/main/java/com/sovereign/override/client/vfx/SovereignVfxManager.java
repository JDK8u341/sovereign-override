package com.sovereign.override.client.vfx;

import com.sovereign.override.client.audio.SovereignAudioEngine;
import com.sovereign.override.network.S2COrbitalBeamPacket;
import com.sovereign.override.network.S2CVfxPacket;
import com.sovereign.override.orbital.SmartOrbitalLanceEngine;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Central client-side lifecycle manager for all 3D world spectacles, Smart Orbital Beam animations,
 * Jumpscare/Death-Screen shatter overlays, and crisp Hitstop micro-freezes.
 */
public final class SovereignVfxManager {
    private static final List<ScanWave> SCAN_WAVES = new CopyOnWriteArrayList<>();
    private static final List<SlashArc> SLASH_ARCS = new CopyOnWriteArrayList<>();
    private static final List<BlinkTrail> BLINK_TRAILS = new CopyOnWriteArrayList<>();
    private static final List<ShockwaveRing> SHOCKWAVES = new CopyOnWriteArrayList<>();
    private static final List<ExecutionCollapse> EXECUTIONS = new CopyOnWriteArrayList<>();
    private static final List<OrbitalBeamVisual> ORBITAL_BEAMS = new CopyOnWriteArrayList<>();
    private static final List<ShatterEffect> SHATTER_EFFECTS = new CopyOnWriteArrayList<>();

    private static volatile long hitstopUntilMs = 0L;
    private static volatile long cameraZoomUntilMs = 0L;
    private static volatile float cameraZoomStrength = 0.0F;

    private SovereignVfxManager() {}

    public record ScanWave(Vec3 center, float maxRadius, long startMs, long durationMs, boolean isRollback) {}
    public record SlashArc(Vec3 origin, Vec3 lookDir, float scale, int comboStep, long startMs, long durationMs) {}
    public record BlinkTrail(Vec3 start, Vec3 end, boolean crimson, long startMs, long durationMs) {}
    public record ShockwaveRing(Vec3 center, float maxRadius, boolean crimson, long startMs, long durationMs) {}
    public record ExecutionCollapse(Vec3 center, float width, float height, long startMs, long durationMs) {}
    public record ShatterEffect(String stampText, boolean crimson, long startMs, long durationMs) {}

    public static final class OrbitalBeamVisual {
        public final int beamId;
        public final boolean wrathMode;
        public final float speedBlocksPerSec;
        public final List<Vec3> spine;
        public final double totalSpineLen;
        public final List<Vec3> splitTargets;
        public final long startMs;
        public final long descentMs;
        public final long prismBloomMs = 260L;
        public final long splitFlashMs = 750L;
        public boolean impactSoundPlayed = false;

        public OrbitalBeamVisual(S2COrbitalBeamPacket pkt) {
            this.beamId = pkt.beamId();
            this.wrathMode = pkt.wrathMode();
            this.speedBlocksPerSec = Math.max(8.0F, pkt.speedBlocksPerTick() * 20.0F);
            this.spine = pkt.spineWaypoints();
            this.totalSpineLen = SmartOrbitalLanceEngine.computePolylineLength(this.spine);
            this.splitTargets = pkt.terminalSplitTargets();
            this.startMs = System.currentTimeMillis();
            this.descentMs = Math.max(250L, (long) ((this.totalSpineLen / this.speedBlocksPerSec) * 1000.0));
        }

        public long totalDurationMs() {
            return descentMs + prismBloomMs + splitFlashMs;
        }
    }

    public static void handleVfxPacket(S2CVfxPacket pkt) {
        long now = System.currentTimeMillis();
        Vec3 pos = new Vec3(pkt.x(), pkt.y(), pkt.z());
        Vec3 vec = new Vec3(pkt.dx(), pkt.dy(), pkt.dz());

        switch (pkt.type()) {
            case REALITY_SCAN_WAVE -> SCAN_WAVES.add(new ScanWave(pos, pkt.scale(), now, 900L, false));
            case ROLLBACK_WAVE -> {
                SCAN_WAVES.add(new ScanWave(pos, pkt.scale(), now, 850L, true));
                SovereignAudioEngine.play(SovereignAudioEngine.Sfx.BULLET_TIME_EXIT);
            }
            case VECTOR_SLASH_ARC -> {
                SLASH_ARCS.add(new SlashArc(pos, vec, pkt.scale(), pkt.extraInt(), now, 260L));
                triggerHitstop(pkt.extraInt() == 2 ? 75L : 40L);
                SovereignAudioEngine.play(SovereignAudioEngine.Sfx.VECTOR_SLASH);
            }
            case BLINK_TRAIL -> {
                BLINK_TRAILS.add(new BlinkTrail(pos, vec, pkt.extraInt() > 0, now, 380L));
                SovereignAudioEngine.play(SovereignAudioEngine.Sfx.BLINK_DASH);
            }
            case PARRY_SHOCKWAVE -> {
                SHOCKWAVES.add(new ShockwaveRing(pos, pkt.scale(), false, now, 420L));
                triggerHitstop(120L);
                triggerCameraPunch(0.18F, 260L);
                SovereignAudioEngine.play(SovereignAudioEngine.Sfx.PARRY_CLANG);
            }
            case PRIVILEGE_SHATTER -> {
                SHOCKWAVES.add(new ShockwaveRing(pos, pkt.scale(), true, now, 360L));
                SovereignAudioEngine.play(SovereignAudioEngine.Sfx.INTERCEPT_SHATTER);
            }
            case GRAV_SLAM_IMPACT, WALL_SLAM_BURST -> {
                SHOCKWAVES.add(new ShockwaveRing(pos, pkt.scale(), true, now, 450L));
                triggerHitstop(65L);
                SovereignAudioEngine.play(SovereignAudioEngine.Sfx.ORBITAL_IMPACT);
            }
            case EXECUTION_COLLAPSE -> {
                EXECUTIONS.add(new ExecutionCollapse(pos, (float) pkt.dx(), (float) pkt.dy(), now, 950L));
                SHOCKWAVES.add(new ShockwaveRing(pos, pkt.scale() * 2.4F, true, now, 520L));
                triggerHitstop(140L);
                triggerCameraPunch(0.28F, 420L);
                SovereignAudioEngine.play(SovereignAudioEngine.Sfx.EXECUTION_PURGE);
            }
            case LAST_STAND_PROMPT -> {
                SovereignAudioEngine.play(SovereignAudioEngine.Sfx.BULLET_TIME_ENTER);
            }
            case LAST_STAND_SHATTER -> {
                SHATTER_EFFECTS.add(new ShatterEffect("DEATH REVOKED // ASCEND", true, now, 780L));
                SCAN_WAVES.add(new ScanWave(pos, 64.0F, now, 950L, false));
                triggerHitstop(110L);
                triggerCameraPunch(0.24F, 360L);
                SovereignAudioEngine.play(SovereignAudioEngine.Sfx.INTERCEPT_SHATTER);
            }
            case JUMPSCARE_SHATTER -> triggerJumpscareShatter("OVERRIDE // DENIED");
        }
    }

    public static void triggerJumpscareShatter(String stampText) {
        long now = System.currentTimeMillis();
        // Throttle shatter spam if horror mod spams every frame
        for (ShatterEffect existing : SHATTER_EFFECTS) {
            if (now - existing.startMs() < 350L) {
                return;
            }
        }
        SHATTER_EFFECTS.add(new ShatterEffect(stampText, true, now, 720L));
        SovereignAudioEngine.play(SovereignAudioEngine.Sfx.INTERCEPT_SHATTER);
    }

    public static void spawnOrbitalBeamVisual(S2COrbitalBeamPacket pkt) {
        ORBITAL_BEAMS.add(new OrbitalBeamVisual(pkt));
        SovereignAudioEngine.play(SovereignAudioEngine.Sfx.ORBITAL_CHARGE);
    }

    public static void triggerHitstop(long ms) {
        long target = System.currentTimeMillis() + ms;
        if (target > hitstopUntilMs) {
            hitstopUntilMs = target;
        }
    }

    public static boolean isHitstopActive() {
        return System.currentTimeMillis() < hitstopUntilMs;
    }

    public static void triggerCameraPunch(float strength, long durationMs) {
        cameraZoomStrength = strength;
        cameraZoomUntilMs = System.currentTimeMillis() + durationMs;
    }

    public static float getCurrentCameraFovMultiplier() {
        long now = System.currentTimeMillis();
        if (now >= cameraZoomUntilMs) {
            return 1.0F;
        }
        float remain = Math.min(1.0F, (cameraZoomUntilMs - now) / 360.0F);
        return 1.0F - (cameraZoomStrength * remain * remain);
    }

    public static void pruneExpired() {
        long now = System.currentTimeMillis();
        SCAN_WAVES.removeIf(w -> now - w.startMs() > w.durationMs());
        SLASH_ARCS.removeIf(s -> now - s.startMs() > s.durationMs());
        BLINK_TRAILS.removeIf(b -> now - b.startMs() > b.durationMs());
        SHOCKWAVES.removeIf(r -> now - r.startMs() > r.durationMs());
        EXECUTIONS.removeIf(e -> now - e.startMs() > e.durationMs());
        SHATTER_EFFECTS.removeIf(s -> now - s.startMs() > s.durationMs());
        ORBITAL_BEAMS.removeIf(b -> {
            long age = now - b.startMs;
            if (!b.impactSoundPlayed && age >= b.descentMs + b.prismBloomMs) {
                b.impactSoundPlayed = true;
                SovereignAudioEngine.play(SovereignAudioEngine.Sfx.ORBITAL_IMPACT);
                triggerHitstop(b.wrathMode ? 100L : 55L);
                triggerCameraPunch(b.wrathMode ? 0.22F : 0.12F, 300L);
            }
            return age > b.totalDurationMs();
        });
    }

    public static List<ScanWave> scanWaves() { return new ArrayList<>(SCAN_WAVES); }
    public static List<SlashArc> slashArcs() { return new ArrayList<>(SLASH_ARCS); }
    public static List<BlinkTrail> blinkTrails() { return new ArrayList<>(BLINK_TRAILS); }
    public static List<ShockwaveRing> shockwaves() { return new ArrayList<>(SHOCKWAVES); }
    public static List<ExecutionCollapse> executions() { return new ArrayList<>(EXECUTIONS); }
    public static List<OrbitalBeamVisual> orbitalBeams() { return new ArrayList<>(ORBITAL_BEAMS); }
    public static List<ShatterEffect> shatterEffects() { return new ArrayList<>(SHATTER_EFFECTS); }

    public static void clearAll() {
        SCAN_WAVES.clear();
        SLASH_ARCS.clear();
        BLINK_TRAILS.clear();
        SHOCKWAVES.clear();
        EXECUTIONS.clear();
        ORBITAL_BEAMS.clear();
        SHATTER_EFFECTS.clear();
        hitstopUntilMs = 0L;
        cameraZoomUntilMs = 0L;
    }
}
