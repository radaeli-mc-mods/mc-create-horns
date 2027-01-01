package com.radaeli.create_horns.compat;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import net.minecraft.tags.TagKey;
import net.minecraft.tags.TagLoader;
import net.minecraft.util.profiling.InactiveProfiler;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.registries.DataMapLoader;
import net.neoforged.neoforge.resource.ResourcePackLoader;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.mockito.MockedStatic;

import com.mojang.serialization.Lifecycle;

import com.lycoris.loconautics.common.advancement.TrainAdvancements;
import com.lycoris.loconautics.content.boiler.BoilerBlocks;
import com.lycoris.loconautics.content.controls.panel.LinkBoundBlockItem;
import com.lycoris.loconautics.content.controls.panel.PanelBlockEntity;
import com.lycoris.loconautics.content.controls.panel.PanelDriveBus;
import com.lycoris.loconautics.content.controls.panel.PanelPartType;
import com.lycoris.loconautics.content.controls.panel.PanelSlot;
import com.lycoris.loconautics.content.controls.panel.RedstoneLinkedPart;
import com.lycoris.loconautics.content.controls.panel.target.PanelSignals;
import com.lycoris.loconautics.content.controls.panel.target.RedstoneTarget;
import com.lycoris.loconautics.content.controls.panel.target.RedstoneTargets;
import com.lycoris.loconautics.content.controls.panelvalve.ValveBlockItem;
import com.lycoris.loconautics.content.dashboard.DashboardBlock;
import com.lycoris.loconautics.content.dashboard.DashboardBlocks;
import com.lycoris.loconautics.network.packets.controls.LeverSetPacket;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.Create;
import com.simibubi.create.content.redstone.link.LinkBehaviour;
import com.simibubi.create.content.redstone.link.RedstoneLinkBlock;
import com.simibubi.create.content.redstone.link.RedstoneLinkBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornRegistry;
import com.radaeli.create_horns.api.HornsApi;
import com.radaeli.create_horns.content.HornBlockEntity;
import com.radaeli.create_horns.content.HornPart;
import com.radaeli.create_horns.content.LargeHornBlock;
import com.radaeli.create_horns.registry.ModBlocks;
import com.radaeli.create_horns.server.HornServerHooks;
import com.radaeli.create_horns.testutil.ConfigTestSupport;
import com.radaeli.create_horns.testutil.PacketCapture;
import com.radaeli.create_horns.testutil.TestWorldHarness;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/**
 * LOC-05 to LOC-10: the redstone modules of a Loconautics dashboard, bound straight to a horn or through a Redstone Link.
 * The items, the dashboard, the signals and the data of both mods are the real ones. Everything that names a class of
 * Loconautics is in {@link Bench}, which is only loaded with the mod.
 */
class LoconauticsPanelTest {
    @BeforeAll
    static void loadData() throws Exception {
        Assumptions.assumeTrue(ModList.get().isLoaded("loconautics"));
        BlockData.load();
    }

    @AfterAll
    static void unloadData() {
        if (ModList.get().isLoaded("loconautics")) BlockData.unload();
    }

    @BeforeEach
    void setup() {
        ConfigTestSupport.loadDefaults();
        ConfigTestSupport.loadCreateServerDefaults();
    }

    @AfterEach
    void teardown() {
        TestWorldHarness.resetGlobalState();
        ConfigTestSupport.resetAll();
        ConfigTestSupport.unloadCreateServer();
    }

    @Test
    @DisplayName("LOC-05: every registered horn takes the full range of a panel signal")
    void everyHornIsATarget() {
        Bench.everyHornIsATarget();
    }

    @Test
    @DisplayName("LOC-06: a button bound to a horn sounds it while pressed")
    void button() {
        Bench.forEveryHorn(bench -> {
            bench.bindToHorn(Bench.button());
            bench.press();
            bench.tick(1);
            bench.assertSounding(15);
            bench.tick(25);
            bench.assertSilent();
        });
    }

    @Test
    @DisplayName("LOC-07: a lever bound to a horn passes its strength on, and stops it at 0")
    void lever() {
        Bench.forEveryHorn(bench -> {
            bench.bindToHorn(Bench.lever());
            for (int power : new int[] {1, 7, 15, 4}) {
                bench.pull(power);
                bench.tick(3);
                bench.assertSounding(power);
            }
            bench.pull(0);
            bench.tick(3);
            bench.assertSilent();
        });
    }

    @Test
    @DisplayName("LOC-08: a switch bound to a horn holds it until it is switched off")
    void toggle() {
        Bench.forEveryHorn(bench -> {
            bench.bindToHorn(Bench.toggle());
            bench.press();
            bench.tick(60);
            bench.assertSounding(15);
            bench.press();
            bench.tick(3);
            bench.assertSilent();
        });
    }

    @Test
    @DisplayName("LOC-09: a button tuned to a frequency sounds the horn next to the Redstone Link")
    void buttonOverFrequency() {
        Bench.forEveryHorn(bench -> {
            bench.linkToHorn(Bench.button());
            bench.press();
            bench.tick(2);
            bench.assertSounding(15);
            bench.tick(25);
            bench.assertSilent();
        });
    }

    @Test
    @DisplayName("LOC-09: a lever tuned to a frequency passes its strength on through the Redstone Link")
    void leverOverFrequency() {
        Bench.forEveryHorn(bench -> {
            bench.linkToHorn(Bench.lever());
            bench.pull(7);
            bench.tick(3);
            bench.assertSounding(7);
            bench.pull(0);
            bench.tick(3);
            bench.assertSilent();
        });
    }

    @Test
    @DisplayName("LOC-09: a switch tuned to a frequency holds the horn next to the Redstone Link")
    void toggleOverFrequency() {
        Bench.forEveryHorn(bench -> {
            bench.linkToHorn(Bench.toggle());
            bench.press();
            bench.tick(60);
            bench.assertSounding(15);
            bench.press();
            bench.tick(3);
            bench.assertSilent();
        });
    }

    @Test
    @DisplayName("LOC-10: taking the module out of the dashboard, or unloading it, lets go of the horn")
    void losingTheModule() {
        Bench.forEveryHorn(bench -> {
            bench.bindToHorn(Bench.toggle());
            bench.press();
            bench.tick(5);
            bench.assertSounding(15);
            bench.removeModule();
            bench.assertSilent();

            bench.bindToHorn(Bench.toggle());
            bench.press();
            bench.tick(5);
            bench.assertSounding(15);
            bench.tickWithoutDashboard(10);
            bench.assertSilent();
        });
    }

    @Test
    @DisplayName("LOC-10: a module whose horn was broken is left unbound")
    void losingTheHorn() {
        Bench.forEveryHorn(bench -> {
            bench.bindToHorn(Bench.toggle());
            bench.press();
            bench.tick(5);
            bench.breakHorn();
            bench.tick(2);
            bench.assertUnbound();
        });
    }

    @Test
    @DisplayName("Gauges and valves send no redstone. A new redstone module in Loconautics fails here until it has its own test")
    void otherModules() {
        Bench.otherModules();
    }

    /** The block tags and data maps of Loconautics and of this mod, which the game reads when a world opens. */
    private static final class BlockData {
        private static Map<TagKey<Block>, List<Holder<Block>>> tagsBefore;

        static void load() throws Exception {
            tagsBefore = BuiltInRegistries.BLOCK.getTags()
                    .collect(Collectors.toMap(tag -> tag.getFirst(), tag -> tag.getSecond().stream().toList()));
            List<PackResources> packs = new ArrayList<>();
            for (String mod : List.of("loconautics", "create_horns")) {
                var location = new PackLocationInfo(mod, Component.literal(mod), PackSource.BUILT_IN, Optional.empty());
                packs.add(ResourcePackLoader.createPackForMod(ModList.get().getModFileById(mod)).openPrimary(location));
            }
            read(packs);
        }

        static void unload() {
            BuiltInRegistries.BLOCK.bindTags(tagsBefore);
        }

        private static void read(List<PackResources> packs) throws Exception {
            try (var resources = new MultiPackResourceManager(PackType.SERVER_DATA, packs)) {
                Map<TagKey<Block>, List<Holder<Block>>> tags = new HashMap<>();
                new TagLoader<Holder<Block>>(BuiltInRegistries.BLOCK::getHolder, Registries.tagsDirPath(Registries.BLOCK)).loadAndBuild(resources)
                        .forEach((id, blocks) -> tags.put(TagKey.create(Registries.BLOCK, id), List.copyOf(blocks)));
                BuiltInRegistries.BLOCK.bindTags(tags);
                var maps = new DataMapLoader(ICondition.IContext.EMPTY, RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY));
                maps.reload(CompletableFuture::completedFuture, resources, InactiveProfiler.INSTANCE, InactiveProfiler.INSTANCE,
                        Runnable::run, Runnable::run).get();
                maps.apply();
            }
        }
    }

    /** A horn, a dashboard out of its reach, and a player who uses them. */
    private static final class Bench implements AutoCloseable {
        private static final BlockPos HORN = new BlockPos(4, 70, 8);
        private static final BlockPos DASHBOARD = new BlockPos(4, 70, 20);

        /** Create names the dimension of a Redstone Link network. */
        private static final RegistryAccess REGISTRIES = new RegistryAccess.ImmutableRegistryAccess(Stream.concat(
                BuiltInRegistries.REGISTRY.stream(), Stream.of(new MappedRegistry<>(Registries.DIMENSION_TYPE, Lifecycle.stable()))).toList());

        private final TestWorldHarness world = new TestWorldHarness();
        private final PacketCapture packets = new PacketCapture();
        private final ServerPlayer player;
        private final HornDefinition definition;
        private final BlockPos clicked;
        private final HornBlockEntity horn;
        private final PanelBlockEntity dashboard;
        private final MockedStatic<TrainAdvancements> advancements = mockStatic(TrainAdvancements.class);
        private RedstoneLinkBlockEntity receiver;

        /** part: the half of a large horn that the player clicks. */
        private Bench(HornDefinition definition, HornPart part) {
            this.definition = definition;
            world.useBlockSignals();
            when(world.server().getLevel(world.level().dimension())).thenReturn(world.level());
            when(world.level().registryAccess()).thenReturn(REGISTRIES);
            when(world.level().getChunkSource()).thenReturn(mock(ServerChunkCache.class));
            player = world.addPlayer(UUID.randomUUID(), DASHBOARD.getCenter());
            horn = world.placeHorn(HORN, ModBlocks.get(definition).defaultBlockState());
            clicked = part == HornPart.BACK ? HORN : HORN.relative(horn.getBlockState().getValue(LargeHornBlock.FACING));
            DashboardBlock block = DashboardBlocks.DASHBOARDS.get(DyeColor.RED).get();
            dashboard = world.placeBlockEntity((PanelBlockEntity) block.newBlockEntity(DASHBOARD, block.defaultBlockState()));
            Create.REDSTONE_LINK_NETWORK_HANDLER.onLoadWorld(world.level());
        }

        static void forEveryHorn(Consumer<Bench> test) {
            assertFalse(HornRegistry.all().isEmpty());
            List<Executable> horns = new ArrayList<>();
            for (HornDefinition definition : HornRegistry.all()) {
                for (HornPart part : parts(definition)) {
                    horns.add(() -> {
                        try (Bench bench = new Bench(definition, part)) {
                            test.accept(bench);
                        } catch (Throwable problem) {
                            throw new AssertionError(definition.id() + " (" + part + "): " + problem, problem);
                        }
                    });
                }
            }
            assertAll(horns);
        }

        private static List<HornPart> parts(HornDefinition definition) {
            return ModBlocks.get(definition) instanceof LargeHornBlock ? List.of(HornPart.values()) : List.of(HornPart.BACK);
        }

        @Override
        public void close() {
            PanelSignals.clear();
            PanelDriveBus.clear();
            Create.REDSTONE_LINK_NETWORK_HANDLER.onUnloadWorld(world.level());
            advancements.close();
            packets.close();
            TestWorldHarness.resetGlobalState();
        }

        static Item button() {
            return BoilerBlocks.GAUGE_BUTTON_ITEM.get();
        }

        static Item lever() {
            return BoilerBlocks.GAUGE_LEVER_ITEM.get();
        }

        static Item toggle() {
            return BoilerBlocks.GAUGE_SWITCH_ITEM.get();
        }

        // --- what the player does ---

        /** Right-click as the game does it: the item comes before the block. Sneaking also clears a bound module. */
        private InteractionResult click(ItemStack stack, BlockPos pos, boolean sneaking) {
            when(player.isShiftKeyDown()).thenReturn(sneaking);
            when(player.getItemInHand(InteractionHand.MAIN_HAND)).thenReturn(stack);
            var context = new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(pos.getCenter(), Direction.UP, pos, false));
            InteractionResult first = stack.getItem().onItemUseFirst(stack, context);
            return first == InteractionResult.PASS ? stack.getItem().useOn(context) : first;
        }

        private void putOnDashboard(ItemStack stack) {
            assertEquals(InteractionResult.CONSUME, click(stack, DASHBOARD, false), "the module did not go on the dashboard");
        }

        void bindToHorn(Item module) {
            assertNotNull(RedstoneTargets.of(world.level().getBlockState(clicked)), "the module would be placed next to the horn, not bound to it");
            ItemStack stack = new ItemStack(module);
            assertEquals(InteractionResult.SUCCESS, click(stack, clicked, true), "the module did not bind");
            assertEquals(clicked, ((LinkBoundBlockItem) module).boundLink(stack));
            putOnDashboard(stack);
        }

        void linkToHorn(Item module) {
            BlockState state = AllBlocks.REDSTONE_LINK.getDefaultState().setValue(RedstoneLinkBlock.RECEIVER, true)
                    .setValue(RedstoneLinkBlock.FACING, Direction.UP);
            receiver = world.placeBlockEntity((RedstoneLinkBlockEntity) AllBlocks.REDSTONE_LINK.get().newBlockEntity(clicked.above(), state));
            // the link only has its frequency slots once it was read
            receiver.loadWithComponents(receiver.saveWithoutMetadata(REGISTRIES), REGISTRIES);
            receiver.tick();
            LinkBehaviour link = BlockEntityBehaviour.get(receiver, LinkBehaviour.TYPE);
            link.setFrequency(true, new ItemStack(Items.BRICK));
            link.setFrequency(false, new ItemStack(Items.BELL));
            putOnDashboard(new ItemStack(module));
            dashboard.setLinkFrequency(slot(), new ItemStack(Items.BRICK), new ItemStack(Items.BELL));
        }

        /** Where the only module is. */
        private PanelSlot slot() {
            return Stream.of(dashboard.slots()).filter(dashboard::hasPart).findFirst().orElseThrow();
        }

        void press() {
            dashboard.getPart(slot()).use(dashboard, slot(), player);
        }

        void pull(int power) {
            IPayloadContext context = mock(IPayloadContext.class);
            when(context.player()).thenReturn(player);
            when(context.enqueueWork(any(Runnable.class))).thenAnswer(call -> {
                call.<Runnable>getArgument(0).run();
                return null;
            });
            LeverSetPacket.handle(new LeverSetPacket(DASHBOARD, slot().ordinal(), power), context);
        }

        void removeModule() {
            assertTrue(dashboard.removePart(slot()));
        }

        void breakHorn() {
            world.setBlock(clicked, Blocks.AIR.defaultBlockState());
        }

        // --- time ---

        void tick(int ticks) {
            for (int i = 0; i < ticks; i++) {
                world.setTime(world.time() + 1);
                dashboard.tick();
                if (receiver != null) tickReceiver();
                endTick();
            }
        }

        void tickWithoutDashboard(int ticks) {
            for (int i = 0; i < ticks; i++) {
                world.setTime(world.time() + 1);
                endTick();
            }
        }

        /** The link tells its neighbours, which the mocked world does not pass on. */
        private void tickReceiver() {
            receiver.tick();
            BlockState state = world.level().getBlockState(clicked);
            state.handleNeighborChanged(world.level(), clicked, AllBlocks.REDSTONE_LINK.get(), receiver.getBlockPos(), false);
        }

        private void endTick() {
            HornServerHooks.tick(world.level());
            HornServerHooks.tick(world.server());
            PanelSignals.onServerTick(new ServerTickEvent.Post(() -> true, world.server()));
        }

        // --- what comes out ---

        void assertSounding(int strength) {
            assertTrue(horn.isPowered(), "no signal reached the horn");
            if (definition.isTunable()) {
                CompoundTag saved = horn.saveWithoutMetadata(REGISTRIES);
                assertEquals(strength, saved.getInt("Signal"));
            }
            if (!definition.tootsOnce(horn.noteIndex())) assertTrue(HornsApi.isHeld(world.level(), horn.source()), "the horn is not held");
        }

        void assertSilent() {
            assertFalse(horn.isPowered(), "the signal stayed on");
            assertFalse(HornsApi.isHeld(world.level(), horn.source()), "the horn is still held");
        }

        void assertUnbound() {
            assertNull(((RedstoneLinkedPart) dashboard.getPart(slot())).link());
        }

        // --- without a dashboard ---

        static void everyHornIsATarget() {
            assertNull(RedstoneTargets.of(Blocks.STONE.defaultBlockState()));
            assertNotNull(RedstoneTargets.of(Blocks.PISTON.defaultBlockState()), "the data of Loconautics was not read");
            for (HornDefinition definition : HornRegistry.all()) {
                RedstoneTarget target = RedstoneTargets.of(ModBlocks.get(definition).defaultBlockState());
                assertNotNull(target, definition.id() + " is not in the block tag create_horns:horns");
                for (int signal = 0; signal <= 15; signal++) assertEquals(signal, target.level(signal), definition.id().toString());
            }
        }

        static void otherModules() {
            var redstone = EnumSet.noneOf(PanelPartType.class);
            for (PanelPartType type : PanelPartType.values()) {
                if (type.read(new CompoundTag()) instanceof RedstoneLinkedPart) redstone.add(type);
            }
            assertEquals(EnumSet.of(PanelPartType.BUTTON, PanelPartType.LEVER, PanelPartType.SWITCH), redstone);

            HornDefinition horn = HornRegistry.all().iterator().next();
            try (Bench bench = new Bench(horn, HornPart.BACK)) {
                ItemStack valve = new ItemStack(BoilerBlocks.VALVE_ITEM.get());
                bench.click(valve, HORN, true);
                assertNull(ValveBlockItem.boundValve(valve));
            }
        }
    }
}
