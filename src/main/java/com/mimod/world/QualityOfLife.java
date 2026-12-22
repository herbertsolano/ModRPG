package com.mimod.world;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.CropBlock;
import net.minecraft.block.LeavesBlock;
import net.minecraft.block.NetherWartBlock;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;

/**
 * Pequeñas comodidades: cosechar con clic derecho (idea de Right Click Harvest), hojas que caen enseguida al talar
 * (Fast Leaf Decay) y orbes de experiencia que se recogen de golpe (Clumps).
 */
public final class QualityOfLife {
    private record Decay(ServerWorld world, BlockPos pos, long at) {}

    private static final List<Decay> DECAY = new ArrayList<>();

    private QualityOfLife() {}

    public static void init() {
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (hand != Hand.MAIN_HAND || player.isSpectator() || player.getMainHandStack().isOf(Items.BONE_MEAL)) return ActionResult.PASS;
            BlockState state = world.getBlockState(hit.getBlockPos());
            if (!mature(state)) return ActionResult.PASS;
            if (world instanceof ServerWorld sw) harvest(sw, hit.getBlockPos(), player);
            return ActionResult.SUCCESS;
        });
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, be) -> {
            if (world instanceof ServerWorld sw && state.isIn(BlockTags.LOGS)) leavesAround(sw, pos);
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (!DECAY.isEmpty()) tickDecay();
            if (server.getTicks() % 5 == 0) for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) gatherOrbs(p);
        });
    }

    public static boolean mature(BlockState state) {
        if (state.getBlock() instanceof CropBlock crop) return crop.isMature(state);
        return state.getBlock() instanceof NetherWartBlock && state.get(NetherWartBlock.AGE) >= 3;
    }

    /** Cosecha y deja la planta recién sembrada (se gasta una semilla de lo que suelta). */
    public static void harvest(ServerWorld world, BlockPos pos, PlayerEntity player) {
        BlockState state = world.getBlockState(pos);
        if (!mature(state)) return;
        List<ItemStack> drops = Block.getDroppedStacks(state, world, pos, null, player, player.getMainHandStack());
        Item seed = state.getBlock().asItem();
        for (ItemStack s : drops)
            if (s.isOf(seed)) {
                s.decrement(1);
                break;
            }
        drops.forEach(s -> Block.dropStack(world, pos, s));
        Seasons.autumnCrop(world, pos, state);
        BlockState replanted = state.getBlock() instanceof CropBlock crop ? crop.withAge(0) : state.with(NetherWartBlock.AGE, 0);
        world.setBlockState(pos, replanted, Block.NOTIFY_LISTENERS);
        world.playSound(null, pos, SoundEvents.BLOCK_CROP_BREAK, SoundCategory.BLOCKS, 1F, 1F);
    }

    /** Las hojas sueltas de alrededor caerán en unos segundos (las vanilla ya habrán puesto su distancia a 7). */
    public static void leavesAround(ServerWorld world, BlockPos center) {
        long now = world.getTime();
        for (BlockPos p : BlockPos.iterate(center.add(-6, -4, -6), center.add(6, 8, 6)))
            if (world.getBlockState(p).getBlock() instanceof LeavesBlock)
                DECAY.add(new Decay(world, p.toImmutable(), now + 10 + world.random.nextInt(50)));
    }

    /** Hace caer ya las hojas apuntadas que se han quedado sin tronco. Devuelve cuántas cayeron. */
    public static int tickDecay() {
        int fell = 0;
        var it = DECAY.iterator();
        while (it.hasNext()) {
            Decay d = it.next();
            if (d.world.getTime() < d.at) continue;
            it.remove();
            BlockState s = d.world.getBlockState(d.pos);
            if (s.getBlock() instanceof LeavesBlock && !s.get(LeavesBlock.PERSISTENT) && s.get(LeavesBlock.DISTANCE) >= LeavesBlock.MAX_DISTANCE) {
                Block.dropStacks(s, d.world, d.pos);
                d.world.removeBlock(d.pos, false);
                fell++;
            }
        }
        return fell;
    }

    /** Los orbes cercanos se recogen todos a la vez (con Reparación incluida, como al tocarlos). */
    public static int gatherOrbs(ServerPlayerEntity player) {
        if (player.isSpectator() || !player.isAlive()) return 0;
        int n = 0;
        for (ExperienceOrbEntity orb : player.getServerWorld().getEntitiesByClass(ExperienceOrbEntity.class, player.getBoundingBox().expand(2.5), e -> e.isAlive())) {
            player.experiencePickUpDelay = 0;
            orb.onPlayerCollision(player);
            n++;
        }
        return n;
    }
}
