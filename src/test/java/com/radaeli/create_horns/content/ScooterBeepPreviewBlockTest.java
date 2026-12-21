package com.radaeli.create_horns.content;

import javax.imageio.ImageIO;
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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import com.radaeli.create_horns.registry.HornDefinitions;
import com.radaeli.create_horns.registry.ModBlocks;

import static org.junit.jupiter.api.Assertions.*;

class ScooterBeepPreviewBlockTest {
    private static BlockState state(Direction facing) {
        return ModBlocks.all().get(ModBlocks.NEW_SCOOTER_BEEP).get().defaultBlockState()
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
    void selectionMatchesRestMeshAndCollisionRemainsOriginal(Direction facing) throws IOException {
        VoxelShape mesh = Shapes.empty();
        for (String part : new String[]{"block", "disc", "grille"}) {
            String file = "/assets/create_horns/models/block/new_scooter_beep/" + part + ".json";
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
        var original = ModBlocks.get(HornDefinitions.SCOOTER_BEEP).defaultBlockState().setValue(HornBlock.FACING, facing);
        assertSame(HornDefinitions.SCOOTER_BEEP, ((HornBlock) state.getBlock()).hornDefinition());
        var expected = original.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
        assertFalse(Shapes.joinIsNotEmpty(expected, collision, BooleanOp.NOT_SAME), "Collision changed");
    }

    @ParameterizedTest
    @EnumSource(Direction.class)
    void raysReachCapSlotsRimStemAndPlateButMissTheSpaceUnderDisc(Direction facing) {
        var shape = state(facing).getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
        for (double[] point : new double[][]{{8, 9, 7}, {8, 10.5, 8.1875}, {5.5, 9, 8},
                {8, 5, 12}, {6.5, 4.5, 15}}) {
            var hit = shape.clip(world(facing, point[0], point[1], -2), world(facing, point[0], point[1], 18), BlockPos.ZERO);
            assertNotNull(hit);
            assertEquals(facing, hit.getDirection());
            assertEquals(0, hit.getLocation().distanceTo(world(facing, point[0], point[1], point[2])), 1e-7);
        }
        for (double[] gap : new double[][]{{5, 9}, {4, 11.5}, {11.5, 14}, {7.5, 7.5}}) {
            assertNull(shape.clip(world(facing, -2, gap[0], gap[1]), world(facing, 18, gap[0], gap[1]), BlockPos.ZERO));
        }
    }

    @Test
    void bothExposedRowsHaveDarkSlotsOutsideTheCap() throws IOException {
        String assets = "/assets/create_horns/";
        try (var model = getClass().getResourceAsStream(assets + "models/block/new_scooter_beep/grille.json");
             var texture = getClass().getResourceAsStream(assets + "textures/block/new_scooter_beep/atlas.png")) {
            assertNotNull(model);
            assertNotNull(texture);
            var parts = JsonParser.parseReader(new InputStreamReader(model, StandardCharsets.UTF_8))
                    .getAsJsonObject().getAsJsonArray("elements");
            var uv = parts.get(0).getAsJsonObject().getAsJsonObject("faces").getAsJsonObject("north").getAsJsonArray("uv");
            var atlas = ImageIO.read(texture);
            int x = Math.round(uv.get(0).getAsFloat() * atlas.getWidth() / 16);
            int y = Math.round(uv.get(1).getAsFloat() * atlas.getHeight() / 16);
            for (int row : new int[]{y, y + 3}) {
                for (int column : new int[]{x + 1, x + 2}) {
                    int slot = (atlas.getRGB(column, row) >> 8) & 255;
                    for (int edge : new int[]{x, x + 3})
                        assertTrue(slot + 30 < ((atlas.getRGB(edge, row) >> 8) & 255), "Slot lost its contrast");
                }
            }
        }
    }
}
