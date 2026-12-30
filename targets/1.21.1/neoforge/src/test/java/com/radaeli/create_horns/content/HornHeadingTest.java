package com.radaeli.create_horns.content;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

import com.google.gson.JsonParser;
import com.simibubi.create.content.contraptions.StructureTransform;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.radaeli.create_horns.CreateHorns;
import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornMultiblock;
import com.radaeli.create_horns.api.HornRegistry;
import com.radaeli.create_horns.api.HornSource;
import com.radaeli.create_horns.api.PositionResolver;
import com.radaeli.create_horns.api.PositionResolvers;
import com.radaeli.create_horns.client.render.ClientRenderBridge;
import com.radaeli.create_horns.client.render.HornPartials;
import com.radaeli.create_horns.registry.HornDefinitions;
import com.radaeli.create_horns.registry.ModBlocks;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** BL-11: a horn on a floor or ceiling is turned the way the player looked. */
class HornHeadingTest {
    private static final List<Direction> HEADINGS = Direction.Plane.HORIZONTAL.stream().toList();

    private static Stream<HornDefinition> horns() {
        return HornRegistry.all().stream().filter(def -> def.multiblock() == HornMultiblock.SINGLE);
    }

    private static BlockState state(HornDefinition def, Direction facing, Direction heading) {
        return ModBlocks.get(def).defaultBlockState().setValue(HornBlock.FACING, facing).setValue(HornBlock.HEADING, heading);
    }

    private static Direction pointed(BlockState state, float x, float y, float z) {
        Vector3f v = HornPartials.facing(state, new Matrix4f()).transformDirection(new Vector3f(x, y, z));
        return Direction.getNearest(v.x, v.y, v.z);
    }

    @Test
    @DisplayName("BL-11: On a floor the top of the horn is towards the player, on a ceiling away; walls ignore the heading")
    void topFollowsThePlayer() {
        for (Direction heading : HEADINGS) {
            assertEquals(heading.getOpposite(), HornOrientation.top(state(HornDefinitions.BULB_HORN, Direction.UP, heading)));
            assertEquals(heading, HornOrientation.top(state(HornDefinitions.BULB_HORN, Direction.DOWN, heading)));
            for (Direction wall : HEADINGS) {
                assertEquals(Direction.UP, HornOrientation.top(state(HornDefinitions.BULB_HORN, wall, heading)));
            }
        }
    }

    @Test
    @DisplayName("BL-11: Moving parts, the baked model and the shapes turn together, and a horn saved without a heading stays put")
    void everythingTurnsTogether() throws Exception {
        for (HornDefinition def : horns().toList()) {
            BlockState saved = ModBlocks.get(def).defaultBlockState();
            assertEquals(Direction.NORTH, saved.getValue(HornBlock.HEADING));
            var variants = JsonParser.parseString(new String(HornBlock.class.getResourceAsStream(
                    "/assets/create_horns/blockstates/" + def.name() + ".json").readAllBytes())).getAsJsonObject().getAsJsonObject("variants");

            for (Direction facing : Direction.values()) for (Direction heading : HEADINGS) {
                BlockState state = state(def, facing, heading);
                String what = def.id() + " " + facing + " " + heading;
                assertEquals(facing, pointed(state, 0, 0, -1), what);
                assertEquals(HornOrientation.top(state), pointed(state, 0, 1, 0), what);

                var variant = variants.getAsJsonObject("facing=" + facing + (facing.getAxis().isVertical() ? ",heading=" + heading : ""));
                assertNotNull(variant, what);
                int x = variant.has("x") ? variant.get("x").getAsInt() : 0, y = variant.has("y") ? variant.get("y").getAsInt() : 0;
                Matrix4f baked = new Matrix4f().translation(.5f, .5f, .5f).rotateY((float) Math.toRadians(-y))
                        .rotateX((float) Math.toRadians(-x)).translate(-.5f, -.5f, -.5f);
                assertTrue(baked.equals(HornPartials.facing(state, new Matrix4f()), 1e-5f), what);

                HornBlock block = (HornBlock) state.getBlock();
                sameBounds(baked, def.outlineNorth(), block.getShape(state, EmptyBlockGetter.INSTANCE, BlockPos.ZERO, null), what);
                sameBounds(baked, def.shapeNorth(), block.getCollisionShape(state, EmptyBlockGetter.INSTANCE, BlockPos.ZERO, null), what);
            }
        }
    }

    private static void sameBounds(Matrix4f turned, VoxelShape north, VoxelShape actual, String what) {
        var box = north.bounds();
        Vector3f a = turned.transformPosition(new Vector3f((float) box.minX, (float) box.minY, (float) box.minZ));
        Vector3f b = turned.transformPosition(new Vector3f((float) box.maxX, (float) box.maxY, (float) box.maxZ));
        var expected = Map.of("min", new Vector3f(a).min(b), "max", new Vector3f(a).max(b));
        var bounds = actual.bounds();
        assertTrue(expected.get("min").equals(new Vector3f((float) bounds.minX, (float) bounds.minY, (float) bounds.minZ), 1e-4f), what);
        assertTrue(expected.get("max").equals(new Vector3f((float) bounds.maxX, (float) bounds.maxY, (float) bounds.maxZ), 1e-4f), what);
    }

    @Test
    @DisplayName("BL-11: Structures and contraptions turn the heading with the horn, around any axis")
    void contraptionsKeepTheHeading() {
        for (Direction facing : List.of(Direction.UP, Direction.DOWN)) for (Direction heading : HEADINGS) {
            BlockState state = state(HornDefinitions.KLAXON_HORN, facing, heading);
            for (Rotation rotation : Rotation.values()) {
                assertEquals(rotation.rotate(heading), state.rotate(rotation).getValue(HornBlock.HEADING));
                for (Direction.Axis axis : Direction.Axis.values()) {
                    var transform = new StructureTransform(BlockPos.ZERO, axis, rotation, Mirror.NONE);
                    BlockState moved = transform.apply(state);
                    String what = state + " " + axis + " " + rotation;
                    assertEquals(moving(transform, facing), moved.getValue(HornBlock.FACING), what);
                    // Turned onto a wall, a horn can only stand upright.
                    if (moved.getValue(HornBlock.FACING).getAxis().isVertical()) {
                        assertEquals(moving(transform, HornOrientation.top(state)), HornOrientation.top(moved), what);
                    } else {
                        assertEquals(Direction.NORTH, moved.getValue(HornBlock.HEADING), what);
                    }
                }
            }
            for (Mirror mirror : Mirror.values()) {
                BlockState mirrored = state.mirror(mirror);
                assertEquals(facing, mirrored.getValue(HornBlock.FACING));
                assertEquals(mirror.mirror(heading), mirrored.getValue(HornBlock.HEADING));
            }
        }
    }

    @Test
    @DisplayName("BL-11: Particles of a horn on a vehicle leave from the turned model, also while the vehicle is rolled")
    void vehicleParticlesTurn() {
        ResourceLocation kind = CreateHorns.id("heading_test");
        for (Direction facing : Direction.values()) for (Direction heading : HEADINGS) {
            BlockState state = state(HornDefinitions.BULB_HORN, facing, heading);
            Matrix4f expected = new Matrix4f().rotateXYZ(.3f, 1.1f, -.7f).mul(HornPartials.facing(state, new Matrix4f()));
            Vec3 mouth = new Vec3(expected.transformDirection(new Vector3f(0, 0, -1)));
            Vec3 top = new Vec3(expected.transformDirection(new Vector3f(0, 1, 0)));
            PositionResolvers.register(kind, new PositionResolver() {
                @Override
                public Vec3 resolve(Level level, HornSource source) {
                    return Vec3.ZERO;
                }

                @Override
                public Vec3 forward(Level level, HornSource source) {
                    return mouth;
                }

                @Override
                public Vec3 top(Level level, HornSource source) {
                    return top;
                }
            });
            var rotation = ClientRenderBridge.particleOrientation(HornSource.of(kind, BlockPos.ZERO, 0, new UUID(0, 0)));
            for (Vector3f point : List.of(new Vector3f(1, 0, 0), new Vector3f(0, 1, 0), new Vector3f(0, 0, 1))) {
                assertTrue(expected.transformDirection(new Vector3f(point)).equals(rotation.transform(new Vector3f(point)), 1e-4f),
                        facing + " " + heading);
            }
        }
    }

    private static Direction moving(StructureTransform transform, Direction direction) {
        Vec3 v = transform.applyWithoutOffsetUncentered(Vec3.atLowerCornerOf(direction.getNormal()));
        return Direction.getNearest(v.x, v.y, v.z);
    }
}
