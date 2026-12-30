package com.radaeli.create_horns.content;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornMultiblock;
import com.radaeli.create_horns.api.HornPhase;
import com.radaeli.create_horns.api.HornRegistry;
import com.radaeli.create_horns.api.HornSource;
import com.radaeli.create_horns.api.HornsApi;
import com.radaeli.create_horns.network.HornStartPayload;
import com.radaeli.create_horns.registry.HornDefinitions;
import com.radaeli.create_horns.registry.ModBlocks;
import com.radaeli.create_horns.testutil.ConfigTestSupport;
import com.radaeli.create_horns.testutil.HornSwap;
import com.radaeli.create_horns.testutil.PacketCapture;
import com.radaeli.create_horns.testutil.TestWorldHarness;
import com.radaeli.create_horns.tuning.BlastStyle;
import com.radaeli.create_horns.tuning.HornTuning;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Covers matrix IDs BL-01 through BL-10 and CAT-06.
 */
class BlockAndPersistenceTest {
    private TestWorldHarness world;
    private PacketCapture packets;
    private ServerPlayer player;

    @BeforeEach
    void setup() {
        ConfigTestSupport.loadDefaults();
        world = new TestWorldHarness();
        packets = new PacketCapture();
        player = world.addPlayer(UUID.randomUUID(), new Vec3(0, 64, 0));
    }

    private HornSwap swapped;

    @AfterEach
    void teardown() {
        if (swapped != null) swapped.close();
        swapped = null;
        packets.close();
        TestWorldHarness.resetGlobalState();
        ConfigTestSupport.resetAll();
    }

    @Test
    @DisplayName("BL-01: Single-block horns place on all 6 faces, dry & waterlogged, with rotated shapes & fluid state")
    void bl01SingleBlockPlacementAndWaterlogging() {
        BlockPos pos = new BlockPos(2, 64, 2);
        for (HornDefinition def : HornRegistry.all()) {
            if (def.multiblock() != HornMultiblock.SINGLE) continue;
            HornBlock block = (HornBlock) ModBlocks.get(def);
            assertNotNull(block);

            for (Direction face : Direction.values()) {
                for (boolean water : new boolean[]{false, true}) {
                    world.setWater(pos, water);
                    BlockPlaceContext ctx = mock(BlockPlaceContext.class);
                    when(ctx.getLevel()).thenReturn(world.level());
                    when(ctx.getClickedPos()).thenReturn(pos);
                    when(ctx.getClickedFace()).thenReturn(face);
                    when(ctx.getHorizontalDirection()).thenReturn(Direction.EAST);

                    BlockState placed = block.getStateForPlacement(ctx);
                    assertNotNull(placed);
                    assertEquals(face, placed.getValue(HornBlock.FACING));
                    assertEquals(water, placed.getValue(HornBlock.WATERLOGGED));
                    assertEquals(water ? Fluids.WATER.getSource(false) : Fluids.EMPTY.defaultFluidState(),
                            block.getFluidState(placed));

                    VoxelShape shape = block.getShape(placed, EmptyBlockGetter.INSTANCE, pos, CollisionContext.empty());
                    assertFalse(shape.isEmpty(), def.name() + " shape empty for " + face);
                }
            }

            // Rotation & mirror
            BlockState north = block.defaultBlockState().setValue(HornBlock.FACING, Direction.NORTH);
            assertEquals(Direction.EAST, block.rotate(north, Rotation.CLOCKWISE_90).getValue(HornBlock.FACING));
            assertEquals(Direction.SOUTH, block.mirror(north, Mirror.LEFT_RIGHT).getValue(HornBlock.FACING));

            // Removal stops active sound
            world.setWater(pos, false);
            world.placeHorn(pos, north);
            assertTrue(HornsApi.start(world.level(), HornSource.block(pos), pos.getCenter(), def.id(), def.defaultNote(),
                    com.radaeli.create_horns.api.HornTrigger.CLICK));
            assertTrue(HornsApi.isActive(world.level(), HornSource.block(pos)));
            block.onRemove(north, world.level(), pos, Blocks.AIR.defaultBlockState(), false);
            assertFalse(HornsApi.isActive(world.level(), HornSource.block(pos)));
        }
    }

    @Test
    @DisplayName("BL-02: Two-block horns place across 4 horizontal facings and reject obstructed or out-of-bounds front")
    void bl02LargeHornPlacementAndBounds() {
        BlockPos back = new BlockPos(5, 64, 5);
        world.worldBorder().setCenter(0, 0);
        world.worldBorder().setSize(100);

        for (HornDefinition def : List.of(HornDefinitions.SHIP_FOGHORN, HornDefinitions.AIRSHIP_TYFON)) {
            LargeHornBlock block = (LargeHornBlock) ModBlocks.get(def);
            assertNotNull(block);

            for (Direction dir : Direction.Plane.HORIZONTAL) {
                BlockPos front = back.relative(dir);
                world.setBlock(back, Blocks.AIR.defaultBlockState());
                world.setBlock(front, Blocks.AIR.defaultBlockState());

                BlockPlaceContext ctx = mock(BlockPlaceContext.class);
                when(ctx.getLevel()).thenReturn(world.level());
                when(ctx.getClickedPos()).thenReturn(back);
                when(ctx.getHorizontalDirection()).thenReturn(dir);
                when(ctx.getItemInHand()).thenReturn(ItemStack.EMPTY);

                BlockState state = block.getStateForPlacement(ctx);
                assertNotNull(state);
                assertEquals(dir, state.getValue(LargeHornBlock.FACING));
                assertEquals(HornPart.BACK, state.getValue(LargeHornBlock.PART));

                block.setPlacedBy(world.level(), back, state, player, ItemStack.EMPTY);
                BlockState frontState = world.level().getBlockState(front);
                assertTrue(frontState.is(block));
                assertEquals(HornPart.FRONT, frontState.getValue(LargeHornBlock.PART));

                // Obstructed front rejects placement
                world.setBlock(front, Blocks.STONE.defaultBlockState());
                assertNull(block.getStateForPlacement(ctx));
            }

            // Outside world border rejects placement
            BlockPos edge = new BlockPos(49, 64, 0);
            world.setBlock(edge.relative(Direction.EAST), Blocks.AIR.defaultBlockState());
            BlockPlaceContext edgeCtx = mock(BlockPlaceContext.class);
            when(edgeCtx.getLevel()).thenReturn(world.level());
            when(edgeCtx.getClickedPos()).thenReturn(edge);
            when(edgeCtx.getHorizontalDirection()).thenReturn(Direction.EAST);
            when(edgeCtx.getItemInHand()).thenReturn(ItemStack.EMPTY);
            assertNull(block.getStateForPlacement(edgeCtx));
        }
    }

    @Test
    @DisplayName("BL-03: LargeHornBlock front/back delegation, creative vs survival break, and orphan cleanup")
    void bl03LargeHornDelegationAndBreak() {
        BlockPos back = new BlockPos(4, 64, 4);
        LargeHornBlock block = (LargeHornBlock) ModBlocks.get(HornDefinitions.SHIP_FOGHORN);
        BlockState backState = block.defaultBlockState().setValue(LargeHornBlock.FACING, Direction.NORTH).setValue(LargeHornBlock.PART, HornPart.BACK);
        HornBlockEntity ctrl = world.placeHorn(back, backState);
        BlockPos front = back.relative(Direction.NORTH);
        BlockState frontState = world.level().getBlockState(front);
        HornBlockEntity frontBe = (HornBlockEntity) world.level().getBlockEntity(front);

        assertSame(ctrl, frontBe.controller());
        assertEquals(back, block.getInformationSource(world.level(), front, frontState));
        assertSame(frontState, block.getRotatedBlockState(frontState, Direction.UP));

        // Clicking front sounds via back controller
        BlockHitResult hitFront = new BlockHitResult(front.getCenter(), Direction.NORTH, front, false);
        assertEquals(InteractionResult.CONSUME, block.useWithoutItem(frontState, world.level(), front, player, hitFront));
        assertTrue(HornsApi.isActive(world.level(), HornSource.block(back)));

        // Survival break on front destroys back with drop
        when(player.isCreative()).thenReturn(false);
        block.playerWillDestroy(world.level(), front, frontState, player);
        verify(world.level()).destroyBlock(back, true, player);

        // Re-place and test creative break on front (no drop)
        world.placeHorn(back, backState);
        when(player.isCreative()).thenReturn(true);
        block.playerWillDestroy(world.level(), front, frontState, player);
        assertTrue(world.level().getBlockState(back).isAir());

        // updateShape breaks orphan when partner missing
        assertEquals(Blocks.AIR.defaultBlockState(),
                block.updateShape(frontState, Direction.SOUTH, Blocks.AIR.defaultBlockState(), world.level(), front, back));
    }

    @Test
    @DisplayName("BL-04 (R1): Fresh block at tick 100 accepts first click, enforces 4-tick cooldown, and isolates blocks")
    void bl04FirstClickAndCooldownIsolation() {
        BlockPos posA = new BlockPos(1, 64, 1);
        BlockPos posB = new BlockPos(3, 64, 1);
        HornBlock block = (HornBlock) ModBlocks.get(HornDefinitions.SCOOTER_BEEP);
        HornBlockEntity beA = world.placeHorn(posA, block.defaultBlockState());
        HornBlockEntity beB = world.placeHorn(posB, block.defaultBlockState());

        world.setTime(100);
        assertTrue(beA.click(player));
        assertEquals(HornPhase.ATTACK, HornsApi.phase(world.level(), HornSource.block(posA)));

        HornsApi.stop(world.level(), HornSource.block(posA));
        assertEquals(HornPhase.IDLE, HornsApi.phase(world.level(), HornSource.block(posA)));

        // Non-wrench item passes through to default interaction
        BlockHitResult hitA = new BlockHitResult(posA.getCenter(), Direction.NORTH, posA, false);
        assertEquals(ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION,
                block.useItemOn(new ItemStack(Items.STICK), block.defaultBlockState(), world.level(), posA, player, InteractionHand.MAIN_HAND, hitA));

        // Tick 103 (3 ticks later): blocked by 4-tick cooldown
        world.setTime(103);
        assertTrue(beA.click(player));
        assertEquals(HornPhase.IDLE, HornsApi.phase(world.level(), HornSource.block(posA)));

        // Second block at tick 103 is independent and starts immediately
        assertTrue(beB.click(player));
        assertEquals(HornPhase.ATTACK, HornsApi.phase(world.level(), HornSource.block(posB)));

        // Tick 104 (4 ticks later): block A succeeds again
        world.setTime(104);
        assertTrue(beA.click(player));
        assertEquals(HornPhase.ATTACK, HornsApi.phase(world.level(), HornSource.block(posA)));

        // Cooldown 0 allows immediate re-click
        ConfigTestSupport.setServer("antispam.clickCooldownTicks", 0);
        HornsApi.stop(world.level(), HornSource.block(posA));
        assertTrue(beA.click(player));
        assertEquals(HornPhase.ATTACK, HornsApi.phase(world.level(), HornSource.block(posA)));
    }

    @Test
    @DisplayName("BL-05: Wrench cycles the notes of a horn without tuning, plays preview without world effects, and updates goggle tooltip")
    void bl05WrenchTuningPreviewAndGoggles() {
        BlockPos pos = new BlockPos(2, 64, 2);
        HornBlock block = (HornBlock) ModBlocks.get(HornDefinitions.SCOOTER_BEEP);
        swapped = new HornSwap(HornSwap.UNTUNED);
        HornBlockEntity be = HornSwap.placeUntuned(world, pos);
        assertEquals(1, be.noteIndex());

        // Wrench tag skips default block interaction
        ItemStack wrench = new ItemStack(Items.STICK);
        // Verify onWrenched directly
        BlockHitResult hit = new BlockHitResult(pos.getCenter(), Direction.NORTH, pos, false);
        UseOnContext ctx = new UseOnContext(player, InteractionHand.MAIN_HAND, hit);

        List<Integer> visited = new ArrayList<>();
        for (int i = 0; i < HornSwap.UNTUNED.notes().size(); i++) {
            block.onWrenched(block.defaultBlockState(), ctx);
            visited.add(be.noteIndex());
            assertFalse(HornsApi.isHeld(world.level(), HornSource.block(pos)));
            assertTrue(HornsApi.isActive(world.level(), HornSource.block(pos)));
        }
        assertEquals(List.of(2, 0, 1), visited);

        List<Component> tooltip = new ArrayList<>();
        try (var client = new com.radaeli.create_horns.testutil.ClientTestHarness()) {
            assertTrue(be.addToGoggleTooltip(tooltip, false));
        }
        assertFalse(tooltip.isEmpty());
        assertTrue(tooltip.stream().anyMatch(c -> c.toString().contains("create_horns.note.mid")
                || c.getString().contains("Middle")));

        // Sneak-wrench does not trigger preview
        HornsApi.stop(world.level(), HornSource.block(pos));
        when(player.isShiftKeyDown()).thenReturn(true);
        when(player.isCreative()).thenReturn(true);
        block.onSneakWrenched(block.defaultBlockState(), ctx);
        assertFalse(HornsApi.isActive(world.level(), HornSource.block(pos)));
    }

    @Test
    @DisplayName("BL-06: On a horn without tuning, the Wrench replaces a short tap with a preview and does not interrupt a blast held by redstone")
    void bl06TuningDuringTapVsSustain() {
        BlockPos pos = new BlockPos(2, 64, 2);
        swapped = new HornSwap(HornSwap.UNTUNED);
        HornBlockEntity be = HornSwap.placeUntuned(world, pos);
        HornSource source = HornSource.block(pos);

        // Short tap then wrench -> preview of new note
        be.click(player);
        packets.clear();
        be.useWrench();
        assertEquals(2, be.noteIndex());
        List<HornStartPayload> starts = packets.ofType(HornStartPayload.class);
        assertEquals(1, starts.size());
        assertEquals(2, starts.get(0).note());

        // Held redstone -> wrench saves note without interrupting or sending preview
        HornsApi.stop(world.level(), source);
        world.setPowered(pos, true);
        world.advance(6);
        assertEquals(HornPhase.SUSTAIN, HornsApi.phase(world.level(), source));
        packets.clear();

        be.useWrench();
        assertEquals(0, be.noteIndex());
        assertEquals(HornPhase.SUSTAIN, HornsApi.phase(world.level(), source));
        assertTrue(packets.ofType(HornStartPayload.class).isEmpty());

        // Next activation uses new note 0
        world.setPowered(pos, false);
        world.advance(10);
        assertEquals(HornPhase.IDLE, HornsApi.phase(world.level(), source));
        world.setPowered(pos, true);
        assertEquals(0, packets.ofType(HornStartPayload.class).get(0).note());
    }

    @Test
    @DisplayName("BL-07: Scooter redstone pulse threshold (<5 ticks vs >=5 ticks) and idempotent signal updates")
    void bl07RedstonePulseThresholdAndIdempotency() {
        BlockPos pos = new BlockPos(2, 64, 2);
        HornBlock block = (HornBlock) ModBlocks.get(HornDefinitions.SCOOTER_BEEP);
        HornBlockEntity be = world.placeHorn(pos, block.defaultBlockState());
        HornSource source = HornSource.block(pos);

        // 1-tick pulse: completes full short cycle (start=6, minSustain=6, end=8)
        be.updateRedstone(true);
        be.updateRedstone(true); // duplicate true does not restart
        world.advance(1);
        be.updateRedstone(false);
        be.updateRedstone(false); // duplicate false is no-op
        world.advance(5); // t=6 -> SUSTAIN
        assertEquals(HornPhase.SUSTAIN, HornsApi.phase(world.level(), source));
        world.advance(6); // t=12 -> RELEASE
        assertEquals(HornPhase.RELEASE, HornsApi.phase(world.level(), source));
        world.advance(8); // t=20 -> IDLE
        assertEquals(HornPhase.IDLE, HornsApi.phase(world.level(), source));

        // 4-tick pulse: still < 5, completes minSustain
        be.updateRedstone(true);
        world.advance(4);
        be.updateRedstone(false);
        world.advance(2); // t=6 -> SUSTAIN
        assertEquals(HornPhase.SUSTAIN, HornsApi.phase(world.level(), source));
        world.advance(14);
        assertEquals(HornPhase.IDLE, HornsApi.phase(world.level(), source));

        // 5-tick hold released during ATTACK (startTicks=6): skips minSustain -> RELEASE at tick 6
        be.updateRedstone(true);
        world.advance(5);
        be.updateRedstone(false);
        world.advance(1); // t=6 -> straight to RELEASE
        assertEquals(HornPhase.RELEASE, HornsApi.phase(world.level(), source));
        world.advance(8);
        assertEquals(HornPhase.IDLE, HornsApi.phase(world.level(), source));

        // 6-tick hold: enters SUSTAIN at tick 6, released at tick 6 -> immediate RELEASE
        be.updateRedstone(true);
        world.advance(6);
        assertEquals(HornPhase.SUSTAIN, HornsApi.phase(world.level(), source));
        be.updateRedstone(false);
        assertEquals(HornPhase.RELEASE, HornsApi.phase(world.level(), source));
    }

    @Test
    @DisplayName("BL-08: LargeHornBlock stays powered until both halves lose signal, and removal stops active sound")
    void bl08MultiblockDualRedstoneAndRemoval() {
        BlockPos back = new BlockPos(4, 64, 4);
        BlockPos front = back.relative(Direction.NORTH);
        LargeHornBlock block = (LargeHornBlock) ModBlocks.get(HornDefinitions.SHIP_FOGHORN);
        world.placeHorn(back, block.defaultBlockState().setValue(LargeHornBlock.FACING, Direction.NORTH));
        HornSource source = HornSource.block(back);

        world.setPowered(back, true);
        world.setPowered(front, true);
        world.advance(20);
        assertEquals(HornPhase.SUSTAIN, HornsApi.phase(world.level(), source));

        // Unpower back only -> still held via front
        world.setPowered(back, false);
        assertTrue(HornsApi.isHeld(world.level(), source));
        assertEquals(HornPhase.SUSTAIN, HornsApi.phase(world.level(), source));

        // Unpower front -> releases
        world.setPowered(front, false);
        assertFalse(HornsApi.isHeld(world.level(), source));
        assertEquals(HornPhase.RELEASE, HornsApi.phase(world.level(), source));

        // Break during sustain -> stops cleanly
        world.setPowered(back, true);
        world.advance(20);
        world.setBlock(back, Blocks.AIR.defaultBlockState());
        assertEquals(HornPhase.IDLE, HornsApi.phase(world.level(), source));
    }

    @Test
    @DisplayName("BL-09 & CAT-06: NBT save/load persistence, onLoad single resume, note bounds, and migration fixtures")
    void bl09AndCat06PersistenceAndMigration() {
        BlockPos back = new BlockPos(4, 64, 4);
        LargeHornBlock large = (LargeHornBlock) ModBlocks.get(HornDefinitions.AIRSHIP_TYFON);
        HornBlockEntity backBe = world.placeHorn(back, large.defaultBlockState());
        HornBlockEntity frontBe = (HornBlockEntity) world.level().getBlockEntity(back.relative(Direction.NORTH));

        // Save tuned & powered state
        HornTuning tuning = new HornTuning(HornTuning.Mood.DARK, 19, BlastStyle.NORMAL);
        backBe.setTuning(tuning);
        backBe.updateRedstone(true);
        CompoundTag saved = new CompoundTag();
        backBe.saveAdditional(saved, RegistryAccess.EMPTY);
        assertEquals(tuning.encode(), saved.getInt("Tuning"));
        assertTrue(saved.getBoolean("Powered"));

        // Fresh load & onLoad resumes once on back, never on front
        TestWorldHarness.resetGlobalState();
        HornBlockEntity reloadedBack = new HornBlockEntity(back, large.defaultBlockState());
        reloadedBack.setLevel(world.level());
        reloadedBack.loadWithComponents(saved, RegistryAccess.EMPTY);
        reloadedBack.onLoad();
        assertTrue(HornsApi.isHeld(world.level(), HornSource.block(back)));

        CompoundTag frontTag = new CompoundTag();
        frontTag.putBoolean("Powered", true);
        frontBe.loadWithComponents(frontTag, RegistryAccess.EMPTY);
        frontBe.onLoad();
        assertEquals(HornPhase.ATTACK, HornsApi.phase(world.level(), HornSource.block(back)));

        // Unpowering stops resumed sound
        reloadedBack.updateRedstone(false);
        world.advance(60);
        assertEquals(HornPhase.IDLE, HornsApi.phase(world.level(), HornSource.block(back)));

        // A missing or unknown tuning is the default
        CompoundTag noNote = new CompoundTag();
        reloadedBack.loadWithComponents(noNote, RegistryAccess.EMPTY);
        assertEquals(HornDefinitions.AIRSHIP_TYFON.defaultNote(), reloadedBack.noteIndex());

        CompoundTag unknown = new CompoundTag();
        unknown.putInt("Tuning", 9999);
        reloadedBack.loadWithComponents(unknown, RegistryAccess.EMPTY);
        assertEquals(HornTuning.DEFAULT, reloadedBack.tuning());

        // CAT-06: worlds from before the tuning hold an index into a few notes, on every horn
        for (HornDefinition def : HornRegistry.all()) {
            HornBlockEntity be = new HornBlockEntity(new BlockPos(10, 64, 10), ModBlocks.get(def).defaultBlockState());
            be.setLevel(world.level());
            CompoundTag old = new CompoundTag();
            old.putInt("Note", 0);
            old.putBoolean("Powered", true);
            be.loadWithComponents(old, RegistryAccess.EMPTY);
            HornTuning lowest = be.tuning();
            assertTrue(lowest.note() < HornTuning.OCTAVE && lowest.note() >= HornTuning.OCTAVE - 5, def.name() + " " + lowest);
            assertEquals(HornTuning.DEFAULT, lowest.with(0, HornTuning.OCTAVE), "one note, in the usual style");
            assertTrue(be.isPowered());

            CompoundTag out = new CompoundTag();
            be.saveAdditional(out, RegistryAccess.EMPTY);
            assertEquals(lowest.encode(), out.getInt("Tuning"));
            assertFalse(out.contains("Note"));
            be.loadWithComponents(out, RegistryAccess.EMPTY);
            assertEquals(lowest, be.tuning());
        }
    }

    @Test
    @DisplayName("BL-10: BlockEntity update tag/packet syncs the tuning to client state and next activation")
    void bl10ClientSyncAndPitchUpdate() {
        BlockPos pos = new BlockPos(2, 64, 2);
        HornBlock block = (HornBlock) ModBlocks.get(HornDefinitions.BIKE_BELL);
        HornBlockEntity serverBe = world.placeHorn(pos, block.defaultBlockState());

        int tuning = new HornTuning(HornTuning.Mood.HAPPY, 5, BlastStyle.NORMAL).encode();
        serverBe.setTuning(HornTuning.decode(tuning));
        CompoundTag updateTag = serverBe.getUpdateTag(RegistryAccess.EMPTY);
        ClientboundBlockEntityDataPacket pkt = (ClientboundBlockEntityDataPacket) serverBe.getUpdatePacket();
        assertNotNull(pkt);
        assertEquals(tuning, updateTag.getInt("Tuning"));

        // Apply to client-side BE
        net.minecraft.client.multiplayer.ClientLevel clientLevel = mock(net.minecraft.client.multiplayer.ClientLevel.class);
        try {
            var f = net.minecraft.world.level.Level.class.getDeclaredField("isClientSide");
            f.setAccessible(true);
            f.setBoolean(clientLevel, true);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
        HornBlockEntity clientBe = new HornBlockEntity(pos, block.defaultBlockState());
        clientBe.setLevel(clientLevel);
        clientBe.loadWithComponents(updateTag, RegistryAccess.EMPTY);

        assertEquals(tuning, clientBe.noteIndex());
        assertEquals(tuning, clientBe.hornClientState().note());
        assertEquals(1f, clientBe.hornClientState().pitch(), 0.0001f);

        // Next server activation carries the tuning; its clips are already in tune
        packets.clear();
        HornsApi.stop(world.level(), HornSource.block(pos));
        serverBe.click(player);
        HornStartPayload start = packets.ofType(HornStartPayload.class).get(0);
        assertEquals(tuning, start.note());
        assertEquals(1f, start.pitch(), 0.0001f);
    }
}
