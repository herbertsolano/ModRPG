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
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.screen.GenericContainerScreenHandler;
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

/** Cofres grandes: cobre (4 filas), hierro (5) y oro (6). Funcionan con tolvas, comparadores y el botón de ordenar. */
public final class BigChests {
    private BigChests() {}

    public static class BigChestBlock extends BlockWithEntity {
        public final int rows;

        public BigChestBlock(Settings settings, int rows) {
            super(settings);
            this.rows = rows;
            setDefaultState(getDefaultState().with(HorizontalFacingBlock.FACING, net.minecraft.util.math.Direction.NORTH));
        }

        @Override
        protected MapCodec<? extends BlockWithEntity> getCodec() {
            return createCodec(s -> new BigChestBlock(s, rows));
        }

        @Override
        protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
            builder.add(HorizontalFacingBlock.FACING);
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

    public static class BigChestEntity extends LootableContainerBlockEntity {
        private final int rows;
        private DefaultedList<ItemStack> stacks;

        public BigChestEntity(BlockPos pos, BlockState state) {
            super(ENTITY, pos, state);
            rows = state.getBlock() instanceof BigChestBlock b ? b.rows : 3;
            stacks = DefaultedList.ofSize(rows * 9, ItemStack.EMPTY);
        }

        @Override
        public int size() {
            return rows * 9;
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
            ScreenHandlerType<GenericContainerScreenHandler> type = switch (rows) {
                case 4 -> ScreenHandlerType.GENERIC_9X4;
                case 5 -> ScreenHandlerType.GENERIC_9X5;
                default -> ScreenHandlerType.GENERIC_9X6;
            };
            return new GenericContainerScreenHandler(type, id, inv, this, rows);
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

    private static BigChestBlock block(String name, int rows, float strength) {
        BigChestBlock block = new BigChestBlock(AbstractBlock.Settings.copy(Blocks.BARREL).strength(strength), rows);
        Registry.register(Registries.BLOCK, Identifier.of(DragonRealmMod.MOD_ID, name), block);
        Registry.register(Registries.ITEM, Identifier.of(DragonRealmMod.MOD_ID, name), new BlockItem(block, new Item.Settings()));
        return block;
    }

    public static final BigChestBlock COPPER = block("copper_chest", 4, 3F);
    public static final BigChestBlock IRON = block("iron_chest", 5, 4F);
    public static final BigChestBlock GOLD = block("gold_chest", 6, 4F);
    public static final BlockEntityType<BigChestEntity> ENTITY = Registry.register(Registries.BLOCK_ENTITY_TYPE,
            Identifier.of(DragonRealmMod.MOD_ID, "big_chest"), BlockEntityType.Builder.create(BigChestEntity::new, COPPER, IRON, GOLD).build());

    public static List<Item> items() {
        return List.of(COPPER.asItem(), IRON.asItem(), GOLD.asItem());
    }

    public static void init() {}
}
