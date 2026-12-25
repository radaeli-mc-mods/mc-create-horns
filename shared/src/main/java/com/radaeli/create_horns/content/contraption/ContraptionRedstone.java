package com.radaeli.create_horns.content.contraption;

import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;

import com.radaeli.create_horns.content.LargeHornBlock;

/**
 * Redstone as far as Create supports it inside a moving contraption: there is no live redstone network on a
 * contraption, but blocks whose output only depends on their own state are kept up to date in the contraption
 * (levers toggled with a click, Redstone Contacts passing another contact, redstone blocks, torches). A horn
 * counts as powered when a neighbouring captured block emits a signal towards it.
 */
final class ContraptionRedstone {
    private ContraptionRedstone() {}

    static boolean hasSignal(Map<BlockPos, StructureBlockInfo> blocks, BlockPos localPos, BlockState state) {
        if (signalAround(blocks, localPos)) return true;
        if (state.getBlock() instanceof LargeHornBlock) {
            return signalAround(blocks, LargeHornBlock.partnerPos(localPos, state));
        }
        return false;
    }

    private static boolean signalAround(Map<BlockPos, StructureBlockInfo> blocks, BlockPos pos) {
        for (Direction direction : Direction.values()) {
            BlockPos neighbourPos = pos.relative(direction);
            StructureBlockInfo neighbour = blocks.get(neighbourPos);
            if (neighbour == null) continue;
            BlockState neighbourState = neighbour.state();
            if (!neighbourState.isSignalSource()) continue;
            try {
                // Same query as Level#hasNeighborSignal, against the captured state only.
                if (neighbourState.getSignal(EmptyBlockGetter.INSTANCE, neighbourPos, direction) > 0) return true;
            } catch (RuntimeException ignored) {
                // A signal source that needs a real level around it: not supported on contraptions.
            }
        }
        return false;
    }
}
