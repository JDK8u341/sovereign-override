package com.sovereign.override.network;

import com.sovereign.override.SovereignConstants;
import com.sovereign.override.client.SovereignClientState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

public record S2CStateSyncPacket(
        boolean ascended,
        boolean phaseWalk,
        boolean sandevistanActive,
        boolean stealthFlight,
        boolean trueSight,
        boolean lastStandActive,
        float overrideCharge
) implements SovereignPacket {
    public static final ResourceLocation ID = SovereignConstants.id("s2c_state_sync");

    @Override
    public ResourceLocation id() {
        return ID;
    }

    @Override
    public void encode(FriendlyByteBuf buf) {
        buf.writeBoolean(ascended);
        buf.writeBoolean(phaseWalk);
        buf.writeBoolean(sandevistanActive);
        buf.writeBoolean(stealthFlight);
        buf.writeBoolean(trueSight);
        buf.writeBoolean(lastStandActive);
        buf.writeFloat(overrideCharge);
    }

    public static S2CStateSyncPacket decode(FriendlyByteBuf buf) {
        return new S2CStateSyncPacket(
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readFloat()
        );
    }

    public void handleClient() {
        SovereignClientState.applyServerSync(
                ascended, phaseWalk, sandevistanActive, stealthFlight, trueSight, lastStandActive, overrideCharge
        );
    }
}
