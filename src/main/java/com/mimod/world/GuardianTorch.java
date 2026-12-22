package com.mimod.world;

import com.mimod.DragonRealmMod;
import com.mojang.serialization.MapCodec;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Antorcha guardiana (idea de Torchmaster): mientras está cargada, no aparecen monstruos de forma natural a 32 bloques. */
public final class GuardianTorch {
    public static final int RADIUS = 32;
    private static final Map<RegistryKey<World>, Set<BlockPos>> ACTIVE = new HashMap<>();

    public static class TorchBlock extends BlockWithEntity {
        private static final VoxelShape SHAPE = Block.createCuboidShape(6, 0, 6, 10, 16, 10);

        public TorchBlock(Settings settings) {
            super(settings);
        }

        @Override
        protected MapCodec<? extends BlockWithEntity> getCodec() {
            return createCodec(TorchBlock::new);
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
            return new TorchEntity(pos, state);
        }
    }

    /** Solo sirve para apuntar la antorcha cuando su chunk se carga y quitarla cuando se descarga o se rompe. */
    public static class TorchEntity extends BlockEntity {
        public TorchEntity(BlockPos pos, BlockState state) {
            super(ENTITY, pos, state);
        }

        @Override
        public void setWorld(World world) {
            super.setWorld(world);
            if (!world.isClient) ACTIVE.computeIfAbsent(world.getRegistryKey(), k -> new HashSet<>()).add(pos.toImmutable());
        }

        @Override
        public void markRemoved() {
            super.markRemoved();
            if (world != null && !world.isClient) {
                Set<BlockPos> set = ACTIVE.get(world.getRegistryKey());
                if (set != null) set.remove(pos);
            }
        }
    }

    public static final TorchBlock TORCH = Registry.register(Registries.BLOCK, Identifier.of(DragonRealmMod.MOD_ID, "guardian_torch"),
            new TorchBlock(AbstractBlock.Settings.create().strength(1.5F).luminance(s -> 15).sounds(BlockSoundGroup.WOOD).nonOpaque()
                    .pistonBehavior(PistonBehavior.BLOCK)));
    public static final Item TORCH_ITEM = Registry.register(Registries.ITEM, Identifier.of(DragonRealmMod.MOD_ID, "guardian_torch"), new BlockItem(TORCH, new Item.Settings()));
    public static final BlockEntityType<TorchEntity> ENTITY = Registry.register(Registries.BLOCK_ENTITY_TYPE, Identifier.of(DragonRealmMod.MOD_ID, "guardian_torch"),
            BlockEntityType.Builder.create(TorchEntity::new, TORCH).build());

    private GuardianTorch() {}

    public static void init() {
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(server -> ACTIVE.clear());
    }

    /** ¿Hay una antorcha guardiana cargada a menos de {@link #RADIUS} bloques? */
    public static boolean protects(WorldAccess world, BlockPos pos) {
        RegistryKey<World> key;
        if (world instanceof net.minecraft.world.ServerWorldAccess server) key = server.toServerWorld().getRegistryKey();
        else if (world instanceof World w) key = w.getRegistryKey();
        else return false;
        Set<BlockPos> set = ACTIVE.get(key);
        if (set == null) return false;
        for (BlockPos p : set) if (p.getSquaredDistance(pos) <= RADIUS * RADIUS) return true;
        return false;
    }

    /** Las apariciones naturales de monstruos se cancelan cerca de una antorcha o de la casa de un jugador. */
    public static boolean blocks(Entity entity, WorldAccess world, net.minecraft.entity.SpawnReason reason) {
        return reason == net.minecraft.entity.SpawnReason.NATURAL && entity instanceof Monster
                && (protects(world, entity.getBlockPos()) || PlayerHome.protects(world, entity.getBlockPos()));
    }
}
