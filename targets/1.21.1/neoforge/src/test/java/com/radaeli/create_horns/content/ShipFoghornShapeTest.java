package com.radaeli.create_horns.content;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.EmptyBlockGetter;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import com.radaeli.create_horns.registry.HornDefinitions;
import com.radaeli.create_horns.registry.ModBlocks;

import static com.radaeli.create_horns.content.HornShapeTestSupport.assertCollision;
import static com.radaeli.create_horns.content.HornShapeTestSupport.world;
import static org.junit.jupiter.api.Assertions.*;

class ShipFoghornShapeTest {
    @ParameterizedTest
    @EnumSource(value = Direction.class, names = {"NORTH", "EAST", "SOUTH", "WEST"})
    void eachHalfFollowsItsOwnVolumesAndKeepsTheSolidCollision(Direction facing) {
        for (HornPart part : HornPart.values()) {
            boolean front = part == HornPart.FRONT;
            var state = ModBlocks.get(HornDefinitions.SHIP_FOGHORN).defaultBlockState()
                    .setValue(LargeHornBlock.FACING, facing).setValue(LargeHornBlock.PART, part);
            assertCollision(state, facing, front ? new double[]{1, 0, 0, 15, 16, 16} : new double[]{0, 0, 0, 16, 16, 16});
            var outline = state.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
            for (var p : front ? new double[][]{{.5, 9}, {1.5, 1}} : new double[][]{{15.5, 15.5}, {.5, 5}}) {
                assertNull(outline.clip(world(facing, p[0], p[1], -2), world(facing, p[0], p[1], 18), BlockPos.ZERO));
            }
            // Rim, plinth and piston head in front. Socket, brass band, cylinder and exhaust port behind.
            for (var p : front ? new double[][]{{8, 9, 2}, {8, 1, 5}, {15.5, 10, 15}}
                    : new double[][]{{8, 9, 0}, {8, 15.5, 4}, {15.75, 9, 5}, {.5, 11, 9.5}}) {
                var hit = outline.clip(world(facing, p[0], p[1], -2), world(facing, p[0], p[1], 18), BlockPos.ZERO);
                assertNotNull(hit);
                assertEquals(0, hit.getLocation().distanceTo(world(facing, p[0], p[1], p[2])), 1e-7);
            }
        }
    }
}
