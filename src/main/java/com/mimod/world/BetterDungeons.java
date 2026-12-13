package com.mimod.world;

import com.mimod.DragonRealmMod;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CandleBlock;
import net.minecraft.block.LanternBlock;
import net.minecraft.block.entity.LootableContainerBlockEntity;
import net.minecraft.block.entity.MobSpawnerBlockEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.GenerationStep;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.util.FeatureContext;

import java.util.ArrayList;
import java.util.List;

/**
 * Mazmorras y minas vanilla más elaboradas (idea de YUNG's Better Dungeons/Mineshafts).
 * La mazmorra pequeña ({@code minecraft:monster_room}) pasa a ser una sala mayor con tres variantes (cripta, nido, osario),
 * y las minas vanilla ganan farolillos en los soportes, barriles de minero y restos.
 */
public final class BetterDungeons {
    public enum Variant { CRYPT, NEST, OSSUARY }

    private static final RegistryKey<net.minecraft.loot.LootTable> DUNGEON_LOOT = RegistryKey.of(RegistryKeys.LOOT_TABLE, Identifier.ofVanilla("chests/simple_dungeon"));
    private static final RegistryKey<net.minecraft.loot.LootTable> MINE_LOOT = RegistryKey.of(RegistryKeys.LOOT_TABLE, Identifier.ofVanilla("chests/abandoned_mineshaft"));
    static final int R = 4, H = 5;

    public static class CryptFeature extends Feature<DefaultFeatureConfig> {
        public CryptFeature() {
            super(DefaultFeatureConfig.CODEC);
        }

        @Override
        public boolean generate(FeatureContext<DefaultFeatureConfig> context) {
            StructureWorldAccess world = context.getWorld();
            BlockPos origin = context.getOrigin();
            if (!canPlace(world, origin)) return false;
            Variant[] all = Variant.values();
            build(world, origin, context.getRandom(), all[context.getRandom().nextInt(all.length)]);
            return true;
        }
    }

    public static class MineshaftExtras extends Feature<DefaultFeatureConfig> {
        public MineshaftExtras() {
            super(DefaultFeatureConfig.CODEC);
        }

        @Override
        public boolean generate(FeatureContext<DefaultFeatureConfig> context) {
            BlockPos o = context.getOrigin();
            BlockPos min = new BlockPos(o.getX() & ~15, -55, o.getZ() & ~15);
            return decorateMine(context.getWorld(), min, min.add(15, 105, 15), context.getRandom(), 0.3F) > 0;
        }
    }

    public static final Feature<DefaultFeatureConfig> CRYPT = Registry.register(Registries.FEATURE, Identifier.of(DragonRealmMod.MOD_ID, "crypt"), new CryptFeature());
    public static final Feature<DefaultFeatureConfig> MINESHAFT_EXTRAS = Registry.register(Registries.FEATURE,
            Identifier.of(DragonRealmMod.MOD_ID, "mineshaft_extras"), new MineshaftExtras());

    private BetterDungeons() {}

    public static void init() {
        BiomeModifications.addFeature(BiomeSelectors.foundInOverworld(), GenerationStep.Feature.UNDERGROUND_DECORATION,
                RegistryKey.of(RegistryKeys.PLACED_FEATURE, Identifier.of(DragonRealmMod.MOD_ID, "mineshaft_extras")));
    }

    /** Como la vanilla: suelo y techo macizos y de 1 a 5 aberturas a la altura de los pies (así queda en una cueva). */
    public static boolean canPlace(StructureWorldAccess world, BlockPos o) {
        int openings = 0;
        for (int x = -R; x <= R; x++) {
            for (int z = -R; z <= R; z++) {
                if (!world.getBlockState(o.add(x, -1, z)).isSolid() || !world.getBlockState(o.add(x, H, z)).isSolid()) return false;
                if ((Math.abs(x) == R || Math.abs(z) == R) && world.isAir(o.add(x, 0, z)) && world.isAir(o.add(x, 1, z))) openings++;
            }
        }
        return openings >= 1 && openings <= 5;
    }

    public static void build(StructureWorldAccess world, BlockPos o, Random random, Variant variant) {
        for (int x = -R; x <= R; x++) {
            for (int z = -R; z <= R; z++) {
                for (int y = -1; y <= H; y++) {
                    BlockPos p = o.add(x, y, z);
                    if (world.getBlockEntity(p) != null) continue;
                    boolean wall = Math.abs(x) == R || Math.abs(z) == R || y == -1 || y == H;
                    if (!wall) set(world, p, Blocks.CAVE_AIR.getDefaultState());
                    else if (y == -1) set(world, p, floor(variant, random));
                    else if (world.getBlockState(p).isSolid()) set(world, p, wall(variant, random)); // las aberturas se respetan
                }
            }
        }
        switch (variant) {
            case CRYPT -> {
                for (int sx : new int[]{-2, 2}) for (int sz : new int[]{-2, 2}) {
                    for (int y = 0; y < H; y++) set(world, o.add(sx, y, sz), Blocks.CHISELED_STONE_BRICKS.getDefaultState());
                    BlockPos c = o.add(sx + Integer.signum(sx), 0, sz);
                    set(world, c, Blocks.CANDLE.getDefaultState().with(CandleBlock.CANDLES, 1 + random.nextInt(4)).with(CandleBlock.LIT, true));
                }
                scatter(world, o, random, Blocks.SKELETON_SKULL.getDefaultState(), 3);
                scatter(world, o, random, Blocks.COBWEB.getDefaultState(), 3);
                scatter(world, o, random, com.mimod.decor.Supplies.URN.getDefaultState(), 2);
            }
            case NEST -> {
                for (int i = 0; i < 18; i++) {
                    BlockPos p = o.add(random.nextInt(2 * R - 1) - R + 1, random.nextInt(H), random.nextInt(2 * R - 1) - R + 1);
                    if (world.isAir(p)) set(world, p, Blocks.COBWEB.getDefaultState());
                }
                scatter(world, o, random, Blocks.BONE_BLOCK.getDefaultState(), 3);
            }
            case OSSUARY -> {
                for (int x = -R + 1; x <= R - 1; x += 2) set(world, o.add(x, H - 1, 0), Blocks.SOUL_LANTERN.getDefaultState().with(LanternBlock.HANGING, true));
                scatter(world, o, random, Blocks.SKELETON_SKULL.getDefaultState(), 5);
                scatter(world, o, random, Blocks.BONE_BLOCK.getDefaultState(), 4);
                scatter(world, o, random, com.mimod.decor.Supplies.URN.getDefaultState(), 3);
            }
        }
        set(world, o, Blocks.SPAWNER.getDefaultState());
        if (world.getBlockEntity(o) instanceof MobSpawnerBlockEntity spawner) {
            EntityType<?> mob = switch (variant) {
                case CRYPT -> random.nextBoolean() ? EntityType.SKELETON : EntityType.ZOMBIE;
                case NEST -> random.nextBoolean() ? EntityType.CAVE_SPIDER : EntityType.SPIDER;
                case OSSUARY -> random.nextBoolean() ? EntityType.SKELETON : EntityType.STRAY;
            };
            spawner.setEntityType(mob, random);
        }
        int chests = variant == Variant.CRYPT ? 3 : 2;
        for (Direction d : Direction.Type.HORIZONTAL) {
            if (chests == 0) break;
            BlockPos p = null;
            for (int t = 0; t < 4 && p == null; t++) {
                BlockPos q = o.offset(d, R - 1).offset(d.rotateYClockwise(), random.nextInt(5) - 2);
                BlockState at = world.getBlockState(q);
                if (world.isAir(q) || at.isOf(Blocks.COBWEB) || at.isOf(Blocks.SKELETON_SKULL) || at.isOf(com.mimod.decor.Supplies.URN)) p = q;
            }
            if (p == null) continue;
            set(world, p, Blocks.CHEST.getDefaultState().with(net.minecraft.block.ChestBlock.FACING, d.getOpposite()));
            net.minecraft.inventory.LootableInventory.setLootTable(world, random, p, DUNGEON_LOOT);
            chests--;
        }
    }

    private static BlockState floor(Variant v, Random r) {
        return switch (v) {
            case CRYPT -> (r.nextInt(4) == 0 ? Blocks.CRACKED_STONE_BRICKS : Blocks.POLISHED_ANDESITE).getDefaultState();
            case NEST -> (r.nextBoolean() ? Blocks.MOSSY_COBBLESTONE : Blocks.COARSE_DIRT).getDefaultState();
            case OSSUARY -> (r.nextInt(3) == 0 ? Blocks.BONE_BLOCK : Blocks.POLISHED_TUFF).getDefaultState();
        };
    }

    private static BlockState wall(Variant v, Random r) {
        return switch (v) {
            case CRYPT -> (r.nextInt(3) == 0 ? Blocks.MOSSY_STONE_BRICKS : r.nextInt(4) == 0 ? Blocks.CRACKED_STONE_BRICKS : Blocks.STONE_BRICKS).getDefaultState();
            case NEST -> (r.nextBoolean() ? Blocks.MOSSY_COBBLESTONE : Blocks.COBBLESTONE).getDefaultState();
            case OSSUARY -> (r.nextInt(4) == 0 ? Blocks.BONE_BLOCK : Blocks.TUFF_BRICKS).getDefaultState();
        };
    }

    /** Pone n bloques sueltos en el suelo, junto a las paredes. */
    private static void scatter(StructureWorldAccess world, BlockPos o, Random random, BlockState state, int n) {
        for (int i = 0; i < n * 3 && n > 0; i++) {
            int a = random.nextInt(2 * R - 1) - R + 1, side = random.nextBoolean() ? R - 1 : -(R - 1);
            BlockPos p = random.nextBoolean() ? o.add(a, 0, side) : o.add(side, 0, a);
            if (world.isAir(p)) {
                set(world, p, state);
                n--;
            }
        }
    }

    /** Decora las minas vanilla dentro de la caja: farolillos bajo las vigas, un barril de minero y restos. Devuelve cuántas cosas puso. */
    public static int decorateMine(StructureWorldAccess world, BlockPos min, BlockPos max, Random random, float lanternChance) {
        List<BlockPos> rails = new ArrayList<>();
        int placed = 0;
        for (BlockPos p : BlockPos.iterate(min, max)) {
            BlockState s = world.getBlockState(p);
            if (s.isOf(Blocks.RAIL)) rails.add(p.toImmutable());
            else if (s.isIn(BlockTags.PLANKS) && beamCenter(world, p) && world.isAir(p.down()) && random.nextFloat() < lanternChance) {
                set(world, p.down(), Blocks.LANTERN.getDefaultState().with(LanternBlock.HANGING, true));
                placed++;
            }
        }
        if (rails.isEmpty()) return placed;
        if (random.nextInt(5) == 0) {
            BlockPos rail = rails.get(random.nextInt(rails.size()));
            for (Direction d : Direction.Type.HORIZONTAL) {
                BlockPos p = rail.offset(d);
                if (world.isAir(p) && world.getBlockState(p.down()).isSolid()) {
                    set(world, p, Blocks.BARREL.getDefaultState());
                    net.minecraft.inventory.LootableInventory.setLootTable(world, random, p, MINE_LOOT);
                    placed++;
                    break;
                }
            }
        }
        if (random.nextInt(8) == 0) {
            BlockPos rail = rails.get(random.nextInt(rails.size()));
            for (Direction d : Direction.Type.HORIZONTAL) {
                BlockPos p = rail.offset(d);
                if (world.isAir(p) && world.getBlockState(p.down()).isSolid()) {
                    set(world, p, Blocks.SKELETON_SKULL.getDefaultState());
                    if (world.isAir(p.offset(d.rotateYClockwise()))) set(world, p.offset(d.rotateYClockwise()), Blocks.TORCH.getDefaultState());
                    placed++;
                    break;
                }
            }
        }
        return placed;
    }

    /** Centro de una viga de soporte: tablas a ambos lados y, debajo de las de los extremos, postes de valla. */
    static boolean beamCenter(StructureWorldAccess world, BlockPos p) {
        for (Direction d : new Direction[]{Direction.EAST, Direction.SOUTH}) {
            BlockPos a = p.offset(d), b = p.offset(d.getOpposite());
            if (world.getBlockState(a).isIn(BlockTags.PLANKS) && world.getBlockState(b).isIn(BlockTags.PLANKS)
                    && world.getBlockState(a.down()).isIn(BlockTags.FENCES) && world.getBlockState(b.down()).isIn(BlockTags.FENCES))
                return true;
        }
        return false;
    }

    private static void set(StructureWorldAccess world, BlockPos p, BlockState s) {
        world.setBlockState(p, s, Block.NOTIFY_LISTENERS);
    }
}
