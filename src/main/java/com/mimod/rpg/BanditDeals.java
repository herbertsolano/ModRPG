package com.mimod.rpg;

import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.random.Random;

import java.util.ArrayList;
import java.util.List;

/**
 * Tratos con bandidos: con mala reputación entre los aldeanos (mal visto u odiado) los bandidos no te atacan y te venden
 * cosas por esmeraldas, pero pueden estafarte. Cada bandido ofrece siempre lo mismo (sale de su UUID).
 */
public final class BanditDeals {
    public enum Outcome { FAIR, NOTHING, WORSE, DROP, STEAL }

    public record Deal(Item item, int count, int price) {}

    static final List<Deal> DEALS = List.of(new Deal(Items.DIAMOND, 2, 10), new Deal(Items.ENDER_PEARL, 4, 8), new Deal(Items.GOLDEN_APPLE, 2, 10),
            new Deal(Items.SADDLE, 1, 6), new Deal(Items.NAME_TAG, 1, 5), new Deal(Items.IRON_INGOT, 12, 6), new Deal(Items.EXPERIENCE_BOTTLE, 6, 8),
            new Deal(Items.TOTEM_OF_UNDYING, 1, 30), new Deal(Items.GUNPOWDER, 12, 5), new Deal(Items.SPYGLASS, 1, 6));
    static final List<Item> JUNK = List.of(Items.ROTTEN_FLESH, Items.DIRT, Items.POISONOUS_POTATO, Items.STICK, Items.GRAVEL, Items.DEAD_BUSH);

    private BanditDeals() {}

    /** Con mala reputación se puede tratar con bandidos (y no te atacan si no les pegas). */
    public static boolean canDeal(PlayerEntity player) {
        Reputation.Standing standing = Reputation.standing(player);
        return standing == Reputation.Standing.DISLIKED || standing == Reputation.Standing.HATED;
    }

    public static Deal dealOf(MobEntity bandit) {
        long seed = bandit.getUuid().getLeastSignificantBits();
        return DEALS.get((int) Math.floorMod(seed, DEALS.size()));
    }

    /** Tirada 0..99: 40 % trato justo (30 % + el 10 % restante), 20 % nada, 20 % algo peor, 15 % te tira algo, 5 % te roba. */
    public static Outcome outcome(int roll) {
        if (roll < 40) return Outcome.FAIR;
        if (roll < 60) return Outcome.NOTHING;
        if (roll < 80) return Outcome.WORSE;
        if (roll < 95) return Outcome.DROP;
        return Outcome.STEAL;
    }

    static void say(PlayerEntity player, String key, Object... args) {
        player.sendMessage(Text.translatable("bandit.mimod." + key, args).formatted(Formatting.GOLD), false);
    }

    static void give(PlayerEntity player, ItemStack stack) {
        if (!player.getInventory().insertStack(stack)) player.dropItem(stack, false);
    }

    /** Índice de un hueco del inventario con algo (sin contar la mano), o -1. */
    static int randomFilledSlot(PlayerEntity player, Random random) {
        List<Integer> slots = new ArrayList<>();
        for (int i = 0; i < player.getInventory().main.size(); i++)
            if (i != player.getInventory().selectedSlot && !player.getInventory().main.get(i).isEmpty()) slots.add(i);
        return slots.isEmpty() ? -1 : slots.get(random.nextInt(slots.size()));
    }

    /** Clic derecho sobre un bandido: la primera vez ofrece; con las esmeraldas en la mano, se cierra el trato. */
    public static boolean interact(MobEntity bandit, PlayerEntity player, ItemStack hand) {
        if (!canDeal(player) || bandit.getTarget() == player) return false;
        Deal deal = dealOf(bandit);
        if (!hand.isOf(Items.EMERALD) || hand.getCount() < deal.price()) {
            say(player, "offer", deal.price(), deal.count(), deal.item().getName());
            return true;
        }
        hand.decrement(deal.price());
        resolve(bandit, player, deal, outcome(bandit.getRandom().nextInt(100)));
        return true;
    }

    public static void resolve(MobEntity bandit, PlayerEntity player, Deal deal, Outcome outcome) {
        Random random = bandit.getRandom();
        switch (outcome) {
            case FAIR -> {
                give(player, new ItemStack(deal.item(), deal.count()));
                say(player, "fair", deal.count(), deal.item().getName());
            }
            case NOTHING -> say(player, "nothing", deal.item().getName());
            case WORSE -> {
                Item junk = JUNK.get(random.nextInt(JUNK.size()));
                give(player, new ItemStack(junk, deal.count()));
                say(player, "worse", deal.item().getName(), junk.getName());
            }
            case DROP -> {
                int slot = randomFilledSlot(player, random);
                if (slot < 0) {
                    say(player, "nothing", deal.item().getName());
                    return;
                }
                ItemStack lost = player.getInventory().removeStack(slot);
                ItemEntity thrown = player.dropItem(lost, true, false);
                if (thrown != null) thrown.setVelocity((random.nextDouble() - 0.5) * 0.8, 0.4, (random.nextDouble() - 0.5) * 0.8);
                say(player, "drop", lost.getName());
            }
            case STEAL -> {
                int slot = randomFilledSlot(player, random);
                if (slot < 0) {
                    say(player, "nothing", deal.item().getName());
                    return;
                }
                ItemStack stolen = player.getInventory().removeStack(slot);
                // lo lleva en la otra mano: si lo atrapas y lo matas, lo recuperas
                if (!bandit.getEquippedStack(EquipmentSlot.OFFHAND).isEmpty()) bandit.dropStack(bandit.getEquippedStack(EquipmentSlot.OFFHAND));
                bandit.equipStack(EquipmentSlot.OFFHAND, stolen);
                bandit.setEquipmentDropChance(EquipmentSlot.OFFHAND, 2.0F);
                bandit.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 400, 2));
                bandit.getNavigation().startMovingTo(bandit.getX() + (bandit.getX() - player.getX()) * 6, bandit.getY(),
                        bandit.getZ() + (bandit.getZ() - player.getZ()) * 6, 1.6);
                say(player, "steal", stolen.getName(), stolen.getCount());
            }
        }
        bandit.getWorld().playSound(null, bandit.getBlockPos(), outcome == Outcome.FAIR ? SoundEvents.ENTITY_VILLAGER_YES : SoundEvents.ENTITY_PILLAGER_CELEBRATE,
                SoundCategory.NEUTRAL, 1F, 1F);
    }
}
