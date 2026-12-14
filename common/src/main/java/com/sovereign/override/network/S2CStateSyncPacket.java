package com.sovereign.override.network;

import com.sovereign.override.SovereignConstants;
import com.sovereign.override.client.SovereignClientState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

public record S2CStateSyncPacket(
        boolean ascended,
        boolean phaseWalk,
        boolean sandevistanActive,
        boolean stealthFlight,
        boolean trueSight,
        boolean lastStandActive,
        float overrideCharge,
        List<String> quarantinedTypes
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
        buf.writeVarInt(quarantinedTypes.size());
        for (String id : quarantinedTypes) {
            buf.writeUtf(id, 128);
        }
    }

    public static S2CStateSyncPacket decode(FriendlyByteBuf buf) {
        boolean asc = buf.readBoolean();
        boolean pw = buf.readBoolean();
        boolean sd = buf.readBoolean();
        boolean sf = buf.readBoolean();
        boolean ts = buf.readBoolean();
        boolean ls = buf.readBoolean();
        float ch = buf.readFloat();
        int count = Math.min(buf.readVarInt(), 64);
        List<String> sealed = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            sealed.add(buf.readUtf(128));
        }
        return new S2CStateSyncPacket(asc, pw, sd, sf, ts, ls, ch, sealed);
    }

    public void handleClient() {
        SovereignClientState.applyServerSync(
                ascended, phaseWalk, sandevistanActive, stealthFlight, trueSight, lastStandActive, overrideCharge, quarantinedTypes
        );
    }
}
