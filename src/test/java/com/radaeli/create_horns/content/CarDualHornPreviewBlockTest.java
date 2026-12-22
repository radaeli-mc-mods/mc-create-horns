package com.radaeli.create_horns.content;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import com.radaeli.create_horns.api.HornPhase;
import com.radaeli.create_horns.client.anim.CarDualHornAnimator;
import com.radaeli.create_horns.client.anim.EnvelopeProgress;
import com.radaeli.create_horns.registry.HornDefinitions;
import com.radaeli.create_horns.registry.ModBlocks;

import static org.junit.jupiter.api.Assertions.*;

class CarDualHornPreviewBlockTest {
    private static Vec3 world(Direction facing, double x, double y, double z) {
        Vec3 front = Vec3.atLowerCornerOf(facing.getNormal());
        Vec3 right = facing.getAxis().isVertical() ? new Vec3(1, 0, 0) : Vec3.atLowerCornerOf(facing.getClockWise().getNormal());
        return new Vec3(.5, .5, .5).add(right.scale((x - 8) / 16))
                .add(right.cross(front).scale((y - 8) / 16)).add(front.scale((8 - z) / 16));
    }

    private static Vec3 world(Direction facing, JsonArray point) {
        return world(facing, point.get(0).getAsDouble(), point.get(1).getAsDouble(), point.get(2).getAsDouble());
    }

    private static Map<String, AABB> mesh(Direction facing, String... parts) throws IOException {
        Map<String, AABB> boxes = new LinkedHashMap<>();
        for (String part : parts) {
            String path = "/assets/create_horns/models/block/new_car_dual_horn/" + part + ".json";
            try (var stream = CarDualHornPreviewBlockTest.class.getResourceAsStream(path)) {
                assertNotNull(stream, path);
                var json = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
                for (var element : json.getAsJsonArray("elements")) {
                    var cube = element.getAsJsonObject();
                    assertFalse(cube.has("rotation"));
                    var bounds = new AABB(world(facing, cube.getAsJsonArray("from")), world(facing, cube.getAsJsonArray("to")));
                    assertNull(boxes.put(cube.get("name").getAsString(), bounds));
                }
            }
        }
        return boxes;
    }

    @Test
    void fixedSupportExtendsInsideBothMovingArmsThroughoutTheStroke() throws IOException {
        var fixed = mesh(Direction.NORTH, "block");
        var axle = fixed.get("fork_axle");
        assertNotNull(axle);
        assertTrue(axle.intersects(fixed.get("y_stem")));
        var animator = new CarDualHornAnimator();
        var env = new EnvelopeProgress();
        var arms = mesh(Direction.NORTH, "shell_low", "shell_high");
        // A witness point inside each rotating arm must stay inside the fixed axle.
        for (int tick = 0; tick < 64; tick++) {
            env.phase = tick < 5 ? HornPhase.ATTACK : tick < 45 ? HornPhase.SUSTAIN : tick < 53 ? HornPhase.RELEASE : HornPhase.IDLE;
            env.envelope = Math.min(1f, Math.max(0f, (53 - tick) / 8f));
            animator.tick(env);
            for (float partial : new float[]{0, .25f, .5f, .75f}) {
                env.seconds = (tick + partial) / 20f;
                var pose = animator.pose(env, partial);
                for (int i = 0; i < pose.length; i++) {
                    boolean low = i == CarDualHornAnimator.SHELL_LOW;
                    var point = new Vector3f(low ? 6.5f : 9.5f, 6, 12).div(16);
                    var arm = arms.get(low ? "y_arm_low" : "y_arm_high");
                    assertTrue(arm.contains(point.x, point.y, point.z));
                    pose[i].transformPosition(point);
                    assertTrue(axle.contains(point.x, point.y, point.z), "Lost contact at tick " + tick);
                }
            }
        }
    }

    @ParameterizedTest
    @EnumSource(Direction.class)
    void outlineMatchesPartialsAndItemWithoutChangingCollision(Direction facing) throws IOException {
        var boxes = mesh(facing, "block", "shell_low", "shell_high");
        assertEquals(boxes, mesh(facing, "item"));
        var expected = Shapes.empty();
        for (var box : boxes.values()) expected = Shapes.or(expected, Shapes.create(box));
        var state = ModBlocks.all().get(ModBlocks.NEW_CAR_DUAL_HORN).get().defaultBlockState().setValue(HornBlock.FACING, facing);
        assertSame(HornDefinitions.CAR_DUAL_HORN, ((HornBlock) state.getBlock()).hornDefinition());
        var original = ModBlocks.get(HornDefinitions.CAR_DUAL_HORN).defaultBlockState().setValue(HornBlock.FACING, facing);
        var level = EmptyBlockGetter.INSTANCE;
        assertFalse(Shapes.joinIsNotEmpty(original.getCollisionShape(level, BlockPos.ZERO),
                state.getCollisionShape(level, BlockPos.ZERO), BooleanOp.NOT_SAME), "Collision changed");
        assertFalse(Shapes.joinIsNotEmpty(expected, state.getShape(level, BlockPos.ZERO), BooleanOp.NOT_SAME), "Outline differs from mesh");
    }

    @ParameterizedTest
    @EnumSource(Direction.class)
    void raysMissAirAndReachBothThroatsRimsAndSupport(Direction facing) {
        var state = ModBlocks.all().get(ModBlocks.NEW_CAR_DUAL_HORN).get().defaultBlockState().setValue(HornBlock.FACING, facing);
        var outline = state.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
        for (double[] gap : new double[][]{{8, 10.72}, {12, 4}, {15.5, 7}})
            assertNull(outline.clip(world(facing, gap[0], gap[1], -2), world(facing, gap[0], gap[1], 18), BlockPos.ZERO));
        for (double[] p : new double[][]{{3.5, 7, 6}, {12, 7.5, 7}, {1.5, 7, 4}, {13.5, 7.5, 5},
                {8, 6, 11}, {8, 8, 13}, {8, 3.5, 15}}) {
            var hit = outline.clip(world(facing, p[0], p[1], -2), world(facing, p[0], p[1], 18), BlockPos.ZERO);
            assertNotNull(hit);
            assertEquals(0, hit.getLocation().distanceTo(world(facing, p[0], p[1], p[2])), 1e-7);
        }
    }
}
