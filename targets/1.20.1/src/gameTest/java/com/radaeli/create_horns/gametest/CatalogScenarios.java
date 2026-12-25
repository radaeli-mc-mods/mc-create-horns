package com.radaeli.create_horns.gametest;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.simibubi.create.content.kinetics.crafter.MechanicalCraftingInventory;
import com.simibubi.create.content.kinetics.crafter.MechanicalCraftingRecipe;
import com.simibubi.create.content.kinetics.crafter.RecipeGridHandler;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipe;
import com.simibubi.create.content.processing.sequenced.SequencedRecipe;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import com.radaeli.create_horns.CreateHorns;
import com.radaeli.create_horns.api.HornDefinition;
import com.radaeli.create_horns.api.HornRegistry;
import com.radaeli.create_horns.content.HornBlock;
import com.radaeli.create_horns.content.HornDefinitionHolder;
import com.radaeli.create_horns.content.HornPart;
import com.radaeli.create_horns.content.LargeHornBlock;
import com.radaeli.create_horns.network.HornPackets;
import com.radaeli.create_horns.testutil.PacketSamples;

import static com.radaeli.create_horns.gametest.Check.equal;
import static com.radaeli.create_horns.gametest.Check.that;

/** What the mod registers and loads from its data. */
final class CatalogScenarios {
    private CatalogScenarios() {}

    static void register(HornGameTests suite) {
        suite.add("cat_every_horn_is_registered", CatalogScenarios::registered);
        suite.add("multi_02_every_recipe_can_be_made", CatalogScenarios::recipes);
        suite.add("bl_03_every_horn_drops_itself_once", CatalogScenarios::drops);
        suite.add("multi_02_tags_are_filled", CatalogScenarios::tags);
        suite.add("net_01_net_11_packets_keep_their_bytes", CatalogScenarios::packets);
    }

    private static void registered(GameTestHelper h) {
        equal(15, HornRegistry.all().size(), "horns");
        for (HornDefinition horn : HornRegistry.all()) {
            that(BuiltInRegistries.BLOCK.get(horn.id()) instanceof HornDefinitionHolder, horn.id() + " has no block");
            that(BuiltInRegistries.ITEM.containsKey(horn.id()), horn.id() + " has no item");
            for (String part : horn.soundParts()) that(BuiltInRegistries.SOUND_EVENT.containsKey(horn.soundId(part)), horn.id() + " has no sound for " + part);
        }
        that(BuiltInRegistries.CREATIVE_MODE_TAB.keySet().stream().anyMatch(id -> id.getNamespace().equals(CreateHorns.MOD_ID)), "no creative tab");
        h.succeed();
    }

    /** Lays out what each recipe asks for: a tag that is empty in this loader makes the horn impossible. */
    private static void recipes(GameTestHelper h) {
        var level = h.getLevel();
        Set<ResourceLocation> made = new HashSet<>();
        for (Recipe<?> recipe : level.getRecipeManager().getRecipes()) {
            if (!recipe.getId().getNamespace().equals(CreateHorns.MOD_ID)) continue;
            if (recipe instanceof SequencedAssemblyRecipe assembly) {
                filled(recipe, assembly.getIngredient());
                for (SequencedRecipe<?> step : assembly.getSequence()) step.getRecipe().getIngredients().forEach(i -> filled(recipe, i));
                that(!assembly.getTransitionalItem().isEmpty(), recipe.getId() + " has no transitional item");
                equal(1, assembly.resultPool.size(), "results of " + recipe.getId());
                made.add(BuiltInRegistries.ITEM.getKey(assembly.resultPool.get(0).getStack().getItem()));
                continue;
            }
            List<Ingredient> ingredients = recipe.getIngredients();
            int width = recipe instanceof ShapedRecipe shaped ? shaped.getWidth() : 3;
            int height = recipe instanceof ShapedRecipe shaped ? shaped.getHeight() : 3;
            CraftingContainer grid = new TransientCraftingContainer(new AbstractContainerMenu(null, 0) {
                @Override
                public ItemStack quickMoveStack(Player player, int slot) {
                    return ItemStack.EMPTY;
                }

                @Override
                public boolean stillValid(Player player) {
                    return true;
                }
            }, width, height);
            for (int i = 0; i < ingredients.size(); i++) {
                if (ingredients.get(i).isEmpty() && recipe instanceof ShapedRecipe) continue;
                filled(recipe, ingredients.get(i));
                grid.setItem(i, ingredients.get(i).getItems()[0].copy());
            }
            CraftingRecipe crafting = (CraftingRecipe) recipe;
            if (recipe instanceof MechanicalCraftingRecipe) grid = inCrafters(grid);
            that(crafting.matches(grid, level), recipe.getId() + " does not match its own ingredients");
            ItemStack result = crafting.assemble(grid, level.registryAccess());
            equal(1, result.getCount(), "count of " + recipe.getId());
            made.add(BuiltInRegistries.ITEM.getKey(result.getItem()));
        }
        Set<ResourceLocation> horns = new HashSet<>();
        HornRegistry.all().forEach(horn -> horns.add(horn.id()));
        equal(horns, made, "horns with a recipe");
        h.succeed();
    }

    /** The same items in a group of Mechanical Crafters, whose rows go up. */
    private static CraftingContainer inCrafters(CraftingContainer grid) {
        ListTag items = new ListTag();
        for (int i = 0; i < grid.getContainerSize(); i++) {
            CompoundTag item = new CompoundTag();
            item.putInt("x", i % grid.getWidth());
            item.putInt("y", grid.getHeight() - 1 - i / grid.getWidth());
            item.put("item", grid.getItem(i).save(new CompoundTag()));
            items.add(item);
        }
        CompoundTag tag = new CompoundTag();
        tag.put("Grid", items);
        RecipeGridHandler.GroupedItems grouped = RecipeGridHandler.GroupedItems.read(tag);
        grouped.calcStats();
        return new MechanicalCraftingInventory(grouped);
    }

    private static void filled(Recipe<?> recipe, Ingredient ingredient) {
        ItemStack[] items = ingredient.getItems();
        that(items.length > 0 && !items[0].is(Items.BARRIER), recipe.getId() + " asks for something that does not exist: " + ingredient.toJson());
    }

    private static void drops(GameTestHelper h) {
        BlockPos pos = h.absolutePos(new BlockPos(4, 2, 4));
        for (HornDefinition horn : HornRegistry.all()) {
            BlockState state = BuiltInRegistries.BLOCK.get(horn.id()).defaultBlockState();
            Item item = BuiltInRegistries.ITEM.get(horn.id());
            if (state.getBlock() instanceof LargeHornBlock) {
                equal(0, Block.getDrops(state.setValue(LargeHornBlock.PART, HornPart.FRONT), h.getLevel(), pos, null).size(), "drops of the front of " + horn.id());
                state = state.setValue(LargeHornBlock.PART, HornPart.BACK);
            }
            List<ItemStack> drops = Block.getDrops(state, h.getLevel(), pos, null);
            that(drops.size() == 1 && drops.get(0).is(item) && drops.get(0).getCount() == 1, horn.id() + " drops " + drops);
        }
        h.succeed();
    }

    private static void tags(GameTestHelper h) {
        for (HornDefinition horn : HornRegistry.all()) {
            that(BuiltInRegistries.BLOCK.get(horn.id()).defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE), "no tool breaks " + horn.id());
        }
        Item wrench = BuiltInRegistries.ITEM.get(CreateHorns.id("create", "wrench"));
        that(new ItemStack(wrench).is(HornBlock.WRENCHES), "Create's Wrench is not a wrench");
        that(!new ItemStack(Items.STICK).is(HornBlock.WRENCHES), "a stick is a wrench");
        h.succeed();
    }

    private static void packets(GameTestHelper h) {
        equal("3", HornPackets.VERSION, "protocol");
        equal(List.of(), PacketSamples.problems(), "packets");
        equal(9, PacketSamples.all().size(), "samples");
        h.succeed();
    }
}
