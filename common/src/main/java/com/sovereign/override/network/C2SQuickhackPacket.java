package com.sovereign.override.network;

import com.sovereign.override.SovereignConstants;
import com.sovereign.override.core.QuickhackChainExecutor;
import com.sovereign.override.core.QuickhackProtocol;
import com.sovereign.override.core.SovereignFeature;
import com.sovereign.override.core.SovereignPermissions;
import com.sovereign.override.core.SovereignStateManager;
import com.sovereign.override.core.TimeDilationManager;
import com.sovereign.override.defense.EntityControlRegistry;
import com.sovereign.override.defense.TelemetryBus;
import com.sovereign.override.defense.TelemetryType;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

public record C2SQuickhackPacket(
        Mode mode,
        int targetEntityId,
        List<QuickhackProtocol> protocols,
        String extraTag
) implements SovereignPacket {
    public static final ResourceLocation ID = SovereignConstants.id("c2s_quickhack");

    public enum Mode {
        BEGIN_HOLD,
        END_HOLD,
        EXECUTE_CHAIN,
        WORLD_DIRECTIVE,
        UNSEAL_SPECIES
    }

    public C2SQuickhackPacket(Mode mode, int targetEntityId, List<QuickhackProtocol> protocols) {
        this(mode, targetEntityId, protocols, "");
    }

    @Override
    public ResourceLocation id() {
        return ID;
    }

    @Override
    public void encode(FriendlyByteBuf buf) {
        buf.writeEnum(mode);
        buf.writeVarInt(targetEntityId);
        buf.writeVarInt(protocols.size());
        for (QuickhackProtocol p : protocols) {
            buf.writeEnum(p);
        }
        buf.writeUtf(extraTag != null ? extraTag : "", 128);
    }

    public static C2SQuickhackPacket decode(FriendlyByteBuf buf) {
        Mode m = buf.readEnum(Mode.class);
        int entityId = buf.readVarInt();
        int count = Math.min(buf.readVarInt(), 6);
        List<QuickhackProtocol> list = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            list.add(buf.readEnum(QuickhackProtocol.class));
        }
        String tag = buf.readUtf(128);
        return new C2SQuickhackPacket(m, entityId, list, tag);
    }

    public void handleServer(ServerPlayer player) {
        if (player == null || !SovereignPermissions.isAuthorizedPlayer(player)) {
            return;
        }
        switch (mode) {
            case BEGIN_HOLD -> {
                if (SovereignPermissions.canUse(player, SovereignFeature.SANDEVISTAN)) {
                    TimeDilationManager.setQuickhackHold(player, true);
                }
            }
            case END_HOLD -> TimeDilationManager.setQuickhackHold(player, false);
            case EXECUTE_CHAIN -> {
                TimeDilationManager.setQuickhackHold(player, false);
                if (!protocols.isEmpty()) {
                    QuickhackChainExecutor.enqueueEntityChain(player, targetEntityId, protocols);
                }
            }
            case WORLD_DIRECTIVE -> {
                TimeDilationManager.setQuickhackHold(player, false);
                for (QuickhackProtocol p : protocols) {
                    QuickhackChainExecutor.executeWorldDirective(player, p);
                }
            }
            case UNSEAL_SPECIES -> {
                TimeDilationManager.setQuickhackHold(player, false);
                if (!SovereignPermissions.canUse(player, SovereignFeature.EXECUTION) || extraTag == null || extraTag.isEmpty()) {
                    return;
                }
                ResourceLocation typeId = ResourceLocation.tryParse(extraTag);
                if (typeId != null && EntityControlRegistry.unsealEntityType(typeId)) {
                    SovereignStateManager.syncToClient(player);
                    TelemetryBus.reportAction(player, TelemetryType.RESPAWN_SUPPRESSED,
                            "已单独解封物种：" + typeId.getPath() + "（恢复正常刷新）");
                }
            }
        }
    }
}
