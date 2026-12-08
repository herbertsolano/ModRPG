package com.mimod.item;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ToolMaterial;
import net.minecraft.recipe.Ingredient;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.TagKey;

import java.util.function.Supplier;

/**
 * Comparación (durabilidad / velocidad / daño extra):
 *   diamante  1561 / 8.0 / 3.0
 *   VACÍO     1800 / 8.5 / 3.5   ← entre diamante y netherita
 *   netherita 2031 / 9.0 / 4.0
 *   WITHER    2200 / 9.0 / 3.0   ← solo espada (7 de daño); aplica Wither
 *   DRAGÓN    2500 / 9.0 / 5.0   ← solo espada (9 de daño); +30 % a enemigos de las Tierras del Vacío
 *   WARDEN    2800 / 9.5 / 6.0   ← espada de 10 de daño (lingote del Warden sobre espada de netherita)
 *   UMBRITA   2000 / 9.0 / 4.0   ← gemas de las dimensiones (armas nuevas y herramientas con habilidad)
 *   DRACONITA 2300 / 9.5 / 4.5
 *   RESONITA  2600 / 10. / 5.0
 *   JADE      1700 / 8.5 / 3.0   ← menas del mundo normal (entre diamante y umbrita)
 *   ÓPALO    1800 / 8.0 / 3.5
 *   GRANATE  1650 / 8.0 / 4.0
 */
public enum ModToolMaterials implements ToolMaterial {
    VOID(1800, 8.5F, 3.5F, 15, () -> ModItems.VOID_SHARD),
    WITHER(2200, 9.0F, 3.0F, 15, () -> ModItems.WITHER_ESSENCE),
    DRAGON(2500, 9.0F, 5.0F, 15, () -> ModItems.DRAGON_HEART),
    WARDEN(2800, 9.5F, 6.0F, 15, () -> ModItems.WARDEN_INGOT),
    UMBRITE(2000, 9.0F, 4.0F, 18, () -> ModItems.UMBRITE),
    DRACONITE(2300, 9.5F, 4.5F, 15, () -> ModItems.DRACONITE),
    RESONITE(2600, 10.0F, 5.0F, 15, () -> ModItems.RESONITE),
    LEVIATHAN(2400, 9.5F, 4.5F, 18, () -> ModItems.LEVIATHAN_SCALE),
    JADE(1700, 8.5F, 3.0F, 20, () -> OverworldGems.Gem.JADE.gem),
    OPAL(1800, 8.0F, 3.5F, 16, () -> OverworldGems.Gem.OPAL.gem),
    GARNET(1650, 8.0F, 4.0F, 14, () -> OverworldGems.Gem.GARNET.gem);

    private final int durability;
    private final float speed;
    private final float damage;
    private final int enchantability;
    private final Supplier<Item> repair;

    ModToolMaterials(int durability, float speed, float damage, int enchantability, Supplier<Item> repair) {
        this.durability = durability;
        this.speed = speed;
        this.damage = damage;
        this.enchantability = enchantability;
        this.repair = repair;
    }

    @Override public int getDurability() { return durability; }
    @Override public float getMiningSpeedMultiplier() { return speed; }
    @Override public float getAttackDamage() { return damage; }
    @Override public TagKey<Block> getInverseTag() { return BlockTags.INCORRECT_FOR_NETHERITE_TOOL; }
    @Override public int getEnchantability() { return enchantability; }
    @Override public Ingredient getRepairIngredient() { return Ingredient.ofItems(repair.get()); }
}
