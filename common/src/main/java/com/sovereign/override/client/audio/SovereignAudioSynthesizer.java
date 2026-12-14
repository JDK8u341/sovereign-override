package com.sovereign.override.client.audio;

import java.util.Random;

/**
 * Pure 44.1kHz 16-bit Stereo Procedural DSP Synthesizer for Digital Divinity & Cyber-Tech SFX.
 * Zero binary asset bloat, zero codec issues, deterministic & unit-testable PCM buffers.
 */
public final class SovereignAudioSynthesizer {
    public static final int SAMPLE_RATE = 44100;

    private SovereignAudioSynthesizer() {}

    public enum Sfx {
        ASCEND_DROP,
        BULLET_TIME_ENTER,
        BULLET_TIME_EXIT,
        INTERCEPT_SHATTER,
        QUICKHACK_SELECT,
        QUICKHACK_UPLOAD,
        VECTOR_SLASH,
        PARRY_CLANG,
        BLINK_DASH,
        ORBITAL_CHARGE,
        ORBITAL_IMPACT,
        EXECUTION_PURGE
    }

    /**
     * Synthesizes interleaved 16-bit signed stereo PCM [L0, R0, L1, R1, ...].
     */
    public static short[] synthesizeStereo(Sfx sfx) {
        return switch (sfx) {
            case ASCEND_DROP -> synthAscendDrop();
            case BULLET_TIME_ENTER -> synthSweep(0.45, 520.0, 68.0, 0.72, true);
            case BULLET_TIME_EXIT -> synthSweep(0.28, 85.0, 640.0, 0.58, false);
            case INTERCEPT_SHATTER -> synthInterceptShatter();
            case QUICKHACK_SELECT -> synthUiTick(0.065, 1320.0, 1760.0, 0.38);
            case QUICKHACK_UPLOAD -> synthUiTick(0.18, 880.0, 1760.0, 0.55);
            case VECTOR_SLASH -> synthVectorSlash();
            case PARRY_CLANG -> synthParryClang();
            case BLINK_DASH -> synthBlinkDash();
            case ORBITAL_CHARGE -> synthOrbitalCharge();
            case ORBITAL_IMPACT -> synthOrbitalImpact();
            case EXECUTION_PURGE -> synthExecutionPurge();
        };
    }

    private static short[] synthAscendDrop() {
        int frames = (int) (SAMPLE_RATE * 1.15);
        short[] pcm = new short[frames * 2];
        double phaseSub = 0.0;
        double phaseChime1 = 0.0;
        double phaseChime2 = 0.0;
        for (int i = 0; i < frames; i++) {
            double t = (double) i / SAMPLE_RATE;
            double envSub = Math.min(1.0, t / 0.015) * Math.exp(-t * 2.8);
            double freqSub = 36.0 + 115.0 * Math.exp(-t * 8.5);
            phaseSub += 2.0 * Math.PI * freqSub / SAMPLE_RATE;
            double sub = Math.tanh(Math.sin(phaseSub) * 1.65) * envSub * 0.75;

            // Divine crystalline fifth chord shimmer (A4 + E5 + B5)
            double envChime = Math.min(1.0, t / 0.05) * Math.exp(-t * 2.2);
            phaseChime1 += 2.0 * Math.PI * 440.0 / SAMPLE_RATE;
            phaseChime2 += 2.0 * Math.PI * 659.25 / SAMPLE_RATE;
            double shimmerL = (Math.sin(phaseChime1) * 0.5 + Math.sin(phaseChime2 * 1.003) * 0.35) * envChime * 0.32;
            double shimmerR = (Math.sin(phaseChime1 * 0.997) * 0.5 + Math.sin(phaseChime2) * 0.35) * envChime * 0.32;

            writeStereo(pcm, i, sub + shimmerL, sub + shimmerR, frames);
        }
        return pcm;
    }

    private static short[] synthSweep(double durSec, double startHz, double endHz, double gain, boolean subWeight) {
        int frames = (int) (SAMPLE_RATE * durSec);
        short[] pcm = new short[frames * 2];
        double phase = 0.0;
        double phaseHarm = 0.0;
        for (int i = 0; i < frames; i++) {
            double t = (double) i / SAMPLE_RATE;
            double norm = t / durSec;
            double freq = startHz * Math.pow(endHz / startHz, norm);
            phase += 2.0 * Math.PI * freq / SAMPLE_RATE;
            phaseHarm += 2.0 * Math.PI * (freq * 1.502) / SAMPLE_RATE;
            double env = Math.sin(Math.PI * Math.min(1.0, norm)) * (1.0 - norm * 0.35);
            double base = Math.sin(phase) * 0.7 + Math.sin(phaseHarm) * 0.25;
            if (subWeight) {
                base = Math.tanh(base * 1.4);
            }
            writeStereo(pcm, i, base * env * gain, base * env * gain * 0.96, frames);
        }
        return pcm;
    }

    private static short[] synthInterceptShatter() {
        int frames = (int) (SAMPLE_RATE * 0.52);
        short[] pcm = new short[frames * 2];
        Random rng = new Random(0x5073_4E1AL);
        double lp = 0.0;
        for (int i = 0; i < frames; i++) {
            double t = (double) i / SAMPLE_RATE;
            // Cold authoritative digital bell + crystalline glass shatter burst
            double bellEnv = Math.exp(-t * 9.0);
            double bell = (Math.sin(2.0 * Math.PI * 1046.5 * t) * 0.45
                    + Math.sin(2.0 * Math.PI * 1567.98 * t) * 0.35
                    + Math.sin(2.0 * Math.PI * 2489.0 * t) * 0.2) * bellEnv * 0.55;

            double noise = rng.nextDouble() * 2.0 - 1.0;
            lp = lp * 0.72 + noise * 0.28;
            double hp = noise - lp;
            double shardEnv = t < 0.04 ? (t / 0.04) : Math.exp(-(t - 0.04) * 14.0);
            double shardsL = hp * shardEnv * 0.42;
            double shardsR = (rng.nextDouble() * 2.0 - 1.0 - lp) * shardEnv * 0.38;

            double punch = Math.sin(2.0 * Math.PI * (95.0 - 50.0 * Math.min(1.0, t * 8.0)) * t) * Math.exp(-t * 18.0) * 0.5;
            writeStereo(pcm, i, bell + shardsL + punch, bell + shardsR + punch, frames);
        }
        return pcm;
    }

    private static short[] synthUiTick(double durSec, double f1, double f2, double gain) {
        int frames = (int) (SAMPLE_RATE * durSec);
        short[] pcm = new short[frames * 2];
        for (int i = 0; i < frames; i++) {
            double t = (double) i / SAMPLE_RATE;
            double env = Math.min(1.0, t / 0.004) * Math.exp(-t * (6.0 / durSec));
            double sig = (Math.sin(2.0 * Math.PI * f1 * t) * 0.6 + Math.sin(2.0 * Math.PI * f2 * t) * 0.4) * env * gain;
            writeStereo(pcm, i, sig, sig, frames);
        }
        return pcm;
    }

    private static short[] synthVectorSlash() {
        int frames = (int) (SAMPLE_RATE * 0.26);
        short[] pcm = new short[frames * 2];
        Random rng = new Random(0xA1B2_C3D4L);
        double lp = 0.0;
        double phase = 0.0;
        for (int i = 0; i < frames; i++) {
            double t = (double) i / SAMPLE_RATE;
            double norm = t / 0.26;
            double freq = 1400.0 * Math.pow(0.14, norm);
            phase += 2.0 * Math.PI * freq / SAMPLE_RATE;
            double env = Math.min(1.0, t / 0.012) * Math.exp(-t * 14.0);

            double n = rng.nextDouble() * 2.0 - 1.0;
            lp = lp * 0.65 + n * 0.35;
            double air = (n - lp) * env * 0.45;
            double edge = Math.tanh(Math.sin(phase) * 1.8) * env * 0.55;
            writeStereo(pcm, i, edge + air, edge * 0.92 - air * 0.85, frames);
        }
        return pcm;
    }

    private static short[] synthParryClang() {
        int frames = (int) (SAMPLE_RATE * 0.68);
        short[] pcm = new short[frames * 2];
        // Ultrakill-inspired resonant metallic parry ring + deep sub kick
        double[] freqs = {740.0, 1185.0, 1790.0, 2630.0, 3420.0};
        for (int i = 0; i < frames; i++) {
            double t = (double) i / SAMPLE_RATE;
            double ring = 0.0;
            for (int k = 0; k < freqs.length; k++) {
                double decay = Math.exp(-t * (5.5 + k * 2.1));
                ring += Math.sin(2.0 * Math.PI * freqs[k] * t) * decay * (0.30 / (1.0 + k * 0.35));
            }
            double sub = Math.sin(2.0 * Math.PI * (55.0 + 90.0 * Math.exp(-t * 22.0)) * t) * Math.exp(-t * 9.0) * 0.65;
            double sigL = Math.tanh((ring * 1.4 + sub) * 1.15) * 0.85;
            double sigR = Math.tanh((ring * 1.35 + sub) * 1.15) * 0.85;
            writeStereo(pcm, i, sigL, sigR, frames);
        }
        return pcm;
    }

    private static short[] synthBlinkDash() {
        int frames = (int) (SAMPLE_RATE * 0.24);
        short[] pcm = new short[frames * 2];
        Random rng = new Random(0xBEEF_1234L);
        double lp = 0.0;
        for (int i = 0; i < frames; i++) {
            double t = (double) i / SAMPLE_RATE;
            double norm = t / 0.24;
            double env = Math.sin(Math.PI * norm) * Math.exp(-t * 5.0);
            double n = rng.nextDouble() * 2.0 - 1.0;
            lp = lp * 0.82 + n * 0.18;
            double phaseTone = Math.sin(2.0 * Math.PI * (220.0 + 680.0 * (1.0 - norm)) * t) * 0.45;
            writeStereo(pcm, i, (phaseTone + lp * 0.55) * env, (phaseTone + (n - lp) * 0.35) * env, frames);
        }
        return pcm;
    }

    private static short[] synthOrbitalCharge() {
        int frames = (int) (SAMPLE_RATE * 0.95);
        short[] pcm = new short[frames * 2];
        double p1 = 0.0;
        double p2 = 0.0;
        for (int i = 0; i < frames; i++) {
            double t = (double) i / SAMPLE_RATE;
            double norm = t / 0.95;
            double f = 110.0 + 780.0 * norm * norm;
            p1 += 2.0 * Math.PI * f / SAMPLE_RATE;
            p2 += 2.0 * Math.PI * (f * 1.498) / SAMPLE_RATE;
            double env = Math.min(1.0, t / 0.08) * (1.0 - Math.max(0.0, (norm - 0.92) / 0.08));
            double s = (Math.sin(p1) * 0.55 + Math.sin(p2) * 0.35) * env * 0.65;
            writeStereo(pcm, i, s, s * 0.97, frames);
        }
        return pcm;
    }

    private static short[] synthOrbitalImpact() {
        int frames = (int) (SAMPLE_RATE * 1.45);
        short[] pcm = new short[frames * 2];
        Random rng = new Random(0xDEAD_7777L);
        double lp = 0.0;
        double phase = 0.0;
        for (int i = 0; i < frames; i++) {
            double t = (double) i / SAMPLE_RATE;
            double f = 28.0 + 140.0 * Math.exp(-t * 9.0);
            phase += 2.0 * Math.PI * f / SAMPLE_RATE;
            double boom = Math.tanh(Math.sin(phase) * 2.2) * Math.exp(-t * 2.3) * 0.85;

            double n = rng.nextDouble() * 2.0 - 1.0;
            lp = lp * 0.90 + n * 0.10;
            double thunder = lp * Math.exp(-t * 1.9) * 0.65;
            double crack = (n - lp) * Math.exp(-t * 22.0) * 0.55;
            double chime = Math.sin(2.0 * Math.PI * 523.25 * t) * Math.exp(-t * 3.5) * 0.22;

            writeStereo(pcm, i, boom + thunder + crack + chime, boom + thunder * 0.95 - crack * 0.85 + chime, frames);
        }
        return pcm;
    }

    private static short[] synthExecutionPurge() {
        int frames = (int) (SAMPLE_RATE * 0.90);
        short[] pcm = new short[frames * 2];
        double phase = 0.0;
        for (int i = 0; i < frames; i++) {
            double t = (double) i / SAMPLE_RATE;
            // Digital bitcrush-like descending collapse followed by deep void seal
            double collapseFreq = t < 0.35 ? (1600.0 - t * 3400.0) : (48.0 + 90.0 * Math.exp(-(t - 0.35) * 8.0));
            phase += 2.0 * Math.PI * Math.max(32.0, collapseFreq) / SAMPLE_RATE;
            double env = Math.min(1.0, t / 0.01) * Math.exp(-t * 2.8);
            double raw = Math.sin(phase);
            // Gentle digital quantization during first 0.35s
            if (t < 0.35) {
                raw = Math.round(raw * 6.0) / 6.0;
            } else {
                raw = Math.tanh(raw * 1.9);
            }
            double overtone = Math.sin(2.0 * Math.PI * 880.0 * t) * Math.exp(-t * 7.0) * 0.25;
            writeStereo(pcm, i, (raw * 0.72 + overtone) * env, (raw * 0.72 - overtone * 0.5) * env, frames);
        }
        return pcm;
    }

    private static void writeStereo(short[] pcm, int frameIndex, double left, double right, int totalFrames) {
        // Click-free edge fade (2ms head & tail)
        int fadeSamples = Math.min(88, totalFrames / 4);
        double edgeGain = 1.0;
        if (frameIndex < fadeSamples) {
            edgeGain = (double) frameIndex / fadeSamples;
        } else if (frameIndex > totalFrames - fadeSamples) {
            edgeGain = (double) (totalFrames - frameIndex) / fadeSamples;
        }
        double l = Math.max(-0.98, Math.min(0.98, left * edgeGain));
        double r = Math.max(-0.98, Math.min(0.98, right * edgeGain));
        pcm[frameIndex * 2] = (short) (l * 32767.0);
        pcm[frameIndex * 2 + 1] = (short) (r * 32767.0);
    }
}
