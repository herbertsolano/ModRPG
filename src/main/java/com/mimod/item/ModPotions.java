package com.mimod.item;

import net.fabricmc.fabric.api.registry.FabricBrewingRecipeRegistryBuilder;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.Items;
import net.minecraft.potion.Potion;
import net.minecraft.potion.Potions;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.entry.RegistryEntry;

import java.util.LinkedHashMap;
import java.util.Map;

import static com.mimod.DragonRealmMod.id;

/**
 * Pociones que combinan varios efectos; se destilan a partir de una poción vanilla + un ingrediente.
 * Duran un 50 % más que los valores escritos abajo; con polvo de piedra luminosa pasan a nivel II
 * (+1 nivel en cada efecto) y, como en vanilla, duran menos: exactamente los valores escritos.
 */
public final class ModPotions {
    private ModPotions() {}

    /** Poción normal → su versión de nivel II. */
    public static final Map<RegistryEntry<Potion>, RegistryEntry<Potion>> STRONG = new LinkedHashMap<>();

    public static final RegistryEntry<Potion> BERSERKER = register("berserker",
            effect(StatusEffects.STRENGTH, 3600, 0), effect(StatusEffects.SPEED, 3600, 0));
    public static final RegistryEntry<Potion> GUARDIAN = register("guardian",
            effect(StatusEffects.RESISTANCE, 1800, 0), effect(StatusEffects.REGENERATION, 900, 0));
    public static final RegistryEntry<Potion> EXPLORER = register("explorer",
            effect(StatusEffects.NIGHT_VISION, 3600, 0), effect(StatusEffects.WATER_BREATHING, 3600, 0), effect(StatusEffects.SPEED, 3600, 0));
    public static final RegistryEntry<Potion> PHOENIX = register("phoenix",
            effect(StatusEffects.FIRE_RESISTANCE, 3600, 0), effect(StatusEffects.REGENERATION, 900, 1));
    public static final RegistryEntry<Potion> SHADOW = register("shadow",
            effect(StatusEffects.INVISIBILITY, 3600, 0), effect(StatusEffects.SPEED, 3600, 1), effect(StatusEffects.JUMP_BOOST, 3600, 0));
    public static final RegistryEntry<Potion> VOID_WALKER = register("void_walker",
            effect(StatusEffects.SLOW_FALLING, 3600, 0), effect(StatusEffects.JUMP_BOOST, 3600, 1), effect(StatusEffects.SPEED, 3600, 0));
    public static final RegistryEntry<Potion> MINER = register("miner",
            effect(StatusEffects.HASTE, 3600, 1), effect(StatusEffects.NIGHT_VISION, 3600, 0));
    public static final RegistryEntry<Potion> DRAGON_FURY = register("dragon_fury",
            effect(StatusEffects.STRENGTH, 1800, 1), effect(StatusEffects.RESISTANCE, 1800, 0), effect(StatusEffects.FIRE_RESISTANCE, 1800, 0));
    public static final RegistryEntry<Potion> DECAY = register("decay",
            effect(StatusEffects.WITHER, 300, 0), effect(StatusEffects.WEAKNESS, 900, 0), effect(StatusEffects.SLOWNESS, 900, 0));

    private static StatusEffectInstance effect(RegistryEntry<StatusEffect> effect, int ticks, int amplifier) {
        return new StatusEffectInstance(effect, ticks, amplifier);
    }

    private static RegistryEntry<Potion> register(String name, StatusEffectInstance... effects) {
        StatusEffectInstance[] normal = new StatusEffectInstance[effects.length], strong = new StatusEffectInstance[effects.length];
        for (int i = 0; i < effects.length; i++) {
            StatusEffectInstance e = effects[i];
            normal[i] = effect(e.getEffectType(), e.getDuration() * 3 / 2, e.getAmplifier());
            strong[i] = effect(e.getEffectType(), e.getDuration(), e.getAmplifier() + 1);
        }
        // Mismo nombre base: comparten el texto traducido, como las pociones "fuertes" vanilla.
        RegistryEntry<Potion> potion = Registry.registerReference(Registries.POTION, id(name), new Potion(name, normal));
        STRONG.put(potion, Registry.registerReference(Registries.POTION, id("strong_" + name), new Potion(name, strong)));
        return potion;
    }

    static void init() {
        FabricBrewingRecipeRegistryBuilder.BUILD.register(builder -> {
            builder.registerPotionRecipe(Potions.STRENGTH, Items.SUGAR, BERSERKER);
            builder.registerPotionRecipe(Potions.REGENERATION, Items.IRON_INGOT, GUARDIAN);
            builder.registerPotionRecipe(Potions.NIGHT_VISION, Items.PRISMARINE_CRYSTALS, EXPLORER);
            builder.registerPotionRecipe(Potions.FIRE_RESISTANCE, Items.GHAST_TEAR, PHOENIX);
            builder.registerPotionRecipe(Potions.INVISIBILITY, Items.RABBIT_FOOT, SHADOW);
            builder.registerPotionRecipe(Potions.SLOW_FALLING, ModItems.VOID_SHARD, VOID_WALKER);
            builder.registerPotionRecipe(Potions.NIGHT_VISION, Items.AMETHYST_SHARD, MINER);
            builder.registerPotionRecipe(BERSERKER, Items.BLAZE_ROD, DRAGON_FURY);
            builder.registerPotionRecipe(Potions.WEAKNESS, Items.WITHER_ROSE, DECAY);
            STRONG.forEach((potion, strong) -> builder.registerPotionRecipe(potion, Items.GLOWSTONE_DUST, strong));
        });
    }
}
