package com.mimod.world;

import com.mimod.config.ServerConfig;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LightBlock;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Luz en la mano (idea de Dynamic Lights): con una antorcha, farol o cualquier cosa que brille en la mano, se pone un
 * bloque de luz invisible a la altura de los ojos que sigue al jugador. Se hace en el servidor, así funciona para todos.
 */
public final class HandLights {
    private record Placed(ServerWorld world, BlockPos pos) {}

    private static final Map<UUID, Placed> PLACED = new HashMap<>();

    private HandLights() {}

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTicks() % 2 != 0) return;
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) update(player);
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> clear(handler.player));
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            var all = new ArrayList<>(PLACED.values());
            PLACED.clear();
            all.forEach(HandLights::remove);
        });
    }

    /** Cuánta luz da lo que lleva el jugador en las manos (0..15). */
    public static int level(ServerPlayerEntity player) {
        if (player.isSpectator() || ServerConfig.get(ServerConfig.Option.HAND_LIGHT) == 0) return 0;
        return Math.max(level(player.getMainHandStack()), level(player.getOffHandStack()));
    }

    public static int level(ItemStack stack) {
        if (stack.isOf(Items.LAVA_BUCKET)) return 15;
        if (stack.isOf(Items.GLOWSTONE_DUST) || stack.isOf(Items.BLAZE_ROD)) return 10;
        if (stack.getItem() instanceof BlockItem block) return block.getBlock().getDefaultState().getLuminance();
        return 0;
    }

    /** Mueve la luz con el jugador; la quita si ya no lleva nada que brille. */
    public static void update(ServerPlayerEntity player) {
        int level = level(player);
        Placed old = PLACED.get(player.getUuid());
        if (level <= 0) {
            clear(player);
            return;
        }
        ServerWorld world = player.getServerWorld();
        BlockPos target = null;
        for (BlockPos p : new BlockPos[]{BlockPos.ofFloored(player.getEyePos()), player.getBlockPos()}) {
            BlockState s = world.getBlockState(p);
            if (s.isAir() || s.isOf(Blocks.LIGHT)) {
                target = p.toImmutable();
                break;
            }
        }
        if (old != null && old.world == world && old.pos.equals(target) && world.getBlockState(target).isOf(Blocks.LIGHT)
                && world.getBlockState(target).get(LightBlock.LEVEL_15) == level) return;
        if (old != null) {
            PLACED.remove(player.getUuid());
            remove(old);
        }
        if (target == null) {
            PLACED.remove(player.getUuid());
            return;
        }
        if (world.getBlockState(target).isAir()) {
            world.setBlockState(target, Blocks.LIGHT.getDefaultState().with(LightBlock.LEVEL_15, level), Block.NOTIFY_LISTENERS);
            PLACED.put(player.getUuid(), new Placed(world, target));
        } else if (world.getBlockState(target).isOf(Blocks.LIGHT)) PLACED.put(player.getUuid(), new Placed(world, target)); // la comparte con otro
    }

    public static BlockPos placed(ServerPlayerEntity player) {
        Placed p = PLACED.get(player.getUuid());
        return p == null ? null : p.pos;
    }

    public static void clear(ServerPlayerEntity player) {
        Placed old = PLACED.remove(player.getUuid());
        if (old != null) remove(old);
    }

    private static void remove(Placed p) {
        if (p.world.getBlockState(p.pos).isOf(Blocks.LIGHT) && !otherLight(p)) p.world.setBlockState(p.pos, Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
    }

    /** Otro jugador usa el mismo bloque de luz: no se quita. */
    private static boolean otherLight(Placed p) {
        int users = 0;
        for (Placed q : PLACED.values()) if (q.world == p.world && q.pos.equals(p.pos)) users++;
        return users > 0;
    }
}
