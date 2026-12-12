package com.mimod.backpack;

import com.mimod.DragonRealmMod;
import com.mojang.serialization.Codec;
import net.minecraft.component.ComponentType;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ContainerComponent;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;

/**
 * Mejoras de mochila (idea de Sophisticated Backpacks): se ponen haciendo clic derecho con la mejora sobre la mochila en el inventario.
 * Imán (atrae objetos), comida (te alimenta con lo que lleve), recogida (guarda lo que no cabe) y reponer (rellena la mano).
 */
public final class BackpackUpgrades {
    public enum Upgrade { MAGNET, FEEDING, PICKUP, RESTOCK;
        public String id() {
            return name().toLowerCase() + "_backpack_upgrade";
        }
    }

    public static final ComponentType<List<String>> UPGRADES = Registry.register(Registries.DATA_COMPONENT_TYPE,
            Identifier.of(DragonRealmMod.MOD_ID, "backpack_upgrades"),
            ComponentType.<List<String>>builder().codec(Codec.STRING.listOf()).packetCodec(PacketCodecs.STRING.collect(PacketCodecs.toList())).build());
    public static final int MAX = 4;

    public static class UpgradeItem extends Item {
        public final Upgrade upgrade;

        public UpgradeItem(Upgrade upgrade) {
            super(new Item.Settings().maxCount(16));
            this.upgrade = upgrade;
        }
    }

    public static final List<UpgradeItem> ITEMS = new ArrayList<>();

    static {
        for (Upgrade u : Upgrade.values())
            ITEMS.add(Registry.register(Registries.ITEM, Identifier.of(DragonRealmMod.MOD_ID, u.id()), new UpgradeItem(u)));
    }

    private BackpackUpgrades() {}

    public static List<String> of(ItemStack backpack) {
        return backpack.getOrDefault(UPGRADES, List.of());
    }

    public static boolean has(ItemStack backpack, Upgrade upgrade) {
        return of(backpack).contains(upgrade.name());
    }

    /** Pone la mejora si no la tiene y queda sitio. */
    public static boolean add(ItemStack backpack, Upgrade upgrade) {
        List<String> list = new ArrayList<>(of(backpack));
        if (list.contains(upgrade.name()) || list.size() >= MAX) return false;
        list.add(upgrade.name());
        backpack.set(UPGRADES, List.copyOf(list));
        return true;
    }

    static DefaultedList<ItemStack> contents(ItemStack backpack, int size) {
        DefaultedList<ItemStack> items = DefaultedList.ofSize(size, ItemStack.EMPTY);
        backpack.getOrDefault(DataComponentTypes.CONTAINER, ContainerComponent.DEFAULT).copyTo(items);
        return items;
    }

    /** Cada segundo, con la mochila en el inventario (y cerrada). */
    public static void tick(PlayerEntity player, ItemStack backpack, BackpackItem item) {
        if (player.getWorld().isClient || player.age % 20 != 0 || of(backpack).isEmpty()) return;
        if (player.currentScreenHandler instanceof BackpackScreenHandler open && open.backpack == backpack) return;
        if (has(backpack, Upgrade.MAGNET) && !player.isSneaking())
            for (ItemEntity e : player.getWorld().getEntitiesByClass(ItemEntity.class, player.getBoundingBox().expand(6), x -> !x.cannotPickup()))
                e.setVelocity(player.getPos().subtract(e.getPos()).normalize().multiply(0.5).add(new Vec3d(0, 0.1, 0)));
        if (has(backpack, Upgrade.FEEDING)) feed(player, backpack, item);
        if (has(backpack, Upgrade.RESTOCK)) restock(player, backpack, item);
    }

    /** Con hambre (menos de 14), come lo primero que haya en la mochila. */
    public static boolean feed(PlayerEntity player, ItemStack backpack, BackpackItem item) {
        if (player.getHungerManager().getFoodLevel() >= 14) return false;
        DefaultedList<ItemStack> items = contents(backpack, item.size());
        for (ItemStack food : items) {
            FoodComponent component = food.get(DataComponentTypes.FOOD);
            if (component == null || !component.effects().isEmpty()) continue;
            player.getHungerManager().eat(com.mimod.farm.Diet.eaten(player, food, component));
            food.decrement(1);
            backpack.set(DataComponentTypes.CONTAINER, ContainerComponent.fromStacks(items));
            return true;
        }
        return false;
    }

    /** Si lo que tienes en la mano baja de 8, lo rellena con lo de la mochila. */
    public static boolean restock(PlayerEntity player, ItemStack backpack, BackpackItem item) {
        ItemStack hand = player.getMainHandStack();
        if (hand.isEmpty() || !hand.isStackable() || hand.getCount() >= 8 || hand.getItem() instanceof BackpackItem) return false;
        DefaultedList<ItemStack> items = contents(backpack, item.size());
        boolean moved = false;
        for (ItemStack s : items) {
            if (hand.getCount() >= hand.getMaxCount()) break;
            if (!ItemStack.areItemsAndComponentsEqual(s, hand)) continue;
            int move = Math.min(s.getCount(), hand.getMaxCount() - hand.getCount());
            hand.increment(move);
            s.decrement(move);
            moved = true;
        }
        if (moved) backpack.set(DataComponentTypes.CONTAINER, ContainerComponent.fromStacks(items));
        return moved;
    }
}
