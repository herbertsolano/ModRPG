package com.mimod.machine;

import net.fabricmc.fabric.api.registry.FuelRegistry;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventories;
import net.minecraft.inventory.SidedInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.recipe.RecipeEntry;
import net.minecraft.recipe.RecipeManager;
import net.minecraft.recipe.RecipeType;
import net.minecraft.recipe.SmeltingRecipe;
import net.minecraft.recipe.input.SingleStackRecipeInput;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

import java.util.Optional;

/**
 * Ranuras: 0 combustible, 1..N entradas, N+1..2N salidas (N según el nivel). Mientras haya algo que fundir arde el
 * combustible, y todas las entradas avanzan a la vez: un trozo de carbón funde N veces más que en un horno.
 */
public class FactoryFurnaceBlockEntity extends BlockEntity implements SidedInventory, ExtendedScreenHandlerFactory<Integer> {
    public static final int FUEL = 0;
    /** Propiedades sincronizadas: combustible restante, duración del combustible, y por ranura progreso y total. */
    public static final int PROPERTIES = 2 + 2 * FactoryTier.MAX_SLOTS;

    public final FactoryTier tier;
    private final DefaultedList<ItemStack> items;
    private final RecipeManager.MatchGetter<SingleStackRecipeInput, SmeltingRecipe> recipes = RecipeManager.createCachedMatchGetter(RecipeType.SMELTING);
    private int burnTime, fuelTime;
    private final int[] progress = new int[FactoryTier.MAX_SLOTS], total = new int[FactoryTier.MAX_SLOTS];
    private float experience;

    private final PropertyDelegate properties = new PropertyDelegate() {
        @Override
        public int get(int index) {
            if (index == 0) return burnTime;
            if (index == 1) return fuelTime;
            int slot = (index - 2) / 2;
            return (index - 2) % 2 == 0 ? progress[slot] : total[slot];
        }

        @Override
        public void set(int index, int value) {}

        @Override
        public int size() {
            return PROPERTIES;
        }
    };

    public FactoryFurnaceBlockEntity(BlockPos pos, BlockState state) {
        super(Machines.FACTORY_FURNACE_ENTITY, pos, state);
        this.tier = ((FactoryFurnaceBlock) state.getBlock()).tier;
        this.items = DefaultedList.ofSize(1 + 2 * tier.slots, ItemStack.EMPTY);
    }

    public int input(int i) {
        return 1 + i;
    }

    public int output(int i) {
        return 1 + tier.slots + i;
    }

    public static boolean isFuel(ItemStack stack) {
        Integer time = FuelRegistry.INSTANCE.get(stack.getItem());
        return time != null && time > 0;
    }

    private Optional<RecipeEntry<SmeltingRecipe>> recipeFor(World world, int i) {
        ItemStack in = items.get(input(i));
        return in.isEmpty() ? Optional.empty() : recipes.getFirstMatch(new SingleStackRecipeInput(in), world);
    }

    private boolean fits(World world, int i, RecipeEntry<SmeltingRecipe> recipe) {
        ItemStack result = recipe.value().getResult(world.getRegistryManager());
        ItemStack out = items.get(output(i));
        return out.isEmpty() || ItemStack.areItemsAndComponentsEqual(out, result) && out.getCount() + result.getCount() <= out.getMaxCount();
    }

    public static void tick(World world, BlockPos pos, BlockState state, FactoryFurnaceBlockEntity be) {
        boolean wasBurning = be.burnTime > 0, changed = false;
        if (be.burnTime > 0) be.burnTime--;

        @SuppressWarnings("unchecked")
        RecipeEntry<SmeltingRecipe>[] ready = new RecipeEntry[be.tier.slots];
        boolean any = false;
        for (int i = 0; i < be.tier.slots; i++) {
            RecipeEntry<SmeltingRecipe> recipe = be.recipeFor(world, i).orElse(null);
            if (recipe != null && be.fits(world, i, recipe)) {
                ready[i] = recipe;
                any = true;
            }
        }

        if (!be.tier.needsFuel() && be.burnTime == 0 && any) be.fuelTime = be.burnTime = 200;
        ItemStack fuel = be.items.get(FUEL);
        if (be.burnTime == 0 && any && isFuel(fuel)) {
            be.fuelTime = be.burnTime = FuelRegistry.INSTANCE.get(fuel.getItem());
            Item remainder = fuel.getItem().getRecipeRemainder();
            fuel.decrement(1);
            if (fuel.isEmpty() && remainder != null) be.items.set(FUEL, new ItemStack(remainder));
            changed = true;
        }

        for (int i = 0; i < be.tier.slots; i++) {
            if (ready[i] == null) {
                be.progress[i] = 0;
                continue;
            }
            be.total[i] = Math.max(1, ready[i].value().getCookingTime() / be.tier.speed);
            if (be.burnTime <= 0) {
                be.progress[i] = Math.max(0, be.progress[i] - 2);
                continue;
            }
            if (++be.progress[i] >= be.total[i]) {
                be.progress[i] = 0;
                ItemStack result = ready[i].value().getResult(world.getRegistryManager());
                ItemStack out = be.items.get(be.output(i));
                if (out.isEmpty()) be.items.set(be.output(i), result.copy());
                else out.increment(result.getCount());
                be.items.get(be.input(i)).decrement(1);
                be.experience += ready[i].value().getExperience();
                changed = true;
            }
        }

        if (wasBurning != be.burnTime > 0) {
            world.setBlockState(pos, state.with(FactoryFurnaceBlock.LIT, be.burnTime > 0), 3);
            changed = true;
        }
        if (changed || be.burnTime > 0) be.markDirty();
    }

    /** Suelta la experiencia acumulada al sacar lo fundido (como el horno vanilla). */
    public void dropExperience(PlayerEntity player) {
        int orbs = MathHelper.floor(experience);
        if (player.getRandom().nextFloat() < experience - orbs) orbs++;
        experience = 0;
        if (orbs > 0 && player.getWorld() instanceof ServerWorld world) ExperienceOrbEntity.spawn(world, player.getPos(), orbs);
    }

    // ------------------------------------------------------------------ inventario

    @Override
    public int size() {
        return items.size();
    }

    @Override
    public boolean isEmpty() {
        return items.stream().allMatch(ItemStack::isEmpty);
    }

    @Override
    public ItemStack getStack(int slot) {
        return items.get(slot);
    }

    @Override
    public ItemStack removeStack(int slot, int amount) {
        ItemStack stack = Inventories.splitStack(items, slot, amount);
        if (!stack.isEmpty()) markDirty();
        return stack;
    }

    @Override
    public ItemStack removeStack(int slot) {
        return Inventories.removeStack(items, slot);
    }

    @Override
    public void setStack(int slot, ItemStack stack) {
        items.set(slot, stack);
        stack.capCount(getMaxCount(stack));
        markDirty();
    }

    @Override
    public boolean canPlayerUse(PlayerEntity player) {
        return world != null && world.getBlockEntity(pos) == this && player.squaredDistanceTo(pos.toCenterPos()) <= 64;
    }

    @Override
    public void clear() {
        items.clear();
    }

    @Override
    public boolean isValid(int slot, ItemStack stack) {
        if (slot == FUEL) return isFuel(stack);
        return slot < output(0);
    }

    @Override
    public int[] getAvailableSlots(Direction side) {
        int[] slots = side == Direction.UP ? new int[tier.slots] : side == Direction.DOWN ? new int[tier.slots + 1] : new int[]{FUEL};
        if (side == Direction.UP) for (int i = 0; i < tier.slots; i++) slots[i] = input(i);
        if (side == Direction.DOWN) {
            for (int i = 0; i < tier.slots; i++) slots[i] = output(i);
            slots[tier.slots] = FUEL; // cubos vacíos que deja la lava
        }
        return slots;
    }

    /** Las tolvas reparten entre las entradas: solo entra en la que tenga menos de ese objeto. */
    @Override
    public boolean canInsert(int slot, ItemStack stack, Direction dir) {
        if (!isValid(slot, stack)) return false;
        if (slot == FUEL) return true;
        int least = Integer.MAX_VALUE;
        for (int i = 0; i < tier.slots; i++) {
            ItemStack in = items.get(input(i));
            if (in.isEmpty()) least = Math.min(least, 0);
            else if (ItemStack.areItemsAndComponentsEqual(in, stack) && in.getCount() < in.getMaxCount()) least = Math.min(least, in.getCount());
        }
        ItemStack here = items.get(slot);
        return here.isEmpty() ? least == 0 : ItemStack.areItemsAndComponentsEqual(here, stack) && here.getCount() == least;
    }

    @Override
    public boolean canExtract(int slot, ItemStack stack, Direction dir) {
        return slot >= output(0) || slot == FUEL && !isFuel(stack);
    }

    // ------------------------------------------------------------------ guardado y pantalla

    @Override
    protected void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        super.writeNbt(nbt, registries);
        Inventories.writeNbt(nbt, items, registries);
        nbt.putInt("BurnTime", burnTime);
        nbt.putInt("FuelTime", fuelTime);
        nbt.putIntArray("Progress", progress);
        nbt.putFloat("Experience", experience);
    }

    @Override
    protected void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        super.readNbt(nbt, registries);
        items.clear();
        Inventories.readNbt(nbt, items, registries);
        burnTime = nbt.getInt("BurnTime");
        fuelTime = nbt.getInt("FuelTime");
        int[] saved = nbt.getIntArray("Progress");
        System.arraycopy(saved, 0, progress, 0, Math.min(saved.length, progress.length));
        experience = nbt.getFloat("Experience");
    }

    @Override
    public Text getDisplayName() {
        return getCachedState().getBlock().getName();
    }

    @Override
    public Integer getScreenOpeningData(ServerPlayerEntity player) {
        return tier.ordinal();
    }

    @Override
    public ScreenHandler createMenu(int syncId, PlayerInventory playerInventory, PlayerEntity player) {
        return new FactoryScreenHandler(syncId, playerInventory, tier, this, properties);
    }
}
