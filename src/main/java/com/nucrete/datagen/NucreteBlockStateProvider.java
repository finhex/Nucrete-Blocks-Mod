package com.nucrete.datagen;

import com.nucrete.Nucrete;
import com.nucrete.NucreteBlocks;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

/**
 * Blockstates + plain block models. Connecting/random variants reference a model produced by
 * {@link NucreteFusionModelProvider} (referenced unchecked, since that model isn't a vanilla model).
 */
public class NucreteBlockStateProvider extends BlockStateProvider {
    public NucreteBlockStateProvider(PackOutput output, ExistingFileHelper exFileHelper) {
        super(output, Nucrete.MOD_ID, exFileHelper);
    }

    @Override
    protected void registerStatesAndModels() {
        NucreteBlocks.ALL.forEach((name, holder) -> {
            var block = holder.get();
            if (NucreteBlocks.CTM.contains(name) || NucreteBlocks.CONTINUOUS.contains(name)) {
                // Fusion model — emitted by NucreteFusionModelProvider, so reference it unchecked.
                simpleBlock(block, new ModelFile.UncheckedModelFile(modLoc("block/" + name)));
            } else if (NucreteBlocks.MULTISIDE.contains(name)) {
                simpleBlock(block, models().cubeBottomTop(name,
                        modLoc("block/" + name + "_side"),
                        modLoc("block/" + name + "_bottom"),
                        modLoc("block/" + name + "_top")));
            } else {
                simpleBlock(block, cubeAll(block)); // generates models/block/<name>.json (cube_all)
            }
        });
    }
}
