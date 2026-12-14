package com.radaeli.create_horns.client.render;

import java.util.List;

import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

import com.simibubi.create.content.kinetics.steamEngine.SteamJetParticleData;
import com.simibubi.create.foundation.particle.AirParticleData;

import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornPhase;
import com.radaeli.create_horns.api.HornSource;
import com.radaeli.create_horns.api.HornTier;
import com.radaeli.create_horns.api.PositionResolver;
import com.radaeli.create_horns.api.PositionResolvers;
import com.radaeli.create_horns.client.anim.HornAnimator;
import com.radaeli.create_horns.client.anim.HornAnimators;
import com.radaeli.create_horns.config.HornsClientConfig;

/**
 * Horn particles from the rig's emitter points (rotated by the horn's facing, or by the resolver's forward
 * vector for horns on contraptions/sublevels), timed to the sound phase. Vanilla and Create particle types only:
 * Create's steam jet and air wisps, vanilla cloud/poof/electric spark. Scaled by the client
 * {@code particleDensity}.
 */
public final class HornParticles {
    private HornParticles() {}

    /** Called by the horn voice once per client tick while audible. */
    public static void emit(ClientLevel level, HornDefinition def, HornSource source, Vec3 pos, HornPhase phase,
                            int ticksInPhase, boolean entered, float envelope, double distance) {
        if (phase == HornPhase.IDLE) return;
        if (distance > (def.tier() == HornTier.COLOSSAL ? 160 : 96)) return;
        float density = (float) HornsClientConfig.get(HornsClientConfig.PARTICLE_DENSITY, 1.0);
        if (density <= 0) return;
        Quaternionf rot = orientation(level, source);
        if (rot == null) return;
        HornAnimator rig = HornAnimators.prototype(def);
        Emitters e = new Emitters(level, pos, rot, rig == null ? List.of() : rig.emitters(), density);
        switch (def.animator().getPath()) {
            case "bike_bell" -> bikeBell(e, phase, ticksInPhase);
            case "klaxon_horn" -> klaxon(e, phase, ticksInPhase, entered, envelope);
            case "truck_airhorn" -> truck(e, phase, ticksInPhase, entered);
            case "ship_foghorn" -> foghorn(e, phase, ticksInPhase, entered);
            default -> generic(e, def, phase);
        }
    }

    // --- per horn ---

    private static void bikeBell(Emitters e, HornPhase phase, int ticks) {
        // a subtle metallic glint when the hammer strikes the dome
        if ((phase == HornPhase.ONESHOT || phase == HornPhase.ATTACK) && ticks == 2) {
            for (int i = e.count(1.5f); i > 0; i--) {
                Vec3 p = e.at(0, e.jitter(0.12), e.jitter(0.12), 0);
                e.add(ParticleTypes.ELECTRIC_SPARK, p, e.dir(0).scale(0.02));
            }
        }
    }

    private static void klaxon(Emitters e, HornPhase phase, int ticks, boolean entered, float envelope) {
        // "sound arcs": fans of air wisps leaving the mouth, spreading over the horn's vertical plane
        boolean arc = switch (phase) {
            case ATTACK -> entered || ticks == 5;
            case SUSTAIN -> ticks % 5 == 0;
            case RELEASE -> ticks % 6 == 0 && envelope > 0.3f;
            default -> false;
        };
        if (!arc) return;
        int n = e.count(7 * Math.max(0.4f, envelope));
        Vec3 mouth = e.at(0, 0, 0, 0);
        Vec3 fwd = e.dir(0), up = e.axis(0, 1, 0);
        for (int i = 0; i < n; i++) {
            double a = Math.toRadians(-50 + 100 * (n == 1 ? 0.5 : i / (double) (n - 1)));
            Vec3 target = fwd.scale(Math.cos(a)).add(up.scale(Math.sin(a))).scale(1.9);
            e.add(new AirParticleData(0.5f, 0.13f), mouth, target);
        }
    }

    private static void truck(Emitters e, HornPhase phase, int ticks, boolean entered) {
        if (phase == HornPhase.ATTACK) {
            // compressed-air blast out of both mouths; the right cap opens 2 ticks later
            if (entered) blast(e, 0);
            if (ticks == 2) blast(e, 1);
        } else if (phase == HornPhase.SUSTAIN) {
            int mouth = ticks % 2;
            if (ticks % 3 == 0) {
                for (int i = e.count(1); i > 0; i--) e.add(new SteamJetParticleData(1f), e.at(mouth, 0, 0, 0), e.dir(mouth));
            }
            for (int i = e.count(0.6f); i > 0; i--) {
                e.add(new AirParticleData(0.6f, 0.2f), e.at(mouth, e.jitter(0.05), e.jitter(0.05), 0),
                        e.dir(mouth).scale(2.5).add(e.jitter(0.3), e.jitter(0.3), e.jitter(0.3)));
            }
        } else if (phase == HornPhase.RELEASE && entered) {
            for (int m = 0; m < 2; m++) {
                for (int i = e.count(3); i > 0; i--) e.add(ParticleTypes.POOF, e.at(m, 0, 0, 0), e.dir(m).scale(0.05).add(e.jitter(0.02), 0.02, e.jitter(0.02)));
            }
        }
    }

    private static void blast(Emitters e, int mouth) {
        Vec3 p = e.at(mouth, 0, 0, 0);
        for (int i = e.count(2); i > 0; i--) e.add(new SteamJetParticleData(1f), p, e.dir(mouth));
        for (int i = e.count(5); i > 0; i--) {
            e.add(ParticleTypes.CLOUD, p, e.dir(mouth).scale(0.3 + e.random.nextDouble() * 0.15)
                    .add(e.jitter(0.06), e.jitter(0.06), e.jitter(0.06)));
        }
    }

    private static void foghorn(Emitters e, HornPhase phase, int ticks, boolean entered) {
        int mouth = 0, exhaust = 1;
        if (phase == HornPhase.ATTACK && entered) {
            // condensation ring + shock wave from the mouth rim
            Vec3 centre = e.at(mouth, 0, 0, 0);
            Vec3 fwd = e.dir(mouth), x = e.axis(1, 0, 0), y = e.axis(0, 1, 0);
            int ring = e.count(18);
            for (int i = 0; i < ring; i++) {
                double a = Math.PI * 2 * i / ring;
                Vec3 radial = x.scale(Math.cos(a)).add(y.scale(Math.sin(a)));
                e.add(ParticleTypes.CLOUD, centre.add(radial.scale(0.38)), fwd.scale(0.26).add(radial.scale(0.13)));
            }
            int wave = e.count(12);
            for (int i = 0; i < wave; i++) {
                double a = Math.PI * 2 * (i + 0.5) / wave;
                Vec3 radial = x.scale(Math.cos(a)).add(y.scale(Math.sin(a)));
                e.add(new AirParticleData(0.4f, 0.2f), centre.add(radial.scale(0.3)), fwd.scale(3.2).add(radial.scale(1.7)));
            }
            for (int i = e.count(2); i > 0; i--) e.add(new SteamJetParticleData(1f), centre, fwd);
        } else if (phase == HornPhase.SUSTAIN && ticks % 4 == 0) {
            for (int i = e.count(1); i > 0; i--) {
                e.add(ParticleTypes.CLOUD, e.at(mouth, e.jitter(0.25), e.jitter(0.25), 0),
                        e.dir(mouth).scale(0.12).add(e.jitter(0.02), 0.01, e.jitter(0.02)));
            }
        } else if (phase == HornPhase.RELEASE && ticks < 8) {
            // lateral exhaust puff from the side port
            Vec3 p = e.at(exhaust, 0, 0, 0);
            Vec3 dir = e.dir(exhaust).add(0, 0.25, 0).normalize();
            if (entered || ticks % 2 == 0) {
                for (int i = e.count(entered ? 2 : 1); i > 0; i--) e.add(new SteamJetParticleData(1f), p, dir);
            }
            if (entered) {
                for (int i = e.count(7); i > 0; i--) {
                    e.add(ParticleTypes.CLOUD, p, dir.scale(0.15 + e.random.nextDouble() * 0.1).add(e.jitter(0.04), e.jitter(0.04), e.jitter(0.04)));
                }
            }
        }
    }

    private static void generic(Emitters e, HornDefinition def, HornPhase phase) {
        if (def.tier().level() < HornTier.HEAVY.level() || (phase != HornPhase.ATTACK && phase != HornPhase.SUSTAIN)) return;
        for (int i = e.count(0.6f); i > 0; i--) e.add(ParticleTypes.CLOUD, e.at(-1, 0, 0, 0), e.dir(-1).scale(0.15));
    }

    // --- orientation / emitters ---

    /** Rotation from the north-modeled rig to the world, or null when unknown. */
    static @Nullable Quaternionf orientation(ClientLevel level, HornSource source) {
        if (HornSource.BLOCK.equals(source.kind()) && level.isLoaded(source.pos())) {
            BlockState state = level.getBlockState(source.pos());
            Direction facing = state.hasProperty(BlockStateProperties.FACING) ? state.getValue(BlockStateProperties.FACING)
                    : state.hasProperty(BlockStateProperties.HORIZONTAL_FACING) ? state.getValue(BlockStateProperties.HORIZONTAL_FACING) : null;
            if (facing != null) return facingRotation(facing);
        }
        if (HornSource.ENTITY.equals(source.kind())) return null; // handheld: no rig in the world
        PositionResolver resolver = PositionResolvers.get(source.kind());
        Vec3 forward = resolver == null ? null : resolver.forward(level, source);
        if (forward == null || forward.lengthSqr() < 1e-6) return null;
        return new Quaternionf().rotationTo(0, 0, -1, (float) forward.x, (float) forward.y, (float) forward.z);
    }

    static Quaternionf facingRotation(Direction facing) {
        Quaternionf q = new Quaternionf();
        return switch (facing) {
            case EAST -> q.rotationY((float) Math.toRadians(-90));
            case SOUTH -> q.rotationY((float) Math.toRadians(-180));
            case WEST -> q.rotationY((float) Math.toRadians(-270));
            case UP -> q.rotationX((float) Math.toRadians(90));
            case DOWN -> q.rotationX((float) Math.toRadians(-90));
            default -> q;
        };
    }

    /** Emitter helper: positions relative to the horn's block centre, rotated to the world. */
    private static final class Emitters {
        final ClientLevel level;
        final Vec3 centre;
        final Quaternionf rot;
        final List<HornAnimator.Emitter> points;
        final float density;
        final RandomSource random;

        Emitters(ClientLevel level, Vec3 centre, Quaternionf rot, List<HornAnimator.Emitter> points, float density) {
            this.level = level;
            this.centre = centre;
            this.rot = rot;
            this.points = points;
            this.density = density;
            this.random = level.random;
        }

        /** Rounds {@code base * density} stochastically. */
        int count(float base) {
            float n = base * density;
            return (int) n + (random.nextFloat() < n - (int) n ? 1 : 0);
        }

        double jitter(double amount) {
            return (random.nextDouble() - 0.5) * 2 * amount;
        }

        /** World position of emitter {@code i} plus a rig-space offset in blocks ({@code i < 0}: block centre). */
        Vec3 at(int i, double dx, double dy, double dz) {
            Vector3f v = i >= 0 && i < points.size()
                    ? new Vector3f(points.get(i).x() / 16f - 0.5f, points.get(i).y() / 16f - 0.5f, points.get(i).z() / 16f - 0.5f)
                    : new Vector3f(0, 0, -0.5f);
            v.add((float) dx, (float) dy, (float) dz).rotate(rot);
            return centre.add(v.x, v.y, v.z);
        }

        Vec3 dir(int i) {
            Vector3f v = i >= 0 && i < points.size()
                    ? new Vector3f(points.get(i).dirX(), points.get(i).dirY(), points.get(i).dirZ())
                    : new Vector3f(0, 0, -1);
            v.rotate(rot);
            return new Vec3(v.x, v.y, v.z);
        }

        Vec3 axis(float x, float y, float z) {
            Vector3f v = new Vector3f(x, y, z).rotate(rot);
            return new Vec3(v.x, v.y, v.z);
        }

        void add(ParticleOptions type, Vec3 p, Vec3 motion) {
            level.addParticle(type, p.x, p.y, p.z, motion.x, motion.y, motion.z);
        }
    }
}
