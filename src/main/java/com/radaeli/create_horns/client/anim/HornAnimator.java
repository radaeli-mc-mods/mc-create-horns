package com.radaeli.create_horns.client.anim;

import java.util.List;

import org.joml.Matrix4f;

import com.radaeli.create_horns.api.HornPhase;

/**
 * Per-horn animation: owns the springs of one rendered horn and turns its {@link EnvelopeProgress} into a
 * transform per moving part. Pure Java (no GeckoLib); shared by the Flywheel visual, the block entity renderer
 * fallback, contraption rendering and the handheld item.
 *
 * <p>Parts and pivots come from the rig docs ({@code docs/models/<id>.md}), in block pixels at
 * {@code facing=north}. {@link #pose} returns model-space matrices in block units (facing not applied):
 * {@code parent * translate(pivot) * move * rotZ * rotY * rotX * scale * translate(-pivot)}.
 *
 * <p>Lifecycle: {@link #tick} once per client game tick with the state at that tick (springs step there and
 * phase changes are detected), {@link #pose} once per frame with the state at the frame's partial tick.
 */
public abstract class HornAnimator {
    /** A moving part: partial model {@code block/<horn id>/<name>}, pivot in px, parent index or -1 (static body). */
    public record Part(String name, float pivotX, float pivotY, float pivotZ, int parent) {}

    /** A particle emitter at rest, rig space px, with the direction it blows (unit). */
    public record Emitter(String name, float x, float y, float z, float dirX, float dirY, float dirZ) {}

    /** Local motion of a part around its pivot; reset to identity every frame. */
    public static final class Motion {
        public float moveX, moveY, moveZ; // px
        public float rotX, rotY, rotZ; // degrees, applied X then Y then Z
        public float scaleX = 1, scaleY = 1, scaleZ = 1;

        void reset() {
            moveX = moveY = moveZ = rotX = rotY = rotZ = 0;
            scaleX = scaleY = scaleZ = 1;
        }
    }

    protected final List<Part> parts;
    protected final Motion[] motion;
    private final Matrix4f[] model;
    private HornPhase lastPhase = HornPhase.IDLE;
    private long lastPhaseStart = Long.MIN_VALUE;
    /** Ticks since the last phase change seen by {@link #tick}. */
    protected int ticksSincePhase;
    protected float seed;

    protected HornAnimator(List<Part> parts) {
        this.parts = parts;
        this.motion = new Motion[parts.size()];
        this.model = new Matrix4f[parts.size()];
        for (int i = 0; i < parts.size(); i++) {
            motion[i] = new Motion();
            model[i] = new Matrix4f();
            if (parts.get(i).parent() >= i) throw new IllegalStateException("parents must precede children");
        }
    }

    public List<Part> parts() {
        return parts;
    }

    public abstract List<Emitter> emitters();

    /** Phase offset so neighbouring horns do not vibrate in lockstep (0 in the offline preview). */
    public void seed(float seed) {
        this.seed = seed;
    }

    public final void tick(EnvelopeProgress e) {
        boolean changed = e.phase != lastPhase || (e.phase != HornPhase.IDLE && e.phaseStart != lastPhaseStart);
        if (changed) {
            HornPhase previous = lastPhase;
            lastPhase = e.phase;
            lastPhaseStart = e.phaseStart;
            ticksSincePhase = 0;
            onPhase(previous, e.phase, e);
        } else {
            ticksSincePhase++;
        }
        onTick(e);
    }

    /** Called from {@link #tick} when the phase changes or the horn is re-triggered. */
    protected abstract void onPhase(HornPhase from, HornPhase to, EnvelopeProgress e);

    /** Steps springs; called every tick after {@link #onPhase}. */
    protected abstract void onTick(EnvelopeProgress e);

    /** Fills {@link #motion} for the frame. */
    protected abstract void animate(EnvelopeProgress frame, float partialTick);

    /** True when idle and every spring and decay has settled (the frame pose equals the rest pose). */
    public abstract boolean isAtRest();

    /** Whether any part can glow fullbright when active (e.g. warning beacons). */
    public boolean hasEmissiveParts() {
        return false;
    }

    /** Whether {@code partIndex} should render fullbright on the current frame. */
    public boolean isPartEmissive(int partIndex) {
        return false;
    }

    /** Model-space matrices (block units, facing north) per part for this frame. Do not keep the array. */
    public final Matrix4f[] pose(EnvelopeProgress frame, float partialTick) {
        for (Motion m : motion) m.reset();
        animate(frame, partialTick);
        for (int i = 0; i < parts.size(); i++) {
            Part p = parts.get(i);
            Motion m = motion[i];
            Matrix4f out = model[i];
            if (p.parent() >= 0) out.set(model[p.parent()]);
            else out.identity();
            float px = p.pivotX() / 16f, py = p.pivotY() / 16f, pz = p.pivotZ() / 16f;
            out.translate(px + m.moveX / 16f, py + m.moveY / 16f, pz + m.moveZ / 16f);
            if (m.rotZ != 0) out.rotateZ((float) Math.toRadians(m.rotZ));
            if (m.rotY != 0) out.rotateY((float) Math.toRadians(m.rotY));
            if (m.rotX != 0) out.rotateX((float) Math.toRadians(m.rotX));
            if (m.scaleX != 1 || m.scaleY != 1 || m.scaleZ != 1) out.scale(m.scaleX, m.scaleY, m.scaleZ);
            out.translate(-px, -py, -pz);
        }
        return model;
    }

    protected static float clamp01(float v) {
        return v < 0 ? 0 : Math.min(v, 1);
    }

    /** Exponential decay 1 -> 0 with time constant {@code tau} seconds; 0 before the start. */
    protected static float decay(float seconds, float tau) {
        return seconds < 0 ? 0 : (float) Math.exp(-seconds / tau);
    }
}
