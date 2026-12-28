package com.mimod.item;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsage;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.UseAction;
import net.minecraft.world.World;

import java.util.function.BiConsumer;

/** Se bebe, hace su efecto y devuelve el frasco. */
public class BottledItem extends Item {
    private final BiConsumer<ItemStack, LivingEntity> effect;

    public BottledItem(Settings settings, BiConsumer<ItemStack, LivingEntity> effect) {
        super(settings);
        this.effect = effect;
    }

    @Override
    public ItemStack finishUsing(ItemStack stack, World world, LivingEntity user) {
        if (!world.isClient) effect.accept(stack, user);
        return user instanceof PlayerEntity player ? ItemUsage.exchangeStack(stack, player, new ItemStack(Items.GLASS_BOTTLE)) : stack;
    }

    @Override
    public int getMaxUseTime(ItemStack stack, LivingEntity user) {
        return 32;
    }

    @Override
    public UseAction getUseAction(ItemStack stack) {
        return UseAction.DRINK;
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        return ItemUsage.consumeHeldItem(world, user, hand);
    }
}
