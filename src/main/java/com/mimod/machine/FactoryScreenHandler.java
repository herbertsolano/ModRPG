package com.mimod.machine;

import com.mimod.ContainerMenu;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ArrayPropertyDelegate;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.slot.Slot;

/** Combustible a la izquierda; cada entrada arriba con su salida debajo; inventario del jugador abajo. */
public class FactoryScreenHandler extends ContainerMenu {
    public static final int FUEL_X = 8, FUEL_Y = 48, INPUT_Y = 18, OUTPUT_Y = 58, COLUMN = 19;
    public final FactoryTier tier;
    private final PropertyDelegate properties;

    /** Lado del cliente. */
    public FactoryScreenHandler(int syncId, PlayerInventory playerInventory, Integer tier) {
        this(syncId, playerInventory, FactoryTier.values()[tier], new SimpleInventory(1 + 2 * FactoryTier.values()[tier].slots),
                new ArrayPropertyDelegate(FactoryFurnaceBlockEntity.PROPERTIES));
    }

    public FactoryScreenHandler(int syncId, PlayerInventory playerInventory, FactoryTier tier, Inventory inventory, PropertyDelegate properties) {
        super(Machines.FACTORY_SCREEN_HANDLER, syncId, inventory);
        this.tier = tier;
        this.properties = properties;
        slot(FUEL_X, FUEL_Y, FuelMachineEntity::isFuel);
        for (int i = 0; i < tier.slots; i++) slot(columnX(i), INPUT_Y, stack -> true);
        for (int i = 0; i < tier.slots; i++) {
            addSlot(new Slot(inventory, 1 + tier.slots + i, columnX(i), OUTPUT_Y) {
                @Override
                public boolean canInsert(ItemStack stack) {
                    return false;
                }

                @Override
                public void onTakeItem(PlayerEntity player, ItemStack stack) {
                    if (inventory instanceof FactoryFurnaceBlockEntity factory) factory.dropExperience(player);
                    super.onTakeItem(player, stack);
                }
            });
        }
        player(playerInventory, 8, 94);
        addProperties(properties);
    }

    /** Columnas centradas en el espacio a la derecha del combustible. */
    public int columnX(int i) {
        return 34 + (FactoryTier.MAX_SLOTS - tier.slots) * COLUMN / 2 + i * COLUMN;
    }

    public float burn() {
        int max = properties.get(1);
        return max == 0 ? 0 : properties.get(0) / (float) max;
    }

    public float progress(int slot) {
        int total = properties.get(3 + 2 * slot);
        return total == 0 ? 0 : properties.get(2 + 2 * slot) / (float) total;
    }

    @Override
    protected boolean store(ItemStack stack) {
        return FuelMachineEntity.isFuel(stack) && insertItem(stack, 0, 1, false) || insertItem(stack, 1, 1 + tier.slots, false);
    }
}
