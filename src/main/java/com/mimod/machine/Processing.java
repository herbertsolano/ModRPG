package com.mimod.machine;

import com.mimod.DragonRealmMod;
import com.mimod.item.ModItems;
import com.mojang.serialization.MapCodec;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.registry.FuelRegistry;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventories;
import net.minecraft.inventory.SidedInventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.screen.ArrayPropertyDelegate;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.slot.Slot;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

/** Procesado de minerales (idea de las máquinas de Mekanism, hecho a nuestra manera con combustible en vez de energía):
 *  enriquecimiento ×2 (mena → 2 polvos), purificador ×3 (+ oxígeno: mena → 3 grumos → trituradora → polvo sucio → enriquecimiento → polvo),
 *  inyección química ×4 (+ ácido: mena → 4 esquirlas → purificador → grumo…). Los polvos se funden en lingotes.
 *  Mejora de velocidad: hasta 8 en su ranura, cada una +1× de velocidad (y gasta algo más de combustible). */
public final class Processing {
    private Processing() {}

    public enum Process {
        ENRICHMENT("enrichment_chamber", null), CRUSHING("crusher", null), PURIFICATION("purification_chamber", "oxygen"),
        INJECTION("chemical_injection_chamber", "acid");

        public final String id;
        /** Gas que necesita (null = ninguno): {@code oxygen} = cápsula de oxígeno, {@code acid} = vial de ácido. */
        public final String gas;
        final Map<Item, ItemStack> recipes = new HashMap<>();

        Process(String id, String gas) {
            this.id = id;
            this.gas = gas;
        }

        public ItemStack result(Item input) {
            ItemStack out = recipes.get(input);
            return out == null ? ItemStack.EMPTY : out.copy();
        }

        public Map<Item, ItemStack> recipes() {
            return recipes;
        }
    }

    // ---- objetos ----
    public enum Metal { IRON, GOLD, COPPER }

    public static final Map<Metal, Item> DUST = new EnumMap<>(Metal.class), DIRTY_DUST = new EnumMap<>(Metal.class),
            CLUMP = new EnumMap<>(Metal.class), SHARD = new EnumMap<>(Metal.class);

    static {
        for (Metal m : Metal.values()) {
            String n = m.name().toLowerCase();
            DUST.put(m, ModItems.register(n + "_dust", new Item(new Item.Settings())));
            DIRTY_DUST.put(m, ModItems.register("dirty_" + n + "_dust", new Item(new Item.Settings())));
            CLUMP.put(m, ModItems.register(n + "_clump", new Item(new Item.Settings())));
            SHARD.put(m, ModItems.register(n + "_shard", new Item(new Item.Settings())));
        }
    }

    public static final Item OXYGEN_CAPSULE = ModItems.register("oxygen_capsule", new Item(new Item.Settings()));
    public static final Item ACID_VIAL = ModItems.register("acid_vial", new Item(new Item.Settings()));
    public static final Item SPEED_UPGRADE = ModItems.register("speed_upgrade", new Item(new Item.Settings().maxCount(8)));
    /** Operaciones que da cada cápsula o vial. */
    public static final int GAS_PER_ITEM = 10, MAX_GAS = 100, BASE_TIME = 200, MAX_UPGRADES = 8;

    // ---- recetas ----
    private static void add(Process p, Item in, Item out, int count) {
        p.recipes.put(in, new ItemStack(out, count));
    }

    static {
        Map<Metal, List<Item>> ores = Map.of(
                Metal.IRON, List.of(Items.RAW_IRON, Items.IRON_ORE, Items.DEEPSLATE_IRON_ORE),
                Metal.GOLD, List.of(Items.RAW_GOLD, Items.GOLD_ORE, Items.DEEPSLATE_GOLD_ORE, Items.NETHER_GOLD_ORE),
                Metal.COPPER, List.of(Items.RAW_COPPER, Items.COPPER_ORE, Items.DEEPSLATE_COPPER_ORE));
        Map<Metal, Item> ingots = Map.of(Metal.IRON, Items.IRON_INGOT, Metal.GOLD, Items.GOLD_INGOT, Metal.COPPER, Items.COPPER_INGOT);
        for (Metal m : Metal.values()) {
            for (Item ore : ores.get(m)) {
                add(Process.ENRICHMENT, ore, DUST.get(m), 2);
                add(Process.PURIFICATION, ore, CLUMP.get(m), 3);
                add(Process.INJECTION, ore, SHARD.get(m), 4);
            }
            add(Process.ENRICHMENT, DIRTY_DUST.get(m), DUST.get(m), 1);
            add(Process.CRUSHING, CLUMP.get(m), DIRTY_DUST.get(m), 1);
            add(Process.CRUSHING, ingots.get(m), DUST.get(m), 1);
            add(Process.PURIFICATION, SHARD.get(m), CLUMP.get(m), 1);
        }
        add(Process.ENRICHMENT, Items.COAL_ORE, Items.COAL, 2);
        add(Process.ENRICHMENT, Items.DEEPSLATE_COAL_ORE, Items.COAL, 2);
        add(Process.ENRICHMENT, Items.DIAMOND_ORE, Items.DIAMOND, 2);
        add(Process.ENRICHMENT, Items.DEEPSLATE_DIAMOND_ORE, Items.DIAMOND, 2);
        add(Process.ENRICHMENT, Items.EMERALD_ORE, Items.EMERALD, 2);
        add(Process.ENRICHMENT, Items.DEEPSLATE_EMERALD_ORE, Items.EMERALD, 2);
        add(Process.ENRICHMENT, Items.REDSTONE_ORE, Items.REDSTONE, 12);
        add(Process.ENRICHMENT, Items.DEEPSLATE_REDSTONE_ORE, Items.REDSTONE, 12);
        add(Process.ENRICHMENT, Items.LAPIS_ORE, Items.LAPIS_LAZULI, 12);
        add(Process.ENRICHMENT, Items.DEEPSLATE_LAPIS_ORE, Items.LAPIS_LAZULI, 12);
        add(Process.ENRICHMENT, Items.NETHER_QUARTZ_ORE, Items.QUARTZ, 4);
        add(Process.ENRICHMENT, Items.GRAVEL, Items.FLINT, 1);
        add(Process.CRUSHING, Items.COBBLESTONE, Items.GRAVEL, 1);
        add(Process.CRUSHING, Items.GRAVEL, Items.SAND, 1);
        add(Process.CRUSHING, Items.BONE, Items.BONE_MEAL, 6);
        add(Process.CRUSHING, Items.BLAZE_ROD, Items.BLAZE_POWDER, 4);
        add(Process.CRUSHING, Items.WHITE_WOOL, Items.STRING, 4);
        add(Process.PURIFICATION, Items.ANCIENT_DEBRIS, Items.NETHERITE_SCRAP, 2);
    }

    // ---- bloques ----
    public static final Map<Process, MachineBlock> BLOCKS = new EnumMap<>(Process.class);

    static {
        for (Process p : Process.values()) {
            Identifier id = Identifier.of(DragonRealmMod.MOD_ID, p.id);
            MachineBlock block = Registry.register(Registries.BLOCK, id, new MachineBlock(p,
                    AbstractBlock.Settings.copy(Blocks.IRON_BLOCK).strength(3.5F, 6.0F).requiresTool()
                            .luminance(state -> state.get(FactoryFurnaceBlock.LIT) ? 10 : 0)));
            Registry.register(Registries.ITEM, id, new BlockItem(block, new Item.Settings()));
            BLOCKS.put(p, block);
        }
    }

    public static final BlockEntityType<MachineEntity> ENTITY = Registry.register(Registries.BLOCK_ENTITY_TYPE,
            Identifier.of(DragonRealmMod.MOD_ID, "processing_machine"),
            BlockEntityType.Builder.create(MachineEntity::new, BLOCKS.values().toArray(new Block[0])).build());

    public static final ScreenHandlerType<MachineScreenHandler> SCREEN_HANDLER = Registry.register(Registries.SCREEN_HANDLER,
            Identifier.of(DragonRealmMod.MOD_ID, "processing_machine"), new ExtendedScreenHandlerType<>(MachineScreenHandler::new, PacketCodecs.VAR_INT.cast()));

    public static List<Item> items() {
        List<Item> all = new ArrayList<>();
        for (MachineBlock b : BLOCKS.values()) all.add(b.asItem());
        for (Metal m : Metal.values()) all.addAll(List.of(DUST.get(m), DIRTY_DUST.get(m), CLUMP.get(m), SHARD.get(m)));
        all.addAll(List.of(OXYGEN_CAPSULE, ACID_VIAL, SPEED_UPGRADE));
        return all;
    }

    public static void init() {}

    /** Usa el bloque del horno factoría (orientación, encendido, humo) con su propia máquina dentro. */
    public static class MachineBlock extends FactoryFurnaceBlock {
        public final Process process;

        public MachineBlock(Process process, Settings settings) {
            super(FactoryTier.BASIC, settings);
            this.process = process;
        }

        @Override
        protected MapCodec<? extends BlockWithEntity> getCodec() {
            return createCodec(settings -> new MachineBlock(process, settings));
        }

        @Override
        public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
            return new MachineEntity(pos, state);
        }

        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
            return world.isClient ? null : validateTicker(type, ENTITY, MachineEntity::tick);
        }

        @Override
        protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
            if (!world.isClient && world.getBlockEntity(pos) instanceof MachineEntity machine) player.openHandledScreen(machine);
            return ActionResult.success(world.isClient);
        }

        @Override
        protected void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
            if (!state.isOf(newState.getBlock()) && world.getBlockEntity(pos) instanceof MachineEntity machine) {
                ItemScatterer.spawn(world, pos, machine);
                world.updateComparators(pos, this);
            }
            super.onStateReplaced(state, world, pos, newState, moved);
        }
    }

    /** Ranuras: combustible, entrada, gas, mejoras, salida. */
    public static class MachineEntity extends BlockEntity implements SidedInventory, ExtendedScreenHandlerFactory<Integer> {
        public static final int FUEL = 0, INPUT = 1, GAS = 2, UPGRADE = 3, OUTPUT = 4;
        private final DefaultedList<ItemStack> items = DefaultedList.ofSize(5, ItemStack.EMPTY);
        private int burnTime, fuelTime, progress, total, gas;
        private final PropertyDelegate properties = new PropertyDelegate() {
            @Override public int get(int i) {
                return switch (i) { case 0 -> burnTime; case 1 -> fuelTime; case 2 -> progress; case 3 -> total; default -> gas; };
            }
            @Override public void set(int i, int v) {}
            @Override public int size() { return 5; }
        };

        public MachineEntity(BlockPos pos, BlockState state) {
            super(ENTITY, pos, state);
        }

        public Process process() {
            return getCachedState().getBlock() instanceof MachineBlock b ? b.process : Process.ENRICHMENT;
        }

        public int upgrades() {
            return Math.min(MAX_UPGRADES, items.get(UPGRADE).isOf(SPEED_UPGRADE) ? items.get(UPGRADE).getCount() : 0);
        }

        /** Ticks que tarda cada operación. */
        public int processTime() {
            return Math.max(1, BASE_TIME / (1 + upgrades()));
        }

        public int gas() {
            return gas;
        }

        private static Item gasItem(Process p) {
            return p.gas == null ? null : p.gas.equals("oxygen") ? OXYGEN_CAPSULE : ACID_VIAL;
        }

        public static void tick(World world, BlockPos pos, BlockState state, MachineEntity be) {
            Process p = be.process();
            boolean wasBurning = be.burnTime > 0, changed = false;
            if (be.burnTime > 0) be.burnTime = Math.max(0, be.burnTime - (1 + be.upgrades() / 2));
            // rellenar el depósito de gas
            Item gasItem = gasItem(p);
            ItemStack gasStack = be.items.get(GAS);
            if (gasItem != null && gasStack.isOf(gasItem) && be.gas + GAS_PER_ITEM <= MAX_GAS) {
                gasStack.decrement(1);
                be.gas += GAS_PER_ITEM;
                changed = true;
            }
            ItemStack result = p.result(be.items.get(INPUT).getItem());
            ItemStack out = be.items.get(OUTPUT);
            boolean ready = !result.isEmpty() && (gasItem == null || be.gas > 0)
                    && (out.isEmpty() || ItemStack.areItemsAndComponentsEqual(out, result) && out.getCount() + result.getCount() <= out.getMaxCount());
            ItemStack fuel = be.items.get(FUEL);
            if (be.burnTime == 0 && ready && FactoryFurnaceBlockEntity.isFuel(fuel)) {
                be.fuelTime = be.burnTime = FuelRegistry.INSTANCE.get(fuel.getItem());
                Item remainder = fuel.getItem().getRecipeRemainder();
                fuel.decrement(1);
                if (fuel.isEmpty() && remainder != null) be.items.set(FUEL, new ItemStack(remainder));
                changed = true;
            }
            be.total = be.processTime();
            if (!ready) be.progress = 0;
            else if (be.burnTime <= 0) be.progress = Math.max(0, be.progress - 2);
            else if (++be.progress >= be.total) {
                be.progress = 0;
                if (out.isEmpty()) be.items.set(OUTPUT, result);
                else out.increment(result.getCount());
                be.items.get(INPUT).decrement(1);
                if (gasItem != null) be.gas--;
                changed = true;
            }
            if (wasBurning != be.burnTime > 0) {
                world.setBlockState(pos, state.with(FactoryFurnaceBlock.LIT, be.burnTime > 0), 3);
                changed = true;
            }
            if (changed || be.burnTime > 0) be.markDirty();
        }

        @Override public int size() { return items.size(); }
        @Override public boolean isEmpty() { return items.stream().allMatch(ItemStack::isEmpty); }
        @Override public ItemStack getStack(int slot) { return items.get(slot); }
        @Override public ItemStack removeStack(int slot, int amount) { ItemStack s = Inventories.splitStack(items, slot, amount); markDirty(); return s; }
        @Override public ItemStack removeStack(int slot) { return Inventories.removeStack(items, slot); }
        @Override public void setStack(int slot, ItemStack stack) { items.set(slot, stack); markDirty(); }
        @Override public boolean canPlayerUse(PlayerEntity player) { return pos.isWithinDistance(player.getPos(), 8); }
        @Override public void clear() { items.clear(); }

        @Override
        public boolean isValid(int slot, ItemStack stack) {
            return switch (slot) {
                case FUEL -> FactoryFurnaceBlockEntity.isFuel(stack);
                case INPUT -> !process().result(stack.getItem()).isEmpty();
                case GAS -> gasItem(process()) != null && stack.isOf(gasItem(process()));
                case UPGRADE -> stack.isOf(SPEED_UPGRADE);
                default -> false;
            };
        }

        @Override
        public int[] getAvailableSlots(Direction side) {
            return side == Direction.DOWN ? new int[]{OUTPUT, FUEL} : side == Direction.UP ? new int[]{INPUT} : new int[]{FUEL, GAS};
        }

        @Override
        public boolean canInsert(int slot, ItemStack stack, Direction dir) {
            return slot != OUTPUT && slot != UPGRADE && isValid(slot, stack);
        }

        @Override
        public boolean canExtract(int slot, ItemStack stack, Direction dir) {
            return slot == OUTPUT || slot == FUEL && stack.isOf(Items.BUCKET);
        }

        @Override
        protected void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
            super.writeNbt(nbt, registries);
            Inventories.writeNbt(nbt, items, registries);
            nbt.putInt("Burn", burnTime);
            nbt.putInt("FuelTime", fuelTime);
            nbt.putInt("Progress", progress);
            nbt.putInt("Gas", gas);
        }

        @Override
        protected void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
            super.readNbt(nbt, registries);
            items.clear();
            Inventories.readNbt(nbt, items, registries);
            burnTime = nbt.getInt("Burn");
            fuelTime = nbt.getInt("FuelTime");
            progress = nbt.getInt("Progress");
            gas = nbt.getInt("Gas");
        }

        @Override public Text getDisplayName() { return Text.translatable("block.mimod." + process().id); }
        @Override public Integer getScreenOpeningData(ServerPlayerEntity player) { return process().ordinal(); }

        @Override
        public ScreenHandler createMenu(int syncId, PlayerInventory playerInventory, PlayerEntity player) {
            return new MachineScreenHandler(syncId, playerInventory, process(), this, properties);
        }
    }

    public static class MachineScreenHandler extends ScreenHandler {
        public static final int FUEL_X = 56, FUEL_Y = 53, INPUT_X = 56, INPUT_Y = 17, GAS_X = 26, GAS_Y = 35, UPGRADE_X = 152, UPGRADE_Y = 18,
                OUTPUT_X = 116, OUTPUT_Y = 35;
        public final Process process;
        private final net.minecraft.inventory.Inventory inventory;
        private final PropertyDelegate properties;

        public MachineScreenHandler(int syncId, PlayerInventory playerInventory, Integer process) {
            this(syncId, playerInventory, Process.values()[process], new SimpleInventory(5), new ArrayPropertyDelegate(5));
        }

        public MachineScreenHandler(int syncId, PlayerInventory playerInventory, Process process, net.minecraft.inventory.Inventory inventory, PropertyDelegate properties) {
            super(SCREEN_HANDLER, syncId);
            this.process = process;
            this.inventory = inventory;
            this.properties = properties;
            addSlot(filtered(inventory, MachineEntity.FUEL, FUEL_X, FUEL_Y, FactoryFurnaceBlockEntity::isFuel));
            addSlot(filtered(inventory, MachineEntity.INPUT, INPUT_X, INPUT_Y, s -> !process.result(s.getItem()).isEmpty()));
            addSlot(filtered(inventory, MachineEntity.GAS, GAS_X, GAS_Y,
                    s -> process.gas != null && s.isOf(process.gas.equals("oxygen") ? OXYGEN_CAPSULE : ACID_VIAL)));
            addSlot(filtered(inventory, MachineEntity.UPGRADE, UPGRADE_X, UPGRADE_Y, s -> s.isOf(SPEED_UPGRADE)));
            addSlot(filtered(inventory, MachineEntity.OUTPUT, OUTPUT_X, OUTPUT_Y, s -> false));
            for (int row = 0; row < 3; row++)
                for (int col = 0; col < 9; col++) addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            for (int col = 0; col < 9; col++) addSlot(new Slot(playerInventory, col, 8 + col * 18, 142));
            addProperties(properties);
        }

        private Slot filtered(net.minecraft.inventory.Inventory inv, int index, int x, int y, java.util.function.Predicate<ItemStack> ok) {
            return new Slot(inv, index, x, y) {
                @Override public boolean canInsert(ItemStack stack) { return ok.test(stack); }
                @Override public boolean isEnabled() { return index != MachineEntity.GAS || process.gas != null; }
            };
        }

        public float burn() {
            return properties.get(1) == 0 ? 0 : properties.get(0) / (float) properties.get(1);
        }

        public float progress() {
            return properties.get(3) == 0 ? 0 : properties.get(2) / (float) properties.get(3);
        }

        public float gas() {
            return properties.get(4) / (float) MAX_GAS;
        }

        @Override
        public ItemStack quickMove(PlayerEntity player, int index) {
            Slot slot = slots.get(index);
            if (!slot.hasStack()) return ItemStack.EMPTY;
            ItemStack stack = slot.getStack(), original = stack.copy();
            if (index < 5) {
                if (!insertItem(stack, 5, slots.size(), true)) return ItemStack.EMPTY;
            } else {
                boolean moved = false;
                for (int i = 0; i < 4 && !moved; i++) if (slots.get(i).canInsert(stack)) moved = insertItem(stack, i, i + 1, false);
                if (!moved) return ItemStack.EMPTY;
            }
            if (stack.isEmpty()) slot.setStack(ItemStack.EMPTY);
            else slot.markDirty();
            return original;
        }

        @Override
        public boolean canUse(PlayerEntity player) {
            return inventory.canPlayerUse(player);
        }
    }
}
