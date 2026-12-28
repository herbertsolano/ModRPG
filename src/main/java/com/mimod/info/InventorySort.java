package com.mimod.info;

import com.mimod.DragonRealmMod;
import com.mimod.backpack.BackpackScreenHandler;
import com.mimod.decor.Decorations;
import com.mimod.storage.BigChests.BigChestHandler;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.BlockState;
import net.minecraft.block.SlabBlock;
import net.minecraft.block.StairsBlock;
import net.minecraft.block.enums.BlockHalf;
import net.minecraft.block.enums.SlabType;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.registry.Registries;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ShulkerBoxScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Comodidades (ideas de Quark): ordenar inventarios con un botón y sentarse en escaleras y losas con la mano vacía. */
public final class InventorySort {
    public record SortPayload() implements CustomPayload {
        public static final Id<SortPayload> ID = new Id<>(Identifier.of(DragonRealmMod.MOD_ID, "sort_inventory"));
        public static final PacketCodec<RegistryByteBuf, SortPayload> CODEC = PacketCodec.unit(new SortPayload());
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    private InventorySort() {}

    /** Junta los montones iguales y los ordena por objeto (huecos al final), en las ranuras [from, to). */
    public static void sort(Inventory inventory, int from, int to) {
        List<ItemStack> merged = new ArrayList<>();
        for (int i = from; i < to; i++) {
            ItemStack stack = inventory.getStack(i);
            if (stack.isEmpty()) continue;
            ItemStack rest = stack.copy();
            for (ItemStack m : merged) {
                if (rest.isEmpty()) break;
                if (ItemStack.areItemsAndComponentsEqual(m, rest) && m.getCount() < m.getMaxCount()) {
                    int move = Math.min(rest.getCount(), m.getMaxCount() - m.getCount());
                    m.increment(move);
                    rest.decrement(move);
                }
            }
            if (!rest.isEmpty()) merged.add(rest);
        }
        merged.sort(Comparator.comparing((ItemStack s) -> Registries.ITEM.getId(s.getItem()).toString()).thenComparing(s -> -s.getCount()));
        for (int i = from; i < to; i++) inventory.setStack(i, i - from < merged.size() ? merged.get(i - from) : ItemStack.EMPTY);
        inventory.markDirty();
    }

    /** Ordena el contenedor abierto (cofre, cofre grande, shulker o mochila) o, si no hay, el inventario del jugador sin la barra rápida. */
    public static void sortFor(ServerPlayerEntity player) {
        ScreenHandler open = player.currentScreenHandler;
        if (open instanceof GenericContainerScreenHandler || open instanceof ShulkerBoxScreenHandler || open instanceof BigChestHandler
                || open instanceof BackpackScreenHandler) {
            Inventory inventory = open.slots.getFirst().inventory;
            sort(inventory, 0, inventory.size());
        } else sort(player.getInventory(), 9, 36);
        open.sendContentUpdates();
    }

    /** ¿Se puede sentar aquí? Escalera o losa de abajo, con aire encima. */
    public static boolean seat(BlockState state) {
        if (state.getBlock() instanceof StairsBlock) return state.get(Properties.BLOCK_HALF) == BlockHalf.BOTTOM;
        return state.getBlock() instanceof SlabBlock && state.get(Properties.SLAB_TYPE) == SlabType.BOTTOM;
    }

    public static void init() {
        PayloadTypeRegistry.playC2S().register(SortPayload.ID, SortPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(SortPayload.ID, (payload, context) -> sortFor(context.player()));
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (hand != Hand.MAIN_HAND || player.isSneaking() || !player.getMainHandStack().isEmpty() || player.hasVehicle()) return ActionResult.PASS;
            var pos = hit.getBlockPos();
            if (!seat(world.getBlockState(pos)) || !world.getBlockState(pos.up()).isAir()) return ActionResult.PASS;
            if (!world.isClient) Decorations.sit(world, pos, player);
            return ActionResult.success(world.isClient);
        });
    }
}
