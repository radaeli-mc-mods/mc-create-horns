package com.radaeli.create_horns.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import org.jetbrains.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;

import com.radaeli.create_horns.api.HornClientState;
import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornRegistry;
import com.radaeli.create_horns.api.HornSource;
import com.radaeli.create_horns.api.HornTier;
import com.radaeli.create_horns.config.HornsClientConfig;
import com.radaeli.create_horns.network.HornPhasePayload;
import com.radaeli.create_horns.network.HornPositionPayload;
import com.radaeli.create_horns.network.HornStartPayload;
import com.radaeli.create_horns.network.HornStopPayload;
import com.radaeli.create_horns.registry.HornDefinitions;

/**
 * Client registry of sounding horns: receives the server payloads, ticks every {@link HornVoice}, keeps at most
 * {@code maxInstances} audible (the farthest are cut first) and exposes animation state and camera shake.
 */
public final class ClientHornManager {
    private static final Map<HornSource, HornVoice> VOICES = new HashMap<>();
    /** Voices replaced by a re-trigger, finishing their fade-out. */
    private static final List<HornVoice> TAILS = new ArrayList<>();
    private static @Nullable ClientLevel lastLevel;

    private ClientHornManager() {}

    // --- payloads ---

    public static void onStart(HornStartPayload payload) {
        ClientLevel level = Minecraft.getInstance().level;
        HornDefinition def = HornRegistry.get(payload.hornId());
        if (level == null || def == null) return;
        checkLevel(level);
        HornVoice previous = VOICES.remove(payload.source());
        // Let the previous handheld clip finish even if two server beats arrive close together.
        if (previous != null && !(previous.definition == HornDefinitions.BULB_HORN
                && HornSource.ENTITY.equals(payload.source().kind()))) previous.stop();
        HornVoice voice = new HornVoice(def, payload, level.getGameTime());
        voice.begin(level, camera());
        VOICES.put(payload.source(), voice);
        if (previous != null) {
            previous.detach();
            TAILS.add(previous);
        }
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

    public static void onPosition(HornPositionPayload payload) {
        HornVoice voice = VOICES.get(payload.source());
        if (voice != null) voice.onServerPosition(payload.pos(), payload.velocity());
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
        TAILS.removeIf(tail -> {
            tail.tick(level, camera, now);
            return tail.isFinished();
        });
        Iterator<HornVoice> it = VOICES.values().iterator();
        while (it.hasNext()) {
            HornVoice voice = it.next();
            voice.tick(level, camera, now);
            if (voice.isFinished()) it.remove();
        }
        int max = HornsClientConfig.SPEC.isLoaded() ? HornsClientConfig.MAX_INSTANCES.get() : 24;
        if (VOICES.size() > max) {
            List<HornVoice> sorted = new ArrayList<>(VOICES.values());
            sorted.sort(Comparator.comparingDouble(HornVoice::distance));
            for (int i = 0; i < sorted.size(); i++) sorted.get(i).setCulled(i >= max);
        } else {
            VOICES.values().forEach(v -> v.setCulled(false));
        }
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
