package com.mimod.world;

import com.mimod.mixin.StructurePoolAccessor;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.structure.pool.StructurePool;
import net.minecraft.structure.pool.StructurePoolElement;
import net.minecraft.util.Identifier;

import java.util.List;

/** Añade a las aldeas de Minecraft una plaza con fuente, un mercado y una taberna (plantillas mimod:village/<bioma>/<pieza>,
 *  de gen_structures.py) metiéndolas en los pools de casas de cada bioma al arrancar el servidor. */
public final class VillagePieces {
    private VillagePieces() {}

    public static final List<String> BIOMES = List.of("plains", "desert", "savanna", "snowy", "taiga");
    public static final List<String> PIECES = List.of("fountain", "market", "tavern");
    public static final int WEIGHT = 2;

    public static void init() {
        ServerLifecycleEvents.SERVER_STARTING.register(server -> addAll(server.getRegistryManager()));
    }

    public static int addAll(DynamicRegistryManager registries) {
        var pools = registries.get(RegistryKeys.TEMPLATE_POOL);
        int added = 0;
        for (String biome : BIOMES) {
            StructurePool pool = pools.get(Identifier.ofVanilla("village/" + biome + "/houses"));
            if (pool == null) continue;
            var elements = ((StructurePoolAccessor) pool).mimod$getElements();
            for (String piece : PIECES) {
                String id = "mimod:village/" + biome + "/" + piece;
                if (elements.stream().anyMatch(e -> e.toString().contains(id))) continue;
                StructurePoolElement element = StructurePoolElement.ofSingle(id).apply(StructurePool.Projection.RIGID);
                for (int i = 0; i < WEIGHT; i++) elements.add(element);
                added++;
            }
        }
        return added;
    }

    /** Cuántas piezas nuestras hay ya en el pool de casas del bioma. */
    public static long count(DynamicRegistryManager registries, String biome) {
        StructurePool pool = registries.get(RegistryKeys.TEMPLATE_POOL).get(Identifier.ofVanilla("village/" + biome + "/houses"));
        return pool == null ? 0 : ((StructurePoolAccessor) pool).mimod$getElements().stream().filter(e -> e.toString().contains("mimod:village/")).count();
    }
}
