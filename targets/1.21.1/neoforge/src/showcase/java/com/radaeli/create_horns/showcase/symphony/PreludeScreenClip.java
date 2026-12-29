package com.radaeli.create_horns.showcase.symphony;

import java.util.function.Supplier;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;

import com.radaeli.create_horns.client.tuning.TuningScreen;
import com.radaeli.create_horns.content.HornBlockEntity;
import com.radaeli.create_horns.showcase.CreateHornsShowcaseMod;
import com.radaeli.create_horns.showcase.clip.Clip;
import com.radaeli.create_horns.showcase.clip.ClipDirector;
import com.radaeli.create_horns.showcase.clip.ClipStage;
import com.radaeli.create_horns.showcase.clip.Take;
import com.radaeli.create_horns.showcase.clip.TuningScreenMouse;
import com.radaeli.create_horns.tuning.HornTuning;

/**
 * The tuning screen of the horn that the conductor tunes in the {@link Prelude}, to lay over that shot: the same horn, the
 * same notes, and every choice on the same tick of the clip. The panel lets some of the world through, so it plays twice,
 * over black and over white: the difference of the two is how much. It is not in {@code Clips.ALL}, so its stage is the one
 * before the first of them.
 */
@EventBusSubscriber(modid = CreateHornsShowcaseMod.MOD_ID, value = Dist.CLIENT)
public final class PreludeScreenClip {
    /** Before the shot of the tuning starts. */
    private static final int OPEN = 20;
    /** The mouse gets to the button when the Wrench goes down. */
    public static final int DONE = 190;
    /** Ticks from the time over black to the one over white. */
    public static final int AGAIN = 200;
    private static final int TRAVEL = 9;
    /** As wide as three quarters of a picture of 2560 x 1440. */
    private static final int GUI_SCALE = 5;

    public static final Clip CLIP = new Clip("fifth_symphony_tuning", "The tuning screen of the horn out of tune", 11,
            (level, origin) -> ClipStage.horn(level, horn().definition(), origin.above(3), Direction.SOUTH).setTuning(choice(0)), PreludeScreenClip::direct);

    /** Behind the screen instead of the world. */
    private static int backdrop;

    private PreludeScreenClip() {}

    private static MovementScore.Horn horn() {
        MovementScore music = MovementClip.score();
        return music.horns().get(MovementHall.outOfTune(music, MovementHall.seats(MovementHall.PLACE.origin(), music.horns())));
    }

    /** What the horn plays on each of {@link Prelude#CHOICES}. */
    public static HornTuning choice(int index) {
        HornTuning right = horn().tuning();
        return new HornTuning(right.mood(), right.note() + MovementClip.steps(index), right.style());
    }

    private static void direct(Take take) {
        Vec3 horn = take.point(0.5, 3.48, 0.5);
        take.hud(Take.Hud.HAND).fov(66).guiScale(GUI_SCALE).orbit(0, horn, 2.95, -38, 18).lasts(2 * AGAIN);
        take.server(AGAIN, (level, player) -> {
            if (level.getBlockEntity(take.at(0, 3, 0)) instanceof HornBlockEntity be) be.setTuning(choice(0));
        });
        screen(take, 0, 0xFF000000);
        screen(take, AGAIN, 0xFFFFFFFF);
    }

    private static void screen(Take take, int start, int color) {
        take.cue(start + OPEN, mc -> {
            backdrop = color;
            if (mc.level.getBlockEntity(take.at(0, 3, 0)) instanceof HornBlockEntity be) TuningScreen.open(be);
        });
        // On the first note long before the picture needs it
        take.mouse(start + OPEN + 1, start + OPEN + TRAVEL, note(0));
        for (int i = 0; i < Prelude.CHOICES.size(); i++) click(take, start + Prelude.CHOICES.get(i), note(i));
        click(take, start + DONE, TuningScreenMouse::done);
    }

    private static Supplier<Take.Point> note(int index) {
        HornTuning choice = choice(index);
        return () -> TuningScreenMouse.note(choice.mood(), choice.note());
    }

    private static void click(Take take, int tick, Supplier<Take.Point> target) {
        take.mouse(tick - TRAVEL, tick - 1, target);
        take.cue(tick, mc -> TuningScreenMouse.click(target.get()));
    }

    @SubscribeEvent
    static void onScreen(ScreenEvent.Render.Pre event) {
        if (backdrop == 0 || !(event.getScreen() instanceof TuningScreen screen)) return;
        if (ClipDirector.rolling()) event.getGuiGraphics().fill(0, 0, screen.width, screen.height, backdrop);
        else backdrop = 0;
    }
}
