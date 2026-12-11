package com.sovereign.override.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

public interface SovereignPacket {
    ResourceLocation id();

    void encode(FriendlyByteBuf buf);
}
