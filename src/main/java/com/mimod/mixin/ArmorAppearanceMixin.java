package com.mimod.mixin;

import com.mimod.item.Appearance;
import net.minecraft.client.render.entity.feature.ArmorFeatureRenderer;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Dibuja la armadura con su apariencia (ver {@link Appearance}). */
@Mixin(ArmorFeatureRenderer.class)
public class ArmorAppearanceMixin {
    @Redirect(method = "renderArmor", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/entity/LivingEntity;getEquippedStack(Lnet/minecraft/entity/EquipmentSlot;)Lnet/minecraft/item/ItemStack;"))
    private ItemStack mimod$appearance(LivingEntity entity, EquipmentSlot slot) {
        return Appearance.visible(entity.getEquippedStack(slot));
    }
}
