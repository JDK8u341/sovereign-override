package com.sovereign.override.defense;

import com.sovereign.override.SovereignConstants;
import com.sovereign.override.config.SovereignConfig;
import com.sovereign.override.core.SovereignFeature;
import com.sovereign.override.core.SovereignInternalContext;

import java.util.List;

/**
 * Layer 0 Kernel Guard:
 * Defends against meta-horror mods (e.g. The Broken Script) attempting to forcibly close the client,
 * schedule fake crash reports, kill the singleplayer server, or hijack the OS window title,
 * while strictly allowing legitimate Minecraft / Loader / UI quit flows.
 */
public final class KernelGuard {
    private static final List<String> SAFE_SYSTEM_PREFIXES = List.of(
            "minecraft",
            "unknown",
            "net.minecraft",
            "com.mojang",
            "net.minecraftforge",
            "net.neoforged",
            "net.fabricmc",
            "cpw.mods",
            "com.sovereign.override",
            "org.lwjgl",
            "com.terraformersmc", // ModMenu
            "me.shedaniel",       // ClothConfig
            "dev.isxander",       // YACL
            "gg.essential",       // Essential
            "de.keksuccino"       // FancyMenu
    );

    private KernelGuard() {}

    public static boolean isKernelGuardEnabled() {
        return SovereignConfig.server().isFeatureEnabled(SovereignFeature.KERNEL_GUARD);
    }

    /**
     * Checks if a critical lifecycle call (Minecraft.stop, delayCrash, Server.halt, Window.setTitle)
     * originates from an untrusted third-party mod rather than vanilla Minecraft or launcher frameworks.
     */
    public static CallerInspector.CallerOrigin checkUntrustedLifecycleCall() {
        if (!isKernelGuardEnabled() || SovereignInternalContext.isTrusted()) {
            return null;
        }
        CallerInspector.CallerOrigin origin = CallerInspector.identifyExternalCaller();
        if (origin == null || isSafeLifecycleCaller(origin)) {
            return null;
        }
        ThreatIntelligence.learnHostileCaller(origin);
        SovereignConstants.LOGGER.warn("[KERNEL_GUARD] Blocked untrusted lifecycle call from {}", origin.className());
        return origin;
    }

    public static boolean isSafeLifecycleCaller(CallerInspector.CallerOrigin origin) {
        if (origin == null) {
            return true;
        }
        String cls = origin.className();
        String pkg = origin.inferredPackage();
        for (String safe : SAFE_SYSTEM_PREFIXES) {
            if (safe.equals(pkg) || cls.startsWith(safe)) {
                return true;
            }
        }
        return false;
    }
}
