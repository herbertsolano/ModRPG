package com.mimod.storage;

import com.mimod.DragonRealmMod;
import com.mojang.serialization.MapCodec;
import net.minecraft.block.*;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.block.entity.LootableContainerBlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventories;
import net.minecraft.inventory.Inventory;
import net.minecraft.screen.slot.Slot;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.List;
import java.util.stream.Stream;

/** Cofres grandes: cobre 9×4, hierro 9×5, oro 9×6, diamante 12×6 y netherita 15×6. Tolvas, comparadores, ordenar y kits de mejora en el sitio. */
public final class BigChests {
    private BigChests() {}

    /** Madera del cofre: se elige pintándolo con tablones y se conserva al romperlo o mejorarlo. */
    public enum ChestWood implements net.minecraft.util.StringIdentifiable {
        OAK("minecraft"), SPRUCE("minecraft"), BIRCH("minecraft"), JUNGLE("minecraft"), ACACIA("minecraft"), DARK_OAK("minecraft"),
        MANGROVE("minecraft"), CHERRY("minecraft"), BAMBOO("minecraft"), CRIMSON("minecraft"), WARPED("minecraft"),
        MAPLE("mimod"), REDWOOD("mimod"), WILLOW("mimod"), BAOBAB("mimod"), JACARANDA("mimod"),
        DRAGONWOOD("mimod"), SCULKWOOD("mimod"), CORALWOOD("mimod");

        public final String id;
        public final Identifier planks;

        ChestWood(String namespace) {
            id = name().toLowerCase(java.util.Locale.ROOT);
            planks = Identifier.of(namespace, id + "_planks");
        }

        @Override
        public String asString() {
            return id;
        }

        public static ChestWood of(ItemStack stack) {
            for (ChestWood w : values()) if (Registries.ITEM.getId(stack.getItem()).equals(w.planks)) return w;
            return null;
        }
    }

    public static final net.minecraft.state.property.EnumProperty<ChestWood> WOOD = net.minecraft.state.property.EnumProperty.of("wood", ChestWood.class);

    /** Pinta el cofre con la madera de los tablones; devuelve true si cambió. */
    public static boolean repaint(World world, BlockPos pos, ItemStack planks) {
        BlockState state = world.getBlockState(pos);
        ChestWood wood = ChestWood.of(planks);
        if (wood == null || !(state.getBlock() instanceof BigChestBlock) || state.get(WOOD) == wood) return false;
        world.setBlockState(pos, state.with(WOOD, wood));
        world.playSound(null, pos, SoundEvents.BLOCK_WOOD_PLACE, SoundCategory.BLOCKS, 1F, 1F);
        return true;
    }

    /** Objeto del cofre: muestra su madera. */
    public static class BigChestItem extends BlockItem {
        public BigChestItem(Block block, Settings settings) {
            super(block, settings);
        }

        public static ChestWood wood(ItemStack stack) {
            var comp = stack.get(net.minecraft.component.DataComponentTypes.BLOCK_STATE);
            ChestWood w = comp == null ? null : comp.getValue(WOOD);
            return w == null ? ChestWood.OAK : w;
        }

        @Override
        public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, net.minecraft.item.tooltip.TooltipType type) {
            tooltip.add(Text.translatable("block.mimod.big_chest.wood", Text.translatable("wood.mimod." + wood(stack).id)).formatted(net.minecraft.util.Formatting.GRAY));
            tooltip.add(Text.translatable("block.mimod.big_chest.repaint").formatted(net.minecraft.util.Formatting.DARK_GRAY));
        }
    }

    public static class BigChestBlock extends BlockWithEntity {
        public final int cols, rows;

        public BigChestBlock(Settings settings, int cols, int rows) {
            super(settings);
            this.cols = cols;
            this.rows = rows;
            setDefaultState(getDefaultState().with(HorizontalFacingBlock.FACING, net.minecraft.util.math.Direction.NORTH).with(WOOD, ChestWood.OAK));
        }

        @Override
        protected MapCodec<? extends BlockWithEntity> getCodec() {
            return createCodec(s -> new BigChestBlock(s, cols, rows));
        }

        @Override
        protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
            builder.add(HorizontalFacingBlock.FACING, WOOD);
        }

        @Override
        public BlockState getPlacementState(ItemPlacementContext ctx) {
            return getDefaultState().with(HorizontalFacingBlock.FACING, ctx.getHorizontalPlayerFacing().getOpposite());
        }

        @Override
        protected BlockRenderType getRenderType(BlockState state) {
            return BlockRenderType.MODEL;
        }

        @Override
        protected net.minecraft.util.ItemActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos, PlayerEntity player,
                net.minecraft.util.Hand hand, BlockHitResult hit) {
            if (ChestWood.of(stack) == null || state.get(WOOD) == ChestWood.of(stack)) return net.minecraft.util.ItemActionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            if (!world.isClient && repaint(world, pos, stack) && !player.isCreative()) stack.decrement(1);
            return net.minecraft.util.ItemActionResult.success(world.isClient);
        }

        @Override
        protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
            if (!world.isClient && world.getBlockEntity(pos) instanceof BigChestEntity chest) {
                player.openHandledScreen(chest);
                world.playSound(null, pos, SoundEvents.BLOCK_BARREL_OPEN, SoundCategory.BLOCKS, 0.6F, 0.9F);
            }
            return ActionResult.success(world.isClient);
        }

        @Override
        protected void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
            ItemScatterer.onStateReplaced(state, newState, world, pos);
            super.onStateReplaced(state, world, pos, newState, moved);
        }

        @Override
        protected boolean hasComparatorOutput(BlockState state) {
            return true;
        }

        @Override
        protected int getComparatorOutput(BlockState state, World world, BlockPos pos) {
            return ScreenHandler.calculateComparatorOutput(world.getBlockEntity(pos));
        }

        @Override
        public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
            return new BigChestEntity(pos, state);
        }
    }

    public static class BigChestEntity extends LootableContainerBlockEntity implements net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory<Integer> {
        private final int cols, rows;
        private DefaultedList<ItemStack> stacks;

        public BigChestEntity(BlockPos pos, BlockState state) {
            super(ENTITY, pos, state);
            cols = state.getBlock() instanceof BigChestBlock b ? b.cols : 9;
            rows = state.getBlock() instanceof BigChestBlock b ? b.rows : 3;
            stacks = DefaultedList.ofSize(cols * rows, ItemStack.EMPTY);
        }

        @Override
        public int size() {
            return cols * rows;
        }

        @Override
        public Integer getScreenOpeningData(net.minecraft.server.network.ServerPlayerEntity player) {
            return cols * 100 + rows;
        }

        @Override
        protected DefaultedList<ItemStack> getHeldStacks() {
            return stacks;
        }

        @Override
        protected void setHeldStacks(DefaultedList<ItemStack> list) {
            stacks = list;
        }

        @Override
        protected Text getContainerName() {
            return getCachedState().getBlock().getName();
        }

        @Override
        protected ScreenHandler createScreenHandler(int id, PlayerInventory inv) {
            return new BigChestHandler(id, inv, this, cols, rows);
        }

        @Override
        protected void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
            super.readNbt(nbt, registries);
            stacks = DefaultedList.ofSize(size(), ItemStack.EMPTY);
            if (!readLootTable(nbt)) Inventories.readNbt(nbt, stacks, registries);
        }

        @Override
        protected void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
            super.writeNbt(nbt, registries);
            if (!writeLootTable(nbt)) Inventories.writeNbt(nbt, stacks, registries);
        }
    }

    /** Pantalla de cualquier tamaño: cols × rows huecos y el inventario del jugador centrado debajo. */
    public static class BigChestHandler extends ScreenHandler {
        public final int cols, rows;
        public final Inventory inventory;

        public BigChestHandler(int syncId, PlayerInventory inv, Integer data) {
            this(syncId, inv, new net.minecraft.inventory.SimpleInventory((data / 100) * (data % 100)), data / 100, data % 100);
        }

        public BigChestHandler(int syncId, PlayerInventory inv, Inventory inventory, int cols, int rows) {
            super(HANDLER, syncId);
            checkSize(inventory, cols * rows);
            this.cols = cols;
            this.rows = rows;
            this.inventory = inventory;
            inventory.onOpen(inv.player);
            for (int r = 0; r < rows; r++)
                for (int c = 0; c < cols; c++) addSlot(new Slot(inventory, c + r * cols, 8 + c * 18, 18 + r * 18));
            int px = 8 + (width(cols) - 176) / 2, py = 18 + rows * 18 + 13;
            for (int r = 0; r < 3; r++)
                for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c + r * 9 + 9, px + c * 18, py + r * 18));
            for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c, px + c * 18, py + 58));
        }

        public static int width(int cols) {
            return Math.max(176, cols * 18 + 16);
        }

        @Override
        public ItemStack quickMove(PlayerEntity player, int index) {
            Slot slot = slots.get(index);
            if (!slot.hasStack()) return ItemStack.EMPTY;
            ItemStack stack = slot.getStack(), copy = stack.copy();
            int size = cols * rows;
            if (index < size ? !insertItem(stack, size, slots.size(), true) : !insertItem(stack, 0, size, false)) return ItemStack.EMPTY;
            if (stack.isEmpty()) slot.setStack(ItemStack.EMPTY);
            else slot.markDirty();
            return copy;
        }

        @Override
        public boolean canUse(PlayerEntity player) {
            return inventory.canPlayerUse(player);
        }

        @Override
        public void onClosed(PlayerEntity player) {
            super.onClosed(player);
            inventory.onClose(player);
        }
    }

    /** Kit de mejora: cambia el cofre por el siguiente nivel en su sitio, con todo dentro. {@code from} null = cofre de madera. */
    public static class UpgradeKit extends Item {
        private final java.util.function.Supplier<Block> from;
        private final java.util.function.Supplier<BigChestBlock> to;

        public UpgradeKit(Settings settings, java.util.function.Supplier<Block> from, java.util.function.Supplier<BigChestBlock> to) {
            super(settings);
            this.from = from;
            this.to = to;
        }

        public boolean accepts(BlockState state) {
            Block f = from.get();
            if (f == Blocks.CHEST) return state.isOf(Blocks.CHEST) && state.get(ChestBlock.CHEST_TYPE) == net.minecraft.block.enums.ChestType.SINGLE;
            return state.isOf(f);
        }

        /** Mejora el cofre de {@code pos}; devuelve false si no es el cofre adecuado. */
        public boolean upgrade(World world, BlockPos pos, PlayerEntity player) {
            BlockState state = world.getBlockState(pos);
            if (!accepts(state) || !(world.getBlockEntity(pos) instanceof LootableContainerBlockEntity old)) return false;
            old.generateLoot(player);
            List<ItemStack> items = new java.util.ArrayList<>();
            for (int i = 0; i < old.size(); i++) items.add(old.removeStack(i));
            ChestWood wood = state.contains(WOOD) ? state.get(WOOD) : ChestWood.OAK;
            world.setBlockState(pos, to.get().getDefaultState().with(HorizontalFacingBlock.FACING, state.get(HorizontalFacingBlock.FACING)).with(WOOD, wood));
            if (world.getBlockEntity(pos) instanceof BigChestEntity chest)
                for (int i = 0; i < items.size() && i < chest.size(); i++) chest.setStack(i, items.get(i));
            world.playSound(null, pos, SoundEvents.BLOCK_SMITHING_TABLE_USE, SoundCategory.BLOCKS, 0.8F, 1.1F);
            return true;
        }

        @Override
        public ActionResult useOnBlock(net.minecraft.item.ItemUsageContext ctx) {
            if (!accepts(ctx.getWorld().getBlockState(ctx.getBlockPos()))) return ActionResult.PASS;
            if (!ctx.getWorld().isClient && upgrade(ctx.getWorld(), ctx.getBlockPos(), ctx.getPlayer()) && (ctx.getPlayer() == null || !ctx.getPlayer().isCreative()))
                ctx.getStack().decrement(1);
            return ActionResult.success(ctx.getWorld().isClient);
        }
    }

    private static BigChestBlock block(String name, int cols, int rows, float resistance, boolean fireproof) {
        BigChestBlock block = new BigChestBlock(AbstractBlock.Settings.copy(Blocks.BARREL).strength(3.5F, resistance), cols, rows);
        Registry.register(Registries.BLOCK, Identifier.of(DragonRealmMod.MOD_ID, name), block);
        Item.Settings settings = new Item.Settings();
        Registry.register(Registries.ITEM, Identifier.of(DragonRealmMod.MOD_ID, name), new BigChestItem(block, fireproof ? settings.fireproof() : settings));
        return block;
    }

    private static UpgradeKit kit(String name, java.util.function.Supplier<Block> from, java.util.function.Supplier<BigChestBlock> to) {
        return Registry.register(Registries.ITEM, Identifier.of(DragonRealmMod.MOD_ID, name), new UpgradeKit(new Item.Settings().maxCount(16), from, to));
    }

    public static final BigChestBlock COPPER = block("copper_chest", 9, 4, 6F, false);
    public static final BigChestBlock IRON = block("iron_chest", 9, 5, 6F, false);
    public static final BigChestBlock GOLD = block("gold_chest", 9, 6, 6F, false);
    public static final BigChestBlock DIAMOND = block("diamond_chest", 12, 6, 6F, false);
    public static final BigChestBlock NETHERITE = block("netherite_chest", 15, 6, 1200F, true);
    /** De menor a mayor. */
    public static final List<BigChestBlock> ALL = List.of(COPPER, IRON, GOLD, DIAMOND, NETHERITE);
    public static final BlockEntityType<BigChestEntity> ENTITY = Registry.register(Registries.BLOCK_ENTITY_TYPE,
            Identifier.of(DragonRealmMod.MOD_ID, "big_chest"), BlockEntityType.Builder.create(BigChestEntity::new, ALL.toArray(Block[]::new)).build());
    public static final ScreenHandlerType<BigChestHandler> HANDLER = Registry.register(Registries.SCREEN_HANDLER, Identifier.of(DragonRealmMod.MOD_ID, "big_chest"),
            new net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType<>(BigChestHandler::new, net.minecraft.network.codec.PacketCodecs.VAR_INT.cast()));
    public static final UpgradeKit COPPER_KIT = kit("chest_upgrade_copper", () -> Blocks.CHEST, () -> COPPER);
    public static final UpgradeKit IRON_KIT = kit("chest_upgrade_iron", () -> COPPER, () -> IRON);
    public static final UpgradeKit GOLD_KIT = kit("chest_upgrade_gold", () -> IRON, () -> GOLD);
    public static final UpgradeKit DIAMOND_KIT = kit("chest_upgrade_diamond", () -> GOLD, () -> DIAMOND);
    public static final UpgradeKit NETHERITE_KIT = kit("chest_upgrade_netherite", () -> DIAMOND, () -> NETHERITE);

    public static List<Item> items() {
        return Stream.concat(ALL.stream().map(Block::asItem), Stream.of(COPPER_KIT, IRON_KIT, GOLD_KIT, DIAMOND_KIT, NETHERITE_KIT)).toList();
    }

    public static void init() {}
}
