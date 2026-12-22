package com.radaeli.create_horns.content;

import com.google.gson.JsonArray;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;

import static org.junit.jupiter.api.Assertions.assertFalse;

final class HornShapeTestSupport {
    private HornShapeTestSupport() {}

    // Independent of HornShapes: build a local basis from the direction of the mouth.
    // Map a north-facing model point in pixels to local block coordinates for a ray test.
    static Vec3 world(Direction facing, double x, double y, double z) {
        Vec3 front = Vec3.atLowerCornerOf(facing.getNormal());
        Vec3 right = facing.getAxis().isVertical() ? new Vec3(1, 0, 0) : Vec3.atLowerCornerOf(facing.getClockWise().getNormal());
        return new Vec3(.5, .5, .5).add(right.scale((x - 8) / 16))
                .add(right.cross(front).scale((y - 8) / 16)).add(front.scale((8 - z) / 16));
    }

    static Vec3 world(Direction facing, JsonArray point) {
        return world(facing, point.get(0).getAsDouble(), point.get(1).getAsDouble(), point.get(2).getAsDouble());
    }

    // Boxes hold {x1, y1, z1, x2, y2, z2} in north-facing model pixels.
    static void assertCollision(BlockState state, Direction facing, double[]... boxes) {
        var expected = Shapes.empty();
        for (var b : boxes) {
            expected = Shapes.or(expected, Shapes.create(
                    new AABB(world(facing, b[0], b[1], b[2]), world(facing, b[3], b[4], b[5]))));
        }
        assertFalse(Shapes.joinIsNotEmpty(expected, state.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO),
                BooleanOp.NOT_SAME), "Collision changed");
    }
}
