package com.mimod.mixin;

import com.mimod.rpg.Skills;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Artesanía: fabricar o fundir algo sube la línea (ver {@link com.mimod.rpg.Skills}). */
@Mixin(ItemStack.class)
public abstract class SkillHooksMixin {
    @Inject(method = "onCraftByPlayer", at = @At("HEAD"))
    private void mimod$craftingSkill(World world, PlayerEntity player, int amount, CallbackInfo ci) {
        if (player instanceof ServerPlayerEntity server) Skills.onCraft(server, amount);
    }
}
