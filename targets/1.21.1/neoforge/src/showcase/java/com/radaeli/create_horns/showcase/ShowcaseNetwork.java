package com.radaeli.create_horns.showcase;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** Network payloads synchronizing showcase director state between integrated server and client. */
public final class ShowcaseNetwork {
    public static final int MODE_IDLE = 0;
    public static final int MODE_COUNTDOWN = 1;
    public static final int MODE_BLACK_CUT = 2;
    public static final int MODE_CINEMA = 3;
    public static final int MODE_WRENCH = 4;
    public static final int MODE_PREVIEW = 5;

    public static final int CMD_TOGGLE_START_STOP = 0;

    private ShowcaseNetwork() {}

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("2");
        registrar.playToClient(
                ShowcaseStatePayload.TYPE,
                ShowcaseStatePayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ShowcaseClientDirector.onStatePacket(payload))
        );
        registrar.playToClient(
                ShowcaseWrenchSwingPayload.TYPE,
                ShowcaseWrenchSwingPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ShowcaseClientDirector.onWrenchSwing(payload))
        );
        registrar.playToClient(
                ShowcaseSkyOutroPayload.TYPE,
                ShowcaseSkyOutroPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ShowcaseClientDirector.onSkyOutro(payload))
        );
        registrar.playToServer(
                ShowcaseCommandPayload.TYPE,
                ShowcaseCommandPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof ServerPlayer player) {
                        ShowcaseServerController.handleClientCommand(player, payload.action());
                    }
                })
        );
    }

    public record ShowcaseStatePayload(
            int mode,
            String sceneId,
            String displayName,
            double targetX,
            double targetY,
            double targetZ,
            double distanceStart,
            double distanceEnd,
            double azStartDeg,
            double azEndDeg,
            double elevationStartDeg,
            double elevationEndDeg,
            float fov,
            int moveDelayTicks,
            int moveDurationTicks,
            int countdownSeconds,
            int skyIntroHoldTicks,
            int skyIntroMoveTicks
    ) implements CustomPacketPayload {
        public static final Type<ShowcaseStatePayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(CreateHornsShowcaseMod.MOD_ID, "state"));

        public static final StreamCodec<FriendlyByteBuf, ShowcaseStatePayload> STREAM_CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeVarInt(p.mode);
                    buf.writeUtf(p.sceneId);
                    buf.writeUtf(p.displayName);
                    buf.writeDouble(p.targetX);
                    buf.writeDouble(p.targetY);
                    buf.writeDouble(p.targetZ);
                    buf.writeDouble(p.distanceStart);
                    buf.writeDouble(p.distanceEnd);
                    buf.writeDouble(p.azStartDeg);
                    buf.writeDouble(p.azEndDeg);
                    buf.writeDouble(p.elevationStartDeg);
                    buf.writeDouble(p.elevationEndDeg);
                    buf.writeFloat(p.fov);
                    buf.writeVarInt(p.moveDelayTicks);
                    buf.writeVarInt(p.moveDurationTicks);
                    buf.writeVarInt(p.countdownSeconds);
                    buf.writeVarInt(p.skyIntroHoldTicks);
                    buf.writeVarInt(p.skyIntroMoveTicks);
                },
                buf -> new ShowcaseStatePayload(
                        buf.readVarInt(),
                        buf.readUtf(),
                        buf.readUtf(),
                        buf.readDouble(),
                        buf.readDouble(),
                        buf.readDouble(),
                        buf.readDouble(),
                        buf.readDouble(),
                        buf.readDouble(),
                        buf.readDouble(),
                        buf.readDouble(),
                        buf.readDouble(),
                        buf.readFloat(),
                        buf.readVarInt(),
                        buf.readVarInt(),
                        buf.readVarInt(),
                        buf.readVarInt(),
                        buf.readVarInt()
                )
        );

        public static ShowcaseStatePayload idle() {
            return new ShowcaseStatePayload(MODE_IDLE, "", "", 0, 0, 0, 1, 1, 0, 0, 0, 0, 60f, 0, 1, 0, 0, 0);
        }

        public static ShowcaseStatePayload countdown(int seconds) {
            return new ShowcaseStatePayload(MODE_COUNTDOWN, "", "", 0, 0, 0, 1, 1, 0, 0, 0, 0, 60f, 0, 1, seconds, 0, 0);
        }

        public static ShowcaseStatePayload forScene(int mode, ShowcaseScenes.Scene scene,
                                                    net.minecraft.world.phys.Vec3 target, int estimatedTicks) {
            ShowcaseScenes.SkyBookend sky = ShowcaseScenes.skyFor(scene);
            int skyHold = sky != null && sky.hasIntro() ? sky.introHoldTicks() : 0;
            int skyMove = sky != null && sky.hasIntro() ? sky.introMoveTicks() : 0;
            // The orbit only starts once the camera has landed from the sky intro.
            int delay = Math.max(0, scene.moveDelayTicks()) + skyHold + skyMove;
            int duration = scene.moveDurationTicks() > 0 ? scene.moveDurationTicks() : Math.max(1, estimatedTicks);
            return new ShowcaseStatePayload(
                    mode,
                    scene.id(),
                    scene.displayName(),
                    target.x, target.y, target.z,
                    scene.distanceStart(),
                    scene.distanceEnd(),
                    scene.azimuthStartDeg(),
                    scene.azimuthEndDeg(),
                    scene.elevationStartDeg(),
                    scene.elevationEndDeg(),
                    scene.fov(),
                    delay,
                    duration,
                    0,
                    skyHold,
                    skyMove
            );
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record ShowcaseWrenchSwingPayload(double x, double y, double z) implements CustomPacketPayload {
        public static final Type<ShowcaseWrenchSwingPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(CreateHornsShowcaseMod.MOD_ID, "wrench_swing"));

        public static final StreamCodec<FriendlyByteBuf, ShowcaseWrenchSwingPayload> STREAM_CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeDouble(p.x);
                    buf.writeDouble(p.y);
                    buf.writeDouble(p.z);
                },
                buf -> new ShowcaseWrenchSwingPayload(buf.readDouble(), buf.readDouble(), buf.readDouble())
        );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Starts the current scene's sky outro: crane/tilt up to the sky over moveTicks, then hold it. */
    public record ShowcaseSkyOutroPayload(int moveTicks) implements CustomPacketPayload {
        public static final Type<ShowcaseSkyOutroPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(CreateHornsShowcaseMod.MOD_ID, "sky_outro"));

        public static final StreamCodec<FriendlyByteBuf, ShowcaseSkyOutroPayload> STREAM_CODEC = StreamCodec.of(
                (buf, p) -> buf.writeVarInt(p.moveTicks),
                buf -> new ShowcaseSkyOutroPayload(buf.readVarInt())
        );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record ShowcaseCommandPayload(int action) implements CustomPacketPayload {
        public static final Type<ShowcaseCommandPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(CreateHornsShowcaseMod.MOD_ID, "command"));

        public static final StreamCodec<FriendlyByteBuf, ShowcaseCommandPayload> STREAM_CODEC = StreamCodec.of(
                (buf, p) -> buf.writeVarInt(p.action),
                buf -> new ShowcaseCommandPayload(buf.readVarInt())
        );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }
}
