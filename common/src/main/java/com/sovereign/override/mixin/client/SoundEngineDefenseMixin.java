package com.sovereign.override.mixin.client;

import com.sovereign.override.SovereignConstants;
import com.sovereign.override.client.SovereignClientState;
import com.sovereign.override.config.SovereignConfig;
import com.sovereign.override.defense.ThreatIntelligence;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Layer 3 Audio Sovereignty:
 * Silences ear-rape horror screams and creepy ambient loops from hostile/horror mod namespaces while Ascended.
 */
@Mixin(value = SoundEngine.class, priority = 2147482000)
public abstract class SoundEngineDefenseMixin {

    @Inject(method = "play", at = @At("HEAD"), cancellable = true)
    private void sovereign$muteHorrorSoundsOnAscend(SoundInstance sound, CallbackInfo ci) {
        if (sound == null || !SovereignClientState.isAscended() || !SovereignConfig.client().muteHorrorSoundsOnAscend) {
            return;
        }
        ResourceLocation loc = sound.getLocation();
        if (loc == null) {
            return;
        }
        String ns = loc.getNamespace();
        if ("minecraft".equals(ns) || SovereignConstants.MOD_ID.equals(ns)) {
            return;
        }
        if (SovereignConfig.server().knownHostileNamespaces.contains(ns)
                || ThreatIntelligence.getLearnedHostileNamespaces().contains(ns)) {
            ci.cancel();
        }
    }
}
