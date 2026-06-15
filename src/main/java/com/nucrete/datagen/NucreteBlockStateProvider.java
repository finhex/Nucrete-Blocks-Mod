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
            if (NucreteBlocks.CTM.contains(name) || NucreteBlocks.CONTINUOUS.contains(name)
                    || NucreteBlocks.ANIMATED.contains(name) || NucreteBlocks.LAMP.contains(name)
                    || NucreteBlocks.OVERLAY.contains(name)) {
                // custom model — emitted by NucreteFusionModelProvider, so reference it unchecked.
                simpleBlock(block, new ModelFile.UncheckedModelFile(modLoc("block/" + name)));
            } else if (NucreteBlocks.DIRECTIONAL_H.contains(name)) {
                // horizontal-only (4-side) directional; reuses the directional textures
                horizontalBlock(block, models().orientable(name,
                        modLoc("block/example_directional_side"),
                        modLoc("block/example_directional_front"),
                        modLoc("block/example_directional_top")));
            } else if (NucreteBlocks.MULTISIDE.contains(name)) {
                simpleBlock(block, models().cubeBottomTop(name,
                        modLoc("block/" + name + "_side"),
                        modLoc("block/" + name + "_bottom"),
                        modLoc("block/" + name + "_top")));
            } else if (NucreteBlocks.DIRECTIONAL.contains(name)) {
                // faces any of the 6 placed directions (front/side/top), rotated by FACING
                directionalBlock(block, models().orientable(name,
                        modLoc("block/" + name + "_side"),
                        modLoc("block/" + name + "_front"),
                        modLoc("block/" + name + "_top")));
            } else {
                simpleBlock(block, cubeAll(block)); // plain or animated cube_all
            }
        });
    }
}
