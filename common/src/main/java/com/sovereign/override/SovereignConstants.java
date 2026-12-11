package com.sovereign.override;

import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class SovereignConstants {
    public static final String MOD_ID = "sovereign_override";
    public static final String MOD_NAME = "Sovereign Override";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_NAME);

    private SovereignConstants() {}

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MOD_ID, path);
    }
}
