package com.mimod.world;

import com.mimod.DragonRealmMod;
import com.mojang.serialization.MapCodec;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.Blocks;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.component.EnchantmentEffectComponentTypes;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventories;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryWrapper;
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
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.GameRules;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Tumba (idea de Corpse/Gravestone): al morir, tus cosas quedan en una lápida; solo tú la abres y lo recuperas todo. */
public final class Graves {
    public static class GraveBlock extends BlockWithEntity {
        private static final VoxelShape SHAPE = Block.createCuboidShape(2, 0, 2, 14, 14, 14);

        public GraveBlock(Settings settings) {
            super(settings);
            setDefaultState(getDefaultState().with(HorizontalFacingBlock.FACING, net.minecraft.util.math.Direction.NORTH));
        }

        @Override
        protected MapCodec<? extends BlockWithEntity> getCodec() {
            return createCodec(GraveBlock::new);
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
        protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
            return SHAPE;
        }

        @Override
        public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
            return new GraveEntity(pos, state);
        }

        @Override
        protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
            if (world.isClient || !(world.getBlockEntity(pos) instanceof GraveEntity grave)) return ActionResult.SUCCESS;
            if (!grave.canOpen(player)) {
                player.sendMessage(Text.translatable("grave.mimod.not_yours", grave.ownerName), true);
                return ActionResult.CONSUME;
            }
            restore(player, grave);
            world.removeBlock(pos, false);
            world.playSound(null, pos, SoundEvents.BLOCK_ROOTED_DIRT_BREAK, SoundCategory.BLOCKS, 1F, 0.8F);
            return ActionResult.CONSUME;
        }

        @Override
        protected void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
            if (!state.isOf(newState.getBlock()) && world.getBlockEntity(pos) instanceof GraveEntity grave) {
                grave.items.forEach(s -> ItemScatterer.spawn(world, pos.getX(), pos.getY(), pos.getZ(), s));
                grave.items.clear();
            }
            super.onStateReplaced(state, world, pos, newState, moved);
        }
    }

    public static class GraveEntity extends BlockEntity {
        public final List<ItemStack> items = new ArrayList<>();
        public UUID owner;
        public String ownerName = "";

        public GraveEntity(BlockPos pos, BlockState state) {
            super(ENTITY, pos, state);
        }

        public boolean canOpen(PlayerEntity player) {
            return owner == null || owner.equals(player.getUuid()) || player.isCreative();
        }

        @Override
        protected void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
            super.writeNbt(nbt, registries);
            DefaultedList<ItemStack> list = DefaultedList.ofSize(items.size(), ItemStack.EMPTY);
            for (int i = 0; i < items.size(); i++) list.set(i, items.get(i));
            nbt.putInt("Size", items.size());
            Inventories.writeNbt(nbt, list, registries);
            if (owner != null) nbt.putUuid("Owner", owner);
            nbt.putString("OwnerName", ownerName);
        }

        @Override
        protected void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
            super.readNbt(nbt, registries);
            DefaultedList<ItemStack> list = DefaultedList.ofSize(nbt.getInt("Size"), ItemStack.EMPTY);
            Inventories.readNbt(nbt, list, registries);
            items.clear();
            list.stream().filter(s -> !s.isEmpty()).forEach(items::add);
            owner = nbt.containsUuid("Owner") ? nbt.getUuid("Owner") : null;
            ownerName = nbt.getString("OwnerName");
        }
    }

    public static final GraveBlock GRAVE = Registry.register(Registries.BLOCK, Identifier.of(DragonRealmMod.MOD_ID, "grave"),
            new GraveBlock(AbstractBlock.Settings.copy(Blocks.STONE_BRICKS).strength(50F, 3600000F).nonOpaque().dropsNothing()));
    public static final Item GRAVE_ITEM = Registry.register(Registries.ITEM, Identifier.of(DragonRealmMod.MOD_ID, "grave"), new BlockItem(GRAVE, new Item.Settings()));
    public static final BlockEntityType<GraveEntity> ENTITY = Registry.register(Registries.BLOCK_ENTITY_TYPE, Identifier.of(DragonRealmMod.MOD_ID, "grave"),
            BlockEntityType.Builder.create(GraveEntity::new, GRAVE).build());

    private Graves() {}

    public static void init() {}

    /** Al morir (antes de soltar el inventario): mete todo en una tumba. false = no hubo tumba y se suelta como siempre. */
    public static boolean bury(PlayerEntity player) {
        World world = player.getWorld();
        if (world.isClient || player.isSpectator() || world.getGameRules().getBoolean(GameRules.KEEP_INVENTORY)) return false;
        BlockPos pos = spot(world, player.getBlockPos());
        if (pos == null) return false;
        List<ItemStack> items = new ArrayList<>();
        var inv = player.getInventory();
        for (int i = 0; i < inv.size(); i++) {
            ItemStack s = inv.getStack(i);
            if (s.isEmpty()) continue;
            if (!EnchantmentHelper.hasAnyEnchantmentsWith(s, EnchantmentEffectComponentTypes.PREVENT_EQUIPMENT_DROP)) items.add(s);
            inv.setStack(i, ItemStack.EMPTY);
        }
        if (items.isEmpty()) return true;
        world.setBlockState(pos, GRAVE.getDefaultState().with(HorizontalFacingBlock.FACING, player.getHorizontalFacing()));
        if (world.getBlockEntity(pos) instanceof GraveEntity grave) {
            grave.items.addAll(items);
            grave.owner = player.getUuid();
            grave.ownerName = player.getName().getString();
            grave.markDirty();
        }
        player.sendMessage(Text.translatable("grave.mimod.buried", pos.getX(), pos.getY(), pos.getZ()));
        return true;
    }

    /** Sitio libre cerca del lugar de la muerte (dentro del mundo, aunque caigas al vacío). */
    public static BlockPos spot(World world, BlockPos at) {
        int y = Math.max(world.getBottomY() + 1, Math.min(at.getY(), world.getTopY() - 2));
        BlockPos start = new BlockPos(at.getX(), y, at.getZ());
        for (int dy = 0; dy < 12; dy++) {
            BlockPos p = start.up(dy);
            if (p.getY() >= world.getTopY()) break;
            if (world.getBlockState(p).isReplaceable() && world.getBlockEntity(p) == null) return p;
        }
        return null;
    }

    /** Devuelve las cosas: la armadura a su sitio si está libre, lo demás al inventario o al suelo. */
    public static void restore(PlayerEntity player, GraveEntity grave) {
        for (ItemStack s : grave.items) {
            EquipmentSlot slot = player.getPreferredEquipmentSlot(s);
            if (slot.isArmorSlot() && player.getEquippedStack(slot).isEmpty()) player.equipStack(slot, s);
            else player.getInventory().offerOrDrop(s);
        }
        grave.items.clear();
        grave.markDirty();
    }
}
