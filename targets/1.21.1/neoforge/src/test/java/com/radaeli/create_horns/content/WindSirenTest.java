package com.radaeli.create_horns.content;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import net.minecraft.world.phys.Vec3;

import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.contraptions.Contraption;

import com.radaeli.create_horns.CreateHorns;
import com.radaeli.create_horns.api.HornClientState;
import com.radaeli.create_horns.api.HornPhase;
import com.radaeli.create_horns.api.HornSource;
import com.radaeli.create_horns.api.HornsApi;
import com.radaeli.create_horns.api.PositionResolver;
import com.radaeli.create_horns.api.PositionResolvers;
import com.radaeli.create_horns.compat.create.ContraptionHorns;
import com.radaeli.create_horns.network.HornStartPayload;
import com.radaeli.create_horns.registry.HornDefinitions;
import com.radaeli.create_horns.registry.ModBlocks;
import com.radaeli.create_horns.testutil.BlockVehicles;
import com.radaeli.create_horns.testutil.ConfigTestSupport;
import com.radaeli.create_horns.testutil.PacketCapture;
import com.radaeli.create_horns.testutil.TestWorldHarness;
import com.radaeli.create_horns.tuning.BlastStyle;
import com.radaeli.create_horns.tuning.HornMode;
import com.radaeli.create_horns.tuning.HornTuning;
import com.radaeli.create_horns.tuning.HornTuning.Mood;

/** Covers matrix IDs VENTO-03 to VENTO-06: the wind siren on a vehicle that stands in for a sublevel. */
class WindSirenTest {
    private static final BlockPos POS = new BlockPos(5, 64, 5);
    private static final HornSource SOURCE = new HornSource(CreateHorns.id("test_vehicle"), POS, -1, Optional.empty());

    private TestWorldHarness world;
    private BlockVehicles vehicles;
    private PacketCapture packets;
    private WindSirenBlockEntity siren;
    /** Blocks per second, in the world. */
    private Vec3 velocity = Vec3.ZERO;
    /** Where the siren, which faces north on the vehicle, points in the world. */
    private Vec3 forward = new Vec3(0, 0, -1);

    @BeforeEach
    void setup() {
        ConfigTestSupport.loadDefaults();
        world = new TestWorldHarness();
        vehicles = new BlockVehicles(true);
        packets = new PacketCapture();
        PositionResolvers.register(SOURCE.kind(), new PositionResolver() {
            @Override
            public Vec3 resolve(Level level, HornSource source) {
                return Vec3.atCenterOf(source.pos());
            }

            @Override
            public Vec3 previousPosition(Level level, HornSource source) {
                return resolve(level, source).subtract(velocity.scale(1 / 20.0));
            }

            @Override
            public Vec3 forward(Level level, HornSource source) {
                return forward;
            }
        });
        siren = place(true);
    }

    @AfterEach
    void teardown() {
        packets.close();
        vehicles.close();
        TestWorldHarness.resetGlobalState();
        ConfigTestSupport.resetAll();
    }

    /** Set to sound with the wind. */
    private WindSirenBlockEntity place(boolean onVehicle) {
        WindSirenBlockEntity placed = placeNew(onVehicle);
        placed.setTuning(HornTuning.DEFAULT.with(HornMode.WIND));
        return placed;
    }

    private WindSirenBlockEntity placeNew(boolean onVehicle) {
        var state = ModBlocks.get(HornDefinitions.JERICHO_SIREN).defaultBlockState();
        return (WindSirenBlockEntity) world.placeHorn(new WindSirenBlockEntity(POS, state) {
            @Override
            public HornSource source() {
                return onVehicle ? SOURCE : super.source();
            }
        });
    }

    private void fly(double speed, int ticks) {
        velocity = forward.scale(speed);
        for (int i = 0; i < ticks; i++) {
            siren.tickWind();
            world.tickServer();
        }
    }

    /** As by default, with the signal gone. */
    private void engage(boolean engaged) {
        world.setPowered(POS, !engaged);
    }

    private boolean sounds() {
        return HornsApi.isHeld(world.level(), SOURCE);
    }

    @Test
    @DisplayName("VENTO-06: a siren follows the signal until it is set to Speed, and each mode keeps the blast style")
    void modes() {
        assertInstanceOf(WindSirenBlockEntity.class, world.placeHorn(POS.above(9), siren.getBlockState()));
        world.addPlayer(UUID.randomUUID(), Vec3.atCenterOf(POS));
        siren = placeNew(true);
        assertEquals(HornMode.REDSTONE, siren.tuning().mode());
        assertEquals(4, siren.getAllBehaviours().size());
        siren.setTuning(new HornTuning(Mood.DARK, 9, BlastStyle.NORMAL));
        world.setPowered(POS, true);
        fly(0, 60);
        assertTrue(sounds(), "the signal alone sounds it");
        assertEquals(HornClientState.NO_WIND, siren.hornClientState().wind());

        siren.setTuning(siren.tuning().with(HornMode.WIND));
        assertFalse(HornsApi.isActive(world.level(), SOURCE), "the signal now disengages it");
        fly(35, 60);
        assertFalse(sounds());
        world.setPowered(POS, false);
        fly(35, 60);
        assertTrue(sounds());
        assertEquals(15, siren.signal);
        HornStartPayload start = packets.ofType(HornStartPayload.class).getLast();
        assertEquals(new HornTuning(Mood.DARK, 9, BlastStyle.EXPRESSIVE, HornMode.WIND, false), HornTuning.decode(start.note()));
        assertEquals(new HornTuning(Mood.DARK, 9, BlastStyle.NORMAL, HornMode.WIND, false), siren.tuning());

        siren.setTuning(siren.tuning().with(HornMode.REDSTONE));
        assertFalse(HornsApi.isActive(world.level(), SOURCE), "without a signal");
        world.setPowered(POS, true);
        fly(0, 60);
        assertTrue(sounds());
        world.setPowered(POS, false);
        fly(35, 100);
        assertFalse(HornsApi.isActive(world.level(), SOURCE), "the speed means nothing now");
    }

    @Test
    @DisplayName("VENTO-06: a siren set to Speed sounds with the signal where no mod makes vehicles, and is set to Speed again with one")
    void withoutVehicles() {
        vehicles.close();
        vehicles = new BlockVehicles(false);
        siren = place(true);
        world.setPowered(POS, true);
        fly(0, 5);
        assertTrue(sounds());
        CompoundTag saved = siren.saveWithoutMetadata(RegistryAccess.EMPTY);
        assertEquals(HornMode.WIND, HornTuning.decode(HornDefinitions.JERICHO_SIREN.savedNote(saved)).mode());
        assertFalse(HornDefinitions.JERICHO_SIREN.soundsWithWind(siren.noteIndex()));
        assertFalse(HornDefinitions.BRASS_BUGLE.soundsWithWind(siren.noteIndex()));
    }

    @Test
    @DisplayName("VENTO-03: tuned so, the signal engages it instead, also after a visit to Redstone; swapping in flight winds it down")
    void signalEngages() {
        fly(35, 60);
        assertTrue(sounds(), "engaged without a signal");
        siren.setTuning(siren.tuning().withSignalEngages(true));
        assertEquals(HornPhase.RELEASE, HornsApi.phase(world.level(), SOURCE));
        fly(35, 100);
        assertEquals(HornPhase.IDLE, HornsApi.phase(world.level(), SOURCE));
        siren.setTuning(siren.tuning().with(HornMode.REDSTONE));
        siren.setTuning(siren.tuning().with(HornMode.WIND));
        assertTrue(siren.tuning().signalEngages());
        fly(35, 60);
        assertFalse(sounds());
        world.setPowered(POS, true);
        fly(35, 60);
        assertEquals(15, siren.signal);
        assertTrue(sounds());

        CompoundTag saved = siren.saveWithoutMetadata(RegistryAccess.EMPTY);
        siren.invalidate();
        siren = place(true);
        siren.loadWithComponents(saved, RegistryAccess.EMPTY);
        fly(35, 60);
        assertTrue(sounds(), "engaged after a reload");
        world.setPowered(POS, false);
        fly(35, 100);
        assertFalse(sounds());
    }

    @Test
    @DisplayName("VENTO-03: it starts at 15 blocks/s and peaks at 35; a signal winds it down")
    void engagedByDefault() {
        engage(false);
        fly(35, 60);
        assertFalse(sounds(), "disengaged");
        fly(0, 60);
        engage(true);
        fly(0, 20);
        assertFalse(sounds(), "engaged and still");
        fly(14, 60);
        assertFalse(sounds(), "too slow");
        fly(15.5, 60);
        assertTrue(sounds());
        assertEquals(1, siren.signal);
        fly(25, 60);
        assertEquals(8, siren.signal);
        fly(35, 60);
        assertEquals(15, siren.signal);
        engage(false);
        fly(35, 2);
        assertEquals(HornPhase.RELEASE, HornsApi.phase(world.level(), SOURCE));
        fly(35, 100);
        assertEquals(HornPhase.IDLE, HornsApi.phase(world.level(), SOURCE));
        engage(true);
        fly(35, 2);
        assertTrue(sounds(), "engaged again in flight");
        fly(0, 60);
        assertFalse(sounds(), "the vehicle stopped");
    }

    @Test
    @DisplayName("VENTO-03: only the speed along the siren counts, tilted with the vehicle: all of a dive, none of a fall or a retreat")
    void speedAlongTheSiren() {
        engage(true);
        velocity = new Vec3(0, -40, 0);
        for (int i = 0; i < 60; i++) siren.tickWind();
        assertFalse(sounds(), "falling flat");
        fly(-40, 60);
        assertFalse(sounds(), "backwards");
        forward = new Vec3(0, -0.96, -0.28);
        fly(36, 60);
        assertEquals(15, siren.signal, "a steep dive");
    }

    @Test
    @DisplayName("VENTO-03: neither a click nor standing in the world sounds it, and Create contraptions leave it out")
    void onlyTheWind() {
        engage(true);
        assertFalse(siren.click(mock(Player.class)));
        assertFalse(sounds());
        siren = place(false);
        engage(true);
        fly(35, 60);
        assertEquals(0, siren.signal);
        assertTrue(HornDefinitions.JERICHO_SIREN.supportsTrainWhistle(), "in the other mode");
        for (HornMode mode : HornMode.values()) {
            siren.setTuning(siren.tuning().with(mode));
            var contraption = mock(Contraption.class);
            var entity = mock(AbstractContraptionEntity.class);
            when(entity.getContraption()).thenReturn(contraption);
            var info = new StructureBlockInfo(POS, siren.getBlockState(), siren.saveWithoutMetadata(RegistryAccess.EMPTY));
            when(contraption.getBlocks()).thenReturn(Map.of(POS, info));
            assertEquals(mode == HornMode.WIND ? 0 : 1, ContraptionHorns.horns(entity).size(), mode.name());
        }
    }

    @Test
    @DisplayName("NET-12: 400 blocks away, every level reaches the listener without starting the siren again")
    void heardFromAfar() {
        world.addPlayer(UUID.randomUUID(), Vec3.atCenterOf(POS).add(0, 0, 400));
        fly(16, 30);
        fly(35, 60);
        var starts = packets.ofType(HornStartPayload.class);
        assertFalse(starts.getFirst().sync());
        assertEquals(1, starts.stream().filter(start -> !start.sync()).count());
        int before = 0;
        for (HornStartPayload start : starts) {
            assertTrue(HornTuning.signal(start.note()) > before, "only what changed");
            before = HornTuning.signal(start.note());
        }
        assertEquals(15, before);

        packets.clear();
        world.addPlayer(UUID.randomUUID(), Vec3.atCenterOf(POS).add(0, 440, 0));
        fly(35, 8);
        assertEquals(1, packets.ofType(HornStartPayload.class).size());
        assertEquals(15, HornTuning.signal(packets.ofType(HornStartPayload.class).getFirst().note()), "joined at the level of now");
    }

    @Test
    @DisplayName("VENTO-04: blocks all around the siren and in front of it do not silence it")
    void walledIn() {
        for (Direction side : Direction.values()) world.setBlock(POS.relative(side), Blocks.STONE.defaultBlockState());
        world.setBlock(POS.north(2), Blocks.STONE.defaultBlockState());
        engage(true);
        fly(35, 60);
        assertTrue(sounds());
        assertEquals(15, siren.signal);
    }

    @Test
    @DisplayName("VENTO-05: it stays engaged after a reload, does not save the wind, and is not left sounding when unloaded")
    void reload() {
        engage(true);
        fly(35, 60);
        CompoundTag saved = siren.saveWithoutMetadata(RegistryAccess.EMPTY);
        assertFalse(saved.contains("Signal"));
        assertEquals(15, siren.getUpdateTag(RegistryAccess.EMPTY).getInt("Signal"));
        assertFalse(siren.getUpdateTag(RegistryAccess.EMPTY).getBoolean("Powered"));

        siren.invalidate();
        assertFalse(HornsApi.isActive(world.level(), SOURCE));

        siren = place(true);
        siren.loadWithComponents(saved, RegistryAccess.EMPTY);
        fly(0, 5);
        assertFalse(sounds());
        fly(35, 60);
        assertEquals(15, siren.signal);
        assertTrue(sounds());
    }
}
