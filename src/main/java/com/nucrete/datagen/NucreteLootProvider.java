package com.nucrete.datagen;

import com.nucrete.NucreteBlocks;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.block.Block;
import net.minecraft.data.loot.BlockLootSubProvider;

import java.util.Set;

/** Every nucrete block drops itself. */
public class NucreteLootProvider extends BlockLootSubProvider {
    public NucreteLootProvider(HolderLookup.Provider registries) {
        super(Set.of(), FeatureFlags.REGISTRY.allFlags(), registries);
    }

    @Override
    protected void generate() {
        NucreteBlocks.ALL.values().forEach(holder -> dropSelf(holder.get()));
    }

    @Override
    protected Iterable<Block> getKnownBlocks() {
        return NucreteBlocks.ALL.values().stream().map(holder -> (Block) holder.get()).toList();
    }
}
