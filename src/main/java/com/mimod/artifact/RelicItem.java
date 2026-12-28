package com.mimod.artifact;

import com.mimod.item.CraftRarity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.List;

/** Reliquia única de una estructura: artefacto que además da un efecto mientras está puesto en sus ranuras. */
public class RelicItem extends ArtifactItem {
    public final RegistryEntry<StatusEffect> effect;
    public final int amplifier;

    public RelicItem(ArtifactSlot slot, int health, RegistryEntry<StatusEffect> effect, int amplifier, Settings settings) {
        super(slot, health, settings);
        this.effect = effect;
        this.amplifier = amplifier;
    }

    /** Aplica los efectos de las reliquias que lleva puestas el jugador (cada 10 ticks, dura 11 s para no parpadear). */
    public static int apply(PlayerEntity player) {
        if (!player.hasAttached(Artifacts.INVENTORY)) return 0;
        ArtifactInventory inventory = Artifacts.inventory(player);
        int applied = 0;
        for (int i = 0; i < inventory.size(); i++) {
            if (inventory.getStack(i).getItem() instanceof RelicItem relic) {
                player.addStatusEffect(new StatusEffectInstance(relic.effect, 220, relic.amplifier + bonusAmplifier(inventory.getStack(i)), true, false, true));
                applied++;
            }
        }
        return applied;
    }

    /** Nivel extra del efecto: +1 por cada 7 puntos de rareza + nivel (hasta +2 con rareza mítica y nivel 10). */
    public static int bonusAmplifier(ItemStack stack) {
        return (CraftRarity.of(stack).ordinal() + level(stack)) / 7;
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        super.appendTooltip(stack, context, tooltip, type);
        tooltip.add(Text.translatable("artifact.mimod.relic", Text.translatable(effect.value().getTranslationKey())).formatted(Formatting.GOLD));
    }
}
