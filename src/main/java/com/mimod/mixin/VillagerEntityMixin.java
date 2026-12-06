package com.mimod.mixin;

import com.mimod.rpg.Reputation;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.village.TradeOffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Reputación con las aldeas: precios y tratos raros al comerciar, y +1 por cada trato.
 * Clic derecho abre el menú de vida del aldeano (salvo con etiqueta, correa o huevo, que van como siempre).
 */
@Mixin(VillagerEntity.class)
public abstract class VillagerEntityMixin {
    @Inject(method = "interactMob", at = @At("HEAD"), cancellable = true)
    private void mimod$openLifeMenu(PlayerEntity player, net.minecraft.util.Hand hand, CallbackInfoReturnable<net.minecraft.util.ActionResult> cir) {
        if (com.mimod.village.VillagerLife.BYPASS.get() || hand != net.minecraft.util.Hand.MAIN_HAND) return;
        var held = player.getStackInHand(hand);
        if (held.isOf(net.minecraft.item.Items.NAME_TAG) || held.isOf(net.minecraft.item.Items.LEAD)
                || held.getItem() instanceof net.minecraft.item.SpawnEggItem) return;
        VillagerEntity self = (VillagerEntity) (Object) this;
        if (!self.isAlive() || self.isSleeping()) return;
        if (player instanceof ServerPlayerEntity serverPlayer) {
            com.mimod.village.VillagerLife.openMenu(serverPlayer, self, net.minecraft.text.Text.translatable("villager.mimod.hello"));
        }
        cir.setReturnValue(net.minecraft.util.ActionResult.success(self.getWorld().isClient));
    }

    @Inject(method = "prepareOffersFor", at = @At("TAIL"))
    private void mimod$reputationPrices(PlayerEntity player, CallbackInfo ci) {
        if (!player.getWorld().isClient) Reputation.prepare(((VillagerEntity) (Object) this).getOffers(), player);
    }

    @Inject(method = "resetCustomer", at = @At("HEAD"))
    private void mimod$removeRareOffers(CallbackInfo ci) {
        VillagerEntity self = (VillagerEntity) (Object) this;
        if (!self.getWorld().isClient) Reputation.cleanup(self.getOffers(), self.getCustomer());
    }

    @Inject(method = "afterUsing", at = @At("HEAD"))
    private void mimod$tradeReputation(TradeOffer offer, CallbackInfo ci) {
        if (((VillagerEntity) (Object) this).getCustomer() instanceof ServerPlayerEntity player) {
            Reputation.add(player, 1);
            com.mimod.rpg.Skills.onTrade(player);
        }
    }
}
