package com.nucrete;

import com.nucrete.block.FacingBlock;
import com.nucrete.block.HorizontalFacingBlock;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Registry for all nucrete blocks.
 *
 * <p>Block characteristics are ported faithfully from Chisel 2 (GTNH 2.16.15):
 * <ul>
 *   <li>Material {@code rock} -> requires a pickaxe, opaque full cube.</li>
 *   <li>{@code setHardness(5.0F)} -> {@code .strength(5.0F, ...)} (same destroy speed).</li>
 *   <li>{@code setResistance(10.0F)} in 1.7.10 yields an effective blast resistance of
 *       {@code 10 * 3 / 5 = 6.0} (identical to vanilla stone), so the faithful modern value is 6.0F.</li>
 *   <li>Stone step/break sounds.</li>
 * </ul>
 */
public final class NucreteBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Nucrete.MOD_ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Nucrete.MOD_ID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Nucrete.MOD_ID);

    /** Registered in creative-tab / Chisel-metadata order. */
    public static final Map<String, DeferredBlock<Block>> ALL = new LinkedHashMap<>();
    public static final List<DeferredItem<BlockItem>> ITEM_LIST = new ArrayList<>();

    /** Variants whose textures connect (Fusion {@code connecting} / {@code full}). */
    public static final Set<String> CTM = Set.of(
            "darkpanel", "darkpanel2", "darkstripes", "lightpanel", "lightpanel2", "lightstripe",
            "example_connecting", "example_glow_core", "example_glow_panel", "example_glow_core_anim",
            "example_yellowtape", "example_yellowtape_glow",
            "example_yellowtape_vertical", "example_yellowtape_vertical_glow",
            "example_yellowtape_grid", "example_yellowtape_grid_glow",
            "example_yellowtape_core", "example_yellowtape_core_glow");
    /** Connecting blocks using the SIMPLE (4x4, square) layout so they can ALSO be animated + emissive. */
    public static final Set<String> SIMPLE_ANIMATED = Set.of("example_glow_core_anim");
    /** Connecting block = a connecting yellow body + a connecting emissive white overlay (only the white glows). */
    public static final Set<String> TWO_LAYER = Set.of(
            "example_yellowtape_glow", "example_yellowtape_vertical_glow",
            "example_yellowtape_grid_glow", "example_yellowtape_core_glow");
    /** Variants using a 3x3 continuous (running-bond) sheet (Fusion {@code continuous}). */
    public static final Set<String> CONTINUOUS = Set.of(
            "darktiles", "lighttiles", "example_bricks", "example_redbricks", "example_dots");
    /** Continuous blocks whose sheet is also vanilla-animated (+ emissive). */
    public static final Set<String> ANIMATED_CONTINUOUS = Set.of("example_dots");
    /** Blocks rendered as a static base + a glow overlay layer (only the overlay glows; base is normal). */
    public static final Set<String> OVERLAY = Set.of(
            "example_embers", "example_glow_red", "example_redvein");
    /** Overlay blocks whose glow layer is animated. */
    public static final Set<String> OVERLAY_ANIMATED = Set.of(
            "example_embers", "example_redvein");
    /** Horizontal-only (4-side) directional blocks. */
    public static final Set<String> DIRECTIONAL_H = Set.of("example_directional_h");
    /** Blocks with different top/side/bottom faces (vanilla {@code cube_bottom_top} model). */
    public static final Set<String> MULTISIDE = Set.of("example_machine");
    /** Blocks that face the direction they're placed ({@link DirectionalBlock}). */
    public static final Set<String> DIRECTIONAL = Set.of("example_directional");
    /** Blocks with a vanilla-animated all-faces texture (fully emissive). */
    public static final Set<String> ANIMATED = Set.of(
            "example_animated", "example_white_lines", "example_rainbow_lines");
    /** Animated-side lamps with a separate top texture (emissive). */
    public static final Set<String> LAMP = Set.of("example_lamp", "example_lamp2");
    /** Creative-only example blocks: shown in a separate tab, no recipes / not in the nucrete tag. */
    public static final Set<String> EXAMPLE_NAMES = Set.of(
            "example_connecting", "example_bricks", "example_machine",
            "example_directional", "example_directional_h", "example_glow_core", "example_glow_panel",
            "example_animated", "example_lamp", "example_lamp2",
            "example_embers", "example_glow_red", "example_redvein", "example_redbricks",
            "example_white_lines", "example_rainbow_lines", "example_glow_core_anim", "example_dots",
            "example_yellowtape", "example_yellowtape_glow",
            "example_yellowtape_vertical", "example_yellowtape_vertical_glow",
            "example_yellowtape_grid", "example_yellowtape_grid_glow",
            "example_yellowtape_core", "example_yellowtape_core_glow");
    /** Connecting blocks rendered emissive. Non-glowing parts are near-black so only the bright bits glow. */
    public static final Set<String> EMISSIVE_CONNECTING =
            Set.of("example_glow_panel", "example_glow_core");

    /** Item tag holding all nucrete blocks — used as the stonecutter ingredient (the "chisel"). */
    public static final TagKey<Item> NUCRETE_ITEM =
            ItemTags.create(ResourceLocation.fromNamespaceAndPath(Nucrete.MOD_ID, "nucrete"));

    /** Display names (faithful to Chisel 2's lang, disambiguated where Chisel reused "Tiles"). */
    public static final Map<String, String> DISPLAY_NAMES = Map.ofEntries(
            Map.entry("darkbreezeblock", "Dark Concrete Breezeblocks"),
            Map.entry("darkpanel", "Dark Concrete Panel"),
            Map.entry("darkpanel2", "Dark Concrete Panel II"),
            Map.entry("darksmooth", "Dark Smooth Concrete"),
            Map.entry("darkstamped", "Dark Stamped Concrete"),
            Map.entry("darkstrip", "Dark Concrete Strip"),
            Map.entry("darkstripes", "Dark Concrete Caution Tape"),
            Map.entry("darktiles", "Dark Concrete Tiles"),
            Map.entry("lightbreezeblocks", "Light Concrete Breezeblocks"),
            Map.entry("lightpanel", "Light Concrete Panel"),
            Map.entry("lightpanel2", "Light Concrete Panel II"),
            Map.entry("lightsmooth", "Light Smooth Concrete"),
            Map.entry("lightstamped", "Light Stamped Concrete"),
            Map.entry("lightstrip", "Light Concrete Strip"),
            Map.entry("lightstripe", "Light Concrete Caution Tape"),
            Map.entry("lighttiles", "Light Concrete Tiles"),
            Map.entry("example_connecting", "[Example] Connecting Panel"),
            Map.entry("example_bricks", "[Example] Continuous Bricks"),
            Map.entry("example_machine", "[Example] Multi-side Machine"),
            Map.entry("example_directional", "[Example] Directional Block"),
            Map.entry("example_glow_core", "[Example] Glowing Blue Core"),
            Map.entry("example_glow_panel", "[Example] Glowing Panel"),
            Map.entry("example_animated", "[Example] Animated Block"),
            Map.entry("example_lamp", "[Example] Animated Lamp"),
            Map.entry("example_lamp2", "[Example] Water Lamp"),
            Map.entry("example_directional_h", "[Example] Directional Block (sides)"),
            Map.entry("example_embers", "[Example] Embers (animated glow)"),
            Map.entry("example_glow_red", "[Example] Glowing Red"),
            Map.entry("example_redvein", "[Example] Red Veins (animated glow)"),
            Map.entry("example_redbricks", "[Example] Red Bricks"),
            Map.entry("example_white_lines", "[Example] White Lines"),
            Map.entry("example_rainbow_lines", "[Example] Rainbow Lines"),
            Map.entry("example_glow_core_anim", "[Example] Glowing Core (animated)"),
            Map.entry("example_dots", "[Example] Twinkling Dots"),
            Map.entry("example_yellowtape", "[Example] Caution Line (horizontal)"),
            Map.entry("example_yellowtape_glow", "[Example] Caution Line (horizontal, glowing)"),
            Map.entry("example_yellowtape_vertical", "[Example] Caution Line (vertical)"),
            Map.entry("example_yellowtape_vertical_glow", "[Example] Caution Line (vertical, glowing)"),
            Map.entry("example_yellowtape_grid", "[Example] Caution Grid"),
            Map.entry("example_yellowtape_grid_glow", "[Example] Caution Grid (glowing seams)"),
            Map.entry("example_yellowtape_core", "[Example] Caution Core (white square)"),
            Map.entry("example_yellowtape_core_glow", "[Example] Caution Core (glowing square)"));

    // Dark variants (Chisel meta 0-7)
    public static final DeferredBlock<Block> DARK_BREEZEBLOCK = rock("darkbreezeblock", MapColor.COLOR_GRAY);
    public static final DeferredBlock<Block> DARK_PANEL       = rock("darkpanel", MapColor.COLOR_GRAY);
    public static final DeferredBlock<Block> DARK_PANEL_2     = rock("darkpanel2", MapColor.COLOR_GRAY);
    public static final DeferredBlock<Block> DARK_SMOOTH      = rock("darksmooth", MapColor.COLOR_GRAY);
    public static final DeferredBlock<Block> DARK_STAMPED     = rock("darkstamped", MapColor.COLOR_GRAY);
    public static final DeferredBlock<Block> DARK_STRIP       = rock("darkstrip", MapColor.COLOR_GRAY);
    public static final DeferredBlock<Block> DARK_STRIPES     = rock("darkstripes", MapColor.COLOR_GRAY);
    public static final DeferredBlock<Block> DARK_TILES       = rock("darktiles", MapColor.COLOR_GRAY);

    // Light variants (Chisel meta 8-15)
    public static final DeferredBlock<Block> LIGHT_BREEZEBLOCKS = rock("lightbreezeblocks", MapColor.STONE);
    public static final DeferredBlock<Block> LIGHT_PANEL        = rock("lightpanel", MapColor.STONE);
    public static final DeferredBlock<Block> LIGHT_PANEL_2      = rock("lightpanel2", MapColor.STONE);
    public static final DeferredBlock<Block> LIGHT_SMOOTH       = rock("lightsmooth", MapColor.STONE);
    public static final DeferredBlock<Block> LIGHT_STAMPED      = rock("lightstamped", MapColor.STONE);
    public static final DeferredBlock<Block> LIGHT_STRIP        = rock("lightstrip", MapColor.STONE);
    public static final DeferredBlock<Block> LIGHT_STRIPE       = rock("lightstripe", MapColor.STONE);
    public static final DeferredBlock<Block> LIGHT_TILES        = rock("lighttiles", MapColor.STONE);

    // Creative-only EXAMPLE blocks — registered so you can look at each texture type in-game.
    public static final DeferredBlock<Block> EXAMPLE_CONNECTING = rock("example_connecting", MapColor.COLOR_BLUE);
    public static final DeferredBlock<Block> EXAMPLE_BRICKS     = rock("example_bricks", MapColor.COLOR_RED);
    public static final DeferredBlock<Block> EXAMPLE_MACHINE    = rock("example_machine", MapColor.METAL);
    public static final DeferredBlock<Block> EXAMPLE_DIRECTIONAL = directional("example_directional", MapColor.METAL);
    // Emission is purely visual (Fusion emissive textures render full-bright); no world light added.
    public static final DeferredBlock<Block> EXAMPLE_GLOW_CORE   = rock("example_glow_core", MapColor.COLOR_BLUE);
    public static final DeferredBlock<Block> EXAMPLE_GLOW_PANEL  = rock("example_glow_panel", MapColor.COLOR_LIGHT_BLUE);
    public static final DeferredBlock<Block> EXAMPLE_ANIMATED    = rock("example_animated", MapColor.COLOR_CYAN);
    public static final DeferredBlock<Block> EXAMPLE_LAMP        = rock("example_lamp", MapColor.COLOR_ORANGE);
    public static final DeferredBlock<Block> EXAMPLE_LAMP2       = rock("example_lamp2", MapColor.COLOR_LIGHT_BLUE);
    public static final DeferredBlock<Block> EXAMPLE_DIRECTIONAL_H = directionalH("example_directional_h", MapColor.METAL);
    public static final DeferredBlock<Block> EXAMPLE_EMBERS      = rock("example_embers", MapColor.COLOR_RED);
    public static final DeferredBlock<Block> EXAMPLE_GLOW_RED    = rock("example_glow_red", MapColor.COLOR_RED);
    public static final DeferredBlock<Block> EXAMPLE_REDVEIN     = rock("example_redvein", MapColor.COLOR_RED);
    public static final DeferredBlock<Block> EXAMPLE_REDBRICKS   = rock("example_redbricks", MapColor.COLOR_RED);
    public static final DeferredBlock<Block> EXAMPLE_WHITE_LINES  = rock("example_white_lines", MapColor.SNOW);
    public static final DeferredBlock<Block> EXAMPLE_RAINBOW_LINES = rock("example_rainbow_lines", MapColor.COLOR_PURPLE);
    public static final DeferredBlock<Block> EXAMPLE_GLOW_CORE_ANIM = rock("example_glow_core_anim", MapColor.COLOR_BLUE);
    public static final DeferredBlock<Block> EXAMPLE_DOTS         = rock("example_dots", MapColor.COLOR_BLACK);
    public static final DeferredBlock<Block> EXAMPLE_YELLOWTAPE   = rock("example_yellowtape", MapColor.COLOR_YELLOW);
    public static final DeferredBlock<Block> EXAMPLE_YELLOWTAPE_GLOW = rock("example_yellowtape_glow", MapColor.COLOR_YELLOW);
    public static final DeferredBlock<Block> EXAMPLE_YELLOWTAPE_VERTICAL = rock("example_yellowtape_vertical", MapColor.COLOR_YELLOW);
    public static final DeferredBlock<Block> EXAMPLE_YELLOWTAPE_VERTICAL_GLOW = rock("example_yellowtape_vertical_glow", MapColor.COLOR_YELLOW);
    public static final DeferredBlock<Block> EXAMPLE_YELLOWTAPE_GRID = rock("example_yellowtape_grid", MapColor.COLOR_YELLOW);
    public static final DeferredBlock<Block> EXAMPLE_YELLOWTAPE_GRID_GLOW = rock("example_yellowtape_grid_glow", MapColor.COLOR_YELLOW);
    public static final DeferredBlock<Block> EXAMPLE_YELLOWTAPE_CORE = rock("example_yellowtape_core", MapColor.COLOR_YELLOW);
    public static final DeferredBlock<Block> EXAMPLE_YELLOWTAPE_CORE_GLOW = rock("example_yellowtape_core_glow", MapColor.COLOR_YELLOW);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = CREATIVE_TABS.register(
            "nucrete",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.nucrete"))
                    .icon(() -> new ItemStack(LIGHT_PANEL.get()))
                    .displayItems((params, output) -> ALL.forEach((name, block) -> {
                        if (!EXAMPLE_NAMES.contains(name)) output.accept(block.get());
                    }))
                    .build());

    /** Separate creative tab holding only the example blocks (purely to look at). */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> EXAMPLES_TAB = CREATIVE_TABS.register(
            "nucrete_examples",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.nucrete_examples"))
                    .icon(() -> new ItemStack(EXAMPLE_BRICKS.get()))
                    .displayItems((params, output) -> ALL.forEach((name, block) -> {
                        if (EXAMPLE_NAMES.contains(name)) output.accept(block.get());
                    }))
                    .build());

    private NucreteBlocks() {}

    /** Shared stone-like properties: hardness 5.0 / blast resistance 6.0 (== Chisel), pickaxe, stone sounds. */
    private static BlockBehaviour.Properties props(MapColor color) {
        return BlockBehaviour.Properties.of()
                .mapColor(color)
                .strength(5.0F, 6.0F)
                .requiresCorrectToolForDrops()
                .sound(SoundType.STONE);
    }

    /** Registers a block + its simple block item, in order. */
    private static DeferredBlock<Block> register(String name, Supplier<Block> supplier) {
        DeferredBlock<Block> block = BLOCKS.register(name, supplier);
        DeferredItem<BlockItem> item = ITEMS.registerSimpleBlockItem(name, block);
        ALL.put(name, block);
        ITEM_LIST.add(item);
        return block;
    }

    private static DeferredBlock<Block> rock(String name, MapColor color) {
        return register(name, () -> new Block(props(color)));
    }

    /** Block that faces (all 6 directions) the way it was placed. */
    private static DeferredBlock<Block> directional(String name, MapColor color) {
        return register(name, () -> new FacingBlock(props(color)));
    }

    /** Block that faces only horizontally (4 sides). */
    private static DeferredBlock<Block> directionalH(String name, MapColor color) {
        return register(name, () -> new HorizontalFacingBlock(props(color)));
    }
}
