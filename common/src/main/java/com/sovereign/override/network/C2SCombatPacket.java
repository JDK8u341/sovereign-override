package com.sovereign.override.network;

import com.sovereign.override.SovereignConstants;
import com.sovereign.override.combat.CombatActionEngine;
import com.sovereign.override.combat.LastStandSystem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

public record C2SCombatPacket(Action action, int targetEntityId, int comboStep) implements SovereignPacket {
    public static final ResourceLocation ID = SovereignConstants.id("c2s_combat");

    public enum Action {
        VECTOR_SLASH,
        SHADOW_STEP_BLINK,
        PARRY_OR_EXECUTE,
        LAST_STAND_REVOKE
    }

    @Override
    public ResourceLocation id() {
        return ID;
    }

    @Override
    public void encode(FriendlyByteBuf buf) {
        buf.writeEnum(action);
        buf.writeVarInt(targetEntityId);
        buf.writeVarInt(comboStep);
    }

    public static C2SCombatPacket decode(FriendlyByteBuf buf) {
        return new C2SCombatPacket(buf.readEnum(Action.class), buf.readVarInt(), buf.readVarInt());
    }

    public void handleServer(ServerPlayer player) {
        if (player == null) {
            return;
        }
        switch (action) {
            case VECTOR_SLASH -> CombatActionEngine.performVectorSlash(player, targetEntityId, comboStep);
            case SHADOW_STEP_BLINK -> CombatActionEngine.performShadowStepBlink(player, targetEntityId);
            case PARRY_OR_EXECUTE -> CombatActionEngine.performParryOrExecution(player, targetEntityId);
            case LAST_STAND_REVOKE -> LastStandSystem.triggerRevokeReality(player);
        }
    }
}
