package com.radaeli.create_horns.registry;

import java.util.LinkedHashMap;
import java.util.Map;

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
import com.radaeli.create_horns.content.BikeBellPreviewBlock;
import com.radaeli.create_horns.content.BulbHornPreviewBlock;
import com.radaeli.create_horns.content.CarDualHornPreviewBlock;
import com.radaeli.create_horns.content.HornBlock;
import com.radaeli.create_horns.content.KlaxonHornPreviewBlock;
import com.radaeli.create_horns.content.LargeHornBlock;
import com.radaeli.create_horns.content.ScooterBeepPreviewBlock;
import com.radaeli.create_horns.content.ShipFoghornPreviewBlock;

/** Visual previews share the original horn definition, including sound and animation. */
public final class ModBlocks {
    public static final ResourceLocation NEW_BIKE_BELL = CreateHorns.id("new_bike_bell");
    public static final ResourceLocation NEW_BULB_HORN = CreateHorns.id("new_bulb_horn");
    public static final ResourceLocation NEW_CAR_DUAL_HORN = CreateHorns.id("new_car_dual_horn");
    public static final ResourceLocation NEW_KLAXON_HORN = CreateHorns.id("new_klaxon_horn");
    public static final ResourceLocation NEW_SCOOTER_BEEP = CreateHorns.id("new_scooter_beep");
    public static final ResourceLocation NEW_SHIP_FOGHORN = CreateHorns.id("new_ship_foghorn");
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(CreateHorns.MOD_ID);
    private static final Map<ResourceLocation, DeferredBlock<? extends Block>> BY_HORN = new LinkedHashMap<>();

    private ModBlocks() {}

    public static void register(IEventBus modBus) {
        for (HornDefinition def : HornRegistry.all()) {
            BY_HORN.put(def.id(), BLOCKS.register(def.name(), () -> create(def)));
        }
        BY_HORN.put(NEW_BIKE_BELL, BLOCKS.register(NEW_BIKE_BELL.getPath(),
                () -> new BikeBellPreviewBlock(HornDefinitions.BIKE_BELL, properties(HornDefinitions.BIKE_BELL))));
        BY_HORN.put(NEW_BULB_HORN, BLOCKS.register(NEW_BULB_HORN.getPath(),
                () -> new BulbHornPreviewBlock(HornDefinitions.BULB_HORN, properties(HornDefinitions.BULB_HORN))));
        BY_HORN.put(NEW_CAR_DUAL_HORN, BLOCKS.register(NEW_CAR_DUAL_HORN.getPath(),
                () -> new CarDualHornPreviewBlock(HornDefinitions.CAR_DUAL_HORN, properties(HornDefinitions.CAR_DUAL_HORN))));
        BY_HORN.put(NEW_KLAXON_HORN, BLOCKS.register(NEW_KLAXON_HORN.getPath(),
                () -> new KlaxonHornPreviewBlock(HornDefinitions.KLAXON_HORN, properties(HornDefinitions.KLAXON_HORN))));
        BY_HORN.put(NEW_SCOOTER_BEEP, BLOCKS.register(NEW_SCOOTER_BEEP.getPath(),
                () -> new ScooterBeepPreviewBlock(HornDefinitions.SCOOTER_BEEP, properties(HornDefinitions.SCOOTER_BEEP))));
        BY_HORN.put(NEW_SHIP_FOGHORN, BLOCKS.register(NEW_SHIP_FOGHORN.getPath(),
                () -> new ShipFoghornPreviewBlock(HornDefinitions.SHIP_FOGHORN, properties(HornDefinitions.SHIP_FOGHORN))));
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
