package com.mimod.item;

import com.mimod.Register;
import com.mimod.artifact.ArtifactItem;
import com.mimod.artifact.ArtifactSlot;
import com.mimod.artifact.RelicItem;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ArmorMaterial;
import net.minecraft.item.Item;
import net.minecraft.item.ToolMaterial;
import net.minecraft.item.ToolMaterials;
import net.minecraft.loot.LootPool;
import net.minecraft.loot.entry.ItemEntry;
import net.minecraft.loot.function.SetCountLootFunction;
import net.minecraft.loot.provider.number.UniformLootNumberProvider;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.Rarity;

import java.util.ArrayList;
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

    // ---------------------------------------------------------------- armaduras del vacío, del Warden y del Wither (dureza: diamante 2, netherita 3)
    public static final RegistryEntry<ArmorMaterial> VOID_ARMOR_MATERIAL = Gear.material("void", VOID_SHARD, 15, 2.5F, 0.05F);
    public static final RegistryEntry<ArmorMaterial> WARDEN_ARMOR_MATERIAL = Gear.material("warden", WARDEN_INGOT, 15, 4.0F, 0.15F);
    /** Quien golpea al portador recibe Marchitamiento. */
    public static final RegistryEntry<ArmorMaterial> WITHER_ARMOR_MATERIAL = Gear.material("wither", WITHER_ESSENCE, 15, 3.5F, 0.1F);
    public static final List<Item> VOID_ARMOR = Gear.armor("void", VOID_ARMOR_MATERIAL, 35, Rarity.COMMON, false);
    public static final List<Item> WARDEN_ARMOR = Gear.armor("warden", WARDEN_ARMOR_MATERIAL, 42, Rarity.EPIC, true);
    public static final List<Item> WITHER_ARMOR = Gear.armor("wither", WITHER_ARMOR_MATERIAL, 40, Rarity.EPIC, true);

    // ---------------------------------------------------------------- gemas de las menas y sus armaduras
    public static final Item UMBRITE = Register.item("umbrite", new Item(new Item.Settings().rarity(Rarity.UNCOMMON)));
    public static final Item DRACONITE = Register.item("draconite", new Item(new Item.Settings().rarity(Rarity.RARE).fireproof()));
    public static final Item RESONITE = Register.item("resonite", new Item(new Item.Settings().rarity(Rarity.EPIC).fireproof()));
    /** Lo suelta el cíclope; ingrediente de los tótems que salvan de morir. */
    public static final Item CYCLOPS_EYE = Register.item("cyclops_eye", new Item(new Item.Settings().rarity(Rarity.UNCOMMON)));

    /** Defensa de netherita; cada mena es más difícil de conseguir y su armadura más dura. Se fabrican sobre armadura de diamante. */
    public static final RegistryEntry<ArmorMaterial> UMBRITE_ARMOR_MATERIAL = Gear.material("umbrite", UMBRITE, 18, 3.0F, 0.1F);
    public static final RegistryEntry<ArmorMaterial> DRACONITE_ARMOR_MATERIAL = Gear.material("draconite", DRACONITE, 20, 3.5F, 0.1F);
    public static final RegistryEntry<ArmorMaterial> RESONITE_ARMOR_MATERIAL = Gear.material("resonite", RESONITE, 22, 4.0F, 0.15F);
    public static final List<Item> UMBRITE_ARMOR = Gear.armor("umbrite", UMBRITE_ARMOR_MATERIAL, 38, Rarity.UNCOMMON, false);
    public static final List<Item> DRACONITE_ARMOR = Gear.armor("draconite", DRACONITE_ARMOR_MATERIAL, 40, Rarity.RARE, true);
    public static final List<Item> RESONITE_ARMOR = Gear.armor("resonite", RESONITE_ARMOR_MATERIAL, 44, Rarity.EPIC, true);

    /** Escamas del leviatán (las suelta al morir): armadura que deja respirar bajo el agua, herramientas y armas. */
    public static final Item LEVIATHAN_SCALE = Register.item("leviathan_scale", new Item(new Item.Settings().rarity(Rarity.EPIC)));
    public static final RegistryEntry<ArmorMaterial> LEVIATHAN_ARMOR_MATERIAL = Gear.material("leviathan", LEVIATHAN_SCALE, 20, 3.5F, 0.15F);
    public static final List<Item> LEVIATHAN_ARMOR = Gear.armor("leviathan", LEVIATHAN_ARMOR_MATERIAL, 42, Rarity.EPIC, false);
    public static final List<Item> LEVIATHAN_TOOLS = Gear.tools("leviathan", ModToolMaterials.LEVIATHAN, Rarity.EPIC);

    // ---------------------------------------------------------------- herramientas y armas
    public static final Item VOID_SWORD = Gear.tool("void", ModToolMaterials.VOID, Gear.Tool.SWORD, Rarity.COMMON, false);
    public static final Item VOID_AXE = Gear.tool("void", ModToolMaterials.VOID, Gear.Tool.AXE, Rarity.COMMON, false);
    public static final Item VOID_PICKAXE = Gear.tool("void", ModToolMaterials.VOID, Gear.Tool.PICKAXE, Rarity.COMMON, false);
    public static final Item WITHER_SWORD = Gear.tool("wither", ModToolMaterials.WITHER, Gear.Tool.SWORD, Rarity.EPIC, true);
    public static final Item DRAGON_SWORD = Gear.tool("dragon", ModToolMaterials.DRAGON, Gear.Tool.SWORD, Rarity.EPIC, true);
    public static final Item WARDEN_SWORD = Gear.tool("warden", ModToolMaterials.WARDEN, Gear.Tool.SWORD, Rarity.EPIC, true);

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
}
