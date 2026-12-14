package com.sovereign.override.client;

import com.sovereign.override.client.audio.SovereignAudioEngine;
import com.sovereign.override.client.vfx.SovereignVfxManager;
import com.sovereign.override.defense.TelemetryType;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * Client-side synced Sovereign state and sleek telemetry notification queue.
 * Deliberately free of net.minecraft.client.* imports so shared mixins stay dedicated-server safe.
 */
public final class SovereignClientState {
    private static final int MAX_TOASTS = 3;
    private static final long TOAST_LIFETIME_MS = 3200L;

    private static volatile boolean ascended = false;
    private static volatile boolean phaseWalk = false;
    private static volatile boolean sandevistanActive = false;
    private static volatile boolean stealthFlight = false;
    private static volatile boolean trueSight = false;
    private static volatile boolean lastStandActive = false;
    private static volatile float overrideCharge = 0.0F;
    private static volatile List<String> quarantinedTypes = List.of();
    private static volatile long lastCrimsonFlashMs = 0L;

    private static final Deque<TelemetryToast> TOASTS = new ArrayDeque<>();

    private SovereignClientState() {}

    public record TelemetryToast(TelemetryType type, String detail, int count, long createdMs) {}

    public static void applyServerSync(boolean isAscended, boolean isPhaseWalk, boolean isSandevistan,
                                       boolean isStealthFlight, boolean isTrueSight, boolean isLastStand,
                                       float charge, List<String> sealedTypes) {
        boolean prevAscended = ascended;
        ascended = isAscended;
        phaseWalk = isPhaseWalk;
        sandevistanActive = isSandevistan;
        stealthFlight = isStealthFlight;
        trueSight = isTrueSight;
        lastStandActive = isLastStand;
        overrideCharge = charge;
        quarantinedTypes = sealedTypes != null ? List.copyOf(sealedTypes) : List.of();

        if (prevAscended != isAscended) {
            SovereignAudioEngine.onAscendStateChanged(isAscended);
        }
    }

    public static void pushTelemetry(TelemetryType type, String detail, int count) {
        long now = System.currentTimeMillis();
        if (type.isCrimsonAlert()) {
            lastCrimsonFlashMs = now;
            if (type == TelemetryType.BLOCKED_KILL || type == TelemetryType.BLOCKED_DISCONNECT || type == TelemetryType.BLOCKED_KERNEL_EXIT) {
                SovereignAudioEngine.play(SovereignAudioEngine.Sfx.INTERCEPT_SHATTER);
            }
        }
        synchronized (TOASTS) {
            // Coalesce identical toast types in-place so the HUD NEVER spams duplicate stacked cards!
            TelemetryToast existing = null;
            for (TelemetryToast t : TOASTS) {
                if (t.type() == type) {
                    existing = t;
                    break;
                }
            }
            if (existing != null) {
                TOASTS.remove(existing);
                TOASTS.addFirst(new TelemetryToast(type, detail, existing.count() + Math.max(1, count), now));
            } else {
                TOASTS.addFirst(new TelemetryToast(type, detail, Math.max(1, count), now));
            }
            while (TOASTS.size() > MAX_TOASTS) {
                TOASTS.removeLast();
            }
        }
    }

    public static List<TelemetryToast> snapshotActiveToasts() {
        long now = System.currentTimeMillis();
        List<TelemetryToast> out = new ArrayList<>();
        synchronized (TOASTS) {
            TOASTS.removeIf(t -> now - t.createdMs() > TOAST_LIFETIME_MS);
            out.addAll(TOASTS);
        }
        return out;
    }

    public static boolean isAscended() { return ascended; }
    public static boolean isPhaseWalk() { return phaseWalk; }
    public static boolean isSandevistanActive() { return sandevistanActive; }
    public static boolean isStealthFlight() { return stealthFlight; }
    public static boolean isTrueSight() { return trueSight; }
    public static boolean isLastStandActive() { return lastStandActive; }
    public static float getOverrideCharge() { return overrideCharge; }
    public static int getQuarantinedCount() { return quarantinedTypes.size(); }
    public static List<String> getQuarantinedTypes() { return quarantinedTypes; }

    public static float getCrimsonFlashAlpha() {
        long dt = System.currentTimeMillis() - lastCrimsonFlashMs;
        if (dt < 0 || dt > 320L) {
            return 0.0F;
        }
        return 1.0F - (dt / 320.0F);
    }

    public static void reset() {
        ascended = false;
        phaseWalk = false;
        sandevistanActive = false;
        stealthFlight = false;
        trueSight = false;
        lastStandActive = false;
        overrideCharge = 0.0F;
        quarantinedTypes = List.of();
        synchronized (TOASTS) {
            TOASTS.clear();
        }
        SovereignVfxManager.clearAll();
        SovereignAudioEngine.stopCustomBgm();
        QuickhackClientController.cancelSession();
    }
}
