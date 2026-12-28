package com.mimod.machine;

import net.minecraft.block.BlockState;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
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
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

import java.util.Optional;

/**
 * Ranuras: 0 combustible, 1..N entradas, N+1..2N salidas (N según el nivel). Mientras haya algo que fundir arde el
 * combustible, y todas las entradas avanzan a la vez: un trozo de carbón funde N veces más que en un horno.
 */
public class FactoryFurnaceBlockEntity extends FuelMachineEntity {
    /** Propiedades sincronizadas: combustible restante, duración del combustible, y por ranura progreso y total. */
    public static final int PROPERTIES = 2 + 2 * FactoryTier.MAX_SLOTS;

    public final FactoryTier tier;
    private final RecipeManager.MatchGetter<SingleStackRecipeInput, SmeltingRecipe> recipes = RecipeManager.createCachedMatchGetter(RecipeType.SMELTING);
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
        super(Machines.FACTORY_FURNACE_ENTITY, pos, state, 1 + 2 * ((FactoryFurnaceBlock) state.getBlock()).tier.slots);
        this.tier = ((FactoryFurnaceBlock) state.getBlock()).tier;
    }

    public int input(int i) {
        return 1 + i;
    }

    public int output(int i) {
        return 1 + tier.slots + i;
    }

    private Optional<RecipeEntry<SmeltingRecipe>> recipeFor(World world, int i) {
        ItemStack in = items.get(input(i));
        return in.isEmpty() ? Optional.empty() : recipes.getFirstMatch(new SingleStackRecipeInput(in), world);
    }

    @Override
    protected void work(World world) {
        @SuppressWarnings("unchecked")
        RecipeEntry<SmeltingRecipe>[] ready = new RecipeEntry[tier.slots];
        boolean any = false;
        for (int i = 0; i < tier.slots; i++) {
            RecipeEntry<SmeltingRecipe> recipe = recipeFor(world, i).orElse(null);
            if (recipe == null || !fits(output(i), recipe.value().getResult(world.getRegistryManager()))) continue;
            ready[i] = recipe;
            any = true;
        }
        if (any && burnTime == 0 && !tier.needsFuel()) fuelTime = burnTime = 200;
        if (any) feed();
        for (int i = 0; i < tier.slots; i++) {
            if (ready[i] == null) {
                progress[i] = 0;
                continue;
            }
            SmeltingRecipe recipe = ready[i].value();
            total[i] = Math.max(1, recipe.getCookingTime() / tier.speed);
            if (burnTime <= 0) progress[i] = Math.max(0, progress[i] - 2);
            else if (++progress[i] >= total[i]) {
                progress[i] = 0;
                produce(input(i), output(i), recipe.getResult(world.getRegistryManager()));
                experience += recipe.getExperience();
            }
        }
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
        nbt.putIntArray("Progress", progress);
        nbt.putFloat("Experience", experience);
    }

    @Override
    protected void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        super.readNbt(nbt, registries);
        int[] saved = nbt.getIntArray("Progress");
        System.arraycopy(saved, 0, progress, 0, Math.min(saved.length, progress.length));
        experience = nbt.getFloat("Experience");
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
