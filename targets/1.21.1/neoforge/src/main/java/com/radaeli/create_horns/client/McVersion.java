package com.radaeli.create_horns.client;

import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Camera;
import net.minecraft.world.level.Level;

/** Small things that this version of the game does its own way. */
public final class McVersion {
    private McVersion() {}

    public static double tickRate(Level level) {
        return level.tickRateManager().tickrate();
    }

    /** How far the frame being drawn is between the last two ticks. */
    public static float partialTick(Camera camera) {
        return camera.getPartialTickTime();
    }

    /** Transforms positions and normals. */
    public static void mulPose(PoseStack ms, Matrix4f matrix) {
        ms.mulPose(matrix);
    }
}
