package com.nucrete;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

/**
 * Nucrete Blocks — a NeoForge 1.21.1 port of Chisel 2's "nucrete" (Structural Concrete) block set.
 *
 * <p>The original was a single block with 16 metadata variants (8 dark + 8 light). Modern Minecraft
 * has no block metadata, so each variant is registered as its own block. Connected and randomised
 * textures are provided by the Fusion mod via resource-pack JSON (see assets/.../textures + models).
 */
@Mod(Nucrete.MOD_ID)
public class Nucrete {
    public static final String MOD_ID = "nucrete";

    public Nucrete(IEventBus modBus, ModContainer container) {
        NucreteBlocks.BLOCKS.register(modBus);
        NucreteBlocks.ITEMS.register(modBus);
        NucreteBlocks.CREATIVE_TABS.register(modBus);
    }
}
