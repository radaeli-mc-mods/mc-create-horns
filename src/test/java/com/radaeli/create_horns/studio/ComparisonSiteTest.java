package com.radaeli.create_horns.studio;

import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.radaeli.create_horns.content.HornBlock;
import com.radaeli.create_horns.content.HornPart;
import com.radaeli.create_horns.content.LargeHornBlock;
import com.radaeli.create_horns.showcase.ComparisonSite;
import com.radaeli.create_horns.showcase.ShowcaseScenes;
import com.radaeli.create_horns.testutil.ConfigTestSupport;
import com.radaeli.create_horns.testutil.TestWorldHarness;

import static org.junit.jupiter.api.Assertions.*;

class ComparisonSiteTest {
    @AfterEach
    void reset() {
        TestWorldHarness.resetGlobalState();
        ConfigTestSupport.resetAll();
    }

    @Test
    void rebuildRestoresBothRowsInCatalogOrderWithSupportedFacings() {
        var world = new TestWorldHarness();
        var level = world.level();
        ComparisonSite.build(level);
        world.setBlock(ComparisonSite.ORIGIN.offset(2, 2, 3), Blocks.AIR.defaultBlockState());
        ComparisonSite.build(level);

        int column = 0;
        int largeHorns = 0;
        for (var bay : ShowcaseScenes.BAYS) {
            if (bay.mountType() == ShowcaseScenes.MountType.LOGO_PEDESTAL) continue;
            boolean large = BuiltInRegistries.BLOCK.get(bay.hornId()) instanceof LargeHornBlock;
            if (large) largeHorns++;
            var base = ComparisonSite.ORIGIN.east(column++ * ComparisonSite.STRIDE);
            for (boolean wall : new boolean[]{true, false}) {
                var pos = wall ? base.offset(0, 4, 1) : base.offset(0, 2, 3);
                var state = level.getBlockState(pos);
                assertEquals(bay.hornId(), BuiltInRegistries.BLOCK.getKey(state.getBlock()));
                assertFalse(level.getBlockState(wall ? pos.north() : pos.below()).isAir());
                if (large) {
                    assertEquals(Direction.SOUTH, state.getValue(LargeHornBlock.FACING));
                    assertEquals(HornPart.BACK, state.getValue(LargeHornBlock.PART));
                    assertEquals(state.setValue(LargeHornBlock.PART, HornPart.FRONT), level.getBlockState(pos.south()));
                    assertFalse(level.getBlockState(pos.below()).isAir());
                    assertFalse(level.getBlockState(pos.south().below()).isAir());
                } else {
                    assertEquals(wall ? Direction.SOUTH : Direction.UP, state.getValue(HornBlock.FACING));
                }
            }
        }
        assertEquals(12, column);
        assertEquals(2, largeHorns);
    }
}
