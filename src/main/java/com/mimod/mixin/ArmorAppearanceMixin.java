package com.mimod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mimod.client.ArmorModel;
import com.mimod.item.Appearance;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.ArmorFeatureRenderer;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Dibuja la armadura con su apariencia (ver {@link Appearance}) y las del mod con volumen (ver {@link ArmorModel}). */
@Mixin(ArmorFeatureRenderer.class)
public class ArmorAppearanceMixin {
    /** Modelo propio de la pieza que se está dibujando; null si es una armadura normal. */
    @Unique
    private ArmorModel mimod$model;

    @Redirect(method = "renderArmor", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/entity/LivingEntity;getEquippedStack(Lnet/minecraft/entity/EquipmentSlot;)Lnet/minecraft/item/ItemStack;"))
    private ItemStack mimod$appearance(LivingEntity entity, EquipmentSlot slot) {
        return Appearance.visible(entity.getEquippedStack(slot));
    }

    @WrapOperation(method = "renderArmor", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/render/entity/feature/ArmorFeatureRenderer;renderArmorParts(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;ILnet/minecraft/client/render/entity/model/BipedEntityModel;ILnet/minecraft/util/Identifier;)V"))
    private void mimod$armor(ArmorFeatureRenderer<?, ?, ?> renderer, MatrixStack matrices, VertexConsumerProvider consumers, int light, BipedEntityModel<?> model, int color,
                             Identifier texture, Operation<Void> original, @Local(argsOnly = true) LivingEntity entity, @Local(argsOnly = true) EquipmentSlot slot) {
        mimod$model = ArmorModel.of(texture);
        if (mimod$model == null) original.call(renderer, matrices, consumers, light, model, color, texture);
        else mimod$model.draw(matrices, consumers, light, model, entity, slot, color);
    }

    @WrapOperation(method = "renderArmor", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/render/entity/feature/ArmorFeatureRenderer;renderGlint(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;ILnet/minecraft/client/render/entity/model/BipedEntityModel;)V"))
    private void mimod$glint(ArmorFeatureRenderer<?, ?, ?> renderer, MatrixStack matrices, VertexConsumerProvider consumers, int light, BipedEntityModel<?> model, Operation<Void> original) {
        if (mimod$model == null) original.call(renderer, matrices, consumers, light, model);
        else mimod$model.drawGlint(matrices, consumers, light);
    }
}
