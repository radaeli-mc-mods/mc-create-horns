package com.radaeli.create_horns.client;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;

import com.radaeli.create_horns.api.HornClientState;
import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornPhase;
import com.radaeli.create_horns.api.HornSource;
import com.radaeli.create_horns.api.PositionResolver;
import com.radaeli.create_horns.api.PositionResolvers;
import com.radaeli.create_horns.client.render.HornParticles;
import com.radaeli.create_horns.client.sound.ClipPreload;
import com.radaeli.create_horns.client.sound.HornRolloff;
import com.radaeli.create_horns.client.sound.HornSoundInstance;
import com.radaeli.create_horns.client.sound.doppler.DopplerTracker;
import com.radaeli.create_horns.client.sound.doppler.ListenerMotion;
import com.radaeli.create_horns.client.sound.doppler.MotionSampler;
import com.radaeli.create_horns.config.HornsClientConfig;
import com.radaeli.create_horns.network.HornStartPayload;
import com.radaeli.create_horns.registry.ModSounds;
import com.radaeli.create_horns.tuning.HornTuning;

/**
 * Client half of one sounding horn: chains {@code start -> loop -> end} (or plays the one-shot), computes the
 * per-tick gain, and writes the {@link HornClientState} the animation reads.
 */
final class HornVoice implements HornSoundInstance.GainSource {
    private static final int CROSSFADE_TICKS = 3;
    private static final float DEFAULT_GAIN_CAP = 0.85f;
    /** Blocks around an overpowering horn where it plays at full volume. */
    private static final float OVERPOWERING_BLOCKS = 8f;
    /** A longer step in one tick is a teleport, not movement. */
    private static final double MAX_STEP = 5;
    /** Extra ticks over the definition's clip length before a clip is considered finished anyway. */
    private static final int CLIP_GRACE_TICKS = 10;
    /** Ticks a server position update may be extrapolated before the source is assumed to have stopped. */
    private static final int MAX_EXTRAPOLATION_TICKS = 10;
    /** A start/end/one-shot clip may begin this late; the engine cannot seek, so later it would lag its phase. */
    private static final int LATE_CLIP_TICKS = 2;

    final HornSource source;
    final HornDefinition definition;
    private final int note;
    private final float pitch;
    private final float maxDistance;
    private final float volume;
    private final SoundSource category;

    private HornPhase phase;
    private long phaseStart;
    /** Clip time played in this phase, in ticks at the note's own pitch: a Doppler-raised clip ends sooner. */
    private double playedTicks;
    private long lastTick;
    private boolean pendingRelease;
    private boolean finished;
    private int stopFadeTicks = -1;

    private @Nullable Clip main;
    private final List<Clip> fading = new ArrayList<>();
    /** Clip that the one being started has to line up with. */
    private @Nullable Clip follows;

    /** Where the source is this tick, and was one tick ago. */
    private Vec3 pos;
    private Vec3 lastPos;
    /** Where the last frame drawn shows the source, next to the camera of that same frame; {@code null} before the first. */
    private @Nullable Vec3 framePos;
    /** The {@link #framePos} that goes with the listener's present place, which is where the sound plays from. */
    private @Nullable Vec3 heardPos;
    /** Per-tick velocity from the last server position update (moving sources), for extrapolation. */
    private @Nullable Vec3 serverVelocity;
    private int extrapolatedTicks;
    private boolean resolvedLocally;
    private final ListenerMotion listener;
    private final MotionSampler motion = new MotionSampler();
    private final DopplerTracker doppler = new DopplerTracker();
    /** {@link #motion} was last fed from local positions, not from the server's updates. */
    private boolean locallySampled;
    private double distance;
    private float gain;
    /** Holds one of the limited audible slots. Without it the voice only follows its phases, using no channel. */
    private boolean audible;
    /** The current phase's one-off clip has not been played yet, so a slot gained right away can still start it. */
    private boolean clipPending;
    private boolean muffled;
    /** Replaced by a newer voice for the same source: keeps fading but no longer drives the animation. */
    private boolean detached;
    private final HornClientState detachedState = new HornClientState();
    private @Nullable HornClientState state;
    private boolean wroteState;
    /** Phase seen by the last particle emission, to detect phase entries. */
    private HornPhase particlePhase = HornPhase.IDLE;

    /** Setting of a tunable horn; {@code null} for the others. */
    private final @Nullable HornTuning tuning;
    private final long started;
    /** Redstone strength holding a tunable horn, or the last one once it is let go; 0 if no signal ever did. */
    private int signal;
    /** Air pressure of an expressive blast, 0..1. */
    private float pressure = 1f;
    /** Ticks until this voice lets itself go, for previews no server knows about; -1 otherwise. */
    private int letGoTicks = -1;

    HornVoice(HornDefinition definition, HornStartPayload payload, ListenerMotion listener, long now) {
        this.listener = listener;
        this.source = payload.source();
        this.definition = definition;
        this.note = payload.note();
        this.pitch = payload.pitch();
        this.maxDistance = payload.maxDistance();
        this.volume = payload.volume();
        this.pos = payload.pos();
        this.lastPos = pos;
        this.category = HornSource.ENTITY.equals(source.kind()) ? SoundSource.PLAYERS : SoundSource.BLOCKS;

        HornPhase initial = payload.phase();
        int elapsed = payload.elapsed();
        if (initial == HornPhase.ATTACK && elapsed > scaledTicks(definition.startTicks()) / 2) {
            initial = HornPhase.SUSTAIN; // joined late: go straight to the loop
            elapsed = 0;
        }
        this.phase = initial;
        this.phaseStart = now - elapsed;
        this.playedTicks = elapsed;
        this.lastTick = now;
        this.tuning = definition.isTunable() ? HornTuning.decode(note) : null;
        this.signal = tuning == null ? 0 : HornTuning.signal(note);
        this.started = phaseStart;
        this.pressure = targetPressure(now);
    }

    void letGoAfter(int ticks) {
        letGoTicks = ticks;
    }

    void begin(ClientLevel level, Vec3 camera, boolean audible) {
        this.audible = audible;
        update(level, camera);
        if (phase == HornPhase.IDLE || phase == HornPhase.RELEASE) finished = true;
        else main = playPhase(0);
    }

    /** Plays the clip of the current phase from its beginning. */
    private @Nullable Clip playPhase(int fadeInTicks) {
        return switch (phase) {
            case ONESHOT -> play("oneshot", false, fadeInTicks);
            case ATTACK -> {
                Clip clip = play("start", false, fadeInTicks);
                preload("loop", "end");
                yield clip;
            }
            case SUSTAIN -> {
                Clip clip = play("loop", true, fadeInTicks);
                preload("end");
                yield clip;
            }
            case RELEASE -> play("end", false, fadeInTicks);
            default -> null;
        };
    }

    boolean audible() {
        return audible;
    }

    /** Grants or takes the audible slot, starting or fading out the clip as needed. */
    void setAudible(boolean audible, long now) {
        if (this.audible == audible) return;
        this.audible = audible;
        if (!audible) {
            fadeOutMain();
            main = null;
            return;
        }
        motion.reset();
        doppler.reset();
        if (!finished && stopFadeTicks < 0) {
            if (phase == HornPhase.SUSTAIN) main = playPhase(CROSSFADE_TICKS);
            else if (clipPending && now - phaseStart <= LATE_CLIP_TICKS) main = playPhase(0);
        }
    }

    private boolean fadeOutMain() {
        if (main == null || !main.isActive()) return false;
        main.fadeOut(CROSSFADE_TICKS, definition.pulse() > 0);
        fading.add(main);
        return true;
    }

    // --- server events ---

    void onServerPhase(HornPhase serverPhase, long now) {
        if (serverPhase != HornPhase.RELEASE) return;
        if (phase == HornPhase.ATTACK && tuning == null) {
            pendingRelease = true;
        } else if (phase == HornPhase.ATTACK || phase == HornPhase.SUSTAIN) {
            enterRelease(now);
        }
    }

    void stop() {
        if (stopFadeTicks < 0) {
            stopFadeTicks = CROSSFADE_TICKS;
            if (main != null) main.fadeOut(CROSSFADE_TICKS);
            fading.forEach(s -> s.fadeOut(CROSSFADE_TICKS));
        }
    }

    void detach() {
        detached = true;
    }

    void stopImmediately() {
        if (main != null) main.stop();
        fading.forEach(Clip::stop);
        finished = true;
        if (!detached) writeIdle();
    }

    // --- tick ---

    void tick(ClientLevel level, Vec3 camera, long now) {
        update(level, camera);
        if (phase == HornPhase.ATTACK || phase == HornPhase.SUSTAIN) {
            followPressure(level, now);
            if (letGoTicks >= 0 && now - started >= letGoTicks) onServerPhase(HornPhase.RELEASE, now);
        }
        int elapsed = (int) Math.max(0, now - phaseStart);
        playedTicks += (now - lastTick) * (audible ? pitchFactor() : 1.0);
        lastTick = now;

        if (stopFadeTicks >= 0) {
            if (stopFadeTicks-- == 0) {
                finished = true;
                phase = HornPhase.IDLE;
            }
        } else {
            switch (phase) {
                case ONESHOT -> {
                    if (clipEnded(main, elapsed, scaledTicks(definition.oneshotTicks()))) finish(now);
                }
                case ATTACK -> {
                    int startTicks = scaledTicks(definition.startTicks());
                    int handoffTick = Math.max(1, startTicks - CROSSFADE_TICKS);
                    if ((main == null && playedTicks >= startTicks)
                            || (main != null && (playedTicks >= handoffTick || (elapsed >= 1 && !main.isActive())))) {
                        if (pendingRelease) {
                            enterRelease(now);
                        } else {
                            enterSustain(now);
                        }
                    }
                }
                case SUSTAIN -> {
                    // A loop that failed to start (missing clip) is retried once a second.
                    if (audible && (main == null || (!main.isActive() && elapsed % 20 == 19))) main = playPhase(0);
                }
                case RELEASE -> {
                    if (clipEnded(main, elapsed, scaledTicks(definition.endTicks()))) finish(now);
                }
                default -> finished = true;
            }
        }
        fading.removeIf(s -> !s.isActive());
        if (!detached) writeState(level, now);
        if (audible && stopFadeTicks < 0) {
            boolean entered = phase != particlePhase;
            particlePhase = phase;
            HornParticles.emit(level, definition, source, pos, phase, (int) Math.max(0, now - phaseStart), entered,
                    envelope(now), distance);
        }
    }

    private void startPhase(HornPhase next, long now) {
        phase = next;
        phaseStart = now;
        playedTicks = 0;
    }

    private void enterSustain(long now) {
        crossfadeTo(HornPhase.SUSTAIN, now);
    }

    private void enterRelease(long now) {
        crossfadeTo(HornPhase.RELEASE, now);
        pendingRelease = false;
    }

    /**
     * Independent OpenAL channels are never in phase across tick/executor jitter, so the fade is equal-power, which
     * avoids destructive dips (even on low-fundamental horns with strong H2/H3). Horns with a pulse are lined up by
     * {@link com.radaeli.create_horns.client.sound.PulseLock}, and two equal sounds need an equal-gain fade.
     */
    private void crossfadeTo(HornPhase next, long now) {
        Clip previous = main;
        boolean crossfade = fadeOutMain();
        startPhase(next, now);
        follows = crossfade && definition.pulse() > 0 ? previous : null;
        main = playPhase(crossfade ? CROSSFADE_TICKS : 0);
        follows = null;
    }

    private int scaledTicks(int baseTicks) {
        return Math.round(baseTicks / Math.max(0.5f, pitch));
    }

    private void finish(long now) {
        startPhase(HornPhase.IDLE, now);
        finished = true;
    }

    private boolean clipEnded(@Nullable Clip clip, int elapsed, int expectedTicks) {
        if (clip == null) return playedTicks >= expectedTicks;
        return (elapsed >= 1 && !clip.isActive()) || playedTicks >= expectedTicks + CLIP_GRACE_TICKS;
    }

    /** One clip of the horn; a chord plays it once per note. */
    private record Clip(List<HornSoundInstance> voices) {
        boolean isActive() {
            var sounds = Minecraft.getInstance().getSoundManager();
            return voices.stream().anyMatch(sounds::isActive);
        }

        void fadeOut(int ticks) {
            fadeOut(ticks, false);
        }

        void fadeOut(int ticks, boolean linear) {
            voices.forEach(v -> v.fadeOut(ticks, linear));
        }

        void stop() {
            voices.forEach(Minecraft.getInstance().getSoundManager()::stop);
        }
    }

    private @Nullable Clip play(String part, boolean looping, int fadeInTicks) {
        clipPending = !audible;
        if (!audible) return null;
        List<HornSoundInstance> voices = new ArrayList<>();
        for (SoundEvent event : events(part)) {
            HornSoundInstance instance = new HornSoundInstance(event, category, this, pitch, looping, fadeInTicks, follows != null);
            if (follows != null) instance.follow(follows.voices().get(voices.size()), pulse(voices.size()));
            Minecraft.getInstance().getSoundManager().play(instance);
            voices.add(instance);
        }
        return voices.isEmpty() ? null : new Clip(voices);
    }

    /** Beats per second of one voice of the clip; every note of a tunable horn has its own. */
    private double pulse(int voice) {
        return tuning == null ? definition.pulse() : definition.pulse() * HornTuning.pitch(tuning.notes()[voice]);
    }

    /** Clips that are first read from disk when they are due come in late, which leaves a hole after the one before. */
    private void preload(String... parts) {
        if (!audible) return;
        for (String part : parts) {
            for (SoundEvent event : events(part)) ClipPreload.load(Minecraft.getInstance().getSoundManager(), event);
        }
    }

    private List<SoundEvent> events(String part) {
        if (definition.silent()) return List.of();
        String actualPart = muffled && definition.hasMuffledVariant() ? part + "_muffled" : part;
        if (tuning != null) {
            return Arrays.stream(tuning.notes()).mapToObj(n -> ModSounds.get(definition, n, actualPart)).toList();
        }
        SoundEvent event = ModSounds.get(definition, actualPart);
        if (event == null) event = ModSounds.get(definition, part);
        return event == null ? List.of() : List.of(event);
    }

    // --- pressure of tunable horns ---

    /** The signal in an encoded tuning, if it is the one sounding. Used while the horn's block is not at hand. */
    boolean takeSignal(HornDefinition definition, int encoded) {
        if (tuning == null || finished || stopFadeTicks >= 0 || definition != this.definition || !tuning.equals(HornTuning.decode(encoded))) return false;
        signal = HornTuning.signal(encoded);
        return true;
    }

    private void followPressure(ClientLevel level, long now) {
        if (tuning == null) return;
        PositionResolver resolver = PositionResolvers.get(source.kind());
        HornClientState block = resolver == null || letGoTicks >= 0 ? null : resolver.clientState(level, source);
        if (block != null && block.signal() > 0) signal = block.signal();
        pressure += (targetPressure(now) - pressure) * 0.35f; // redstone has only 15 steps: glide between them
    }

    private float targetPressure(long now) {
        if (tuning == null) return 1;
        return signal > 0 ? signal / 15f
                : tuning.style().freePressure((int) (now - started));
    }

    // --- gain / position ---

    /** Server position update for a moving source; only used while the client cannot resolve it itself. */
    void onServerPosition(Vec3 serverPos, Vec3 velocity) {
        serverVelocity = velocity;
        extrapolatedTicks = 0;
        if (!resolvedLocally) pos = serverPos;
    }

    /**
     * Notes where a frame shows the source. Placed once per tick instead, a horn riding along with the camera jumps back
     * and forth beside it 20 times a second, which is heard as a stutter.
     */
    void frame(ClientLevel level, float partialTick) {
        Vec3 shown = null;
        if (resolvedLocally) {
            PositionResolver resolver = PositionResolvers.get(source.kind());
            if (resolver != null) shown = resolver.renderPosition(level, source, partialTick);
        }
        if (shown == null) {
            // a teleport is not something to glide over
            shown = lastPos.equals(pos) || lastPos.distanceToSqr(pos) > MAX_STEP * MAX_STEP ? pos
                    : lastPos.add(pos.subtract(lastPos).scale(partialTick));
        }
        framePos = shown;
    }

    /** The listener has just been put where the last frame had the camera. */
    void hear() {
        heardPos = framePos;
    }

    private void update(ClientLevel level, Vec3 camera) {
        Vec3 before = pos;
        boolean wasLocal = resolvedLocally;
        Vec3 resolved = PositionResolvers.resolve(level, source);
        resolvedLocally = resolved != null;
        if (resolved != null) {
            pos = resolved;
        } else if (serverVelocity != null) {
            // extrapolate between the server's position updates
            if (extrapolatedTicks++ < MAX_EXTRAPOLATION_TICKS) pos = pos.add(serverVelocity);
            else serverVelocity = null;
        }
        lastPos = before;
        if (resolved != null && !wasLocal) {
            PositionResolver resolver = PositionResolvers.get(source.kind());
            Vec3 previous = resolver == null ? null : resolver.previousPosition(level, source);
            lastPos = previous == null ? pos : previous;
        }
        if (audible) updateDoppler(level);
        // the camera is where the last frame left it, so measure to the source of that same frame
        distance = (framePos != null ? framePos : pos).distanceTo(camera);
        muffled = isSubmergedToDryListener(level);
        float master = (float) HornsClientConfig.get(HornsClientConfig.MASTER_VOLUME, 1.0);
        float cap = (float) HornsClientConfig.get(HornsClientConfig.GAIN_HARD_CAP, DEFAULT_GAIN_CAP);
        float fullDistance = 1f;
        if (definition.isOverpowering()) {
            cap = Math.min(1f, cap / DEFAULT_GAIN_CAP); // full volume by default, lower when the player lowers the cap
            fullDistance = OVERPOWERING_BLOCKS;
        }
        float muffleScale = muffled && !definition.hasMuffledVariant() ? 0.45f : 1.0f;
        gain = Math.min(cap, HornRolloff.gain(distance, maxDistance, fullDistance) * volume * master * muffleScale);
    }

    private void updateDoppler(ClientLevel level) {
        if (listener.paused()) return;
        Entity ear = listener.entity();
        if (ear == null) {
            motion.reset();
            doppler.relax();
            return;
        }
        PositionResolver resolver = PositionResolvers.get(source.kind());
        // Riding along with the source there is no Doppler effect, so nothing to measure or work out.
        if (resolver != null && resolver.sharesVehicle(level, source, ear)) {
            motion.reset();
            doppler.relax();
            return;
        }
        double rate = listener.ticksPerSecond();
        if (resolvedLocally) {
            if (!locallySampled) motion.reset(); // the server's position may differ: not a movement
            if (!motion.hasPosition()) {
                Vec3 previous = resolver.previousPosition(level, source);
                if (previous != null) motion.seed(previous.x, previous.y, previous.z);
            }
            motion.sample(pos.x, pos.y, pos.z, rate);
        } else if (serverVelocity != null) {
            motion.set(pos.x, pos.y, pos.z, serverVelocity.x * rate, serverVelocity.y * rate, serverVelocity.z * rate);
        } else {
            motion.set(pos.x, pos.y, pos.z, 0, 0, 0);
        }
        locallySampled = resolvedLocally;
        doppler.update(motion, listener.motion(), listener.strength());
    }

    /** PRD §4.9: muffled only when the horn is waterlogged and the listener camera is outside water. */
    private boolean isSubmergedToDryListener(ClientLevel level) {
        PositionResolver resolver = PositionResolvers.get(source.kind());
        if (resolver == null || !resolver.isSubmerged(level, source)) return false;
        FogType cameraFluid = Minecraft.getInstance().gameRenderer.getMainCamera().getFluidInCamera();
        return cameraFluid != FogType.WATER;
    }

    @Override
    public float gain() {
        return tuning == null ? gain : gain * tuning.style().gain(pressure) / Mth.sqrt(tuning.notes().length);
    }

    @Override
    public Vec3 position() {
        return heardPos != null ? heardPos : pos;
    }

    @Override
    public float pitchFactor() {
        return tuning == null ? doppler.factor() : doppler.factor() * tuning.style().bend(pressure);
    }

    double distance() {
        return distance;
    }

    boolean isFinished() {
        return finished && fading.isEmpty();
    }

    // --- animation state ---

    HornClientState state() {
        return state != null ? state : detachedState;
    }

    private void writeState(ClientLevel level, long now) {
        PositionResolver resolver = PositionResolvers.get(source.kind());
        HornClientState resolved = resolver == null ? null : resolver.clientState(level, source);
        state = resolved != null ? resolved : detachedState;
        if (!wroteState) {
            // a re-trigger in the same phase (e.g. ringing the bell again) must still restart the phase clock
            wroteState = true;
            if (state.phase() == phase) state.setPhase(HornPhase.IDLE, phaseStart);
        }
        state.setPhase(finished ? HornPhase.IDLE : phase, phaseStart);
        state.tickEnvelope(envelope(now));
        state.setNote(note, pitch);
        state.setBlow((float) playedTicks * pitch / 20f, tuning == null ? 1f : tuning.style().power(pressure));
        state.setAudibleGain(audible ? gain : 0f);
    }

    private void writeIdle() {
        HornClientState s = state();
        s.setPhase(HornPhase.IDLE, 0);
        s.tickEnvelope(0);
    }

    /** Attack/sustain/release envelope 0..1 (eased), the value the animation is driven by. */
    float envelope(long now) {
        if (finished) return 0f;
        float t = Math.max(0, now - phaseStart);
        float env = switch (phase) {
            case ATTACK -> easeOut(t / Math.max(1, scaledTicks(definition.startTicks())));
            case SUSTAIN -> 1f;
            case RELEASE -> 1f - easeIn(t / Math.max(1, scaledTicks(definition.endTicks())));
            case ONESHOT -> {
                int oneshot = scaledTicks(definition.oneshotTicks());
                yield t < 2 ? t / 2f : 1f - easeIn((t - 2) / Math.max(1, oneshot - 2));
            }
            default -> 0f;
        };
        if (stopFadeTicks >= 0) env *= stopFadeTicks / (float) CROSSFADE_TICKS;
        return Mth.clamp(env, 0f, 1f);
    }

    private static float easeOut(float t) {
        t = Mth.clamp(t, 0f, 1f);
        return 1f - (1f - t) * (1f - t);
    }

    private static float easeIn(float t) {
        t = Mth.clamp(t, 0f, 1f);
        return t * t;
    }
}
