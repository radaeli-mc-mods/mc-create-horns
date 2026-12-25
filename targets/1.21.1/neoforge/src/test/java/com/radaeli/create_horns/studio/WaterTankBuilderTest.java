package com.radaeli.create_horns.studio;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.radaeli.create_horns.showcase.WaterTankBuilder;
import com.radaeli.create_horns.testutil.ConfigTestSupport;
import com.radaeli.create_horns.testutil.TestWorldHarness;

import static org.junit.jupiter.api.Assertions.assertTrue;

class WaterTankBuilderTest {
    @AfterEach
    void reset() {
        TestWorldHarness.resetGlobalState();
        ConfigTestSupport.resetAll();
    }

    @Test
    void buildsSixGlassFacesAndFillsTheEntireInteriorWithSourceWater() {
        var world = new TestWorldHarness();
        WaterTankBuilder.build(world.level());

        for (int y = -1; y <= 10; y++) {
            for (int z = -1; z <= 10; z++) {
                for (int x = -1; x <= 10; x++) {
                    var pos = WaterTankBuilder.ORIGIN.offset(x, y, z);
                    var state = world.level().getBlockState(pos);
                    if (x == -1 || x == 10 || y == -1 || y == 10 || z == -1 || z == 10) {
                        assertTrue(state.isAir(), pos::toString);
                    } else if (x == 0 || x == 9 || y == 0 || y == 9 || z == 0 || z == 9) {
                        assertTrue(state.is(Blocks.GLASS), pos::toString);
                    } else {
                        assertTrue(state.getFluidState().is(Fluids.WATER) && state.getFluidState().isSource(),
                                pos::toString);
                    }
                }
            }
        }
    }

    @Test
    void rebuildRepairsDamageAndPreservesAdjacentBlocks() {
        var world = new TestWorldHarness();
        var wall = WaterTankBuilder.ORIGIN.offset(0, 5, 5);
        var inside = wall.east();
        var outside = wall.west();
        WaterTankBuilder.build(world.level());
        world.setBlock(wall, Blocks.AIR.defaultBlockState());
        world.setBlock(inside, Blocks.STONE.defaultBlockState());
        world.setBlock(outside, Blocks.STONE.defaultBlockState());

        WaterTankBuilder.build(world.level());

        assertTrue(world.level().getBlockState(wall).is(Blocks.GLASS));
        assertTrue(world.level().getBlockState(inside).is(Blocks.WATER));
        assertTrue(world.level().getBlockState(outside).is(Blocks.STONE));
    }
}
