package com.radaeli.create_horns.showcase.tuning;

import com.radaeli.create_horns.registry.ModCreativeTabs;
import com.radaeli.create_horns.showcase.CreateHornsShowcaseMod;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registration of the tuning bell, the dev-only prototype of the horn tuning UI. */
public final class TuningBell {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(CreateHornsShowcaseMod.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CreateHornsShowcaseMod.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> TYPES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, CreateHornsShowcaseMod.MOD_ID);

    public static final DeferredBlock<TuningBellBlock> BLOCK = BLOCKS.register("tuning_bell", () -> new TuningBellBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).strength(1f).sound(SoundType.METAL).noOcclusion().noLootTable()));
    /** The same bell playing synthesized clips, one per note, instead of one recording at different speeds. */
    public static final DeferredBlock<TuningBellBlock> SYNTH_BLOCK = BLOCKS.register("synth_bell", () -> new TuningBellBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(1f).sound(SoundType.METAL).noOcclusion().noLootTable()));
    public static final DeferredItem<BlockItem> ITEM = ITEMS.registerSimpleBlockItem(BLOCK);
    public static final DeferredItem<BlockItem> SYNTH_ITEM = ITEMS.registerSimpleBlockItem(SYNTH_BLOCK);
    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TuningBellBlockEntity>> BLOCK_ENTITY =
            TYPES.register("tuning_bell", () -> BlockEntityType.Builder.of(TuningBellBlockEntity::new, BLOCK.get(), SYNTH_BLOCK.get()).build(null));

    private TuningBell() {}

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        TYPES.register(modBus);
        modBus.addListener(BuildCreativeModeTabContentsEvent.class, e -> {
            if (e.getTab() != ModCreativeTabs.MAIN.get()) return;
            e.accept(ITEM);
            e.accept(SYNTH_ITEM);
        });
    }
}
