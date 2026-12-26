package com.radaeli.create_horns.content;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import com.radaeli.create_horns.CreateHorns;
import com.radaeli.create_horns.api.HornPhase;
import com.radaeli.create_horns.api.HornSource;
import com.radaeli.create_horns.api.HornsApi;
import com.radaeli.create_horns.api.PositionResolver;
import com.radaeli.create_horns.api.PositionResolvers;
import com.radaeli.create_horns.compat.create.ContraptionHorns;
import com.radaeli.create_horns.registry.HornPrototypes;
import com.radaeli.create_horns.registry.ModBlocks;
import com.radaeli.create_horns.testutil.ConfigTestSupport;
import com.radaeli.create_horns.testutil.PacketCapture;
import com.radaeli.create_horns.testutil.TestWorldHarness;
import com.radaeli.create_horns.tuning.BlastStyle;

/** Covers matrix IDs VENTO-03 to VENTO-05: the wind siren on a vehicle that stands in for a sublevel. */
class WindSirenTest {
    private static final BlockPos POS = new BlockPos(5, 64, 5);
    private static final HornSource SOURCE = new HornSource(CreateHorns.id("test_vehicle"), POS, -1, Optional.empty());

    private TestWorldHarness world;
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
        TestWorldHarness.resetGlobalState();
        ConfigTestSupport.resetAll();
    }

    private WindSirenBlockEntity place(boolean onVehicle) {
        var state = ModBlocks.get(HornPrototypes.JERICHO_SIREN).defaultBlockState();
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

    private boolean sounds() {
        return HornsApi.isHeld(world.level(), SOURCE);
    }

    @Test
    @DisplayName("VENTO-03: the block brings its own block entity, always Expressive and without a blast style to choose")
    void blockEntity() {
        BlockPos other = POS.above(9);
        assertInstanceOf(WindSirenBlockEntity.class, world.placeHorn(other, siren.getBlockState()));
        assertEquals(BlastStyle.EXPRESSIVE, siren.tuning().style());
        assertEquals(1, siren.getAllBehaviours().size());
    }

    @Test
    @DisplayName("VENTO-03: a signal alone is silent; armed, it starts at 15 blocks/s and peaks at 35; disarming winds it down")
    void armedByRedstoneSoundedByWind() {
        fly(35, 60);
        assertFalse(sounds(), "disarmed");
        fly(0, 60);
        world.setPowered(POS, true);
        fly(0, 20);
        assertFalse(sounds(), "armed and still");
        fly(14, 60);
        assertFalse(sounds(), "too slow");
        fly(15.5, 60);
        assertTrue(sounds());
        assertEquals(1, siren.signal);
        fly(25, 60);
        assertEquals(8, siren.signal);
        fly(35, 60);
        assertEquals(15, siren.signal);
        world.setPowered(POS, false);
        fly(35, 2);
        assertEquals(HornPhase.RELEASE, HornsApi.phase(world.level(), SOURCE));
        fly(35, 100);
        assertEquals(HornPhase.IDLE, HornsApi.phase(world.level(), SOURCE));
        world.setPowered(POS, true);
        fly(35, 2);
        assertTrue(sounds(), "armed again in flight");
        fly(0, 60);
        assertFalse(sounds(), "the vehicle stopped");
    }

    @Test
    @DisplayName("VENTO-03: only the speed along the siren counts, tilted with the vehicle: all of a dive, none of a fall or a retreat")
    void speedAlongTheSiren() {
        world.setPowered(POS, true);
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
        world.setPowered(POS, true);
        assertFalse(siren.click(mock(Player.class)));
        assertFalse(sounds());
        siren = place(false);
        world.setPowered(POS, true);
        fly(35, 60);
        assertEquals(0, siren.signal);
        assertEquals(null, ContraptionHorns.definition(siren.getBlockState()));
        assertFalse(HornPrototypes.JERICHO_SIREN.supportsTrainWhistle());
    }

    @Test
    @DisplayName("VENTO-04: a wall in front or a block beside silences it; a fence, a lever and what is far away do not")
    void openAir() {
        world.setPowered(POS, true);
        record Case(BlockPos pos, Block block, boolean open) {}
        for (Case c : new Case[] {
                new Case(POS.north(), Blocks.STONE, false),
                new Case(POS.north(WindSirenBlockEntity.OPEN_BLOCKS), Blocks.GLASS, false),
                new Case(POS.north(3), Blocks.STONE_SLAB, false),
                new Case(POS.north(WindSirenBlockEntity.OPEN_BLOCKS + 1), Blocks.STONE, true),
                new Case(POS.east(), Blocks.STONE, false),
                new Case(POS.above(), Blocks.STONE, false),
                new Case(POS.south(), Blocks.STONE, true), // what it is mounted on
                new Case(POS.west(), Blocks.LEVER, true),
                new Case(POS.west(), Blocks.OAK_FENCE, true)}) {
            world.setBlock(c.pos(), c.block().defaultBlockState());
            fly(0, 60);
            fly(35, 60);
            assertEquals(c.open(), sounds(), c.toString());
            world.setBlock(c.pos(), Blocks.AIR.defaultBlockState());
        }
    }

    @Test
    @DisplayName("VENTO-04: it looks around once when the vehicle sets off, then only after a change next to it, at most once a second")
    void looksOnce() {
        world.setPowered(POS, true);
        fly(35, 60);
        assertTrue(sounds());
        clearInvocations(world.level());
        fly(35, 400);
        verify(world.level(), never()).getBlockState(any(BlockPos.class));

        world.setBlock(POS.north(), Blocks.STONE.defaultBlockState());
        siren.updateRedstone(true); // as any neighbour update does
        fly(35, 2);
        assertFalse(sounds());
        world.setBlock(POS.north(), Blocks.AIR.defaultBlockState());
        siren.updateRedstone(true);
        fly(35, 5);
        assertFalse(sounds(), "less than a second later");
        fly(35, 20);
        assertTrue(sounds());
    }

    @Test
    @DisplayName("VENTO-05: it stays armed after a reload, does not save the wind, and is not left sounding when unloaded")
    void reload() {
        world.setPowered(POS, true);
        fly(35, 60);
        CompoundTag saved = siren.saveWithoutMetadata(RegistryAccess.EMPTY);
        assertFalse(saved.contains("Signal"));
        assertEquals(15, siren.getUpdateTag(RegistryAccess.EMPTY).getInt("Signal"));
        assertTrue(siren.getUpdateTag(RegistryAccess.EMPTY).getBoolean("Powered"));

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
