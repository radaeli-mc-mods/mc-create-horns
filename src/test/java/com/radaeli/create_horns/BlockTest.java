package com.radaeli.create_horns;

import com.radaeli.create_horns.api.*;
import com.radaeli.create_horns.content.*;
import com.radaeli.create_horns.server.HornService;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.material.Fluids;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static com.radaeli.create_horns.api.HornPhase.*;
import static com.radaeli.create_horns.registry.HornDefinitions.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BlockTest extends HornFixture {
    @Test
    void firstClickAndCooldown() {
        var be = placed(SCOOTER_BEEP);
        var player = mock(ServerPlayer.class);
        time = 100;
        assertTrue(be.click(player));
        assertEquals(ATTACK, HornService.phase(level, be.source()));
        HornService.stop(level, be.source());
        advance(3);
        be.click(player);
        assertEquals(IDLE, HornService.phase(level, be.source()));
        advance(1);
        be.click(player);
        assertEquals(ATTACK, HornService.phase(level, be.source()));
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 4, 5, 6})
    void pulseBoundary(int duration) {
        var be = placed(SCOOTER_BEEP);
        be.updateRedstone(true);
        advance(1);
        be.updateRedstone(true);
        advance(duration - 1);
        be.updateRedstone(false);
        advance(6 - duration);
        assertEquals(duration < 5 ? SUSTAIN : RELEASE, HornService.phase(level, be.source()));
    }

    @Test
    void tuningAndPowerSurviveReload() {
        var be = placed(SCOOTER_BEEP);
        for (int expected : new int[]{2, 0, 1, 2}) {
            be.cycleNote(null);
            assertEquals(expected, be.noteIndex());
            assertEquals(ATTACK, HornService.phase(level, be.source()));
        }
        be.updateRedstone(true);
        var data = be.saveWithoutMetadata(RegistryAccess.EMPTY);
        assertFalse(be.getUpdateTag(RegistryAccess.EMPTY).contains("Powered"));
        HornService.stop(level, be.source());
        var copy = placed(SCOOTER_BEEP);
        copy.loadWithComponents(data, RegistryAccess.EMPTY);
        copy.onLoad();
        assertEquals(2, copy.noteIndex());
        assertTrue(copy.isPowered());
        assertTrue(HornService.isHeld(level, copy.source()));
        copy.updateRedstone(false);
        assertFalse(HornService.isHeld(level, copy.source()));
        data.putBoolean("Powered", false);
        data.putInt("Note", 7);
        copy.loadWithComponents(data, RegistryAccess.EMPTY);
        assertEquals(1, copy.noteIndex());
        data.remove("Note");
        copy.loadWithComponents(data, RegistryAccess.EMPTY);
        assertEquals(SCOOTER_BEEP.defaultNote(), copy.noteIndex());
    }

    private BlockPlaceContext context() {
        var ctx = mock(BlockPlaceContext.class);
        when(ctx.getClickedPos()).thenReturn(BlockPos.ZERO);
        when(ctx.getLevel()).thenReturn(level);
        when(ctx.getItemInHand()).thenReturn(ItemStack.EMPTY);
        return ctx;
    }

    @Test
    void simplePlacement() {
        var ctx = context();
        for (var h : HornRegistry.all()) {
            if (h.multiblock() != HornMultiblock.SINGLE) continue;
            var block = BuiltInRegistries.BLOCK.get(h.id());
            for (var dir : Direction.values()) {
                when(ctx.getClickedFace()).thenReturn(dir);
                for (var fluid : new Fluid[]{Fluids.WATER, Fluids.EMPTY}) {
                    when(level.getFluidState(BlockPos.ZERO)).thenReturn(fluid.defaultFluidState());
                    var state = block.getStateForPlacement(ctx);
                    assertEquals(dir, state.getValue(HornBlock.FACING));
                    assertEquals(fluid, state.getFluidState().getType());
                    assertFalse(state.getShape(level, BlockPos.ZERO).isEmpty());
                    assertFalse(state.getCollisionShape(level, BlockPos.ZERO).isEmpty());
                }
            }
        }
    }

    @Test
    void largePlacementAndSharedPower() {
        var ctx = context();
        var border = mock(WorldBorder.class);
        when(level.getWorldBorder()).thenReturn(border);
        for (var h : new HornDefinition[]{SHIP_FOGHORN, AIRSHIP_TYFON}) {
            var block = BuiltInRegistries.BLOCK.get(h.id());
            for (var dir : Direction.Plane.HORIZONTAL) {
                var back = BlockPos.ZERO;
                var front = back.relative(dir);
                when(ctx.getHorizontalDirection()).thenReturn(dir);
                when(border.isWithinBounds(front)).thenReturn(false);
                when(level.getBlockState(front)).thenReturn(Blocks.AIR.defaultBlockState());
                assertNull(block.getStateForPlacement(ctx));
                when(border.isWithinBounds(front)).thenReturn(true);
                when(level.getBlockState(front)).thenReturn(Blocks.STONE.defaultBlockState());
                assertNull(block.getStateForPlacement(ctx));
                when(level.getBlockState(front)).thenReturn(Blocks.AIR.defaultBlockState());
                var base = block.getStateForPlacement(ctx);
                var mouth = base.setValue(LargeHornBlock.PART, HornPart.FRONT);
                block.setPlacedBy(level, back, base, null, ItemStack.EMPTY);
                verify(level).setBlock(front, mouth, Block.UPDATE_ALL);
                assertTrue(base.updateShape(dir, Blocks.AIR.defaultBlockState(), level, back, front).isAir());
                assertTrue(mouth.updateShape(dir.getOpposite(), Blocks.AIR.defaultBlockState(), level, front, back).isAir());
                assertEquals(front, LargeHornBlock.partnerPos(back, base));
                assertEquals(back, LargeHornBlock.backPos(front, mouth));
                var be = new HornBlockEntity(back, base);
                be.setLevel(level);
                when(level.getBlockEntity(back)).thenReturn(be);
                when(level.getBlockState(back)).thenReturn(base);
                var frontEntity = new HornBlockEntity(front, mouth);
                frontEntity.setLevel(level);
                assertSame(be, frontEntity.controller());
                assertEquals(be.source(), frontEntity.source());
                when(ctx.getClickedPos()).thenReturn(front);
                ((LargeHornBlock) block).onWrenched(mouth, ctx);
                assertEquals(2, be.noteIndex());
                when(ctx.getClickedPos()).thenReturn(back);
                when(level.hasNeighborSignal(front)).thenReturn(true);
                mouth.tick(level, front, null);
                assertTrue(HornService.isHeld(level, be.source()));
                when(level.hasNeighborSignal(back)).thenReturn(true);
                when(level.hasNeighborSignal(front)).thenReturn(false);
                base.tick(level, back, null);
                assertTrue(HornService.isHeld(level, be.source()));
                when(level.hasNeighborSignal(back)).thenReturn(false);
                base.tick(level, back, null);
                assertFalse(HornService.isHeld(level, be.source()));
                base.onRemove(level, back, Blocks.AIR.defaultBlockState(), false);
                assertEquals(IDLE, HornService.phase(level, be.source()));
            }
        }
    }
}
