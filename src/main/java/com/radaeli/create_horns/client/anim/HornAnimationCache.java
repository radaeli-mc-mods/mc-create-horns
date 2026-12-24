package com.radaeli.create_horns.client.anim;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

import com.radaeli.create_horns.api.HornClientState;
import com.radaeli.create_horns.api.HornDefinition;

/**
 * Keeps one {@link HornAnimator} per rendered horn and advances it lazily to the current game tick when it is
 * sampled. The key is whatever identifies the horn visually: the {@link HornClientState} of a block entity
 * (shared by the Flywheel visual, the renderer fallback and contraption copies of that BE) or the entity
 * holding a handheld horn. Keys are weak, so unloaded horns drop their animator.
 *
 * <p>Thread-safe: Flywheel may run visual frame plans on worker threads.
 */
public final class HornAnimationCache {
    /** Ticks to catch up at most; a longer gap (unloaded, paused world, teleport) restarts the animator. */
    private static final int MAX_CATCH_UP = 100;
    private static final Map<Object, Entry> ENTRIES = Collections.synchronizedMap(new WeakHashMap<>());

    private HornAnimationCache() {}

    public static final class Entry {
        private final HornDefinition definition;
        private final float seed;
        private HornAnimator animator;
        private long lastTick = Long.MIN_VALUE;
        private final EnvelopeProgress tickEnv = new EnvelopeProgress();
        private final EnvelopeProgress frameEnv = new EnvelopeProgress();

        private Entry(HornDefinition definition, HornAnimator animator, float seed) {
            this.definition = definition;
            this.animator = animator;
            this.seed = seed;
            animator.seed(seed);
        }

        /**
         * Advances to {@code gameTime} and writes this frame's model-space part matrices into {@code dest}
         * (length = part count). Returns whether the horn is at rest (pose unchanged from frame to frame).
         */
        public synchronized boolean sample(@Nullable HornClientState state, long gameTime, float partialTick, Matrix4f[] dest) {
            if (lastTick == Long.MIN_VALUE || gameTime < lastTick || gameTime - lastTick > MAX_CATCH_UP) {
                if (lastTick != Long.MIN_VALUE) {
                    HornAnimator fresh = HornAnimators.create(definition);
                    if (fresh != null) {
                        animator = fresh;
                        animator.seed(seed);
                    }
                }
                lastTick = gameTime - 1;
            }
            if (gameTime > lastTick) {
                tickEnv.read(state, definition, gameTime, 1f);
                for (long t = lastTick + 1; t <= gameTime; t++) animator.tick(tickEnv);
                lastTick = gameTime;
            }
            frameEnv.read(state, definition, gameTime, partialTick);
            Matrix4f[] pose = animator.pose(frameEnv, partialTick);
            for (int i = 0; i < dest.length && i < pose.length; i++) dest[i].set(pose[i]);
            boolean rest = animator.isAtRest();
            if (state != null) state.setMoving(!rest);
            return rest;
        }

        public HornAnimator animator() {
            return animator;
        }

        public synchronized boolean hasEmissiveParts() {
            return animator.hasEmissiveParts();
        }

        public synchronized boolean isPartEmissive(int partIndex) {
            return animator.isPartEmissive(partIndex);
        }
    }

    /** The entry for {@code key}, created on first use; {@code null} if the horn has no animator. */
    public static @Nullable Entry get(Object key, HornDefinition def) {
        synchronized (ENTRIES) {
            Entry entry = ENTRIES.get(key);
            if (entry != null && entry.definition == def) return entry;
            HornAnimator animator = HornAnimators.create(def);
            if (animator == null) return null;
            entry = new Entry(def, animator, (System.identityHashCode(key) % 6283) / 1000f);
            ENTRIES.put(key, entry);
            return entry;
        }
    }

    public static void clear() {
        ENTRIES.clear();
    }
}
