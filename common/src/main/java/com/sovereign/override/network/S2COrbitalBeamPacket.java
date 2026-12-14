package com.sovereign.override.network;

import com.sovereign.override.SovereignConstants;
import com.sovereign.override.client.vfx.SovereignVfxManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Broadcasts the full Smart Orbital Weapon trajectory:
 * - Obstacle-weaving refraction spine waypoints (readable speed ~30 blocks/sec)
 * - Terminal MIRV multi-beam split coordinates
 * - Conditional "Wrath of Heaven" crimson-gold breach mode flag
 */
public record S2COrbitalBeamPacket(
        int beamId,
        boolean wrathMode,
        float speedBlocksPerTick,
        List<Vec3> spineWaypoints,
        List<Vec3> terminalSplitTargets
) implements SovereignPacket {
    public static final ResourceLocation ID = SovereignConstants.id("s2c_orbital_beam");

    @Override
    public ResourceLocation id() {
        return ID;
    }

    @Override
    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(beamId);
        buf.writeBoolean(wrathMode);
        buf.writeFloat(speedBlocksPerTick);
        buf.writeVarInt(spineWaypoints.size());
        for (Vec3 p : spineWaypoints) {
            buf.writeDouble(p.x);
            buf.writeDouble(p.y);
            buf.writeDouble(p.z);
        }
        buf.writeVarInt(terminalSplitTargets.size());
        for (Vec3 t : terminalSplitTargets) {
            buf.writeDouble(t.x);
            buf.writeDouble(t.y);
            buf.writeDouble(t.z);
        }
    }

    public static S2COrbitalBeamPacket decode(FriendlyByteBuf buf) {
        int id = buf.readVarInt();
        boolean wrath = buf.readBoolean();
        float speed = buf.readFloat();
        int spineCount = Math.min(buf.readVarInt(), 64);
        List<Vec3> spine = new ArrayList<>(spineCount);
        for (int i = 0; i < spineCount; i++) {
            spine.add(new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()));
        }
        int splitCount = Math.min(buf.readVarInt(), 24);
        List<Vec3> splits = new ArrayList<>(splitCount);
        for (int i = 0; i < splitCount; i++) {
            splits.add(new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()));
        }
        return new S2COrbitalBeamPacket(id, wrath, speed, spine, splits);
    }

    public void handleClient() {
        SovereignVfxManager.spawnOrbitalBeamVisual(this);
    }
}
