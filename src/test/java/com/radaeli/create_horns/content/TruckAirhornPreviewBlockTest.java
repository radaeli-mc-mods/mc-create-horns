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

class TruckAirhornPreviewBlockTest {
    @AfterEach
    void reset() {
        TestWorldHarness.resetGlobalState();
        ConfigTestSupport.resetAll();
    }

    @ParameterizedTest
    @EnumSource(Direction.class)
    void gapReachesDistributorAndCapsAndHingesFollowTheStagger(Direction facing) {
        var level = EmptyBlockGetter.INSTANCE;
        var original = ModBlocks.get(HornDefinitions.TRUCK_AIRHORN).defaultBlockState().setValue(HornBlock.FACING, facing);
        var preview = ModBlocks.all().get(ModBlocks.NEW_TRUCK_AIRHORN).get().defaultBlockState().setValue(HornBlock.FACING, facing);
        assertFalse(Shapes.joinIsNotEmpty(original.getCollisionShape(level, BlockPos.ZERO),
                preview.getCollisionShape(level, BlockPos.ZERO), BooleanOp.NOT_SAME));
        var outline = preview.getShape(level, BlockPos.ZERO);
        var start = world(facing, 8, 18, 5);
        var end = world(facing, 8, -2, 5);
        assertNotNull(original.getShape(level, BlockPos.ZERO).clip(start, end, BlockPos.ZERO));
        assertNull(outline.clip(start, end, BlockPos.ZERO));

        // Centre gap, closed caps, two hinge knuckles, valve, inlet and exposed plate.
        for (var point : new double[][]{{8, 10, 12}, {4, 10, 0}, {12, 10, 3}, {2, 13.5, 0},
                {14, 13.5, 3}, {8, 14.5, 13}, {8, 2.5, 12}, {1.5, 5, 15}}) {
            var hit = outline.clip(world(facing, point[0], point[1], -2), world(facing, point[0], point[1], 18), BlockPos.ZERO);
            assertNotNull(hit);
            assertEquals(facing, hit.getDirection());
            assertEquals(0, hit.getLocation().distanceTo(world(facing, point[0], point[1], point[2])), 1e-7);
        }
    }
}
