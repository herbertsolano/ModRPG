package com.mimod.ore;

import com.mimod.ModBlocks;
import com.mimod.item.ModItems;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.registry.entry.RegistryEntry;

import java.util.List;

/**
 * Las menas del juego y del mod: su material, su bloque, el efecto de sus manzanas y las estadísticas
 * de su gólem (vida, daño, armadura y velocidad).
 */
public enum OreKind {
    COAL("coal", Items.COAL, Blocks.COAL_BLOCK, StatusEffects.FIRE_RESISTANCE, 70, 10, 2, 0.25, 0x2B2B2B, 0x5A5A5A),
    COPPER("copper", Items.COPPER_INGOT, Blocks.COPPER_BLOCK, StatusEffects.HASTE, 80, 11, 4, 0.27, 0xC06A47, 0x5FB89A),
    IRON("iron", Items.IRON_INGOT, Blocks.IRON_BLOCK, StatusEffects.RESISTANCE, 100, 15, 6, 0.25, 0xD8D8D8, 0x8E8E8E),
    GOLD("gold", Items.GOLD_INGOT, Blocks.GOLD_BLOCK, StatusEffects.SPEED, 60, 9, 4, 0.33, 0xF5D14A, 0xB38A1E),
    REDSTONE("redstone", Items.REDSTONE, Blocks.REDSTONE_BLOCK, StatusEffects.SPEED, 80, 11, 4, 0.25, 0xB01A0E, 0xFF4030),
    LAPIS("lapis", Items.LAPIS_LAZULI, Blocks.LAPIS_BLOCK, StatusEffects.LUCK, 80, 11, 4, 0.25, 0x2350A8, 0x7FA6F0),
    QUARTZ("quartz", Items.QUARTZ, Blocks.QUARTZ_BLOCK, StatusEffects.NIGHT_VISION, 90, 12, 6, 0.25, 0xECE6DC, 0xB8AE9E),
    EMERALD("emerald", Items.EMERALD, Blocks.EMERALD_BLOCK, StatusEffects.HERO_OF_THE_VILLAGE, 110, 13, 6, 0.25, 0x2CC45A, 0x0F7A30),
    DIAMOND("diamond", Items.DIAMOND, Blocks.DIAMOND_BLOCK, StatusEffects.STRENGTH, 150, 18, 12, 0.25, 0x5CE4DA, 0x1E9A98),
    NETHERITE("netherite", Items.NETHERITE_INGOT, Blocks.NETHERITE_BLOCK, StatusEffects.FIRE_RESISTANCE, 200, 22, 16, 0.23, 0x4A3F42, 0x2A2224,
            StatusEffects.RESISTANCE, StatusEffects.STRENGTH, StatusEffects.HEALTH_BOOST),
    UMBRITE("umbrite", ModItems.UMBRITE, ModBlocks.UMBRITE_BLOCK, StatusEffects.JUMP_BOOST, 130, 16, 10, 0.27, 0x5A2C8C, 0xB070FF,
            StatusEffects.SPEED, StatusEffects.SLOW_FALLING, StatusEffects.NIGHT_VISION),
    DRACONITE("draconite", ModItems.DRACONITE, ModBlocks.DRACONITE_BLOCK, StatusEffects.STRENGTH, 180, 20, 14, 0.25, 0xA0261C, 0xFFC040,
            StatusEffects.FIRE_RESISTANCE, StatusEffects.RESISTANCE, StatusEffects.HEALTH_BOOST),
    RESONITE("resonite", ModItems.RESONITE, ModBlocks.RESONITE_BLOCK, StatusEffects.RESISTANCE, 220, 24, 18, 0.25, 0x0E3A44, 0x30E8D8,
            StatusEffects.STRENGTH, StatusEffects.HEALTH_BOOST, StatusEffects.NIGHT_VISION, StatusEffects.HASTE);

    public final String id;
    public final Item material;
    public final Block block;
    public final RegistryEntry<StatusEffect> effect;
    /** Efectos además del principal (netherita y menas del mod, las más caras). */
    public final List<RegistryEntry<StatusEffect>> extra;
    public final double health, damage, armor, speed;
    public final int color, accent;

    OreKind(String id, Item material, Block block, RegistryEntry<StatusEffect> effect, double health, double damage, double armor,
            double speed, int color, int accent, RegistryEntry<StatusEffect>... extra) {
        this.id = id;
        this.material = material;
        this.block = block;
        this.effect = effect;
        this.extra = List.of(extra);
        this.health = health;
        this.damage = damage;
        this.armor = armor;
        this.speed = speed;
        this.color = color;
        this.accent = accent;
    }

    /** Del carbón (0) a la resonita (12): da la fuerza de las manzanas. */
    public int tier() {
        return ordinal();
    }
}
