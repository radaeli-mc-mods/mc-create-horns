package com.radaeli.create_horns.client;

import org.joml.Matrix3f;
import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;

/** Small things that this version of the game does its own way. */
public final class McVersion {
    private McVersion() {}

    public static double tickRate(Level level) {
        return 20;
    }

    /** How far the frame being drawn is between the last two ticks. */
    public static float partialTick(Camera camera) {
        return Minecraft.getInstance().getFrameTime();
    }

    /** Transforms positions and normals. {@code mulPoseMatrix} leaves the normals behind, which lights moving parts wrong. */
    public static void mulPose(PoseStack ms, Matrix4f matrix) {
        ms.mulPoseMatrix(matrix);
        ms.last().normal().mul(normals(matrix));
    }

    /** The turn of the matrix, without the size, which would change how bright a part is. */
    static Matrix3f normals(Matrix4f matrix) {
        Matrix3f normals = matrix.normal(new Matrix3f());
        float volume = Math.abs(normals.determinant());
        // A part drawn in to nothing has no direction; it is not visible either
        return volume > 1e-12f ? normals.scale(1 / (float) Math.cbrt(volume)) : normals.identity();
    }
}
