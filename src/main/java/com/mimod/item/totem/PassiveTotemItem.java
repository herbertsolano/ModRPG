package com.mimod.item.totem;

import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.registry.entry.RegistryEntry;

import java.util.List;

/** Tótem pasivo: mientras esté en el inventario da su efecto (sin partículas). */
public class PassiveTotemItem extends Item {
    /** La visión nocturna parpadea con menos de 10 s; se renueva antes. */
    private static final int DURATION = 260;

    private final List<RegistryEntry<StatusEffect>> effects;

    public PassiveTotemItem(List<RegistryEntry<StatusEffect>> effects, Settings settings) {
        super(settings);
        this.effects = effects;
    }

    public void apply(PlayerEntity player) {
        for (RegistryEntry<StatusEffect> effect : effects) {
            StatusEffectInstance current = player.getStatusEffect(effect);
            if (current == null || current.getDuration() < DURATION - 40 && current.getAmplifier() == 0) {
                player.addStatusEffect(new StatusEffectInstance(effect, DURATION, 0, true, false, true));
            }
        }
    }

}
