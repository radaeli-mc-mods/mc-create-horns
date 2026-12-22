package com.radaeli.create_horns.content;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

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
import com.radaeli.create_horns.client.anim.DieselTrainHornAnimator;
import com.radaeli.create_horns.client.anim.EnvelopeProgress;
import com.radaeli.create_horns.registry.HornDefinitions;
import com.radaeli.create_horns.registry.ModBlocks;
import com.radaeli.create_horns.testutil.ConfigTestSupport;
import com.radaeli.create_horns.testutil.TestWorldHarness;

import static com.radaeli.create_horns.content.PreviewShapeTestSupport.world;
import static org.junit.jupiter.api.Assertions.*;

class DieselTrainHornPreviewBlockTest {
    @AfterEach
    void reset() {
        TestWorldHarness.resetGlobalState();
        ConfigTestSupport.resetAll();
    }

    @ParameterizedTest
    @EnumSource(Direction.class)
    void fiveRimsSurroundRecessedMouthsAndLeaveTheUpperGapOpen(Direction facing) {
        var level = EmptyBlockGetter.INSTANCE;
        var original = ModBlocks.get(HornDefinitions.DIESEL_TRAIN_HORN).defaultBlockState().setValue(HornBlock.FACING, facing);
        var preview = ModBlocks.all().get(ModBlocks.NEW_DIESEL_TRAIN_HORN).get().defaultBlockState().setValue(HornBlock.FACING, facing);
        assertFalse(Shapes.joinIsNotEmpty(original.getCollisionShape(level, BlockPos.ZERO),
                preview.getCollisionShape(level, BlockPos.ZERO), BooleanOp.NOT_SAME));
        var outline = preview.getShape(level, BlockPos.ZERO);
        var start = world(facing, 8, 12, -2);
        var end = world(facing, 8, 12, 18);
        assertNotNull(original.getShape(level, BlockPos.ZERO).clip(start, end, BlockPos.ZERO));
        assertNull(outline.clip(start, end, BlockPos.ZERO));

        for (var point : new double[][]{{3, 8, 2}, {8, 8, 3}, {13, 8, 5}, {5.5, 8, 8}, {8, 1, 10},
                {3, 9.5, 0}, {8, 9.5, 1}, {13, 9.5, 3}, {5, 12, 12}, {11, 12, 11}, {5, 13.5, 14}, {11, 13.5, 13}}) {
            boolean rear = point[1] >= 12;
            var hit = outline.clip(world(facing, point[0], point[1], rear ? 18 : -2),
                    world(facing, point[0], point[1], rear ? -2 : 18), BlockPos.ZERO);
            assertNotNull(hit);
            assertEquals(rear ? facing.getOpposite() : facing, hit.getDirection());
            assertEquals(0, hit.getLocation().distanceTo(world(facing, point[0], point[1], point[2])), 1e-7);
        }
    }

    private static float riserBottom(int i) throws IOException {
        String path = "/assets/create_horns/models/block/new_diesel_train_horn/chime_" + i + ".json";
        try (var stream = DieselTrainHornPreviewBlockTest.class.getResourceAsStream(path)) {
            assertNotNull(stream);
            var json = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
            for (var element : json.getAsJsonArray("elements")) {
                var cube = element.getAsJsonObject();
                if (cube.get("name").getAsString().equals("chime_" + i + "_riser"))
                    return cube.getAsJsonArray("from").get(1).getAsFloat();
            }
            return fail("Missing rear riser " + i);
        }
    }

    @Test
    void rearBellsStaySeatedDuringRecoilAndClearTheWall() throws IOException {
        float[] base = {riserBottom(4), riserBottom(5)};
        var animator = new DieselTrainHornAnimator();
        var env = new EnvelopeProgress();
        for (int tick = 0; tick < 90; tick++) {
            env.phase = tick < 9 ? HornPhase.ATTACK : tick < 40 ? HornPhase.SUSTAIN : HornPhase.RELEASE;
            env.envelope = tick < 40 ? 1 : 0;
            animator.tick(env);
            for (int step = 0; step < 4; step++) {
                float partial = step / 4f;
                env.seconds = (tick + partial) / 20;
                var pose = animator.pose(env, partial);
                var flange = pose[DieselTrainHornAnimator.MANIFOLD];
                float shift = flange.m32() * 16;
                assertTrue(9 + shift >= 8 && 11 + shift <= 15);
                // A point just inside each foot must remain below the moving manifold's top.
                for (int i = 0; i < 2; i++) {
                    var foot = new Vector3f(5 + i * 6, base[i] + .01f, 9.5f - i).div(16);
                    pose[DieselTrainHornAnimator.CHIME_4 + i].transformPosition(foot).mul(16);
                    assertTrue(foot.y < 9 && foot.z > 8 + shift && foot.z < 11 + shift);
                }
                for (int x : new int[]{3, 7}) {
                    for (int y : new int[]{10, 14}) {
                        var tip = new Vector3f(x, y, 14).div(16);
                        pose[DieselTrainHornAnimator.CHIME_4].transformPosition(tip);
                        assertTrue(tip.z < 1, "Rear lip intersects the wall");
                    }
                }
            }
        }
    }
}
