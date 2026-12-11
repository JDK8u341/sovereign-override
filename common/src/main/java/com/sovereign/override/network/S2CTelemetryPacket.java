package com.sovereign.override.network;

import com.sovereign.override.SovereignConstants;
import com.sovereign.override.client.SovereignClientState;
import com.sovereign.override.defense.TelemetryType;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

public record S2CTelemetryPacket(TelemetryType type, String detail, int count) implements SovereignPacket {
    public static final ResourceLocation ID = SovereignConstants.id("s2c_telemetry");

    @Override
    public ResourceLocation id() {
        return ID;
    }

    @Override
    public void encode(FriendlyByteBuf buf) {
        buf.writeEnum(type);
        buf.writeUtf(detail, 256);
        buf.writeVarInt(count);
    }

    public static S2CTelemetryPacket decode(FriendlyByteBuf buf) {
        return new S2CTelemetryPacket(
                buf.readEnum(TelemetryType.class),
                buf.readUtf(256),
                buf.readVarInt()
        );
    }

    public void handleClient() {
        SovereignClientState.pushTelemetry(type, detail, count);
    }
}
