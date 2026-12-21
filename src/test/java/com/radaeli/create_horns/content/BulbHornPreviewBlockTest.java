package com.radaeli.create_horns.content;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import com.radaeli.create_horns.registry.ModBlocks;

import static org.junit.jupiter.api.Assertions.*;

class BulbHornPreviewBlockTest {
    private static BlockState state(Direction facing) {
        return ModBlocks.all().get(ModBlocks.NEW_BULB_HORN).get().defaultBlockState()
                .setValue(HornBlock.FACING, facing);
    }

    // Independent of HornShapes: build a local basis from the direction of the mouth.
    private static Vec3 world(Direction facing, double x, double y, double z) {
        Vec3 front = Vec3.atLowerCornerOf(facing.getNormal());
        Vec3 right = facing.getAxis().isVertical() ? new Vec3(1, 0, 0) : Vec3.atLowerCornerOf(facing.getClockWise().getNormal());
        return new Vec3(.5, .5, .5).add(right.scale((x - 8) / 16))
                .add(right.cross(front).scale((y - 8) / 16)).add(front.scale((8 - z) / 16));
    }

    private static Vec3 world(Direction facing, JsonArray point) {
        return world(facing, point.get(0).getAsDouble(), point.get(1).getAsDouble(), point.get(2).getAsDouble());
    }

    @ParameterizedTest
    @EnumSource(Direction.class)
    void selectionAndCollisionMatchEveryRestVolume(Direction facing) throws IOException {
        VoxelShape mesh = Shapes.empty();
        for (String part : new String[]{"block", "horn", "bulb"}) {
            String file = "/assets/create_horns/models/block/new_bulb_horn/" + part + ".json";
            try (var stream = getClass().getResourceAsStream(file)) {
                assertNotNull(stream, file);
                var json = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
                for (var element : json.getAsJsonObject().getAsJsonArray("elements")) {
                    var cube = element.getAsJsonObject();
                    assertFalse(cube.has("rotation"), "Update bounds for rotated elements");
                    var bounds = new AABB(world(facing, cube.getAsJsonArray("from")), world(facing, cube.getAsJsonArray("to")));
                    mesh = Shapes.or(mesh, Shapes.create(bounds));
                }
            }
        }
        var state = state(facing);
        var outline = state.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
        var collision = state.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
        assertFalse(Shapes.joinIsNotEmpty(mesh, outline, BooleanOp.NOT_SAME), "Selection differs from mesh");
        assertFalse(Shapes.joinIsNotEmpty(mesh, collision, BooleanOp.NOT_SAME), "Collision differs from mesh");
    }

    @ParameterizedTest
    @EnumSource(Direction.class)
    void raysReachRecessedMouthAndPassThroughGaps(Direction facing) {
        var shape = state(facing).getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
        for (double[] point : new double[][]{{8, 9, 4}, {5.5, 9, 2}, {8, 5.5, 8}, {6.5, 4.5, 15}}) {
            var hit = shape.clip(world(facing, point[0], point[1], -2), world(facing, point[0], point[1], 18), BlockPos.ZERO);
            assertNotNull(hit);
            assertEquals(facing, hit.getDirection());
            assertEquals(0, hit.getLocation().distanceTo(world(facing, point[0], point[1], point[2])), 1e-7);
        }
        for (double[] gap : new double[][]{{5, 3}, {6.25, 13}, {11, 7}, {7, 10}}) {
            assertNull(shape.clip(world(facing, -2, gap[0], gap[1]), world(facing, 18, gap[0], gap[1]), BlockPos.ZERO));
        }
    }
}
