package com.radaeli.create_horns.compat;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.RedstoneTorchBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.Create;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.contraptions.Contraption;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import com.simibubi.create.content.redstone.contact.RedstoneContactBlock;
import com.simibubi.create.content.trains.entity.Carriage;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import com.simibubi.create.content.trains.entity.Navigation;
import com.simibubi.create.content.trains.entity.Train;

import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornPhase;
import com.radaeli.create_horns.api.HornSource;
import com.radaeli.create_horns.api.HornTrigger;
import com.radaeli.create_horns.api.HornsApi;
import com.radaeli.create_horns.api.PositionResolver;
import com.radaeli.create_horns.api.PositionResolvers;
import com.radaeli.create_horns.compat.VehicleHornSessions.Channel;
import com.radaeli.create_horns.compat.VehicleHornSessions.Target;
import com.radaeli.create_horns.compat.create.ContraptionHorns;
import com.radaeli.create_horns.compat.create.TrainHornEvents;
import com.radaeli.create_horns.compat.network.VehicleHornPayload;
import com.radaeli.create_horns.content.HornBlock;
import com.radaeli.create_horns.content.HornPart;
import com.radaeli.create_horns.content.LargeHornBlock;
import com.radaeli.create_horns.content.contraption.HornMovementBehaviour;
import com.radaeli.create_horns.content.contraption.HornMovingInteraction;
import com.radaeli.create_horns.network.HornStartPayload;
import com.radaeli.create_horns.registry.HornDefinitions;
import com.radaeli.create_horns.registry.ModBlocks;
import com.radaeli.create_horns.testutil.ConfigTestSupport;
import com.radaeli.create_horns.testutil.PacketCapture;
import com.radaeli.create_horns.testutil.TestWorldHarness;
import com.radaeli.create_horns.tuning.BlastStyle;
import com.radaeli.create_horns.tuning.HornTuning;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyFloat;
import static org.mockito.Mockito.*;

/**
 * Covers matrix IDs VEI-01 through VEI-07 and TRE-01 through TRE-03.
 */
class VehicleAndTrainCompatTest {
    private TestWorldHarness world;
    private PacketCapture packets;
    private ServerPlayer driver;
    private UUID trainId;

    @BeforeEach
    void setup() {
        ConfigTestSupport.loadDefaults();
        world = new TestWorldHarness();
        packets = new PacketCapture();
        driver = world.addPlayer(UUID.randomUUID(), Vec3.ZERO);
    }

    @AfterEach
    void teardown() {
        if (trainId != null) Create.RAILWAYS.trains.remove(trainId);
        packets.close();
        TestWorldHarness.resetGlobalState();
        ConfigTestSupport.resetAll();
    }

    @Test
    @DisplayName("VEI-01 & VEI-02: Vehicle key on contraption/train, range (<128 vs 128), passenger rejection, and release")
    void vei01And02VehicleKeyAndAuthorization() {
        BlockPos local = new BlockPos(0, 1, 0);
        BlockPos front = local.relative(Direction.NORTH);
        BlockState backState = ModBlocks.get(HornDefinitions.SHIP_FOGHORN).defaultBlockState()
                .setValue(LargeHornBlock.FACING, Direction.NORTH).setValue(LargeHornBlock.PART, HornPart.BACK);
        BlockState frontState = backState.setValue(LargeHornBlock.PART, HornPart.FRONT);
        Map<BlockPos, StructureBlockInfo> blocks = Map.of(
                local, new StructureBlockInfo(local, backState, null),
                front, new StructureBlockInfo(front, frontState, null));

        AbstractContraptionEntity contraption = mockContraption(101, UUID.randomUUID(), blocks, driver.getUUID(), 127.0);
        AbstractContraptionEntity other = mockContraption(102, UUID.randomUUID(), blocks, UUID.randomUUID(), 5.0);
        HornSource src = ContraptionHorns.source(contraption, local);
        HornSource otherSrc = ContraptionHorns.source(other, local);

        // Non-controlling passenger or other vehicle rejected
        VehicleHornKeyHandler.handle(driver, new VehicleHornPayload(true, 102));
        VehicleHornKeyHandler.handle(driver, new VehicleHornPayload(true, 9999));
        assertFalse(HornsApi.isActive(world.level(), otherSrc));

        // 128 blocks rejected
        when(driver.distanceToSqr(contraption)).thenReturn(128.0 * 128.0);
        VehicleHornKeyHandler.handle(driver, new VehicleHornPayload(true, 101));
        assertFalse(HornsApi.isActive(world.level(), src));

        // 127 blocks accepted
        when(driver.distanceToSqr(contraption)).thenReturn(127.0 * 127.0);
        VehicleHornKeyHandler.handle(driver, new VehicleHornPayload(true, 101));
        assertTrue(HornsApi.isHeld(world.level(), src));
        assertEquals(1, packets.ofType(HornStartPayload.class).size());

        // Release stops hold
        VehicleHornKeyHandler.handle(driver, new VehicleHornPayload(false, 101));
        assertFalse(HornsApi.isHeld(world.level(), src));
    }

    @Test
    @DisplayName("VEI-03: Session keepalive (5t), timeout (20t alive, 21t expired), validation (10t), logout & dimension switch")
    void vei03SessionLifecycle() {
        HornSource src = HornSource.fixed(UUID.randomUUID());
        Target target = new Target(src, Vec3.ZERO, HornDefinitions.KLAXON_HORN.id(), 1);
        boolean[] valid = {true};

        VehicleHornSessions.press(driver, Channel.VEHICLE_KEY, List.of(target), p -> valid[0]);
        assertTrue(VehicleHornSessions.isHolding(driver, Channel.VEHICLE_KEY));

        // Keepalive at tick 5
        world.advance(5);
        assertTrue(VehicleHornSessions.keepAlive(driver, Channel.VEHICLE_KEY));

        // At +20 ticks (tick 25) still alive; at +21 ticks (tick 26) expired
        world.advance(20);
        assertTrue(VehicleHornSessions.isHolding(driver, Channel.VEHICLE_KEY));
        world.advance(1);
        assertFalse(VehicleHornSessions.isHolding(driver, Channel.VEHICLE_KEY));
        assertFalse(HornsApi.isHeld(world.level(), src));

        // Revalidation at multiple of 10 ticks
        VehicleHornSessions.press(driver, Channel.VEHICLE_KEY, List.of(target), p -> valid[0]);
        valid[0] = false;
        world.advance(10);
        assertFalse(VehicleHornSessions.isHolding(driver, Channel.VEHICLE_KEY));

        // Dimension change expires session
        valid[0] = true;
        VehicleHornSessions.press(driver, Channel.VEHICLE_KEY, List.of(target), p -> true);
        TestWorldHarness nether = world.newDimension(Level.NETHER);
        when(driver.level()).thenReturn(nether.level());
        world.advance(1);
        assertFalse(VehicleHornSessions.isHolding(driver, Channel.VEHICLE_KEY));

        // Logout expires session
        when(driver.level()).thenReturn(world.level());
        VehicleHornSessions.press(driver, Channel.VEHICLE_KEY, List.of(target), p -> true);
        world.removePlayer(driver);
        world.advance(1);
        assertFalse(VehicleHornSessions.isHolding(driver, Channel.VEHICLE_KEY));
    }

    @Test
    @DisplayName("VEI-04: Reference-counted holds across vehicle key, train whistle, redstone, and two players")
    void vei04CombinedHoldsPermutations() {
        HornSource src = HornSource.fixed(UUID.randomUUID());
        Object redstone = new Object();
        Object key = new Object();
        Object whistle = new Object();
        Object player2 = new Object();

        VehicleHornHolds.hold(world.level(), src, Vec3.ZERO, HornDefinitions.DIESEL_TRAIN_HORN.id(), HornTuning.DEFAULT.encode(), redstone);
        VehicleHornHolds.hold(world.level(), src, Vec3.ZERO, HornDefinitions.DIESEL_TRAIN_HORN.id(), HornTuning.DEFAULT.encode(), key);
        VehicleHornHolds.hold(world.level(), src, Vec3.ZERO, HornDefinitions.DIESEL_TRAIN_HORN.id(), HornTuning.DEFAULT.encode(), whistle);
        VehicleHornHolds.hold(world.level(), src, Vec3.ZERO, HornDefinitions.DIESEL_TRAIN_HORN.id(), HornTuning.DEFAULT.encode(), player2);
        world.advance(12);
        assertEquals(HornPhase.SUSTAIN, HornsApi.phase(world.level(), src));

        // Release redstone first -> still held by remaining 3
        VehicleHornHolds.release(world.level(), src, redstone, false);
        assertEquals(HornPhase.SUSTAIN, HornsApi.phase(world.level(), src));
        VehicleHornHolds.release(world.level(), src, key, false);
        assertEquals(HornPhase.SUSTAIN, HornsApi.phase(world.level(), src));
        VehicleHornHolds.release(world.level(), src, whistle, false);
        assertEquals(HornPhase.SUSTAIN, HornsApi.phase(world.level(), src));

        // Last holder releases -> transitions to RELEASE
        VehicleHornHolds.release(world.level(), src, player2, false);
        assertEquals(HornPhase.RELEASE, HornsApi.phase(world.level(), src));
    }

    @Test
    @DisplayName("VEI-04: A holder that repeats itself does not make a horn set to Short toot again")
    void vei04ShortTootsOncePerHold() {
        HornSource src = HornSource.fixed(UUID.randomUUID());
        HornDefinition horn = HornDefinitions.SCOOTER_BEEP;
        int note = HornTuning.DEFAULT.with(BlastStyle.SHORT).encode();
        Object key = new Object();
        int toots = 0;
        boolean sounding = false;
        for (int tick = 0; tick < 60; tick++) {
            VehicleHornHolds.hold(world.level(), src, Vec3.ZERO, horn.id(), note, key);
            boolean active = HornsApi.isActive(world.level(), src);
            if (active && !sounding) toots++;
            sounding = active;
            world.advance(1);
        }
        assertEquals(1, toots);
        assertFalse(HornsApi.isActive(world.level(), src));

        VehicleHornHolds.release(world.level(), src, key, false);
        VehicleHornHolds.hold(world.level(), src, Vec3.ZERO, horn.id(), note, key);
        assertTrue(HornsApi.isActive(world.level(), src));
        VehicleHornHolds.release(world.level(), src, key, false);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    @DisplayName("VEI-04 (R6): Placed redstone and vehicle key hold independently in either release order")
    void vei04PlacedRedstoneAndVehicleKey(boolean redstoneFirst) {
        BlockPos pos = new BlockPos(3, 64, 3);
        var be = world.placeHorn(pos, ModBlocks.get(HornDefinitions.SCOOTER_BEEP).defaultBlockState());
        be.updateRedstone(true);
        VehicleHornSessions.press(driver, Channel.VEHICLE_KEY, List.of(Target.of(be)), p -> true);
        world.advance(12);
        assertEquals(HornPhase.SUSTAIN, HornsApi.phase(world.level(), be.source()));

        if (redstoneFirst) be.updateRedstone(false);
        else VehicleHornSessions.release(driver, Channel.VEHICLE_KEY);
        assertTrue(HornsApi.isHeld(world.level(), be.source()));

        if (redstoneFirst) VehicleHornSessions.release(driver, Channel.VEHICLE_KEY);
        else be.updateRedstone(false);
        assertEquals(HornPhase.RELEASE, HornsApi.phase(world.level(), be.source()));
    }

    @Test
    @DisplayName("VEI-05: ContraptionRedstone & HornMovementBehaviour (lever, contact, block, torch, faulty block, stopMoving)")
    void vei05ContraptionRedstoneAndMovement() {
        BlockPos local = new BlockPos(1, 1, 1);
        BlockState hornState = ModBlocks.get(HornDefinitions.SCOOTER_BEEP).defaultBlockState();
        BlockState leverOn = Blocks.LEVER.defaultBlockState().setValue(LeverBlock.POWERED, true).setValue(LeverBlock.FACING, Direction.NORTH);
        BlockState contactOn = AllBlocks.REDSTONE_CONTACT.getDefaultState().setValue(RedstoneContactBlock.POWERED, true);
        BlockState rBlock = Blocks.REDSTONE_BLOCK.defaultBlockState();
        BlockState rTorch = Blocks.REDSTONE_TORCH.defaultBlockState().setValue(RedstoneTorchBlock.LIT, true);

        for (BlockState sourceState : List.of(leverOn, contactOn, rBlock, rTorch)) {
            Map<BlockPos, StructureBlockInfo> blocks = new java.util.HashMap<>();
            blocks.put(local, new StructureBlockInfo(local, hornState, null));
            blocks.put(local.south(), new StructureBlockInfo(local.south(), sourceState, null));
            // Faulty signal source on another face must not crash
            BlockState throwingState = mock(BlockState.class);
            when(throwingState.isSignalSource()).thenReturn(true);
            when(throwingState.getSignal(any(), any(), any())).thenThrow(new RuntimeException("needs level"));
            blocks.put(local.east(), new StructureBlockInfo(local.east(), throwingState, null));

            AbstractContraptionEntity ace = mockContraption(200, UUID.randomUUID(), blocks, null, 5.0);
            MovementContext ctx = new MovementContext(world.level(), blocks.get(local), ace.getContraption());
            HornMovementBehaviour behaviour = new HornMovementBehaviour();
            behaviour.tick(ctx);
            assertTrue(HornsApi.isHeld(world.level(), ContraptionHorns.source(ace, local)));

            behaviour.stopMoving(ctx);
            assertFalse(HornsApi.isHeld(world.level(), ContraptionHorns.source(ace, local)));
        }
    }

    @Test
    @DisplayName("VEI-06: HornMovingInteraction click, Wrench tuning persistence on NBT, and Shift+Wrench no-op")
    void vei06MovingInteractionAndTuning() {
        BlockPos local = new BlockPos(0, 1, 0);
        BlockState state = ModBlocks.get(HornDefinitions.SCOOTER_BEEP).defaultBlockState();
        Map<BlockPos, StructureBlockInfo> blocks = new java.util.HashMap<>();
        blocks.put(local, new StructureBlockInfo(local, state, new CompoundTag()));

        AbstractContraptionEntity ace = mockContraption(210, UUID.randomUUID(), blocks, null, 5.0);
        HornMovingInteraction interaction = new HornMovingInteraction();

        // Normal click sounds horn
        when(driver.getItemInHand(InteractionHand.MAIN_HAND)).thenReturn(ItemStack.EMPTY);
        assertTrue(interaction.handlePlayerInteraction(driver, InteractionHand.MAIN_HAND, local, ace));
        assertTrue(HornsApi.isActive(world.level(), ContraptionHorns.source(ace, local)));

        // Wrench cycles note in contraption block data
        ItemStack wrench = mock(ItemStack.class);
        when(wrench.is(HornBlock.WRENCHES)).thenReturn(true);
        when(driver.getItemInHand(InteractionHand.MAIN_HAND)).thenReturn(wrench);
        when(driver.isShiftKeyDown()).thenReturn(false);
        assertTrue(interaction.handlePlayerInteraction(driver, InteractionHand.MAIN_HAND, local, ace));
        verify(ace).setBlock(eq(local), argThat((StructureBlockInfo info) -> info.nbt() != null && info.nbt().getInt("Tuning") == HornTuning.DEFAULT.with(0, HornTuning.OCTAVE + 1).encode()));

        // Shift + Wrench returns false without tuning
        when(driver.isShiftKeyDown()).thenReturn(true);
        assertFalse(interaction.handlePlayerInteraction(driver, InteractionHand.MAIN_HAND, local, ace));
    }

    @Test
    @DisplayName("VEI-07: ContraptionHornResolver tracks rotated world pos/forward and stops when removed")
    void vei07ContraptionResolverAndRemoval() {
        BlockPos local = new BlockPos(2, 1, 0);
        BlockState state = ModBlocks.get(HornDefinitions.SCOOTER_BEEP).defaultBlockState().setValue(HornBlock.FACING, Direction.NORTH);
        Map<BlockPos, StructureBlockInfo> blocks = Map.of(local, new StructureBlockInfo(local, state, null));
        AbstractContraptionEntity ace = mockContraption(220, UUID.randomUUID(), blocks, null, 5.0);
        when(ace.toGlobalVector(any(), anyFloat())).thenReturn(new Vec3(50, 70, -20));
        when(ace.applyRotation(any(), anyFloat())).thenReturn(new Vec3(1, 0, 0));

        HornSource src = ContraptionHorns.source(ace, local);
        assertEquals(new Vec3(50, 70, -20), PositionResolvers.resolve(world.level(), src));
        assertEquals(new Vec3(1, 0, 0), PositionResolvers.get(src.kind()).forward(world.level(), src));

        HornsApi.start(world.level(), src, Vec3.ZERO, HornDefinitions.SCOOTER_BEEP.id(), HornTuning.DEFAULT.encode(), HornTrigger.HELD);
        when(ace.isAlive()).thenReturn(false);
        world.advance(1);
        assertEquals(HornPhase.IDLE, HornsApi.phase(world.level(), src));
    }

    @Test
    @DisplayName("VEI-08: Doppler hooks give the contraption's previous position and recognise its riders")
    void vei08DopplerHooks() {
        BlockPos local = new BlockPos(2, 1, 0);
        AbstractContraptionEntity ace = mockContraption(221, UUID.randomUUID(), Map.of(), null, 5.0);
        when(ace.toGlobalVector(Vec3.atCenterOf(local), 0f, true)).thenReturn(new Vec3(49, 70, -20));
        HornSource src = ContraptionHorns.source(ace, local);
        PositionResolver resolver = PositionResolvers.get(src.kind());
        assertEquals(new Vec3(49, 70, -20), resolver.previousPosition(world.level(), src));

        ServerPlayer rider = world.addPlayer(UUID.randomUUID(), Vec3.ZERO);
        assertFalse(resolver.sharesVehicle(world.level(), src, rider));
        when(rider.getVehicle()).thenReturn(ace);
        assertTrue(resolver.sharesVehicle(world.level(), src, rider));

        // Any carriage of the same train counts, another train does not
        UUID train = UUID.randomUUID();
        CarriageContraptionEntity other = mock(CarriageContraptionEntity.class);
        other.trainId = train;
        when(rider.getVehicle()).thenReturn(other);
        HornSource onTrain = HornSource.of(ContraptionHorns.CARRIAGE, local, 3, train);
        PositionResolver carriages = PositionResolvers.get(ContraptionHorns.CARRIAGE);
        assertTrue(carriages.sharesVehicle(world.level(), onTrain, rider));
        assertFalse(carriages.sharesVehicle(world.level(), HornSource.of(ContraptionHorns.CARRIAGE, local, 3, UUID.randomUUID()), rider));
    }

    @Test
    @DisplayName("TRE-01, TRE-02, TRE-03: Train whistle, arrival announcement thresholds, staggered timing, and reverse order")
    void tre01To03TrainWhistleAndArrival() {
        trainId = UUID.randomUUID();
        Train train = mock(Train.class);
        Navigation nav = mock(Navigation.class);
        train.id = trainId;
        train.navigation = nav;
        train.speed = 1.0;

        BlockPos p1 = new BlockPos(0, 1, 0);
        BlockPos p2 = new BlockPos(0, 1, 3); // 3 blocks apart -> 6 ticks stagger
        BlockState diesel = ModBlocks.get(HornDefinitions.DIESEL_TRAIN_HORN).defaultBlockState();
        Map<BlockPos, StructureBlockInfo> blocks = Map.of(
                p1, new StructureBlockInfo(p1, diesel, null),
                p2, new StructureBlockInfo(p2, diesel, null));

        CarriageContraptionEntity carriage = mockCarriage(300, UUID.randomUUID(), trainId, 0, blocks, driver.getUUID(), 5.0);
        when(carriage.toGlobalVector(eq(Vec3.atCenterOf(p1)), anyFloat())).thenReturn(new Vec3(0, 64, 0));
        when(carriage.toGlobalVector(eq(Vec3.atCenterOf(p2)), anyFloat())).thenReturn(new Vec3(0, 64, 3));
        when(carriage.position()).thenReturn(new Vec3(0, 64, 0));

        Carriage c = mock(Carriage.class);
        c.train = train;
        Carriage.DimensionalCarriageEntity dce = mock(Carriage.DimensionalCarriageEntity.class);
        dce.entity = new java.lang.ref.WeakReference<>(carriage);
        when(c.getDimensionalIfPresent(Level.OVERWORLD)).thenReturn(dce);
        when(carriage.getCarriage()).thenReturn(c);
        train.carriages = List.of(c);
        Create.RAILWAYS.trains.put(trainId, train);

        // TRE-01: Manual whistle holds both horns, rejects wrong UUID
        TrainHornEvents.onWhistle(driver, UUID.randomUUID(), true);
        assertFalse(HornsApi.isHeld(world.level(), ContraptionHorns.source(carriage, p1)));
        TrainHornEvents.onWhistle(driver, trainId, true);
        assertTrue(HornsApi.isHeld(world.level(), ContraptionHorns.source(carriage, p1)));
        assertTrue(HornsApi.isHeld(world.level(), ContraptionHorns.source(carriage, p2)));
        TrainHornEvents.onWhistle(driver, trainId, false);
        world.advance(55);

        // TRE-02: Distant cancel (>=68) does not fire; transition <68 fires once
        nav.announceArrival = true;
        nav.distanceToDestination = 90;
        TrainHornEvents.observe(world.level(), carriage);
        nav.announceArrival = false;
        TrainHornEvents.observe(world.level(), carriage);
        world.advance(10);
        assertEquals(HornPhase.IDLE, HornsApi.phase(world.level(), ContraptionHorns.source(carriage, p1)));

        // Armed -> fired at distance 55
        nav.announceArrival = true;
        nav.distanceToDestination = 101;
        TrainHornEvents.observe(world.level(), carriage);
        world.advance(1);
        nav.announceArrival = false;
        nav.distanceToDestination = 55;
        TrainHornEvents.observe(world.level(), carriage);
        // Duplicate observe on same tick does not double-queue
        TrainHornEvents.observe(world.level(), carriage);

        // TRE-03: p1 fires immediately on tick, p2 fires 6 ticks later
        world.advance(1);
        assertTrue(HornsApi.isActive(world.level(), ContraptionHorns.source(carriage, p1)));
        assertFalse(HornsApi.isActive(world.level(), ContraptionHorns.source(carriage, p2)));
        world.advance(6);
        assertTrue(HornsApi.isActive(world.level(), ContraptionHorns.source(carriage, p2)));

        // Reverse speed reverses lead order (when multiple carriages, last carriage leads)
        TestWorldHarness.resetGlobalState();
        CarriageContraptionEntity c2Entity = mockCarriage(301, UUID.randomUUID(), trainId, 1,
                Map.of(p1, new StructureBlockInfo(p1, diesel, null)), null, 5.0);
        when(c2Entity.toGlobalVector(eq(Vec3.atCenterOf(p1)), anyFloat())).thenReturn(new Vec3(0, 64, 10));
        when(c2Entity.position()).thenReturn(new Vec3(0, 64, 10));
        Carriage c2 = mock(Carriage.class);
        c2.train = train;
        Carriage.DimensionalCarriageEntity dce2 = mock(Carriage.DimensionalCarriageEntity.class);
        dce2.entity = new java.lang.ref.WeakReference<>(c2Entity);
        when(c2.getDimensionalIfPresent(Level.OVERWORLD)).thenReturn(dce2);
        when(c2Entity.getCarriage()).thenReturn(c2);
        train.carriages = List.of(c, c2);
        train.speed = -1.0;

        nav.announceArrival = true;
        nav.distanceToDestination = 101;
        TrainHornEvents.observe(world.level(), carriage);
        world.advance(1);
        nav.announceArrival = false;
        nav.distanceToDestination = 55;
        TrainHornEvents.observe(world.level(), carriage);
        world.advance(1);
        assertTrue(HornsApi.isActive(world.level(), ContraptionHorns.source(c2Entity, p1)));
        assertFalse(HornsApi.isActive(world.level(), ContraptionHorns.source(carriage, p1)));
    }

    private AbstractContraptionEntity mockContraption(int id, UUID uuid, Map<BlockPos, StructureBlockInfo> blocks,
                                                    UUID controllingPlayer, double dist) {
        AbstractContraptionEntity ace = mock(AbstractContraptionEntity.class);
        Contraption contraption = mock(Contraption.class);
        contraption.entity = ace;
        when(ace.getContraption()).thenReturn(contraption);
        when(contraption.getBlocks()).thenReturn(blocks);
        when(ace.level()).thenReturn(world.level());
        when(ace.isAlive()).thenReturn(true);
        when(ace.getControllingPlayer()).thenReturn(Optional.ofNullable(controllingPlayer));
        when(ace.toGlobalVector(any(), anyFloat())).thenAnswer(inv -> inv.getArgument(0));
        when(ace.applyRotation(any(), anyFloat())).thenAnswer(inv -> inv.getArgument(0));
        when(driver.distanceToSqr(ace)).thenReturn(dist * dist);
        world.registerEntity(ace, id, uuid);
        return ace;
    }

    private CarriageContraptionEntity mockCarriage(int id, UUID uuid, UUID trainId, int index,
                                                   Map<BlockPos, StructureBlockInfo> blocks, UUID controllingPlayer, double dist) {
        CarriageContraptionEntity ace = mock(CarriageContraptionEntity.class);
        ace.trainId = trainId;
        ace.carriageIndex = index;
        Contraption contraption = mock(Contraption.class);
        contraption.entity = ace;
        when(ace.getContraption()).thenReturn(contraption);
        when(contraption.getBlocks()).thenReturn(blocks);
        when(ace.level()).thenReturn(world.level());
        when(ace.isAlive()).thenReturn(true);
        when(ace.getControllingPlayer()).thenReturn(Optional.ofNullable(controllingPlayer));
        when(driver.distanceToSqr(ace)).thenReturn(dist * dist);
        world.registerEntity(ace, id, uuid);
        return ace;
    }
}
