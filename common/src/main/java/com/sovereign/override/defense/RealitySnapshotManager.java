package com.sovereign.override.defense;

import com.sovereign.override.network.S2CVfxPacket;
import com.sovereign.override.platform.Services;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Lightweight Reality Snapshot & Rollback Engine.
 * Automatically records blocks modified by Wrath of Heaven (and manual checkpoints),
 * allowing 1-click Reality Rollback so you can obliterate monsters without ruining your survival world.
 */
public final class RealitySnapshotManager {
    private static final int MAX_SNAPSHOTS_PER_DIM = 12;
    private static final int MAX_BLOCKS_PER_SNAPSHOT = 12_000;

    private static final Map<ResourceKey<Level>, Deque<BlockSnapshot>> DIMENSION_SNAPSHOTS = new ConcurrentHashMap<>();

    private RealitySnapshotManager() {}

    public static final class BlockSnapshot {
        public final long createdEpochMs = System.currentTimeMillis();
        public final Map<BlockPos, BlockState> originalStates = new LinkedHashMap<>();

        public void recordOriginalIfAbsent(BlockPos pos, BlockState state) {
            if (originalStates.size() < MAX_BLOCKS_PER_SNAPSHOT) {
                originalStates.putIfAbsent(pos.immutable(), state);
            }
        }
    }

    public static BlockSnapshot beginSnapshot(ServerLevel level) {
        Deque<BlockSnapshot> deque = DIMENSION_SNAPSHOTS.computeIfAbsent(level.dimension(), ignored -> new ArrayDeque<>());
        BlockSnapshot snap = new BlockSnapshot();
        synchronized (deque) {
            deque.addLast(snap);
            while (deque.size() > MAX_SNAPSHOTS_PER_DIM) {
                deque.removeFirst();
            }
        }
        return snap;
    }

    public static void recordBlockBeforeChange(ServerLevel level, BlockPos pos, BlockState beforeState) {
        Deque<BlockSnapshot> deque = DIMENSION_SNAPSHOTS.computeIfAbsent(level.dimension(), ignored -> new ArrayDeque<>());
        BlockSnapshot current;
        synchronized (deque) {
            current = deque.peekLast();
            if (current == null || current.originalStates.size() >= MAX_BLOCKS_PER_SNAPSHOT) {
                current = new BlockSnapshot();
                deque.addLast(current);
                while (deque.size() > MAX_SNAPSHOTS_PER_DIM) {
                    deque.removeFirst();
                }
            }
        }
        synchronized (current) {
            current.recordOriginalIfAbsent(pos, beforeState);
        }
    }

    public static int rollbackLatest(ServerLevel level, @Nullable ServerPlayer initiator) {
        Deque<BlockSnapshot> deque = DIMENSION_SNAPSHOTS.get(level.dimension());
        if (deque == null) {
            return 0;
        }
        BlockSnapshot snap;
        synchronized (deque) {
            snap = deque.pollLast();
        }
        if (snap == null || snap.originalStates.isEmpty()) {
            return 0;
        }

        int restored = 0;
        BlockPos centroid = null;
        synchronized (snap) {
            for (Map.Entry<BlockPos, BlockState> entry : snap.originalStates.entrySet()) {
                BlockPos pos = entry.getKey();
                BlockState original = entry.getValue();
                if (!level.getBlockState(pos).equals(original)) {
                    level.setBlock(pos, original, 3);
                    restored++;
                    if (centroid == null) {
                        centroid = pos;
                    }
                }
            }
        }

        if (initiator != null && restored > 0) {
            double cx = centroid != null ? centroid.getX() + 0.5 : initiator.getX();
            double cy = centroid != null ? centroid.getY() + 0.5 : initiator.getY() + 1.0;
            double cz = centroid != null ? centroid.getZ() + 0.5 : initiator.getZ();
            Services.PLATFORM.sendToTrackingAndSelf(initiator, S2CVfxPacket.simple(
                    S2CVfxPacket.VfxType.ROLLBACK_WAVE,
                    cx, cy, cz, 0, 0, 0, 28.0F, restored
            ));
        }
        return restored;
    }

    public static int pendingSnapshotCount(ResourceKey<Level> dim) {
        Deque<BlockSnapshot> deque = DIMENSION_SNAPSHOTS.get(dim);
        return deque == null ? 0 : deque.size();
    }

    public static void clearAll() {
        DIMENSION_SNAPSHOTS.clear();
    }
}
