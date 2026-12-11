package com.mimod.rpg;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/** Texto de la barra de vida flotante (la dibuja el cliente sobre la criatura): "Nv 2 ||||||||···· 14/20". */
public final class HealthBars {
    private HealthBars() {}

    public static final int SEGMENTS = 20;
    public static final double RANGE = 20;

    /** Se muestra en criaturas heridas o apuntadas, nunca en jugadores ni soportes. */
    public static boolean shows(LivingEntity entity, boolean targeted) {
        return !(entity instanceof PlayerEntity) && !(entity instanceof ArmorStandEntity) && entity.isAlive() && !entity.isInvisible()
                && (targeted || entity.getHealth() < entity.getMaxHealth());
    }

    /** {@code level}: nivel de dificultad del monstruo (0 = no se muestra). */
    public static Text text(float health, float max, int level) {
        float ratio = max <= 0 ? 0 : Math.max(0, Math.min(1, health / max));
        int full = Math.round(ratio * SEGMENTS);
        Formatting color = ratio > 0.6F ? Formatting.GREEN : ratio > 0.3F ? Formatting.YELLOW : Formatting.RED;
        MutableText text = Text.empty();
        if (level > 0) text.append(Text.translatable("healthbar.mimod.level", level).formatted(Formatting.GOLD)).append(" ");
        return text.append(Text.literal("|".repeat(full)).formatted(color))
                .append(Text.literal("|".repeat(SEGMENTS - full)).formatted(Formatting.DARK_GRAY))
                .append(Text.literal(" " + (int) Math.ceil(health) + "/" + (int) max).formatted(Formatting.WHITE));
    }

    /** Nivel a mostrar: el de la criatura (sale según los días del mundo). */
    public static int level(LivingEntity entity, long dayTime) {
        return com.mimod.world.MobProgression.level(entity);
    }
}
