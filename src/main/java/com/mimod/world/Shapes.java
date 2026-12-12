package com.mimod.world;

import com.mimod.DragonRealmMod;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.GenerationStep;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.util.FeatureContext;

/**
 * Formas por campos de distancia (idea de BCLib, SDF): una forma es una función que da la distancia a su borde
 * (negativa dentro); se combinan con mínimos (unión). Con ellas: rocas en nuestras dimensiones y estalactitas en las cuevas.
 */
public final class Shapes {
    /** Distancia firmada al borde de la forma. */
    public interface Sdf {
        double distance(double x, double y, double z);

        default Sdf union(Sdf other) {
            return (x, y, z) -> Math.min(distance(x, y, z), other.distance(x, y, z));
        }

        default Sdf subtract(Sdf other) {
            return (x, y, z) -> Math.max(distance(x, y, z), -other.distance(x, y, z));
        }
    }

    public static Sdf sphere(double cx, double cy, double cz, double r) {
        return (x, y, z) -> Math.sqrt((x - cx) * (x - cx) + (y - cy) * (y - cy) + (z - cz) * (z - cz)) - r;
    }

    /** Cono vertical: base en {@code baseY} con radio {@code r}, punta a {@code length} bloques (hacia abajo si length < 0). */
    public static Sdf cone(double cx, double baseY, double cz, double r, double length) {
        return (x, y, z) -> {
            double t = (y - baseY) / length;
            if (t < 0 || t > 1) return 1;
            return Math.sqrt((x - cx) * (x - cx) + (z - cz) * (z - cz)) - r * (1 - t);
        };
    }

    /** Pone {@code block} dentro de la forma (en la caja centro ± radio), solo sobre aire o bloques reemplazables. */
    public static int fill(StructureWorldAccess world, BlockPos center, int radius, Sdf shape, BlockState block) {
        int placed = 0;
        for (BlockPos p : BlockPos.iterate(center.add(-radius, -radius, -radius), center.add(radius, radius, radius))) {
            if (shape.distance(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5) > 0) continue;
            BlockState here = world.getBlockState(p);
            if (!here.isAir() && !here.isReplaceable()) continue;
            world.setBlockState(p, block, 2);
            placed++;
        }
        return placed;
    }

    /** Roca: unión de 2 a 4 esferas del material del suelo (en hierba o tierra, piedra musgosa). */
    public static class BoulderFeature extends Feature<DefaultFeatureConfig> {
        public BoulderFeature() {
            super(DefaultFeatureConfig.CODEC);
        }

        @Override
        public boolean generate(FeatureContext<DefaultFeatureConfig> context) {
            return boulder(context.getWorld(), context.getOrigin(), context.getRandom()) > 0;
        }
    }

    public static int boulder(StructureWorldAccess world, BlockPos origin, Random random) {
        BlockState ground = world.getBlockState(origin.down());
        if (!ground.isOpaqueFullCube(world, origin.down()) || ground.hasBlockEntity()) return 0;
        BlockState block = ground.isIn(BlockTags.DIRT) || ground.isOf(Blocks.GRASS_BLOCK) ? Blocks.MOSSY_COBBLESTONE.getDefaultState() : ground;
        double x = origin.getX() + 0.5, y = origin.getY(), z = origin.getZ() + 0.5;
        Sdf shape = sphere(x, y, z, 2 + random.nextDouble() * 1.5);
        int parts = 1 + random.nextInt(3);
        for (int i = 0; i < parts; i++)
            shape = shape.union(sphere(x + random.nextDouble() * 4 - 2, y + random.nextDouble() * 2, z + random.nextDouble() * 4 - 2, 1.2 + random.nextDouble() * 1.6));
        return fill(world, origin, 6, shape, block);
    }

    /** Estalactita (y a veces estalagmita debajo): cono del mismo bloque que el techo de la cueva. */
    public static class StalactiteFeature extends Feature<DefaultFeatureConfig> {
        public StalactiteFeature() {
            super(DefaultFeatureConfig.CODEC);
        }

        @Override
        public boolean generate(FeatureContext<DefaultFeatureConfig> context) {
            return stalactite(context.getWorld(), context.getOrigin(), context.getRandom()) > 0;
        }
    }

    public static int stalactite(StructureWorldAccess world, BlockPos origin, Random random) {
        if (!world.getBlockState(origin).isAir()) return 0;
        BlockPos ceiling = null;
        for (int dy = 1; dy <= 12; dy++) {
            BlockPos p = origin.up(dy);
            if (world.getBlockState(p).isIn(BlockTags.BASE_STONE_OVERWORLD)) {
                ceiling = p;
                break;
            }
            if (!world.getBlockState(p).isAir()) return 0;
        }
        if (ceiling == null) return 0;
        BlockState block = world.getBlockState(ceiling);
        double cx = ceiling.getX() + 0.5, cz = ceiling.getZ() + 0.5;
        int length = 3 + random.nextInt(5);
        double radius = 1.2 + random.nextDouble();
        int placed = fill(world, ceiling.down(length / 2), length / 2 + 2, cone(cx, ceiling.getY() + 0.5, cz, radius, -length), block);
        BlockPos floor = origin;
        while (floor.getY() > world.getBottomY() && world.getBlockState(floor.down()).isAir()) floor = floor.down();
        if (random.nextBoolean() && world.getBlockState(floor.down()).isIn(BlockTags.BASE_STONE_OVERWORLD))
            placed += fill(world, floor.up(2), 4, cone(cx, floor.getY() - 0.5, cz, radius, Math.min(length, ceiling.getY() - floor.getY() - 2)), block);
        return placed;
    }

    public static final Feature<DefaultFeatureConfig> BOULDER = Registry.register(Registries.FEATURE,
            Identifier.of(DragonRealmMod.MOD_ID, "boulder"), new BoulderFeature());
    public static final Feature<DefaultFeatureConfig> STALACTITE = Registry.register(Registries.FEATURE,
            Identifier.of(DragonRealmMod.MOD_ID, "stalactite"), new StalactiteFeature());

    private Shapes() {}

    public static void init() {
        BiomeModifications.addFeature(c -> c.getBiomeKey().getValue().getNamespace().equals(DragonRealmMod.MOD_ID), GenerationStep.Feature.LOCAL_MODIFICATIONS,
                RegistryKey.of(RegistryKeys.PLACED_FEATURE, Identifier.of(DragonRealmMod.MOD_ID, "boulder")));
        BiomeModifications.addFeature(BiomeSelectors.foundInOverworld(), GenerationStep.Feature.UNDERGROUND_DECORATION,
                RegistryKey.of(RegistryKeys.PLACED_FEATURE, Identifier.of(DragonRealmMod.MOD_ID, "stalactite")));
    }
}
