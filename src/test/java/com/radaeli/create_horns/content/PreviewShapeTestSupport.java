package com.radaeli.create_horns.content;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

final class PreviewShapeTestSupport {
    private PreviewShapeTestSupport() {}

    // Map a north-facing model point in pixels to local block coordinates for a ray test.
    static Vec3 world(Direction facing, double x, double y, double z) {
        Vec3 front = Vec3.atLowerCornerOf(facing.getNormal());
        Vec3 right = facing.getAxis().isVertical() ? new Vec3(1, 0, 0) : Vec3.atLowerCornerOf(facing.getClockWise().getNormal());
        return new Vec3(.5, .5, .5).add(right.scale((x - 8) / 16))
                .add(right.cross(front).scale((y - 8) / 16)).add(front.scale((8 - z) / 16));
    }
}
