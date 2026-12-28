package com.mimod.client;

import com.mimod.DefaultModels;
import com.mimod.DragonRealmMod;
import net.fabricmc.fabric.api.client.model.loading.v1.PreparableModelLoadingPlugin;
import net.minecraft.client.render.model.ModelRotation;
import net.minecraft.client.render.model.json.JsonUnbakedModel;
import net.minecraft.client.render.model.json.ModelVariant;
import net.minecraft.client.render.model.json.WeightedUnbakedModel;
import net.minecraft.registry.Registries;
import net.minecraft.resource.ResourceManager;
import net.minecraft.util.Identifier;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import static com.mimod.DragonRealmMod.id;

/** Da al juego los modelos y estados de bloque que no tienen archivo (ver {@link DefaultModels}). */
final class InferredModels {
    private InferredModels() {}

    static void init() {
        PreparableModelLoadingPlugin.register((resources, executor) -> CompletableFuture.supplyAsync(() -> files(resources), executor), (files, context) -> {
            context.resolveModel().register(c -> {
                String path = c.id().getPath();
                if (!c.id().getNamespace().equals(DragonRealmMod.MOD_ID) || files.contains("models/" + path + ".json")) return null;
                String json = DefaultModels.model(path, files::contains);
                if (json == null) return null;
                JsonUnbakedModel model = JsonUnbakedModel.deserialize(json);
                model.id = c.id().toString();
                return model;
            });
            for (Identifier block : Registries.BLOCK.getIds()) {
                if (!block.getNamespace().equals(DragonRealmMod.MOD_ID) || files.contains("blockstates/" + block.getPath() + ".json")) continue;
                context.registerBlockStateResolver(Registries.BLOCK.get(block), c -> DefaultModels.variants(c.block()).forEach(v -> c.setModel(v.state(),
                        new WeightedUnbakedModel(List.of(new ModelVariant(id(v.model()), ModelRotation.get(v.x(), v.y()).getRotation(), false, 1))))));
            }
        });
    }

    /** Archivos del mod que hay de verdad (también los de paquetes de recursos), sin el «mimod:». */
    private static Set<String> files(ResourceManager resources) {
        Set<String> files = new HashSet<>();
        for (String dir : List.of("models", "blockstates", "textures/item", "textures/block"))
            resources.findResources(dir, file -> file.getNamespace().equals(DragonRealmMod.MOD_ID)).keySet().forEach(file -> files.add(file.getPath()));
        return files;
    }
}
