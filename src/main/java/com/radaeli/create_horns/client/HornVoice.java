package com.radaeli.create_horns.client;

import java.util.ArrayList;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;

import com.radaeli.create_horns.api.HornClientState;
import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornPhase;
import com.radaeli.create_horns.api.HornSource;
import com.radaeli.create_horns.api.PositionResolver;
import com.radaeli.create_horns.api.PositionResolvers;
import com.radaeli.create_horns.client.render.HornParticles;
import com.radaeli.create_horns.client.sound.HornRolloff;
import com.radaeli.create_horns.client.sound.HornSoundInstance;
import com.radaeli.create_horns.config.HornsClientConfig;
import com.radaeli.create_horns.network.HornStartPayload;
import com.radaeli.create_horns.registry.ModSounds;

/**
 * Client half of one sounding horn: chains {@code start -> loop -> end} (or plays the one-shot), computes the
 * per-tick gain, and writes the {@link HornClientState} the animation reads.
 */
final class HornVoice implements HornSoundInstance.GainSource {
    private static final int CROSSFADE_TICKS = 3;
    /** Extra ticks over the definition's clip length before a clip is considered finished anyway. */
    private static final int CLIP_GRACE_TICKS = 10;

    final HornSource source;
    final HornDefinition definition;
    private final int note;
    private final float pitch;
    private final float maxDistance;
    private final float volume;
    private final SoundSource category;

    private HornPhase phase;
    private long phaseStart;
    private boolean pendingRelease;
    private boolean finished;
    private int stopFadeTicks = -1;

    private @Nullable HornSoundInstance main;
    private final List<HornSoundInstance> fading = new ArrayList<>();

    private Vec3 pos;
    /** Per-tick velocity from the last server position update (moving sources), for extrapolation. */
    private @Nullable Vec3 serverVelocity;
    private boolean resolvedLocally;
    private double distance;
    private float gain;
    private boolean culled;
    private boolean muffled;
    /** Replaced by a newer voice for the same source: keeps fading but no longer drives the animation. */
    private boolean detached;
    private final HornClientState detachedState = new HornClientState();
    private @Nullable HornClientState state;
    private boolean wroteState;
    /** Phase seen by the last particle emission, to detect phase entries. */
    private HornPhase particlePhase = HornPhase.IDLE;

    HornVoice(HornDefinition definition, HornStartPayload payload, long now) {
        this.source = payload.source();
        this.definition = definition;
        this.note = payload.note();
        this.pitch = payload.pitch();
        this.maxDistance = payload.maxDistance();
        this.volume = payload.volume();
        this.pos = payload.pos();
        this.category = HornSource.ENTITY.equals(source.kind()) ? SoundSource.PLAYERS : SoundSource.BLOCKS;

        HornPhase initial = payload.phase();
        int elapsed = payload.elapsed();
        if (initial == HornPhase.ATTACK && elapsed > scaledTicks(definition.startTicks()) / 2) {
            initial = HornPhase.SUSTAIN; // joined late: go straight to the loop
            elapsed = 0;
        }
        this.phase = initial;
        this.phaseStart = now - elapsed;
    }

    void begin(ClientLevel level, Vec3 camera) {
        update(level, camera);
        switch (phase) {
            case ONESHOT -> main = play("oneshot", false);
            case ATTACK -> main = play("start", false);
            case SUSTAIN -> main = play("loop", true);
            default -> finished = true;
        }
    }

    // --- server events ---

    void onServerPhase(HornPhase serverPhase, long now) {
        if (serverPhase != HornPhase.RELEASE) return;
        if (phase == HornPhase.ATTACK) {
            pendingRelease = true;
        } else if (phase == HornPhase.SUSTAIN) {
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
        if (main != null) Minecraft.getInstance().getSoundManager().stop(main);
        fading.forEach(s -> Minecraft.getInstance().getSoundManager().stop(s));
        finished = true;
        if (!detached) writeIdle();
    }

    // --- tick ---

    void tick(ClientLevel level, Vec3 camera, long now) {
        update(level, camera);
        int elapsed = (int) Math.max(0, now - phaseStart);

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
                    if ((main == null && elapsed >= startTicks)
                            || (main != null && (elapsed >= handoffTick || (elapsed >= 1 && !isActive(main))))) {
                        if (pendingRelease) {
                            enterRelease(now);
                        } else {
                            enterSustain(now);
                        }
                    }
                }
                case SUSTAIN -> {
                    // A loop that failed to start (missing clip) is retried once a second.
                    if (main == null || (!isActive(main) && elapsed % 20 == 19)) main = play("loop", true);
                }
                case RELEASE -> {
                    if (clipEnded(main, elapsed, scaledTicks(definition.endTicks()))) finish(now);
                }
                default -> finished = true;
            }
        }
        fading.removeIf(s -> !isActive(s));
        if (!detached) writeState(level, now);
        if (!culled && stopFadeTicks < 0) {
            boolean entered = phase != particlePhase;
            particlePhase = phase;
            HornParticles.emit(level, definition, source, pos, phase, (int) Math.max(0, now - phaseStart), entered,
                    envelope(now), distance);
        }
    }

    private void enterSustain(long now) {
        boolean crossfade = main != null && isActive(main);
        // Low-frequency pure-fundamental horns (85 Hz foghorn) stay phase-locked across the overlap -> linear gain avoids +2.7 dB swell;
        // bright multi-tone horns (470-1400 Hz) decorrelate under OpenAL jitter -> equal-power avoids a -2 dB handoff dip.
        boolean linear = "ship_foghorn".equals(definition.name());
        if (crossfade) {
            main.fadeOut(CROSSFADE_TICKS, linear);
            fading.add(main);
        }
        phase = HornPhase.SUSTAIN;
        phaseStart = now;
        main = play("loop", true, crossfade ? CROSSFADE_TICKS : 0, linear);
    }

    private void enterRelease(long now) {
        boolean crossfade = main != null && isActive(main);
        if (crossfade) {
            main.fadeOut(CROSSFADE_TICKS);
            fading.add(main);
        }
        phase = HornPhase.RELEASE;
        phaseStart = now;
        pendingRelease = false;
        main = play("end", false, crossfade ? CROSSFADE_TICKS : 0);
    }

    private int scaledTicks(int baseTicks) {
        return Math.round(baseTicks / Math.max(0.5f, pitch));
    }

    private void finish(long now) {
        phase = HornPhase.IDLE;
        phaseStart = now;
        finished = true;
    }

    private boolean clipEnded(@Nullable HornSoundInstance clip, int elapsed, int expectedTicks) {
        if (clip == null) return elapsed >= expectedTicks;
        return (elapsed >= 1 && !isActive(clip)) || elapsed >= expectedTicks + CLIP_GRACE_TICKS;
    }

    private static boolean isActive(HornSoundInstance clip) {
        return Minecraft.getInstance().getSoundManager().isActive(clip);
    }

    private @Nullable HornSoundInstance play(String part, boolean looping) {
        return play(part, looping, 0);
    }

    private @Nullable HornSoundInstance play(String part, boolean looping, int fadeInTicks) {
        return play(part, looping, fadeInTicks, false);
    }

    private @Nullable HornSoundInstance play(String part, boolean looping, int fadeInTicks, boolean linearFadeIn) {
        String actualPart = muffled && definition.hasMuffledVariant() ? part + "_muffled" : part;
        SoundEvent event = ModSounds.get(definition, actualPart);
        if (event == null) event = ModSounds.get(definition, part);
        if (event == null) return null;
        HornSoundInstance instance = new HornSoundInstance(event, category, this, pitch, looping, fadeInTicks, linearFadeIn);
        Minecraft.getInstance().getSoundManager().play(instance);
        return instance;
    }

    // --- gain / position ---

    /** Server position update for a moving source; only used while the client cannot resolve it itself. */
    void onServerPosition(Vec3 serverPos, Vec3 velocity) {
        serverVelocity = velocity;
        if (!resolvedLocally) pos = serverPos;
    }

    private void update(ClientLevel level, Vec3 camera) {
        Vec3 resolved = PositionResolvers.resolve(level, source);
        resolvedLocally = resolved != null;
        if (resolved != null) {
            pos = resolved;
        } else if (serverVelocity != null) {
            pos = pos.add(serverVelocity); // extrapolate between the server's position updates
        }
        distance = pos.distanceTo(camera);
        muffled = isSubmergedToDryListener(level);
        float master = (float) HornsClientConfig.get(HornsClientConfig.MASTER_VOLUME, 1.0);
        float cap = (float) HornsClientConfig.get(HornsClientConfig.GAIN_HARD_CAP, 0.85);
        float muffleScale = muffled && !definition.hasMuffledVariant() ? 0.45f : 1.0f;
        gain = culled ? 0f : Math.min(cap, HornRolloff.gain(distance, maxDistance) * volume * master * muffleScale);
    }

    /** PRD §4.9: muffled only when the horn is waterlogged and the listener camera is outside water. */
    private boolean isSubmergedToDryListener(ClientLevel level) {
        if (!HornSource.BLOCK.equals(source.kind()) || !level.isLoaded(source.pos())) return false;
        BlockState state = level.getBlockState(source.pos());
        boolean submerged = state.hasProperty(BlockStateProperties.WATERLOGGED)
                && state.getValue(BlockStateProperties.WATERLOGGED);
        if (!submerged) return false;
        FogType cameraFluid = Minecraft.getInstance().gameRenderer.getMainCamera().getFluidInCamera();
        return cameraFluid != FogType.WATER;
    }

    @Override
    public float gain() {
        return gain;
    }

    @Override
    public Vec3 position() {
        return pos;
    }

    double distance() {
        return distance;
    }

    void setCulled(boolean culled) {
        this.culled = culled;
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
        state.setAudibleGain(gain);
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
