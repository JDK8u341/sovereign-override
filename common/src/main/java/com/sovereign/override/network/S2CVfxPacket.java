package com.sovereign.override.network;

import com.sovereign.override.SovereignConstants;
import com.sovereign.override.client.vfx.SovereignVfxManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

/**
 * Unified lightweight S2C VFX broadcast packet so both the Sovereign player
 * and all LAN / Co-op teammates witness the exact 3D cyber-divinity spectacles.
 */
public record S2CVfxPacket(
        VfxType type,
        double x, double y, double z,
        double dx, double dy, double dz,
        float scale,
        int extraInt
) implements SovereignPacket {
    public static final ResourceLocation ID = SovereignConstants.id("s2c_vfx");

    public enum VfxType {
        REALITY_SCAN_WAVE,
        VECTOR_SLASH_ARC,
        BLINK_TRAIL,
        PARRY_SHOCKWAVE,
        EXECUTION_COLLAPSE,
        GRAV_SLAM_IMPACT,
        WALL_SLAM_BURST,
        LAST_STAND_PROMPT,
        LAST_STAND_SHATTER,
        JUMPSCARE_SHATTER,
        ROLLBACK_WAVE,
        PRIVILEGE_SHATTER
    }

    public static S2CVfxPacket simple(VfxType type, double x, double y, double z,
                                      double dx, double dy, double dz, float scale, int extraInt) {
        return new S2CVfxPacket(type, x, y, z, dx, dy, dz, scale, extraInt);
    }

    @Override
    public ResourceLocation id() {
        return ID;
    }

    @Override
    public void encode(FriendlyByteBuf buf) {
        buf.writeEnum(type);
        buf.writeDouble(x);
        buf.writeDouble(y);
        buf.writeDouble(z);
        buf.writeDouble(dx);
        buf.writeDouble(dy);
        buf.writeDouble(dz);
        buf.writeFloat(scale);
        buf.writeVarInt(extraInt);
    }

    public static S2CVfxPacket decode(FriendlyByteBuf buf) {
        return new S2CVfxPacket(
                buf.readEnum(VfxType.class),
                buf.readDouble(), buf.readDouble(), buf.readDouble(),
                buf.readDouble(), buf.readDouble(), buf.readDouble(),
                buf.readFloat(),
                buf.readVarInt()
        );
    }

    public void handleClient() {
        SovereignVfxManager.handleVfxPacket(this);
    }
}
