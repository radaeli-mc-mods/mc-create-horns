package com.radaeli.create_horns.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import org.jetbrains.annotations.Nullable;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;

import com.radaeli.create_horns.api.AudioMode;
import com.radaeli.create_horns.api.HornClientState;
import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornPhase;
import com.radaeli.create_horns.api.HornRegistry;
import com.radaeli.create_horns.api.HornSource;
import com.radaeli.create_horns.api.HornTier;
import com.radaeli.create_horns.client.sound.doppler.ListenerMotion;
import com.radaeli.create_horns.config.HornsClientConfig;
import com.radaeli.create_horns.config.HornsServerConfig;
import com.radaeli.create_horns.content.HornBlockEntity;
import com.radaeli.create_horns.network.HornPhasePayload;
import com.radaeli.create_horns.network.HornPositionsPayload;
import com.radaeli.create_horns.network.HornStartPayload;
import com.radaeli.create_horns.network.HornStopPayload;
import com.radaeli.create_horns.registry.HornDefinitions;
import com.radaeli.create_horns.tuning.HornTuning;

/**
 * Client registry of sounding horns: receives the server payloads, ticks every {@link HornVoice}, gives an audio
 * channel to at most {@code maxInstances} of them (the farthest lose it first) and exposes animation state and
 * camera shake.
 */
public final class ClientHornManager {
    private static final Map<HornSource, HornVoice> VOICES = new HashMap<>();
    /** Voices replaced by a re-trigger, finishing their fade-out. */
    private static final List<HornVoice> TAILS = new ArrayList<>();
    /** Scratch list for {@link #assignSlots}, empty between uses. */
    private static final List<HornVoice> RANKED = new ArrayList<>();
    /** An audible voice counts as this much closer, so voices near the cut do not keep trading places. */
    private static final double SLOT_HYSTERESIS = 0.9;
    private static final Comparator<HornVoice> BY_SLOT_PRIORITY = Comparator.comparingDouble(
            v -> v.audible() ? v.distance() * SLOT_HYSTERESIS : v.distance());
    private static final ListenerMotion LISTENER = new ListenerMotion();
    private static @Nullable ClientLevel lastLevel;
    /** What the player hears while tuning a horn. It is one of the {@link #TAILS}, and mutes the horn itself. */
    private static @Nullable HornVoice preview;

    private ClientHornManager() {}

    // --- payloads ---

    public static void onStart(HornStartPayload payload) {
        ClientLevel level = Minecraft.getInstance().level;
        HornDefinition def = HornRegistry.get(payload.hornId());
        if (level == null || def == null) return;
        checkLevel(level);
        HornVoice sounding = VOICES.get(payload.source());
        if (payload.sync() && sounding != null && sounding.takeSignal(def, payload.note())) return;
        if (previewing(payload.source())) endPreview();
        HornVoice previous = VOICES.remove(payload.source());
        // Let the previous handheld clip finish even if two server beats arrive close together.
        if (previous != null && !(previous.definition == HornDefinitions.BULB_HORN
                && HornSource.ENTITY.equals(payload.source().kind()))) previous.stop();
        HornVoice voice = new HornVoice(def, payload, LISTENER, level.getGameTime());
        LISTENER.prepare(Minecraft.getInstance(), level);
        // With every slot taken the voice waits for the next tick, when the closest ones are picked.
        voice.begin(level, camera(), def.silent() || audibleCount() < maxInstances());
        VOICES.put(payload.source(), voice);
        if (previous != null) {
            previous.detach();
            TAILS.add(previous);
        }
    }

    /** Sounds a tuning for this player only. Replaces the last one, so dragging across the tuning screen does not pile notes up. */
    public static void preview(HornBlockEntity horn, HornTuning tuning) {
        ClientLevel level = Minecraft.getInstance().level;
        HornDefinition def = horn.definition();
        if (level == null || def == null) return;
        checkLevel(level);
        endPreview();
        HornPhase phase = def.audioMode() == AudioMode.ONESHOT ? HornPhase.ONESHOT : HornPhase.ATTACK;
        HornStartPayload payload = new HornStartPayload(horn.source(), def.id(), horn.getBlockPos().getCenter(), tuning.encode(), 1,
                phase, 0, HornsServerConfig.maxDistance(def), HornsServerConfig.volume(def), false);
        preview = new HornVoice(def, payload, LISTENER, level.getGameTime());
        preview.letGoAfter(tuning.style().tapTicks(def));
        preview.detach();
        LISTENER.prepare(Minecraft.getInstance(), level);
        HornVoice sounding = VOICES.get(horn.source());
        if (sounding != null) sounding.setAudible(false, level.getGameTime());
        preview.begin(level, camera(), true);
        TAILS.add(preview);
    }

    private static boolean previewing(HornSource source) {
        return preview != null && preview.source.equals(source);
    }

    private static void endPreview() {
        if (preview != null) preview.stop();
        preview = null;
    }

    public static void onPhase(HornPhasePayload payload) {
        ClientLevel level = Minecraft.getInstance().level;
        HornVoice voice = VOICES.get(payload.source());
        if (level != null && voice != null) voice.onServerPhase(payload.phase(), level.getGameTime());
    }

    public static void onStop(HornStopPayload payload) {
        HornVoice voice = VOICES.get(payload.source());
        if (voice != null) voice.stop();
    }

    public static void onPositions(HornPositionsPayload payload) {
        for (HornPositionsPayload.Update update : payload.updates()) {
            HornVoice voice = VOICES.get(update.source());
            if (voice != null) voice.onServerPosition(update.pos(), update.velocity());
        }
    }

    // --- tick ---

    static void tick() {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) {
            clear();
            return;
        }
        checkLevel(level);
        if (VOICES.isEmpty() && TAILS.isEmpty()) return;
        Vec3 camera = camera();
        long now = level.getGameTime();
        LISTENER.tick(mc, level);
        TAILS.removeIf(tail -> {
            tail.tick(level, camera, now);
            return tail.isFinished();
        });
        if (preview != null && preview.isFinished()) preview = null;
        Iterator<HornVoice> it = VOICES.values().iterator();
        while (it.hasNext()) {
            HornVoice voice = it.next();
            voice.tick(level, camera, now);
            if (voice.isFinished()) it.remove();
        }
        assignSlots(now);
        if (VOICES.isEmpty() && TAILS.isEmpty()) LISTENER.reset();
    }

    /** Once per rendered frame, when the camera is put in place: notes where the frame shows every source. */
    public static void onCamera(Camera camera, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        if (VOICES.isEmpty() && TAILS.isEmpty()) return;
        if (mc.level == null || mc.level != lastLevel || camera != mc.gameRenderer.getMainCamera()) return;
        for (HornVoice voice : VOICES.values()) voice.frame(mc.level, partialTick);
        for (HornVoice voice : TAILS) voice.frame(mc.level, partialTick);
    }

    /**
     * The listener is being put where the last frame had the camera, which the game does before it draws the next one:
     * the voices go where that same frame showed them. Returns whether there is any voice.
     */
    public static boolean onListener() {
        for (HornVoice voice : VOICES.values()) voice.hear();
        for (HornVoice voice : TAILS) voice.hear();
        return !VOICES.isEmpty() || !TAILS.isEmpty();
    }

    private static void assignSlots(long now) {
        int max = maxInstances();
        if (VOICES.size() <= max) {
            for (HornVoice voice : VOICES.values()) voice.setAudible(!previewing(voice.source), now);
            return;
        }
        // Silent horns need no channel, only their particles, so they never compete for a slot.
        for (HornVoice voice : VOICES.values()) {
            if (voice.definition.silent()) voice.setAudible(true, now);
            else RANKED.add(voice);
        }
        RANKED.sort(BY_SLOT_PRIORITY);
        for (int i = 0; i < RANKED.size(); i++) RANKED.get(i).setAudible(i < max && !previewing(RANKED.get(i).source), now);
        RANKED.clear();
    }

    private static int maxInstances() {
        return HornsClientConfig.SPEC.isLoaded() ? HornsClientConfig.MAX_INSTANCES.get() : 24;
    }

    private static int audibleCount() {
        int count = 0;
        for (HornVoice voice : VOICES.values()) if (voice.audible() && !voice.definition.silent()) count++;
        return count;
    }

    private static void checkLevel(ClientLevel level) {
        if (level != lastLevel) {
            clear();
            lastLevel = level;
        }
    }

    public static void clear() {
        VOICES.values().forEach(HornVoice::stopImmediately);
        TAILS.forEach(HornVoice::stopImmediately);
        VOICES.clear();
        TAILS.clear();
        preview = null;
        LISTENER.reset();
        lastLevel = null;
    }

    private static Vec3 camera() {
        return Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
    }

    // --- queries ---

    /**
     * Animation state for a source: the one on its block entity when the resolver provides it, otherwise a
     * detached state (handheld items, unresolvable sources). {@code null} when the source is silent.
     */
    public static @Nullable HornClientState stateFor(HornSource source) {
        HornVoice voice = VOICES.get(source);
        return voice == null ? null : voice.state();
    }

    /** 0..1 camera-shake strength from tier-4 horns within 10 blocks (PRD §4.8). */
    static float shakeStrength(long now) {
        float strength = 0f;
        for (HornVoice voice : VOICES.values()) {
            if (voice.definition.tier() != HornTier.COLOSSAL || voice.distance() > 10) continue;
            float falloff = 1f - (float) voice.distance() / 10f;
            strength = Math.max(strength, voice.envelope(now) * falloff * falloff);
        }
        return strength;
    }
}
