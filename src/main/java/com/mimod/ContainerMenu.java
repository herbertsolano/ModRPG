package com.mimod;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.slot.Slot;

import java.util.function.Predicate;

/** Ventana con ranuras: primero las suyas (en el orden de su inventario) y después las 36 del jugador; Mayús + clic pasa de unas a otras. */
public abstract class ContainerMenu extends ScreenHandler {
    protected final Inventory inventory;
    private int own;

    protected ContainerMenu(ScreenHandlerType<?> type, int syncId, Inventory inventory) {
        super(type, syncId);
        this.inventory = inventory;
    }

    /** Siguiente ranura propia; solo admite lo que cumpla {@code fits}. */
    protected void slot(int x, int y, Predicate<ItemStack> fits) {
        addSlot(new Slot(inventory, slots.size(), x, y) {
            @Override
            public boolean canInsert(ItemStack stack) {
                return fits.test(stack);
            }
        });
    }

    /** Cuadrícula de cofre. */
    protected void grid(int cols, int rows, Predicate<ItemStack> fits) {
        for (int i = 0; i < cols * rows; i++) slot(8 + i % cols * 18, 18 + i / cols * 18, fits);
    }

    /** Inventario del jugador: se pone al final. */
    protected void player(PlayerInventory player, int x, int y) {
        own = slots.size();
        for (int i = 0; i < 36; i++) addSlot(playerSlot(player, (i + 9) % 36, x + i % 9 * 18, y + i / 9 * 18 + (i < 27 ? 0 : 4)));
    }

    protected Slot playerSlot(PlayerInventory player, int index, int x, int y) {
        return new Slot(player, index, x, y);
    }

    /** Guarda en las ranuras propias lo que viene del jugador. */
    protected boolean store(ItemStack stack) {
        return insertItem(stack, 0, own, false);
    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasStack() || !slot.canTakeItems(player)) return ItemStack.EMPTY;
        ItemStack stack = slot.getStack(), before = stack.copy();
        if (index < own ? !insertItem(stack, own, slots.size(), true) : !store(stack)) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setStack(ItemStack.EMPTY);
        else slot.markDirty();
        if (index < own) slot.onTakeItem(player, before);
        return before;
    }

    @Override
    public boolean canUse(PlayerEntity player) {
        return inventory.canPlayerUse(player);
    }
}
