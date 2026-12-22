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

import com.radaeli.create_horns.client.anim.SubmarineKlaxonAnimator;
import com.radaeli.create_horns.registry.HornDefinitions;
import com.radaeli.create_horns.registry.ModBlocks;
import com.radaeli.create_horns.testutil.ConfigTestSupport;
import com.radaeli.create_horns.testutil.TestWorldHarness;

import static com.radaeli.create_horns.content.PreviewShapeTestSupport.world;
import static com.radaeli.create_horns.content.TierFourPreviewTestSupport.*;
import static org.junit.jupiter.api.Assertions.*;

class SubmarineKlaxonPreviewBlockTest {
    @AfterEach
    void reset() {
        TestWorldHarness.resetGlobalState();
        ConfigTestSupport.resetAll();
    }

    @ParameterizedTest
    @EnumSource(Direction.class)
    void raysDistinguishBeaconGuardAndClosedBlades(Direction facing) {
        var level = EmptyBlockGetter.INSTANCE;
        var original = ModBlocks.get(HornDefinitions.SUBMARINE_KLAXON).defaultBlockState().setValue(HornBlock.FACING, facing);
        var preview = ModBlocks.all().get(ModBlocks.NEW_SUBMARINE_KLAXON).get().defaultBlockState().setValue(HornBlock.FACING, facing);
        assertFalse(Shapes.joinIsNotEmpty(original.getCollisionShape(level, BlockPos.ZERO),
                preview.getCollisionShape(level, BlockPos.ZERO), BooleanOp.NOT_SAME));
        var outline = preview.getShape(level, BlockPos.ZERO);
        var start = world(facing, 3, 14, -2);
        var end = world(facing, 3, 14, 18);
        assertNotNull(original.getShape(level, BlockPos.ZERO).clip(start, end, BlockPos.ZERO));
        assertNull(outline.clip(start, end, BlockPos.ZERO));
        for (var p : new double[][]{{8, 6.5, 3}, {6, 6.5, 0}, {10, 6.5, 0}, {5.5, 15.5, 6}, {1.25, 6, 14}}) {
            var hit = outline.clip(world(facing, p[0], p[1], -2), world(facing, p[0], p[1], 18), BlockPos.ZERO);
            assertNotNull(hit);
            assertEquals(0, hit.getLocation().distanceTo(world(facing, p[0], p[1], p[2])), 1e-7);
        }
    }

    @Test
    void guardsClearAllThreeBladesIncludingSpringOvershoot() throws IOException {
        var old = mesh("submarine_klaxon");
        var boxes = mesh("new_submarine_klaxon");
        var animator = new SubmarineKlaxonAnimator();
        for (int i = 1; i <= 2; i++) {
            String guard = "cage_guard_" + i;
            double angle = Math.toRadians(50);
            assertTrue(3.5 - 2 * Math.sin(angle) - .5 * Math.cos(angle) < old.get(guard).maxZ);
            cycle(new SubmarineKlaxonAnimator(), 10, poses -> {
                for (int blade = SubmarineKlaxonAnimator.LOUVER_TOP; blade <= SubmarineKlaxonAnimator.LOUVER_BOT; blade++) {
                    var b = boxes.get(animator.parts().get(blade).name() + "_blade");
                    var corner = new Vector3f(0, (float) b.minY, (float) b.minZ).div(16);
                    assertTrue(poses[blade].transformPosition(corner).z * 16 > boxes.get(guard).maxZ);
                }
            });
        }
    }

    @Test
    void capCoversEveryPostAndLampClearsTheCorners() throws IOException {
        var old = mesh("submarine_klaxon");
        var boxes = mesh("new_submarine_klaxon");
        var cap = boxes.get("beacon_cap");
        for (String corner : new String[]{"nw", "ne", "sw", "se"}) {
            var post = boxes.get("beacon_post_" + corner);
            var oldCap = old.get("beacon_cap");
            assertEquals(0, Math.min(post.maxX, oldCap.maxX) - Math.max(post.minX, oldCap.minX));
            assertEquals(post.maxY, cap.minY);
            assertTrue(cap.minX <= post.minX && cap.maxX >= post.maxX && cap.minZ <= post.minZ && cap.maxZ >= post.maxZ);
            double radius = Math.hypot(Math.min(Math.abs(post.minX - 8), Math.abs(post.maxX - 8)),
                    Math.min(Math.abs(post.minZ - 9), Math.abs(post.maxZ - 9)));
            for (String piece : new String[]{"lamp_core", "lamp_reflector"}) {
                var lamp = boxes.get(piece);
                assertTrue(Math.hypot(lamp.maxX - 8, lamp.maxZ - 9) < radius);
                assertTrue(lamp.minY >= post.minY && lamp.maxY <= post.maxY);
            }
        }
    }
}
