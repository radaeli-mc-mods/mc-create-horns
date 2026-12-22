package com.radaeli.create_horns.content;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import com.google.gson.JsonParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import org.joml.Vector3f;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import com.radaeli.create_horns.api.HornPhase;
import com.radaeli.create_horns.client.anim.SteamChimeWhistleAnimator;
import com.radaeli.create_horns.client.anim.EnvelopeProgress;
import com.radaeli.create_horns.registry.HornDefinitions;
import com.radaeli.create_horns.registry.ModBlocks;
import com.radaeli.create_horns.testutil.ConfigTestSupport;
import com.radaeli.create_horns.testutil.TestWorldHarness;

import static com.radaeli.create_horns.content.PreviewShapeTestSupport.world;
import static org.junit.jupiter.api.Assertions.*;

class SteamChimeWhistlePreviewBlockTest {
    @AfterEach
    void reset() {
        TestWorldHarness.resetGlobalState();
        ConfigTestSupport.resetAll();
    }

    @ParameterizedTest
    @EnumSource(Direction.class)
    void capsAndValveRespondAtTheirOwnDepthsAndLeaveTheSideGapOpen(Direction facing) {
        var level = EmptyBlockGetter.INSTANCE;
        var original = ModBlocks.get(HornDefinitions.STEAM_CHIME_WHISTLE).defaultBlockState().setValue(HornBlock.FACING, facing);
        var preview = ModBlocks.all().get(ModBlocks.NEW_STEAM_CHIME_WHISTLE).get().defaultBlockState().setValue(HornBlock.FACING, facing);
        assertFalse(Shapes.joinIsNotEmpty(original.getCollisionShape(level, BlockPos.ZERO),
                preview.getCollisionShape(level, BlockPos.ZERO), BooleanOp.NOT_SAME));
        var outline = preview.getShape(level, BlockPos.ZERO);
        var start = world(facing, 14, 5, -2);
        var end = world(facing, 14, 5, 18);
        assertNotNull(original.getShape(level, BlockPos.ZERO).clip(start, end, BlockPos.ZERO));
        assertNull(outline.clip(start, end, BlockPos.ZERO));

        for (var point : new double[][]{{8, 9.5, 0}, {6, 6.5, 2}, {10, 6.5, 4}, {14, 8, 7},
                {13.5, 10, 11}, {12.5, 7, 12}, {4.25, 10, 10}, {4.25, 4.25, 15}}) {
            var hit = outline.clip(world(facing, point[0], point[1], -2),
                    world(facing, point[0], point[1], 18), BlockPos.ZERO);
            assertNotNull(hit);
            assertEquals(facing, hit.getDirection());
            assertEquals(0, hit.getLocation().distanceTo(world(facing, point[0], point[1], point[2])), 1e-7);
        }
    }

    private static Map<String, Float> endPlanes(String id) throws IOException {
        Map<String, Float> planes = new HashMap<>();
        String path = "/assets/create_horns/models/block/" + id + "/chimes.json";
        try (var stream = SteamChimeWhistlePreviewBlockTest.class.getResourceAsStream(path)) {
            assertNotNull(stream);
            var json = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
            for (var element : json.getAsJsonArray("elements")) {
                var cube = element.getAsJsonObject();
                planes.put(cube.get("name").getAsString(), cube.getAsJsonArray("to").get(2).getAsFloat());
            }
        }
        return planes;
    }

    @Test
    void liftKeepsAllSeatsAndRodInsideBowlWhereOriginalSeparates() throws IOException {
        var original = endPlanes("steam_chime_whistle");
        var preview = endPlanes("new_steam_chime_whistle");
        boolean originalSeparated = false;
        var seats = new String[]{"pipe_low_seat", "pipe_mid_seat", "pipe_high_seat", "center_rod"};
        var animator = new SteamChimeWhistleAnimator();
        var env = new EnvelopeProgress();
        for (int tick = 0; tick < 90; tick++) {
            env.phase = tick < 14 ? HornPhase.ATTACK : tick < 40 ? HornPhase.SUSTAIN : HornPhase.RELEASE;
            env.envelope = tick < 40 ? 1 : 0;
            animator.tick(env);
            for (int step = 0; step < 4; step++) {
                float partial = step / 4f;
                env.seconds = (tick + partial) / 20;
                var pose = animator.pose(env, partial);
                var matrix = pose[SteamChimeWhistleAnimator.CHIMES];
                var old = new Vector3f(8, 9.5f, original.get("pipe_low_slit")).div(16);
                originalSeparated |= matrix.transformPosition(old).z * 16 < 10;
                int index = 0;
                for (float[] p : new float[][]{{8, 9.5f}, {6, 6.5f}, {10, 6.5f}, {8, 7}}) {
                    var tip = new Vector3f(p[0], p[1], preview.get(seats[index++])).div(16);
                    assertTrue(matrix.transformPosition(tip).z * 16 > 10, "Lost contact with bowl");
                }
            }
        }
        assertTrue(originalSeparated);
    }
}
