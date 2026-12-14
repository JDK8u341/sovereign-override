package com.sovereign.override.orbital;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.function.Predicate;

/**
 * Pure 3D Voxel Smart Obstacle-Weaving Path Planner for the Smart Orbital Weapon.
 * - Finds clean obstacle-avoiding trajectories around roofs, cave walls, Backrooms corridors, and Lost Cities skyscrapers.
 * - Simplifies paths via line-of-sight string-pulling into sharp geometric refraction waypoints.
 * - Automatically detects completely sealed bunkers/obstructions and escalates into "Wrath of Heaven" breach mode!
 */
public final class OrbitalPathPlanner {
    private static final int GRID_STEP = 2;
    private static final int MAX_EXPANSIONS = 520;
    private static final int[][] DIRS_26 = buildDirections();

    private OrbitalPathPlanner() {}

    public record PlanResult(List<Vec3> spineWaypoints, boolean wrathModeRequired, boolean obstructed) {}

    public static PlanResult planTrajectory(Vec3 origin, Vec3 terminalNode, Predicate<BlockPos> isBlocked, boolean forceWrath) {
        if (forceWrath) {
            return new PlanResult(buildDirectPiercingSpine(origin, terminalNode), true, !hasClearLine(origin, terminalNode, isBlocked));
        }

        // Fast-path: unobstructed sky dive with a dramatic subtle geometric refraction bend
        if (hasClearLine(origin, terminalNode, isBlocked)) {
            Vec3 mid = origin.lerp(terminalNode, 0.55).add(1.8, 0.0, -1.8);
            if (hasClearLine(origin, mid, isBlocked) && hasClearLine(mid, terminalNode, isBlocked)) {
                return new PlanResult(List.of(origin, mid, terminalNode), false, false);
            }
            return new PlanResult(List.of(origin, terminalNode), false, false);
        }

        // Attempt 3D A* obstacle-weaving route through open shafts, doorways, cave corridors, or alleyways
        List<Vec3> routed = findObstacleWeavingPath(origin, terminalNode, isBlocked);
        if (routed != null && routed.size() >= 2) {
            List<Vec3> simplified = simplifyWithStringPulling(routed, isBlocked);
            return new PlanResult(simplified, false, false);
        }

        // Target is completely sealed behind solid walls/ceilings -> Escalate to WRATH OF HEAVEN!
        return new PlanResult(buildDirectPiercingSpine(origin, terminalNode), true, true);
    }

    public static boolean hasClearLine(Vec3 a, Vec3 b, Predicate<BlockPos> isBlocked) {
        double dist = a.distanceTo(b);
        if (dist < 0.25) {
            return true;
        }
        int steps = Math.max(2, (int) Math.ceil(dist * 2.0));
        for (int i = 1; i < steps; i++) {
            double t = (double) i / steps;
            Vec3 p = a.lerp(b, t);
            if (isBlocked.test(BlockPos.containing(p))) {
                return false;
            }
        }
        return true;
    }

    private static List<Vec3> buildDirectPiercingSpine(Vec3 origin, Vec3 terminalNode) {
        Vec3 highKnee = origin.lerp(terminalNode, 0.35);
        return List.of(origin, highKnee, terminalNode);
    }

    private static List<Vec3> findObstacleWeavingPath(Vec3 start, Vec3 goal, Predicate<BlockPos> isBlocked) {
        GridKey startKey = snapToGrid(start);
        GridKey goalKey = snapToGrid(goal);
        if (isBlocked.test(goalKey.toBlockPos())) {
            // Try lifting terminal approach slightly into open space right near target
            GridKey lifted = new GridKey(goalKey.gx, goalKey.gy + 1, goalKey.gz);
            if (!isBlocked.test(lifted.toBlockPos())) {
                goalKey = lifted;
            }
        }

        Map<GridKey, Double> gScore = new HashMap<>();
        Map<GridKey, GridKey> cameFrom = new HashMap<>();
        PriorityQueue<Node> open = new PriorityQueue<>(Comparator.comparingDouble(n -> n.f));

        gScore.put(startKey, 0.0);
        open.add(new Node(startKey, heuristic(startKey, goalKey)));

        int expansions = 0;
        while (!open.isEmpty() && expansions < MAX_EXPANSIONS) {
            Node current = open.poll();
            expansions++;

            if (current.key.distanceSq(goalKey) <= 2) {
                return reconstruct(cameFrom, current.key, start, goal);
            }

            double curG = gScore.getOrDefault(current.key, Double.POSITIVE_INFINITY);
            for (int[] d : DIRS_26) {
                GridKey next = new GridKey(current.key.gx + d[0], current.key.gy + d[1], current.key.gz + d[2]);
                if (next.distanceSq(goalKey) > 1200) {
                    continue;
                }
                Vec3 curVec = current.key.toCenterVec();
                Vec3 nextVec = next.toCenterVec();
                if (isBlocked.test(next.toBlockPos()) || !hasClearLine(curVec, nextVec, isBlocked)) {
                    continue;
                }
                double stepCost = Math.sqrt(d[0] * d[0] + d[1] * d[1] + d[2] * d[2]);
                double tentativeG = curG + stepCost;
                if (tentativeG < gScore.getOrDefault(next, Double.POSITIVE_INFINITY)) {
                    cameFrom.put(next, current.key);
                    gScore.put(next, tentativeG);
                    // Weighted A* (1.35x heuristic) finds sleek, fast paths cleanly within budget
                    open.add(new Node(next, tentativeG + heuristic(next, goalKey) * 1.35));
                }
            }
        }
        return null;
    }

    private static List<Vec3> reconstruct(Map<GridKey, GridKey> cameFrom, GridKey endKey, Vec3 exactStart, Vec3 exactGoal) {
        List<Vec3> path = new ArrayList<>();
        path.add(exactGoal);
        GridKey cur = endKey;
        while (cur != null) {
            path.add(cur.toCenterVec());
            cur = cameFrom.get(cur);
        }
        path.add(exactStart);
        Collections.reverse(path);
        return path;
    }

    private static List<Vec3> simplifyWithStringPulling(List<Vec3> raw, Predicate<BlockPos> isBlocked) {
        if (raw.size() <= 2) {
            return raw;
        }
        List<Vec3> out = new ArrayList<>();
        int anchor = 0;
        out.add(raw.get(0));
        while (anchor < raw.size() - 1) {
            int furthest = anchor + 1;
            for (int probe = raw.size() - 1; probe > anchor + 1; probe--) {
                if (hasClearLine(raw.get(anchor), raw.get(probe), isBlocked)) {
                    furthest = probe;
                    break;
                }
            }
            out.add(raw.get(furthest));
            anchor = furthest;
        }
        return out;
    }

    private static GridKey snapToGrid(Vec3 v) {
        return new GridKey(
                (int) Math.floor(v.x / GRID_STEP),
                (int) Math.floor(v.y / GRID_STEP),
                (int) Math.floor(v.z / GRID_STEP)
        );
    }

    private static double heuristic(GridKey a, GridKey b) {
        double dx = a.gx - b.gx;
        double dy = a.gy - b.gy;
        double dz = a.gz - b.gz;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    private static int[][] buildDirections() {
        List<int[]> list = new ArrayList<>(26);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) continue;
                    list.add(new int[]{dx, dy, dz});
                }
            }
        }
        return list.toArray(new int[0][]);
    }

    private record GridKey(int gx, int gy, int gz) {
        BlockPos toBlockPos() {
            return new BlockPos(gx * GRID_STEP, gy * GRID_STEP, gz * GRID_STEP);
        }

        Vec3 toCenterVec() {
            return new Vec3(gx * GRID_STEP + 0.5, gy * GRID_STEP + 0.5, gz * GRID_STEP + 0.5);
        }

        int distanceSq(GridKey o) {
            int dx = gx - o.gx;
            int dy = gy - o.gy;
            int dz = gz - o.gz;
            return dx * dx + dy * dy + dz * dz;
        }
    }

    private record Node(GridKey key, double f) {}
}
