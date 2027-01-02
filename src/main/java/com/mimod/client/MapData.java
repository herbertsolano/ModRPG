package com.mimod.client;

import com.mimod.DragonRealmMod;
import com.mimod.waystone.Waystones;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.MapColor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.color.world.BiomeColors;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.WorldSavePath;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.chunk.ChunkStatus;
import net.minecraft.world.chunk.WorldChunk;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * Terreno explorado para el mapa del mundo: el cliente toma el color de mapa de cada columna de los chunks
 * cercanos al jugador y lo guarda por mundo (carpeta + semilla) y dimensión en .minecraft/mimod_map/. Bajo tierra rellena aparte la capa
 * de cuevas (`dimensión#cave`), que es la que se ve mientras sigas bajo tierra.
 */
public final class MapData {
    private MapData() {}

    private static final int RADIUS = 8;
    private static final int PER_TICK = 4;
    private static final long REFRESH_TICKS = 600;

    /** Dimensión → chunk → 256 colores ABGR (0 = sin datos). */
    private static final Map<String, Long2ObjectOpenHashMap<int[]>> DIMENSIONS = new HashMap<>();
    private static final Map<String, Long2LongOpenHashMap> SAMPLED_AT = new HashMap<>();
    /** Cambia cada vez que llegan datos nuevos (el mapa abierto se redibuja). */
    public static int version;
    public static List<Waystones.Entry> waystones = List.of();
    private static String worldId;

    public static Long2ObjectOpenHashMap<int[]> chunks(String dimension) {
        return DIMENSIONS.computeIfAbsent(dimension, d -> new Long2ObjectOpenHashMap<>());
    }

    /** Color ABGR de una columna, 0 si no se ha explorado. */
    public static int color(Long2ObjectOpenHashMap<int[]> chunks, int x, int z) {
        int[] colors = chunks.get(ChunkPos.toLong(x >> 4, z >> 4));
        return colors == null ? 0 : colors[(z & 15) * 16 + (x & 15)];
    }

    /** Capa del mapa que se ve y se rellena: la dimensión, o su capa de cuevas si estás bajo tierra en una sin techo. */
    public static String layer(MinecraftClient client) {
        String dim = client.world.getRegistryKey().getValue().toString();
        return underground(client) ? dim + "#cave" : dim;
    }

    /** Bajo tierra: sin cielo encima y al menos 10 bloques por debajo de la superficie (en dimensiones sin techo). */
    public static boolean underground(MinecraftClient client) {
        ClientWorld world = client.world;
        if (world.getDimension().hasCeiling()) return false;
        BlockPos pos = client.player.getBlockPos();
        return !world.isSkyVisible(pos) && pos.getY() < world.getTopY(Heightmap.Type.WORLD_SURFACE, pos.getX(), pos.getZ()) - 10;
    }

    public static void tick(MinecraftClient client) {
        ClientWorld world = client.world;
        if (world == null || client.player == null || world.getTime() % 5 != 0) return;
        boolean cave = underground(client);
        String dim = layer(client);
        Long2LongOpenHashMap sampled = SAMPLED_AT.computeIfAbsent(dim, d -> new Long2LongOpenHashMap());
        ChunkPos center = client.player.getChunkPos();
        int done = 0;
        // De dentro hacia fuera: primero lo más cercano.
        for (int r = 0; r <= RADIUS && done < PER_TICK; r++) {
            for (int dx = -r; dx <= r && done < PER_TICK; dx++) {
                for (int dz = -r; dz <= r && done < PER_TICK; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    long key = ChunkPos.toLong(center.x + dx, center.z + dz);
                    if (world.getTime() - sampled.getOrDefault(key, Long.MIN_VALUE / 2) < REFRESH_TICKS) continue;
                    WorldChunk chunk = (WorldChunk) world.getChunkManager().getChunk(center.x + dx, center.z + dz, ChunkStatus.FULL, false);
                    if (chunk == null || chunk.isEmpty()) continue;
                    chunks(dim).put(key, sample(world, chunk, client.player.getBlockY(), cave));
                    sampled.put(key, world.getTime());
                    done++;
                }
            }
        }
        if (done > 0) version++;
    }

    /**
     * Color de cada columna: color de mapa del bloque (hierba, hojas y agua con el tinte de su bioma), relieve según la
     * altura de las vecinas del norte y el oeste, y el agua más oscura cuanto más honda (la poco honda deja ver el fondo).
     */
    private static int[] sample(ClientWorld world, WorldChunk chunk, int playerY, boolean cave) {
        int[] heights = new int[256], depths = new int[256], base = new int[256];
        boolean ceiling = world.getDimension().hasCeiling() || cave;
        int bottom = world.getBottomY();
        BlockPos.Mutable pos = new BlockPos.Mutable();
        int baseX = chunk.getPos().getStartX(), baseZ = chunk.getPos().getStartZ();
        for (int z = 0; z < 16; z++) {
            for (int x = 0; x < 16; x++) {
                int i = z * 16 + x;
                int y = ceiling ? caveFloor(chunk, pos.set(baseX + x, 0, baseZ + z), playerY, bottom)
                        : chunk.sampleHeightmap(Heightmap.Type.WORLD_SURFACE, x, z);
                BlockState state = Blocks.AIR.getDefaultState();
                MapColor color = MapColor.CLEAR;
                while (y > bottom) {
                    state = chunk.getBlockState(pos.set(baseX + x, y, baseZ + z));
                    color = state.getMapColor(world, pos);
                    if (color != MapColor.CLEAR) break;
                    y--;
                }
                heights[i] = y;
                if (color == MapColor.CLEAR) continue;
                if (state.getFluidState().isIn(FluidTags.WATER)) {
                    int water = MapShading.fromRgb(BiomeColors.getWaterColor(world, pos));
                    int depth = 0;
                    BlockState below = state;
                    while (y - depth > bottom && depth < 32 && below.getFluidState().isIn(FluidTags.WATER)) {
                        depth++;
                        below = chunk.getBlockState(pos.set(baseX + x, y - depth, baseZ + z));
                    }
                    depths[i] = depth;
                    int floor = below.getMapColor(world, pos).getRenderColor(MapColor.Brightness.NORMAL);
                    base[i] = depth <= 2 && below.getMapColor(world, pos) != MapColor.CLEAR ? MapShading.mix(water, floor, 0.35F) : water;
                } else if (state.isOf(Blocks.GRASS_BLOCK)) {
                    base[i] = MapShading.shade(MapShading.fromRgb(BiomeColors.getGrassColor(world, pos)), 0.9F);
                } else if (state.isIn(BlockTags.LEAVES) && !state.isOf(Blocks.CHERRY_LEAVES) && !state.isOf(Blocks.AZALEA_LEAVES)
                        && !state.isOf(Blocks.FLOWERING_AZALEA_LEAVES)) {
                    base[i] = MapShading.shade(MapShading.fromRgb(BiomeColors.getFoliageColor(world, pos)), 0.75F);
                } else {
                    base[i] = color.getRenderColor(MapColor.Brightness.NORMAL);
                }
            }
        }
        int[] out = new int[256];
        for (int i = 0; i < 256; i++) {
            if (base[i] == 0) continue;
            int x = i & 15, z = i >> 4;
            if (depths[i] > 0) {
                out[i] = MapShading.shade(base[i], MapShading.depth(depths[i]));
                continue;
            }
            int north = z > 0 ? heights[i - 16] : neighbor(world, ceiling, baseX + x, baseZ - 1, heights[i]);
            int west = x > 0 ? heights[i - 1] : neighbor(world, ceiling, baseX - 1, baseZ + z, heights[i]);
            out[i] = MapShading.shade(base[i], MapShading.relief(heights[i], north, west));
        }
        return out;
    }

    /** Altura de una columna del chunk vecino (si no está cargado o es una cueva, la misma que la propia). */
    private static int neighbor(ClientWorld world, boolean ceiling, int x, int z, int fallback) {
        if (ceiling) return fallback;
        int y = world.getTopY(Heightmap.Type.WORLD_SURFACE, x, z) - 1;
        return y <= world.getBottomY() ? fallback : y;
    }

    /** Dimensiones con techo: el primer suelo bajo el aire que hay a la altura del jugador. */
    private static int caveFloor(WorldChunk chunk, BlockPos.Mutable pos, int playerY, int bottom) {
        int y = Math.min(playerY + 16, chunk.getTopY() - 1);
        for (int i = 0; i < 64 && y > bottom && !chunk.getBlockState(pos.setY(y)).isAir(); i++) y--;
        while (y > bottom && chunk.getBlockState(pos.setY(y)).isAir()) y--;
        return y;
    }

    // ------------------------------------------------------------------------------------- guardado

    private static Path folder(MinecraftClient client) {
        return client.runDirectory.toPath().resolve(DragonRealmMod.MOD_ID + "_map").resolve(worldId);
    }

    private static String currentWorldId(MinecraftClient client) {
        // Un jugador: carpeta de la partida + semilla (dos mundos con el mismo nombre no comparten mapa).
        String id = client.getServer() != null ? "sp_" + client.getServer().getSavePath(WorldSavePath.ROOT)
                .toAbsolutePath().normalize().getFileName() + "_" + Long.toHexString(client.getServer().getOverworld().getSeed())
                : client.getCurrentServerEntry() != null ? "mp_" + client.getCurrentServerEntry().address : "unknown";
        return id.replaceAll("[^a-zA-Z0-9._-]", "_");
    }

    public static void load(MinecraftClient client) {
        DIMENSIONS.clear();
        SAMPLED_AT.clear();
        worldId = currentWorldId(client);
        Path dir = folder(client);
        MapPoints.load(dir);
        if (!Files.isDirectory(dir)) return;
        try (var files = Files.list(dir)) {
            for (Path file : files.filter(f -> f.toString().endsWith(".bin")).toList()) {
                String dim = file.getFileName().toString().replace(".bin", "").replaceFirst("__", ":");
                try (DataInputStream in = new DataInputStream(new GZIPInputStream(Files.newInputStream(file)))) {
                    int count = in.readInt();
                    var map = chunks(dim);
                    for (int c = 0; c < count; c++) {
                        long key = in.readLong();
                        int[] colors = new int[256];
                        for (int i = 0; i < 256; i++) colors[i] = in.readInt();
                        map.put(key, colors);
                    }
                }
            }
        } catch (IOException e) {
            DragonRealmMod.LOGGER.warn("No se pudo leer el mapa guardado", e);
        }
        version++;
    }

    public static void save(MinecraftClient client) {
        if (worldId == null) return;
        Path dir = folder(client);
        try {
            Files.createDirectories(dir);
            for (var entry : DIMENSIONS.entrySet()) {
                Path file = dir.resolve(entry.getKey().replace(":", "__") + ".bin");
                try (DataOutputStream out = new DataOutputStream(new GZIPOutputStream(Files.newOutputStream(file)))) {
                    out.writeInt(entry.getValue().size());
                    for (var chunk : entry.getValue().long2ObjectEntrySet()) {
                        out.writeLong(chunk.getLongKey());
                        for (int color : chunk.getValue()) out.writeInt(color);
                    }
                }
            }
        } catch (IOException e) {
            DragonRealmMod.LOGGER.warn("No se pudo guardar el mapa", e);
        }
        worldId = null;
    }
}
