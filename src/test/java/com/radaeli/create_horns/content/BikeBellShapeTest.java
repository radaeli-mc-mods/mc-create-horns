package com.radaeli.create_horns.content;

import java.io.IOException;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import com.radaeli.create_horns.registry.HornDefinitions;
import com.radaeli.create_horns.registry.ModBlocks;

import static com.radaeli.create_horns.content.HornShapeTestSupport.assertCollision;
import static com.radaeli.create_horns.content.HornShapeTestSupport.world;
import static org.junit.jupiter.api.Assertions.*;

class BikeBellShapeTest {
    @ParameterizedTest
    @EnumSource(Direction.class)
    void selectionMatchesRestMeshAndCollisionStaysOneBox(Direction facing) throws IOException {
        var state = ModBlocks.get(HornDefinitions.BIKE_BELL).defaultBlockState().setValue(HornBlock.FACING, facing);
        var mesh = Shapes.empty();
        for (var b : TierFourRigTestSupport.mesh("bike_bell").values()) {
            mesh = Shapes.or(mesh, Shapes.create(new AABB(world(facing, b.minX, b.minY, b.minZ), world(facing, b.maxX, b.maxY, b.maxZ))));
        }
        assertFalse(Shapes.joinIsNotEmpty(mesh, state.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO), BooleanOp.NOT_SAME));
        assertCollision(state, facing, new double[]{5, 5, 8, 14, 11, 16});
    }
}
