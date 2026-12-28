package com.mimod.machine;

import net.fabricmc.fabric.api.registry.FuelRegistry;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventories;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SidedInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.text.Text;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Dentro de una máquina con fuego: sus ranuras (la 0 es el combustible), lo que le queda de fuego y su guardado. */
public abstract class FuelMachineEntity extends BlockEntity implements SidedInventory, ExtendedScreenHandlerFactory<Integer> {
    public static final int FUEL = 0;
    protected final DefaultedList<ItemStack> items;
    protected int burnTime, fuelTime;

    protected FuelMachineEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int slots) {
        super(type, pos, state);
        items = DefaultedList.ofSize(slots, ItemStack.EMPTY);
    }

    public static boolean isFuel(ItemStack stack) {
        Integer time = FuelRegistry.INSTANCE.get(stack.getItem());
        return time != null && time > 0;
    }

    /** Lo que hace cada tick; si tiene trabajo pide fuego con {@link #feed()}. */
    protected abstract void work(World world);

    protected int burnRate() {
        return 1;
    }

    public static void tick(World world, BlockPos pos, BlockState state, FuelMachineEntity machine) {
        boolean wasBurning = machine.burnTime > 0;
        machine.burnTime = Math.max(0, machine.burnTime - machine.burnRate());
        machine.work(world);
        boolean burning = machine.burnTime > 0;
        if (wasBurning != burning) world.setBlockState(pos, state.with(FuelMachineBlock.LIT, burning), 3);
        if (wasBurning || burning) machine.markDirty();
    }

    /** Si no queda fuego, quema la siguiente pieza de combustible. */
    protected void feed() {
        ItemStack fuel = items.get(FUEL);
        if (burnTime > 0 || !isFuel(fuel)) return;
        fuelTime = burnTime = FuelRegistry.INSTANCE.get(fuel.getItem());
        Item remainder = fuel.getItem().getRecipeRemainder();
        fuel.decrement(1);
        if (fuel.isEmpty() && remainder != null) items.set(FUEL, new ItemStack(remainder));
    }

    protected boolean fits(int slot, ItemStack result) {
        ItemStack out = items.get(slot);
        return out.isEmpty() || ItemStack.areItemsAndComponentsEqual(out, result) && out.getCount() + result.getCount() <= out.getMaxCount();
    }

    /** Gasta uno de la entrada y deja el resultado en la salida. */
    protected void produce(int input, int output, ItemStack result) {
        ItemStack out = items.get(output);
        if (out.isEmpty()) items.set(output, result.copy());
        else out.increment(result.getCount());
        items.get(input).decrement(1);
    }

    @Override public int size() { return items.size(); }
    @Override public boolean isEmpty() { return items.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getStack(int slot) { return items.get(slot); }
    @Override public ItemStack removeStack(int slot) { return Inventories.removeStack(items, slot); }
    @Override public boolean canPlayerUse(PlayerEntity player) { return Inventory.canPlayerUse(this, player); }
    @Override public void clear() { items.clear(); }
    @Override public Text getDisplayName() { return getCachedState().getBlock().getName(); }

    @Override
    public ItemStack removeStack(int slot, int amount) {
        ItemStack stack = Inventories.splitStack(items, slot, amount);
        if (!stack.isEmpty()) markDirty();
        return stack;
    }

    @Override
    public void setStack(int slot, ItemStack stack) {
        items.set(slot, stack);
        stack.capCount(getMaxCount(stack));
        markDirty();
    }

    @Override
    protected void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        super.writeNbt(nbt, registries);
        Inventories.writeNbt(nbt, items, registries);
        nbt.putInt("BurnTime", burnTime);
        nbt.putInt("FuelTime", fuelTime);
    }

    @Override
    protected void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        super.readNbt(nbt, registries);
        items.clear();
        Inventories.readNbt(nbt, items, registries);
        burnTime = nbt.getInt(nbt.contains("Burn") ? "Burn" : "BurnTime"); // «Burn»: máquinas guardadas por versiones anteriores
        fuelTime = nbt.getInt("FuelTime");
    }
}
