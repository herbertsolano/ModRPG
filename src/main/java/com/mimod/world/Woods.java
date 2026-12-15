package com.mimod.world;

import com.mimod.DragonRealmMod;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.registry.CompostingChanceRegistry;
import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;
import net.fabricmc.fabric.api.registry.StrippableBlockRegistry;
import net.minecraft.block.*;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;
import net.minecraft.world.biome.BiomeKeys;
import net.minecraft.world.gen.GenerationStep;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Maderas nuevas: secuoya, sauce, baobab y jacarandá, cada una con su juego completo de bloques y su árbol. */
public final class Woods {
    private Woods() {}

    public enum Wood {
        REDWOOD("redwood", MapColor.TERRACOTTA_RED),
        WILLOW("willow", MapColor.PALE_GREEN),
        BAOBAB("baobab", MapColor.TERRACOTTA_ORANGE),
        JACARANDA("jacaranda", MapColor.PURPLE),
        DRAGONWOOD("dragonwood", MapColor.DARK_RED, 6, Blocks.END_STONE),
        SCULKWOOD("sculkwood", MapColor.CYAN, 9, Blocks.SCULK, Blocks.DEEPSLATE, Blocks.TUFF),
        CORALWOOD("coralwood", MapColor.PINK, 4, Blocks.SAND, Blocks.GRAVEL, Blocks.STONE, Blocks.CALCITE, Blocks.MUD);

        public final String id;
        public final Block log, strippedLog, planks, stairs, slab, fence, fenceGate, door, trapdoor, leaves, sapling;

        Wood(String id, MapColor color) {
            this(id, color, 0);
        }

        /** light: luz de las hojas; soil: suelos extra donde arraiga el brote (los de otras dimensiones). */
        Wood(String id, MapColor color, int light, Block... soil) {
            this.id = id;
            SaplingGenerator generator = new SaplingGenerator("mimod_" + id, Optional.empty(),
                    Optional.of(RegistryKey.of(RegistryKeys.CONFIGURED_FEATURE, Identifier.of(DragonRealmMod.MOD_ID, id + "_tree"))), Optional.empty());
            log = block(id + "_log", new PillarBlock(AbstractBlock.Settings.copy(Blocks.OAK_LOG).mapColor(color)));
            strippedLog = block("stripped_" + id + "_log", new PillarBlock(AbstractBlock.Settings.copy(Blocks.STRIPPED_OAK_LOG).mapColor(color)));
            planks = block(id + "_planks", new Block(AbstractBlock.Settings.copy(Blocks.OAK_PLANKS).mapColor(color)));
            stairs = block(id + "_stairs", new StairsBlock(planks.getDefaultState(), AbstractBlock.Settings.copy(planks)));
            slab = block(id + "_slab", new SlabBlock(AbstractBlock.Settings.copy(planks)));
            fence = block(id + "_fence", new FenceBlock(AbstractBlock.Settings.copy(planks)));
            fenceGate = block(id + "_fence_gate", new FenceGateBlock(WoodType.OAK, AbstractBlock.Settings.copy(planks)));
            door = block(id + "_door", new DoorBlock(BlockSetType.OAK, AbstractBlock.Settings.copy(Blocks.OAK_DOOR).mapColor(color)));
            trapdoor = block(id + "_trapdoor", new TrapdoorBlock(BlockSetType.OAK, AbstractBlock.Settings.copy(Blocks.OAK_TRAPDOOR).mapColor(color)));
            leaves = block(id + "_leaves", new LeavesBlock(AbstractBlock.Settings.copy(Blocks.OAK_LEAVES).luminance(s -> light)));
            sapling = block(id + "_sapling", new Sapling(generator, AbstractBlock.Settings.copy(Blocks.OAK_SAPLING).luminance(s -> light / 2), soil));
        }

        public List<Block> blocks() {
            return List.of(log, strippedLog, planks, stairs, slab, fence, fenceGate, door, trapdoor, leaves, sapling);
        }
    }

    /** Brote que también arraiga en el suelo de su dimensión (piedra del End, sculk, arena del fondo marino…). */
    public static class Sapling extends SaplingBlock {
        private final List<Block> soil;

        public Sapling(net.minecraft.block.SaplingGenerator generator, Settings settings, Block... soil) {
            super(generator, settings);
            this.soil = List.of(soil);
        }

        @Override
        protected boolean canPlantOnTop(BlockState floor, net.minecraft.world.BlockView world, net.minecraft.util.math.BlockPos pos) {
            return super.canPlantOnTop(floor, world, pos) || soil.stream().anyMatch(floor::isOf);
        }
    }

    private static Block block(String name, Block block) {
        Identifier id = Identifier.of(DragonRealmMod.MOD_ID, name);
        Registry.register(Registries.BLOCK, id, block);
        Registry.register(Registries.ITEM, id, new BlockItem(block, new Item.Settings()));
        return block;
    }

    public static List<Item> items() {
        List<Item> list = new ArrayList<>();
        for (Wood w : Wood.values()) for (Block b : w.blocks()) list.add(b.asItem());
        return list;
    }

    /** Bloques que el cliente pinta con recorte (puertas, trampillas, hojas y brotes). */
    public static List<Block> cutout() {
        List<Block> list = new ArrayList<>();
        for (Wood w : Wood.values()) list.addAll(List.of(w.door, w.trapdoor, w.leaves, w.sapling));
        return list;
    }

    private static void trees(String feature, net.minecraft.registry.RegistryKey<net.minecraft.world.biome.Biome>... biomes) {
        BiomeModifications.addFeature(BiomeSelectors.includeByKey(biomes), GenerationStep.Feature.VEGETAL_DECORATION,
                RegistryKey.of(RegistryKeys.PLACED_FEATURE, Identifier.of(DragonRealmMod.MOD_ID, feature)));
    }

    private static RegistryKey<net.minecraft.world.biome.Biome> biome(String id) {
        return RegistryKey.of(RegistryKeys.BIOME, Identifier.of(DragonRealmMod.MOD_ID, id));
    }

    public static void init() {
        FlammableBlockRegistry fire = FlammableBlockRegistry.getDefaultInstance();
        for (Wood w : Wood.values()) {
            StrippableBlockRegistry.register(w.log, w.strippedLog);
            for (Block b : List.of(w.log, w.strippedLog)) fire.add(b, 5, 5);
            for (Block b : List.of(w.planks, w.stairs, w.slab, w.fence, w.fenceGate)) fire.add(b, 5, 20);
            fire.add(w.leaves, 30, 60);
            CompostingChanceRegistry.INSTANCE.add(w.leaves, 0.3F);
            CompostingChanceRegistry.INSTANCE.add(w.sapling, 0.3F);
        }
        trees("redwood_trees", BiomeKeys.OLD_GROWTH_SPRUCE_TAIGA, BiomeKeys.OLD_GROWTH_PINE_TAIGA, BiomeKeys.TAIGA);
        trees("willow_trees", BiomeKeys.SWAMP, BiomeKeys.RIVER);
        trees("baobab_trees", BiomeKeys.SAVANNA, BiomeKeys.SAVANNA_PLATEAU);
        trees("jacaranda_trees", BiomeKeys.MEADOW, BiomeKeys.FLOWER_FOREST, BiomeKeys.PLAINS);
        trees("dragonwood_trees", biome("dragon_highlands"));
        trees("sculkwood_trees", biome("echo_hollows"), biome("sculk_caverns"), biome("silent_depths"));
        trees("coralwood_trees", biome("coral_depths"), biome("abyssal_trench"));
    }
}
