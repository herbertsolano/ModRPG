package com.mimod.quest;

import com.mimod.quest.Quest.Chapter;
import com.mimod.quest.Quest.Type;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** Todas las misiones: contenido vanilla y del mod. Todas están disponibles desde el principio. */
public final class Quests {
    private Quests() {}

    private static final List<Quest> LIST = new ArrayList<>();
    public static final List<Quest> ALL = Collections.unmodifiableList(LIST);

    static {
        Chapter c = Chapter.SURVIVAL;
        add(c, Type.OBTAIN, "minecraft:iron_ingot", 16, "minecraft:bread", 16, 30);
        add(c, Type.KILL, "minecraft:zombie", 10, "minecraft:iron_ingot", 8, 40);
        add(c, Type.KILL, "minecraft:skeleton", 10, "minecraft:arrow", 32, 40);
        add(c, Type.KILL, "minecraft:creeper", 5, "minecraft:tnt", 4, 40);
        add(c, Type.KILL, "mimod:frost_creeper", 3, "minecraft:blue_ice", 4, 50);
        add(c, Type.KILL, "mimod:toxic_creeper", 3, "minecraft:slime_ball", 6, 50);
        add(c, Type.KILL, "mimod:storm_creeper", 2, "minecraft:lightning_rod", 2, 60);
        add(c, Type.KILL, "minecraft:spider", 8, "minecraft:string", 16, 30);
        add(c, Type.OBTAIN, "minecraft:diamond", 5, "minecraft:golden_apple", 2, 80);
        add(c, Type.OBTAIN, "minecraft:diamond_pickaxe", 1, "mimod:refining_crystal", 1, 60);
        add(c, Type.OBTAIN, "minecraft:iron_sword", 1, "mimod:refining_crystal", 1, 40);
        add(c, Type.OBTAIN, "minecraft:iron_axe", 1, "mimod:refining_crystal", 1, 40);
        add(c, Type.OBTAIN, "mimod:refining_crystal", 3, "minecraft:diamond", 2, 100);
        add(c, Type.KILL, "minecraft:enderman", 5, "minecraft:ender_pearl", 4, 60);
        add(c, Type.KILL, "mimod:mini_skeleton", 5, "minecraft:arrow", 24, 40);
        add(c, Type.KILL, "mimod:mini_creeper", 5, "minecraft:gunpowder", 8, 40);
        add(c, Type.KILL, "mimod:mini_spider", 5, "minecraft:string", 12, 40);
        add(c, Type.KILL, "mimod:mini_enderman", 3, "minecraft:ender_pearl", 3, 60);
        add(c, Type.KILL, "mimod:cyclops_king", 1, "mimod:refining_crystal", 4, 500);
        add(c, Type.KILL, "minecraft:husk", 10, "minecraft:experience_bottle", 12, 80);
        add(c, Type.KILL, "minecraft:drowned", 10, "minecraft:experience_bottle", 12, 80);
        add(c, Type.KILL, "mimod:crocodile", 2, "minecraft:turtle_scute", 2, 80);
        add(c, Type.KILL, "mimod:brown_bear", 1, "minecraft:honey_bottle", 3, 60);
        add(c, Type.KILL, "mimod:boar", 2, "minecraft:cooked_porkchop", 6, 50);
        add(c, Type.KILL, "mimod:bandit", 5, "minecraft:emerald", 6, 80);
        add(c, Type.EXPLORE, "mimod:bandit_camp", 1, "minecraft:saddle", 1, 100);
        add(c, Type.KILL, "mimod:bandit_chief", 1, "minecraft:diamond", 2, 150);
        add(c, Type.KILL, "mimod:scorpion", 3, "minecraft:milk_bucket", 1, 70);
        add(c, Type.KILL, "mimod:bog_lurker", 3, "minecraft:lily_pad", 4, 70);
        add(c, Type.KILL, "mimod:frost_wraith", 3, "minecraft:blue_ice", 4, 80);
        add(c, Type.VISIT, "minecraft:snowy_plains", 1, "minecraft:leather_boots", 1, 30);
        add(c, Type.VISIT, "minecraft:desert", 1, "minecraft:water_bucket", 1, 30);
        add(c, Type.KILL, "minecraft:stray", 5, "minecraft:leather_chestplate", 1, 60);
        add(c, Type.OBTAIN, "minecraft:leather", 16, "minecraft:saddle", 1, 40);
        add(c, Type.OBTAIN, "mimod:corn", 16, "mimod:tomato_seeds", 4, 40);
        add(c, Type.OBTAIN, "mimod:strawberry", 8, "mimod:cucumber_seeds", 4, 30);
        add(c, Type.OBTAIN, "mimod:ratatouille", 1, "mimod:peanut_seeds", 4, 50);
        add(c, Type.OBTAIN, "mimod:vegetable_soup", 1, "minecraft:golden_carrot", 4, 60);
        add(c, Type.OBTAIN, "mimod:cooked_boar", 4, "mimod:onion", 4, 30);
        add(c, Type.OBTAIN, "mimod:boar_stew", 1, "minecraft:bowl", 4, 50);
        add(c, Type.OBTAIN, "mimod:moose_roast", 1, "minecraft:golden_apple", 1, 80);
        add(c, Type.OBTAIN, "mimod:hunter_skewer", 2, "minecraft:saddle", 1, 60);
        add(c, Type.OBTAIN, "mimod:herbal_remedy", 1, "minecraft:glistering_melon_slice", 2, 60);
        add(c, Type.OBTAIN, "mimod:mandrake", 2, "minecraft:golden_carrot", 4, 120);
        add(c, Type.OBTAIN, "mimod:herbal_elixir", 1, "minecraft:golden_apple", 1, 200);
        add(c, Type.OBTAIN, "mimod:maple_log", 16, "mimod:maple_sapling", 2, 30);
        add(c, Type.OBTAIN, "minecraft:enchanting_table", 1, "minecraft:lapis_lazuli", 16, 60);

        c = Chapter.NETHER_END;
        add(c, Type.KILL, "mimod:ash_fowl", 6, "minecraft:feather", 16, 30);
        add(c, Type.KILL, "mimod:magma_creeper", 3, "minecraft:fire_charge", 8, 60);
        add(c, Type.KILL, "mimod:ender_creeper", 3, "minecraft:ender_pearl", 4, 80);
        add(c, Type.OBTAIN, "minecraft:netherite_sword", 1, "mimod:refining_crystal", 2, 200);
        add(c, Type.VISIT, "minecraft:the_nether", 1, "minecraft:gold_ingot", 8, 50);
        add(c, Type.KILL, "minecraft:blaze", 5, "minecraft:blaze_rod", 6, 60);
        add(c, Type.KILL, "minecraft:wither_skeleton", 5, "minecraft:wither_rose", 2, 80);
        add(c, Type.OBTAIN, "minecraft:netherite_ingot", 1, "mimod:refining_crystal", 2, 150);
        add(c, Type.KILL, "minecraft:wither", 1, "minecraft:nether_star", 1, 300);
        add(c, Type.VISIT, "minecraft:the_end", 1, "minecraft:ender_eye", 4, 80);
        add(c, Type.KILL, "minecraft:ender_dragon", 1, "minecraft:elytra", 1, 500);
        add(c, Type.KILL, "minecraft:warden", 1, "minecraft:echo_shard", 8, 400);
        add(c, Type.KILL, "mimod:magma_hound", 5, "minecraft:magma_cream", 6, 70);
        add(c, Type.KILL, "mimod:magma_bull", 3, "minecraft:cooked_beef", 12, 80);
        add(c, Type.KILL, "mimod:crimson_sheep", 5, "minecraft:red_wool", 8, 60);
        add(c, Type.KILL, "mimod:ember_hen", 8, "minecraft:blaze_powder", 4, 60);
        add(c, Type.KILL, "mimod:ash_hare", 6, "minecraft:rabbit_foot", 1, 60);
        add(c, Type.KILL, "mimod:basalt_goat", 4, "minecraft:goat_horn", 1, 90);
        add(c, Type.KILL, "mimod:soul_wisp", 5, "minecraft:soul_lantern", 4, 70);
        add(c, Type.KILL, "mimod:crimson_spider", 5, "minecraft:fermented_spider_eye", 4, 70);
        add(c, Type.EXPLORE, "mimod:piglin_fortress", 1, "minecraft:gold_block", 2, 150);
        add(c, Type.KILL, "mimod:piglin_king", 1, "minecraft:netherite_scrap", 4, 500);

        c = Chapter.DEPTHS;
        add(c, Type.KILL, "mimod:lost_miner", 5, "minecraft:raw_iron", 12, 40);
        add(c, Type.KILL, "mimod:mine_weaver", 5, "minecraft:cobweb", 4, 40);
        add(c, Type.KILL, "mimod:shaft_wraith", 3, "minecraft:lantern", 4, 50);
        add(c, Type.KILL, "mimod:ore_slime", 5, "minecraft:raw_gold", 8, 40);
        add(c, Type.KILL, "mimod:mine_worm", 10, "minecraft:torch", 32, 40);
        add(c, Type.OBTAIN, "mimod:jade", 8, "minecraft:emerald", 4, 80);
        add(c, Type.OBTAIN, "mimod:opal", 8, "minecraft:heart_of_the_sea", 1, 80);
        add(c, Type.OBTAIN, "mimod:garnet", 8, "minecraft:blaze_rod", 4, 80);
        add(c, Type.OBTAIN, "mimod:garnet_sword", 1, "minecraft:experience_bottle", 8, 100);

        c = Chapter.VOID_LANDS;
        add(c, Type.VISIT, "mimod:void_lands", 1, "mimod:void_shard", 4, 80);
        add(c, Type.KILL, "mimod:void_watcher", 5, "minecraft:ender_pearl", 6, 80);
        add(c, Type.KILL, "mimod:void_crossbowman", 5, "minecraft:arrow", 64, 80);
        add(c, Type.KILL, "mimod:crystal_stalker", 5, "minecraft:amethyst_shard", 16, 80);
        add(c, Type.KILL, "mimod:abyssal_dragon", 1, "mimod:refining_crystal", 2, 200);
        add(c, Type.OBTAIN, "mimod:void_shard", 16, "mimod:refining_crystal", 1, 120);
        add(c, Type.KILL, "mimod:void_sorcerer", 1, "minecraft:totem_of_undying", 1, 250);
        add(c, Type.KILL, "mimod:void_wyvern", 3, "minecraft:dragon_breath", 3, 120);
        add(c, Type.KILL, "mimod:void_bison", 4, "minecraft:cooked_beef", 16, 60);
        add(c, Type.KILL, "mimod:void_titan", 1, "mimod:refining_crystal", 3, 400);
        add(c, Type.OBTAIN, "mimod:umbrite", 8, "mimod:refining_crystal", 1, 150);
        add(c, Type.EXPLORE, "mimod:void_fortress", 1, "mimod:refining_crystal", 2, 250);
        add(c, Type.KILL, "mimod:void_lord", 1, "minecraft:enchanted_golden_apple", 2, 600);
        add(c, Type.OBTAIN, "mimod:abyssal_egg", 1, "minecraft:cooked_beef", 32, 300);

        c = Chapter.DRAGON_REALM;
        add(c, Type.OBTAIN, "minecraft:gold_block", 4, "minecraft:cooked_beef", 16, 80);
        add(c, Type.VISIT, "mimod:dragon_realm", 1, "minecraft:golden_apple", 3, 100);
        add(c, Type.KILL, "mimod:dragon_knight", 1, "mimod:refining_crystal", 2, 250);
        add(c, Type.OBTAIN, "mimod:dragon_heart", 1, "minecraft:enchanted_golden_apple", 1, 300);
        add(c, Type.OBTAIN, "mimod:dragon_sword", 1, "mimod:refining_crystal", 3, 300);
        add(c, Type.OBTAIN, "mimod:draconite", 6, "mimod:refining_crystal", 2, 200);
        add(c, Type.OBTAIN, "mimod:draconite_chestplate", 1, "mimod:refining_crystal", 2, 250);
        add(c, Type.EXPLORE, "mimod:dragon_citadel", 1, "minecraft:enchanted_golden_apple", 1, 300);

        c = Chapter.SCULK_ABYSS;
        add(c, Type.VISIT, "mimod:sculk_abyss", 1, "minecraft:echo_shard", 4, 150);
        add(c, Type.KILL, "mimod:sculk_stalker", 8, "minecraft:sculk_catalyst", 1, 120);
        add(c, Type.KILL, "mimod:sculk_mite", 15, "minecraft:experience_bottle", 16, 100);
        add(c, Type.KILL, "mimod:deep_crawler", 6, "minecraft:spider_eye", 8, 120);
        add(c, Type.KILL, "mimod:echo_archer", 6, "minecraft:spectral_arrow", 32, 120);
        add(c, Type.KILL, "mimod:echo_wraith", 6, "minecraft:phantom_membrane", 6, 120);
        add(c, Type.KILL, "mimod:sculk_brute", 3, "mimod:refining_crystal", 2, 250);
        add(c, Type.OBTAIN, "mimod:warden_ingot", 4, "mimod:refining_crystal", 3, 400);
        add(c, Type.OBTAIN, "mimod:resonite", 4, "mimod:refining_crystal", 2, 250);
        add(c, Type.EXPLORE, "mimod:sculk_cathedral", 1, "mimod:refining_crystal", 3, 350);
        add(c, Type.KILL, "mimod:sculk_queen", 1, "minecraft:enchanted_golden_apple", 2, 600);
        
        c = Chapter.EXPLORATION;
        add(c, Type.EXPLORE, "mimod:traveler_camp", 1, "minecraft:cooked_beef", 8, 40);
        add(c, Type.KILL, "mimod:crystal_hare", 4, "minecraft:amethyst_shard", 12, 40);
        add(c, Type.EXPLORE, "mimod:grand_castle", 1, "minecraft:diamond", 4, 200);
        add(c, Type.OBTAIN, "mimod:hunters_board", 1, "minecraft:emerald", 4, 30);
        add(c, Type.KILL, "mimod:castle_emperor", 1, "minecraft:nether_star", 2, 1500);
        add(c, Type.EXPLORE, "mimod:stone_ruin", 1, "minecraft:emerald", 4, 50);
        add(c, Type.EXPLORE, "mimod:abandoned_cabin", 1, "minecraft:experience_bottle", 8, 50);
        add(c, Type.OBTAIN, "mimod:waystone", 1, "minecraft:ender_pearl", 4, 60);
        add(c, Type.OBTAIN, "mimod:sloop", 1, "minecraft:cooked_cod", 8, 80);
        add(c, Type.OBTAIN, "mimod:galleon", 1, "minecraft:emerald", 12, 160);
        add(c, Type.OBTAIN, "mimod:airship", 1, "minecraft:coal_block", 4, 160);
        add(c, Type.OBTAIN, "mimod:gyrocopter", 1, "minecraft:coal_block", 4, 160);
        add(c, Type.OBTAIN, "mimod:explorer_compass", 1, "minecraft:emerald", 6, 80);
        add(c, Type.EXPLORE, "mimod:dungeon", 1, "minecraft:golden_apple", 2, 150);
        add(c, Type.VISIT, "mimod:crystal_forest", 1, "minecraft:amethyst_shard", 8, 60);
        for (String cave : new String[] {"magnetic_caves", "toxic_caves", "primal_caves"}) add(c, Type.VISIT, "mimod:" + cave, 1, "minecraft:emerald", 6, 80);
        add(c, Type.KILL, "mimod:lodestone_brute", 3, "minecraft:emerald", 5, 70);
        add(c, Type.KILL, "mimod:toxic_crawler", 4, "minecraft:emerald", 5, 70);
        add(c, Type.KILL, "mimod:primal_stalker", 4, "minecraft:emerald", 5, 70);
        add(c, Type.OBTAIN, "mimod:magnetic_gauntlet", 1, "minecraft:emerald", 8, 100);
        add(c, Type.OBTAIN, "mimod:amber", 8, "mimod:raptor_egg", 1, 150);
        add(c, Type.KILL, "minecraft:pillager", 10, "minecraft:emerald", 8, 100);
        add(c, Type.KILL, "minecraft:vindicator", 5, "minecraft:emerald", 10, 120);
        add(c, Type.KILL, "minecraft:ravager", 1, "mimod:enchanted_emerald_apple", 1, 200);
        add(c, Type.KILL, "mimod:cyclops", 1, "mimod:totem_core", 1, 120);
        add(c, Type.OBTAIN, "mimod:cyclops_eye", 5, "mimod:refining_crystal", 2, 300);
        add(c, Type.OBTAIN, "mimod:life_totem", 1, "minecraft:totem_of_undying", 1, 200);
        add(c, Type.OBTAIN, "mimod:night_totem", 1, "minecraft:golden_carrot", 16, 100);
        add(c, Type.EXPLORE, "mimod:wizard_tower", 1, "minecraft:lapis_lazuli", 16, 120);
        add(c, Type.KILL, "mimod:archmage", 1, "mimod:refining_crystal", 3, 500);
        add(c, Type.EXPLORE, "mimod:void_shipwreck", 1, "minecraft:prismarine_crystals", 8, 100);
        add(c, Type.EXPLORE, "mimod:sunken_temple", 1, "minecraft:sponge", 4, 150);
        add(c, Type.KILL, "mimod:void_guardian", 3, "minecraft:heart_of_the_sea", 1, 200);
        add(c, Type.KILL, "mimod:corrupted_golem", 1, "minecraft:diamond", 4, 250);
        add(c, Type.VISIT, "mimod:sky_realm", 1, "mimod:roc_feather", 2, 120);
        add(c, Type.VISIT, "mimod:sea_abyss", 1, "minecraft:nautilus_shell", 3, 120);
        add(c, Type.VISIT, "mimod:dusk_forest", 1, "minecraft:glow_berries", 8, 120);
        add(c, Type.VISIT, "mimod:dusk_glacier", 1, "mimod:jerky", 6, 200);
        add(c, Type.KILL, "mimod:minotaur", 3, "minecraft:leather", 6, 150);
        add(c, Type.KILL, "mimod:naga", 1, "mimod:naga_scale", 4, 300);
        add(c, Type.KILL, "mimod:hydra", 1, "minecraft:diamond", 3, 600);
        add(c, Type.KILL, "mimod:snow_queen", 1, "minecraft:diamond", 5, 800);
        add(c, Type.OBTAIN, "mimod:firefly_jar", 1, "minecraft:glass_bottle", 4, 60);
        add(c, Type.OBTAIN, "mimod:jerky", 4, "minecraft:string", 8, 60);
        add(c, Type.OBTAIN, "mimod:copper_nugget", 9, "minecraft:copper_ingot", 2, 60);
        add(c, Type.VISIT, "mimod:coral_depths", 1, "minecraft:tropical_fish", 4, 100);
        add(c, Type.OBTAIN, "minecraft:prismarine_crystals", 16, "minecraft:cod", 8, 80);
        add(c, Type.KILL, "mimod:leviathan", 1, "minecraft:trident", 1, 1000);
        add(c, Type.OBTAIN, "mimod:leviathan_scale", 8, "mimod:refining_crystal", 3, 400);
        add(c, Type.OBTAIN, "mimod:leviathan_egg", 1, "minecraft:heart_of_the_sea", 1, 500);
        add(c, Type.KILL, "mimod:fire_dragon", 1, "minecraft:gold_block", 2, 300);
        add(c, Type.KILL, "mimod:ice_dragon", 1, "minecraft:blue_ice", 16, 300);
        add(c, Type.KILL, "mimod:lightning_dragon", 1, "minecraft:lightning_rod", 4, 300);
        add(c, Type.OBTAIN, "mimod:fire_dragon_scale", 16, "minecraft:diamond", 4, 300);
        add(c, Type.OBTAIN, "mimod:fire_dragon_egg", 1, "minecraft:golden_apple", 2, 500);
        add(c, Type.KILL, "mimod:roc", 3, "minecraft:phantom_membrane", 4, 120);
        add(c, Type.EXPLORE, "mimod:wind_temple", 1, "mimod:wind_totem", 1, 200);
        add(c, Type.VISIT, "mimod:sky_gardens", 1, "minecraft:cherry_sapling", 4, 100);
        add(c, Type.VISIT, "mimod:frost_spires", 1, "minecraft:blue_ice", 4, 120);
        add(c, Type.EXPLORE, "mimod:biome_tower_sky_gardens", 1, "minecraft:golden_apple", 2, 150);
        add(c, Type.KILL, "mimod:cherry_guardian", 1, "mimod:jade", 6, 300);
        add(c, Type.EXPLORE, "mimod:biome_tower_frost_spires", 1, "minecraft:diamond", 3, 150);
        add(c, Type.KILL, "mimod:frost_queen", 1, "mimod:opal", 6, 300);
        add(c, Type.EXPLORE, "mimod:dwarf_city", 1, "minecraft:iron_block", 2, 150);
        add(c, Type.EXPLORE, "mimod:wishing_well", 1, "minecraft:emerald", 6, 60);
        add(c, Type.EXPLORE, "mimod:crystal_geode", 1, "mimod:glow_crystal", 4, 120);
        add(c, Type.KILL, "mimod:crystal_golem", 1, "mimod:refining_crystal", 3, 400);
        add(c, Type.OBTAIN, "mimod:treasure_map", 1, "minecraft:gold_ingot", 6, 60);
        add(c, Type.EXPLORE, "mimod:biome_tower_forest", 1, "minecraft:iron_ingot", 8, 80);
        add(c, Type.EXPLORE, "mimod:biome_tower_desert", 1, "minecraft:gold_ingot", 8, 100);
        add(c, Type.EXPLORE, "mimod:biome_tower_snow", 1, "minecraft:blue_ice", 4, 100);
        add(c, Type.EXPLORE, "mimod:biome_tower_jungle", 1, "minecraft:cocoa_beans", 8, 120);
        add(c, Type.EXPLORE, "mimod:biome_tower_swamp", 1, "minecraft:slime_ball", 8, 120);
        add(c, Type.EXPLORE, "mimod:biome_tower_savanna", 1, "minecraft:saddle", 1, 120);
        add(c, Type.EXPLORE, "mimod:biome_tower_mountain", 1, "minecraft:emerald", 8, 150);
        add(c, Type.EXPLORE, "mimod:biome_tower_ocean", 1, "minecraft:heart_of_the_sea", 1, 200);
        add(c, Type.EXPLORE, "mimod:medieval_village", 1, "minecraft:emerald", 10, 100);
        add(c, Type.EXPLORE, "mimod:underground_ruins", 1, "minecraft:lantern", 4, 80);
        add(c, Type.EXPLORE, "mimod:crypt", 1, "minecraft:bone_block", 4, 100);
        add(c, Type.EXPLORE, "mimod:buried_temple", 1, "minecraft:gold_ingot", 10, 120);
        add(c, Type.EXPLORE, "mimod:lost_city", 1, "minecraft:diamond", 2, 200);
        add(c, Type.EXPLORE, "mimod:dragon_roost_fire", 1, "minecraft:gold_block", 2, 250);
        add(c, Type.EXPLORE, "mimod:dragon_roost_ice", 1, "minecraft:gold_block", 2, 250);
        add(c, Type.EXPLORE, "mimod:dragon_roost_lightning", 1, "minecraft:gold_block", 2, 250);
        add(c, Type.EXPLORE, "mimod:dragon_hoard_cave", 1, "minecraft:diamond", 3, 300);
        add(c, Type.EXPLORE, "mimod:dragon_hunter_camp", 1, "minecraft:emerald", 8, 120);
        add(c, Type.EXPLORE, "mimod:lighthouse", 1, "minecraft:spyglass", 1, 80);
        add(c, Type.EXPLORE, "mimod:abandoned_mine", 1, "minecraft:diamond_pickaxe", 1, 150);
        add(c, Type.EXPLORE, "mimod:witch_tower", 1, "mimod:herbal_elixir", 1, 120);
        add(c, Type.EXPLORE, "mimod:mountain_monastery", 1, "minecraft:experience_bottle", 8, 150);
        add(c, Type.EXPLORE, "mimod:pirate_ship", 1, "mimod:treasure_map", 1, 120);
        add(c, Type.EXPLORE, "mimod:gladiator_arena", 1, "minecraft:golden_apple", 2, 200);
        add(c, Type.EXPLORE, "mimod:cursed_cemetery", 1, "minecraft:golden_apple", 1, 120);
        add(c, Type.EXPLORE, "mimod:abyss_temple", 1, "minecraft:heart_of_the_sea", 1, 300);
        add(c, Type.OBTAIN, "mimod:trout", 5, "minecraft:emerald", 3, 40);
        add(c, Type.OBTAIN, "mimod:abyss_eel", 3, "minecraft:emerald", 6, 80);
        add(c, Type.OBTAIN, "mimod:golden_koi", 1, "minecraft:diamond", 3, 250);
        add(c, Type.VISIT, "mimod:dungeon", 1, "mimod:dungeon_key", 1, 150);
        add(c, Type.OBTAIN, "mimod:boss_key", 1, "minecraft:diamond", 3, 200);
        add(c, Type.KILL, "mimod:lich_king", 1, "minecraft:diamond_block", 1, 500);
        add(c, Type.OBTAIN, "mimod:lich_bone_chestplate", 1, "minecraft:experience_bottle", 16, 200);
        add(c, Type.KILL, "mimod:cemetery_ghost", 5, "minecraft:emerald", 5, 80);
        add(c, Type.EXPLORE, "mimod:abyss_shipwreck", 1, "minecraft:nautilus_shell", 2, 150);
        add(c, Type.EXPLORE, "mimod:coral_ruins", 1, "minecraft:prismarine_crystals", 8, 100);
        add(c, Type.EXPLORE, "mimod:matriarch_nest", 1, "minecraft:diamond", 3, 250);
        add(c, Type.EXPLORE, "mimod:herald_bastion", 1, "minecraft:diamond", 3, 250);
        add(c, Type.EXPLORE, "mimod:echo_sanctum", 1, "minecraft:echo_shard", 3, 250);
        add(c, Type.EXPLORE, "mimod:weaver_lair", 1, "minecraft:echo_shard", 3, 250);
        add(c, Type.EXPLORE, "mimod:kraken_grotto", 1, "minecraft:heart_of_the_sea", 1, 250);
        add(c, Type.KILL, "mimod:dragon_matriarch", 1, "minecraft:netherite_ingot", 1, 600);
        add(c, Type.KILL, "mimod:scale_herald", 1, "minecraft:netherite_ingot", 1, 600);
        add(c, Type.KILL, "mimod:echo_guardian", 1, "minecraft:netherite_ingot", 1, 600);
        add(c, Type.KILL, "mimod:sculk_weaver", 1, "minecraft:netherite_ingot", 1, 600);
        add(c, Type.KILL, "mimod:abyssal_kraken", 1, "minecraft:netherite_ingot", 1, 600);
        add(c, Type.OBTAIN, "mimod:abyssal_kraken_fragment", 1, "minecraft:diamond", 5, 300);
        add(c, Type.OBTAIN, "minecraft:experience_bottle", 10, "mimod:refining_crystal", 1, 150);
        add(c, Type.OBTAIN, "mimod:ultimate_helmet", 1, "minecraft:netherite_ingot", 2, 1000);
        add(c, Type.OBTAIN, "mimod:ultimate_chestplate", 1, "minecraft:netherite_ingot", 2, 1000);
        add(c, Type.OBTAIN, "mimod:ultimate_leggings", 1, "minecraft:netherite_ingot", 2, 1000);
        add(c, Type.OBTAIN, "mimod:ultimate_boots", 1, "minecraft:netherite_ingot", 2, 1000);
        add(c, Type.OBTAIN, "mimod:realm_sigil", 1, "minecraft:enchanted_golden_apple", 2, 1000);
        add(c, Type.KILL, "mimod:realm_devourer", 1, "minecraft:nether_star", 2, 5000);
        add(c, Type.OBTAIN, "mimod:tower_sigil", 1, "minecraft:diamond", 4, 300);
        add(c, Type.OBTAIN, "mimod:appearance_mirror", 1, "minecraft:amethyst_shard", 8, 80);
        add(c, Type.OBTAIN, "minecraft:diamond_chestplate", 1, "minecraft:experience_bottle", 16, 150);
        add(c, Type.OBTAIN, "minecraft:netherite_chestplate", 1, "minecraft:experience_bottle", 32, 400);
        add(c, Type.OBTAIN, "mimod:ice_dragon_egg", 1, "minecraft:saddle", 1, 400);
        add(c, Type.OBTAIN, "mimod:lightning_dragon_egg", 1, "minecraft:golden_carrot", 16, 400);
        add(c, Type.EXPLORE, "mimod:inn", 1, "minecraft:cake", 1, 80);
        add(c, Type.EXPLORE, "mimod:campsite", 1, "minecraft:cooked_beef", 8, 60);
        add(c, Type.EXPLORE, "mimod:farmstead", 1, "minecraft:golden_carrot", 6, 80);
        add(c, Type.EXPLORE, "mimod:watchtower", 1, "minecraft:spyglass", 1, 90);
        add(c, Type.EXPLORE, "mimod:mausoleum", 1, "minecraft:golden_apple", 1, 140);
        add(c, Type.EXPLORE, "mimod:supply_cache", 1, "minecraft:iron_ingot", 6, 60);
        add(c, Type.EXPLORE, "mimod:guidepost", 1, "minecraft:compass", 1, 50);
        add(c, Type.OBTAIN, "mimod:guidepost", 1, "minecraft:map", 2, 40);
        add(c, Type.KILL, "mimod:mimic", 1, "mimod:magnet_charm", 1, 150);
        add(c, Type.OBTAIN, "mimod:return_totem", 1, "minecraft:ender_pearl", 8, 200);
        add(c, Type.OBTAIN, "mimod:leech_ring", 1, "minecraft:golden_apple", 2, 150);
        add(c, Type.KILL, "mimod:coconut_crab", 3, "mimod:coconut_slice", 6, 60);
        add(c, Type.KILL, "mimod:raccoon", 1, "minecraft:sweet_berries", 8, 40);
        add(c, Type.KILL, "mimod:pangolin", 1, "minecraft:spider_eye", 4, 40);
        add(c, Type.KILL, "mimod:mole", 1, "minecraft:iron_nugget", 6, 40);
        add(c, Type.OBTAIN, "minecraft:skeleton_skull", 1, "minecraft:candle", 4, 50);
        add(c, Type.OBTAIN, "mimod:forge_ember", 1, "minecraft:magma_block", 4, 60);
        add(c, Type.OBTAIN, "mimod:large_food_bag", 1, "minecraft:cooked_beef", 8, 50);
        add(c, Type.OBTAIN, "mimod:home_stone", 1, "mimod:oak_chair", 2, 80);
        add(c, Type.OBTAIN, "mimod:calendar", 1, "minecraft:bone_meal", 32, 40);
        add(c, Type.OBTAIN, "mimod:guardian_torch", 1, "minecraft:glowstone_dust", 8, 50);
        add(c, Type.OBTAIN, "mimod:jar", 1, "minecraft:cookie", 8, 30);
        add(c, Type.KILL, "mimod:forge_lord", 1, "minecraft:netherite_scrap", 2, 400);
        add(c, Type.OBTAIN, "mimod:red_grapes", 16, "mimod:trellis", 8, 60);
        add(c, Type.OBTAIN, "mimod:wine_barrel", 1, "minecraft:sugar", 8, 60);
        add(c, Type.OBTAIN, "mimod:red_wine", 4, "minecraft:emerald", 6, 100);
        add(c, Type.OBTAIN, "mimod:mead", 4, "minecraft:honeycomb", 8, 100);
        add(c, Type.OBTAIN, "mimod:maple_syrup", 4, "minecraft:egg", 8, 60);
        add(c, Type.OBTAIN, "mimod:seashell", 8, "minecraft:prismarine_shard", 6, 50);
        add(c, Type.OBTAIN, "mimod:prickly_pear", 4, "minecraft:cactus", 8, 40);
        add(c, Type.OBTAIN, "minecraft:spyglass", 1, "minecraft:emerald", 8, 60);
        add(c, Type.OBTAIN, "mimod:bounty_board", 1, "minecraft:emerald", 4, 40);
        add(c, Type.OBTAIN, "mimod:beef_stew", 1, "minecraft:bowl", 4, 60);
        add(c, Type.OBTAIN, "mimod:burger", 2, "minecraft:emerald", 4, 50);
        add(c, Type.OBTAIN, "mimod:sleeping_bag", 1, "minecraft:white_wool", 6, 40);
        add(c, Type.OBTAIN, "mimod:magnet_backpack_upgrade", 1, "minecraft:leather", 8, 40);
        add(c, Type.OBTAIN, "minecraft:rabbit_stew", 1, "minecraft:golden_carrot", 4, 30);
        add(c, Type.EXPLORE, "mimod:badlands_pyramid", 1, "minecraft:gold_block", 2, 200);
        add(c, Type.EXPLORE, "mimod:end_shipwreck", 1, "minecraft:shulker_shell", 2, 250);
        add(c, Type.EXPLORE, "mimod:basalt_hut", 1, "minecraft:gold_ingot", 6, 120);
        add(c, Type.EXPLORE, "mimod:blackstone_ruin", 1, "minecraft:gilded_blackstone", 2, 120);
        add(c, Type.EXPLORE, "mimod:nether_camp", 1, "minecraft:fire_charge", 6, 120);
        add(c, Type.EXPLORE, "mimod:wart_farm", 1, "minecraft:nether_wart", 16, 120);
        add(c, Type.EXPLORE, "mimod:giant_ribcage", 1, "minecraft:bone_block", 8, 120);
        add(c, Type.EXPLORE, "mimod:quartz_spires", 1, "minecraft:quartz", 24, 120);
        add(c, Type.EXPLORE, "mimod:anchor_altar", 1, "minecraft:crying_obsidian", 4, 120);
        add(c, Type.EXPLORE, "mimod:lava_shrine", 1, "minecraft:magma_cream", 6, 120);
        add(c, Type.OBTAIN, "mimod:leviathan_crown", 1, "minecraft:diamond", 4, 300);
        add(c, Type.OBTAIN, "mimod:champion_laurel", 1, "minecraft:diamond", 2, 200);
        add(c, Type.OBTAIN, "mimod:gravedigger_ring", 1, "minecraft:emerald", 8, 150);
        add(c, Type.KILL, "mimod:grave_wraith", 4, "minecraft:emerald", 4, 60);
        add(c, Type.KILL, "mimod:highland_troll", 2, "minecraft:emerald", 4, 60);
        add(c, Type.KILL, "mimod:thorn_stalker", 4, "minecraft:emerald", 4, 60);
        add(c, Type.KILL, "mimod:ember_imp", 4, "minecraft:emerald", 4, 60);
        add(c, Type.KILL, "mimod:basalt_brute", 2, "minecraft:emerald", 4, 60);
        add(c, Type.KILL, "mimod:soul_crawler", 4, "minecraft:emerald", 4, 60);
        add(c, Type.KILL, "mimod:ender_crawler", 4, "minecraft:emerald", 4, 60);
        add(c, Type.KILL, "mimod:end_sentinel", 2, "minecraft:emerald", 4, 60);
        add(c, Type.KILL, "mimod:chorus_wisp", 4, "minecraft:emerald", 4, 60);
        add(c, Type.KILL, "mimod:void_prowler", 4, "minecraft:emerald", 4, 60);
        add(c, Type.KILL, "mimod:ashen_brute", 2, "minecraft:emerald", 4, 60);
        add(c, Type.KILL, "mimod:prism_wisp", 4, "minecraft:emerald", 4, 60);
        add(c, Type.KILL, "mimod:drake_warrior", 2, "minecraft:emerald", 4, 60);
        add(c, Type.KILL, "mimod:wyrmling", 4, "minecraft:emerald", 4, 60);
        add(c, Type.KILL, "mimod:scale_shaman", 4, "minecraft:emerald", 4, 60);
        add(c, Type.KILL, "mimod:echo_crawler", 4, "minecraft:emerald", 4, 60);
        add(c, Type.KILL, "mimod:sculk_horror", 2, "minecraft:emerald", 4, 60);
        add(c, Type.KILL, "mimod:resonant_wisp", 4, "minecraft:emerald", 4, 60);
        add(c, Type.KILL, "mimod:storm_harpy", 4, "minecraft:emerald", 4, 60);
        add(c, Type.KILL, "mimod:cloud_ram", 4, "minecraft:emerald", 4, 60);
        add(c, Type.KILL, "mimod:frost_sprite", 4, "minecraft:emerald", 4, 60);
        add(c, Type.KILL, "mimod:abyss_angler", 4, "minecraft:emerald", 4, 60);
        add(c, Type.KILL, "mimod:coral_brute", 2, "minecraft:emerald", 4, 60);
        add(c, Type.KILL, "mimod:trench_crab", 4, "minecraft:emerald", 4, 60);
        
        c = Chapter.INVENTIONS;
        add(c, Type.OBTAIN, "mimod:oak_chair", 2, "minecraft:oak_log", 16, 20);
        add(c, Type.OBTAIN, "mimod:fireplace", 1, "minecraft:bread", 8, 40);
        add(c, Type.OBTAIN, "mimod:experience_flask", 1, "minecraft:experience_bottle", 8, 40);
        add(c, Type.OBTAIN, "mimod:basic_factory_furnace", 1, "minecraft:coal_block", 4, 60);
        add(c, Type.OBTAIN, "mimod:elite_factory_furnace", 1, "mimod:refining_crystal", 2, 250);
        add(c, Type.OBTAIN, "mimod:draconic_factory_furnace", 1, "mimod:refining_crystal", 4, 400);
        add(c, Type.OBTAIN, "mimod:storage_terminal", 1, "minecraft:chest", 8, 60);
        add(c, Type.OBTAIN, "mimod:storage_cable", 16, "minecraft:barrel", 4, 80);
        add(c, Type.OBTAIN, "mimod:storage_importer", 1, "minecraft:hopper", 2, 120);
        add(c, Type.OBTAIN, "mimod:storage_exporter", 1, "minecraft:redstone", 16, 120);
        add(c, Type.OBTAIN, "mimod:oak_drawer", 4, "minecraft:oak_log", 16, 60);
        add(c, Type.OBTAIN, "mimod:compacting_drawer_3", 1, "minecraft:iron_ingot", 12, 120);
        add(c, Type.OBTAIN, "mimod:drawer_controller", 1, "mimod:capacity_1_upgrade", 1, 150);
        add(c, Type.OBTAIN, "minecraft:enchanted_golden_apple", 1, "minecraft:emerald", 24, 200);
        add(c, Type.OBTAIN, "minecraft:netherite_upgrade_smithing_template", 1, "minecraft:gold_ingot", 16, 200);
        add(c, Type.OBTAIN, "mimod:wireless_terminal", 1, "minecraft:ender_pearl", 4, 100);
        add(c, Type.OBTAIN, "mimod:backpack", 1, "minecraft:leather", 12, 40);
        add(c, Type.OBTAIN, "mimod:excellent_backpack", 1, "minecraft:diamond", 4, 200);
        add(c, Type.OBTAIN, "mimod:umbrite_chestplate", 1, "mimod:refining_crystal", 1, 150);
        add(c, Type.OBTAIN, "mimod:ruby", 1, "minecraft:redstone_block", 4, 60);
        add(c, Type.OBTAIN, "mimod:runic_enchanter", 1, "minecraft:emerald", 12, 150);
        add(c, Type.OBTAIN, "mimod:totem_altar", 1, "minecraft:emerald", 8, 80);
        add(c, Type.OBTAIN, "mimod:tavern_counter", 1, "minecraft:cake", 1, 60);
        add(c, Type.OBTAIN, "mimod:engagement_ring", 1, "minecraft:poppy", 12, 80);
        add(c, Type.OBTAIN, "mimod:diamond_apple", 1, "minecraft:golden_apple", 2, 80);
        add(c, Type.OBTAIN, "mimod:enchanted_netherite_apple", 1, "mimod:refining_crystal", 2, 300);
        add(c, Type.OBTAIN, "mimod:draconite_block", 1, "mimod:enchanted_draconite_apple", 1, 200);
        add(c, Type.OBTAIN, "mimod:magnet", 1, "minecraft:redstone_block", 2, 60);
        add(c, Type.OBTAIN, "mimod:diamond_scythe", 1, "minecraft:diamond", 3, 120);
        add(c, Type.OBTAIN, "mimod:resonite_pickaxe", 1, "mimod:resonite_magnet", 1, 300);
        add(c, Type.OBTAIN, "mimod:ore_bag", 1, "minecraft:iron_ingot", 16, 60);
        add(c, Type.OBTAIN, "mimod:diamond_ore_bag", 1, "minecraft:diamond", 4, 200);
        add(c, Type.OBTAIN, "mimod:resonite_ore_bag", 1, "mimod:resonite", 4, 600);
        add(c, Type.OBTAIN, "mimod:explorer_journal", 1, "minecraft:book", 4, 40);
        add(c, Type.OBTAIN, "mimod:upgrade_forge", 1, "mimod:refining_crystal", 2, 150);
        add(c, Type.OBTAIN, "minecraft:diamond_shovel", 1, "mimod:refining_crystal", 3, 150);
        add(c, Type.OBTAIN, "mimod:wooden_staff", 1, "mimod:spell_book_fireball", 1, 100);
        add(c, Type.OBTAIN, "mimod:spell_book_heal", 1, "minecraft:experience_bottle", 8, 150);
        add(c, Type.OBTAIN, "mimod:dragon_staff", 1, "mimod:spell_book_chain_lightning", 1, 500);
        add(c, Type.OBTAIN, "mimod:spell_book_meteor", 1, "mimod:crystal_staff", 1, 400);
        add(c, Type.OBTAIN, "mimod:spell_book_inferno", 1, "minecraft:nether_star", 1, 1000);
        add(c, Type.KILL, "mimod:great_worm", 1, "mimod:refining_crystal", 6, 400);
        add(c, Type.OBTAIN, "mimod:enrichment_chamber", 1, "minecraft:raw_iron", 16, 150);
        add(c, Type.OBTAIN, "mimod:purification_chamber", 1, "mimod:oxygen_capsule", 16, 250);
        add(c, Type.OBTAIN, "mimod:chemical_injection_chamber", 1, "mimod:speed_upgrade", 4, 400);
        add(c, Type.OBTAIN, "mimod:reinforced_iron_hammer", 1, "mimod:impact_core", 1, 200);
        add(c, Type.OBTAIN, "mimod:impact_diamond_hammer", 1, "minecraft:diamond", 6, 350);
        add(c, Type.OBTAIN, "mimod:destructor_netherite_hammer", 1, "minecraft:netherite_ingot", 2, 800);
        add(c, Type.OBTAIN, "mimod:reinforced_resonite_hammer", 1, "mimod:resonite", 4, 600);
        add(c, Type.OBTAIN, "mimod:destructor_draconite_hammer", 1, "mimod:draconite", 4, 900);
        add(c, Type.OBTAIN, "minecraft:spruce_log", 128, "minecraft:emerald", 6, 120);
        add(c, Type.OBTAIN, "minecraft:raw_copper", 96, "minecraft:emerald", 6, 120);
        add(c, Type.OBTAIN, "mimod:copper_chest", 2, "minecraft:iron_ingot", 16, 60);
        add(c, Type.OBTAIN, "mimod:gold_chest", 1, "minecraft:diamond", 3, 150);
        add(c, Type.OBTAIN, "mimod:chest_upgrade_iron", 2, "minecraft:gold_ingot", 8, 80);
        add(c, Type.OBTAIN, "mimod:netherite_chest", 1, "minecraft:netherite_scrap", 2, 300);
        add(c, Type.OBTAIN, "mimod:redwood_log", 64, "minecraft:emerald", 6, 80);
        add(c, Type.OBTAIN, "mimod:willow_planks", 64, "minecraft:emerald", 4, 60);
        add(c, Type.OBTAIN, "mimod:baobab_sapling", 4, "minecraft:bone_meal", 16, 60);
        add(c, Type.OBTAIN, "mimod:jacaranda_door", 3, "minecraft:emerald", 4, 60);
        add(c, Type.OBTAIN, "mimod:dragonwood_log", 32, "minecraft:ender_pearl", 4, 120);
        add(c, Type.OBTAIN, "mimod:sculkwood_log", 32, "minecraft:echo_shard", 2, 120);
        add(c, Type.OBTAIN, "mimod:coralwood_log", 32, "minecraft:heart_of_the_sea", 1, 120);
        add(c, Type.OBTAIN, "mimod:jacaranda_planks", 32, "mimod:chest_upgrade_copper", 2, 50);
        add(c, Type.KILL, "minecraft:evoker", 3, "mimod:spell_book_shadow_wolves", 1, 400);
        add(c, Type.KILL, "minecraft:bogged", 8, "minecraft:experience_bottle", 10, 120);
    }

    /** Plantillas de misiones diarias: cada día se eligen {@link #DAILY_COUNT} al azar (igual para todos los jugadores). */
    private static final List<Quest> DAILY_POOL = List.of(
            daily(Type.KILL, "minecraft:zombie", 15, "minecraft:emerald", 6, 60),
            daily(Type.KILL, "minecraft:skeleton", 15, "minecraft:emerald", 6, 60),
            daily(Type.KILL, "minecraft:creeper", 8, "minecraft:emerald", 6, 60),
            daily(Type.KILL, "minecraft:spider", 10, "minecraft:emerald", 5, 50),
            daily(Type.KILL, "minecraft:enderman", 5, "minecraft:emerald", 8, 80),
            daily(Type.KILL, "mimod:cyclops", 1, "mimod:refining_crystal", 1, 100),
            daily(Type.KILL, "mimod:mine_worm", 6, "minecraft:emerald", 6, 60),
            daily(Type.OBTAIN, "minecraft:iron_ingot", 32, "minecraft:emerald", 8, 60),
            daily(Type.OBTAIN, "minecraft:coal", 48, "minecraft:emerald", 5, 40),
            daily(Type.OBTAIN, "minecraft:wheat", 32, "minecraft:emerald", 5, 40),
            daily(Type.OBTAIN, "minecraft:gold_ingot", 16, "minecraft:emerald", 8, 60),
            daily(Type.OBTAIN, "minecraft:diamond", 3, "mimod:refining_crystal", 1, 100));
    public static final int DAILY_COUNT = 3;

    private static Quest daily(Type type, String target, int count, String reward, int rewardCount, int xp) {
        Identifier id = Identifier.of(target);
        return new Quest(type.name().toLowerCase() + "_" + id.getNamespace() + "_" + id.getPath(), Chapter.DAILY, type, id, count,
                Identifier.of(reward), rewardCount, xp);
    }

    /** Las misiones diarias del día dado (su id lleva el día, así el progreso empieza de cero cada día). */
    public static List<Quest> daily(long day) {
        Daily cached = lastDaily;
        if (cached == null || cached.day() != day) lastDaily = cached = new Daily(day, rollDaily(day));
        return cached.quests();
    }

    /** Las del último día pedido: se consultan cada segundo por jugador. */
    private record Daily(long day, List<Quest> quests) {}

    private static volatile Daily lastDaily;

    private static List<Quest> rollDaily(long day) {
        List<Quest> pool = new ArrayList<>(DAILY_POOL);
        Collections.shuffle(pool, new Random(day * 31 + 7));
        return pool.subList(0, DAILY_COUNT).stream().map(q -> new Quest("daily_" + day + "_" + q.id(), q.chapter(), q.type(),
                q.target(), q.count(), q.reward(), q.rewardCount(), q.xp())).toList();
    }

    public static List<Quest> dailyPool() {
        return DAILY_POOL;
    }

    /** Fijas + diarias de hoy. */
    public static List<Quest> active(long day) {
        List<Quest> all = new ArrayList<>(ALL);
        all.addAll(daily(day));
        return all;
    }

    public static long day(World world) {
        return world.getTimeOfDay() / 24000L;
    }

    private static void add(Chapter chapter, Type type, String target, int count, String reward, int rewardCount, int xp) {
        Identifier id = Identifier.of(target);
        String key = type.name().toLowerCase() + "_" + id.getNamespace() + "_" + id.getPath();
        LIST.add(new Quest(key, chapter, type, id, count, Identifier.of(reward), rewardCount, xp));
    }
}
