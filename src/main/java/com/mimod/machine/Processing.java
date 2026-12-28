package com.mimod.machine;

import com.mimod.ContainerMenu;
import com.mimod.item.ModItems;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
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
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.mimod.DragonRealmMod.id;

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
            Identifier id = id(p.id);
            MachineBlock block = Registry.register(Registries.BLOCK, id, new MachineBlock(p,
                    AbstractBlock.Settings.copy(Blocks.IRON_BLOCK).strength(3.5F, 6.0F).requiresTool()
                            .luminance(state -> state.get(FuelMachineBlock.LIT) ? 10 : 0)));
            Registry.register(Registries.ITEM, id, new BlockItem(block, new Item.Settings()));
            BLOCKS.put(p, block);
        }
    }

    public static final BlockEntityType<MachineEntity> ENTITY = Registry.register(Registries.BLOCK_ENTITY_TYPE,
            id("processing_machine"),
            BlockEntityType.Builder.create(MachineEntity::new, BLOCKS.values().toArray(new Block[0])).build());

    public static final ScreenHandlerType<MachineScreenHandler> SCREEN_HANDLER = Registry.register(Registries.SCREEN_HANDLER,
            id("processing_machine"), new ExtendedScreenHandlerType<>(MachineScreenHandler::new, PacketCodecs.VAR_INT.cast()));

    public static List<Item> items() {
        List<Item> all = new ArrayList<>();
        for (MachineBlock b : BLOCKS.values()) all.add(b.asItem());
        for (Metal m : Metal.values()) all.addAll(List.of(DUST.get(m), DIRTY_DUST.get(m), CLUMP.get(m), SHARD.get(m)));
        all.addAll(List.of(OXYGEN_CAPSULE, ACID_VIAL, SPEED_UPGRADE));
        return all;
    }

    public static void init() {}

    public static class MachineBlock extends FuelMachineBlock {
        public final Process process;

        public MachineBlock(Process process, Settings settings) {
            super(settings, MachineEntity::new);
            this.process = process;
        }
    }

    /** Ranuras: combustible, entrada, gas, mejoras, salida. */
    public static class MachineEntity extends FuelMachineEntity {
        public static final int INPUT = 1, GAS = 2, UPGRADE = 3, OUTPUT = 4;
        private int progress, total, gas;
        private final PropertyDelegate properties = new PropertyDelegate() {
            @Override public int get(int i) {
                return switch (i) { case 0 -> burnTime; case 1 -> fuelTime; case 2 -> progress; case 3 -> total; default -> gas; };
            }
            @Override public void set(int i, int v) {}
            @Override public int size() { return 5; }
        };

        public MachineEntity(BlockPos pos, BlockState state) {
            super(ENTITY, pos, state, 5);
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

        @Override
        protected int burnRate() {
            return 1 + upgrades() / 2;
        }

        @Override
        protected void work(World world) {
            Item gasItem = gasItem(process());
            ItemStack gasStack = items.get(GAS);
            if (gasItem != null && gasStack.isOf(gasItem) && gas + GAS_PER_ITEM <= MAX_GAS) { // rellena el depósito
                gasStack.decrement(1);
                gas += GAS_PER_ITEM;
                markDirty();
            }
            ItemStack result = process().result(items.get(INPUT).getItem());
            boolean ready = !result.isEmpty() && (gasItem == null || gas > 0) && fits(OUTPUT, result);
            if (ready) feed();
            total = processTime();
            if (!ready) progress = 0;
            else if (burnTime <= 0) progress = Math.max(0, progress - 2);
            else if (++progress >= total) {
                progress = 0;
                produce(INPUT, OUTPUT, result);
                if (gasItem != null) gas--;
            }
        }

        @Override
        public boolean isValid(int slot, ItemStack stack) {
            return switch (slot) {
                case FUEL -> isFuel(stack);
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
            nbt.putInt("Progress", progress);
            nbt.putInt("Gas", gas);
        }

        @Override
        protected void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
            super.readNbt(nbt, registries);
            progress = nbt.getInt("Progress");
            gas = nbt.getInt("Gas");
        }

        @Override public Integer getScreenOpeningData(ServerPlayerEntity player) { return process().ordinal(); }

        @Override
        public ScreenHandler createMenu(int syncId, PlayerInventory playerInventory, PlayerEntity player) {
            return new MachineScreenHandler(syncId, playerInventory, process(), this, properties);
        }
    }

    public static class MachineScreenHandler extends ContainerMenu {
        public static final int FUEL_X = 56, FUEL_Y = 53, INPUT_X = 56, INPUT_Y = 17, GAS_X = 26, GAS_Y = 35, UPGRADE_X = 152, UPGRADE_Y = 18,
                OUTPUT_X = 116, OUTPUT_Y = 35;
        public final Process process;
        private final PropertyDelegate properties;

        public MachineScreenHandler(int syncId, PlayerInventory playerInventory, Integer process) {
            this(syncId, playerInventory, Process.values()[process], new SimpleInventory(5), new ArrayPropertyDelegate(5));
        }

        public MachineScreenHandler(int syncId, PlayerInventory playerInventory, Process process, Inventory inventory, PropertyDelegate properties) {
            super(SCREEN_HANDLER, syncId, inventory);
            this.process = process;
            this.properties = properties;
            slot(FUEL_X, FUEL_Y, FuelMachineEntity::isFuel);
            slot(INPUT_X, INPUT_Y, stack -> !process.result(stack.getItem()).isEmpty());
            addSlot(new Slot(inventory, MachineEntity.GAS, GAS_X, GAS_Y) {
                @Override public boolean canInsert(ItemStack stack) { return isEnabled() && stack.isOf(MachineEntity.gasItem(process)); }
                @Override public boolean isEnabled() { return process.gas != null; }
            });
            slot(UPGRADE_X, UPGRADE_Y, stack -> stack.isOf(SPEED_UPGRADE));
            slot(OUTPUT_X, OUTPUT_Y, stack -> false);
            player(playerInventory, 8, 84);
            addProperties(properties);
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
        protected boolean store(ItemStack stack) {
            for (int i = 0; i < MachineEntity.OUTPUT; i++) if (slots.get(i).canInsert(stack) && insertItem(stack, i, i + 1, false)) return true;
            return false;
        }
    }
}
