package com.radaeli.create_horns.gametest;

import java.util.List;

import com.simibubi.create.AllItems;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsPacket;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import com.radaeli.create_horns.api.AudioMode;
import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornMultiblock;
import com.radaeli.create_horns.api.HornPhase;
import com.radaeli.create_horns.api.HornRegistry;
import com.radaeli.create_horns.api.HornSource;
import com.radaeli.create_horns.api.HornTrigger;
import com.radaeli.create_horns.api.HornsApi;
import com.radaeli.create_horns.content.HornBlock;
import com.radaeli.create_horns.content.HornBlockEntity;
import com.radaeli.create_horns.content.HornPart;
import com.radaeli.create_horns.content.LargeHornBlock;
import com.radaeli.create_horns.registry.HornDefinitions;
import com.radaeli.create_horns.registry.ModBlocks;
import com.radaeli.create_horns.tuning.BlastStyle;
import com.radaeli.create_horns.tuning.HornSetting;
import com.radaeli.create_horns.tuning.HornTuning;
import com.radaeli.create_horns.tuning.HornTuning.Mood;

import static com.radaeli.create_horns.gametest.Check.equal;
import static com.radaeli.create_horns.gametest.Check.that;

/** Horns placed in the world: players, redstone, tuning and what is saved. */
final class BlockScenarios {
    private BlockScenarios() {}

    static void register(HornGameTests suite) {
        suite.add("bl_01_places_on_every_face", h -> placement(new Scene(h)));
        suite.add("bl_11_follows_the_player_on_floor_and_ceiling", h -> heading(new Scene(h)));
        suite.add("bl_02_two_block_horns_need_room", h -> largePlacement(new Scene(h)));
        suite.add("bl_03_two_block_horn_is_one", h -> largeAsOne(new Scene(h)));
        suite.add("bl_04_click_cooldown", h -> clicks(new Scene(h)));
        suite.add("bl_07_redstone_pulses", h -> pulses(new Scene(h)));
        suite.add("bl_08_either_half_powers", h -> largeRedstone(new Scene(h)));
        suite.add("reload", "bl_09_powered_horn_resumes_with_its_chunk", 600, BlockScenarios::reload);
        suite.add("bl_09_cat_06_saved_tuning", h -> saved(new Scene(h)));
        suite.add("afi_01_settings_come_from_the_screen", h -> settings(new Scene(h)));
        suite.add("afi_03_wrench_and_clipboard", h -> wrench(new Scene(h)));
        suite.add("afi_01_style_sets_the_length", h -> styles(new Scene(h)));
    }

    private static ItemStack item(HornDefinition horn) {
        return new ItemStack(BuiltInRegistries.ITEM.get(horn.id()), 64);
    }

    private static void placement(Scene s) {
        TestPlayer player = s.player(1, 1, 1);
        BlockPos stone = s.at(8, 6, 8);
        s.set(stone, Blocks.STONE.defaultBlockState());
        for (HornDefinition horn : HornRegistry.all()) {
            if (horn.multiblock() != HornMultiblock.SINGLE) continue;
            player.hold(InteractionHand.MAIN_HAND, item(horn));
            player.entity.setShiftKeyDown(true); // some horns are also used from the hand
            for (Direction face : Direction.values()) for (boolean water : new boolean[] {false, true}) {
                String what = horn.id() + " on " + face + (water ? " under water" : "");
                BlockPos pos = stone.relative(face);
                s.set(pos, (water ? Blocks.WATER : Blocks.AIR).defaultBlockState());
                that(player.use(stone, face).consumesAction(), what + " was not placed");
                BlockState state = s.level.getBlockState(pos);
                that(state.is(ModBlocks.get(horn)), what + " is " + state);
                equal(face, state.getValue(HornBlock.FACING), what);
                equal(water, state.getValue(HornBlock.WATERLOGGED), what);
                equal(water, state.getFluidState().isSource(), what);
                that(!state.getShape(s.level, pos).isEmpty(), what + " has no shape");
                HornSource source = s.hornAt(pos).source();
                HornsApi.start(s.level, source, Vec3.atCenterOf(pos), horn.id(), horn.defaultNote(), HornTrigger.CLICK, true);
                that(HornsApi.isActive(s.level, source), what + " does not sound");
                s.set(pos, Blocks.AIR.defaultBlockState());
                that(!HornsApi.isActive(s.level, source), what + " sounds after it is gone");
            }
        }
        s.end();
    }

    private static void heading(Scene s) {
        TestPlayer player = s.player(1, 1, 1);
        BlockPos stone = s.at(8, 6, 8);
        s.set(stone, Blocks.STONE.defaultBlockState());
        for (HornDefinition horn : HornRegistry.all()) {
            if (horn.multiblock() != HornMultiblock.SINGLE) continue;
            player.hold(InteractionHand.MAIN_HAND, item(horn));
            player.entity.setShiftKeyDown(true);
            for (Direction look : Direction.Plane.HORIZONTAL) for (Direction face : Direction.values()) {
                String what = horn.id() + " on " + face + " looking " + look;
                BlockPos pos = stone.relative(face);
                player.entity.setYRot(look.toYRot());
                that(player.use(stone, face).consumesAction(), what + " was not placed");
                BlockState state = s.level.getBlockState(pos);
                equal(face, state.getValue(HornBlock.FACING), what);
                equal(face.getAxis().isVertical() ? look : Direction.NORTH, state.getValue(HornBlock.HEADING), what);
                s.set(pos, Blocks.AIR.defaultBlockState());
            }
        }
        s.end();
    }

    private static void largePlacement(Scene s) {
        TestPlayer player = s.player(1, 1, 1);
        BlockPos floor = s.at(8, 3, 8), back = floor.above();
        s.set(floor, Blocks.STONE.defaultBlockState());
        for (HornDefinition horn : List.of(HornDefinitions.SHIP_FOGHORN, HornDefinitions.AIRSHIP_TYFON)) {
            for (Direction facing : Direction.Plane.HORIZONTAL) {
                String what = horn.id() + " to " + facing;
                BlockPos front = back.relative(facing);
                player.entity.setYRot(facing.toYRot());
                player.hold(InteractionHand.MAIN_HAND, item(horn));

                s.set(front, Blocks.STONE.defaultBlockState());
                player.use(floor, Direction.UP);
                that(s.level.getBlockState(back).isAir(), what + " went through a stone");

                s.set(front, Blocks.AIR.defaultBlockState());
                that(player.use(floor, Direction.UP).consumesAction(), what + " was not placed");
                BlockState state = s.level.getBlockState(back);
                equal(facing, state.getValue(LargeHornBlock.FACING), what);
                equal(HornPart.BACK, state.getValue(LargeHornBlock.PART), what);
                equal(state.setValue(LargeHornBlock.PART, HornPart.FRONT), s.level.getBlockState(front), what);

                s.set(front, Blocks.AIR.defaultBlockState());
                that(s.level.getBlockState(back).isAir(), what + " stayed in half");
            }
        }
        s.end();
    }

    private static void largeAsOne(Scene s) {
        TestPlayer player = s.player(1, 1, 1);
        BlockPos back = s.at(8, 4, 8), front = back.north();
        HornBlockEntity horn = s.horn(HornDefinitions.SHIP_FOGHORN, back);
        that(s.hornAt(front).controller() == horn, "the front does not lead to the back");
        that(player.use(front, Direction.UP).consumesAction(), "the click was ignored");
        that(HornsApi.isActive(s.level, HornSource.block(back)), "a click on the front does nothing");

        that(player.entity.gameMode.destroyBlock(front), "the front cannot be broken");
        that(s.level.getBlockState(back).isAir() && s.level.getBlockState(front).isAir(), "half of the horn stayed");
        equal(1, drops(s, back), "drops in survival");
        s.phase(HornPhase.IDLE, HornSource.block(back), "after it broke");

        s.horn(HornDefinitions.SHIP_FOGHORN, back);
        player.entity.setGameMode(GameType.CREATIVE);
        player.entity.gameMode.destroyBlock(front);
        that(s.level.getBlockState(back).isAir(), "half of the horn stayed in creative");
        equal(1, drops(s, back), "drops after breaking one more in creative");
        items(s, back).forEach(ItemEntity::discard);
        s.end();
    }

    private static List<ItemEntity> items(Scene s, BlockPos pos) {
        return s.level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3));
    }

    private static int drops(Scene s, BlockPos pos) {
        return items(s, pos).stream().mapToInt(i -> i.getItem().getCount()).sum();
    }

    private static void clicks(Scene s) {
        TestPlayer player = s.player(5, 1, 5);
        BlockPos a = s.at(4, 1, 8), b = s.at(8, 1, 8);
        s.horn(HornDefinitions.SCOOTER_BEEP, a);
        s.horn(HornDefinitions.SCOOTER_BEEP, b);
        HornSource first = HornSource.block(a), second = HornSource.block(b);
        s.after(0, () -> {
            player.forget();
            player.use(a, Direction.UP);
            s.phase(HornPhase.ATTACK, first, "first click on a new horn");
            equal(1, player.starts(first).size(), "starts the player heard of");
            equal(HornDefinitions.SCOOTER_BEEP.id(), player.starts(first).get(0).hornId(), "horn");
            equal(HornTuning.DEFAULT.encode(), player.starts(first).get(0).note(), "note");
            HornsApi.stop(s.level, first);
            equal(1, player.stops(first).size(), "stops the player heard of");
        }).after(3, () -> {
            player.use(a, Direction.UP);
            s.phase(HornPhase.IDLE, first, "3 ticks after a click");
            player.use(b, Direction.UP);
            s.phase(HornPhase.ATTACK, second, "another horn");
        }).after(1, () -> {
            player.use(a, Direction.UP);
            s.phase(HornPhase.ATTACK, first, "4 ticks after a click");
        }).end();
    }

    private static void pulses(Scene s) {
        HornSource[] horns = new HornSource[4];
        BlockPos[] power = new BlockPos[4];
        int[] lengths = {1, 4, 5, 6};
        for (int i = 0; i < 4; i++) {
            BlockPos pos = s.at(2 + 4 * i, 1, 8);
            s.horn(HornDefinitions.SCOOTER_BEEP, pos); // attack 6, at least 6 of sustain, release 8
            horns[i] = HornSource.block(pos);
            power[i] = pos.north();
        }
        s.after(2, () -> {
            for (int i = 0; i < 4; i++) {
                s.power(power[i], true);
                s.phase(HornPhase.ATTACK, horns[i], "when the signal comes");
            }
        });
        for (int tick = 1; tick <= 26; tick++) {
            int now = tick;
            s.after(1, () -> {
                for (int i = 0; i < 4; i++) {
                    if (now == lengths[i]) s.power(power[i], false);
                    // A pulse plays the short cycle; a longer signal ends with the attack or right away.
                    int release = lengths[i] < HornBlockEntity.PULSE_THRESHOLD_TICKS ? 12 : 6;
                    HornPhase expected = now < 6 ? HornPhase.ATTACK : now < release ? HornPhase.SUSTAIN
                            : now < release + 8 ? HornPhase.RELEASE : HornPhase.IDLE;
                    s.phase(expected, horns[i], "tick " + now + " of a signal of " + lengths[i]);
                }
            });
        }
        s.end();
    }

    private static void largeRedstone(Scene s) {
        BlockPos back = s.at(8, 1, 8), front = back.north();
        HornSource source = HornSource.block(back);
        s.horn(HornDefinitions.AIRSHIP_TYFON, back);
        s.after(2, () -> {
            s.power(back.above(), true);
            s.power(front.above(), true);
        }).after(60, () -> {
            s.phase(HornPhase.SUSTAIN, source, "both halves powered");
            s.power(back.above(), false);
            that(HornsApi.isHeld(s.level, source), "the front alone does not hold the horn");
            s.power(front.above(), false);
            s.phase(HornPhase.RELEASE, source, "no half powered");
            s.power(front.above(), true);
            that(HornsApi.isHeld(s.level, source), "the front alone does not start the horn");
            s.set(back, Blocks.AIR.defaultBlockState());
            s.phase(HornPhase.IDLE, source, "after it broke");
        }).end();
    }

    /** The chunk really leaves the memory and comes back from the disk. */
    private static void reload(GameTestHelper h) {
        Scene s = new Scene(h);
        BlockPos pos = s.at(8, 1, 8).offset(4000, 0, 0);
        ChunkPos chunk = new ChunkPos(pos);
        HornSource source = HornSource.block(pos);
        HornTuning tuning = new HornTuning(Mood.DARK, 19, BlastStyle.NORMAL);
        HornBlockEntity[] before = new HornBlockEntity[1];
        TestPlayer player = s.player(8, 1, 8);
        s.level.setChunkForced(chunk.x, chunk.z, true);
        s.level.getChunkAt(pos);
        s.until(() -> that(s.level.isPositionEntityTicking(pos), "the chunk does not tick")).after(1, () -> {
            before[0] = s.horn(HornDefinitions.AIRSHIP_TYFON, pos);
            before[0].setTuning(tuning);
            s.power(pos.above(), true);
            that(HornsApi.isHeld(s.level, source), "redstone does not hold the horn");
            s.level.setChunkForced(chunk.x, chunk.z, false);
            HornsApi.stop(s.level, source); // a horn that sounds keeps its chunk in memory
        }).until(() -> that(s.level.getChunkSource().getChunkNow(chunk.x, chunk.z) == null, "the chunk is still loaded")).after(20, () -> {
            player.moveTo(Vec3.atCenterOf(pos.above(20)));
            player.forget();
            s.level.setChunkForced(chunk.x, chunk.z, true);
        }).until(() -> that(HornsApi.isHeld(s.level, source), "the horn stayed silent after its chunk came back")).after(5, () -> {
            HornBlockEntity horn = s.hornAt(pos);
            that(horn != before[0], "the horn was never unloaded");
            equal(tuning, horn.tuning(), "tuning after the reload");
            that(horn.isPowered(), "forgot the redstone");
            equal(1, player.starts(source).size(), "times it started");
            s.power(pos.above(), false);
            that(!HornsApi.isHeld(s.level, source), "redstone does not let go of a reloaded horn");
            s.set(pos, Blocks.AIR.defaultBlockState());
            s.level.setChunkForced(chunk.x, chunk.z, false);
        }).end();
    }

    private static void saved(Scene s) {
        BlockPos pos = s.at(8, 1, 8);
        HornTuning tuning = new HornTuning(Mood.DARK, 19, BlastStyle.NORMAL);
        HornBlockEntity typhon = s.horn(HornDefinitions.AIRSHIP_TYFON, pos);
        that(typhon.setTuning(tuning), "the tuning did not change");
        CompoundTag tag = typhon.saveWithoutMetadata();
        equal(tuning.encode(), tag.getInt("Tuning"), "saved tuning");
        equal(tuning.encode(), typhon.getUpdateTag().getInt("Tuning"), "tuning sent to who sees the block");
        typhon.load(new CompoundTag());
        equal(HornTuning.DEFAULT, typhon.tuning(), "no tuning saved");
        CompoundTag unknown = new CompoundTag();
        unknown.putInt("Tuning", 9999);
        typhon.load(unknown);
        equal(HornTuning.DEFAULT, typhon.tuning(), "a tuning that does not exist");
        s.set(pos, Blocks.AIR.defaultBlockState());

        for (HornDefinition horn : HornRegistry.all()) {
            HornBlockEntity old = s.horn(horn, pos);
            CompoundTag note = new CompoundTag();
            note.putInt("Note", 0);
            old.load(note);
            HornTuning lowest = old.tuning();
            that(lowest.note() < HornTuning.OCTAVE && lowest.note() >= HornTuning.OCTAVE - 5, horn.id() + " from an old world: " + lowest);
            CompoundTag out = old.saveWithoutMetadata();
            equal(lowest.encode(), out.getInt("Tuning"), horn.id() + " saved again");
            that(!out.contains("Note"), horn.id() + " keeps the old note");
            s.set(pos, Blocks.AIR.defaultBlockState());
        }
        s.end();
    }

    private static void settings(Scene s) {
        TestPlayer player = s.player(8, 1, 5);
        BlockPos pos = s.at(8, 1, 8);
        HornBlockEntity horn = s.horn(HornDefinitions.KLAXON_HORN, pos);
        HornTuning wanted = new HornTuning(Mood.DARK, 20, BlastStyle.EXPRESSIVE);
        s.after(1, () -> {
            for (HornSetting.Part part : HornSetting.Part.values()) {
                var value = part.of(wanted);
                player.send(setting(pos, part, value.row(), value.value()));
            }
            equal(wanted, horn.tuning(), "tuning from the screen");
            player.send(setting(pos, HornSetting.Part.NOTE, 0, 9999));
            that(horn.tuning().note() <= HornTuning.MAX_NOTE, "accepts any note: " + horn.tuning());
            HornTuning kept = horn.tuning();
            player.moveTo(Vec3.atCenterOf(pos.offset(200, 0, 0)));
            player.send(setting(pos, HornSetting.Part.NOTE, 0, 3));
            equal(kept, horn.tuning(), "tuned from 200 blocks away");
        }).end();
    }

    private static ValueSettingsPacket setting(BlockPos pos, HornSetting.Part part, int row, int value) {
        return new ValueSettingsPacket(pos, row, value, null, null, Direction.UP, false, part.netId());
    }

    private static void wrench(Scene s) {
        TestPlayer player = s.player(8, 1, 5);
        BlockPos pos = s.at(8, 1, 8);
        HornBlockEntity horn = s.horn(HornDefinitions.DIESEL_TRAIN_HORN, pos);
        player.hold(InteractionHand.MAIN_HAND, AllItems.WRENCH.asStack());
        that(player.use(pos, Direction.UP).consumesAction(), "the Wrench does nothing");
        equal(HornTuning.DEFAULT, horn.tuning(), "tuning after the Wrench");
        s.phase(HornPhase.IDLE, HornSource.block(pos), "after the Wrench");

        HornTuning tuning = new HornTuning(Mood.DARK, 20, BlastStyle.EXPRESSIVE);
        horn.setTuning(tuning);
        CompoundTag copied = new CompoundTag();
        for (BlockEntityBehaviour behaviour : horn.getAllBehaviours()) {
            HornSetting setting = (HornSetting) behaviour;
            CompoundTag tag = new CompoundTag();
            that(setting.writeToClipboard(tag, Direction.UP), "nothing to copy from " + setting.getClipboardKey());
            copied.put(setting.getClipboardKey(), tag);
        }
        equal(2, copied.size(), "settings in the Clipboard");
        int x = 2;
        for (HornDefinition def : List.of(HornDefinitions.KLAXON_HORN, HornDefinitions.BIKE_BELL)) {
            HornBlockEntity to = s.horn(def, s.at(x++, 1, 12));
            for (BlockEntityBehaviour behaviour : to.getAllBehaviours()) {
                HornSetting setting = (HornSetting) behaviour;
                that(setting.readFromClipboard(copied.getCompound(setting.getClipboardKey()), player.entity, Direction.UP, false), "nothing pasted");
            }
            equal(def.audioMode() == AudioMode.ONESHOT ? tuning.with(BlastStyle.NORMAL) : tuning, to.tuning(), def.id() + " after pasting");
        }

        player.entity.setShiftKeyDown(true);
        player.use(pos, Direction.UP);
        that(s.level.getBlockState(pos).isAir(), "sneaking with the Wrench does not pick the horn up");
        that(player.entity.getInventory().countItem(BuiltInRegistries.ITEM.get(HornDefinitions.DIESEL_TRAIN_HORN.id())) == 1, "the horn was lost");
        s.end();
    }

    private static void styles(Scene s) {
        HornDefinition def = HornDefinitions.BRASS_BUGLE;
        int x = 1, last = 0;
        BlastStyle[] styles = BlastStyle.values();
        HornSource[] sources = new HornSource[styles.length];
        for (BlastStyle style : styles) {
            BlockPos pos = s.at(x, 1, 8);
            x += 3;
            s.horn(def, pos).setTuning(HornTuning.DEFAULT.with(style));
            sources[style.ordinal()] = HornSource.block(pos);
            last = Math.max(last, style.tapTicks(def));
        }
        s.after(1, () -> {
            for (HornSource source : sources) {
                HornsApi.start(s.level, source, Vec3.atCenterOf(source.pos()), def.id(), s.hornAt(source.pos()).noteIndex(), HornTrigger.CLICK);
            }
        });
        for (int tick = 1; tick <= last; tick++) {
            int now = tick;
            s.after(1, () -> {
                for (BlastStyle style : styles) {
                    HornPhase phase = s.phase(sources[style.ordinal()]);
                    boolean blowing = phase == HornPhase.ATTACK || phase == HornPhase.SUSTAIN;
                    equal(now < style.tapTicks(def), blowing, style + " blowing at tick " + now);
                }
            });
        }
        s.end();
    }
}
