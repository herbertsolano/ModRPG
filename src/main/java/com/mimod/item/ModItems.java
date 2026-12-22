package com.mimod.item;

import com.mimod.artifact.ArtifactItem;
import com.mimod.machine.Machines;
import com.mimod.storage.Storage;
import com.mimod.backpack.Backpacks;
import com.mimod.artifact.ArtifactSlot;
import com.mimod.DragonRealmMod;
import com.mimod.ModBlocks;
import com.mimod.entity.ModEntities;
import com.mimod.quest.QuestBookItem;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.block.Block;
import net.minecraft.entity.EntityType;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ArmorMaterial;
import net.minecraft.item.AxeItem;
import net.minecraft.item.HoeItem;
import net.minecraft.item.ShovelItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.item.PickaxeItem;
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
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;

import java.util.EnumMap;
import java.util.List;

public final class ModItems {
    private ModItems() {}

    // ---------------------------------------------------------------- materiales
    /** Lo suelta el Hechicero del Vacío. */
    public static final Item MAGNET = register("magnet", new MagnetItem(8, new Item.Settings().maxCount(1)));
    public static final Item EXPLORER_JOURNAL = register("explorer_journal", new com.mimod.rpg.Bestiary.JournalItem(new Item.Settings().maxCount(1)));
    public static final Item ORE_BAG = register("ore_bag", new OreBagItem(new Item.Settings().maxCount(1), 0));
    /** Niveles de la bolsa de minerales, de cuero ({@link #ORE_BAG}) a resonita. */
    public static final List<Item> ORE_BAGS = List.of(ORE_BAG,
            register("iron_ore_bag", new OreBagItem(new Item.Settings().maxCount(1), 1)),
            register("golden_ore_bag", new OreBagItem(new Item.Settings().maxCount(1).rarity(Rarity.UNCOMMON), 2)),
            register("diamond_ore_bag", new OreBagItem(new Item.Settings().maxCount(1).rarity(Rarity.RARE), 3)),
            register("netherite_ore_bag", new OreBagItem(new Item.Settings().maxCount(1).rarity(Rarity.RARE).fireproof(), 4)),
            register("resonite_ore_bag", new OreBagItem(new Item.Settings().maxCount(1).rarity(Rarity.EPIC).fireproof(), 5)));
    public static final Item RESONITE_MAGNET = register("resonite_magnet", new MagnetItem(16, new Item.Settings().maxCount(1).rarity(Rarity.EPIC).fireproof()));
    public static final Item VOID_SHARD = register("void_shard", new Item(new Item.Settings().rarity(Rarity.UNCOMMON)));
    /** Lo suelta el Wither. */
    public static final Item WITHER_ESSENCE = register("wither_essence", new Item(new Item.Settings().rarity(Rarity.RARE).fireproof()));
    /** Lo suelta el Warden: exactamente 1 por muerte. */
    public static final Item WARDEN_INGOT = register("warden_ingot", new Item(new Item.Settings().rarity(Rarity.EPIC).fireproof()));
    /** Lo suelta la Ender Dragon (1 por muerte). */
    public static final Item DRAGON_HEART = register("dragon_heart", new Item(new Item.Settings().rarity(Rarity.EPIC).fireproof()));
    /** Clic derecho: lista de misiones (se da al entrar por primera vez). */
    public static final Item GUIDE_BOOK = register("guide_book", new com.mimod.quest.Guide.GuideItem(new Item.Settings().maxCount(1)));
    public static final Item QUEST_BOOK = register("quest_book", new QuestBookItem(new Item.Settings().maxCount(1)));
    /** Sube un nivel la rareza de fabricación del objeto de la otra mano. */
    public static final Item REFINING_CRYSTAL = register("refining_crystal", new RefiningCrystalItem(new Item.Settings().rarity(Rarity.RARE)));

    public static final Item EXPERIENCE_FLASK = register("experience_flask", new ExperienceFlaskItem(new Item.Settings().rarity(Rarity.UNCOMMON)));

    // Artefactos: van en las ranuras de artefactos (tecla K) y suben la vida máxima.
    public static final Item LIFE_RING = register("life_ring", new ArtifactItem(ArtifactSlot.RING, 2, new Item.Settings().rarity(Rarity.UNCOMMON)));
    public static final Item ECHO_RING = register("echo_ring", new ArtifactItem(ArtifactSlot.RING, 4, new Item.Settings().rarity(Rarity.RARE)));
    public static final Item VITALITY_AMULET = register("vitality_amulet", new ArtifactItem(ArtifactSlot.NECKLACE, 4, new Item.Settings().rarity(Rarity.UNCOMMON)));
    public static final Item VOID_BELT = register("void_belt", new ArtifactItem(ArtifactSlot.BELT, 6, new Item.Settings().rarity(Rarity.RARE)));
    public static final Item DRAGON_TALISMAN = register("dragon_talisman", new ArtifactItem(ArtifactSlot.CHARM, 10, new Item.Settings().rarity(Rarity.EPIC).fireproof()));
    public static final Item BANDIT_RING = register("bandit_ring", new ArtifactItem(ArtifactSlot.RING, 3, new Item.Settings().rarity(Rarity.UNCOMMON)));
    public static final Item PIGLIN_AMULET = register("piglin_amulet", new ArtifactItem(ArtifactSlot.NECKLACE, 6, new Item.Settings().rarity(Rarity.RARE)));
    public static final Item ENDER_TALISMAN = register("ender_talisman", new ArtifactItem(ArtifactSlot.CHARM, 6, new Item.Settings().rarity(Rarity.RARE)));
    public static final Item VOID_LORD_RING = register("void_lord_ring", new ArtifactItem(ArtifactSlot.RING, 6, new Item.Settings().rarity(Rarity.RARE)));
    public static final Item DRAGON_KNIGHT_BELT = register("dragon_knight_belt", new ArtifactItem(ArtifactSlot.BELT, 8, new Item.Settings().rarity(Rarity.EPIC)));
    public static final Item SCULK_AMULET = register("sculk_amulet", new ArtifactItem(ArtifactSlot.NECKLACE, 8, new Item.Settings().rarity(Rarity.EPIC)));
    /** Premio de la historia del Bosque del Ocaso. */
    public static final Item DUSK_CROWN_RING = register("dusk_crown_ring", new ArtifactItem(ArtifactSlot.RING, 8, new Item.Settings().rarity(Rarity.EPIC)));
    public static final Item TIDE_PENDANT = register("tide_pendant", new ArtifactItem(ArtifactSlot.NECKLACE, 8, new Item.Settings().rarity(Rarity.EPIC)));
    public static final Item LIGHTHOUSE_LENS = register("lighthouse_lens", new com.mimod.artifact.RelicItem(ArtifactSlot.CHARM, 6, net.minecraft.entity.effect.StatusEffects.NIGHT_VISION, 0, new Item.Settings().rarity(Rarity.EPIC)));
    public static final Item FOREMAN_LAMP = register("foreman_lamp", new com.mimod.artifact.RelicItem(ArtifactSlot.BELT, 6, net.minecraft.entity.effect.StatusEffects.HASTE, 0, new Item.Settings().rarity(Rarity.EPIC)));
    public static final Item WITCH_RING = register("witch_ring", new com.mimod.artifact.RelicItem(ArtifactSlot.RING, 4, net.minecraft.entity.effect.StatusEffects.REGENERATION, 0, new Item.Settings().rarity(Rarity.EPIC)));
    public static final Item MONK_ROSARY = register("monk_rosary", new com.mimod.artifact.RelicItem(ArtifactSlot.NECKLACE, 6, net.minecraft.entity.effect.StatusEffects.RESISTANCE, 0, new Item.Settings().rarity(Rarity.EPIC)));
    public static final Item CAPTAIN_DOUBLOON = register("captain_doubloon", new com.mimod.artifact.RelicItem(ArtifactSlot.CHARM, 6, net.minecraft.entity.effect.StatusEffects.DOLPHINS_GRACE, 0, new Item.Settings().rarity(Rarity.EPIC)));
    public static final Item CHAMPION_LAUREL = register("champion_laurel", new com.mimod.artifact.RelicItem(ArtifactSlot.NECKLACE, 8, net.minecraft.entity.effect.StatusEffects.STRENGTH, 0, new Item.Settings().rarity(Rarity.EPIC)));
    public static final Item GRAVEDIGGER_RING = register("gravedigger_ring", new com.mimod.artifact.RelicItem(ArtifactSlot.RING, 4, net.minecraft.entity.effect.StatusEffects.SPEED, 0, new Item.Settings().rarity(Rarity.EPIC)));
    public static final Item LEVIATHAN_CROWN = register("leviathan_crown", new com.mimod.artifact.RelicItem(ArtifactSlot.NECKLACE, 10, net.minecraft.entity.effect.StatusEffects.CONDUIT_POWER, 0, new Item.Settings().rarity(Rarity.EPIC)));
    public static final List<Item> RELICS = List.of(LIGHTHOUSE_LENS, FOREMAN_LAMP, WITCH_RING, MONK_ROSARY, CAPTAIN_DOUBLOON, CHAMPION_LAUREL, GRAVEDIGGER_RING, LEVIATHAN_CROWN);
    public static final Item FROST_TALISMAN = register("frost_talisman", new ArtifactItem(ArtifactSlot.CHARM, 10, new Item.Settings().rarity(Rarity.EPIC)));

    // ---------------------------------------------------------------- armadura del vacío
    /** Defensa igual al diamante/netherita (3/8/6/3); dureza 2.5 (diamante 2, netherita 3). */
    public static final RegistryEntry<ArmorMaterial> VOID_ARMOR_MATERIAL = Registry.registerReference(
            Registries.ARMOR_MATERIAL, Identifier.of(DragonRealmMod.MOD_ID, "void"),
            new ArmorMaterial(Util.defense(3, 6, 8, 3, 11), 15, SoundEvents.ITEM_ARMOR_EQUIP_NETHERITE,
                    () -> Ingredient.ofItems(VOID_SHARD),
                    List.of(new ArmorMaterial.Layer(Identifier.of(DragonRealmMod.MOD_ID, "void"))),
                    2.5F, 0.05F));
    /** Durabilidad: diamante 33, netherita 37. */
    private static final int VOID_DURABILITY = 35;

    public static final Item VOID_HELMET = register("void_helmet", voidArmor(ArmorItem.Type.HELMET));
    public static final Item VOID_CHESTPLATE = register("void_chestplate", voidArmor(ArmorItem.Type.CHESTPLATE));
    public static final Item VOID_LEGGINGS = register("void_leggings", voidArmor(ArmorItem.Type.LEGGINGS));
    public static final Item VOID_BOOTS = register("void_boots", voidArmor(ArmorItem.Type.BOOTS));

    // ---------------------------------------------------------------- armadura del Warden
    /** Defensa de netherita, dureza 4 (netherita 3), resistencia al empuje 0.15. */
    public static final RegistryEntry<ArmorMaterial> WARDEN_ARMOR_MATERIAL = Registry.registerReference(
            Registries.ARMOR_MATERIAL, Identifier.of(DragonRealmMod.MOD_ID, "warden"),
            new ArmorMaterial(Util.defense(3, 6, 8, 3, 11), 15, SoundEvents.ITEM_ARMOR_EQUIP_NETHERITE,
                    () -> Ingredient.ofItems(WARDEN_INGOT),
                    List.of(new ArmorMaterial.Layer(Identifier.of(DragonRealmMod.MOD_ID, "warden"))),
                    4.0F, 0.15F));
    private static final int WARDEN_DURABILITY = 42;

    public static final Item WARDEN_HELMET = register("warden_helmet", wardenArmor(ArmorItem.Type.HELMET));
    public static final Item WARDEN_CHESTPLATE = register("warden_chestplate", wardenArmor(ArmorItem.Type.CHESTPLATE));
    public static final Item WARDEN_LEGGINGS = register("warden_leggings", wardenArmor(ArmorItem.Type.LEGGINGS));
    public static final Item WARDEN_BOOTS = register("warden_boots", wardenArmor(ArmorItem.Type.BOOTS));

    // ---------------------------------------------------------------- armadura del Wither
    /** Defensa de netherita, dureza 3.5; quien golpea al portador recibe Marchitamiento. */
    public static final RegistryEntry<ArmorMaterial> WITHER_ARMOR_MATERIAL = Registry.registerReference(
            Registries.ARMOR_MATERIAL, Identifier.of(DragonRealmMod.MOD_ID, "wither"),
            new ArmorMaterial(Util.defense(3, 6, 8, 3, 11), 15, SoundEvents.ITEM_ARMOR_EQUIP_NETHERITE,
                    () -> Ingredient.ofItems(WITHER_ESSENCE),
                    List.of(new ArmorMaterial.Layer(Identifier.of(DragonRealmMod.MOD_ID, "wither"))),
                    3.5F, 0.1F));
    private static final int WITHER_DURABILITY = 40;

    public static final Item WITHER_HELMET = register("wither_helmet", witherArmor(ArmorItem.Type.HELMET));
    public static final Item WITHER_CHESTPLATE = register("wither_chestplate", witherArmor(ArmorItem.Type.CHESTPLATE));
    public static final Item WITHER_LEGGINGS = register("wither_leggings", witherArmor(ArmorItem.Type.LEGGINGS));
    public static final Item WITHER_BOOTS = register("wither_boots", witherArmor(ArmorItem.Type.BOOTS));

    // ---------------------------------------------------------------- gemas de las menas y sus armaduras
    public static final Item UMBRITE = register("umbrite", new Item(new Item.Settings().rarity(Rarity.UNCOMMON)));
    public static final Item DRACONITE = register("draconite", new Item(new Item.Settings().rarity(Rarity.RARE).fireproof()));
    public static final Item RESONITE = register("resonite", new Item(new Item.Settings().rarity(Rarity.EPIC).fireproof()));
    /** Lo suelta el cíclope; ingrediente de los tótems que salvan de morir. */
    public static final Item CYCLOPS_EYE = register("cyclops_eye", new Item(new Item.Settings().rarity(Rarity.UNCOMMON)));

    /** Defensa de netherita; cada mena es más difícil de conseguir y su armadura más dura. Se fabrican sobre armadura de diamante. */
    public static final RegistryEntry<ArmorMaterial> UMBRITE_ARMOR_MATERIAL = gemMaterial("umbrite", UMBRITE, 18, 3.0F, 0.1F);
    public static final RegistryEntry<ArmorMaterial> DRACONITE_ARMOR_MATERIAL = gemMaterial("draconite", DRACONITE, 20, 3.5F, 0.1F);
    public static final RegistryEntry<ArmorMaterial> RESONITE_ARMOR_MATERIAL = gemMaterial("resonite", RESONITE, 22, 4.0F, 0.15F);
    public static final List<Item> UMBRITE_ARMOR = gemArmor("umbrite", UMBRITE_ARMOR_MATERIAL, 38, Rarity.UNCOMMON, false);
    public static final List<Item> DRACONITE_ARMOR = gemArmor("draconite", DRACONITE_ARMOR_MATERIAL, 40, Rarity.RARE, true);
    public static final List<Item> RESONITE_ARMOR = gemArmor("resonite", RESONITE_ARMOR_MATERIAL, 44, Rarity.EPIC, true);

    /** Escamas del leviatán (las suelta al morir): armadura que deja respirar bajo el agua, herramientas y armas. */
    public static final Item LEVIATHAN_SCALE = register("leviathan_scale", new Item(new Item.Settings().rarity(Rarity.EPIC)));
    public static final RegistryEntry<ArmorMaterial> LEVIATHAN_ARMOR_MATERIAL = gemMaterial("leviathan", LEVIATHAN_SCALE, 20, 3.5F, 0.15F);
    public static final List<Item> LEVIATHAN_ARMOR = gemArmor("leviathan", LEVIATHAN_ARMOR_MATERIAL, 42, Rarity.EPIC, false);
    public static final Item LEVIATHAN_SWORD = register("leviathan_sword", new SwordItem(ModToolMaterials.LEVIATHAN, new Item.Settings().rarity(Rarity.EPIC)
            .attributeModifiers(SwordItem.createAttributeModifiers(ModToolMaterials.LEVIATHAN, 3, -2.4F))));
    public static final Item LEVIATHAN_PICKAXE = register("leviathan_pickaxe", new PickaxeItem(ModToolMaterials.LEVIATHAN, new Item.Settings().rarity(Rarity.EPIC)
            .attributeModifiers(PickaxeItem.createAttributeModifiers(ModToolMaterials.LEVIATHAN, 1.0F, -2.8F))));
    public static final Item LEVIATHAN_AXE = register("leviathan_axe", new AxeItem(ModToolMaterials.LEVIATHAN, new Item.Settings().rarity(Rarity.EPIC)
            .attributeModifiers(AxeItem.createAttributeModifiers(ModToolMaterials.LEVIATHAN, 5.0F, -3.0F))));
    public static final Item LEVIATHAN_SHOVEL = register("leviathan_shovel", new ShovelItem(ModToolMaterials.LEVIATHAN, new Item.Settings().rarity(Rarity.EPIC)
            .attributeModifiers(ShovelItem.createAttributeModifiers(ModToolMaterials.LEVIATHAN, 1.5F, -3.0F))));
    public static final Item LEVIATHAN_HOE = register("leviathan_hoe", new HoeItem(ModToolMaterials.LEVIATHAN, new Item.Settings().rarity(Rarity.EPIC)
            .attributeModifiers(HoeItem.createAttributeModifiers(ModToolMaterials.LEVIATHAN, -4.0F, 0.0F))));
    public static final List<Item> LEVIATHAN_TOOLS = List.of(LEVIATHAN_SWORD, LEVIATHAN_PICKAXE, LEVIATHAN_AXE, LEVIATHAN_SHOVEL, LEVIATHAN_HOE);

    public static RegistryEntry<ArmorMaterial> gemMaterial(String name, Item gem, int enchantability, float toughness, float knockback) {
        return Registry.registerReference(Registries.ARMOR_MATERIAL, Identifier.of(DragonRealmMod.MOD_ID, name),
                new ArmorMaterial(Util.defense(3, 6, 8, 3, 11), enchantability, SoundEvents.ITEM_ARMOR_EQUIP_NETHERITE,
                        () -> Ingredient.ofItems(gem), List.of(new ArmorMaterial.Layer(Identifier.of(DragonRealmMod.MOD_ID, name))),
                        toughness, knockback));
    }

    /** Casco, peto, grebas y botas. */
    public static List<Item> gemArmor(String name, RegistryEntry<ArmorMaterial> material, int durability, Rarity rarity, boolean fireproof) {
        return List.of(ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE, ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS).stream().map(type -> {
            Item.Settings settings = new Item.Settings().rarity(rarity).maxDamage(type.getMaxDamage(durability));
            if (fireproof) settings.fireproof();
            return register(name + "_" + type.getName(), new ArmorItem(material, type, settings));
        }).toList();
    }

    // ---------------------------------------------------------------- herramientas y armas
    public static final Item VOID_SWORD = register("void_sword", new SwordItem(ModToolMaterials.VOID,
            new Item.Settings().attributeModifiers(SwordItem.createAttributeModifiers(ModToolMaterials.VOID, 3, -2.4F))));
    public static final Item VOID_AXE = register("void_axe", new AxeItem(ModToolMaterials.VOID,
            new Item.Settings().attributeModifiers(AxeItem.createAttributeModifiers(ModToolMaterials.VOID, 5.0F, -3.0F))));
    public static final Item VOID_PICKAXE = register("void_pickaxe", new PickaxeItem(ModToolMaterials.VOID,
            new Item.Settings().attributeModifiers(PickaxeItem.createAttributeModifiers(ModToolMaterials.VOID, 1.0F, -2.8F))));
    public static final Item WITHER_SWORD = register("wither_sword", new WitherSwordItem(ModToolMaterials.WITHER,
            new Item.Settings().rarity(Rarity.EPIC).fireproof()
                    .attributeModifiers(SwordItem.createAttributeModifiers(ModToolMaterials.WITHER, 3, -2.4F))));
    public static final Item DRAGON_SWORD = register("dragon_sword", new DragonSwordItem(ModToolMaterials.DRAGON,
            new Item.Settings().rarity(Rarity.EPIC).fireproof()
                    .attributeModifiers(SwordItem.createAttributeModifiers(ModToolMaterials.DRAGON, 3, -2.4F))));

    public static final Item WARDEN_SWORD = register("warden_sword", new WardenSwordItem(ModToolMaterials.WARDEN,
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
        return register(id, new Item(new Item.Settings().rarity(Rarity.UNCOMMON)));
    }
    /** Tipos de mazo grande: prefijo, radio, fondo y multiplicador de durabilidad. */
    public record HammerKind(String prefix, int radius, int depth, int durability) {}
    public static final List<HammerKind> HAMMER_KINDS = List.of(new HammerKind("reinforced", 2, 1, 2),
            new HammerKind("impact", 1, 3, 3), new HammerKind("reinforced_impact", 2, 3, 4), new HammerKind("destructor", 2, 5, 6));
    /** Mazos grandes por material (vanilla y menas del mod) × tipo. */
    public static final List<Item> BIG_HAMMERS = bigHammers();

    private static List<Item> bigHammers() {
        List<Item> list = new java.util.ArrayList<>();
        Object[][] materials = {{"stone", ToolMaterials.STONE}, {"iron", ToolMaterials.IRON}, {"golden", ToolMaterials.GOLD},
                {"diamond", ToolMaterials.DIAMOND}, {"netherite", ToolMaterials.NETHERITE},
                {"umbrite", ModToolMaterials.UMBRITE}, {"draconite", ModToolMaterials.DRACONITE}, {"resonite", ModToolMaterials.RESONITE},
                {"leviathan", ModToolMaterials.LEVIATHAN}, {"jade", ModToolMaterials.JADE}, {"opal", ModToolMaterials.OPAL},
                {"garnet", ModToolMaterials.GARNET}};
        for (HammerKind kind : HAMMER_KINDS) for (Object[] m : materials) {
            ToolMaterial material = (ToolMaterial) m[1];
            Item.Settings settings = new Item.Settings().maxDamage(material.getDurability() * kind.durability());
            if (material == ToolMaterials.NETHERITE || material == ModToolMaterials.DRACONITE || material == ModToolMaterials.RESONITE) settings.fireproof();
            list.add(register(kind.prefix() + "_" + m[0] + "_hammer", new HammerItem(material, settings, kind.radius(), kind.depth())));
        }
        return List.copyOf(list);
    }

    private static Item hammer(String material, ToolMaterial toolMaterial, boolean fireproof) {
        Item.Settings settings = new Item.Settings();
        if (fireproof) settings.fireproof();
        return register(material + "_hammer", new HammerItem(toolMaterial, settings));
    }

    private static Item voidArmor(ArmorItem.Type type) {
        return new VoidArmorItem(VOID_ARMOR_MATERIAL, type,
                new Item.Settings().maxDamage(type.getMaxDamage(VOID_DURABILITY)));
    }

    private static Item wardenArmor(ArmorItem.Type type) {
        return new WardenArmorItem(WARDEN_ARMOR_MATERIAL, type,
                new Item.Settings().rarity(Rarity.EPIC).fireproof().maxDamage(type.getMaxDamage(WARDEN_DURABILITY)));
    }

    private static Item witherArmor(ArmorItem.Type type) {
        return new WitherArmorItem(WITHER_ARMOR_MATERIAL, type,
                new Item.Settings().rarity(Rarity.EPIC).fireproof().maxDamage(type.getMaxDamage(WITHER_DURABILITY)));
    }

    public static Item register(String name, Item item) {
        return Registry.register(Registries.ITEM, Identifier.of(DragonRealmMod.MOD_ID, name), item);
    }

    public static final ItemGroup GROUP = Registry.register(Registries.ITEM_GROUP,
            Identifier.of(DragonRealmMod.MOD_ID, "dragon_realm"),
            FabricItemGroup.builder()
                    .icon(() -> new ItemStack(VOID_SWORD))
                    .displayName(Text.translatable("itemGroup.mimod.dragon_realm"))
                    .entries((context, entries) -> {
                        entries.add(VOID_SHARD);
                        entries.add(WITHER_ESSENCE);
                        entries.add(DRAGON_HEART);
                        entries.add(WARDEN_INGOT);
                        entries.add(GUIDE_BOOK);
                        entries.add(QUEST_BOOK);
                        entries.add(EXPLORER_JOURNAL);
                        entries.add(com.mimod.rpg.WeaponUpgrade.FORGE_ITEM);
                        entries.add(REFINING_CRYSTAL);
                        entries.add(EXPERIENCE_FLASK);
                        Machines.FACTORIES.forEach(entries::add);
                        com.mimod.machine.Processing.items().forEach(entries::add);
                        entries.add(com.mimod.waystone.Waystones.WAYSTONE_ITEM);
                        entries.add(Storage.TERMINAL_ITEM);
                        entries.add(Storage.CABLE_ITEM);
                        entries.add(Storage.IMPORTER_ITEM);
                        entries.add(Storage.EXPORTER_ITEM);
                        com.mimod.storage.Drawers.items().forEach(entries::add);
                        entries.add(com.mimod.world.Guideposts.GUIDEPOST_ITEM);
                        entries.add(com.mimod.quest.Bounties.BOARD_ITEM);
                        com.mimod.dusk.DuskForest.items().forEach(entries::add);
                        entries.add(Storage.WIRELESS_TERMINAL);
                        entries.add(Backpacks.BACKPACK);
                        entries.add(Backpacks.EXCELLENT_BACKPACK);
                        com.mimod.backpack.BackpackUpgrades.ITEMS.forEach(entries::add);
                        entries.add(com.mimod.adventure.ForgeLord.FORGE_EMBER);
                        entries.add(com.mimod.farm.FoodBagItem.SMALL);
                        entries.add(com.mimod.farm.FoodBagItem.LARGE);
                        entries.add(com.mimod.world.GuardianTorch.TORCH_ITEM);
                        entries.add(com.mimod.world.Seasons.CALENDAR);
                        entries.add(com.mimod.world.PlayerHome.HOME_STONE_ITEM);
                        com.mimod.decor.Supplies.items().forEach(entries::add);
                        com.mimod.storage.BigChests.items().forEach(entries::add);
                        com.mimod.world.Woods.items().forEach(entries::add);
                        entries.add(UMBRITE);
                        entries.add(DRACONITE);
                        entries.add(RESONITE);
                        UMBRITE_ARMOR.forEach(entries::add);
                        DRACONITE_ARMOR.forEach(entries::add);
                        RESONITE_ARMOR.forEach(entries::add);
                        entries.add(LEVIATHAN_SCALE);
                        LEVIATHAN_ARMOR.forEach(entries::add);
                        BossFragments.all().forEach(entries::add);
                        entries.add(com.mimod.adventure.FinalBoss.REALM_SIGIL);
                        LEVIATHAN_TOOLS.forEach(entries::add);
                        entries.add(com.mimod.entity.Mounts.LEVIATHAN_EGG);
                        com.mimod.entity.ElementalDragons.items().forEach(entries::add);
                        OverworldGems.items().forEach(entries::add);
                        entries.add(CYCLOPS_EYE);
                        entries.add(com.mimod.item.totem.Totems.CORE);
                        com.mimod.gem.Gems.ITEMS.values().forEach(entries::add);
                        entries.add(com.mimod.gem.Gems.RUNIC_ENCHANTER_ITEM);
                        com.mimod.entity.ModEntities.BOSS_SUMMONS.forEach(entries::add);
                        entries.add(com.mimod.entity.ModEntities.ABYSSAL_EGG);
                        entries.add(com.mimod.village.ModVillagers.TOTEM_ALTAR_ITEM);
                        entries.add(com.mimod.village.VillagerLife.RING);
                        com.mimod.farm.Farming.ITEMS.forEach(entries::add);
                        for (var b : List.of(com.mimod.village.ModVillagers.SHOP_COUNTER, com.mimod.village.ModVillagers.COBBLER_BENCH, com.mimod.village.ModVillagers.TAILOR_TABLE, com.mimod.village.ModVillagers.TAVERN_COUNTER)) entries.add(b);
                        entries.add(com.mimod.world.Dungeons.EXPLORER_COMPASS);
                        entries.add(com.mimod.world.Dungeons.CORE_ITEM);
                        entries.add(com.mimod.world.Dungeons.PIGLIN_THRONE_ITEM);
                        entries.add(com.mimod.world.Dungeons.CRYSTAL_HEART_ITEM);
                        entries.add(com.mimod.world.Dungeons.ARENA_CORE_ITEM);
                        entries.add(com.mimod.world.Dungeons.ABYSS_THRONE_ITEM);
                        com.mimod.world.Dungeons.REALM_THRONES.forEach(entries::add);
                        com.mimod.farm.Fishing.ALL.forEach(entries::add);
                        entries.add(com.mimod.adventure.LichKing.LICH_BONE);
                        com.mimod.adventure.LichKing.BONE_ARMOR.forEach(entries::add);
                        com.mimod.world.RandomDungeons.items().forEach(entries::add);
                        entries.add(com.mimod.world.EndlessTower.SIGIL);
                        entries.add(Appearance.MIRROR);
                        com.mimod.magic.Magic.items().forEach(entries::add);
                        entries.add(com.mimod.world.Dungeons.CASTLE_THRONE_ITEM);
                        com.mimod.decor.Decorations.BLOCKS.forEach(entries::add);
                        com.mimod.guild.Guilds.BOARDS.forEach(entries::add);
                        entries.add(com.mimod.world.BiomeTowers.ALTAR_ITEM);
                        com.mimod.ore.OreApples.NORMAL.values().forEach(entries::add);
                        OreWeapons.ITEMS.values().forEach(list -> list.forEach(entries::add));
                        GemTools.all().forEach(entries::add);
                        entries.add(MAGNET);
                        entries.add(RESONITE_MAGNET);
                        ORE_BAGS.forEach(entries::add);
                        com.mimod.adventure.Adventures.items().forEach(entries::add);
                        com.mimod.ore.OreApples.ENCHANTED.values().forEach(entries::add);
                        com.mimod.item.totem.Totems.DEATH.forEach(entries::add);
                        com.mimod.item.totem.Totems.PASSIVE.forEach(entries::add);
                        entries.add(LIFE_RING);
                        entries.add(ECHO_RING);
                        entries.add(VITALITY_AMULET);
                        entries.add(VOID_BELT);
                        entries.add(DRAGON_TALISMAN);
                        entries.add(BANDIT_RING);
                        entries.add(PIGLIN_AMULET);
                        entries.add(ENDER_TALISMAN);
                        entries.add(VOID_LORD_RING);
                        entries.add(DRAGON_KNIGHT_BELT);
                        entries.add(SCULK_AMULET);
                        entries.add(FROST_TALISMAN);
                        entries.add(TIDE_PENDANT);
                        entries.add(DUSK_CROWN_RING);
                        com.mimod.artifact.Trinkets.ITEMS.forEach(entries::add);
                        com.mimod.farm.Ecology.items().forEach(entries::add);
                        com.mimod.world.StrangeCaves.items().forEach(entries::add);
                        com.mimod.farm.Cooking.items().forEach(entries::add);
                        com.mimod.farm.Winery.items().forEach(entries::add);
                        com.mimod.entity.Vessels.ITEMS.values().forEach(entries::add);
                        com.mimod.decor.SleepingBags.items().forEach(entries::add);
                        entries.add(LIGHTHOUSE_LENS);
                        entries.add(FOREMAN_LAMP);
                        entries.add(WITCH_RING);
                        entries.add(MONK_ROSARY);
                        entries.add(CAPTAIN_DOUBLOON);
                        entries.add(CHAMPION_LAUREL);
                        entries.add(GRAVEDIGGER_RING);
                        entries.add(LEVIATHAN_CROWN);
                        entries.add(VOID_SWORD);
                        entries.add(VOID_AXE);
                        entries.add(VOID_PICKAXE);
                        entries.add(VOID_HELMET);
                        entries.add(VOID_CHESTPLATE);
                        entries.add(VOID_LEGGINGS);
                        entries.add(VOID_BOOTS);
                        entries.add(WITHER_SWORD);
                        entries.add(DRAGON_SWORD);
                        HAMMERS.forEach(entries::add);
                        HAMMER_CORES.forEach(entries::add);
                        BIG_HAMMERS.forEach(entries::add);
                        entries.add(WARDEN_SWORD);
                        entries.add(WARDEN_HELMET);
                        entries.add(WARDEN_CHESTPLATE);
                        entries.add(WARDEN_LEGGINGS);
                        entries.add(WARDEN_BOOTS);
                        entries.add(WITHER_HELMET);
                        entries.add(WITHER_CHESTPLATE);
                        entries.add(WITHER_LEGGINGS);
                        entries.add(WITHER_BOOTS);
                        for (Block block : ModBlocks.WITH_ITEMS) entries.add(block);
                        for (Item egg : ModEntities.SPAWN_EGGS) entries.add(egg);
                    })
                    .build());

    public static void init() {
        HammerItem.registerAreaMining();
        OverworldGems.init();
        OreWeapons.init();
        GemTools.init();
        WitherArmorItem.registerRetaliation();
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
