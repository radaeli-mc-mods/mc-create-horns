package com.radaeli.create_horns.content;

import java.util.EnumMap;
import java.util.Map;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Rotates a north-facing shape to every direction, matching the blockstate rotations
 * (east y=90, south y=180, west y=270, up x=270, down x=90).
 */
public final class HornShapes {
    private HornShapes() {}

    public static Map<Direction, VoxelShape> allDirections(VoxelShape north) {
        Map<Direction, VoxelShape> map = new EnumMap<>(Direction.class);
        for (Direction dir : Direction.values()) map.put(dir, rotate(north, dir));
        return map;
    }

    /** By heading, then by facing: on a floor or ceiling the horn also turns around the vertical axis. */
    public static Map<Direction, Map<Direction, VoxelShape>> allHeadings(VoxelShape north) {
        Map<Direction, Map<Direction, VoxelShape>> map = new EnumMap<>(Direction.class);
        for (Direction heading : Direction.Plane.HORIZONTAL) {
            Map<Direction, VoxelShape> shapes = allDirections(north);
            for (Direction facing : Direction.Plane.VERTICAL) shapes.put(facing, rotate(shapes.get(facing), heading));
            map.put(heading, shapes);
        }
        return map;
    }

    public static VoxelShape rotate(VoxelShape north, Direction facing) {
        if (facing == Direction.NORTH) return north;
        VoxelShape result = Shapes.empty();
        for (AABB box : north.toAabbs()) {
            double[] a = transform(box.minX, box.minY, box.minZ, facing);
            double[] b = transform(box.maxX, box.maxY, box.maxZ, facing);
            result = Shapes.or(result, Shapes.box(
                    Math.min(a[0], b[0]), Math.min(a[1], b[1]), Math.min(a[2], b[2]),
                    Math.max(a[0], b[0]), Math.max(a[1], b[1]), Math.max(a[2], b[2])));
        }
        result = result.optimize();
        return north instanceof DrawnShape drawn ? drawn.facing(result, facing) : result;
    }

    static double[] transform(double x, double y, double z, Direction facing) {
        return switch (facing) {
            case NORTH -> new double[] {x, y, z};
            case EAST -> new double[] {1 - z, y, x};
            case SOUTH -> new double[] {1 - x, y, 1 - z};
            case WEST -> new double[] {z, y, 1 - x};
            case UP -> new double[] {x, 1 - z, y};
            case DOWN -> new double[] {x, z, 1 - y};
        };
    }
}
