package com.nucrete.datagen;

import com.nucrete.Nucrete;
import com.nucrete.NucreteBlocks;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.common.data.LanguageProvider;

public class NucreteLanguageProvider extends LanguageProvider {
    public NucreteLanguageProvider(PackOutput output) {
        super(output, Nucrete.MOD_ID, "en_us");
    }

    @Override
    protected void addTranslations() {
        add("itemGroup.nucrete", "Nucrete Blocks");
        add("itemGroup.nucrete_examples", "Nucrete Examples");
        NucreteBlocks.ALL.forEach((name, holder) -> add(holder.get(), NucreteBlocks.DISPLAY_NAMES.get(name)));
    }
}
