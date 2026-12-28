package com.mimod.mixin;

import com.mimod.rpg.Skills;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Magia: encantar en la mesa sube la línea (10 por nivel gastado). */
@Mixin(PlayerEntity.class)
public abstract class EnchantSkillMixin {
    @Inject(method = "applyEnchantmentCosts", at = @At("HEAD"))
    private void mimod$magicSkill(ItemStack stack, int levels, CallbackInfo ci) {
        if ((Object) this instanceof ServerPlayerEntity server) Skills.add(server, Skills.Line.MAGIC, 10 * levels);
    }
}
