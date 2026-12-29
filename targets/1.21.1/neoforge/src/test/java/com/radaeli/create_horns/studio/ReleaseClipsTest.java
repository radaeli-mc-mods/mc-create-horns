package com.radaeli.create_horns.studio;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.minecraft.util.Mth;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.radaeli.create_horns.content.HornBlockEntity;
import com.radaeli.create_horns.showcase.ShowcaseScenes;
import com.radaeli.create_horns.showcase.ShowcaseServerController;
import com.radaeli.create_horns.showcase.clip.Clip;
import com.radaeli.create_horns.showcase.clip.ClipStage;
import com.radaeli.create_horns.showcase.clip.Clips;
import com.radaeli.create_horns.showcase.clip.Take;
import com.radaeli.create_horns.showcase.symphony.MovementClip;
import com.radaeli.create_horns.showcase.symphony.PreludeScreenClip;
import com.radaeli.create_horns.showcase.symphony.SymphonyClip;
import com.radaeli.create_horns.testutil.ConfigTestSupport;
import com.radaeli.create_horns.testutil.TestWorldHarness;

import static org.junit.jupiter.api.Assertions.*;

class ReleaseClipsTest {
    private static final int SHORTEST_SHOT = 12;

    private static final double REACH = 4.5;

    @AfterEach
    void reset() {
        TestWorldHarness.resetGlobalState();
        ConfigTestSupport.resetAll();
    }

    private static List<BlockPos> horns(ServerLevel level, BlockPos origin) {
        return BlockPos.betweenClosedStream(origin.offset(-6, 0, -1), origin.offset(6, 8, 6))
                .filter(pos -> level.getBlockEntity(pos) instanceof HornBlockEntity).map(BlockPos::immutable).toList();
    }

    @Test
    @DisplayName("Every shot of the 0.3.0 script without vehicles has a command, and none hides a scene of the first video")
    void everyShotHasACommand() {
        Set<String> ids = new HashSet<>();
        for (Clip clip : Clips.ALL) {
            assertTrue(ids.add(clip.id()), clip.id());
            assertTrue(ShowcaseScenes.byId(clip.id()).isEmpty(), clip.id());
        }
        for (String id : ShowcaseServerController.REMADE_SCENE_IDS) assertTrue(ShowcaseScenes.byId(id).isPresent(), id);
        Set<Integer> scenes = new HashSet<>();
        Clips.ALL.forEach(clip -> scenes.add(clip.scene()));
        assertEquals(Set.of(4, 5, 7, 9), scenes);
        // The two of 1.20.1 play only there, and the concert hall only here
        assertEquals(Stream.concat(Clips.ALL.stream().filter(clip -> clip.scene() != 7), Stream.of(SymphonyClip.CLIP, MovementClip.CLIP, PreludeScreenClip.CLIP)).toList(),
                ShowcaseServerController.RELEASE_CLIPS);
        assertTrue(ids.add(SymphonyClip.CLIP.id()));
        assertTrue(ShowcaseScenes.byId(SymphonyClip.CLIP.id()).isEmpty());
    }

    @Test
    @DisplayName("Nothing in a clip happens after its end, and the horns are on its stage")
    void clipsAreWhole() {
        var level = new TestWorldHarness().level();
        for (Clip clip : Clips.ALL) {
            BlockPos origin = ClipStage.origin(Clips.ALL.indexOf(clip));
            Take take = clip.take(origin);
            assertFalse(take.cues().isEmpty(), clip.id());
            for (Take.Cue cue : take.cues()) assertTrue(cue.tick() >= 0 && cue.tick() < take.length(), clip.id());
            clip.set().accept(level, origin);
            int expected = clip == Clips.BIKE_BELL_OUTRO ? 0 : clip == Clips.TUNING_CLIPBOARD ? 2 : 1;
            assertEquals(expected, horns(level, origin).size(), clip.id());
        }
    }

    @Test
    @DisplayName("The horns used by hand are within reach of the camera during the whole clip")
    void hornsAreWithinReach() {
        var level = new TestWorldHarness().level();
        for (Clip clip : Stream.of(Clips.TUNING_SCREEN, Clips.TUNING_CLIPBOARD).toList()) {
            BlockPos origin = ClipStage.origin(Clips.ALL.indexOf(clip));
            clip.set().accept(level, origin);
            Take take = clip.take(origin);
            for (BlockPos horn : horns(level, origin)) {
                for (int tick = 0; tick <= take.length(); tick++) {
                    assertTrue(take.pose(tick).eyes().distanceTo(Vec3.atCenterOf(horn)) < REACH, clip.id() + " tick " + tick);
                }
            }
        }
    }

    @Test
    @DisplayName("No clip goes back and forth between two shots, and a camera among blocks has no body")
    void shotsDoNotFight() {
        for (Clip clip : ShowcaseServerController.RELEASE_CLIPS) {
            Take take = clip.take(clip.place() == null ? BlockPos.ZERO : clip.place().origin());
            if (clip.place() != null) assertTrue(take.isGhost(), clip.id() + " would get stuck in its scenery");
            int cut = -SHORTEST_SHOT;
            Take.Pose before = take.pose(0);
            for (int tick = 1; tick <= take.length(); tick++) {
                Take.Pose now = take.pose(tick);
                boolean jump = now.eyes().distanceTo(before.eyes()) > 1.2 || Math.abs(Mth.wrapDegrees(now.yaw() - before.yaw())) > 25;
                if (jump) {
                    assertTrue(tick - cut >= SHORTEST_SHOT, clip.id() + " shows a shot only from tick " + cut + " to " + tick);
                    cut = tick;
                }
                before = now;
            }
        }
    }
}
