package com.nucrete.datagen;

import com.nucrete.Nucrete;
import com.nucrete.NucreteBlocks;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.SingleItemRecipeBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.concurrent.CompletableFuture;

public class NucreteRecipeProvider extends RecipeProvider {
    public NucreteRecipeProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }

    @Override
    protected void buildRecipes(RecipeOutput output) {
        // Faithful Chisel 2 recipe: gravel/clay/sand -> 8 Dark Concrete Breezeblocks (meta 0).
        ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, NucreteBlocks.DARK_BREEZEBLOCK.get(), 8)
                .pattern("XYX")
                .pattern("SXS")
                .pattern("XYX")
                .define('X', Items.GRAVEL)
                .define('Y', Items.CLAY_BALL)
                .define('S', Items.SAND)
                .unlockedBy("has_gravel", has(Items.GRAVEL))
                .save(output);

        // Stonecutter = the modern "chisel": any nucrete -> any variant. (Examples excluded.)
        NucreteBlocks.ALL.forEach((name, holder) -> {
            if (NucreteBlocks.EXAMPLE_NAMES.contains(name)) return;
            SingleItemRecipeBuilder.stonecutting(
                            Ingredient.of(NucreteBlocks.NUCRETE_ITEM), RecipeCategory.BUILDING_BLOCKS, holder.get())
                    .unlockedBy("has_nucrete", has(NucreteBlocks.NUCRETE_ITEM))
                    .save(output, ResourceLocation.fromNamespaceAndPath(Nucrete.MOD_ID, "stonecut_" + name));
        });
    }
}
