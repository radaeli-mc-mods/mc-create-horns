package com.radaeli.create_horns.showcase;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import com.radaeli.create_horns.CreateHorns;

/**
 * All 17 showcase scenes (12 single-horn showcases + 4 Wrench pitch demos + 1 Tier 2 vs Tier 4
 * 150-block range pullback demo), mathematically tuned for 9:16 vertical video under Complementary
 * Reimagined (profile High, sunPathRotation = -40, time = 4500 -> SE sunlight).
 */
public final class ShowcaseScenes {
    public static final int ORIGIN_X = 0;
    public static final int ORIGIN_Y = 100;
    public static final int ORIGIN_Z = 0;
    public static final int BAY_SPACING = 28;
    public static final int STUDIO_TIME_OF_DAY = 4500;

    // Dedicated range-comparison runway isolated far west (>300 blocks from main 4x3 grid) and grounded flush on terrain
    public static final int RANGE_X = -320;
    public static final int RANGE_Z = 0;
    public static final int RANGE_RUNWAY_LENGTH = 110;
    public static final ResourceLocation RANGE_T2_ID = ResourceLocation.fromNamespaceAndPath(CreateHorns.MOD_ID, "klaxon_horn");
    public static final ResourceLocation RANGE_T4_ID = ResourceLocation.fromNamespaceAndPath(CreateHorns.MOD_ID, "ship_foghorn");

    /**
     * Resolves a grounded floor Y for the range runway by sampling the terrain surface at 5 clear points
     * along the runway. Invariant before and after building since the quartz floor replaces the top block.
     */
    public static int rangeY(ServerLevel level) {
        int[] samples = new int[5];
        int[] zs = {RANGE_Z + 20, RANGE_Z + 40, RANGE_Z + 60, RANGE_Z + 80, RANGE_Z + 100};
        for (int i = 0; i < zs.length; i++) {
            int h = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, RANGE_X, zs[i]);
            samples[i] = Math.max(level.getMinBuildHeight() + 2, h - 1);
        }
        Arrays.sort(samples);
        return samples[2]; // median ground surface Y
    }

    public static BlockPos rangeT2Pos(int rangeY) {
        return new BlockPos(RANGE_X - 1, rangeY + 3, RANGE_Z);
    }

    public static BlockPos rangeT4Pos(int rangeY) {
        return new BlockPos(RANGE_X + 1, rangeY + 2, RANGE_Z);
    }

    public static final float CINEMA_FOV = 60.0f;
    public static final float WRENCH_FOV = 66.0f;

    private ShowcaseScenes() {}

    public enum MountType {
        /** Wall-mounted on the north cyclorama wall, facing SOUTH (+Z). */
        WALL_SOUTH,
        /** Floor/pedestal-mounted single block pointing UP (+Y). */
        FLOOR_UP,
        /** Floor/pedestal-mounted 2-block multiblock facing SOUTH (+Z). */
        FLOOR_TWO_BLOCK_SOUTH,
        /** Dedicated side-by-side Tier 2 + Tier 4 range-comparison runway stage. */
        RANGE_STAGE,
        /** Dedicated clean 1x2 Smooth Quartz pedestal bay for 1:1 square animated logo capture. */
        LOGO_PEDESTAL
    }

    public enum ActionType {
        /** Tier 1: 3 complete CLICK repetitions with full decay + crisp gap between each. */
        REPEAT_THREE,
        /** Tier 1 (short): 2 complete CLICK repetitions with full decay + crisp gap between each. */
        REPEAT_TWO,
        /** Tiers 2-4: 5.0s continuous HELD blast + full natural RELEASE tail. */
        CONTINUOUS_5S,
        /** Short showcase: minimum HELD blast (startTicks + minSustainTicks) + full natural RELEASE tail. */
        CONTINUOUS_MIN,
        /** First-person Create Wrench cycling every note with full preview per note. */
        WRENCH_CYCLE,
        /** Tier 2 + Tier 4 held simultaneously while camera pulls back from close-up to 150 blocks. */
        DUAL_RANGE_PULLBACK,
        /** One crisp 20-tick stone-button pulse (HELD 20t -> full RELEASE). */
        BUTTON_PULSE_ONCE
    }

    public record Bay(
            String hornName,
            int tier,
            int row,
            int col,
            MountType mountType
    ) {
        public ResourceLocation hornId() {
            return ResourceLocation.fromNamespaceAndPath(CreateHorns.MOD_ID, hornName);
        }

        public int centerX() {
            return mountType == MountType.RANGE_STAGE ? RANGE_X : ORIGIN_X + col * BAY_SPACING;
        }

        public int centerY() {
            return ORIGIN_Y;
        }

        public int centerZ() {
            return mountType == MountType.RANGE_STAGE ? RANGE_Z : ORIGIN_Z + row * BAY_SPACING;
        }

        /** World position of the primary horn's controller block (back block for 2-block horns). */
        public BlockPos hornPos() {
            return switch (mountType) {
                case WALL_SOUTH, LOGO_PEDESTAL -> new BlockPos(centerX(), centerY() + 3, centerZ());
                case FLOOR_UP, FLOOR_TWO_BLOCK_SOUTH -> new BlockPos(centerX(), centerY() + 2, centerZ());
                case RANGE_STAGE -> rangeT4Pos(ORIGIN_Y);
            };
        }

        public BlockPos resolveHornPos(ServerLevel level) {
            return mountType == MountType.RANGE_STAGE ? rangeT4Pos(rangeY(level)) : hornPos();
        }

        public Direction facing() {
            return mountType == MountType.FLOOR_UP ? Direction.UP : Direction.SOUTH;
        }
    }

    /**
     * Camera definition in spherical coordinates around {@code target}:
     * azimuthDeg = 0 is due SOUTH (+Z), negative = WEST (-X), positive = EAST (+X).
     * elevationDeg = angle above the horizontal plane looking down at target.
     */
    public record Scene(
            String id,
            String displayName,
            Bay bay,
            ActionType action,
            Vec3 targetOffsetFromHornPos,
            double distanceStart,
            double distanceEnd,
            double azimuthStartDeg,
            double azimuthEndDeg,
            double elevationStartDeg,
            double elevationEndDeg,
            float fov,
            int leadInTicks,
            int settleTicks,
            int holdOrGapTicks,
            int moveDelayTicks,
            int moveDurationTicks,
            @Nullable BlockPos secondaryHornPos,
            @Nullable ResourceLocation secondaryHornId
    ) {
        /** Convenience constructor for standard fixed-distance orbital/static scenes. */
        public Scene(
                String id,
                String displayName,
                Bay bay,
                ActionType action,
                Vec3 targetOffsetFromHornPos,
                double distance,
                double azimuthStartDeg,
                double azimuthEndDeg,
                double elevationDeg,
                float fov,
                int leadInTicks,
                int settleTicks,
                int holdOrGapTicks
        ) {
            this(id, displayName, bay, action, targetOffsetFromHornPos,
                    distance, distance, azimuthStartDeg, azimuthEndDeg,
                    elevationDeg, elevationDeg, fov, leadInTicks, settleTicks, holdOrGapTicks,
                    0, 0, null, null);
        }

        public BlockPos resolveHornPos(ServerLevel level) {
            return bay.resolveHornPos(level);
        }

        public @Nullable BlockPos resolveSecondaryHornPos(ServerLevel level) {
            if (bay.mountType() == MountType.RANGE_STAGE) {
                return rangeT2Pos(rangeY(level));
            }
            return secondaryHornPos;
        }

        public Vec3 targetWorld() {
            return targetWorldFor(bay.hornPos());
        }

        public Vec3 resolveTargetWorld(ServerLevel level) {
            return targetWorldFor(resolveHornPos(level));
        }

        private Vec3 targetWorldFor(BlockPos p) {
            return new Vec3(p.getX() + targetOffsetFromHornPos.x,
                    p.getY() + targetOffsetFromHornPos.y,
                    p.getZ() + targetOffsetFromHornPos.z);
        }

        public Vec3 cameraPosAt(Vec3 target, double progress01) {
            double s = smoothstep(progress01);
            if (Math.abs(distanceEnd - distanceStart) > 1e-4) {
                // Straight-line Cartesian dolly between exact start and end points (avoids vertical arching on long pullbacks)
                return sphericalPoint(target, distanceStart, azimuthStartDeg, elevationStartDeg)
                        .lerp(sphericalPoint(target, distanceEnd, azimuthEndDeg, elevationEndDeg), s);
            }
            double az = azimuthStartDeg + (azimuthEndDeg - azimuthStartDeg) * s;
            double el = elevationStartDeg + (elevationEndDeg - elevationStartDeg) * s;
            return sphericalPoint(target, distanceStart, az, el);
        }

        private static Vec3 sphericalPoint(Vec3 target, double dist, double azDeg, double elDeg) {
            double az = Math.toRadians(azDeg);
            double el = Math.toRadians(elDeg);
            double horiz = dist * Math.cos(el);
            return target.add(Math.sin(az) * horiz, Math.sin(el) * dist, Math.cos(az) * horiz);
        }

        public Vec3 resolveStartCameraPos(ServerLevel level) {
            return cameraPosAt(resolveTargetWorld(level), 0.0);
        }

        public boolean isWrench() {
            return action == ActionType.WRENCH_CYCLE;
        }

        private static double smoothstep(double t) {
            double c = Math.max(0.0, Math.min(1.0, t));
            return c * c * (3.0 - 2.0 * c);
        }
    }

    // --- The 12 Studio Bays (4 rows x 3 columns) + Dedicated Range Bay ---

    public static final Bay BIKE_BELL = new Bay("bike_bell", 1, 0, 0, MountType.FLOOR_UP);
    public static final Bay BULB_HORN = new Bay("bulb_horn", 1, 0, 1, MountType.WALL_SOUTH);
    public static final Bay SCOOTER_BEEP = new Bay("scooter_beep", 1, 0, 2, MountType.WALL_SOUTH);

    public static final Bay KLAXON_HORN = new Bay("klaxon_horn", 2, 1, 0, MountType.WALL_SOUTH);
    public static final Bay CAR_DUAL_HORN = new Bay("car_dual_horn", 2, 1, 1, MountType.WALL_SOUTH);
    public static final Bay BRASS_BUGLE = new Bay("brass_bugle", 2, 1, 2, MountType.WALL_SOUTH);

    public static final Bay TRUCK_AIRHORN = new Bay("truck_airhorn", 3, 2, 0, MountType.WALL_SOUTH);
    public static final Bay DIESEL_TRAIN_HORN = new Bay("diesel_train_horn", 3, 2, 1, MountType.WALL_SOUTH);
    public static final Bay STEAM_CHIME_WHISTLE = new Bay("steam_chime_whistle", 3, 2, 2, MountType.FLOOR_UP);

    public static final Bay SHIP_FOGHORN = new Bay("ship_foghorn", 4, 3, 0, MountType.FLOOR_TWO_BLOCK_SOUTH);
    public static final Bay AIRSHIP_TYFON = new Bay("airship_tyfon", 4, 3, 1, MountType.FLOOR_TWO_BLOCK_SOUTH);
    public static final Bay SUBMARINE_KLAXON = new Bay("submarine_klaxon", 4, 3, 2, MountType.WALL_SOUTH);

    public static final Bay RANGE_STAGE = new Bay("ship_foghorn", 4, 0, -2, MountType.RANGE_STAGE);
    public static final Bay LOGO_SHIP_FOGHORN = new Bay("ship_foghorn", 4, 3, 3, MountType.LOGO_PEDESTAL);

    public static final List<Bay> BAYS = List.of(
            BIKE_BELL, BULB_HORN, SCOOTER_BEEP,
            KLAXON_HORN, CAR_DUAL_HORN, BRASS_BUGLE,
            TRUCK_AIRHORN, DIESEL_TRAIN_HORN, STEAM_CHIME_WHISTLE,
            SHIP_FOGHORN, AIRSHIP_TYFON, SUBMARINE_KLAXON,
            LOGO_SHIP_FOGHORN
    );

    // --- The 17 Automated Scenes (calibrated for 9:16 vertical framing) ---

    public static final List<Scene> SCENES = List.of(
            // Tier 1: 3 complete repetitions each
            new Scene("t1_bike_bell", "Tier 1 - Bike Bell (3x)", BIKE_BELL, ActionType.REPEAT_THREE,
                    new Vec3(0.54, 0.28, 0.50), 1.80, 22.0, 38.0, 28.0, CINEMA_FOV, 20, 22, 12),
            new Scene("t1_bulb_horn", "Tier 1 - Bulb Horn (3x)", BULB_HORN, ActionType.REPEAT_THREE,
                    new Vec3(0.50, 0.52, 0.55), 2.25, -49.0, -35.0, 14.0, CINEMA_FOV, 20, 22, 14),
            new Scene("t1_scooter_beep", "Tier 1 - Scooter Horn (3x)", SCOOTER_BEEP, ActionType.REPEAT_THREE,
                    new Vec3(0.50, 0.50, 0.38), 1.95, -41.0, -27.0, 12.0, CINEMA_FOV, 20, 22, 12),

            // Tier 2: 5 seconds continuous each
            new Scene("t2_klaxon_horn", "Tier 2 - Classic Klaxon (5s)", KLAXON_HORN, ActionType.CONTINUOUS_5S,
                    new Vec3(0.50, 0.50, 0.52), 2.45, -51.0, -37.0, 14.0, CINEMA_FOV, 20, 22, 100),
            new Scene("t2_car_dual_horn", "Tier 2 - Dual Snail Horn (5s)", CAR_DUAL_HORN, ActionType.CONTINUOUS_5S,
                    new Vec3(0.50, 0.48, 0.46), 2.65, -31.0, -17.0, 18.0, CINEMA_FOV, 20, 22, 100),
            new Scene("t2_brass_bugle", "Tier 2 - Coiled Brass Bugle (5s)", BRASS_BUGLE, ActionType.CONTINUOUS_5S,
                    new Vec3(0.50, 0.48, 0.52), 2.45, -53.0, -39.0, 14.0, CINEMA_FOV, 20, 22, 100),

            // Tier 3: 5 seconds continuous each
            new Scene("t3_truck_airhorn", "Tier 3 - Dual Truck Air Horn (5s)", TRUCK_AIRHORN, ActionType.CONTINUOUS_5S,
                    new Vec3(0.50, 0.56, 0.55), 2.95, -41.0, -27.0, 16.0, CINEMA_FOV, 20, 24, 100),
            new Scene("t3_diesel_train_horn", "Tier 3 - 5-Chime Train Horn (5s)", DIESEL_TRAIN_HORN, ActionType.CONTINUOUS_5S,
                    new Vec3(0.50, 0.48, 0.50), 3.15, -49.0, -35.0, 22.0, CINEMA_FOV, 20, 24, 100),
            new Scene("t3_steam_chime_whistle", "Tier 3 - Multi-Tone Steam Whistle (5s)", STEAM_CHIME_WHISTLE, ActionType.CONTINUOUS_5S,
                    new Vec3(0.52, 0.72, 0.50), 2.85, 31.0, 45.0, 10.0, CINEMA_FOV, 20, 26, 100),

            // Tier 4: 5 seconds continuous each
            new Scene("t4_ship_foghorn", "Tier 4 - Cargo Ship Foghorn (5s)", SHIP_FOGHORN, ActionType.CONTINUOUS_5S,
                    new Vec3(0.50, 0.55, 1.00), 4.35, -49.0, -35.0, 16.0, CINEMA_FOV, 20, 28, 100),
            new Scene("t4_airship_tyfon", "Tier 4 - Airship Tyfon (5s)", AIRSHIP_TYFON, ActionType.CONTINUOUS_5S,
                    new Vec3(0.50, 0.55, 1.00), 4.50, -51.0, -37.0, 18.0, CINEMA_FOV, 20, 28, 100),
            new Scene("t4_submarine_klaxon", "Tier 4 - Submarine Klaxon (5s)", SUBMARINE_KLAXON, ActionType.CONTINUOUS_5S,
                    new Vec3(0.50, 0.54, 0.46), 2.65, -37.0, -23.0, 16.0, CINEMA_FOV, 20, 24, 100),

            // Wrench pitch-change scenes: 1 horn per tier (fixed camera, first-person Wrench + Note overlay)
            new Scene("wrench_t1", "Wrench Pitch - Tier 1 (Bulb Horn)", BULB_HORN, ActionType.WRENCH_CYCLE,
                    new Vec3(0.50, 0.52, 0.55), 2.15, -36.0, -36.0, 12.0, WRENCH_FOV, 20, 22, 16),
            new Scene("wrench_t2", "Wrench Pitch - Tier 2 (Coiled Brass Bugle)", BRASS_BUGLE, ActionType.WRENCH_CYCLE,
                    new Vec3(0.50, 0.48, 0.52), 2.35, -42.0, -42.0, 12.0, WRENCH_FOV, 20, 22, 16),
            new Scene("wrench_t3", "Wrench Pitch - Tier 3 (5-Chime Train Horn)", DIESEL_TRAIN_HORN, ActionType.WRENCH_CYCLE,
                    new Vec3(0.50, 0.48, 0.50), 2.95, -38.0, -38.0, 18.0, WRENCH_FOV, 20, 24, 16),
            new Scene("wrench_t4", "Wrench Pitch - Tier 4 (Cargo Ship Foghorn)", SHIP_FOGHORN, ActionType.WRENCH_CYCLE,
                    new Vec3(0.50, 0.55, 1.00), 4.05, -40.0, -40.0, 15.0, WRENCH_FOV, 20, 26, 16),

            // Range comparison demo: Tier 2 (Klaxon, 64m) + Tier 4 (Ship Foghorn, 384m) blasting together
            // while camera glides straight back down the center of the runway to the 4th pillar (75m, past T2's 64m limit)
            // with only a very slight height rise (+2.5 blocks over the entire flight).
            new Scene("range_comparison", "Range Demo - Tier 2 vs Tier 4 (5m -> 75m)", RANGE_STAGE,
                    ActionType.DUAL_RANGE_PULLBACK,
                    new Vec3(-0.50, 0.85, 0.80),
                    5.40, 74.29,
                    0.0, 0.0,
                    11.75, 2.78,
                    CINEMA_FOV,
                    20,   // 1.0s idle lead-in close-up
                    28,   // 1.4s clean settle after release tail
                    235,  // 11.75s continuous dual blast (1.75s close + 7.5s pullback + 2.5s hold at 4th pillar)
                    55,   // start pullback at tick 55 (20t lead-in + 35t close-up blast)
                    150,  // 7.5s straight glide to the 4th pillar (Z=75)
                    null, RANGE_T2_ID),

            // Animated logo scene: Cargo Ship Foghorn on a clean 1x2 white quartz pedestal, framed for 1:1 square
            // matching the reference hero angle (piston left, grille right), firing one 20-tick stone-button pulse.
            new Scene("logo_ship_foghorn", "Logo - Cargo Ship Foghorn (Button Pulse)", LOGO_SHIP_FOGHORN,
                    ActionType.BUTTON_PULSE_ONCE,
                    new Vec3(0.50, 0.45, 1.05),
                    3.65, -52.0, -52.0, 2.0, 46.0f,
                    20,   // 1.0s idle lead-in
                    28,   // 1.4s clean settle after pulse
                    20)   // 20-tick stone button pulse
    );

    /** Short showcase variant: 2x clicks on the first two Light horns, minimum hold on all THREE_PART horns. */
    public static final List<Scene> SHORT_SCENES = SCENES.stream()
            .map(ShowcaseScenes::toShortScene)
            .toList();

    private static Scene toShortScene(Scene s) {
        if ("t1_bike_bell".equals(s.id()) || "t1_bulb_horn".equals(s.id())) {
            return withAction(s, ActionType.REPEAT_TWO, s.displayName().replace("(3x)", "(2x)"));
        }
        if ("t1_scooter_beep".equals(s.id()) || s.action() == ActionType.CONTINUOUS_5S) {
            String name = s.displayName().replace("(3x)", "(Min)").replace("(5s)", "(Min)");
            return withAction(s, ActionType.CONTINUOUS_MIN, name);
        }
        return s;
    }

    private static Scene withAction(Scene s, ActionType action, String displayName) {
        return new Scene(
                s.id(), displayName, s.bay(), action,
                s.targetOffsetFromHornPos(),
                s.distanceStart(), s.distanceEnd(),
                s.azimuthStartDeg(), s.azimuthEndDeg(),
                s.elevationStartDeg(), s.elevationEndDeg(),
                s.fov(),
                s.leadInTicks(), s.settleTicks(), s.holdOrGapTicks(),
                s.moveDelayTicks(), s.moveDurationTicks(),
                s.secondaryHornPos(), s.secondaryHornId()
        );
    }

    public static Optional<Scene> byId(String id) {
        return byId(SCENES, id);
    }

    public static Optional<Scene> byId(List<Scene> scenes, String id) {
        return scenes.stream().filter(s -> s.id().equals(id)).findFirst();
    }

    // --- Sky bookends (video intro/outro backgrounds) ---

    /** Sky pose: camera craned up from its scene pose and tilted up so only clouds fill the 9:16 crop. */
    public static final double SKY_RISE_BLOCKS = 8.0;
    public static final float SKY_PITCH_DEG = -75.0f;

    /**
     * Optional sky bookend of a scene. {@code introHoldTicks > 0}: the scene opens locked on the sky for that long,
     * then cranes/tilts down onto its normal shot over {@code introMoveTicks}. {@code outroAfterStep > 0}: after that
     * many actions (e.g. the 2nd Wrench click) the camera tilts back up to the sky over {@code outroMoveTicks} and
     * holds it for {@code outroHoldTicks}, ending the scene there. doDaylightCycle runs while the sky is on screen.
     */
    public record SkyBookend(int introHoldTicks, int introMoveTicks,
                             int outroAfterStep, int outroMoveTicks, int outroHoldTicks) {
        public boolean hasIntro() {
            return introHoldTicks > 0;
        }

        public int introTotalTicks() {
            return hasIntro() ? introHoldTicks + introMoveTicks : 0;
        }

        public boolean hasOutro() {
            return outroAfterStep > 0;
        }
    }

    /** 5.2 s on the sky (the Remotion title intro plays over it), then a 2.5 s crane down onto the Bike Bell. */
    private static final SkyBookend BIKE_BELL_SKY_INTRO = new SkyBookend(104, 50, 0, 0, 0);
    /** After the 2nd Wrench adjustment, a 2.5 s crane up to the sky held for 5 s (the outro background). */
    private static final SkyBookend SHIP_FOGHORN_SKY_OUTRO = new SkyBookend(0, 0, 2, 50, 100);

    public static @Nullable SkyBookend skyFor(Scene scene) {
        return switch (scene.id()) {
            case "t1_bike_bell" -> BIKE_BELL_SKY_INTRO;
            case "wrench_t4" -> SHIP_FOGHORN_SKY_OUTRO;
            default -> null;
        };
    }
}
