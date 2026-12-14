package com.sovereign.override.client.audio;

import com.mojang.blaze3d.audio.OggAudioStream;
import com.sovereign.override.SovereignConstants;
import com.sovereign.override.config.SovereignConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundSource;
import org.lwjgl.BufferUtils;
import org.lwjgl.openal.AL10;

import javax.sound.sampled.AudioFormat;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ShortBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.stream.Stream;

/**
 * Client-side OpenAL Playback Engine:
 * 1) Plays synthesized 44.1kHz stereo cyber-divinity SFX directly on OpenAL (zero Sound Physics conflicts).
 * 2) Streams user-dropped custom .ogg battle tracks from config/sovereign_override/bgm/ during Ascended mode!
 */
public final class SovereignAudioEngine {
    public static final SovereignAudioSynthesizer.Sfx[] ALL = SovereignAudioSynthesizer.Sfx.values();
    private static final Map<SovereignAudioSynthesizer.Sfx, Integer> BUFFERS = new EnumMap<>(SovereignAudioSynthesizer.Sfx.class);
    private static final int SOURCE_POOL_SIZE = 10;
    private static final int[] SOURCE_POOL = new int[SOURCE_POOL_SIZE];
    private static int nextSourceIdx = 0;
    private static boolean initialized = false;
    private static boolean openAlFailed = false;

    // Custom BGM OpenAL state
    private static int bgmSource = 0;
    private static int bgmBuffer = 0;
    private static boolean bgmPlaying = false;
    private static final Random BGM_RNG = new Random();

    public enum Sfx {
        ASCEND_DROP(SovereignAudioSynthesizer.Sfx.ASCEND_DROP, 0.95F),
        BULLET_TIME_ENTER(SovereignAudioSynthesizer.Sfx.BULLET_TIME_ENTER, 0.75F),
        BULLET_TIME_EXIT(SovereignAudioSynthesizer.Sfx.BULLET_TIME_EXIT, 0.70F),
        INTERCEPT_SHATTER(SovereignAudioSynthesizer.Sfx.INTERCEPT_SHATTER, 0.85F),
        QUICKHACK_SELECT(SovereignAudioSynthesizer.Sfx.QUICKHACK_SELECT, 0.50F),
        QUICKHACK_UPLOAD(SovereignAudioSynthesizer.Sfx.QUICKHACK_UPLOAD, 0.72F),
        VECTOR_SLASH(SovereignAudioSynthesizer.Sfx.VECTOR_SLASH, 0.82F),
        PARRY_CLANG(SovereignAudioSynthesizer.Sfx.PARRY_CLANG, 0.92F),
        BLINK_DASH(SovereignAudioSynthesizer.Sfx.BLINK_DASH, 0.75F),
        ORBITAL_CHARGE(SovereignAudioSynthesizer.Sfx.ORBITAL_CHARGE, 0.85F),
        ORBITAL_IMPACT(SovereignAudioSynthesizer.Sfx.ORBITAL_IMPACT, 1.00F),
        EXECUTION_PURGE(SovereignAudioSynthesizer.Sfx.EXECUTION_PURGE, 0.95F);

        final SovereignAudioSynthesizer.Sfx synthKey;
        final float baseGain;

        Sfx(SovereignAudioSynthesizer.Sfx synthKey, float baseGain) {
            this.synthKey = synthKey;
            this.baseGain = baseGain;
        }
    }

    private SovereignAudioEngine() {}

    public static void play(Sfx sfx) {
        if (openAlFailed || sfx == null) {
            return;
        }
        try {
            ensureInitialized();
            if (openAlFailed) {
                return;
            }
            Integer bufId = BUFFERS.get(sfx.synthKey);
            if (bufId == null || bufId == 0) {
                return;
            }
            float master = getVolume(SoundSource.MASTER);
            float players = getVolume(SoundSource.PLAYERS);
            float gain = sfx.baseGain * master * players;
            if (gain <= 0.005F) {
                return;
            }

            int src = SOURCE_POOL[nextSourceIdx];
            nextSourceIdx = (nextSourceIdx + 1) % SOURCE_POOL_SIZE;
            AL10.alSourceStop(src);
            AL10.alSourcei(src, AL10.AL_BUFFER, bufId);
            AL10.alSourcei(src, AL10.AL_SOURCE_RELATIVE, AL10.AL_TRUE);
            AL10.alSource3f(src, AL10.AL_POSITION, 0.0F, 0.0F, 0.0F);
            AL10.alSourcef(src, AL10.AL_GAIN, Math.min(1.0F, gain));
            AL10.alSourcef(src, AL10.AL_PITCH, 0.97F + BGM_RNG.nextFloat() * 0.06F);
            AL10.alSourcePlay(src);
        } catch (Throwable t) {
            SovereignConstants.LOGGER.debug("OpenAL SFX playback skipped: {}", t.getMessage());
        }
    }

    public static void onAscendStateChanged(boolean ascended) {
        if (ascended) {
            play(Sfx.ASCEND_DROP);
            if (SovereignConfig.client().customBgmEnabled) {
                startRandomCustomBgm();
            }
        } else {
            stopCustomBgm();
        }
    }

    public static void startRandomCustomBgm() {
        if (openAlFailed) {
            return;
        }
        try {
            Path dir = SovereignConfig.bgmDirectory();
            if (!Files.isDirectory(dir)) {
                return;
            }
            List<Path> tracks = new ArrayList<>();
            try (Stream<Path> s = Files.list(dir)) {
                s.filter(p -> Files.isRegularFile(p) && p.getFileName().toString().toLowerCase().endsWith(".ogg"))
                        .forEach(tracks::add);
            }
            if (tracks.isEmpty()) {
                return;
            }
            stopCustomBgm();
            ensureInitialized();
            Path chosen = tracks.get(BGM_RNG.nextInt(tracks.size()));

            try (InputStream in = Files.newInputStream(chosen); OggAudioStream ogg = new OggAudioStream(in)) {
                AudioFormat fmt = ogg.getFormat();
                ByteBuffer data = ogg.readAll();
                int alFormat = resolveAlFormat(fmt);
                if (alFormat == -1) {
                    return;
                }
                bgmBuffer = AL10.alGenBuffers();
                AL10.alBufferData(bgmBuffer, alFormat, data, (int) fmt.getSampleRate());

                if (bgmSource == 0) {
                    bgmSource = AL10.alGenSources();
                }
                AL10.alSourcei(bgmSource, AL10.AL_BUFFER, bgmBuffer);
                AL10.alSourcei(bgmSource, AL10.AL_LOOPING, AL10.AL_TRUE);
                AL10.alSourcei(bgmSource, AL10.AL_SOURCE_RELATIVE, AL10.AL_TRUE);
                AL10.alSource3f(bgmSource, AL10.AL_POSITION, 0.0F, 0.0F, 0.0F);
                float vol = getVolume(SoundSource.MASTER) * Math.max(0.25F, getVolume(SoundSource.MUSIC));
                AL10.alSourcef(bgmSource, AL10.AL_GAIN, Math.min(0.85F, vol));
                AL10.alSourcePlay(bgmSource);
                bgmPlaying = true;
                SovereignConstants.LOGGER.info("[SOVEREIGN] Streaming custom BGM track: {}", chosen.getFileName());
            }
        } catch (Throwable t) {
            SovereignConstants.LOGGER.warn("Failed to play custom BGM from config/sovereign_override/bgm: {}", t.getMessage());
        }
    }

    public static void stopCustomBgm() {
        if (!bgmPlaying && bgmSource == 0 && bgmBuffer == 0) {
            return;
        }
        try {
            if (bgmSource != 0) {
                AL10.alSourceStop(bgmSource);
                AL10.alSourcei(bgmSource, AL10.AL_BUFFER, 0);
            }
            if (bgmBuffer != 0) {
                AL10.alDeleteBuffers(bgmBuffer);
                bgmBuffer = 0;
            }
        } catch (Throwable ignored) {
        }
        bgmPlaying = false;
    }

    private static void ensureInitialized() {
        if (initialized || openAlFailed) {
            return;
        }
        try {
            for (int i = 0; i < SOURCE_POOL_SIZE; i++) {
                SOURCE_POOL[i] = AL10.alGenSources();
            }
            for (SovereignAudioSynthesizer.Sfx sfx : SovereignAudioSynthesizer.Sfx.values()) {
                short[] pcm = SovereignAudioSynthesizer.synthesizeStereo(sfx);
                ShortBuffer sb = BufferUtils.createShortBuffer(pcm.length);
                sb.put(pcm).flip();
                int bufId = AL10.alGenBuffers();
                AL10.alBufferData(bufId, AL10.AL_FORMAT_STEREO16, sb, SovereignAudioSynthesizer.SAMPLE_RATE);
                BUFFERS.put(sfx, bufId);
            }
            initialized = true;
        } catch (Throwable t) {
            openAlFailed = true;
            SovereignConstants.LOGGER.warn("OpenAL procedural audio disabled: {}", t.getMessage());
        }
    }

    private static int resolveAlFormat(AudioFormat fmt) {
        if (fmt.getChannels() == 1) {
            return fmt.getSampleSizeInBits() == 8 ? AL10.AL_FORMAT_MONO8 : AL10.AL_FORMAT_MONO16;
        }
        if (fmt.getChannels() == 2) {
            return fmt.getSampleSizeInBits() == 8 ? AL10.AL_FORMAT_STEREO8 : AL10.AL_FORMAT_STEREO16;
        }
        return -1;
    }

    private static float getVolume(SoundSource source) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.options == null) {
            return 0.7F;
        }
        return mc.options.getSoundSourceVolume(source);
    }
}
