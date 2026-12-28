package com.mimod.item;

import com.mimod.Register;
import com.mimod.artifact.ArtifactItem;
import com.mimod.artifact.ArtifactSlot;
import com.mimod.artifact.RelicItem;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ArmorMaterial;
import net.minecraft.item.AxeItem;
import net.minecraft.item.HoeItem;
import net.minecraft.item.Item;
import net.minecraft.item.PickaxeItem;
import net.minecraft.item.ShovelItem;
import net.minecraft.item.SwordItem;
import net.minecraft.item.ToolMaterial;
import net.minecraft.item.ToolMaterials;
import net.minecraft.loot.LootPool;
import net.minecraft.loot.entry.ItemEntry;
import net.minecraft.loot.function.SetCountLootFunction;
import net.minecraft.loot.provider.number.UniformLootNumberProvider;
import net.minecraft.recipe.Ingredient;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Rarity;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;

import static com.mimod.DragonRealmMod.id;

public final class ModItems {
    private ModItems() {}

    // ---------------------------------------------------------------- materiales
    /** Lo suelta el Hechicero del Vacío. */
    public static final Item MAGNET = Register.item("magnet", new MagnetItem(8, new Item.Settings().maxCount(1)));
    public static final Item EXPLORER_JOURNAL = Register.item("explorer_journal", new UseItem(new Item.Settings().maxCount(1)));
    public static final Item ORE_BAG = Register.item("ore_bag", new OreBagItem(new Item.Settings().maxCount(1), 0));
    /** Niveles de la bolsa de minerales, de cuero ({@link #ORE_BAG}) a resonita. */
    public static final List<Item> ORE_BAGS = List.of(ORE_BAG,
            Register.item("iron_ore_bag", new OreBagItem(new Item.Settings().maxCount(1), 1)),
            Register.item("golden_ore_bag", new OreBagItem(new Item.Settings().maxCount(1).rarity(Rarity.UNCOMMON), 2)),
            Register.item("diamond_ore_bag", new OreBagItem(new Item.Settings().maxCount(1).rarity(Rarity.RARE), 3)),
            Register.item("netherite_ore_bag", new OreBagItem(new Item.Settings().maxCount(1).rarity(Rarity.RARE).fireproof(), 4)),
            Register.item("resonite_ore_bag", new OreBagItem(new Item.Settings().maxCount(1).rarity(Rarity.EPIC).fireproof(), 5)));
    public static final Item RESONITE_MAGNET = Register.item("resonite_magnet", new MagnetItem(16, new Item.Settings().maxCount(1).rarity(Rarity.EPIC).fireproof()));
    public static final Item VOID_SHARD = Register.item("void_shard", new Item(new Item.Settings().rarity(Rarity.UNCOMMON)));
    /** Lo suelta el Wither. */
    public static final Item WITHER_ESSENCE = Register.item("wither_essence", new Item(new Item.Settings().rarity(Rarity.RARE).fireproof()));
    /** Lo suelta el Warden: exactamente 1 por muerte. */
    public static final Item WARDEN_INGOT = Register.item("warden_ingot", new Item(new Item.Settings().rarity(Rarity.EPIC).fireproof()));
    /** Lo suelta la Ender Dragon (1 por muerte). */
    public static final Item DRAGON_HEART = Register.item("dragon_heart", new Item(new Item.Settings().rarity(Rarity.EPIC).fireproof()));
    /** Clic derecho: lista de misiones (se da al entrar por primera vez). */
    public static final Item GUIDE_BOOK = Register.item("guide_book", new UseItem(new Item.Settings().maxCount(1)));
    public static final Item QUEST_BOOK = Register.item("quest_book", new UseItem(new Item.Settings().maxCount(1)));
    /** Sube un nivel la rareza de fabricación del objeto de la otra mano. */
    public static final Item REFINING_CRYSTAL = Register.item("refining_crystal", new UseItem(new Item.Settings().rarity(Rarity.RARE), true, CraftRarity::refine));

    public static final Item EXPERIENCE_FLASK = Register.item("experience_flask", new ExperienceFlaskItem(new Item.Settings().rarity(Rarity.UNCOMMON)));

    // Artefactos: van en las ranuras de artefactos (tecla K) y suben la vida máxima.
    public static final Item LIFE_RING = Register.item("life_ring", new ArtifactItem(ArtifactSlot.RING, 2, new Item.Settings().rarity(Rarity.UNCOMMON)));
    public static final Item ECHO_RING = Register.item("echo_ring", new ArtifactItem(ArtifactSlot.RING, 4, new Item.Settings().rarity(Rarity.RARE)));
    public static final Item VITALITY_AMULET = Register.item("vitality_amulet", new ArtifactItem(ArtifactSlot.NECKLACE, 4, new Item.Settings().rarity(Rarity.UNCOMMON)));
    public static final Item VOID_BELT = Register.item("void_belt", new ArtifactItem(ArtifactSlot.BELT, 6, new Item.Settings().rarity(Rarity.RARE)));
    public static final Item DRAGON_TALISMAN = Register.item("dragon_talisman", new ArtifactItem(ArtifactSlot.CHARM, 10, new Item.Settings().rarity(Rarity.EPIC).fireproof()));
    public static final Item BANDIT_RING = Register.item("bandit_ring", new ArtifactItem(ArtifactSlot.RING, 3, new Item.Settings().rarity(Rarity.UNCOMMON)));
    public static final Item PIGLIN_AMULET = Register.item("piglin_amulet", new ArtifactItem(ArtifactSlot.NECKLACE, 6, new Item.Settings().rarity(Rarity.RARE)));
    public static final Item ENDER_TALISMAN = Register.item("ender_talisman", new ArtifactItem(ArtifactSlot.CHARM, 6, new Item.Settings().rarity(Rarity.RARE)));
    public static final Item VOID_LORD_RING = Register.item("void_lord_ring", new ArtifactItem(ArtifactSlot.RING, 6, new Item.Settings().rarity(Rarity.RARE)));
    public static final Item DRAGON_KNIGHT_BELT = Register.item("dragon_knight_belt", new ArtifactItem(ArtifactSlot.BELT, 8, new Item.Settings().rarity(Rarity.EPIC)));
    public static final Item SCULK_AMULET = Register.item("sculk_amulet", new ArtifactItem(ArtifactSlot.NECKLACE, 8, new Item.Settings().rarity(Rarity.EPIC)));
    /** Premio de la historia del Bosque del Ocaso. */
    public static final Item DUSK_CROWN_RING = Register.item("dusk_crown_ring", new ArtifactItem(ArtifactSlot.RING, 8, new Item.Settings().rarity(Rarity.EPIC)));
    public static final Item TIDE_PENDANT = Register.item("tide_pendant", new ArtifactItem(ArtifactSlot.NECKLACE, 8, new Item.Settings().rarity(Rarity.EPIC)));
    public static final Item LIGHTHOUSE_LENS = Register.item("lighthouse_lens", new RelicItem(ArtifactSlot.CHARM, 6, StatusEffects.NIGHT_VISION, 0, new Item.Settings().rarity(Rarity.EPIC)));
    public static final Item FOREMAN_LAMP = Register.item("foreman_lamp", new RelicItem(ArtifactSlot.BELT, 6, StatusEffects.HASTE, 0, new Item.Settings().rarity(Rarity.EPIC)));
    public static final Item WITCH_RING = Register.item("witch_ring", new RelicItem(ArtifactSlot.RING, 4, StatusEffects.REGENERATION, 0, new Item.Settings().rarity(Rarity.EPIC)));
    public static final Item MONK_ROSARY = Register.item("monk_rosary", new RelicItem(ArtifactSlot.NECKLACE, 6, StatusEffects.RESISTANCE, 0, new Item.Settings().rarity(Rarity.EPIC)));
    public static final Item CAPTAIN_DOUBLOON = Register.item("captain_doubloon", new RelicItem(ArtifactSlot.CHARM, 6, StatusEffects.DOLPHINS_GRACE, 0, new Item.Settings().rarity(Rarity.EPIC)));
    public static final Item CHAMPION_LAUREL = Register.item("champion_laurel", new RelicItem(ArtifactSlot.NECKLACE, 8, StatusEffects.STRENGTH, 0, new Item.Settings().rarity(Rarity.EPIC)));
    public static final Item GRAVEDIGGER_RING = Register.item("gravedigger_ring", new RelicItem(ArtifactSlot.RING, 4, StatusEffects.SPEED, 0, new Item.Settings().rarity(Rarity.EPIC)));
    public static final Item LEVIATHAN_CROWN = Register.item("leviathan_crown", new RelicItem(ArtifactSlot.NECKLACE, 10, StatusEffects.CONDUIT_POWER, 0, new Item.Settings().rarity(Rarity.EPIC)));
    public static final List<Item> RELICS = List.of(LIGHTHOUSE_LENS, FOREMAN_LAMP, WITCH_RING, MONK_ROSARY, CAPTAIN_DOUBLOON, CHAMPION_LAUREL, GRAVEDIGGER_RING, LEVIATHAN_CROWN);
    public static final Item FROST_TALISMAN = Register.item("frost_talisman", new ArtifactItem(ArtifactSlot.CHARM, 10, new Item.Settings().rarity(Rarity.EPIC)));

    // ---------------------------------------------------------------- armadura del vacío
    /** Defensa igual al diamante/netherita (3/8/6/3); dureza 2.5 (diamante 2, netherita 3). */
    public static final RegistryEntry<ArmorMaterial> VOID_ARMOR_MATERIAL = Registry.registerReference(
            Registries.ARMOR_MATERIAL, id("void"),
            new ArmorMaterial(Util.defense(3, 6, 8, 3, 11), 15, SoundEvents.ITEM_ARMOR_EQUIP_NETHERITE,
                    () -> Ingredient.ofItems(VOID_SHARD),
                    List.of(new ArmorMaterial.Layer(id("void"))),
                    2.5F, 0.05F));
    /** Durabilidad: diamante 33, netherita 37. */
    private static final int VOID_DURABILITY = 35;

    public static final Item VOID_HELMET = Register.item("void_helmet", voidArmor(ArmorItem.Type.HELMET));
    public static final Item VOID_CHESTPLATE = Register.item("void_chestplate", voidArmor(ArmorItem.Type.CHESTPLATE));
    public static final Item VOID_LEGGINGS = Register.item("void_leggings", voidArmor(ArmorItem.Type.LEGGINGS));
    public static final Item VOID_BOOTS = Register.item("void_boots", voidArmor(ArmorItem.Type.BOOTS));

    // ---------------------------------------------------------------- armadura del Warden
    /** Defensa de netherita, dureza 4 (netherita 3), resistencia al empuje 0.15. */
    public static final RegistryEntry<ArmorMaterial> WARDEN_ARMOR_MATERIAL = Registry.registerReference(
            Registries.ARMOR_MATERIAL, id("warden"),
            new ArmorMaterial(Util.defense(3, 6, 8, 3, 11), 15, SoundEvents.ITEM_ARMOR_EQUIP_NETHERITE,
                    () -> Ingredient.ofItems(WARDEN_INGOT),
                    List.of(new ArmorMaterial.Layer(id("warden"))),
                    4.0F, 0.15F));
    private static final int WARDEN_DURABILITY = 42;

    public static final Item WARDEN_HELMET = Register.item("warden_helmet", wardenArmor(ArmorItem.Type.HELMET));
    public static final Item WARDEN_CHESTPLATE = Register.item("warden_chestplate", wardenArmor(ArmorItem.Type.CHESTPLATE));
    public static final Item WARDEN_LEGGINGS = Register.item("warden_leggings", wardenArmor(ArmorItem.Type.LEGGINGS));
    public static final Item WARDEN_BOOTS = Register.item("warden_boots", wardenArmor(ArmorItem.Type.BOOTS));

    // ---------------------------------------------------------------- armadura del Wither
    /** Defensa de netherita, dureza 3.5; quien golpea al portador recibe Marchitamiento. */
    public static final RegistryEntry<ArmorMaterial> WITHER_ARMOR_MATERIAL = Registry.registerReference(
            Registries.ARMOR_MATERIAL, id("wither"),
            new ArmorMaterial(Util.defense(3, 6, 8, 3, 11), 15, SoundEvents.ITEM_ARMOR_EQUIP_NETHERITE,
                    () -> Ingredient.ofItems(WITHER_ESSENCE),
                    List.of(new ArmorMaterial.Layer(id("wither"))),
                    3.5F, 0.1F));
    private static final int WITHER_DURABILITY = 40;

    public static final Item WITHER_HELMET = Register.item("wither_helmet", witherArmor(ArmorItem.Type.HELMET));
    public static final Item WITHER_CHESTPLATE = Register.item("wither_chestplate", witherArmor(ArmorItem.Type.CHESTPLATE));
    public static final Item WITHER_LEGGINGS = Register.item("wither_leggings", witherArmor(ArmorItem.Type.LEGGINGS));
    public static final Item WITHER_BOOTS = Register.item("wither_boots", witherArmor(ArmorItem.Type.BOOTS));

    // ---------------------------------------------------------------- gemas de las menas y sus armaduras
    public static final Item UMBRITE = Register.item("umbrite", new Item(new Item.Settings().rarity(Rarity.UNCOMMON)));
    public static final Item DRACONITE = Register.item("draconite", new Item(new Item.Settings().rarity(Rarity.RARE).fireproof()));
    public static final Item RESONITE = Register.item("resonite", new Item(new Item.Settings().rarity(Rarity.EPIC).fireproof()));
    /** Lo suelta el cíclope; ingrediente de los tótems que salvan de morir. */
    public static final Item CYCLOPS_EYE = Register.item("cyclops_eye", new Item(new Item.Settings().rarity(Rarity.UNCOMMON)));

    /** Defensa de netherita; cada mena es más difícil de conseguir y su armadura más dura. Se fabrican sobre armadura de diamante. */
    public static final RegistryEntry<ArmorMaterial> UMBRITE_ARMOR_MATERIAL = gemMaterial("umbrite", UMBRITE, 18, 3.0F, 0.1F);
    public static final RegistryEntry<ArmorMaterial> DRACONITE_ARMOR_MATERIAL = gemMaterial("draconite", DRACONITE, 20, 3.5F, 0.1F);
    public static final RegistryEntry<ArmorMaterial> RESONITE_ARMOR_MATERIAL = gemMaterial("resonite", RESONITE, 22, 4.0F, 0.15F);
    public static final List<Item> UMBRITE_ARMOR = gemArmor("umbrite", UMBRITE_ARMOR_MATERIAL, 38, Rarity.UNCOMMON, false);
    public static final List<Item> DRACONITE_ARMOR = gemArmor("draconite", DRACONITE_ARMOR_MATERIAL, 40, Rarity.RARE, true);
    public static final List<Item> RESONITE_ARMOR = gemArmor("resonite", RESONITE_ARMOR_MATERIAL, 44, Rarity.EPIC, true);

    /** Escamas del leviatán (las suelta al morir): armadura que deja respirar bajo el agua, herramientas y armas. */
    public static final Item LEVIATHAN_SCALE = Register.item("leviathan_scale", new Item(new Item.Settings().rarity(Rarity.EPIC)));
    public static final RegistryEntry<ArmorMaterial> LEVIATHAN_ARMOR_MATERIAL = gemMaterial("leviathan", LEVIATHAN_SCALE, 20, 3.5F, 0.15F);
    public static final List<Item> LEVIATHAN_ARMOR = gemArmor("leviathan", LEVIATHAN_ARMOR_MATERIAL, 42, Rarity.EPIC, false);
    public static final Item LEVIATHAN_SWORD = Register.item("leviathan_sword", new SwordItem(ModToolMaterials.LEVIATHAN, new Item.Settings().rarity(Rarity.EPIC)
            .attributeModifiers(SwordItem.createAttributeModifiers(ModToolMaterials.LEVIATHAN, 3, -2.4F))));
    public static final Item LEVIATHAN_PICKAXE = Register.item("leviathan_pickaxe", new PickaxeItem(ModToolMaterials.LEVIATHAN, new Item.Settings().rarity(Rarity.EPIC)
            .attributeModifiers(PickaxeItem.createAttributeModifiers(ModToolMaterials.LEVIATHAN, 1.0F, -2.8F))));
    public static final Item LEVIATHAN_AXE = Register.item("leviathan_axe", new AxeItem(ModToolMaterials.LEVIATHAN, new Item.Settings().rarity(Rarity.EPIC)
            .attributeModifiers(AxeItem.createAttributeModifiers(ModToolMaterials.LEVIATHAN, 5.0F, -3.0F))));
    public static final Item LEVIATHAN_SHOVEL = Register.item("leviathan_shovel", new ShovelItem(ModToolMaterials.LEVIATHAN, new Item.Settings().rarity(Rarity.EPIC)
            .attributeModifiers(ShovelItem.createAttributeModifiers(ModToolMaterials.LEVIATHAN, 1.5F, -3.0F))));
    public static final Item LEVIATHAN_HOE = Register.item("leviathan_hoe", new HoeItem(ModToolMaterials.LEVIATHAN, new Item.Settings().rarity(Rarity.EPIC)
            .attributeModifiers(HoeItem.createAttributeModifiers(ModToolMaterials.LEVIATHAN, -4.0F, 0.0F))));
    public static final List<Item> LEVIATHAN_TOOLS = List.of(LEVIATHAN_SWORD, LEVIATHAN_PICKAXE, LEVIATHAN_AXE, LEVIATHAN_SHOVEL, LEVIATHAN_HOE);

    public static RegistryEntry<ArmorMaterial> gemMaterial(String name, Item gem, int enchantability, float toughness, float knockback) {
        return Registry.registerReference(Registries.ARMOR_MATERIAL, id(name),
                new ArmorMaterial(Util.defense(3, 6, 8, 3, 11), enchantability, SoundEvents.ITEM_ARMOR_EQUIP_NETHERITE,
                        () -> Ingredient.ofItems(gem), List.of(new ArmorMaterial.Layer(id(name))),
                        toughness, knockback));
    }

    /** Casco, peto, grebas y botas. */
    public static List<Item> gemArmor(String name, RegistryEntry<ArmorMaterial> material, int durability, Rarity rarity, boolean fireproof) {
        return List.of(ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE, ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS).stream().<Item>map(type -> {
            Item.Settings settings = new Item.Settings().rarity(rarity).maxDamage(type.getMaxDamage(durability));
            if (fireproof) settings.fireproof();
            return Register.item(name + "_" + type.getName(), new ArmorItem(material, type, settings));
        }).toList();
    }

    // ---------------------------------------------------------------- herramientas y armas
    public static final Item VOID_SWORD = Register.item("void_sword", new SwordItem(ModToolMaterials.VOID,
            new Item.Settings().attributeModifiers(SwordItem.createAttributeModifiers(ModToolMaterials.VOID, 3, -2.4F))));
    public static final Item VOID_AXE = Register.item("void_axe", new AxeItem(ModToolMaterials.VOID,
            new Item.Settings().attributeModifiers(AxeItem.createAttributeModifiers(ModToolMaterials.VOID, 5.0F, -3.0F))));
    public static final Item VOID_PICKAXE = Register.item("void_pickaxe", new PickaxeItem(ModToolMaterials.VOID,
            new Item.Settings().attributeModifiers(PickaxeItem.createAttributeModifiers(ModToolMaterials.VOID, 1.0F, -2.8F))));
    public static final Item WITHER_SWORD = Register.item("wither_sword", new SwordItem(ModToolMaterials.WITHER,
            new Item.Settings().rarity(Rarity.EPIC).fireproof()
                    .attributeModifiers(SwordItem.createAttributeModifiers(ModToolMaterials.WITHER, 3, -2.4F))));
    public static final Item DRAGON_SWORD = Register.item("dragon_sword", new SwordItem(ModToolMaterials.DRAGON,
            new Item.Settings().rarity(Rarity.EPIC).fireproof()
                    .attributeModifiers(SwordItem.createAttributeModifiers(ModToolMaterials.DRAGON, 3, -2.4F))));

    public static final Item WARDEN_SWORD = Register.item("warden_sword", new SwordItem(ModToolMaterials.WARDEN,
            new Item.Settings().rarity(Rarity.EPIC).fireproof()
                    .attributeModifiers(SwordItem.createAttributeModifiers(ModToolMaterials.WARDEN, 3, -2.4F))));

    // ---------------------------------------------------------------- mazos (3x3)
    public static final List<Item> HAMMERS = List.of(
            hammer("wooden", ToolMaterials.WOOD, false), hammer("stone", ToolMaterials.STONE, false),
            hammer("iron", ToolMaterials.IRON, false), hammer("golden", ToolMaterials.GOLD, false),
            hammer("diamond", ToolMaterials.DIAMOND, false), hammer("netherite", ToolMaterials.NETHERITE, true),
            hammer("void", ModToolMaterials.VOID, false), hammer("wither", ModToolMaterials.WITHER, true),
            hammer("dragon", ModToolMaterials.DRAGON, true),
            hammer("umbrite", ModToolMaterials.UMBRITE, false), hammer("draconite", ModToolMaterials.DRACONITE, true),
            hammer("resonite", ModToolMaterials.RESONITE, true), hammer("leviathan", ModToolMaterials.LEVIATHAN, false),
            hammer("jade", ModToolMaterials.JADE, false), hammer("opal", ModToolMaterials.OPAL, false),
            hammer("garnet", ModToolMaterials.GARNET, false));

    /** Núcleos para fabricar los mazos grandes: reforzado (5x5), de impacto (3x3x3), de impacto reforzado (5x5x3) y destructor (5x5x5). */
    public static final List<Item> HAMMER_CORES = List.of(core("reinforced_core"), core("impact_core"),
            core("reinforced_impact_core"), core("destructor_core"));

    private static Item core(String id) {
        return Register.item(id, new Item(new Item.Settings().rarity(Rarity.UNCOMMON)));
    }
    /** Tipos de mazo grande: prefijo, radio, fondo y multiplicador de durabilidad. */
    public record HammerKind(String prefix, int radius, int depth, int durability) {}
    public static final List<HammerKind> HAMMER_KINDS = List.of(new HammerKind("reinforced", 2, 1, 2),
            new HammerKind("impact", 1, 3, 3), new HammerKind("reinforced_impact", 2, 3, 4), new HammerKind("destructor", 2, 5, 6));
    /** Mazos grandes por material (vanilla y menas del mod) × tipo. */
    public static final List<Item> BIG_HAMMERS = bigHammers();

    private static List<Item> bigHammers() {
        List<Item> list = new ArrayList<>();
        Object[][] materials = {{"stone", ToolMaterials.STONE}, {"iron", ToolMaterials.IRON}, {"golden", ToolMaterials.GOLD},
                {"diamond", ToolMaterials.DIAMOND}, {"netherite", ToolMaterials.NETHERITE},
                {"umbrite", ModToolMaterials.UMBRITE}, {"draconite", ModToolMaterials.DRACONITE}, {"resonite", ModToolMaterials.RESONITE},
                {"leviathan", ModToolMaterials.LEVIATHAN}, {"jade", ModToolMaterials.JADE}, {"opal", ModToolMaterials.OPAL},
                {"garnet", ModToolMaterials.GARNET}};
        for (HammerKind kind : HAMMER_KINDS) for (Object[] m : materials) {
            ToolMaterial material = (ToolMaterial) m[1];
            Item.Settings settings = new Item.Settings().maxDamage(material.getDurability() * kind.durability());
            if (material == ToolMaterials.NETHERITE || material == ModToolMaterials.DRACONITE || material == ModToolMaterials.RESONITE) settings.fireproof();
            list.add(Register.item(kind.prefix() + "_" + m[0] + "_hammer", new HammerItem(material, settings, kind.radius(), kind.depth())));
        }
        return List.copyOf(list);
    }

    private static Item hammer(String material, ToolMaterial toolMaterial, boolean fireproof) {
        Item.Settings settings = new Item.Settings();
        if (fireproof) settings.fireproof();
        return Register.item(material + "_hammer", new HammerItem(toolMaterial, settings));
    }

    private static Item voidArmor(ArmorItem.Type type) {
        return new ArmorItem(VOID_ARMOR_MATERIAL, type,
                new Item.Settings().maxDamage(type.getMaxDamage(VOID_DURABILITY)));
    }

    private static Item wardenArmor(ArmorItem.Type type) {
        return new ArmorItem(WARDEN_ARMOR_MATERIAL, type,
                new Item.Settings().rarity(Rarity.EPIC).fireproof().maxDamage(type.getMaxDamage(WARDEN_DURABILITY)));
    }

    private static Item witherArmor(ArmorItem.Type type) {
        return new ArmorItem(WITHER_ARMOR_MATERIAL, type,
                new Item.Settings().rarity(Rarity.EPIC).fireproof().maxDamage(type.getMaxDamage(WITHER_DURABILITY)));
    }

    public static void init() {
        HammerItem.registerAreaMining();
        OverworldGems.init();
        OreWeapons.init();
        GemTools.init();
        SpecialGear.init();
        CraftRarity.init();
        Appearance.init();
        ModPotions.init();
        SwordAbilities.register();
        BossFragments.init();
        ArmorSets.init();
        // El Wither suelta 1-2 esencias; el Warden, exactamente 1 lingote (sin bonus de botín).
        LootTableEvents.MODIFY.register((key, builder, source, registries) -> {
            if (!source.isBuiltin()) return;
            if (key.equals(EntityType.WITHER.getLootTableId())) {
                builder.pool(LootPool.builder().with(ItemEntry.builder(WITHER_ESSENCE))
                        .apply(SetCountLootFunction.builder(UniformLootNumberProvider.create(1, 2))));
            } else if (key.equals(EntityType.WARDEN.getLootTableId())) {
                builder.pool(LootPool.builder().with(ItemEntry.builder(WARDEN_INGOT)));
            }
        });
    }

    private static final class Util {
        static EnumMap<ArmorItem.Type, Integer> defense(int boots, int leggings, int chest, int helmet, int body) {
            EnumMap<ArmorItem.Type, Integer> map = new EnumMap<>(ArmorItem.Type.class);
            map.put(ArmorItem.Type.BOOTS, boots);
            map.put(ArmorItem.Type.LEGGINGS, leggings);
            map.put(ArmorItem.Type.CHESTPLATE, chest);
            map.put(ArmorItem.Type.HELMET, helmet);
            map.put(ArmorItem.Type.BODY, body);
            return map;
        }
    }
}
