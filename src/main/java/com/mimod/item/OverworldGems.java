package com.mimod.item;

import com.mimod.DragonRealmMod;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectionContext;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBiomeTags;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.ExperienceDroppingBlock;
import net.minecraft.block.MapColor;
import net.minecraft.item.ArmorMaterial;
import net.minecraft.item.AxeItem;
import net.minecraft.item.BlockItem;
import net.minecraft.item.HoeItem;
import net.minecraft.item.Item;
import net.minecraft.item.PickaxeItem;
import net.minecraft.item.ShovelItem;
import net.minecraft.item.SwordItem;
import net.minecraft.item.ToolMaterial;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.BiomeTags;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;
import net.minecraft.util.math.intprovider.UniformIntProvider;
import net.minecraft.world.biome.BiomeKeys;
import net.minecraft.world.gen.GenerationStep;

/**
 * Menas nuevas del mundo normal (entre diamante y netherita), cada una en sus biomas:
 * jade (selvas, bosques y cuevas frondosas), ópalo (océanos, nieve y montañas) y granate (desiertos, badlands y sabanas).
 * Cada gema trae mena (piedra y pizarra), bloque, armadura con bonus de set, espada y herramientas (y en OreWeapons daga, lanza y guadaña).
 */
public final class OverworldGems {
    private OverworldGems() {}

    public enum Gem {
        JADE("jade", ModToolMaterials.JADE, MapColor.EMERALD_GREEN, 2.0F, 0.0F,
                c -> c.hasTag(BiomeTags.IS_JUNGLE) || c.hasTag(BiomeTags.IS_FOREST) || c.getBiomeKey().equals(BiomeKeys.LUSH_CAVES)),
        OPAL("opal", ModToolMaterials.OPAL, MapColor.WHITE, 2.0F, 0.0F,
                c -> c.hasTag(BiomeTags.IS_OCEAN) || c.hasTag(BiomeTags.IS_MOUNTAIN) || c.hasTag(ConventionalBiomeTags.IS_SNOWY)),
        GARNET("garnet", ModToolMaterials.GARNET, MapColor.DARK_RED, 2.5F, 0.05F,
                c -> c.hasTag(BiomeTags.IS_BADLANDS) || c.hasTag(BiomeTags.IS_SAVANNA) || c.getBiomeKey().equals(BiomeKeys.DESERT));

        public final String id;
        public final ToolMaterial tool;
        public final Item gem;
        public final Block ore, deepslateOre, block;
        public final RegistryEntry<ArmorMaterial> armorMaterial;
        public final List<Item> armor;
        /** Espada, pico, hacha, pala y azada. */
        public final List<Item> tools;
        private final Predicate<BiomeSelectionContext> biomes;

        Gem(String id, ToolMaterial tool, MapColor color, float toughness, float knockback, Predicate<BiomeSelectionContext> biomes) {
            this.id = id;
            this.tool = tool;
            this.biomes = biomes;
            gem = item(id, new Item(new Item.Settings().rarity(Rarity.UNCOMMON)));
            ore = block(id + "_ore", new ExperienceDroppingBlock(UniformIntProvider.create(3, 7),
                    AbstractBlock.Settings.copy(Blocks.DIAMOND_ORE).mapColor(color)));
            deepslateOre = block("deepslate_" + id + "_ore", new ExperienceDroppingBlock(UniformIntProvider.create(3, 7),
                    AbstractBlock.Settings.copy(Blocks.DEEPSLATE_DIAMOND_ORE).mapColor(color)));
            block = block(id + "_block", new Block(AbstractBlock.Settings.copy(Blocks.DIAMOND_BLOCK).mapColor(color)));
            armorMaterial = ModItems.gemMaterial(id, gem, 15, toughness, knockback);
            armor = ModItems.gemArmor(id, armorMaterial, 34, Rarity.UNCOMMON, false);
            tools = List.of(
                    item(id + "_sword", new SwordItem(tool, new Item.Settings().attributeModifiers(SwordItem.createAttributeModifiers(tool, 3, -2.4F)))),
                    item(id + "_pickaxe", new PickaxeItem(tool, new Item.Settings().attributeModifiers(PickaxeItem.createAttributeModifiers(tool, 1.0F, -2.8F)))),
                    item(id + "_axe", new AxeItem(tool, new Item.Settings().attributeModifiers(AxeItem.createAttributeModifiers(tool, 5.0F, -3.0F)))),
                    item(id + "_shovel", new ShovelItem(tool, new Item.Settings().attributeModifiers(ShovelItem.createAttributeModifiers(tool, 1.5F, -3.0F)))),
                    item(id + "_hoe", new HoeItem(tool, new Item.Settings().attributeModifiers(HoeItem.createAttributeModifiers(tool, -3.0F, 0.0F)))));
        }
    }

    private static final List<Item> ITEMS = new ArrayList<>();

    private static Item item(String name, Item item) {
        ITEMS.add(item);
        return Registry.register(Registries.ITEM, Identifier.of(DragonRealmMod.MOD_ID, name), item);
    }

    private static Block block(String name, Block block) {
        Registry.register(Registries.BLOCK, Identifier.of(DragonRealmMod.MOD_ID, name), block);
        item(name, new BlockItem(block, new Item.Settings()));
        return block;
    }

    /** Todo lo registrado aquí, para la pestaña creativa. */
    public static List<Item> items() {
        Gem.values();
        return ITEMS;
    }

    public static void init() {
        for (Gem gem : Gem.values()) {
            BiomeModifications.addFeature(BiomeSelectors.foundInOverworld().and(gem.biomes), GenerationStep.Feature.UNDERGROUND_ORES,
                    RegistryKey.of(RegistryKeys.PLACED_FEATURE, Identifier.of(DragonRealmMod.MOD_ID, gem.id + "_ore")));
        }
    }
}
