package com.nucrete.datagen;

import com.nucrete.Nucrete;
import com.nucrete.NucreteBlocks;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.client.model.generators.ItemModelProvider;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

/**
 * Item models. Every block uses a plain {@code cube_all} with the single 16x16 base texture, so
 * inventory icons stay clean even for connecting/random blocks (whose world model is a Fusion model).
 */
public class NucreteItemModelProvider extends ItemModelProvider {
    public NucreteItemModelProvider(PackOutput output, ExistingFileHelper existingFileHelper) {
        super(output, Nucrete.MOD_ID, existingFileHelper);
    }

    @Override
    protected void registerModels() {
        NucreteBlocks.ALL.keySet().forEach(name -> {
            if (NucreteBlocks.MULTISIDE.contains(name) || NucreteBlocks.LAMP.contains(name)
                    || NucreteBlocks.DIRECTIONAL.contains(name)) {
                // show the real 3D block model in the inventory
                getBuilder(name).parent(new ModelFile.UncheckedModelFile(modLoc("block/" + name)));
            } else {
                withExistingParent(name, mcLoc("block/cube_all")).texture("all", modLoc("block/" + name));
            }
        });
    }
}
