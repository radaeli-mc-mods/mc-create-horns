package com.radaeli.create_horns.content.contraption;

import java.util.Map;
import com.radaeli.create_horns.content.*;
import com.simibubi.create.AllBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import org.junit.jupiter.api.Test;

import static com.radaeli.create_horns.registry.HornDefinitions.*;
import static org.junit.jupiter.api.Assertions.*;

class ContraptionRedstoneTest {
    @Test
    void capturedSignalsReachEitherHalf() {
        var back = BlockPos.ZERO;
        var state = BuiltInRegistries.BLOCK.get(SHIP_FOGHORN.id()).defaultBlockState().setValue(LargeHornBlock.PART, HornPart.BACK);
        var front = LargeHornBlock.partnerPos(back, state);
        assertFalse(ContraptionRedstone.hasSignal(Map.of(), back, state));
        var above = new StructureBlockInfo(back.above(), Blocks.REDSTONE_TORCH.defaultBlockState(), null);
        assertFalse(ContraptionRedstone.hasSignal(Map.of(back.above(), above), back, state));
        for (var pos : new BlockPos[]{back.east(), front.east()}) {
            for (var block : new net.minecraft.world.level.block.Block[]{Blocks.REDSTONE_BLOCK, Blocks.LEVER, Blocks.REDSTONE_TORCH, AllBlocks.REDSTONE_CONTACT.get()}) {
                var signal = block.defaultBlockState();
                if (block == AllBlocks.REDSTONE_CONTACT.get())
                    signal = signal.setValue(BlockStateProperties.FACING, net.minecraft.core.Direction.EAST);
                var prop = block == Blocks.REDSTONE_TORCH ? BlockStateProperties.LIT : BlockStateProperties.POWERED;
                if (signal.hasProperty(prop)) {
                    var off = new StructureBlockInfo(pos, signal.setValue(prop, false), null);
                    assertFalse(ContraptionRedstone.hasSignal(Map.of(pos, off), back, state), block.toString());
                    signal = signal.setValue(prop, true);
                }
                var on = new StructureBlockInfo(pos, signal, null);
                assertTrue(ContraptionRedstone.hasSignal(Map.of(pos, on), back, state), block.toString());
            }
        }
    }
}
