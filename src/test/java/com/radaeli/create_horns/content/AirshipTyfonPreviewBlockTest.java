package com.radaeli.create_horns.content;

import java.io.IOException;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import org.joml.Vector3f;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import com.radaeli.create_horns.client.anim.AirshipTyfonAnimator;
import com.radaeli.create_horns.registry.HornDefinitions;
import com.radaeli.create_horns.registry.ModBlocks;
import com.radaeli.create_horns.testutil.ConfigTestSupport;
import com.radaeli.create_horns.testutil.TestWorldHarness;

import static com.radaeli.create_horns.content.PreviewShapeTestSupport.world;
import static com.radaeli.create_horns.content.TierFourPreviewTestSupport.*;
import static org.junit.jupiter.api.Assertions.*;

class AirshipTyfonPreviewBlockTest {
    @AfterEach
    void reset() {
        TestWorldHarness.resetGlobalState();
        ConfigTestSupport.resetAll();
    }

    @ParameterizedTest
    @EnumSource(value = Direction.class, names = {"NORTH", "EAST", "SOUTH", "WEST"})
    void separateMouthsLeaveAClearRayToTheTank(Direction facing) {
        var level = EmptyBlockGetter.INSTANCE;
        for (HornPart part : HornPart.values()) {
            var original = ModBlocks.get(HornDefinitions.AIRSHIP_TYFON).defaultBlockState()
                    .setValue(LargeHornBlock.FACING, facing).setValue(LargeHornBlock.PART, part);
            var preview = ModBlocks.all().get(ModBlocks.NEW_AIRSHIP_TYFON).get().defaultBlockState()
                    .setValue(LargeHornBlock.FACING, facing).setValue(LargeHornBlock.PART, part);
            assertFalse(Shapes.joinIsNotEmpty(original.getCollisionShape(level, BlockPos.ZERO),
                    preview.getCollisionShape(level, BlockPos.ZERO), BooleanOp.NOT_SAME));
            var outline = preview.getShape(level, BlockPos.ZERO);
            assertNull(outline.clip(world(facing, 1, 13.9, -2), world(facing, 1, 13.9, 18), BlockPos.ZERO));
            if (part == HornPart.FRONT) {
                var start = world(facing, 8, 9, -2);
                var end = world(facing, 8, 9, 18);
                assertNotNull(original.getShape(level, BlockPos.ZERO).clip(start, end, BlockPos.ZERO));
                assertNull(outline.clip(start, end, BlockPos.ZERO));
            }
            var hits = part == HornPart.FRONT
                    ? new double[][]{{1, 9, 0}, {7, 9, 0}, {9, 9, 0}, {15, 9, 0}, {4, 9, 2}, {12, 9, 2}, {4, 5, 6}}
                    : new double[][]{{8, 9, 2}, {4, 9, 0}, {12, 9, 0}, {14.75, 9, 5}, {.5, 9, 7}, {8, 15.5, 7}};
            for (var p : hits) {
                var hit = outline.clip(world(facing, p[0], p[1], -2), world(facing, p[0], p[1], 18), BlockPos.ZERO);
                assertNotNull(hit);
                assertEquals(0, hit.getLocation().distanceTo(world(facing, p[0], p[1], p[2])), 1e-7);
            }
        }
    }

    @Test
    void saddlesAndSlidingSocketsRemainEngagedDuringRecoilAndReturn() throws IOException {
        var old = mesh("airship_tyfon");
        var boxes = mesh("new_airship_tyfon");
        for (String side : new String[]{"left", "right"}) {
            String saddle = "cradle_saddle_" + side.charAt(0);
            String flare = side + "_flare_6";
            assertTrue(old.get(saddle).maxY < old.get(flare).minY);
            var seat = boxes.get(saddle);
            var bell = boxes.get(flare);
            var neck = boxes.get(side + "_neck");
            var socket = boxes.get("neck_" + side.charAt(0));
            cycle(new AirshipTyfonAnimator(), 9, poses -> {
                var pose = poses[side.equals("left") ? AirshipTyfonAnimator.BELL_LEFT : AirshipTyfonAnimator.BELL_RIGHT];
                for (double z : new double[]{bell.minZ, bell.maxZ}) {
                    var edge = pose.transformPosition(new Vector3f(0, (float) bell.minY, (float) z).div(16)).mul(16);
                    assertTrue(edge.y < seat.maxY);
                    assertTrue(z == bell.minZ ? edge.z < seat.minZ : edge.z > seat.maxZ);
                }
                for (double y : new double[]{neck.minY, neck.maxY}) {
                    var tip = pose.transformPosition(new Vector3f((float) neck.minX, (float) y, (float) neck.maxZ).div(16)).mul(16);
                    assertTrue(tip.z > socket.minZ && tip.z < socket.maxZ);
                    assertTrue(tip.y > socket.minY && tip.y < socket.maxY && tip.x > socket.minX);
                }
            });
        }
    }
}
