package com.radaeli.create_horns.content;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import com.radaeli.create_horns.registry.HornDefinitions;
import com.radaeli.create_horns.registry.ModBlocks;
import com.radaeli.create_horns.testutil.ConfigTestSupport;
import com.radaeli.create_horns.testutil.TestWorldHarness;

import static com.radaeli.create_horns.content.PreviewShapeTestSupport.world;
import static org.junit.jupiter.api.Assertions.*;

class BrassBuglePreviewBlockTest {
    @AfterEach
    void reset() {
        TestWorldHarness.resetGlobalState();
        ConfigTestSupport.resetAll();
    }

    @ParameterizedTest
    @EnumSource(Direction.class)
    void loopStaysOpenAndTheValveAndRecessedBellAreSelectable(Direction facing) {
        var level = EmptyBlockGetter.INSTANCE;
        var original = ModBlocks.get(HornDefinitions.BRASS_BUGLE).defaultBlockState().setValue(HornBlock.FACING, facing);
        var preview = ModBlocks.all().get(ModBlocks.NEW_BRASS_BUGLE).get().defaultBlockState().setValue(HornBlock.FACING, facing);
        assertFalse(Shapes.joinIsNotEmpty(original.getCollisionShape(level, BlockPos.ZERO),
                preview.getCollisionShape(level, BlockPos.ZERO), BooleanOp.NOT_SAME));
        var outline = preview.getShape(level, BlockPos.ZERO);
        var start = world(facing, 18, 7, 9);
        var end = world(facing, -2, 7, 9);
        assertNotNull(original.getShape(level, BlockPos.ZERO).clip(start, end, BlockPos.ZERO));
        assertNull(outline.clip(start, end, BlockPos.ZERO));

        // Raised ferrule, bare upper pipe, valve handle and wall bracket.
        for (var point : new double[][]{{9.5, 4, 9}, {9, 10, 8.25}, {12.5, 10, 9}, {11, 7, 15.5}}) {
            var hit = outline.clip(world(facing, 18, point[1], point[2]), world(facing, -2, point[1], point[2]), BlockPos.ZERO);
            assertNotNull(hit);
            assertEquals(0, hit.getLocation().distanceTo(world(facing, point[0], point[1], point[2])), 1e-7);
        }
        for (var point : new double[][]{{8, 13.5, 1}, {8, 10, 3}, {8, .5, 12.5}}) {
            var hit = outline.clip(world(facing, point[0], point[1], -2), world(facing, point[0], point[1], 18), BlockPos.ZERO);
            assertNotNull(hit);
            assertEquals(facing, hit.getDirection());
            assertEquals(0, hit.getLocation().distanceTo(world(facing, point[0], point[1], point[2])), 1e-7);
        }
    }
}
