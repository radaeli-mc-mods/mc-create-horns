package com.radaeli.create_horns.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.mojang.authlib.GameProfile;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsPacket;

import io.netty.channel.embedded.EmbeddedChannel;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import com.radaeli.create_horns.api.HornSource;
import com.radaeli.create_horns.network.HornPacket;
import com.radaeli.create_horns.network.HornPhasePayload;
import com.radaeli.create_horns.network.HornStartPayload;
import com.radaeli.create_horns.network.HornStopPayload;

/** Someone who joined the server over a connection in memory, so that packets go through the network code of the loader. */
final class TestPlayer {
    final ServerPlayer entity;
    private final EmbeddedChannel channel;
    private final List<HornPacket> received = new ArrayList<>();

    TestPlayer(ServerLevel level, Vec3 pos) {
        entity = new ServerPlayer(level.getServer(), level, new GameProfile(UUID.randomUUID(), "horn-player"));
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        channel = new EmbeddedChannel(connection);
        level.getServer().getPlayerList().placeNewPlayer(connection, entity);
        entity.setGameMode(GameType.SURVIVAL);
        moveTo(pos);
    }

    void moveTo(Vec3 pos) {
        entity.moveTo(pos.x, pos.y, pos.z, entity.getYRot(), entity.getXRot());
    }

    /** Uses what the main hand holds on the middle of a face. */
    InteractionResult use(BlockPos pos, Direction face) {
        Vec3 where = Vec3.atCenterOf(pos).add(Vec3.atLowerCornerOf(face.getNormal()).scale(0.5));
        return entity.gameMode.useItemOn(entity, entity.serverLevel(), entity.getMainHandItem(), InteractionHand.MAIN_HAND,
                new BlockHitResult(where, face, pos, false));
    }

    InteractionResult use(InteractionHand hand) {
        return entity.gameMode.useItem(entity, entity.serverLevel(), entity.getItemInHand(hand), hand);
    }

    void hold(InteractionHand hand, ItemStack stack) {
        entity.setItemInHand(hand, stack);
    }

    /** As if it came from this player's client. */
    void send(HornPacket packet) {
        entity.connection.handleCustomPayload(Wire.toServer(packet));
    }

    void send(ValueSettingsPacket packet) {
        entity.connection.handleCustomPayload(Wire.toServer(packet));
    }

    /** The mod's packets that reached this player since the last {@link #forget()}, read back from their bytes. */
    List<HornPacket> received() {
        for (Object message; (message = channel.readOutbound()) != null; ) {
            HornPacket packet = message instanceof ClientboundCustomPayloadPacket payload ? Wire.read(payload) : null;
            if (packet != null) received.add(packet);
        }
        return received;
    }

    <P extends HornPacket> List<P> received(Class<P> type) {
        return received().stream().filter(type::isInstance).map(type::cast).toList();
    }

    List<HornStartPayload> starts(HornSource source) {
        return received(HornStartPayload.class).stream().filter(p -> p.source().equals(source)).toList();
    }

    List<HornPhasePayload> phases(HornSource source) {
        return received(HornPhasePayload.class).stream().filter(p -> p.source().equals(source)).toList();
    }

    List<HornStopPayload> stops(HornSource source) {
        return received(HornStopPayload.class).stream().filter(p -> p.source().equals(source)).toList();
    }

    void forget() {
        received();
        received.clear();
    }

    void leave() {
        if (entity.server.getPlayerList().getPlayer(entity.getUUID()) == entity) entity.server.getPlayerList().remove(entity);
    }
}
