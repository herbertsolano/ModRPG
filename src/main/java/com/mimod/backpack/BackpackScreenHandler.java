package com.mimod.backpack;

import com.mimod.ContainerMenu;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;

/** Ranuras de la mochila + inventario del jugador (como un cofre). La mochila abierta no se puede mover. */
public class BackpackScreenHandler extends ContainerMenu {
    public final int rows;
    /** Ranura del inventario del jugador donde está la mochila (40 = mano izquierda). */
    public final int backpackSlot;
    public final ItemStack backpack;

    public static int encode(int rows, int slot) {
        return rows * 64 + slot;
    }

    /** Lado del cliente. */
    public BackpackScreenHandler(int syncId, PlayerInventory playerInventory, Integer data) {
        this(syncId, playerInventory, data / 64, data % 64, ItemStack.EMPTY);
    }

    public BackpackScreenHandler(int syncId, PlayerInventory playerInventory, int rows, int backpackSlot, ItemStack backpack) {
        super(Backpacks.SCREEN_HANDLER, syncId, backpack.isEmpty() ? new SimpleInventory(rows * 9) : new BackpackInventory(rows * 9, backpack));
        this.rows = rows;
        this.backpackSlot = backpackSlot;
        this.backpack = backpack;
        grid(9, rows, BackpackInventory::allowed);
        player(playerInventory, 8, 31 + rows * 18);
    }

    @Override
    protected Slot playerSlot(PlayerInventory player, int index, int x, int y) {
        return new Slot(player, index, x, y) {
            @Override
            public boolean canTakeItems(PlayerEntity player) {
                return index != backpackSlot;
            }

            @Override
            public boolean canInsert(ItemStack stack) {
                return index != backpackSlot;
            }
        };
    }

    @Override
    public void onSlotClick(int slotIndex, int button, SlotActionType actionType, PlayerEntity player) {
        // Las teclas 1-9 y F (mano izquierda) intercambian con el hueco de la mochila: no se permite.
        if (actionType == SlotActionType.SWAP && (button == backpackSlot || button == 40 && backpackSlot == PlayerInventory.OFF_HAND_SLOT)) return;
        if (slotIndex >= 0 && slotIndex < slots.size() && slots.get(slotIndex).inventory instanceof PlayerInventory
                && slots.get(slotIndex).getIndex() == backpackSlot) return;
        super.onSlotClick(slotIndex, button, actionType, player);
    }

    @Override
    public boolean canUse(PlayerEntity player) {
        return backpack.isEmpty() || player.getInventory().getStack(backpackSlot) == backpack;
    }
}
