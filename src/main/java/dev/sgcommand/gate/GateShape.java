package dev.sgcommand.gate;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Geometry of a Stargate. The controller block sits at the bottom-centre of a 7x7 ring that stands
 * upright, facing {@code facing}. Cells are addressed as (dx, dy): dx runs along the gate's
 * right-hand axis (-3..3) and dy upward from the controller (0..6).
 */
public final class GateShape {
    /** Height of the ring centre above the controller block's bottom face. */
    public static final double CENTER_Y = 3.5;
    /** Radius of the event horizon, in blocks. */
    public static final double HORIZON_RADIUS = 2.5;
    public static final double RING_INNER = 2.5;
    public static final double RING_OUTER = 3.5;

    /** Every ring cell, including the controller at (0, 0). 24 cells in an octagon-ish circle. */
    public static final List<int[]> RING;

    static {
        List<int[]> cells = new ArrayList<>();
        for (int dx = -3; dx <= 3; dx++) {
            for (int dy = 0; dy <= 6; dy++) {
                double dist = Math.sqrt(dx * dx + (dy - 3) * (dy - 3));
                if (dist >= 2.5 && dist <= 3.61) {
                    cells.add(new int[] {dx, dy});
                }
            }
        }
        RING = List.copyOf(cells);
    }

    private GateShape() {}

    public static BlockPos cellPos(BlockPos base, Direction facing, int dx, int dy) {
        return base.relative(facing.getClockWise(), dx).above(dy);
    }

    public static boolean isRingCell(BlockPos base, Direction facing, BlockPos pos) {
        for (int[] c : RING) {
            if (cellPos(base, facing, c[0], c[1]).equals(pos)) {
                return true;
            }
        }
        return false;
    }

    public static Vec3 center(BlockPos base) {
        return new Vec3(base.getX() + 0.5, base.getY() + CENTER_Y, base.getZ() + 0.5);
    }

    public static Vec3 forward(Direction facing) {
        return Vec3.atLowerCornerOf(facing.getNormal());
    }

    public static Vec3 right(Direction facing) {
        return Vec3.atLowerCornerOf(facing.getClockWise().getNormal());
    }

    /** Thin slab through the middle of the ring where entities are pulled into the wormhole. */
    public static AABB horizonBox(BlockPos base, Direction facing) {
        Vec3 c = center(base);
        Vec3 r = right(facing).scale(HORIZON_RADIUS);
        Vec3 f = forward(facing).scale(0.25);
        Vec3 up = new Vec3(0, HORIZON_RADIUS, 0);
        return new AABB(c.subtract(r).subtract(up).subtract(f), c.add(r).add(up).add(f));
    }

    /** Volume in front of the gate that the opening vortex ("kawoosh") sweeps through. */
    public static AABB kawooshBox(BlockPos base, Direction facing) {
        Vec3 c = center(base);
        Vec3 r = right(facing).scale(2.0);
        Vec3 up = new Vec3(0, 2.0, 0);
        Vec3 f = forward(facing).scale(4.0);
        return new AABB(c.subtract(r).subtract(up), c.add(r).add(up).add(f));
    }

    /** True if a point lies inside the ring's circle (ignoring depth). */
    public static boolean insideCircle(BlockPos base, Direction facing, Vec3 point, double radius) {
        Vec3 d = point.subtract(center(base));
        double lateral = d.dot(right(facing));
        return lateral * lateral + d.y * d.y <= radius * radius;
    }

    /** Where travellers step out: two blocks in front of the gate, standing on the ground. */
    public static Vec3 arrivalPoint(BlockPos base, Direction facing) {
        BlockPos front = base.relative(facing, 2);
        return new Vec3(front.getX() + 0.5, front.getY(), front.getZ() + 0.5);
    }
}
