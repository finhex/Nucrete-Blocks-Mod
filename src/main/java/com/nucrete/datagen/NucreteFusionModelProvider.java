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
 * Generates the Fusion-specific files the vanilla model providers can't:
 * <ul>
 *   <li>connecting/random block models (custom {@code fusion:model} loader), and</li>
 *   <li>the {@code <texture>.png.mcmeta} files that tell Fusion each sheet's type/layout.</li>
 * </ul>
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
        for (String name : NucreteBlocks.CTM) {
            tasks.add(DataProvider.saveStable(cache, connectingModel(name), modelPath.json(blockModel(name))));
            tasks.add(DataProvider.saveStable(cache, connectingMeta(), mcmeta(name + "_full")));
        }
        for (String name : NucreteBlocks.CONTINUOUS) {
            tasks.add(DataProvider.saveStable(cache, baseModel(name), modelPath.json(blockModel(name))));
            tasks.add(DataProvider.saveStable(cache, continuousMeta(), mcmeta(name + "_continuous")));
        }
        // vanilla animation metadata for animated textures
        for (String name : NucreteBlocks.ANIMATED) {
            tasks.add(DataProvider.saveStable(cache, animationMeta(), mcmeta(name)));
        }
        for (String name : NucreteBlocks.LAMP) {
            tasks.add(DataProvider.saveStable(cache, animationMeta(), mcmeta(name + "_side")));
        }
        return CompletableFuture.allOf(tasks.toArray(CompletableFuture[]::new));
    }

    @Override
    public String getName() {
        return "Nucrete Fusion Models & Texture Metadata";
    }

    private static ResourceLocation blockModel(String name) {
        return ResourceLocation.fromNamespaceAndPath(Nucrete.MOD_ID, "block/" + name);
    }

    private Path mcmeta(String texture) {
        return assetsRoot.resolve(Nucrete.MOD_ID + "/textures/block/" + texture + ".png.mcmeta");
    }

    private static JsonObject connectingModel(String name) {
        JsonObject model = fusionModel("connecting", name + "_full", name);
        JsonObject same = new JsonObject();
        same.addProperty("type", "is_same_block");
        JsonArray connections = new JsonArray();
        connections.add(same);
        model.add("connections", connections);
        return model;
    }

    private static JsonObject baseModel(String name) {
        return fusionModel("base", name + "_continuous", name);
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

    private static JsonObject connectingMeta() {
        JsonObject fusion = new JsonObject();
        fusion.addProperty("type", "connecting");
        fusion.addProperty("layout", "full");
        return wrap(fusion);
    }

    private static JsonObject animationMeta() {
        JsonObject animation = new JsonObject();
        animation.addProperty("frametime", 4);
        JsonObject root = new JsonObject();
        root.add("animation", animation);   // vanilla animation, not under "fusion"
        return root;
    }

    private static JsonObject continuousMeta() {
        JsonObject fusion = new JsonObject();
        fusion.addProperty("type", "continuous");
        fusion.addProperty("rows", 3);
        fusion.addProperty("columns", 3);
        return wrap(fusion);
    }

    private static JsonObject wrap(JsonObject fusion) {
        JsonObject root = new JsonObject();
        root.add("fusion", fusion);
        return root;
    }
}
