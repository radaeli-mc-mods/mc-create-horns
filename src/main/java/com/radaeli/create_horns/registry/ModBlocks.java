package com.radaeli.create_horns.registry;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;

import org.jetbrains.annotations.Nullable;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

import com.radaeli.create_horns.CreateHorns;
import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornMultiblock;
import com.radaeli.create_horns.api.HornRegistry;
import com.radaeli.create_horns.content.AirshipTyfonPreviewBlock;
import com.radaeli.create_horns.content.BikeBellPreviewBlock;
import com.radaeli.create_horns.content.BrassBuglePreviewBlock;
import com.radaeli.create_horns.content.BulbHornPreviewBlock;
import com.radaeli.create_horns.content.CarDualHornPreviewBlock;
import com.radaeli.create_horns.content.DieselTrainHornPreviewBlock;
import com.radaeli.create_horns.content.HornBlock;
import com.radaeli.create_horns.content.KlaxonHornPreviewBlock;
import com.radaeli.create_horns.content.LargeHornBlock;
import com.radaeli.create_horns.content.ScooterBeepPreviewBlock;
import com.radaeli.create_horns.content.ShipFoghornPreviewBlock;
import com.radaeli.create_horns.content.SteamChimeWhistlePreviewBlock;
import com.radaeli.create_horns.content.SubmarineKlaxonPreviewBlock;
import com.radaeli.create_horns.content.TruckAirhornPreviewBlock;

/** Visual previews share the original horn definition, including sound and animation. */
public final class ModBlocks {
    public static final ResourceLocation NEW_BIKE_BELL = CreateHorns.id("new_bike_bell");
    public static final ResourceLocation NEW_BULB_HORN = CreateHorns.id("new_bulb_horn");
    public static final ResourceLocation NEW_CAR_DUAL_HORN = CreateHorns.id("new_car_dual_horn");
    public static final ResourceLocation NEW_KLAXON_HORN = CreateHorns.id("new_klaxon_horn");
    public static final ResourceLocation NEW_SCOOTER_BEEP = CreateHorns.id("new_scooter_beep");
    public static final ResourceLocation NEW_SHIP_FOGHORN = CreateHorns.id("new_ship_foghorn");
    public static final ResourceLocation NEW_BRASS_BUGLE = CreateHorns.id("new_brass_bugle");
    public static final ResourceLocation NEW_TRUCK_AIRHORN = CreateHorns.id("new_truck_airhorn");
    public static final ResourceLocation NEW_DIESEL_TRAIN_HORN = CreateHorns.id("new_diesel_train_horn");
    public static final ResourceLocation NEW_STEAM_CHIME_WHISTLE = CreateHorns.id("new_steam_chime_whistle");
    public static final ResourceLocation NEW_AIRSHIP_TYFON = CreateHorns.id("new_airship_tyfon");
    public static final ResourceLocation NEW_SUBMARINE_KLAXON = CreateHorns.id("new_submarine_klaxon");

    public record Preview(ResourceLocation id, HornDefinition definition,
                          BiFunction<HornDefinition, BlockBehaviour.Properties, Block> factory) {}

    // Client partials may be initialized independently of the common registration callback.
    public static final List<Preview> PREVIEWS = List.of(
            new Preview(NEW_BIKE_BELL, HornDefinitions.BIKE_BELL, BikeBellPreviewBlock::new),
            new Preview(NEW_BULB_HORN, HornDefinitions.BULB_HORN, BulbHornPreviewBlock::new),
            new Preview(NEW_CAR_DUAL_HORN, HornDefinitions.CAR_DUAL_HORN, CarDualHornPreviewBlock::new),
            new Preview(NEW_KLAXON_HORN, HornDefinitions.KLAXON_HORN, KlaxonHornPreviewBlock::new),
            new Preview(NEW_SCOOTER_BEEP, HornDefinitions.SCOOTER_BEEP, ScooterBeepPreviewBlock::new),
            new Preview(NEW_SHIP_FOGHORN, HornDefinitions.SHIP_FOGHORN, ShipFoghornPreviewBlock::new),
            new Preview(NEW_BRASS_BUGLE, HornDefinitions.BRASS_BUGLE, BrassBuglePreviewBlock::new),
            new Preview(NEW_TRUCK_AIRHORN, HornDefinitions.TRUCK_AIRHORN, TruckAirhornPreviewBlock::new),
            new Preview(NEW_DIESEL_TRAIN_HORN, HornDefinitions.DIESEL_TRAIN_HORN, DieselTrainHornPreviewBlock::new),
            new Preview(NEW_STEAM_CHIME_WHISTLE, HornDefinitions.STEAM_CHIME_WHISTLE, SteamChimeWhistlePreviewBlock::new),
            new Preview(NEW_AIRSHIP_TYFON, HornDefinitions.AIRSHIP_TYFON, AirshipTyfonPreviewBlock::new),
            new Preview(NEW_SUBMARINE_KLAXON, HornDefinitions.SUBMARINE_KLAXON, SubmarineKlaxonPreviewBlock::new));
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(CreateHorns.MOD_ID);
    private static final Map<ResourceLocation, DeferredBlock<? extends Block>> BY_HORN = new LinkedHashMap<>();

    private ModBlocks() {}

    public static void register(IEventBus modBus) {
        for (HornDefinition def : HornRegistry.all()) {
            BY_HORN.put(def.id(), BLOCKS.register(def.name(), () -> create(def)));
        }
        for (var preview : PREVIEWS) {
            BY_HORN.put(preview.id(), BLOCKS.register(preview.id().getPath(),
                    () -> preview.factory().apply(preview.definition(), properties(preview.definition()))));
        }
        BLOCKS.register(modBus);
    }

    private static BlockBehaviour.Properties properties(HornDefinition def) {
        return BlockBehaviour.Properties.of()
                .mapColor(switch (def.tier()) {
                    case LIGHT -> MapColor.METAL;
                    case MEDIUM -> MapColor.GOLD;
                    case HEAVY -> MapColor.COLOR_GRAY;
                    case COLOSSAL -> MapColor.TERRACOTTA_RED;
                })
                .strength(def.tier().level() >= 3 ? 3.0f : 1.5f, 6.0f)
                .sound(def.tier().level() >= 3 ? SoundType.NETHERITE_BLOCK : SoundType.METAL)
                .noOcclusion()
                .isRedstoneConductor((s, l, p) -> false);
    }

    private static Block create(HornDefinition def) {
        BlockBehaviour.Properties props = properties(def);
        if (def.multiblock() == HornMultiblock.TWO_BLOCK) {
            return new LargeHornBlock(def, props.pushReaction(PushReaction.BLOCK));
        }
        return new HornBlock(def, props);
    }

    public static Map<ResourceLocation, DeferredBlock<? extends Block>> all() {
        return BY_HORN;
    }

    public static @Nullable Block get(HornDefinition def) {
        DeferredBlock<? extends Block> holder = BY_HORN.get(def.id());
        return holder == null ? null : holder.get();
    }

    public static Block[] blocks() {
        return BY_HORN.values().stream().map(DeferredBlock::get).toArray(Block[]::new);
    }
}
