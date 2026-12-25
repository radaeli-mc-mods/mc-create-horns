package com.radaeli.create_horns.showcase.tuning;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.client.sound.HornRolloff;
import com.radaeli.create_horns.client.sound.HornSoundInstance;
import com.radaeli.create_horns.config.HornsClientConfig;
import com.radaeli.create_horns.registry.HornDefinitions;
import com.radaeli.create_horns.registry.ModSounds;
import com.radaeli.create_horns.showcase.CreateHornsShowcaseMod;

/** Client only. Plays the start, loop and end clips of the bell's horn, once per voice of the chord. */
@EventBusSubscriber(modid = CreateHornsShowcaseMod.MOD_ID, value = Dist.CLIENT)
final class TuningBellSounds {
    private static final int CROSSFADE_TICKS = 3;
    private static final List<Blast> BLASTS = new ArrayList<>();
    private static @Nullable Blast preview;

    private TuningBellSounds() {}

    static void ring(TuningBellBlockEntity bell, BellTuning tuning, BlastLength length) {
        BLASTS.stream().filter(b -> b != preview && b.pos.equals(bell.getBlockPos())).forEach(Blast::release);
        start(new Blast(bell, tuning, length, false));
    }

    /** Replaces the previous preview, so dragging across the board does not pile notes up. */
    static void preview(TuningBellBlockEntity bell, BellTuning tuning, BlastLength length) {
        if (preview != null) preview.cut();
        preview = start(new Blast(bell, tuning, length, false));
    }

    /** Called every tick while a signal holds the bell. New settings start a new blast. */
    static void hold(TuningBellBlockEntity bell) {
        for (Blast blast : BLASTS) {
            if (blast.bell == bell && !blast.released && blast.matches(bell)) return;
        }
        BLASTS.stream().filter(b -> b != preview && b.pos.equals(bell.getBlockPos())).forEach(Blast::release);
        start(new Blast(bell, bell.tuning(), bell.length(), true));
    }

    private static Blast start(Blast blast) {
        BLASTS.add(blast);
        blast.begin();
        return blast;
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.isPaused()) return;
        BLASTS.removeIf(blast -> {
            if (blast.level != mc.level) blast.cut();
            else blast.tick();
            return blast.finished();
        });
        if (preview != null && preview.finished()) preview = null;
    }

    private static SoundEvent synthesizedClip(HornDefinition horn, int note, String part) {
        return ModSounds.get(horn, note, part);
    }

    /** Written by {@code tools/audio/build_sounds.py}; the mod itself has no recordings. */
    private static SoundEvent recordedClip(HornDefinition horn, String part) {
        return SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(CreateHornsShowcaseMod.MOD_ID,
                "recorded." + horn.name() + "." + part));
    }

    /** One chord sounding. Its voices share pressure and volume, but each clip lasts as long as its own pitch makes it. */
    private static final class Blast implements HornSoundInstance.GainSource {
        private final @Nullable ClientLevel level = Minecraft.getInstance().level;
        private final BlockPos pos;
        private final HornDefinition horn;
        private final boolean synthesized;
        private final BellTuning tuning;
        private final BlastLength length;
        /** Source of the pressure while a signal holds the horn; null for a click. */
        private final @Nullable TuningBellBlockEntity bell;
        private final float[] pitches;
        private final List<Voice> voices = new ArrayList<>();
        private float pressure;
        private float gain;
        private float bend;
        private int age;
        private boolean released;
        private int releasedTicks;

        Blast(TuningBellBlockEntity source, BellTuning tuning, BlastLength length, boolean held) {
            this.pos = source.getBlockPos().immutable();
            this.horn = source.horn();
            this.synthesized = source.synthesized();
            this.tuning = tuning;
            this.length = length;
            this.bell = held ? source : null;
            this.pitches = playbackPitches();
            this.pressure = targetPressure();
            update();
        }

        void begin() {
            int[] notes = tuning.notes();
            for (int i = 0; i < notes.length; i++) voices.add(new Voice(this, notes[i], pitches[i]));
        }

        /** A recording changes note by speed. A synthesized clip already is the note. */
        private float[] playbackPitches() {
            if (!synthesized) return tuning.pitches(horn == HornDefinitions.BRASS_BUGLE ? BellTuning.TUNING_FIX : 1);
            float[] pitches = new float[tuning.notes().length];
            Arrays.fill(pitches, 1);
            return pitches;
        }

        boolean matches(TuningBellBlockEntity bell) {
            return tuning.equals(bell.tuning()) && length == bell.length() && horn == bell.horn();
        }

        void tick() {
            age++;
            if (released) {
                releasedTicks++;
            } else if (bell != null ? bell.isRemoved() || !bell.held() : age >= length.clickTicks()) {
                release();
            } else {
                pressure += (targetPressure() - pressure) * 0.35f; // redstone has only 15 steps: glide between them
            }
            update();
            if (!released) voices.forEach(v -> v.tick(bend));
        }

        private float targetPressure() {
            return bell != null ? bell.power() / 15f : length.clickPressure(age);
        }

        private void update() {
            bend = BellTuning.fit(pitches, length.bend(pressure));
            Vec3 ear = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
            float master = (float) HornsClientConfig.get(HornsClientConfig.MASTER_VOLUME, 1.0);
            float cap = (float) HornsClientConfig.get(HornsClientConfig.GAIN_HARD_CAP, 0.85);
            float full = Math.min(cap, HornRolloff.gain(position().distanceTo(ear), horn.maxDistance()) * horn.volume() * master);
            // The player tuning a sounding bell hears only the preview
            boolean muted = bell != null && preview != null && preview.pos.equals(pos);
            gain = muted ? 0 : full * length.gain(pressure) / Mth.sqrt(pitches.length);
        }

        void release() {
            if (released) return;
            released = true;
            voices.forEach(Voice::release);
        }

        /** Stops without the ending clip. */
        void cut() {
            released = true;
            releasedTicks = 1000; // nothing left to wait for
            voices.forEach(v -> v.clip.fadeOut(CROSSFADE_TICKS));
        }

        boolean finished() {
            return released && releasedTicks > horn.endTicks() * 2 + CROSSFADE_TICKS;
        }

        @Override
        public float gain() {
            return gain;
        }

        @Override
        public Vec3 position() {
            return pos.getCenter();
        }

        @Override
        public float pitchFactor() {
            return bend;
        }
    }

    private static final class Voice {
        private final Blast blast;
        private final int note;
        private final float pitch;
        private HornSoundInstance clip;
        private boolean looping;
        /** How much of the start clip has played, in ticks at its recorded speed. */
        private float played;

        Voice(Blast blast, int note, float pitch) {
            this.blast = blast;
            this.note = note;
            this.pitch = pitch;
            clip = play("start", false, 0);
        }

        void tick(float bend) {
            if (looping) return;
            played += pitch * bend;
            if (played < blast.horn.startTicks() - CROSSFADE_TICKS * pitch) return;
            looping = true;
            clip.fadeOut(CROSSFADE_TICKS);
            clip = play("loop", true, CROSSFADE_TICKS);
        }

        void release() {
            clip.fadeOut(CROSSFADE_TICKS);
            clip = play("end", false, CROSSFADE_TICKS);
        }

        private HornSoundInstance play(String part, boolean looping, int fadeInTicks) {
            SoundEvent event = blast.synthesized ? synthesizedClip(blast.horn, note, part) : recordedClip(blast.horn, part);
            HornSoundInstance instance = new HornSoundInstance(event, SoundSource.BLOCKS, blast, pitch, looping, fadeInTicks);
            Minecraft.getInstance().getSoundManager().play(instance);
            return instance;
        }
    }
}
