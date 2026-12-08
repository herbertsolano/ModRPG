package com.mimod.item;

import com.mimod.DragonRealmMod;
import com.mojang.serialization.Codec;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.component.ComponentType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

/**
 * Bolsa de minerales: mientras está en el inventario guarda sola las menas y las piedras que recoges; clic derecho la vacía.
 * Niveles (cuero → hierro → oro → diamante → netherita → resonita): cada uno guarda el doble; se mejora en la mesa de herrería
 * (cofre + bolsa + bloque del material) sin perder lo que lleva.
 */
public class OreBagItem extends Item {
    /** Capacidad de la bolsa de cuero; cada nivel la duplica. */
    public static final int CAPACITY = 1024;
    public static final TagKey<Item> ITEMS = TagKey.of(RegistryKeys.ITEM, Identifier.of(DragonRealmMod.MOD_ID, "ore_bag_items"));
    public static final ComponentType<Map<Item, Integer>> CONTENTS = Registry.register(Registries.DATA_COMPONENT_TYPE,
            Identifier.of(DragonRealmMod.MOD_ID, "ore_bag_contents"),
            ComponentType.<Map<Item, Integer>>builder().codec(Codec.unboundedMap(Registries.ITEM.getCodec(), Codec.intRange(1, Integer.MAX_VALUE)))
                    .packetCodec(PacketCodecs.registryCodec(Codec.unboundedMap(Registries.ITEM.getCodec(), Codec.INT))).build());
    private static boolean emptying;

    private final int capacity;

    public OreBagItem(Settings settings, int tier) {
        super(settings);
        this.capacity = CAPACITY << tier;
    }

    public static int capacity(ItemStack bag) {
        return bag.getItem() instanceof OreBagItem ore ? ore.capacity : 0;
    }

    public static Map<Item, Integer> contents(ItemStack bag) {
        return bag.getOrDefault(CONTENTS, Map.of());
    }

    public static int total(ItemStack bag) {
        return contents(bag).values().stream().mapToInt(Integer::intValue).sum();
    }

    /** Al recoger un objeto: lo guarda en la primera bolsa con sitio. Devuelve true si entró entero. */
    public static boolean collect(PlayerEntity player, ItemStack stack) {
        if (emptying || stack.isEmpty() || !stack.isIn(ITEMS) || stack.getComponentChanges() != net.minecraft.component.ComponentChanges.EMPTY) return false;
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.size() && !stack.isEmpty(); i++) {
            ItemStack bag = inventory.getStack(i);
            if (!(bag.getItem() instanceof OreBagItem)) continue;
            int room = capacity(bag) - total(bag);
            if (room <= 0) continue;
            int moved = Math.min(room, stack.getCount());
            Map<Item, Integer> map = new LinkedHashMap<>(contents(bag));
            map.merge(stack.getItem(), moved, Integer::sum);
            bag.set(CONTENTS, map);
            stack.decrement(moved);
        }
        return stack.isEmpty();
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack bag = user.getStackInHand(hand);
        if (contents(bag).isEmpty()) return TypedActionResult.pass(bag);
        if (!world.isClient) {
            emptying = true;
            try {
                contents(bag).forEach((item, count) -> {
                    for (int left = count; left > 0; left -= item.getMaxCount()) {
                        user.getInventory().offerOrDrop(new ItemStack(item, Math.min(left, item.getMaxCount())));
                    }
                });
            } finally {
                emptying = false;
            }
            bag.remove(CONTENTS);
            user.playSound(SoundEvents.ITEM_BUNDLE_DROP_CONTENTS, 0.8F, 1F);
        }
        return TypedActionResult.success(bag, world.isClient);
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(Text.translatable("item.mimod.ore_bag.fill", total(stack), capacity(stack)).formatted(Formatting.GRAY));
        contents(stack).forEach((item, count) -> tooltip.add(Text.literal(count + "× ").append(item.getName()).formatted(Formatting.DARK_GRAY)));
        tooltip.add(Text.translatable("item.mimod.ore_bag.tip").formatted(Formatting.DARK_AQUA));
        if (capacity < CAPACITY << 5) tooltip.add(Text.translatable("item.mimod.ore_bag.upgrade").formatted(Formatting.DARK_GRAY));
    }
}
