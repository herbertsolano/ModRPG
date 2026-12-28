package com.mimod.world;

import com.mimod.block.EntityBlock;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.entity.Entity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.mob.Monster;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static com.mimod.DragonRealmMod.id;

/** Antorcha guardiana (idea de Torchmaster): mientras está cargada, no aparecen monstruos de forma natural a 32 bloques. */
public final class GuardianTorch {
    public static final int RADIUS = 32;
    private static final Map<RegistryKey<World>, Set<BlockPos>> ACTIVE = new HashMap<>();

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

    public static final EntityBlock TORCH = Registry.register(Registries.BLOCK, id("guardian_torch"),
            new EntityBlock(AbstractBlock.Settings.create().strength(1.5F).luminance(s -> 15).sounds(BlockSoundGroup.WOOD).nonOpaque()
                    .pistonBehavior(PistonBehavior.BLOCK), Block.createCuboidShape(6, 0, 6, 10, 16, 10), TorchEntity::new));
    public static final Item TORCH_ITEM = Registry.register(Registries.ITEM, id("guardian_torch"), new BlockItem(TORCH, new Item.Settings()));
    public static final BlockEntityType<TorchEntity> ENTITY = Registry.register(Registries.BLOCK_ENTITY_TYPE, id("guardian_torch"),
            BlockEntityType.Builder.create(TorchEntity::new, TORCH).build());

    private GuardianTorch() {}

    public static void init() {
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> ACTIVE.clear());
    }

    /** ¿Hay una antorcha guardiana cargada a menos de {@link #RADIUS} bloques? */
    public static boolean protects(WorldAccess world, BlockPos pos) {
        RegistryKey<World> key;
        if (world instanceof ServerWorldAccess server) key = server.toServerWorld().getRegistryKey();
        else if (world instanceof World w) key = w.getRegistryKey();
        else return false;
        Set<BlockPos> set = ACTIVE.get(key);
        if (set == null) return false;
        for (BlockPos p : set) if (p.getSquaredDistance(pos) <= RADIUS * RADIUS) return true;
        return false;
    }

    /** Las apariciones naturales de monstruos se cancelan cerca de una antorcha o de la casa de un jugador. */
    public static boolean blocks(Entity entity, WorldAccess world, SpawnReason reason) {
        return reason == SpawnReason.NATURAL && entity instanceof Monster
                && (protects(world, entity.getBlockPos()) || PlayerHome.protects(world, entity.getBlockPos()));
    }
}
