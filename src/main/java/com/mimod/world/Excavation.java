package com.mimod.world;

import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.*;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static com.mimod.DragonRealmMod.id;

/** Encantamientos «Leñador» (tala el árbol entero) y «Minero de vetas» (saca la veta). Agachado no actúa. */
public final class Excavation {
    public static final RegistryKey<Enchantment> TIMBER = key("timber");
    public static final RegistryKey<Enchantment> VEIN_MINER = key("vein_miner");
    private static boolean busy;

    private Excavation() {}

    private static RegistryKey<Enchantment> key(String id) {
        return RegistryKey.of(RegistryKeys.ENCHANTMENT, id(id));
    }

    public static void init() {
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, be) -> {
            if (world instanceof ServerWorld sw) onBreak(sw, player, pos, state);
        });
    }

    public static int level(ServerWorld world, ItemStack tool, RegistryKey<Enchantment> key) {
        return world.getRegistryManager().get(RegistryKeys.ENCHANTMENT).getEntry(key)
            .map(e -> EnchantmentHelper.getLevel(e, tool)).orElse(0);
    }

    /** Devuelve cuántos bloques extra rompió. */
    public static int onBreak(ServerWorld world, PlayerEntity player, BlockPos pos, BlockState state) {
        if (busy || player.isSneaking()) return 0;
        ItemStack tool = player.getMainHandStack();
        int extra = 0;
        if (state.isIn(BlockTags.LOGS)) {
            int lvl = level(world, tool, TIMBER);
            if (lvl > 0) {
                List<BlockPos> logs = connected(world, pos, state.getBlock(), true, 16 << lvl);
                if (touchesLeaves(world, logs, pos)) extra = breakAll(world, player, tool, logs);
                if (extra > 0) for (BlockPos p : logs) QualityOfLife.leavesAround(world, p);
            }
        } else if (state.isIn(ConventionalBlockTags.ORES)) {
            int lvl = level(world, tool, VEIN_MINER);
            if (lvl > 0) extra = breakAll(world, player, tool, connected(world, pos, state.getBlock(), false, 8 << lvl));
        }
        return extra;
    }

    private static List<BlockPos> connected(ServerWorld world, BlockPos start, Block block, boolean anyLog, int max) {
        List<BlockPos> found = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>(List.of(start));
        ArrayDeque<BlockPos> queue = new ArrayDeque<>(List.of(start));
        while (!queue.isEmpty() && found.size() < max) {
            BlockPos cur = queue.poll();
            for (BlockPos n : BlockPos.iterate(cur.add(-1, -1, -1), cur.add(1, 1, 1))) {
                if (found.size() >= max) break;
                BlockPos p = n.toImmutable();
                if (!seen.add(p)) continue;
                BlockState s = world.getBlockState(p);
                if (anyLog ? s.isIn(BlockTags.LOGS) : s.isOf(block)) { found.add(p); queue.add(p); }
            }
        }
        return found;
    }

    private static boolean touchesLeaves(ServerWorld world, List<BlockPos> logs, BlockPos start) {
        List<BlockPos> all = new ArrayList<>(logs);
        all.add(start);
        for (BlockPos p : all)
            for (BlockPos n : BlockPos.iterate(p.add(-1, -1, -1), p.add(1, 1, 1)))
                if (world.getBlockState(n).isIn(BlockTags.LEAVES)) return true;
        return false;
    }

    private static int breakAll(ServerWorld world, PlayerEntity player, ItemStack tool, List<BlockPos> list) {
        busy = true;
        int n = 0;
        try {
            for (BlockPos p : list) {
                if (tool.isEmpty()) break;
                BlockState s = world.getBlockState(p);
                if (!player.isCreative()) {
                    Block.dropStacks(s, world, p, world.getBlockEntity(p), player, tool);
                    s.onStacksDropped(world, p, tool, true);
                }
                world.breakBlock(p, false, player);
                if (!player.isCreative()) tool.damage(1, player, EquipmentSlot.MAINHAND);
                n++;
            }
        } finally {
            busy = false;
        }
        return n;
    }
}
