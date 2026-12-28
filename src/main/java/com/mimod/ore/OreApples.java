package com.mimod.ore;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Rarity;

import java.util.EnumMap;
import java.util.Map;

import static com.mimod.DragonRealmMod.id;

/**
 * Manzanas de cada mena (menos el oro, que ya es vanilla): la normal (8 del material) y la encantada
 * (8 bloques). Curan como la dorada y dan el efecto de su mena; cuanto más rara la mena, más dura.
 */
public final class OreApples {
    private OreApples() {}

    public static final Map<OreKind, Item> NORMAL = new EnumMap<>(OreKind.class);
    public static final Map<OreKind, Item> ENCHANTED = new EnumMap<>(OreKind.class);

    static {
        for (OreKind ore : OreKind.values()) {
            if (ore == OreKind.GOLD) continue;
            NORMAL.put(ore, register(ore.id + "_apple", new Item.Settings().rarity(ore.tier() < 6 ? Rarity.UNCOMMON : Rarity.RARE)
                    .food(food(ore, false))));
            ENCHANTED.put(ore, register("enchanted_" + ore.id + "_apple", new Item.Settings().rarity(Rarity.EPIC)
                    .component(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true).food(food(ore, true))));
        }
    }

    /** Normal: Regeneración II 5 s, Absorción I y el efecto (I) 1-4 min. Encantada: todo más fuerte y largo. */
    public static FoodComponent food(OreKind ore, boolean enchanted) {
        int minutes = 1 + ore.tier() / 4;
        int seconds = (enchanted ? 3 : 1) * minutes * 60;
        FoodComponent.Builder food = new FoodComponent.Builder().nutrition(4).saturationModifier(1.2F).alwaysEdible()
                .statusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, enchanted ? 400 : 100, 1), 1F)
                .statusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 2400, enchanted ? 3 : 0), 1F)
                .statusEffect(new StatusEffectInstance(ore.effect, seconds * 20, enchanted ? 1 : 0), 1F);
        for (var extra : ore.extra) food.statusEffect(new StatusEffectInstance(extra, seconds * 20, enchanted ? 1 : 0), 1F);
        return food.build();
    }

    private static Item register(String name, Item.Settings settings) {
        return Registry.register(Registries.ITEM, id(name), new Item(settings));
    }

    public static void init() {}
}
