package com.nucrete.datagen;

import com.nucrete.Nucrete;
import com.nucrete.NucreteBlocks;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.TagsProvider;
import net.minecraft.world.level.block.Block;
import net.minecraft.data.tags.ItemTagsProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

import java.util.concurrent.CompletableFuture;

/** Builds the {@code #nucrete:nucrete} item tag used as the stonecutter ingredient. */
public class NucreteItemTagsProvider extends ItemTagsProvider {
    public NucreteItemTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider,
                                   CompletableFuture<TagsProvider.TagLookup<Block>> blockTags,
                                   ExistingFileHelper existingFileHelper) {
        super(output, lookupProvider, blockTags, Nucrete.MOD_ID, existingFileHelper);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        var nucrete = tag(NucreteBlocks.NUCRETE_ITEM);
        NucreteBlocks.ALL.forEach((name, holder) -> {
            if (!NucreteBlocks.EXAMPLE_NAMES.contains(name)) nucrete.add(holder.get().asItem());
        });
    }
}
