package com.mimod.item;

import com.mimod.DragonRealmMod;
import com.mimod.Register;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.AttributeModifiersComponent;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ArmorMaterial;
import net.minecraft.item.AxeItem;
import net.minecraft.item.HoeItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.PickaxeItem;
import net.minecraft.item.ShovelItem;
import net.minecraft.item.SwordItem;
import net.minecraft.item.ToolMaterial;
import net.minecraft.recipe.Ingredient;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static com.mimod.DragonRealmMod.id;

/** Equipo de un material: el material de su armadura, las cuatro piezas y las herramientas, con los valores de Minecraft. */
public final class Gear {
    private Gear() {}

    /** Defensa de diamante y netherita. */
    private static final Map<ArmorItem.Type, Integer> DEFENSE = Map.of(ArmorItem.Type.HELMET, 3, ArmorItem.Type.CHESTPLATE, 8,
            ArmorItem.Type.LEGGINGS, 6, ArmorItem.Type.BOOTS, 3, ArmorItem.Type.BODY, 11);
    private static final List<ArmorItem.Type> PIECES = List.of(ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE, ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS);

    /**
     * Atributos del objeto: los propios (daño, armadura…) y detrás los añadidos (rareza, gemas, forja). Úsalo siempre antes de añadir otro:
     * las armaduras no guardan los suyos en el componente, así que escribir en él sin esto las deja sin protección.
     */
    public static AttributeModifiersComponent attributes(ItemStack stack) {
        var own = stack.getItem().getComponents().getOrDefault(DataComponentTypes.ATTRIBUTE_MODIFIERS, AttributeModifiersComponent.DEFAULT);
        if (own.modifiers().isEmpty()) own = stack.getItem().getAttributeModifiers();
        var current = stack.getOrDefault(DataComponentTypes.ATTRIBUTE_MODIFIERS, AttributeModifiersComponent.DEFAULT);
        List<AttributeModifiersComponent.Entry> all = new ArrayList<>(own.modifiers());
        Set<Identifier> ids = all.stream().map(e -> e.modifier().id()).collect(Collectors.toSet());
        for (var entry : current.modifiers()) if (!ids.contains(entry.modifier().id())) all.add(entry);
        return new AttributeModifiersComponent(all, current.showInTooltip());
    }

    /** Arregla el equipo mejorado que perdió sus atributos propios, o que conserva los de antes de pasar por la herrería. */
    public static void repairAttributes(ItemStack stack) {
        var current = stack.get(DataComponentTypes.ATTRIBUTE_MODIFIERS);
        if (current == null || current.modifiers().stream().noneMatch(e -> e.modifier().id().getNamespace().equals(DragonRealmMod.MOD_ID))) return;
        var right = attributes(stack);
        if (!right.equals(current)) stack.set(DataComponentTypes.ATTRIBUTE_MODIFIERS, right);
    }

    public static RegistryEntry<ArmorMaterial> material(String name, Item repair, int enchantability, float toughness, float knockback) {
        return Registry.registerReference(Registries.ARMOR_MATERIAL, id(name), new ArmorMaterial(DEFENSE, enchantability,
                SoundEvents.ITEM_ARMOR_EQUIP_NETHERITE, () -> Ingredient.ofItems(repair), List.of(new ArmorMaterial.Layer(id(name))), toughness, knockback));
    }

    /** Casco, peto, grebas y botas. {@code durability}: diamante 33, netherita 37. */
    public static List<Item> armor(String name, RegistryEntry<ArmorMaterial> material, int durability, Rarity rarity, boolean fireproof) {
        return PIECES.stream().<Item>map(type -> Register.item(name + "_" + type.getName(),
                new ArmorItem(material, type, settings(rarity, fireproof).maxDamage(type.getMaxDamage(durability))))).toList();
    }

    public enum Tool { SWORD, PICKAXE, AXE, SHOVEL, HOE }

    public static Item tool(String name, ToolMaterial material, Tool tool, Rarity rarity, boolean fireproof) {
        Item.Settings s = settings(rarity, fireproof);
        return Register.item(name + "_" + tool.name().toLowerCase(), switch (tool) {
            case SWORD -> new SwordItem(material, s.attributeModifiers(SwordItem.createAttributeModifiers(material, 3, -2.4F)));
            case PICKAXE -> new PickaxeItem(material, s.attributeModifiers(PickaxeItem.createAttributeModifiers(material, 1, -2.8F)));
            case AXE -> new AxeItem(material, s.attributeModifiers(AxeItem.createAttributeModifiers(material, 5, -3)));
            case SHOVEL -> new ShovelItem(material, s.attributeModifiers(ShovelItem.createAttributeModifiers(material, 1.5F, -3)));
            case HOE -> new HoeItem(material, s.attributeModifiers(HoeItem.createAttributeModifiers(material, -(int) material.getAttackDamage(), 0)));
        });
    }

    /** Espada, pico, hacha, pala y azada. */
    public static List<Item> tools(String name, ToolMaterial material, Rarity rarity) {
        return Arrays.stream(Tool.values()).map(tool -> tool(name, material, tool, rarity, false)).toList();
    }

    private static Item.Settings settings(Rarity rarity, boolean fireproof) {
        Item.Settings settings = new Item.Settings().rarity(rarity);
        return fireproof ? settings.fireproof() : settings;
    }
}
