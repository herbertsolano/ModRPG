package com.mimod.dusk;

import com.mimod.world.RandomDungeons;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.LootableContainerBlockEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/**
 * Laberinto del minotauro: se crea al usar la llave del laberinto, en la dimensión de mazmorras de {@link RandomDungeons}
 * (reutiliza su vuelta {@code RETURN}, la salida {@code EXIT} y el premio al morir el jefe con {@code BOSS_TAG}).
 * Rejilla de {@link #SIZE}×{@link #SIZE} celdas abierta con un recorrido en profundidad al azar; el rey minotauro espera
 * en la celda más lejana de la entrada, y hay minotauros y cofres por los pasillos.
 */
public final class DuskLabyrinth {
    private DuskLabyrinth() {}

    public static final int SIZE = 9, CELL = 4, HEIGHT = 5, BASE_Y = 60, MINOTAURS = 6, CHESTS = 3;

    /** Resultado de construirlo: entrada, sala del jefe, el jefe y celdas abiertas (para los tests). */
    public record Built(BlockPos start, BlockPos bossCell, MobEntity boss, int openCells) {}

    private static BlockPos cell(BlockPos origin, int cx, int cz) {
        return origin.add(1 + cx * CELL, 1, 1 + cz * CELL);
    }

    public static Built build(ServerWorld world, BlockPos origin, Random random) {
        int span = SIZE * CELL + 1;
        BlockState wall = Blocks.MOSSY_STONE_BRICKS.getDefaultState(), wall2 = Blocks.CRACKED_STONE_BRICKS.getDefaultState();
        for (BlockPos p : BlockPos.iterate(origin, origin.add(span - 1, HEIGHT, span - 1))) {
            int y = p.getY() - origin.getY();
            BlockState state = y == 0 ? Blocks.STONE_BRICKS.getDefaultState() : y == HEIGHT ? Blocks.DEEPSLATE_TILES.getDefaultState()
                    : random.nextInt(7) == 0 ? wall2 : wall;
            world.setBlockState(p, state, Block.NOTIFY_LISTENERS);
        }
        // recorrido en profundidad: abre celdas y el muro entre dos celdas vecinas
        boolean[][] seen = new boolean[SIZE][SIZE];
        int[][] dist = new int[SIZE][SIZE];
        ArrayDeque<int[]> stack = new ArrayDeque<>();
        stack.push(new int[]{0, 0});
        seen[0][0] = true;
        carve(world, cell(origin, 0, 0), CELL - 1, CELL - 1);
        int[] far = {0, 0};
        int open = 1;
        while (!stack.isEmpty()) {
            int[] c = stack.peek();
            List<int[]> next = new ArrayList<>();
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int nx = c[0] + d[0], nz = c[1] + d[1];
                if (nx >= 0 && nz >= 0 && nx < SIZE && nz < SIZE && !seen[nx][nz]) next.add(new int[]{nx, nz, d[0], d[1]});
            }
            if (next.isEmpty()) {
                stack.pop();
                continue;
            }
            int[] n = next.get(random.nextInt(next.size()));
            seen[n[0]][n[1]] = true;
            dist[n[0]][n[1]] = dist[c[0]][c[1]] + 1;
            if (dist[n[0]][n[1]] > dist[far[0]][far[1]]) far = new int[]{n[0], n[1]};
            BlockPos from = cell(origin, c[0], c[1]);
            carve(world, cell(origin, n[0], n[1]), CELL - 1, CELL - 1);
            // muro entre las dos celdas
            BlockPos gap = from.add(n[2] > 0 ? CELL - 1 : n[2] < 0 ? -1 : 0, 0, n[3] > 0 ? CELL - 1 : n[3] < 0 ? -1 : 0);
            carve(world, gap, n[2] != 0 ? 1 : CELL - 1, n[3] != 0 ? 1 : CELL - 1);
            open++;
            stack.push(new int[]{n[0], n[1]});
        }
        // luces en el techo y sala del jefe (3x3 celdas alrededor de la más lejana)
        for (int cx = 0; cx < SIZE; cx++) for (int cz = 0; cz < SIZE; cz++) {
            if ((cx + cz) % 2 == 0) world.setBlockState(cell(origin, cx, cz).add(1, HEIGHT - 1, 1), Blocks.GLOWSTONE.getDefaultState(), Block.NOTIFY_LISTENERS);
        }
        int bx = Math.max(1, Math.min(SIZE - 2, far[0])), bz = Math.max(1, Math.min(SIZE - 2, far[1]));
        carve(world, cell(origin, bx - 1, bz - 1), CELL * 3 - 1, CELL * 3 - 1);
        BlockPos bossCell = cell(origin, bx, bz).add(1, 0, 1);
        MobEntity boss = spawn(world, DuskBosses.MINOTAUR_KING, bossCell);
        if (boss != null) boss.addCommandTag(RandomDungeons.BOSS_TAG);
        for (int i = 0; i < MINOTAURS; i++) {
            int cx = 1 + random.nextInt(SIZE - 1), cz = 1 + random.nextInt(SIZE - 1);
            if (Math.abs(cx - bx) > 1 || Math.abs(cz - bz) > 1) spawn(world, DuskBosses.MINOTAUR, cell(origin, cx, cz).add(1, 0, 1));
        }
        for (int i = 0; i < CHESTS; i++) {
            BlockPos chest = cell(origin, random.nextInt(SIZE), random.nextInt(SIZE));
            world.setBlockState(chest, Blocks.CHEST.getDefaultState(), Block.NOTIFY_LISTENERS);
            if (world.getBlockEntity(chest) instanceof LootableContainerBlockEntity c)
                c.setLootTable(RegistryKey.of(RegistryKeys.LOOT_TABLE, Identifier.of("mimod", "chests/dungeon_run_treasure")), random.nextLong());
        }
        return new Built(cell(origin, 0, 0).add(1, 0, 1), bossCell, boss, open);
    }

    private static void carve(ServerWorld world, BlockPos corner, int dx, int dz) {
        for (BlockPos p : BlockPos.iterate(corner, corner.add(dx - 1, HEIGHT - 2, dz - 1)))
            world.setBlockState(p, Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
    }

    private static MobEntity spawn(ServerWorld world, EntityType<? extends MobEntity> type, BlockPos pos) {
        MobEntity mob = type.create(world);
        if (mob == null) return null;
        mob.refreshPositionAndAngles(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, world.random.nextFloat() * 360, 0);
        mob.initialize(world, world.getLocalDifficulty(pos), SpawnReason.STRUCTURE, null);
        mob.setPersistent();
        world.spawnEntity(mob);
        return mob;
    }

    /** Crea un laberinto en un sitio al azar de la dimensión de mazmorras y lleva allí al jugador. */
    public static Built enter(ServerPlayerEntity player) {
        ServerWorld world = RandomDungeons.dungeonWorld(player.getServer());
        if (world == null || player.getWorld() == world) return null;
        player.setAttached(RandomDungeons.RETURN, new RandomDungeons.ReturnPoint(player.getWorld().getRegistryKey().getValue(), player.getBlockPos()));
        Random random = Random.create(player.getRandom().nextLong());
        BlockPos origin = new BlockPos(-(1 + random.nextInt(20000)) * 256, BASE_Y, (1 + random.nextInt(20000)) * 256);
        Built built = build(world, origin, random);
        player.teleport(world, built.start().getX() + 0.5, built.start().getY(), built.start().getZ() + 0.5, player.getYaw(), player.getPitch());
        player.sendMessage(Text.translatable("dusk.mimod.labyrinth_enter").formatted(Formatting.GOLD), false);
        return built;
    }
}
