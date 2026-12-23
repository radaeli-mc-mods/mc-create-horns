package com.radaeli.create_horns.content;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornPhase;
import com.radaeli.create_horns.client.anim.EnvelopeProgress;
import com.radaeli.create_horns.client.anim.HornAnimator;
import com.radaeli.create_horns.client.anim.JerichoSirenAnimator;
import com.radaeli.create_horns.client.anim.UprightWhistleAnimator;
import com.radaeli.create_horns.registry.HornDefinitions;
import com.radaeli.create_horns.registry.ModBlocks;
import com.radaeli.create_horns.testutil.ConfigTestSupport;
import com.radaeli.create_horns.testutil.TestWorldHarness;

import static com.radaeli.create_horns.content.HornShapeTestSupport.assertCollision;
import static com.radaeli.create_horns.content.HornShapeTestSupport.world;
import static org.junit.jupiter.api.Assertions.*;

/** VIS-07, VIS-08: Jericho Siren, Ocean Liner Whistle and British Twin Whistle against their exported meshes. */
class NewHornShapeTest {
    private static final EmptyBlockGetter LEVEL = EmptyBlockGetter.INSTANCE;

    @AfterEach
    void reset() {
        TestWorldHarness.resetGlobalState();
        ConfigTestSupport.resetAll();
    }

    private static BlockState state(HornDefinition def, Direction facing) {
        return ModBlocks.get(def).defaultBlockState().setValue(HornBlock.FACING, facing);
    }

    private static void assertHits(BlockState state, Direction facing, double x, double y, double z) {
        var hit = state.getShape(LEVEL, BlockPos.ZERO).clip(world(facing, x, y, -2), world(facing, x, y, 18), BlockPos.ZERO);
        assertNotNull(hit, x + ", " + y);
        assertEquals(facing, hit.getDirection());
        assertEquals(0, hit.getLocation().distanceTo(world(facing, x, y, z)), 1e-6);
    }

    private static void assertMisses(BlockState state, Direction facing, double[] from, double[] to) {
        assertNull(state.getShape(LEVEL, BlockPos.ZERO).clip(world(facing, from[0], from[1], from[2]),
                world(facing, to[0], to[1], to[2]), BlockPos.ZERO));
    }

    private static Map<String, JsonObject> mesh(String id, String... files) throws IOException {
        Map<String, JsonObject> out = new HashMap<>();
        for (String file : files) {
            String path = "/assets/create_horns/models/block/" + id + "/" + file + ".json";
            try (var stream = NewHornShapeTest.class.getResourceAsStream(path)) {
                assertNotNull(stream, path);
                var json = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
                for (var element : json.getAsJsonArray("elements")) {
                    var cube = element.getAsJsonObject();
                    assertNull(out.put(cube.get("name").getAsString(), cube), "Duplicate cube in " + path);
                }
            }
        }
        return out;
    }

    private static float[] corner(JsonObject cube, String end) {
        var a = cube.getAsJsonArray(end);
        return new float[]{a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat()};
    }

    /** The eight corners in model pixels, with the cube's own rest rotation about Z applied. */
    private static Vector3f[] corners(JsonObject cube) {
        float[] a = corner(cube, "from"), b = corner(cube, "to");
        var m = new Matrix4f();
        if (cube.has("rotation")) {
            var r = cube.getAsJsonObject("rotation");
            assertEquals("z", r.get("axis").getAsString());
            var o = r.getAsJsonArray("origin");
            float x = o.get(0).getAsFloat(), y = o.get(1).getAsFloat(), z = o.get(2).getAsFloat();
            m.translate(x, y, z).rotateZ((float) Math.toRadians(r.get("angle").getAsFloat())).translate(-x, -y, -z);
        }
        var out = new Vector3f[8];
        for (int i = 0; i < 8; i++) {
            out[i] = m.transformPosition(new Vector3f((i & 1) == 0 ? a[0] : b[0], (i & 2) == 0 ? a[1] : b[1], (i & 4) == 0 ? a[2] : b[2]));
        }
        return out;
    }

    @ParameterizedTest
    @EnumSource(Direction.class)
    @DisplayName("VIS-07: Jericho selects blades, hub, nose and plate, and leaves the empty quadrants open")
    void jerichoOutline(Direction facing) {
        var state = state(HornDefinitions.JERICHO_SIREN, facing);
        assertCollision(state, facing, new double[]{4, 4, 5, 12, 12, 16}, new double[]{5.5, 5.5, 0, 10.5, 10.5, 5});
        assertHits(state, facing, 8, 8, 0); // nut
        assertHits(state, facing, 6, 13, 1); // upper blade
        assertHits(state, facing, 10, 3, 1); // lower blade
        assertHits(state, facing, 10.75, 9.5, 5); // nose
        assertHits(state, facing, 11.75, 9.5, 7); // ring
        assertMisses(state, facing, new double[]{11, 13, -2}, new double[]{11, 13, 18});
        assertMisses(state, facing, new double[]{5, 3, -2}, new double[]{5, 3, 18});
        // Between hub and ring only the shaft and the nose are solid.
        assertMisses(state, facing, new double[]{-2, 10, 4}, new double[]{18, 10, 4});
    }

    @ParameterizedTest
    @EnumSource(Direction.class)
    @DisplayName("VIS-08: Whistles select each bell at its own height and leave the gaps between them open")
    void whistleOutlines(Direction facing) {
        var liner = state(HornDefinitions.OCEAN_LINER_WHISTLE, facing);
        assertCollision(liner, facing, new double[]{4, 4, 15, 12, 12, 16}, new double[]{5, 5, 0, 11, 11, 15},
                new double[]{0, 6.5, 3, 3, 9.5, 14}, new double[]{13, 6.5, 5, 16, 9.5, 14}, new double[]{3, 7, 12, 13, 9, 14});
        assertHits(liner, facing, 8, 8, 0);
        assertHits(liner, facing, 1.5, 8, 3);
        assertHits(liner, facing, 14.5, 8, 5);
        assertHits(liner, facing, 8, 1.5, 12); // grip
        for (double x : new double[]{4, 12}) assertMisses(liner, facing, new double[]{x, -2, 6}, new double[]{x, 18, 6});
        assertMisses(liner, facing, new double[]{1.5, -2, 15}, new double[]{1.5, 18, 15}); // under the manifold end
        assertMisses(liner, facing, new double[]{6, -2, 10}, new double[]{6, 18, 10}); // steam gap beside the rod

        var british = state(HornDefinitions.BRITISH_WHISTLE, facing);
        assertCollision(british, facing, new double[]{1, 4, 14, 15, 12, 16}, new double[]{2, 5, 0, 8, 11, 14},
                new double[]{11, 6, 3, 15, 10, 14});
        assertHits(british, facing, 5, 8, 0);
        assertHits(british, facing, 13, 8, 3);
        assertHits(british, facing, 9.5, 8, 10); // grip
        assertHits(british, facing, 1.5, 4.5, 15); // plate
        assertMisses(british, facing, new double[]{9.5, -2, 8}, new double[]{9.5, 18, 8});
        assertMisses(british, facing, new double[]{3, -2, 10}, new double[]{3, 18, 10});
    }

    @ParameterizedTest
    @ValueSource(strings = {"ocean_liner_whistle", "british_whistle"})
    @DisplayName("VIS-08: Whistle outlines equal the item mesh, and block plus lever make up the item")
    void whistleOutlineMatchesMesh(String id) throws IOException {
        var item = mesh(id, "item");
        assertEquals(mesh(id, "block", "lever").keySet(), item.keySet());
        var expected = Shapes.empty();
        for (var cube : item.values()) {
            float[] a = corner(cube, "from"), b = corner(cube, "to");
            expected = Shapes.or(expected, net.minecraft.world.level.block.Block.box(a[0], a[1], a[2], b[0], b[1], b[2]));
        }
        var def = id.startsWith("ocean") ? HornDefinitions.OCEAN_LINER_WHISTLE : HornDefinitions.BRITISH_WHISTLE;
        assertFalse(Shapes.joinIsNotEmpty(expected, def.outlineNorth(), BooleanOp.NOT_SAME));
    }

    @Test
    @DisplayName("VIS-07: The whole Jericho rotor clears the block edge, the cage posts and the housing through a full turn")
    void jerichoRotorClearance() throws IOException {
        var body = mesh("jericho_siren", "block");
        var rotor = mesh("jericho_siren", "propeller");
        assertEquals(mesh("jericho_siren", "item").size(), body.size() + rotor.size());
        double post = Math.hypot(8 - corner(body.get("cage_bar_0"), "to")[0], 8 - corner(body.get("cage_bar_0"), "to")[1]);
        for (var entry : rotor.entrySet()) {
            double radius = 0;
            float back = 0;
            for (var p : corners(entry.getValue())) {
                radius = Math.max(radius, Math.hypot(p.x - 8, p.y - 8));
                back = Math.max(back, p.z);
            }
            // The rotation is about the shaft, so the swept radius holds at every angle.
            if (entry.getKey().startsWith("impeller_")) {
                assertTrue(post - radius > 0.24, "Impeller against cage: " + (post - radius));
                assertTrue(corner(entry.getValue(), "from")[2] > 8 && back < 11, "Impeller outside its window");
            } else if (!entry.getKey().equals("shaft")) {
                assertTrue(8 - radius > 0.7, entry.getKey() + " against block edge: " + (8 - radius));
                assertTrue(back <= 3, entry.getKey() + " reaches the nose");
            }
            var rotation = entry.getValue().getAsJsonObject("rotation");
            assertEquals(22.5f, rotation.get("angle").getAsFloat());
        }
    }

    private static EnvelopeProgress env(HornPhase phase, float envelope) {
        var env = new EnvelopeProgress();
        env.phase = phase;
        env.envelope = envelope;
        return env;
    }

    /** Angle of a pose about Z, 0..360. */
    private static double angle(HornAnimator animator, EnvelopeProgress env, float partial) {
        var tip = animator.pose(env, partial)[JerichoSirenAnimator.PROPELLER].transformDirection(new Vector3f(0, 1, 0));
        return (Math.toDegrees(Math.atan2(tip.x, tip.y)) + 360) % 360;
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 3, 7, 24, 61})
    @DisplayName("VIS-07: Jericho spins up, never turns back or jumps, and stops on a half turn, also after an abrupt stop")
    void jerichoCoastsToRest(int spinTicks) {
        for (boolean abrupt : new boolean[]{false, true}) {
            var animator = new JerichoSirenAnimator();
            assertTrue(animator.isAtRest());
            double last = 0, lastStep = 0, top = 0;
            int restTick = -1;
            for (int tick = 0; tick < spinTicks + 140; tick++) {
                int off = tick - spinTicks;
                var env = off < 0 ? env(HornPhase.ATTACK, Math.min(1, (tick + 1) / 12f))
                        : abrupt || off > 40 ? env(HornPhase.IDLE, 0) : env(HornPhase.RELEASE, 1 - off * off / 1600f);
                animator.tick(env);
                assertEquals(0, Math.sin(Math.toRadians(angle(animator, env, 0) - last)), 1e-3, "Jump between ticks");
                double now = angle(animator, env, 1);
                // Both blades are identical, so a half turn is the same picture.
                double step = (now - last + 360) % 180;
                if (step > 179.9) step = 0;
                assertTrue(step <= 45.01, "Too fast or backwards: " + step);
                assertTrue(step - lastStep < 14, "Jolt: " + lastStep + " -> " + step);
                top = Math.max(top, step);
                last = now;
                lastStep = step;
                if (restTick < 0 && off >= 0 && animator.isAtRest()) restTick = tick;
            }
            assertTrue(restTick >= 0, "Never settled");
            assertEquals(0, angle(animator, env(HornPhase.IDLE, 0), 1), 1e-3);
            if (spinTicks >= 24) assertTrue(top > 40, "Never reached speed: " + top);
        }
    }

    @Test
    @DisplayName("VIS-08: Whistle levers open, stay clear of the mount, never pass the closed stop and spring back")
    void leversStayClearOfTheMount() throws IOException {
        record Rig(String id, UprightWhistleAnimator animator, float pull) {}
        for (var rig : List.of(new Rig("ocean_liner_whistle", UprightWhistleAnimator.oceanLiner(), -20),
                new Rig("british_whistle", UprightWhistleAnimator.british(), 24))) {
            var lever = mesh(rig.id(), "lever");
            boolean liner = rig.pull() < 0;
            float peak = 0;
            for (int tick = 0; tick < 140; tick++) {
                boolean sounding = tick < 50;
                var env = env(sounding ? HornPhase.SUSTAIN : HornPhase.IDLE, sounding ? 1 : 0);
                rig.animator().tick(env);
                for (int s = 0; s < 4; s++) {
                    env.seconds = (tick + s / 4f) / 20;
                    var pose = rig.animator().pose(env, s / 4f)[UprightWhistleAnimator.LEVER];
                    var axis = pose.transformDirection(new Vector3f(0, 0, 1));
                    float angle = (float) Math.toDegrees(Math.atan2(-axis.y, axis.z));
                    assertTrue(angle * Math.signum(rig.pull()) > -0.05f, rig.id() + " passed the closed stop: " + angle);
                    if (Math.abs(angle) > Math.abs(peak)) peak = angle;
                    for (var cube : lever.values()) {
                        for (var corner : corners(cube)) {
                            var p = pose.transformPosition(corner.div(16)).mul(16);
                            assertTrue(p.y > 0 && p.y < 16 && p.z < 16, rig.id() + " leaves the block: " + p);
                            // Only the hidden end inside the chest may reach below its top.
                            if (liner && p.y < 5) assertTrue(p.z < 15.95, "Grip hits the deck: " + p);
                            if (!liner && cube.get("name").getAsString().equals("lever_grip"))
                                assertTrue(p.z < 14, "Grip hits the chest: " + p);
                        }
                    }
                }
            }
            assertEquals(rig.pull(), peak, 4, rig.id());
            assertTrue(rig.animator().isAtRest());
        }
    }
}
