package com.mimod.decor;

import com.mimod.block.EntityBlock;
import com.mimod.block.FacingBlock;
import com.mimod.block.ShapedBlock;
import com.mimod.block.SyncedEntity;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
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
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemActionResult;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

import java.util.List;

import static com.mimod.DragonRealmMod.id;

/**
 * Decoraciones útiles (idea de Supplementaries): frasco de cristal que guarda y muestra un montón de un objeto,
 * vasija de barro que se rompe y suelta algo al azar (aparece en las criptas) y banderines de colores.
 */
public final class Supplies {
    // ------------------------------------------------------------------------------------------- frasco
    public static class JarBlock extends EntityBlock {
        public JarBlock(Settings settings) {
            super(settings, createCuboidShape(4, 0, 4, 12, 11, 12), JarEntity::new);
        }

        /** Con un objeto en la mano: lo mete (solo del mismo tipo que el que ya hay). */
        @Override
        protected ItemActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
            if (!(world.getBlockEntity(pos) instanceof JarEntity jar) || stack.getItem() instanceof BlockItem b && b.getBlock() instanceof JarBlock)
                return ItemActionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            if (world.isClient) return ItemActionResult.SUCCESS;
            return jar.insert(stack) > 0 ? ItemActionResult.CONSUME : ItemActionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        /** Con la mano vacía: saca uno (agachado, todo). */
        @Override
        protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
            if (world.isClient || !(world.getBlockEntity(pos) instanceof JarEntity jar)) return ActionResult.SUCCESS;
            ItemStack out = jar.take(player.isSneaking() ? 64 : 1);
            if (!out.isEmpty()) player.getInventory().offerOrDrop(out);
            return ActionResult.CONSUME;
        }

        @Override
        protected void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
            if (!state.isOf(newState.getBlock()) && world.getBlockEntity(pos) instanceof JarEntity jar && !jar.stack.isEmpty())
                ItemScatterer.spawn(world, pos.getX(), pos.getY(), pos.getZ(), jar.stack);
            super.onStateReplaced(state, world, pos, newState, moved);
        }
    }

    public static class JarEntity extends SyncedEntity {
        public ItemStack stack = ItemStack.EMPTY;

        public JarEntity(BlockPos pos, BlockState state) {
            super(JAR_ENTITY, pos, state);
        }

        /** Mete del montón dado (hasta llenar un montón). Devuelve cuántos. */
        public int insert(ItemStack from) {
            if (!stack.isEmpty() && !ItemStack.areItemsAndComponentsEqual(stack, from)) return 0;
            int n = stack.isEmpty() ? from.getCount() : Math.min(from.getCount(), stack.getMaxCount() - stack.getCount());
            if (n <= 0) return 0;
            if (stack.isEmpty()) stack = from.copyWithCount(n);
            else stack.increment(n);
            from.decrement(n);
            changed();
            if (world != null) world.playSound(null, pos, SoundEvents.BLOCK_GLASS_HIT, SoundCategory.BLOCKS, 0.6F, 1.6F);
            return n;
        }

        public ItemStack take(int n) {
            if (stack.isEmpty()) return ItemStack.EMPTY;
            ItemStack out = stack.split(n);
            changed();
            return out;
        }

        @Override
        protected void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
            super.writeNbt(nbt, registries);
            if (!stack.isEmpty()) nbt.put("Item", stack.encode(registries));
        }

        @Override
        protected void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
            super.readNbt(nbt, registries);
            stack = nbt.contains("Item") ? ItemStack.fromNbt(registries, nbt.get("Item")).orElse(ItemStack.EMPTY) : ItemStack.EMPTY;
        }
    }

    // ------------------------------------------------------------------------------------------- vasija y banderines
    public static class BuntingBlock extends FacingBlock {
        private static final VoxelShape NS = Block.createCuboidShape(0, 8, 7, 16, 16, 9), EW = Block.createCuboidShape(7, 8, 0, 9, 16, 16);

        public BuntingBlock(Settings settings) {
            super(settings);
        }

        @Override
        public BlockState getPlacementState(ItemPlacementContext ctx) {
            return getDefaultState().with(FACING, ctx.getHorizontalPlayerFacing());
        }

        @Override
        protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
            return state.get(FACING).getAxis() == Direction.Axis.Z ? EW : NS;
        }
    }

    private static <T extends Block> T block(String name, T block) {
        Registry.register(Registries.BLOCK, id(name), block);
        Registry.register(Registries.ITEM, id(name), new BlockItem(block, new Item.Settings()));
        return block;
    }

    public static final JarBlock JAR = block("jar", new JarBlock(AbstractBlock.Settings.copy(Blocks.GLASS).strength(0.5F).nonOpaque()));
    public static final ShapedBlock URN = block("urn", new ShapedBlock(AbstractBlock.Settings.copy(Blocks.DECORATED_POT).strength(0.6F).nonOpaque(), Block.createCuboidShape(3, 0, 3, 13, 14, 13)));
    public static final BuntingBlock BUNTING = block("bunting", new BuntingBlock(AbstractBlock.Settings.copy(Blocks.WHITE_WOOL).noCollision().breakInstantly().nonOpaque()));
    public static final BlockEntityType<JarEntity> JAR_ENTITY = Registry.register(Registries.BLOCK_ENTITY_TYPE, id("jar"),
            BlockEntityType.Builder.create(JarEntity::new, JAR).build());

    private Supplies() {}

    public static List<Item> items() {
        return List.of(JAR.asItem(), URN.asItem(), BUNTING.asItem());
    }

    public static void init() {}
}
