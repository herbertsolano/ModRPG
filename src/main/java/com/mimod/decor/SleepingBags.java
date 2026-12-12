package com.mimod.decor;

import com.mimod.DragonRealmMod;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BedItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.DyeColor;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

import java.util.List;

/** Saco de dormir y hamaca (idea de Comforts): duermes y pasa la noche, pero no cambia tu punto de reaparición. */
public final class SleepingBags {
    public static class SleepingBagBlock extends BedBlock {
        final VoxelShape shape;

        public SleepingBagBlock(DyeColor color, VoxelShape shape, Settings settings) {
            super(color, settings);
            this.shape = shape;
        }

        @Override
        protected BlockRenderType getRenderType(BlockState state) {
            return BlockRenderType.MODEL;
        }

        @Override
        public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
            return null;
        }

        @Override
        protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
            return shape;
        }

        @Override
        protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
            if (!(player instanceof ServerPlayerEntity sp)) return super.onUse(state, world, pos, player, hit);
            ActionResult[] result = new ActionResult[1];
            if (keepSpawn(sp, () -> result[0] = super.onUse(state, world, pos, player, hit)) && sp.isSleeping())
                sp.sendMessage(Text.translatable("sleeping_bag.mimod.no_spawn").formatted(Formatting.GRAY), true);
            return result[0];
        }
    }

    /** Ejecuta {@code action} y deja el punto de reaparición como estaba; true si la acción lo había cambiado. */
    public static boolean keepSpawn(ServerPlayerEntity player, Runnable action) {
        RegistryKey<World> dimension = player.getSpawnPointDimension();
        BlockPos pos = player.getSpawnPointPosition();
        float angle = player.getSpawnAngle();
        boolean forced = player.isSpawnForced();
        action.run();
        boolean changed = !java.util.Objects.equals(pos, player.getSpawnPointPosition()) || dimension != player.getSpawnPointDimension();
        if (changed) player.setSpawnPoint(dimension, pos, angle, forced, false);
        return changed;
    }

    public static final SleepingBagBlock SLEEPING_BAG = register("sleeping_bag", DyeColor.GREEN, Block.createCuboidShape(0, 0, 0, 16, 3, 16));
    public static final SleepingBagBlock HAMMOCK = register("hammock", DyeColor.WHITE, Block.createCuboidShape(0, 5, 0, 16, 8, 16));

    static SleepingBagBlock register(String name, DyeColor color, VoxelShape shape) {
        Identifier id = Identifier.of(DragonRealmMod.MOD_ID, name);
        SleepingBagBlock block = Registry.register(Registries.BLOCK, id, new SleepingBagBlock(color, shape,
                AbstractBlock.Settings.copy(Blocks.WHITE_WOOL).strength(0.2F).nonOpaque()));
        Registry.register(Registries.ITEM, id, new BedItem(block, new Item.Settings().maxCount(1)));
        return block;
    }

    private SleepingBags() {}

    public static List<Item> items() {
        return List.of(SLEEPING_BAG.asItem(), HAMMOCK.asItem());
    }

    public static void init() {}
}
