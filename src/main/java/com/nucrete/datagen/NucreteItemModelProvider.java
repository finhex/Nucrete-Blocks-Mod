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
            if (name.startsWith("example_yellowtape")) {
                // caution blocks: flat cube_all icon (the in-world Fusion connecting model
                // renders wrong in hand/inventory). The icon texture shows the line/grid/core.
                withExistingParent(name, mcLoc("block/cube_all")).texture("all", modLoc("block/" + name));
            } else if (NucreteBlocks.EXAMPLE_NAMES.contains(name)) {
                // hand item = the real in-world model (emissive / animated / connecting / 3D / directional)
                getBuilder(name).parent(new ModelFile.UncheckedModelFile(modLoc("block/" + name)));
            } else {
                withExistingParent(name, mcLoc("block/cube_all")).texture("all", modLoc("block/" + name));
            }
        });
    }
}
