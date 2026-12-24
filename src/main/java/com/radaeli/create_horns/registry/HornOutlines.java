package com.radaeli.create_horns.registry;

import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import com.radaeli.create_horns.content.DrawnShape;

import static net.minecraft.world.level.block.Block.box;

/**
 * Selection outlines of the built-in horns at rest, in north-facing model pixels. Two-block horns have one
 * outline per half, each in the local coordinates of its own block.
 */
final class HornOutlines {
    static final VoxelShape BIKE_BELL = Shapes.or(
            box(5.5, 5.5, 15, 10.5, 10.5, 16), // plate
            box(6.5, 6.5, 13, 9.5, 9.5, 15), // hub and collar
            box(5, 5, 12, 11, 11, 13), // rim
            box(5.5, 5.5, 10, 10.5, 10.5, 12), // shell
            box(7, 7, 9, 9, 9, 10), // cap
            box(7.5, 7.5, 8, 8.5, 8.5, 9), // bolt
            box(9.5, 7.5, 13, 12.5, 8.5, 14), // arm
            box(12.5, 7, 12.5, 13.5, 10, 14.5)); // paddle

    static final VoxelShape SCOOTER_BEEP = Shapes.or(
            box(6, 3, 15, 10, 7, 16), // plate
            box(7, 4, 12, 9, 6, 15), // foot
            box(7, 6, 12, 9, 10, 14), // stem
            box(7.5, 8.5, 14, 8.5, 9.5, 15), // nut
            box(6, 7, 11, 10, 11, 13), // coil
            box(5, 7, 9, 11, 11, 11), // disc
            box(6, 11, 8, 10, 12, 11),
            box(6, 6, 8, 10, 7, 11),
            box(5, 7, 8, 6, 11, 9), // rim
            box(10, 7, 8, 11, 11, 9),
            box(6, 7, 8.1875, 10, 11, 9), // recessed grille
            box(7, 8, 7, 9, 10, 9)); // cap

    /** Also the collision shape. The spigot is entirely inside the ring and neck. */
    static final VoxelShape BULB_HORN = Shapes.or(
            box(6, 4, 15, 10, 8, 16), // mount_plate
            box(7, 5, 8, 9, 6, 15), // bracket_arm
            box(7, 6, 8.5, 9, 8, 9.5), // bracket_post
            box(6.5, 7.5, 8, 9.5, 10.5, 10), // throat_clamp
            box(6.5, 7.5, 10, 9.5, 10.5, 11), // bulb_ring
            box(7, 8, 6, 9, 10, 8), // horn_throat
            box(6.5, 7.5, 5, 9.5, 10.5, 6), // horn_collar
            box(6, 7, 4, 10, 11, 5), // horn_flare
            box(5, 11, 2, 11, 12, 4), // horn_mouth_top
            box(5, 6, 2, 11, 7, 4), // horn_mouth_bottom
            box(5, 7, 2, 6, 11, 4), // horn_mouth_west
            box(10, 7, 2, 11, 11, 4), // horn_mouth_east
            box(6, 7, 11, 10, 11, 12), // bulb_neck
            box(5.5, 6.5, 12, 10.5, 11.5, 14), // bulb_body
            box(6.5, 7.5, 14, 9.5, 10.5, 15)); // bulb_rear

    static final VoxelShape KLAXON_HORN = Shapes.or(
            box(5, 2, 15, 11, 14, 16), // wall plate
            box(3.5, 7, 13.75, 12.5, 9, 14.75), // strap
            box(6.5, 12, 12.5, 9.5, 13, 14.5), // terminal
            box(7.5, 13, 13, 8.5, 14, 14),
            // Enclose the swept rotor between the two plates. Keep the four corner bars selectable.
            box(4, 5, 10, 12, 11, 15),
            box(5, 4, 10, 11, 12, 15),
            box(4.5, 4.5, 11, 11.5, 11.5, 13.5),
            box(7, 7, 7, 9, 9, 10), // throat and collar
            box(6.5, 6.5, 8, 9.5, 9.5, 9),
            box(6.5, 6.5, 6, 9.5, 9.5, 7), // flare
            box(6, 6, 5, 10, 10, 6),
            box(5, 5, 4, 11, 11, 5),
            box(4, 11, 2, 12, 12, 4), // open lip
            box(4, 4, 2, 12, 5, 4),
            box(4, 5, 2, 5, 11, 4),
            box(11, 5, 2, 12, 11, 4));

    static final VoxelShape CAR_DUAL_HORN = Shapes.or(
            box(5, 3, 15, 11, 9, 16), // plate
            box(7, 5, 11, 9, 7, 15), // stem and arms also enclose the internal axle
            box(3, 5, 11, 13, 7, 13),
            box(6.5, 7, 13, 9.5, 9, 15), // relay
            box(7.5, 9, 13.5, 8.5, 10, 14.5),
            box(1, 7, 8, 6, 11, 13), // low shell and brass hub
            box(1, 11, 8, 6, 12, 12),
            box(0, 8, 9, 1, 11, 12),
            box(1.5, 5, 6, 5.5, 9, 8),
            snailRim(1, 4.5, 4, 5),
            box(10, 7, 9, 14, 10, 13), // high shell and brass hub
            box(10, 10, 9, 14, 11, 12),
            box(14, 8, 10, 15, 10, 12),
            box(10.5, 6, 7, 13.5, 9, 9),
            snailRim(10, 5.5, 5, 4));

    static final VoxelShape BRASS_BUGLE = Shapes.or(
            box(5, 3, 15, 11, 13, 16), // wall plate, clamp and copper inlet
            box(6.5, 6.5, 13, 9.5, 9.5, 15),
            box(7, 1, 13, 9, 6, 15),
            box(6, 0, 12.5, 10, 1, 15.5),
            box(7, 5, 11, 9, 11, 13), // coil with an open centre
            box(7, 3, 6, 9, 5, 13),
            box(6.5, 2.5, 8.5, 9.5, 5.5, 9.5),
            box(7, 5, 6, 9, 9, 8),
            box(7, 9, 6, 9, 11, 11),
            box(9, 9, 11, 10, 11, 13), // valve boss, shaft and cross handle
            box(10, 9.5, 11.5, 12, 10.5, 12.5),
            box(11, 9.5, 9.5, 12, 10.5, 11.5),
            box(11, 8.5, 8.5, 12, 11.5, 9.5),
            box(10.5, 9.5, 8.5, 12.5, 10.5, 9.5),
            box(6.5, 8.5, 5, 9.5, 11.5, 6), // throat, collar, flare and open lip
            box(6, 8, 4, 10, 12, 5),
            box(5, 7, 3, 11, 13, 4),
            box(4, 13, 1, 12, 14, 3),
            box(4, 6, 1, 12, 7, 3),
            box(4, 7, 1, 5, 13, 3),
            box(11, 7, 1, 12, 13, 3));

    static final VoxelShape TRUCK_AIRHORN = Shapes.or(
            box(1, 4, 15, 15, 13, 16), // plate and distributor
            box(2, 6, 12, 14, 12, 15),
            box(6, 12, 12.5, 10, 14, 14.5), // valve and cap
            box(7, 14, 13, 9, 15, 14),
            box(7, 3, 12.5, 9, 6, 14.5), // inlet and flange
            box(6, 2, 12, 10, 3, 15),
            trumpet(4, 1), trumpet(12, 4));

    static final VoxelShape DIESEL_TRAIN_HORN = Shapes.or(
            box(2, 1, 15, 14, 6, 16), // plate, bracket and inlet
            box(4, 2, 8, 12, 5, 15),
            box(7, 0, 10, 9, 2, 14),
            box(5, 5, 9, 11, 6, 11), // manifold
            box(1, 6, 8, 15, 9, 11),
            frontChime(3, 0), frontChime(8, 1), frontChime(13, 3),
            rearChime(5, 14), rearChime(11, 13));

    static final VoxelShape STEAM_CHIME_WHISTLE = Shapes.or(
            box(4, 4, 15, 12, 12, 16), // flange
            box(5, 6, 12, 11, 10, 15), box(6, 5, 12, 10, 11, 15), // chest
            box(4, 5, 10, 12, 11, 12), box(5, 4, 10, 11, 12, 12), // bowl
            steamPipe(8, 9.5, 0), steamPipe(6, 6.5, 2), steamPipe(10, 6.5, 4),
            box(7.5, 6, 5, 8.5, 8, 10), // connecting rod
            box(11, 6, 12, 13, 10, 15), // valve chest
            box(13, 7, 12, 14, 9, 14), // pivot, lever and knob
            box(13, 8, 8, 14, 9, 12),
            box(13, 7, 7, 15, 9, 8),
            box(11, 11, 11, 14, 12, 12), // anchor and spring
            box(13, 9, 11, 14, 11, 12));

    static final VoxelShape SHIP_FOGHORN_FRONT = Shapes.or(
            box(1, 2, 2, 15, 16, 4),     // rim and grille
            box(2, 3, 4, 14, 15, 7),
            box(3, 4, 7, 13, 14, 10),
            box(4, 5, 10, 12, 13, 13),
            box(5, 6, 13, 11, 12, 16),
            box(4.5, 5.5, 13.5, 11.5, 12.5, 14.5), // neck band
            box(2, 0, 5, 14, 2, 16),     // plinth and saddle
            box(4, 2, 8, 12, 3.625, 10),
            box(14, 9, 15, 16, 11, 16)); // piston head crosses the seam at rest

    static final VoxelShape SHIP_FOGHORN_BACK = Shapes.or(
            box(2, 0, 0, 14, 2, 15),
            box(4, 2, 3, 12, 3, 14),
            box(4.5, 5.5, 0, 11.5, 12.5, 1), // socket
            box(4, 5, 1, 12, 13, 3),         // flange
            // The chamber sits one pixel below the two separate brass bands.
            box(2, 5, 3, 14, 13, 14),
            box(4, 3, 3, 12, 15, 14),
            box(1, 4, 4, 14, 14, 5),         // front band, with a slot for the rod
            box(3, 2, 4, 13, 16, 5),
            box(14, 4, 4, 15, 9, 5),
            box(14, 11, 4, 15, 14, 5),
            box(1, 4, 12, 15, 14, 13),       // rear band
            box(3, 2, 12, 13, 16, 13),
            box(3, 6, 14, 13, 12, 15),       // diaphragm cover
            box(5, 4, 14, 11, 14, 15),
            box(6, 7, 15, 10, 11, 16),
            box(14.5, 9.5, 0, 15.5, 10.5, 5), // exposed rod
            box(14, 8.5, 5, 16, 11.5, 12),
            box(0, 10, 9.5, 2, 12, 11.5));

    static final VoxelShape AIRSHIP_TYFON_FRONT = Shapes.or(
            box(1, 0, 2, 15, 2, 15),
            box(6, 2, 6, 10, 4, 8),
            resonator(4), resonator(12));

    static final VoxelShape AIRSHIP_TYFON_BACK = Shapes.or(
            box(1, 0, 1, 15, 2, 15),
            box(3, 2, 4, 13, 4, 12),
            box(2, 4, 2, 14, 13, 14),
            box(1.5, 3.5, 3, 14.5, 13.5, 4),
            box(1.5, 3.5, 12, 14.5, 13.5, 13),
            box(5, 13, 5, 11, 15, 11),
            box(7, 15, 7, 9, 16, 9),
            box(4, 6, 14, 12, 12, 15),
            box(6, 7, 15, 10, 11, 16),
            box(14, 6, 5, 15, 12, 11), // gauge and pointer
            box(15, 7, 7, 16, 10, 10),
            box(1, 7, 6, 2, 11, 10), // bleed valve
            box(0, 8, 7, 1, 10, 9),
            box(2, 7, 0, 6, 11, 2),
            box(10, 7, 0, 14, 11, 2));

    static final VoxelShape SUBMARINE_KLAXON = Shapes.or(
            box(1, 1, 14, 15, 12, 16),
            box(2, 2, 5, 14, 11, 14),
            box(1.5, 1.5, 5, 14.5, 11.5, 6),
            box(1.5, 1.5, 12, 14.5, 11.5, 13),
            box(2, 2, 3, 14, 11, 5), // frame with closed louvers
            box(2, 2, 0, 3, 11, 1),
            box(13, 2, 0, 14, 11, 1),
            box(3, 10, 0, 13, 11, 1),
            box(3, 2, 0, 13, 3, 1),
            box(5.5, 3, 0, 6.5, 10, 1),
            box(9.5, 3, 0, 10.5, 10, 1),
            box(2, 10, 1, 3, 11, 3), // cage ties
            box(13, 10, 1, 14, 11, 3),
            box(2, 2, 1, 3, 3, 3),
            box(13, 2, 1, 14, 3, 3),
            box(5, 11, 6, 11, 16, 12)); // beacon cage

    private static final VoxelShape JERICHO_SIREN_BODY = Shapes.or(
            box(5, 4, 15, 11, 12, 16), // plate
            box(5, 5, 13, 11, 11, 15), // neck
            drum(8, 4, 11, 13),
            box(4.5, 4.5, 8, 11.5, 11.5, 11), // cage around the impeller
            drum(8, 4, 7, 8), // ring
            drum(8, 3, 5, 7)); // nose

    /** The propeller as it is modelled, before the slope that it rests at. */
    private static final VoxelShape JERICHO_SIREN_PROPELLER = Shapes.or(
            box(7, 7, 3, 9, 9, 5), // shaft
            box(6, 6, 1, 10, 10, 3), // hub
            box(7, 7, 0, 9, 9, 1), // nut
            box(7, 10, 1, 10, 15, 2), // upper blade: face and back
            box(6, 10, 2, 8, 14, 3),
            box(6, 1, 1, 9, 6, 2), // lower blade
            box(8, 2, 2, 10, 6, 3));

    private static final VoxelShape JERICHO_SIREN_HUB_BOXES = Shapes.or(JERICHO_SIREN_BODY,
            box(7, 7, 3, 9, 9, 5), // shaft
            box(5.5, 5.5, 1, 10.5, 10.5, 3), // hub
            box(6.75, 6.75, 0, 9.25, 9.25, 1)); // nut

    /** The hub can still be aimed at, but nothing that turns is drawn. */
    static final VoxelShape JERICHO_SIREN_SPINNING = DrawnShape.of(JERICHO_SIREN_HUB_BOXES, JERICHO_SIREN_BODY, Shapes.empty(), 0);

    static final VoxelShape JERICHO_SIREN = DrawnShape.of(Shapes.or(JERICHO_SIREN_HUB_BOXES,
            box(4.75, 10.5, 1, 8.75, 12.25, 3), // blades at rest, stepped along their 22.5 degree slope
            box(4, 12.25, 1, 8, 14, 3),
            box(4.5, 14, 1, 7.25, 15, 2),
            box(7.25, 3.75, 1, 11.25, 5.5, 3),
            box(8, 2, 1, 12, 3.75, 3),
            box(8.75, 1, 1, 11.5, 2, 2)), JERICHO_SIREN_BODY, JERICHO_SIREN_PROPELLER, 22.5);

    static final VoxelShape OCEAN_LINER_WHISTLE = Shapes.or(
            box(4, 4, 15, 12, 12, 16), // flange
            box(6, 6, 12, 10, 10, 15), // steam chest
            box(0.5, 7, 12, 15.5, 9, 14), // manifold
            sideWhistle(1.5, 4),
            drum(8, 3, 11, 12), // low whistle: bowl, rod, bell, crown
            box(7, 7, 9, 9, 9, 11),
            drum(8, 3, 1, 9),
            box(6, 6, 0, 10, 10, 1),
            sideWhistle(14.5, 6),
            box(7.5, 2, 12.5, 8.5, 6, 13.5), // lever and grip
            box(7, 1, 12, 9, 2, 14));

    static final VoxelShape BRITISH_WHISTLE = Shapes.or(
            box(1, 4, 15, 15, 12, 16), // plate
            box(2, 6, 14, 14, 10, 15), // steam chest
            box(3, 6, 12, 7, 10, 14), // low whistle: foot, bowl, rod, bell, crown, nut
            drum(5, 3, 11, 12),
            box(4, 7, 9, 6, 9, 11),
            drum(5, 3, 2, 9),
            box(3, 6, 1, 7, 10, 2),
            box(4, 7, 0, 6, 9, 1),
            box(12, 7, 13, 14, 9, 14), // high whistle
            drum(13, 2, 12, 13),
            box(12, 7, 10, 14, 9, 12),
            drum(13, 2, 5, 10),
            box(12, 7, 3, 14, 9, 5),
            box(9, 7.5, 11, 10, 8.5, 14), // lever and grip
            box(9, 7, 10, 10, 9, 11));

    private HornOutlines() {}

    /** Drum along Z with one pixel cut off each corner. */
    private static VoxelShape drum(double x, double r, double z1, double z2) {
        return Shapes.or(
                box(x - r, 9 - r, z1, x + r, 7 + r, z2),
                box(x - r + 1, 8 - r, z1, x + r - 1, 8 + r, z2));
    }

    /** Bowl, rod, bell and crown of a 3 px ocean liner whistle whose bell starts at {@code z}. */
    private static VoxelShape sideWhistle(double x, double z) {
        return Shapes.or(
                box(x - 1.5, 6.5, 11, x + 1.5, 9.5, 12),
                box(x - 0.5, 7.5, 9, x + 0.5, 8.5, 11),
                box(x - 1.5, 6.5, z, x + 1.5, 9.5, 9),
                box(x - 0.5, 7.5, z - 1, x + 0.5, 8.5, z));
    }

    private static VoxelShape snailRim(double x, double y, double z, double size) {
        return Shapes.or(
                box(x, y, z, x + size, y + 1, z + 2),
                box(x, y + size - 1, z, x + size, y + size, z + 2),
                box(x, y + 1, z, x + 1, y + size - 1, z + 2),
                box(x + size - 1, y + 1, z, x + size, y + size - 1, z + 2));
    }

    private static VoxelShape trumpet(int x, int z) {
        return Shapes.or(
                box(x - 3, 7, z - 1, x + 3, 13, z + 2), // closed cap and lip
                box(x - 3, 13, z - 1, x + 3, 14, z), // knuckles
                box(x - 1, 13, z, x + 1, 14, z + 1), // lug
                box(x - 2, 8, z + 2, x + 2, 12, z + 3),
                box(x - 1.5, 8.5, z + 3, x + 1.5, 11.5, z + 5),
                box(x - 1, 9, z + 5, x + 1, 11, 11),
                box(x - 1.5, 8.5, 11, x + 1.5, 11.5, 12));
    }

    private static VoxelShape frontChime(int x, int z) {
        return Shapes.or(chimeRim(x, 8, z),
                box(x - 1.5, 6.5, z + 2, x + 1.5, 9.5, z + 3),
                box(x - 1, 7, z + 3, x + 1, 9, 7),
                box(x - 1.5, 6.5, 7, x + 1.5, 9.5, 8));
    }

    private static VoxelShape rearChime(int x, int z) {
        return Shapes.or(chimeRim(x, 12, z - 2),
                box(x - 1.5, 10.5, z - 4, x + 1.5, 13.5, z - 2),
                box(x - 1, 9, Math.max(z - 5, 8.125), x + 1, 13, z - 4));
    }

    private static VoxelShape chimeRim(int x, int y, int z) {
        return Shapes.or(
                box(x - 2, y + 1, z, x + 2, y + 2, z + 2),
                box(x - 2, y - 2, z, x + 2, y - 1, z + 2),
                box(x - 2, y - 1, z, x - 1, y + 1, z + 2),
                box(x + 1, y - 1, z, x + 2, y + 1, z + 2));
    }

    private static VoxelShape steamPipe(int x, double y, int z) {
        return Shapes.or(
                box(x - 2, y - 2, z, x + 2, y + 2, z + 1),
                box(x - 1.5, y - 1.5, z + 1, x + 1.5, y + 1.5, 10));
    }

    private static VoxelShape resonator(int x) {
        return Shapes.or(
                box(x - 2, 2, 6, x + 2, 6.25, 8),
                box(x - 1.5, 7.5, 13, x + 1.5, 10.5, 16),
                box(x - 2.5, 6.5, 9, x + 2.5, 11.5, 13),
                box(x - 3, 6, 5, x + 3, 12, 9),
                box(x - 3.5, 5.5, 2, x + 3.5, 12.5, 5),
                box(x - 3.5, 5.5, 0, x + 3.5, 6.5, 2),
                box(x - 3.5, 11.5, 0, x + 3.5, 12.5, 2),
                box(x - 3.5, 6.5, 0, x - 2.5, 11.5, 2),
                box(x + 2.5, 6.5, 0, x + 3.5, 11.5, 2));
    }
}
