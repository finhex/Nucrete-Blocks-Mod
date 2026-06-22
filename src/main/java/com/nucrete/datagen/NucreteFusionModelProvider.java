package com.nucrete.datagen;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.nucrete.Nucrete;
import com.nucrete.NucreteBlocks;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Generates the Fusion-specific files the vanilla model providers can't: the custom
 * {@code fusion:model} block models and the {@code <texture>.png.mcmeta} files that tell
 * Fusion each texture's type (connecting / continuous / base) and properties.
 *
 * <p>Emission is done the Fusion-native way: {@code "emissive": true} in a texture's
 * {@code fusion} metadata makes that texture render full-bright (works on connecting, base,
 * continuous, ...). It can be combined with vanilla {@code animation} metadata.
 */
public class NucreteFusionModelProvider implements DataProvider {
    private final PackOutput.PathProvider modelPath;
    private final Path assetsRoot;

    public NucreteFusionModelProvider(PackOutput output) {
        this.modelPath = output.createPathProvider(PackOutput.Target.RESOURCE_PACK, "models");
        this.assetsRoot = output.getOutputFolder(PackOutput.Target.RESOURCE_PACK);
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        List<CompletableFuture<?>> tasks = new ArrayList<>();

        // connecting blocks (panels, caution-tape, glow panel, glow core).
        // Emissive ones render full-bright; their non-glowing pixels are near-black so only
        // the bright parts (blue core / blue field) visibly glow.
        for (String name : NucreteBlocks.CTM) {
            if (NucreteBlocks.TWO_LAYER.contains(name)) {
                // connecting yellow body (_full, normal) + connecting white line (_glowline_full, emissive)
                tasks.add(DataProvider.saveStable(cache, glowLineConnectingModel(name), modelPath.json(blockModel(name))));
                tasks.add(DataProvider.saveStable(cache, connectingMeta(false), mcmeta(name + "_full")));
                tasks.add(DataProvider.saveStable(cache, connectingMeta(true), mcmeta(name + "_glowline_full")));
                continue;
            }
            tasks.add(DataProvider.saveStable(cache, connectingModel(name), modelPath.json(blockModel(name))));
            JsonObject meta = NucreteBlocks.SIMPLE_ANIMATED.contains(name)
                    ? simpleAnimMeta()                                            // connecting (simple) + emissive + animation
                    : connectingMeta(NucreteBlocks.EMISSIVE_CONNECTING.contains(name));
            tasks.add(DataProvider.saveStable(cache, meta, mcmeta(name + "_full")));
        }
        // continuous (running-bond) blocks
        for (String name : NucreteBlocks.CONTINUOUS) {
            tasks.add(DataProvider.saveStable(cache, baseModel(name, name + "_continuous"), modelPath.json(blockModel(name))));
            int n = (name.equals("example_redbricks") || name.equals("example_dots")) ? 6 : 3;  // bigger unit -> less repetition
            tasks.add(DataProvider.saveStable(cache,
                    NucreteBlocks.ANIMATED_CONTINUOUS.contains(name) ? continuousAnimMeta(n) : continuousMeta(n),
                    mcmeta(name + "_continuous")));
        }
        // base + glow-overlay blocks (some parts glow; vanilla two-layer model, neoforge_data emissive)
        for (String name : NucreteBlocks.OVERLAY) {
            tasks.add(DataProvider.saveStable(cache, overlayModel(name), modelPath.json(blockModel(name))));
            if (NucreteBlocks.OVERLAY_ANIMATED.contains(name)) {
                tasks.add(DataProvider.saveStable(cache, vanillaAnimMeta(), mcmeta(name + "_glow")));
            }
        }
        // fully-emissive animated blocks (whole block glows + animates)
        for (String name : NucreteBlocks.ANIMATED) {
            tasks.add(DataProvider.saveStable(cache, baseModel(name, name), modelPath.json(blockModel(name))));
            tasks.add(DataProvider.saveStable(cache, baseEmissiveAnimMeta(), mcmeta(name)));
        }
        // lamps: emissive animated sides + a plain top/bottom cover
        for (String name : NucreteBlocks.LAMP) {
            tasks.add(DataProvider.saveStable(cache, lampModel(name), modelPath.json(blockModel(name))));
            tasks.add(DataProvider.saveStable(cache, baseEmissiveAnimMeta(), mcmeta(name + "_side")));
        }
        return CompletableFuture.allOf(tasks.toArray(CompletableFuture[]::new));
    }

    @Override
    public String getName() {
        return "Nucrete Fusion Models & Texture Metadata";
    }

    // ---- models ----
    private static JsonObject connectingModel(String name) {
        JsonObject model = fusionModel("connecting", name + "_full", name);
        JsonObject same = new JsonObject();
        same.addProperty("type", "is_same_block");
        JsonArray connections = new JsonArray();
        connections.add(same);
        model.add("connections", connections);
        return model;
    }

    private static JsonObject baseModel(String name, String allTexture) {
        return fusionModel("base", allTexture, name);
    }

    /**
     * Caution line whose white line glows, with BOTH layers connecting. A Fusion connecting
     * model with two cube elements, each using its own connecting texture:
     *   #base  the connecting yellow sheet (_full), normal-lit
     *   #glow  a connecting white-line sheet (_glowline_full), emissive via its .mcmeta so only it glows
     * Both share the same connection predicate, so the yellow body and the white line each
     * stay seamless across adjacent blocks while the yellow stays normal and the line glows.
     */
    private static JsonObject glowLineConnectingModel(String name) {
        JsonObject model = new JsonObject();
        model.addProperty("loader", "fusion:model");
        model.addProperty("type", "connecting");
        model.addProperty("render_type", "minecraft:cutout");
        JsonObject textures = new JsonObject();
        textures.addProperty("base", "nucrete:block/" + name + "_full");
        textures.addProperty("glow", "nucrete:block/" + name + "_glowline_full");
        textures.addProperty("particle", "nucrete:block/" + name);
        model.add("textures", textures);
        JsonObject same = new JsonObject();
        same.addProperty("type", "is_same_block");
        JsonArray connections = new JsonArray();
        connections.add(same);
        model.add("connections", connections);
        JsonArray elements = new JsonArray();
        elements.add(cube(0, 0, 0, 16, 16, 16, "#base", false, true));    // connecting yellow body (normal lit)
        elements.add(cube(0, 0, 0, 16, 16, 16, "#glow", false, false));   // connecting white line; emissive via .mcmeta
        model.add("elements", elements);
        return model;
    }

    /** Vanilla model: static base on all faces + a slightly-inflated emissive glow overlay (cutout). */
    private static JsonObject overlayModel(String name) {
        JsonObject model = new JsonObject();
        model.addProperty("parent", "minecraft:block/block");
        model.addProperty("render_type", "minecraft:cutout");
        JsonObject textures = new JsonObject();
        textures.addProperty("all", "nucrete:block/" + name);
        textures.addProperty("glow", "nucrete:block/" + name + "_glow");
        textures.addProperty("particle", "nucrete:block/" + name);
        model.add("textures", textures);
        JsonArray elements = new JsonArray();
        elements.add(cube(0, 0, 0, 16, 16, 16, "#all", false, true));    // static base (normal lit)
        elements.add(cube(0, 0, 0, 16, 16, 16, "#glow", true, false));   // emissive glow overlay (same cube, no overhang)
        model.add("elements", elements);
        return model;
    }

    /** A full cube element with one texture on all faces; optionally emissive (neoforge_data) / culled. */
    private static JsonObject cube(double x0, double y0, double z0, double x1, double y1, double z1,
                                   String texture, boolean emissive, boolean cull) {
        JsonObject el = new JsonObject();
        el.add("from", arr(x0, y0, z0));
        el.add("to", arr(x1, y1, z1));
        JsonObject faces = new JsonObject();
        for (String dir : new String[]{"north", "east", "south", "west", "up", "down"}) {
            JsonObject face = new JsonObject();
            face.addProperty("texture", texture);
            if (cull) face.addProperty("cullface", dir);
            if (emissive) {
                JsonObject nd = new JsonObject();
                nd.addProperty("block_light", 15);
                nd.addProperty("sky_light", 15);
                face.add("neoforge_data", nd);
            }
            faces.add(dir, face);
        }
        el.add("faces", faces);
        return el;
    }

    private static JsonArray arr(double... values) {
        JsonArray a = new JsonArray();
        for (double v : values) a.add(v);
        return a;
    }

    private static JsonObject lampModel(String name) {
        JsonObject model = new JsonObject();
        model.addProperty("loader", "fusion:model");
        model.addProperty("type", "base");
        model.addProperty("parent", "minecraft:block/cube_bottom_top");
        JsonObject textures = new JsonObject();
        textures.addProperty("side", "nucrete:block/" + name + "_side");
        textures.addProperty("top", "nucrete:block/" + name + "_top");
        textures.addProperty("bottom", "nucrete:block/" + name + "_top");
        textures.addProperty("particle", "nucrete:block/" + name + "_side");
        model.add("textures", textures);
        return model;
    }

    private static JsonObject fusionModel(String type, String allTexture, String particleTexture) {
        JsonObject model = new JsonObject();
        model.addProperty("loader", "fusion:model");
        model.addProperty("type", type);
        model.addProperty("parent", "minecraft:block/cube_all");
        JsonObject textures = new JsonObject();
        textures.addProperty("all", "nucrete:block/" + allTexture);
        textures.addProperty("particle", "nucrete:block/" + particleTexture);
        model.add("textures", textures);
        return model;
    }

    // ---- texture metadata ----
    private static JsonObject connectingMeta(boolean emissive) {
        JsonObject fusion = new JsonObject();
        fusion.addProperty("type", "connecting");
        fusion.addProperty("layout", "full");
        if (emissive) fusion.addProperty("emissive", true);
        return wrap(fusion);
    }

    private static JsonObject continuousMeta(int n) {
        JsonObject fusion = new JsonObject();
        fusion.addProperty("type", "continuous");
        fusion.addProperty("rows", n);
        fusion.addProperty("columns", n);
        return wrap(fusion);
    }

    /** Continuous + emissive + vanilla animation (a square sheet can be frame-animated). */
    private static JsonObject continuousAnimMeta(int n) {
        JsonObject root = continuousMeta(n);
        root.getAsJsonObject("fusion").addProperty("emissive", true);   // dots glow; near-black bg stays dark
        JsonObject animation = new JsonObject();
        animation.addProperty("frametime", 5);                          // slower twinkle
        root.add("animation", animation);
        return root;
    }

    /** Connecting (simple layout) + emissive + vanilla animation (simple = 64x64 square -> animatable). */
    private static JsonObject simpleAnimMeta() {
        JsonObject fusion = new JsonObject();
        fusion.addProperty("type", "connecting");
        fusion.addProperty("layout", "simple");
        fusion.addProperty("emissive", true);
        JsonObject root = wrap(fusion);
        JsonObject animation = new JsonObject();
        animation.addProperty("frametime", 3);
        root.add("animation", animation);
        return root;
    }

    /** Plain vanilla animation only (for glow-overlay layers). */
    private static JsonObject vanillaAnimMeta() {
        JsonObject animation = new JsonObject();
        animation.addProperty("frametime", 3);
        JsonObject root = new JsonObject();
        root.add("animation", animation);
        return root;
    }

    /** Fusion base + emissive (full-bright) combined with vanilla animation. */
    private static JsonObject baseEmissiveAnimMeta() {
        JsonObject fusion = new JsonObject();
        fusion.addProperty("type", "base");
        fusion.addProperty("emissive", true);
        JsonObject animation = new JsonObject();
        animation.addProperty("frametime", 4);
        JsonObject root = new JsonObject();
        root.add("fusion", fusion);
        root.add("animation", animation);
        return root;
    }

    private static JsonObject wrap(JsonObject fusion) {
        JsonObject root = new JsonObject();
        root.add("fusion", fusion);
        return root;
    }

    private static ResourceLocation blockModel(String name) {
        return ResourceLocation.fromNamespaceAndPath(Nucrete.MOD_ID, "block/" + name);
    }

    private Path mcmeta(String texture) {
        return assetsRoot.resolve(Nucrete.MOD_ID + "/textures/block/" + texture + ".png.mcmeta");
    }
}
