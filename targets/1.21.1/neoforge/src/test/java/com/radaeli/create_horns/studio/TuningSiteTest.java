package com.radaeli.create_horns.studio;

import java.util.List;

import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.simibubi.create.AllBlocks;

import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornRegistry;
import com.radaeli.create_horns.content.HornBlockEntity;
import com.radaeli.create_horns.showcase.TuningSite;
import com.radaeli.create_horns.testutil.ConfigTestSupport;
import com.radaeli.create_horns.testutil.TestWorldHarness;

import static org.junit.jupiter.api.Assertions.*;

class TuningSiteTest {
    @AfterEach
    void reset() {
        TestWorldHarness.resetGlobalState();
        ConfigTestSupport.resetAll();
    }

    @Test
    @DisplayName("/showcase tuning has every horn of the catalog, each with its own analog lever")
    void everyHornHasALever() {
        var level = new TestWorldHarness().level();
        TuningSite.build(level);
        TuningSite.build(level);
        List<HornDefinition> horns = List.copyOf(HornRegistry.catalog());
        for (int i = 0; i < horns.size(); i++) {
            var support = TuningSite.support(i);
            var be = assertInstanceOf(HornBlockEntity.class, level.getBlockEntity(support.above()), horns.get(i).name());
            assertSame(horns.get(i), be.definition());
            var lever = level.getBlockState(support.relative(TuningSite.facing(i).getCounterClockWise()));
            assertTrue(AllBlocks.ANALOG_LEVER.has(lever), horns.get(i).name());
            assertEquals(TuningSite.facing(i).getCounterClockWise(), lever.getValue(BlockStateProperties.HORIZONTAL_FACING));
        }
    }
}
