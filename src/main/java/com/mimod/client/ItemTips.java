package com.mimod.client;

import com.mimod.farm.Diet;
import com.mimod.farm.Fishing;
import com.mimod.gem.Gems;
import com.mimod.item.Appearance;
import com.mimod.item.ArmorSets;
import com.mimod.item.CraftRarity;
import com.mimod.item.Durability;
import com.mimod.item.GemTools;
import com.mimod.item.OreWeapons;
import com.mimod.item.SwordAbilities;
import com.mimod.rpg.ArmorRequirements;
import com.mimod.rpg.SkillTree;
import com.mimod.rpg.WeaponUpgrade;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.AttributeModifiersComponent;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.text.MutableText;
import net.minecraft.text.StringVisitable;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.Language;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Líneas que añade el mod a la descripción de cualquier objeto. */
final class ItemTips {
    private static final int WIDTH = 220;

    private ItemTips() {}

    private static Text line(String key, Formatting color, Object... args) {
        return Text.translatable(key, args).formatted(color);
    }

    static void add(ItemStack stack, List<Text> lines) {
        description(stack, lines);
        Text durability = Durability.line(stack, ClientConfig.durability);
        if (durability != null) lines.add(durability);
        head(stack, lines);
        int sockets = Gems.sockets(stack);
        if (sockets > 0) {
            var gems = Gems.gems(stack);
            lines.add(line("tooltip.mimod.gems", Formatting.LIGHT_PURPLE, gems.size(), sockets));
            for (var gem : gems) lines.add(Text.literal(" ◆ ").append(gem.title()).formatted(Formatting.DARK_PURPLE));
        }
        String set = ArmorSets.bonusKey(stack.getItem());
        if (set != null) lines.add(line("tooltip.mimod.set_bonus", Formatting.DARK_AQUA, Text.translatable(set)));
        sharpness(stack, lines);
        ability(stack, lines);
        Identifier look = stack.get(Appearance.COMPONENT);
        if (look != null) lines.add(line("appearance.mimod.tooltip", Formatting.LIGHT_PURPLE, Registries.ITEM.get(look).getName()));
        int need = ArmorRequirements.requirement(stack);
        if (need > 0) lines.add(line("armor_req.mimod.tooltip", Formatting.RED,
                Math.max(1, need - SkillTree.BEARER_REDUCTION * SkillTreeScreen.ranks.getOrDefault("bearer", 0))));
        int rod = Fishing.tier(stack);
        if (rod > 0) lines.add(line("fishing.mimod.rod_tier", Formatting.AQUA, rod, rod >= 2 ? Text.translatable("fishing.mimod.legendary") : Text.empty()));
        FoodComponent food = FoodHud.food(stack);
        if (food != null) food(stack, food, lines);
        wrap(lines);
    }

    /** Lo escrito en los textos: la descripción del objeto («….desc») y, en las armaduras, lo que da cada pieza («….piece»). */
    private static void description(ItemStack stack, List<Text> lines) {
        String key = stack.getTranslationKey();
        if (!key.contains(".mimod.")) return;
        List<String> keys = new ArrayList<>(List.of(key + ".desc"));
        if (stack.getItem() instanceof ArmorItem armor) keys.add("set." + armor.getMaterial().getKey().orElseThrow().getValue().toTranslationKey() + ".piece");
        for (String written : keys) if (Language.getInstance().hasTranslation(written)) lines.add(1, line(written, Formatting.GRAY));
    }

    /** Parte las líneas largas para que quepan en la pantalla. */
    private static void wrap(List<Text> lines) {
        TextRenderer font = MinecraftClient.getInstance().textRenderer;
        for (int i = lines.size() - 1; i >= 0; i--) {
            Text whole = lines.get(i);
            if (font.getWidth(whole) <= WIDTH) continue;
            lines.remove(i);
            lines.addAll(i, font.getTextHandler().wrapLines(whole, WIDTH, Style.EMPTY).stream().map(ItemTips::text).toList());
        }
    }

    private static Text text(StringVisitable part) {
        MutableText text = Text.empty();
        part.visit((style, string) -> {
            text.append(Text.literal(string).setStyle(style));
            return Optional.empty();
        }, Style.EMPTY);
        return text;
    }

    private static void food(ItemStack stack, FoodComponent food, List<Text> lines) {
        lines.add(line("food.mimod.value", Formatting.GOLD, food.nutrition(), String.format("%.1f", food.saturation())));
        float factor = Diet.factor(Diet.clientRecent, stack.getItem());
        if (factor < 1) lines.add(line("food.mimod.repeated", Formatting.RED, Math.round(factor * 100)));
    }

    /** Justo bajo el nombre: ventaja del material, mejora de forja y rareza. */
    private static void head(ItemStack stack, List<Text> lines) {
        if (stack.contains(CraftRarity.COMPONENT)) lines.add(1, Text.translatable("tooltip.mimod.rarity", CraftRarity.of(stack).label()));
        int upgrade = WeaponUpgrade.level(stack);
        if (upgrade > 0) lines.add(1, line("tooltip.mimod.upgrade", upgrade >= WeaponUpgrade.MAX ? Formatting.GOLD : Formatting.YELLOW, upgrade));
        String perk = OreWeapons.tooltip(stack.getItem());
        if (perk == null) perk = GemTools.tooltip(stack.getItem());
        if (perk != null) lines.add(1, line(perk, Formatting.GOLD));
    }

    /** Habilidad de clic derecho, con la espera real según la rareza. */
    private static void ability(ItemStack stack, List<Text> lines) {
        SwordAbilities.Ability ability = SwordAbilities.of(stack);
        if (ability == null) return;
        if (!CraftRarity.hasAbility(stack)) {
            lines.add(line("tooltip.mimod.no_ability", Formatting.DARK_GRAY));
            return;
        }
        lines.add(line(SwordAbilities.needsSneak(stack.getItem()) ? "tooltip.mimod.ability_sneak" : "tooltip.mimod.ability", Formatting.GOLD,
                ability.label(), String.format("%.1f", SwordAbilities.cooldownTicks(stack) / 20F)));
        lines.add(line("ability.mimod." + ability.name().toLowerCase() + ".desc", Formatting.GRAY));
    }

    /**
     * El juego no cuenta el Filo en «Daño por golpe» (se suma al pegar): debajo se muestra lo que añade y el total.
     * Filo: +1 a nivel I y +0,5 por nivel extra (data/minecraft/enchantment/sharpness.json).
     */
    private static void sharpness(ItemStack stack, List<Text> lines) {
        int level = stack.getEnchantments().getEnchantmentEntries().stream().filter(e -> e.getKey().matchesKey(Enchantments.SHARPNESS))
                .mapToInt(e -> e.getIntValue()).findFirst().orElse(0);
        if (level <= 0) return;
        double bonus = 0.5 + 0.5 * level;
        double[] total = {1 + bonus};
        stack.getOrDefault(DataComponentTypes.ATTRIBUTE_MODIFIERS, AttributeModifiersComponent.DEFAULT).applyModifiers(EquipmentSlot.MAINHAND, (attribute, modifier) -> {
            if (attribute.matches(EntityAttributes.GENERIC_ATTACK_DAMAGE) && modifier.operation() == EntityAttributeModifier.Operation.ADD_VALUE) total[0] += modifier.value();
        });
        String damage = Text.translatable("attribute.name.generic.attack_damage").getString();
        int at = 0;
        while (at < lines.size() && !lines.get(at).getString().contains(damage)) at++;
        lines.add(Math.min(at + 1, lines.size()), line("tooltip.mimod.sharpness_damage", Formatting.DARK_GREEN, String.format("%.1f", bonus), String.format("%.1f", total[0])));
    }
}
