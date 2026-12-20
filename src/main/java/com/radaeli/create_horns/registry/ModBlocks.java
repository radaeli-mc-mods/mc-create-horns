package com.radaeli.create_horns.registry;

import java.util.LinkedHashMap;
import java.util.Map;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.HitResult;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

import com.radaeli.create_horns.CreateHorns;
import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornMultiblock;
import com.radaeli.create_horns.api.HornRegistry;
import com.radaeli.create_horns.content.HornBlock;
import com.radaeli.create_horns.content.LargeHornBlock;

/** Visual previews share the original horn definition, including sound and animation. */
public final class ModBlocks {
    public static final ResourceLocation NEW_SHIP_FOGHORN = CreateHorns.id("new_ship_foghorn");
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(CreateHorns.MOD_ID);
    private static final Map<ResourceLocation, DeferredBlock<? extends Block>> BY_HORN = new LinkedHashMap<>();

    private ModBlocks() {}

    public static void register(IEventBus modBus) {
        for (HornDefinition def : HornRegistry.all()) {
            BY_HORN.put(def.id(), BLOCKS.register(def.name(), () -> create(def, false)));
        }
        BY_HORN.put(NEW_SHIP_FOGHORN, BLOCKS.register(NEW_SHIP_FOGHORN.getPath(),
                () -> create(HornDefinitions.SHIP_FOGHORN, true)));
        BLOCKS.register(modBus);
    }

    private static Block create(HornDefinition def, boolean preview) {
        BlockBehaviour.Properties props = BlockBehaviour.Properties.of()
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
        if (def.multiblock() == HornMultiblock.TWO_BLOCK) {
            props.pushReaction(PushReaction.BLOCK);
            if (!preview) return new LargeHornBlock(def, props);
            return new LargeHornBlock(def, props.noLootTable()) {
                @Override
                public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos, Player player) {
                    return ItemStack.EMPTY;
                }
            };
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
