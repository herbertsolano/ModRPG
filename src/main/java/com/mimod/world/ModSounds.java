package com.mimod.world;

import com.mimod.DragonRealmMod;
import com.mimod.entity.BigCreatures;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Sonidos del mod (los crea {@code tools/gen_sounds.py}). Cada criatura habla con una familia de voces, a su tono y volumen:
 * la pone {@code mixin/CreatureVoiceMixin}, así que una criatura nueva solo necesita su línea en {@link #VOICES}.
 */
public final class ModSounds {
    private ModSounds() {}

    /** Las cuatro tomas de una familia: suelta, herida, muerte y rugido. */
    public record Family(SoundEvent ambient, SoundEvent hurt, SoundEvent death, SoundEvent roar) {}

    /** Voz de una criatura; tono menor que 1 = más grande. El volumen también dice a cuánto se oye (1 = 16 bloques). */
    public record Voice(Family family, float pitch, float volume) {}

    public static final Map<String, SoundEvent> ALL = new LinkedHashMap<>();
    public static final Map<String, Voice> VOICES = new HashMap<>();

    public static final SoundEvent CAST_FIRE = effect("cast_fire"), CAST_ICE = effect("cast_ice"), CAST_LIGHTNING = effect("cast_lightning"),
            CAST_LIFE = effect("cast_life"), CAST_SHADOW = effect("cast_shadow"), CAST_EARTH = effect("cast_earth"),
            BREATH_FIRE = effect("breath_fire"), BREATH_ICE = effect("breath_ice"), BREATH_LIGHTNING = effect("breath_lightning"),
            SHOCKWAVE = effect("shockwave"), SLASH = effect("slash"), BEAM = effect("beam"), BLINK = effect("blink"), SUMMON = effect("summon"),
            CHARGE = effect("charge"), BITE = effect("bite"), SPLASH = effect("splash"), HEARTBEAT = effect("heartbeat"),
            BOSS_APPEAR = effect("boss_appear"), BOSS_DEFEATED = effect("boss_defeated"), WAR_HORN = effect("war_horn"),
            QUEST_COMPLETE = effect("quest_complete"), LEVEL_UP = effect("level_up"), SKILL_LEARN = effect("skill_learn"),
            UPGRADE_SUCCESS = effect("upgrade_success"), UPGRADE_FAIL = effect("upgrade_fail"), PORTAL = effect("portal"), WAYSTONE = effect("waystone");

    static {
        for (String dimension : new String[] {"dragon_realm", "void_lands", "sculk_abyss", "sky_realm", "sea_abyss", "dusk_forest"}) {
            add("ambient." + dimension);
            add("ambient." + dimension + ".far");
        }
        Family dragon = family("dragon"), leviathan = family("leviathan"), serpent = family("serpent"), brute = family("brute"), spirit = family("spirit"),
                stalker = family("stalker"), crawler = family("crawler"), worm = family("worm"), golem = family("golem"), crystal = family("crystal"),
                lich = family("lich"), sculk = family("sculk"), devourer = family("devourer"), imp = family("imp"), screech = family("screech"),
                grunter = family("grunter"), bleater = family("bleater"), barker = family("barker"), cawer = family("cawer"), owl = family("owl"),
                squeaker = family("squeaker");
        voice(dragon, 1F, 1F, "dragon_pet", "fire_dragon", "ice_dragon", "lightning_dragon");
        voice(dragon, 0.85F, 2.5F, "abyssal_dragon", "dragon_matriarch");
        voice(dragon, 1.15F, 1.5F, "scale_herald");
        voice(dragon, 1.35F, 1F, "void_wyvern", "drake_warrior");
        voice(dragon, 1.7F, 0.8F, "wyrmling");
        voice(leviathan, 1F, 4F, "leviathan");
        voice(leviathan, 0.8F, 2.5F, "abyssal_kraken");
        voice(leviathan, 1.7F, 0.7F, "leviathan_hatchling", "abyssal_manta", "abyss_angler");
        voice(serpent, 0.8F, 2F, "naga", "hydra");
        voice(serpent, 0.95F, 0.8F, "crocodile", "bog_lurker");
        voice(brute, 1F, 1F, "coral_brute", "minotaur", "end_sentinel", "cherry_guardian");
        voice(brute, 0.85F, 1.2F, "highland_troll", "basalt_brute", "ashen_brute", "lodestone_brute", "cyclops");
        voice(brute, 0.72F, 2F, "cyclops_king", "minotaur_king", "void_titan", "castle_emperor");
        voice(brute, 1.15F, 1.5F, "dragon_knight");
        voice(spirit, 1F, 0.9F, "shaft_wraith", "grave_wraith", "frost_wraith", "cemetery_ghost");
        voice(spirit, 0.75F, 1F, "void_watcher", "void_sorcerer");
        voice(spirit, 1.4F, 0.6F, "soul_wisp", "chorus_wisp", "resonant_wisp");
        voice(stalker, 1F, 1F, "crystal_stalker", "thorn_stalker", "void_prowler");
        voice(stalker, 0.8F, 1F, "magma_hound", "primal_stalker", "mimic");
        voice(stalker, 1.25F, 0.8F, "raptor");
        voice(crawler, 1F, 0.9F, "mine_weaver", "crimson_spider", "soul_crawler", "ender_crawler", "echo_crawler", "deep_crawler", "toxic_crawler");
        voice(crawler, 0.8F, 0.8F, "trench_crab", "scorpion");
        voice(crawler, 1.3F, 0.5F, "void_beetle", "coconut_crab");
        voice(crawler, 0.6F, 2F, "sculk_weaver");
        voice(worm, 1.2F, 1F, "mine_worm");
        voice(worm, 0.75F, 2.5F, "great_worm");
        voice(golem, 1F, 1F, "coal_golem", "copper_golem", "gold_golem", "redstone_golem", "lapis_golem", "quartz_golem", "emerald_golem",
                "diamond_golem", "netherite_golem", "umbrite_golem", "draconite_golem", "resonite_golem");
        voice(golem, 0.75F, 2F, "corrupted_golem", "forge_lord", "void_guardian");
        voice(crystal, 0.8F, 1.2F, "crystal_golem", "snow_queen", "frost_queen");
        voice(crystal, 1.3F, 0.7F, "prism_wisp", "frost_sprite", "ice_shield");
        voice(lich, 0.9F, 1.6F, "lich_king", "dusk_lich", "void_lord");
        voice(lich, 1.25F, 0.9F, "scale_shaman");
        voice(sculk, 1F, 1F, "sculk_stalker", "sculk_brute", "sculk_mite", "echo_archer", "echo_wraith");
        voice(sculk, 0.75F, 1.6F, "sculk_horror", "sculk_queen", "echo_guardian");
        voice(devourer, 1F, 4F, "realm_devourer");
        voice(imp, 1F, 0.9F, "ember_imp");
        voice(screech, 1.1F, 1F, "griffin", "storm_harpy");
        voice(screech, 0.6F, 2F, "roc");
        voice(grunter, 1F, 0.8F, "brown_bear", "boar");
        voice(grunter, 0.75F, 0.8F, "moose", "void_bison");
        voice(grunter, 1.5F, 0.5F, "capybara", "ostrich", "pangolin");
        voice(bleater, 1F, 0.5F, "deer");
        voice(bleater, 0.75F, 0.8F, "cloud_ram");
        voice(barker, 1F, 0.7F, "seal");
        voice(cawer, 1F, 0.6F, "raven");
        voice(cawer, 1.3F, 0.5F, "penguin", "ash_fowl");
        voice(owl, 1F, 0.8F, "owl");
        voice(squeaker, 1.2F, 0.4F, "squirrel", "mole", "crystal_hare");
        voice(squeaker, 0.75F, 0.5F, "raccoon", "monkey");
    }

    public static void init() {}

    private static SoundEvent add(String name) {
        Identifier id = DragonRealmMod.id(name);
        SoundEvent sound = Registry.register(Registries.SOUND_EVENT, id, SoundEvent.of(id));
        ALL.put(name, sound);
        return sound;
    }

    private static SoundEvent effect(String name) {
        return add("effect." + name);
    }

    private static Family family(String name) {
        return new Family(add("voice." + name + ".ambient"), add("voice." + name + ".hurt"), add("voice." + name + ".death"), add("voice." + name + ".roar"));
    }

    private static void voice(Family family, float pitch, float volume, String... creatures) {
        for (String id : creatures) VOICES.put(id, new Voice(family, pitch, volume));
    }

    /** La voz propia de la criatura, o null si usa la del juego (personas y variantes de criaturas vanilla). */
    public static Voice voice(Entity entity) {
        Identifier id = EntityType.getId(entity.getType());
        return id.getNamespace().equals(DragonRealmMod.MOD_ID) ? VOICES.get(id.getPath()) : null;
    }

    /** Rugido con la voz y el tono de la criatura. */
    public static void roar(LivingEntity entity, float volume) {
        Voice voice = voice(entity);
        if (voice != null) entity.playSound(voice.family.roar, volume, entity.getSoundPitch());
    }

    /** Chorro de aliento; suena una vez por chorro, no por tick. */
    public static void breath(LivingEntity entity, BigCreatures.Breath kind, float volume) {
        entity.playSound(switch (kind) {
            case FIRE -> BREATH_FIRE;
            case ICE -> BREATH_ICE;
            case LIGHTNING -> BREATH_LIGHTNING;
            case WATER -> SPLASH;
        }, volume, 0.9F + entity.getRandom().nextFloat() * 0.2F);
    }
}
