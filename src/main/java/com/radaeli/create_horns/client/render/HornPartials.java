package com.radaeli.create_horns.client.render;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;

import com.radaeli.create_horns.CreateHorns;
import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornRegistry;
import com.radaeli.create_horns.client.anim.HornAnimator;
import com.radaeli.create_horns.client.anim.HornAnimators;
import com.radaeli.create_horns.content.HornPart;
import com.radaeli.create_horns.content.LargeHornBlock;
import com.radaeli.create_horns.registry.HornDefinitions;
import com.radaeli.create_horns.registry.ModBlocks;

/**
 * Partial models of every horn (PRD §6.1): {@code block/<id>/<part>} for each moving part of its animator, plus
 * {@code block/<id>/block} (the static body) for handheld horns, whose item renderer draws the parts itself.
 * Must be created before model loading (mod construction), so Flywheel registers them as standalone models.
 */
public final class HornPartials {
    public record Set(PartialModel[] parts, @Nullable PartialModel body) {}

    private static final Map<ResourceLocation, Set> BY_HORN = new HashMap<>();
    static final PartialModel BULB_GRIP = PartialModel.of(CreateHorns.id("block/bulb_horn/grip"));
    static final PartialModel NEW_BULB_GRIP = PartialModel.of(model(ModBlocks.NEW_BULB_HORN, "grip"));

    private HornPartials() {}

    public static void init() {
        HornDefinitions.bootstrap();
        for (HornDefinition def : HornRegistry.all()) {
            register(def.id(), def);
        }
        register(ModBlocks.NEW_BIKE_BELL, HornDefinitions.BIKE_BELL);
        register(ModBlocks.NEW_BULB_HORN, HornDefinitions.BULB_HORN);
        register(ModBlocks.NEW_CAR_DUAL_HORN, HornDefinitions.CAR_DUAL_HORN);
        register(ModBlocks.NEW_KLAXON_HORN, HornDefinitions.KLAXON_HORN);
        register(ModBlocks.NEW_SCOOTER_BEEP, HornDefinitions.SCOOTER_BEEP);
        register(ModBlocks.NEW_SHIP_FOGHORN, HornDefinitions.SHIP_FOGHORN);
    }

    private static void register(ResourceLocation id, HornDefinition def) {
        HornAnimator prototype = HornAnimators.prototype(def);
        if (prototype == null) return;
        List<HornAnimator.Part> parts = prototype.parts();
        PartialModel[] models = new PartialModel[parts.size()];
        for (int i = 0; i < models.length; i++) models[i] = PartialModel.of(model(id, parts.get(i).name()));
        PartialModel body = def.handheld() ? PartialModel.of(model(id, "block")) : null;
        BY_HORN.put(id, new Set(models, body));
    }

    private static ResourceLocation model(ResourceLocation id, String part) {
        return ResourceLocation.fromNamespaceAndPath(id.getNamespace(), "block/" + id.getPath() + "/" + part);
    }

    public static @Nullable Set get(BlockState state) {
        return BY_HORN.get(BuiltInRegistries.BLOCK.getKey(state.getBlock()));
    }

    public static @Nullable Set get(HornDefinition def) {
        return BY_HORN.get(def.id());
    }

    static @Nullable Set get(ResourceLocation modelId) {
        return BY_HORN.get(modelId);
    }

    // A preview shares the original definition but has its own item and partials.
    static Stream<ResourceLocation> handheldModels() {
        return BY_HORN.entrySet().stream().filter(entry -> entry.getValue().body() != null).map(Map.Entry::getKey);
    }

    // --- shared render helpers ---

    /**
     * Facing rotation around the block centre, matching the blockstate rotations of north-modeled horns
     * (east y90, south y180, west y270, up x270, down x90; vanilla rotates by -angle).
     */
    public static Matrix4f facing(BlockState state, Matrix4f dest) {
        Direction facing = state.hasProperty(BlockStateProperties.FACING) ? state.getValue(BlockStateProperties.FACING)
                : state.hasProperty(BlockStateProperties.HORIZONTAL_FACING) ? state.getValue(BlockStateProperties.HORIZONTAL_FACING)
                : Direction.NORTH;
        dest.translation(0.5f, 0.5f, 0.5f);
        switch (facing) {
            case EAST -> dest.rotateY((float) Math.toRadians(-90));
            case SOUTH -> dest.rotateY((float) Math.toRadians(-180));
            case WEST -> dest.rotateY((float) Math.toRadians(-270));
            case UP -> dest.rotateX((float) Math.toRadians(90));
            case DOWN -> dest.rotateX((float) Math.toRadians(-90));
            default -> {}
        }
        return dest.translate(-0.5f, -0.5f, -0.5f);
    }

    /** Whether this block state draws the horn's moving parts (the front half of a two-block horn does not). */
    public static boolean drawsParts(BlockState state) {
        return !(state.getBlock() instanceof LargeHornBlock) || state.getValue(LargeHornBlock.PART) == HornPart.BACK;
    }

    public static long gameTime() {
        var level = Minecraft.getInstance().level;
        return level == null ? 0 : level.getGameTime();
    }

    static Matrix4f[] matrices(int n) {
        Matrix4f[] out = new Matrix4f[n];
        for (int i = 0; i < n; i++) out[i] = new Matrix4f();
        return out;
    }
}
