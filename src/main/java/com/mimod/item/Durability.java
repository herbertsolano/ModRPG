package com.mimod.item;

import net.minecraft.item.ItemStack;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/** Durabilidad en la descripción de los objetos: barra, números o texto (el modo lo elige el cliente con {@code ClientConfig}). */
public final class Durability {
    private Durability() {}

    public enum Mode { BAR, NUMBERS, TEXT, OFF;
        public Mode next() { return values()[(ordinal() + 1) % values().length]; }
    }

    private static final int BAR_CELLS = 10;
    /** Estados de texto de mejor a peor, con el mínimo de durabilidad restante (en %) de cada uno. */
    private static final String[] STATES = {"pristine", "slightly", "damaged", "severe", "nearly_broken"};
    private static final int[] STATE_MIN = {100, 70, 40, 15, 0};

    public static float fraction(ItemStack stack) {
        return stack.isDamageable() ? 1F - (float) stack.getDamage() / stack.getMaxDamage() : 1F;
    }

    /** Queda un 10 % o menos: aviso para no romper la herramienta. */
    public static boolean low(ItemStack stack) {
        return stack.isDamageable() && fraction(stack) <= 0.10F;
    }

    public static String state(ItemStack stack) {
        int percent = (int) Math.ceil(fraction(stack) * 100);
        for (int i = 0; i < STATES.length; i++) if (percent >= STATE_MIN[i]) return STATES[i];
        return STATES[STATES.length - 1];
    }

    /** Línea de durabilidad, o {@code null} si el objeto no se gasta o el modo es OFF. */
    public static Text line(ItemStack stack, Mode mode) {
        if (!stack.isDamageable() || mode == Mode.OFF) return null;
        float f = fraction(stack);
        Formatting color = f > 0.6F ? Formatting.GREEN : f > 0.3F ? Formatting.YELLOW : f > 0.1F ? Formatting.GOLD : Formatting.RED;
        int left = stack.getMaxDamage() - stack.getDamage();
        MutableText value = switch (mode) {
            case BAR -> {
                int full = Math.round(f * BAR_CELLS);
                yield Text.literal("█".repeat(full)).formatted(color).append(Text.literal("▒".repeat(BAR_CELLS - full)).formatted(Formatting.DARK_GRAY));
            }
            case NUMBERS -> Text.literal(left + " / " + stack.getMaxDamage()).formatted(color);
            default -> Text.translatable("tooltip.mimod.durability." + state(stack)).formatted(color);
        };
        return Text.translatable("tooltip.mimod.durability").formatted(Formatting.GRAY).append(" ").append(value);
    }
}
