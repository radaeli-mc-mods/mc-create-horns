package com.radaeli.create_horns.showcase.symphony;

import net.minecraft.world.phys.Vec3;

/**
 * The conductor at one moment.
 *
 * @param yaw    of the body, in degrees like the ones of the game: 180 looks north
 * @param pace   from 0 for standing to 1 for walking
 * @param stride where the legs are in a step, from -1 to 1
 * @param bow    how far the upper body bends forward at the hips, in degrees
 */
public record Act(Vec3 feet, double yaw, double pace, double stride, Prop prop, Baton.Stance stance, double bow) {
    public enum Prop { NOTHING, WRENCH, STICKS }

    Act(Vec3 feet, double yaw, double pace, double stride, Prop prop, Baton.Stance stance) {
        this(feet, yaw, pace, stride, prop, stance, 0);
    }

    /** On the podium, with the horns in front. */
    static Act conducting(Vec3 feet, Baton.Stance stance) {
        return new Act(feet, 180, 0, 0, Prop.STICKS, stance);
    }
}
