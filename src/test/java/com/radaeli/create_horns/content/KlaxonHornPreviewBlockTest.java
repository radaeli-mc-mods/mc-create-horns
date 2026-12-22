package com.radaeli.create_horns.content;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import com.radaeli.create_horns.registry.HornDefinitions;
import com.radaeli.create_horns.registry.ModBlocks;
import com.radaeli.create_horns.testutil.ConfigTestSupport;
import com.radaeli.create_horns.testutil.TestWorldHarness;

import static org.junit.jupiter.api.Assertions.*;

class KlaxonHornPreviewBlockTest {
    @AfterEach
    void reset() {
        TestWorldHarness.resetGlobalState();
        ConfigTestSupport.resetAll();
    }

    private static Vec3 world(Direction facing, double x, double y, double z) {
        Vec3 front = Vec3.atLowerCornerOf(facing.getNormal());
        Vec3 right = facing.getAxis().isVertical() ? new Vec3(1, 0, 0) : Vec3.atLowerCornerOf(facing.getClockWise().getNormal());
        return new Vec3(.5, .5, .5).add(right.scale((x - 8) / 16))
                .add(right.cross(front).scale((y - 8) / 16)).add(front.scale((8 - z) / 16));
    }

    @ParameterizedTest
    @EnumSource(Direction.class)
    void raysReachTheRecessedMouthAndPlateAndMissTheGapUnderTheCone(Direction facing) {
        var level = EmptyBlockGetter.INSTANCE;
        var original = ModBlocks.get(HornDefinitions.KLAXON_HORN).defaultBlockState().setValue(HornBlock.FACING, facing);
        var preview = ModBlocks.all().get(ModBlocks.NEW_KLAXON_HORN).get().defaultBlockState().setValue(HornBlock.FACING, facing);
        assertSame(HornDefinitions.KLAXON_HORN, ((HornBlock) preview.getBlock()).hornDefinition());
        assertFalse(Shapes.joinIsNotEmpty(original.getCollisionShape(level, BlockPos.ZERO),
                preview.getCollisionShape(level, BlockPos.ZERO), BooleanOp.NOT_SAME));
        var outline = preview.getShape(level, BlockPos.ZERO);
        Vec3 start = world(facing, 18, 3.2, 6.336);
        Vec3 end = world(facing, -2, 3.2, 6.336);
        assertNotNull(original.getShape(level, BlockPos.ZERO).clip(start, end, BlockPos.ZERO));
        assertNull(outline.clip(start, end, BlockPos.ZERO));
        for (double[] point : new double[][]{{8, 11.5, 2}, {8, 8, 4}, {8, 3.2, 15}, {8, 13.5, 13}}) {
            var hit = outline.clip(world(facing, point[0], point[1], -2), world(facing, point[0], point[1], 18), BlockPos.ZERO);
            assertNotNull(hit);
            assertEquals(facing, hit.getDirection());
            assertEquals(0, hit.getLocation().distanceTo(world(facing, point[0], point[1], point[2])), 1e-7);
        }
        for (double[] point : new double[][]{{12, 8, 12}, {9.5, 8, 8.5}, {9, 8, 7.5}, {11, 8, 4.5}}) {
            var hit = outline.clip(world(facing, 18, point[1], point[2]), world(facing, -2, point[1], point[2]), BlockPos.ZERO);
            assertNotNull(hit);
            assertEquals(0, hit.getLocation().distanceTo(world(facing, point[0], point[1], point[2])), 1e-7);
        }
    }

    private static Vec3 point(JsonArray p) {
        return new Vec3(p.get(0).getAsDouble(), p.get(1).getAsDouble(), p.get(2).getAsDouble());
    }

    private static Map<String, AABB> mesh(String... parts) throws IOException {
        Map<String, AABB> boxes = new HashMap<>();
        for (String part : parts) {
            String file = "/assets/create_horns/models/block/new_klaxon_horn/" + part + ".json";
            try (var stream = KlaxonHornPreviewBlockTest.class.getResourceAsStream(file)) {
                assertNotNull(stream, file);
                var json = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
                assertEquals("create_horns:block/new_klaxon_horn/atlas", json.getAsJsonObject("textures").get("0").getAsString());
                for (var element : json.getAsJsonArray("elements")) {
                    JsonObject cube = element.getAsJsonObject();
                    assertFalse(cube.has("rotation"));
                    var bounds = new AABB(point(cube.getAsJsonArray("from")), point(cube.getAsJsonArray("to")));
                    assertNull(boxes.put(cube.get("name").getAsString(), bounds));
                    for (var entry : cube.getAsJsonObject("faces").entrySet()) {
                        var uv = entry.getValue().getAsJsonObject().getAsJsonArray("uv");
                        var axis = Direction.byName(entry.getKey()).getAxis();
                        double width = axis == Direction.Axis.X ? bounds.getZsize() : bounds.getXsize();
                        double height = axis == Direction.Axis.Y ? bounds.getZsize() : bounds.getYsize();
                        assertEquals(width, 2 * (uv.get(2).getAsDouble() - uv.get(0).getAsDouble()));
                        assertEquals(height, 2 * (uv.get(3).getAsDouble() - uv.get(1).getAsDouble()));
                    }
                }
            }
        }
        return boxes;
    }

    @Test
    void fourBladesClearTheCageThroughoutRotationAndMatchTheItem() throws IOException {
        var boxes = mesh("block", "cone", "rotor");
        assertEquals(mesh("item"), boxes);
        var hub = boxes.get("rotor_hub");
        assertEquals(11, hub.minZ);
        assertEquals(13.5, hub.maxZ);
        assertEquals(hub.minZ, boxes.get("drum_front_mid").maxZ);
        assertEquals(hub.maxZ, boxes.get("drum_rear_mid").minZ);
        assertEquals(4, boxes.keySet().stream().filter(name -> name.startsWith("rotor_blade_")).count());
        double radius = Math.hypot(3.25, .5);
        for (String side : new String[]{"w", "e", "n", "s"}) {
            var blade = boxes.get("rotor_blade_" + side);
            assertEquals(.75, blade.minZ - hub.minZ);
            assertEquals(.75, hub.maxZ - blade.maxZ);
            assertEquals(radius, Math.hypot(Math.max(8 - blade.minX, blade.maxX - 8),
                    Math.max(8 - blade.minY, blade.maxY - 8)), 1e-7);
        }
        for (int i = 0; i < 4; i++) {
            var bar = boxes.get("cage_bar_" + i);
            assertEquals(hub.minZ, bar.minZ);
            assertEquals(hub.maxZ, bar.maxZ);
            double nearest = Math.hypot(Math.max(bar.minX - 8, 8 - bar.maxX), Math.max(bar.minY - 8, 8 - bar.maxY));
            assertTrue(nearest - radius > .24, "Insufficient radial clearance at bar " + i);
        }
    }
}
