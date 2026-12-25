package com.radaeli.create_horns.gametest.client;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import java.util.stream.Stream;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.CreateClient;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.contraptions.actors.trainControls.ControlsHandler;
import com.simibubi.create.content.contraptions.bearing.BearingBlock;
import com.simibubi.create.content.contraptions.glue.SuperGlueEntity;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;

import dev.engine_room.flywheel.api.backend.BackendManager;

import net.minecraft.client.CameraType;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import com.radaeli.create_horns.api.AudioMode;
import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornRegistry;
import com.radaeli.create_horns.api.HornSource;
import com.radaeli.create_horns.api.HornsApi;
import com.radaeli.create_horns.client.ClientHornManager;
import com.radaeli.create_horns.client.VehicleHornKeys;
import com.radaeli.create_horns.client.render.BikeBellPose;
import com.radaeli.create_horns.client.render.BulbHornPose;
import com.radaeli.create_horns.client.render.HornPartials;
import com.radaeli.create_horns.client.sound.HornSoundInstance;
import com.radaeli.create_horns.client.tuning.TuningScreen;
import com.radaeli.create_horns.content.HornBlock;
import com.radaeli.create_horns.content.HornBlockEntity;
import com.radaeli.create_horns.registry.HornDefinitions;
import com.radaeli.create_horns.registry.ModBlocks;
import com.radaeli.create_horns.tuning.BlastStyle;
import com.radaeli.create_horns.tuning.HornTuning;
import com.radaeli.create_horns.tuning.HornTuning.Mood;

import static com.radaeli.create_horns.gametest.client.Game.ORIGIN;
import static com.radaeli.create_horns.gametest.client.Game.equal;
import static com.radaeli.create_horns.gametest.client.Game.that;

/** What only a running client shows: that each loader connects the mod to the screen, the speakers and the keys. */
final class ClientScenarios {
    private static final boolean FORGE = "forge".equals(System.getProperty("create_horns.loader"));
    /** Pixels of a 1280x720 picture. Well below the smallest horn, and above what shimmers. */
    private static final int VISIBLE = 400;
    private static final int MOVED = 25;

    private ClientScenarios() {}

    static void register(BiConsumer<String, ClientTests.Scenario> suite) {
        suite.accept("cat_04_models_and_names", ClientScenarios::models);
        suite.accept("vis_02_horns_with_flywheel", g -> horns(g, true));
        suite.accept("vis_02_horns_without_flywheel", g -> horns(g, false));
        suite.accept("cli_02_every_horn_sounds", ClientScenarios::sounds);
        suite.accept("vis_03_particles", ClientScenarios::particles);
        suite.accept("vis_04_camera_shake", ClientScenarios::shake);
        suite.accept("afi_02_tuning_screen", ClientScenarios::tuning);
        suite.accept("mao_08_first_person", ClientScenarios::firstPerson);
        suite.accept("mao_08_third_person", ClientScenarios::thirdPerson);
        suite.accept("vei_01_key_on_a_contraption", ClientScenarios::contraption);
        suite.accept("net_07_leaving_and_coming_back", ClientScenarios::leaving);
    }

    // --- resources ---

    private static void models(Game g) {
        List<String> problems = new ArrayList<>();
        g.onClient(() -> {
            for (HornDefinition horn : HornRegistry.all()) {
                Map<String, BakedModel> models = new LinkedHashMap<>();
                var block = ModBlocks.get(horn);
                for (BlockState state : block.getStateDefinition().getPossibleStates()) {
                    models.put(state.toString(), g.mc().getBlockRenderer().getBlockModel(state));
                }
                models.put(horn.name() + " item", g.mc().getItemRenderer().getModel(new ItemStack(block), null, null, 0));
                HornPartials.Set partials = HornPartials.get(horn);
                that(partials != null && partials.parts().length > 0, horn.name() + " has no moving parts");
                for (int i = 0; i < partials.parts().length; i++) models.put(horn.name() + " part " + i, partials.parts()[i].get());
                if (horn.handheld()) {
                    models.put(horn.name() + " body", partials.body().get());
                    if (!models.get(horn.name() + " item").isCustomRenderer()) problems.add(horn.name() + " is drawn as a plain item");
                }
                models.forEach((name, model) -> {
                    if (model == null || model == g.mc().getModelManager().getMissingModel()) problems.add(name + " has no model");
                    else if (missingTexture(model)) problems.add(name + " has no texture");
                });
                if (!I18n.exists(block.getDescriptionId())) problems.add(horn.name() + " has no name");
            }
            var key = VehicleHornKeys.VEHICLE_HORN;
            if (!Arrays.asList(g.mc().options.keyMappings).contains(key)) problems.add("the key of the horns is not in the options");
            if (!I18n.exists(key.getName()) || !I18n.exists(key.getCategory())) problems.add("the key of the horns has no name");
        });
        that(problems.isEmpty(), problems.toString());
    }

    private static boolean missingTexture(BakedModel model) {
        return Stream.concat(Stream.of((Direction) null), Stream.of(Direction.values()))
                .flatMap(side -> model.getQuads(null, side, RandomSource.create(0)).stream())
                .anyMatch(quad -> quad.getSprite().contents().name().equals(MissingTextureAtlasSprite.getLocation()));
    }

    // --- drawing ---

    private static void flywheel(Game g, boolean on) {
        if (g.client(BackendManager::isBackendOn) == on) return;
        String backend = on ? "DEFAULT" : "flywheel:off";
        g.onClient(() -> g.mc().player.connection.sendCommand("flywheel backend " + backend));
        g.until("Flywheel " + backend, () -> BackendManager.isBackendOn() == on);
    }

    /**
     * Each horn is there and moves when it sounds. The moving parts are not in the chunk: with no particles and no camera
     * shake, only they can change the picture.
     */
    private static void horns(Game g, boolean flywheel) {
        flywheel(g, flywheel);
        List<String> problems = new ArrayList<>();
        StringBuilder seen = new StringBuilder();
        g.onClient(() -> g.mc().options.hideGui = true);
        g.look(Vec3.atCenterOf(ORIGIN), Vec3.atCenterOf(ORIGIN).add(-1.6, 1, -2));
        g.config(Map.of("effects.particleDensity", 0.0, "effects.cameraShake", false), () -> {
            Frame sky = g.still();
            for (HornDefinition horn : HornRegistry.all()) {
                try {
                    g.horn(horn, ORIGIN);
                    Frame still = g.still();
                    int drawn = still.different(sky);
                    g.onServer(() -> ((HornBlockEntity) g.level().getBlockEntity(ORIGIN)).click(g.player()));
                    int moved = 0;
                    for (int i = 0; i < 60 && moved < MOVED; i++) moved = Math.max(moved, g.frame().different(still));
                    seen.append(String.format(" %s: drawn %d, moved %d;", horn.name(), drawn, moved));
                    if (drawn < VISIBLE) problems.add(horn.name() + " is not drawn (" + drawn + " pixels)");
                    if (moved < MOVED) problems.add(horn.name() + " does not move (" + moved + " pixels)");
                } catch (AssertionError e) {
                    problems.add(horn.name() + ": " + e.getMessage());
                }
                g.set(ORIGIN, Blocks.AIR.defaultBlockState());
                g.set(ORIGIN.north(), Blocks.AIR.defaultBlockState());
                g.still();
            }
        });
        ClientTests.LOGGER.info("Pixels:{}", seen);
        that(problems.isEmpty(), problems.toString());
    }

    // --- sound ---

    private static void sounds(Game g) {
        Map<HornDefinition, HornSource> horns = new LinkedHashMap<>();
        List<BlockPos> power = new ArrayList<>();
        int i = 0;
        for (HornDefinition horn : HornRegistry.all()) {
            BlockPos pos = ORIGIN.offset(i % 4 * 4 - 6, -3, i / 4 * 4 - 6);
            horns.put(horn, g.horn(horn, pos));
            power.add(pos.below());
            i++;
        }
        power.forEach(pos -> g.power(pos, true));
        for (HornDefinition horn : horns.keySet()) {
            String last = horn.audioMode() == AudioMode.ONESHOT ? "oneshot" : "loop";
            g.until(horn.name() + " to play its " + last, () -> g.clips(horn).stream().anyMatch(s -> s.getLocation().getPath().contains(last) && g.playing(s)));
        }
        g.ticks(5);
        g.onClient(() -> horns.forEach((horn, source) -> {
            that(ClientHornManager.stateFor(source) != null, horn.name() + " has no animation");
            HornSoundInstance clip = g.clips(horn).get(g.clips(horn).size() - 1);
            that(clip.getVolume() > 0, horn.name() + " is silent");
        }));
        power.forEach(pos -> g.power(pos, false));
        horns.forEach((horn, source) -> g.until(horn.name() + " to end", () -> ClientHornManager.stateFor(source) == null
                && g.clips(horn).stream().noneMatch(g::playing)));
        for (HornDefinition horn : horns.keySet()) {
            List<String> parts = g.clips(horn).stream().map(s -> s.getLocation().getPath().replaceAll(".*[._/]", "")).distinct().toList();
            equal(horn.audioMode() == AudioMode.ONESHOT ? List.of("oneshot") : List.of("start", "loop", "end"), parts, "clips of " + horn.name());
            // The sound thread tells the mod the channel of each clip, to line it up with the one before
            for (HornSoundInstance clip : g.clips(horn)) {
                that(!Game.field(HornSoundInstance.class, clip, "channel").equals(0), clip.getLocation() + " was not lined up");
            }
        }
    }

    // --- effects ---

    private static void particles(Game g) {
        HornSource horn = g.horn(HornDefinitions.STEAM_CHIME_WHISTLE, ORIGIN.offset(0, 0, 3));
        BlockPos power = ORIGIN.offset(0, -1, 3);
        Supplier<Integer> count = () -> Integer.parseInt(g.mc().particleEngine.countParticles());
        g.config(Map.of("effects.particleDensity", 0.0), () -> {
            g.until("no particles", () -> count.get() == 0);
            g.power(power, true);
            g.until("the horn", () -> ClientHornManager.stateFor(horn) != null);
            for (int i = 0; i < 20; i++) {
                g.ticks(1);
                equal(0, g.client(count), "particles with a density of 0");
            }
        });
        g.until("particles", () -> count.get() > 0);
        g.power(power, false);
    }

    private static void shake(Game g) {
        HornSource horn = g.horn(HornDefinitions.SHIP_FOGHORN, ORIGIN.offset(0, 0, 3));
        g.power(ORIGIN.offset(0, -1, 3), true);
        g.until("the horn", () -> ClientHornManager.stateFor(horn) != null);
        Supplier<Float> turned = () -> {
            var camera = g.mc().gameRenderer.getMainCamera();
            return Math.abs(camera.getYRot() - g.mc().player.getYRot()) + Math.abs(camera.getXRot() - g.mc().player.getXRot());
        };
        g.until("the camera to shake", () -> turned.get() > 0.02);
        g.config(Map.of("effects.cameraShake", false), () -> {
            g.frames(2);
            for (int i = 0; i < 20; i++) {
                g.frames(1);
                that(g.client(turned) < 0.001, "the camera shakes when it is turned off");
            }
        });
    }

    // --- the tuning screen ---

    private static void tuning(Game g) {
        BlockPos pos = ORIGIN.offset(0, 0, 2);
        HornSource source = g.horn(HornDefinitions.KLAXON_HORN, pos);
        g.look(Vec3.atCenterOf(pos), Vec3.atCenterOf(ORIGIN));
        g.hold(InteractionHand.MAIN_HAND, AllItems.WRENCH.asStack());
        g.until("the horn under the crosshair", () -> g.mc().hitResult instanceof BlockHitResult hit && hit.getBlockPos().equals(pos));
        String hint = I18n.get("create_horns.tuning.edit");
        g.until("the hint", () -> CreateClient.VALUE_SETTINGS_HANDLER.lastHoverTip != null
                && CreateClient.VALUE_SETTINGS_HANDLER.lastHoverTip.stream().anyMatch(line -> line.getString().equals(hint)));

        g.press(g.mc().options.keyUse);
        g.until("the tuning screen", () -> g.mc().screen instanceof TuningScreen);
        g.frames(2);
        HornTuning first = new HornTuning(Mood.DARK, 19, BlastStyle.NORMAL);
        g.onClient(() -> {
            double[] cell = cell(g, first);
            that(g.mc().screen.mouseClicked(cell[0], cell[1], 0), "a click on a note does nothing");
            that(g.mc().screen.mouseReleased(cell[0], cell[1], 0), "the click does not end");
        });
        saved(g, pos, first);
        g.until("the note to be heard", () -> g.clips(HornDefinitions.KLAXON_HORN).stream().anyMatch(g::playing));
        that(g.server(() -> !HornsApi.isActive(g.level(), source)), "everyone hears the note being chosen");

        // The wheel has another signature in each version of the game
        HornTuning second = new HornTuning(Mood.DARK, 20, BlastStyle.NORMAL);
        g.onClient(() -> {
            double[] cell = cell(g, first);
            that(g.mc().screen.mouseScrolled(cell[0], cell[1], 1), "the wheel does nothing");
        });
        saved(g, pos, second);

        HornTuning third = second.with(BlastStyle.SHORT);
        g.onClient(() -> {
            var chip = (net.minecraft.client.gui.components.AbstractWidget) ((Map<?, ?>) Game.call(g.mc().screen, "chips")).get(BlastStyle.SHORT);
            that(g.mc().screen.mouseClicked(chip.getX() + 3, chip.getY() + 3, 0), "a click on a style does nothing");
        });
        saved(g, pos, third);
        Frame open = g.frame();
        g.onClient(() -> g.mc().screen.onClose());
        g.until("the screen to close", () -> g.mc().screen == null);
        that(g.frame().different(open) > 20_000, "the tuning screen is not drawn");

        g.press(g.mc().options.keyUse);
        g.until("the tuning screen again", () -> g.mc().screen instanceof TuningScreen);
        equal(third, g.client(() -> Game.call(g.mc().screen, "tuning")), "tuning on a screen opened again");
    }

    private static double[] cell(Game g, HornTuning tuning) {
        Object grid = Game.call(g.mc().screen, "grid");
        return new double[] {(int) Game.call(grid, "centerX", tuning.note()) + 0.5, (int) Game.call(grid, "rowY", tuning.mood()) + 5};
    }

    /** The server has it, and told the client. */
    private static void saved(Game g, BlockPos pos, HornTuning tuning) {
        g.until(tuning + " to be saved", () -> g.mc().level.getBlockEntity(pos) instanceof HornBlockEntity horn && horn.tuning().equals(tuning));
        equal(tuning, g.server(() -> ((HornBlockEntity) g.level().getBlockEntity(pos)).tuning()), "tuning on the server");
    }

    // --- hands ---

    private static boolean lime(int color) {
        return Frame.green(color) > Frame.red(color) + 40 && Frame.green(color) > 2 * Frame.blue(color);
    }

    private static ItemStack stack(HornDefinition horn) {
        return new ItemStack(ModBlocks.get(horn));
    }

    private static void firstPerson(Game g) {
        g.stand(Vec3.atCenterOf(ORIGIN), 0, -20);
        g.ticks(10);
        Frame empty = g.still();
        for (HornDefinition horn : List.of(HornDefinitions.BIKE_BELL, HornDefinitions.BULB_HORN)) {
            g.hold(InteractionHand.OFF_HAND, stack(horn)); // an empty left hand draws nothing, not even an arm
            g.ticks(10);
            int drawn = g.still().different(empty);
            that(drawn > 10 * VISIBLE, horn.name() + " is not drawn in the hand (" + drawn + " pixels)");
        }

        // The hand that squeezes the Bulb Horn does not dip, as it does when an item is used
        Frame resting = g.still();
        int top = resting.top(empty);
        g.press(g.mc().options.keyUse);
        g.until("the Bulb Horn", () -> g.clips(HornDefinitions.BULB_HORN).stream().anyMatch(g::playing));
        int lowest = 0;
        for (int i = 0; i < 10; i++) lowest = Math.max(lowest, g.frame().top(empty));
        that(lowest <= top + empty.height() / 20, "the Bulb Horn dips from row " + top + " to " + lowest);
        g.until("the hand to rest", () -> ((Map<?, ?>) Game.field(BulbHornPose.class, null, "ACTIVE")).isEmpty());

        // The hand that rings the Bike Bell lets go of what it had
        g.hold(InteractionHand.OFF_HAND, new ItemStack(Items.LIME_CONCRETE));
        g.hold(InteractionHand.MAIN_HAND, stack(HornDefinitions.BIKE_BELL));
        g.ticks(10);
        bell(g);
    }

    /** Rings the bell with something lime in the other hand, which is not drawn meanwhile. */
    private static void bell(Game g) {
        int lime = g.frame().count(ClientScenarios::lime);
        that(lime > VISIBLE, "the other hand is not drawn (" + lime + " pixels)");
        g.hold(g.mc().options.keyUse, true);
        g.until("the Bike Bell", () -> g.clips(HornDefinitions.BIKE_BELL).stream().anyMatch(g::playing));
        g.ticks(5);
        int ringing = g.frame().count(ClientScenarios::lime);
        g.hold(g.mc().options.keyUse, false);
        that(ringing < lime / 20, "the hand at the bell still holds its item (" + ringing + " of " + lime + " pixels)");
    }

    private static void thirdPerson(Game g) {
        g.onClient(() -> g.mc().options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        g.hold(InteractionHand.OFF_HAND, new ItemStack(Items.LIME_CONCRETE));
        g.hold(InteractionHand.MAIN_HAND, stack(HornDefinitions.BIKE_BELL));
        g.ticks(10);
        near(-54, right(g), 6, "arm that holds the bell");
        bell(g);
        g.until("the hand to rest", () -> ((Map<?, ?>) Game.field(BikeBellPose.class, null, "ACTIVE")).isEmpty());
        g.hold(g.mc().options.keyUse, true);
        g.until("both arms at the bell", () -> right(g) < -78 && degrees(model(g).leftArm.xRot) < -85);
        g.hold(g.mc().options.keyUse, false);

        g.hold(InteractionHand.MAIN_HAND, stack(HornDefinitions.BULB_HORN));
        g.ticks(10);
        near(-18, g.client(() -> right(g)), 6, "arm that holds the Bulb Horn");
        g.hold(g.mc().options.keyUse, true);
        g.until("the arm to raise the Bulb Horn", () -> right(g) < -68);
        g.hold(g.mc().options.keyUse, false);
        g.until("the arm to come down", () -> right(g) > -24);
    }

    private static PlayerModel<?> model(Game g) {
        return ((PlayerRenderer) g.mc().getEntityRenderDispatcher().getRenderer(g.mc().player)).getModel();
    }

    /** Degrees of the right arm in the last frame. */
    private static double right(Game g) {
        return degrees(model(g).rightArm.xRot);
    }

    private static double degrees(float angle) {
        return Math.toDegrees(angle);
    }

    private static void near(double expected, double actual, double tolerance, String what) {
        that(Math.abs(expected - actual) <= tolerance, what + ": expected " + expected + ", got " + actual);
    }

    // --- vehicles ---

    /** Gold and brass, which neither the sky nor lime have. */
    private static boolean warm(int color) {
        return Frame.red(color) > Frame.blue(color) + 40 && Frame.red(color) > Frame.green(color) + 10;
    }

    private static void contraption(Game g) {
        // In a development environment, Create does not draw contraptions with Flywheel on Forge
        flywheel(g, !FORGE);
        BlockPos bearing = ORIGIN.below(8), anchor = bearing.above(), hornAt = anchor.offset(3, 1, 0);
        BlockState lime = Blocks.LIME_CONCRETE.defaultBlockState();
        g.set(bearing, AllBlocks.MECHANICAL_BEARING.getDefaultState().setValue(BearingBlock.FACING, Direction.UP));
        for (int x = -3; x <= 3; x++) for (int z = -1; z <= 1; z++) g.set(anchor.offset(x, 0, z), lime);
        g.onClient(() -> g.mc().options.hideGui = true);
        g.stand(Vec3.atCenterOf(ORIGIN), 0, 90);
        int before = g.still().count(ClientScenarios::warm);
        g.horn(ModBlocks.get(HornDefinitions.BRASS_BUGLE).defaultBlockState().setValue(HornBlock.FACING, Direction.UP), hornAt);
        int placed = g.still().count(ClientScenarios::warm) - before;
        that(placed > MOVED, "the horn cannot be seen from above (" + placed + " pixels)");
        g.onServer(() -> g.level().addFreshEntity(new SuperGlueEntity(g.level(), SuperGlueEntity.span(anchor.offset(-3, 0, -1), anchor.offset(3, 1, 1)))));
        g.set(bearing.below(), AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(CreativeMotorBlock.FACING, Direction.UP));
        Supplier<List<AbstractContraptionEntity>> found = () -> g.mc().level.getEntitiesOfClass(AbstractContraptionEntity.class, new AABB(bearing).inflate(4));
        g.until("the contraption", () -> found.get().size() == 1);
        g.ticks(10);
        g.frames(3);
        int turning = g.frame().count(ClientScenarios::warm) - before;
        that(turning > placed / 3, "the horn on the contraption is not drawn (" + turning + " of " + placed + " pixels)");

        // Create only lets a player drive a train, so the two sides are told what its controls would tell them
        int id = g.client(() -> found.get().get(0).getId());
        g.onServer(() -> ((AbstractContraptionEntity) g.level().getEntity(id)).setControllingPlayer(g.player().getUUID()));
        g.onClient(() -> ControlsHandler.startControlling(found.get().get(0), BlockPos.ZERO));
        g.hold(VehicleHornKeys.VEHICLE_HORN, true);
        g.until("the horn", () -> g.clips(HornDefinitions.BRASS_BUGLE).stream().anyMatch(s -> s.isLooping() && g.playing(s)));
        HornSoundInstance loop = g.clips(HornDefinitions.BRASS_BUGLE).stream().filter(HornSoundInstance::isLooping).findFirst().orElseThrow();
        Supplier<Vec3> where = () -> new Vec3(loop.getX(), loop.getY(), loop.getZ());
        Vec3 from = g.client(where);
        g.ticks(10);
        that(g.playing(loop), "the key does not hold the horn");
        that(g.client(where).distanceTo(from) > 0.5, "the sound does not follow the contraption");
        g.hold(VehicleHornKeys.VEHICLE_HORN, false);
        g.until("the horn to end", () -> g.clips(HornDefinitions.BRASS_BUGLE).stream().noneMatch(g::playing));
        g.onClient(ControlsHandler::stopControlling);
    }

    // --- another world ---

    private static void leaving(Game g) {
        BlockPos pos = ORIGIN.offset(0, 0, 3);
        HornSource horn = g.horn(HornDefinitions.TRUCK_AIRHORN, pos);
        g.power(pos.below(), true);
        g.face(180, 0); // away from the horn, to ring in the air
        g.hold(InteractionHand.MAIN_HAND, stack(HornDefinitions.BIKE_BELL));
        g.ticks(2);
        g.hold(g.mc().options.keyUse, true);
        g.until("the bell", () -> g.clips(HornDefinitions.BIKE_BELL).stream().anyMatch(g::playing));
        g.until("the horn", () -> g.clips(HornDefinitions.TRUCK_AIRHORN).stream().anyMatch(s -> s.isLooping() && g.playing(s)));
        g.hold(g.mc().options.keyUse, false);
        g.leaveWorld();
        g.until("silence on the title screen", 5, () -> ClientHornManager.stateFor(horn) == null && g.played.stream().noneMatch(g::playing));
        equal(Map.of(), g.client(() -> Game.field(BikeBellPose.class, null, "ACTIVE")), "players kept after the world");

        g.played.clear();
        g.openWorld();
        g.until("the powered horn to go on", () -> g.clips(HornDefinitions.TRUCK_AIRHORN).stream().anyMatch(s -> s.isLooping() && g.playing(s)));
        g.power(pos.below(), false);
        g.until("the horn to end", () -> g.clips(HornDefinitions.TRUCK_AIRHORN).stream().noneMatch(g::playing));
    }
}
