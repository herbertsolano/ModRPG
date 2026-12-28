package com.mimod.item;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.WardenEntity;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ArmorMaterial;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.World;

import java.util.List;

/**
 * Armadura del Warden: mejor que la netherita. Cada pieza reduce un 15 % el daño del Warden (set: 60 %),
 * el casco quita la Oscuridad y las botas no hacen ruido ni vibraciones al caminar.
 */
public class WardenArmorItem extends ArmorItem {
    public static final float WARDEN_REDUCTION_PER_PIECE = 0.15F;

    public WardenArmorItem(RegistryEntry<ArmorMaterial> material, Type type, Settings settings) {
        super(material, type, settings);
    }

    @Override
    public void inventoryTick(ItemStack stack, World world, Entity entity, int slot, boolean selected) {
        if (!world.isClient && getType() == Type.HELMET && entity instanceof LivingEntity living
                && living.getEquippedStack(EquipmentSlot.HEAD) == stack && living.hasStatusEffect(StatusEffects.DARKNESS)) {
            living.removeStatusEffect(StatusEffects.DARKNESS);
        }
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(Text.translatable("tooltip.mimod.warden_armor").formatted(Formatting.DARK_AQUA));
        if (getType() == Type.HELMET) tooltip.add(Text.translatable("tooltip.mimod.warden_helmet").formatted(Formatting.DARK_AQUA));
        if (getType() == Type.BOOTS) tooltip.add(Text.translatable("tooltip.mimod.warden_boots").formatted(Formatting.DARK_AQUA));
        super.appendTooltip(stack, context, tooltip, type);
    }

    /** Llamado desde LivingEntityMixin: menos daño del Warden (cuerpo a cuerpo y onda sónica). */
    public static float reduceWardenDamage(LivingEntity target, DamageSource source, float amount) {
        if (amount <= 0 || !(source.getAttacker() instanceof WardenEntity)) return amount;
        return amount * (1.0F - WARDEN_REDUCTION_PER_PIECE * ArmorSets.count(target, WardenArmorItem.class));
    }

    /** Las botas del Warden: sin vibraciones (sculk/Warden) ni sonido de pasos. */
    public static boolean hasSilentBoots(Entity entity) {
        return entity instanceof LivingEntity living && living.getEquippedStack(EquipmentSlot.FEET).getItem() instanceof WardenArmorItem;
    }
}
