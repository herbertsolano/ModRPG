package com.mimod.world;

import com.mimod.DragonRealmMod;
import com.mimod.entity.ModEntities;
import java.util.List;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CandleBlock;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.LanternBlock;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.loot.LootTable;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.StringIdentifiable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.GenerationStep;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.util.FeatureContext;

/**
 * Subterráneo: guaridas con jefe (cripta, templo enterrado, ciudad perdida) que usan el altar de campeón,
 * y pequeñas ruinas que aparecen dentro de las cuevas normales.
 */
public final class Underground {
    private Underground() {}

    /** Jefe fijo del altar en las estructuras subterráneas; NONE = elige por bioma (torres). */
    public enum Lair implements StringIdentifiable, BiomeTowers.BossSpec {
        NONE(null, List.of(), 0, 0, 1, Items.AIR, Items.AIR),
        CRYPT(EntityType.WITHER_SKELETON, List.of(EntityType.ZOMBIE, EntityType.SKELETON, ModEntities.SHAFT_WRAITH),
                240, 12, 1.5, Items.STONE_SWORD, Items.AIR),
        TEMPLE(EntityType.EVOKER, List.of(EntityType.HUSK, EntityType.VINDICATOR, ModEntities.MINI_SKELETON),
                220, 10, 1.4, Items.AIR, Items.GOLDEN_HELMET),
        CITY(ModEntities.SCULK_BRUTE, List.of(ModEntities.LOST_MINER, ModEntities.DEEP_CRAWLER, ModEntities.MINE_WEAVER),
                320, 14, 1.2, Items.AIR, Items.AIR);

        private final EntityType<? extends MobEntity> boss;
        private final List<EntityType<? extends MobEntity>> minions;
        private final double health, damage, scale;
        private final Item weapon, helmet;

        Lair(EntityType<? extends MobEntity> boss, List<EntityType<? extends MobEntity>> minions, double health, double damage, double scale,
             Item weapon, Item helmet) {
            this.boss = boss;
            this.minions = minions;
            this.health = health;
            this.damage = damage;
            this.scale = scale;
            this.weapon = weapon;
            this.helmet = helmet;
        }

        public String key() { return name().toLowerCase(); }
        @Override public String asString() { return key(); }
        @Override public EntityType<? extends MobEntity> boss() { return boss; }
        @Override public List<EntityType<? extends MobEntity>> minions() { return minions; }
        @Override public double health() { return health; }
        @Override public double damage() { return damage; }
        @Override public double scale() { return scale; }
        @Override public Item weapon() { return weapon; }
        @Override public Item helmet() { return helmet; }
        @Override public Text title() { return Text.translatable("champion.mimod." + key()); }

        /** Estructura que guarda este jefe (y nombre de su cofre de botín). */
        public String structure() {
            return switch (this) {
                case CRYPT -> "crypt";
                case TEMPLE -> "buried_temple";
                default -> "lost_city";
            };
        }

        @Override
        public RegistryKey<LootTable> loot() {
            return RegistryKey.of(RegistryKeys.LOOT_TABLE, Identifier.of(DragonRealmMod.MOD_ID, "chests/" + structure()));
        }
    }

    public static final RegistryKey<LootTable> CAVE_LOOT =
            RegistryKey.of(RegistryKeys.LOOT_TABLE, Identifier.of(DragonRealmMod.MOD_ID, "chests/cave_ruin"));

    /** Ruinas de cueva: columna rota, restos, muro caído, campamento abandonado o velas; solo sobre suelo de cueva. */
    public static class CaveRuinFeature extends Feature<DefaultFeatureConfig> {
        public CaveRuinFeature() {
            super(DefaultFeatureConfig.CODEC);
        }

        @Override
        public boolean generate(FeatureContext<DefaultFeatureConfig> context) {
            StructureWorldAccess world = context.getWorld();
            BlockPos floor = findFloor(world, context.getOrigin());
            if (floor == null) return false;
            return decorate(world, floor, context.getRandom());
        }

        /** Primer hueco de cueva (aire con suelo sólido debajo) en la columna, de arriba abajo. */
        static BlockPos findFloor(StructureWorldAccess world, BlockPos origin) {
            BlockPos.Mutable pos = origin.mutableCopy();
            for (int i = 0; i < 24; i++, pos.move(Direction.DOWN)) {
                if (world.isOutOfHeightLimit(pos)) return null;
                if (world.getBlockState(pos).isAir() && world.getBlockState(pos.up()).isAir()
                        && world.getBlockState(pos.down()).isSideSolidFullSquare(world, pos.down(), Direction.UP)
                        && !world.isSkyVisible(pos)) {
                    return pos.toImmutable();
                }
            }
            return null;
        }

        public static boolean decorate(StructureWorldAccess world, BlockPos floor, Random random) {
            switch (random.nextInt(5)) {
                case 0 -> { // columna rota
                    int h = 2 + random.nextInt(3);
                    for (int y = 0; y < h; y++) place(world, floor.up(y), random.nextBoolean() ? Blocks.CRACKED_STONE_BRICKS.getDefaultState()
                            : Blocks.MOSSY_STONE_BRICKS.getDefaultState());
                    place(world, floor.up(h), Blocks.STONE_BRICK_SLAB.getDefaultState());
                    place(world, floor.east(), Blocks.COBWEB.getDefaultState());
                }
                case 1 -> { // restos de un aventurero
                    place(world, floor, Blocks.BONE_BLOCK.getDefaultState());
                    place(world, floor.up(), Blocks.SKELETON_SKULL.getDefaultState());
                    place(world, floor.north(), Blocks.COBWEB.getDefaultState());
                    if (random.nextInt(3) == 0) chest(world, floor.south(), random);
                }
                case 2 -> { // muro caído
                    Direction dir = Direction.Type.HORIZONTAL.random(random);
                    for (int i = 0; i < 5; i++) {
                        BlockPos p = floor.offset(dir, i);
                        if (!solidBelow(world, p)) break;
                        int h = 1 + random.nextInt(3);
                        for (int y = 0; y < h; y++) place(world, p.up(y), random.nextInt(3) == 0 ? Blocks.MOSSY_COBBLESTONE.getDefaultState()
                                : Blocks.COBBLESTONE.getDefaultState());
                    }
                }
                case 3 -> { // campamento abandonado
                    place(world, floor, Blocks.LANTERN.getDefaultState().with(LanternBlock.HANGING, false));
                    place(world, floor.west(), Blocks.BARREL.getDefaultState());
                    chest(world, floor.east(), random);
                }
                default -> { // altar de velas
                    place(world, floor, Blocks.CHISELED_STONE_BRICKS.getDefaultState());
                    place(world, floor.up(), Blocks.CANDLE.getDefaultState().with(CandleBlock.CANDLES, 1 + random.nextInt(4)).with(CandleBlock.LIT, true));
                    place(world, floor.south(), Blocks.CRACKED_STONE_BRICKS.getDefaultState());
                }
            }
            return true;
        }

        private static boolean solidBelow(StructureWorldAccess world, BlockPos pos) {
            return world.getBlockState(pos).isAir() && world.getBlockState(pos.down()).isSideSolidFullSquare(world, pos.down(), Direction.UP);
        }

        private static void place(StructureWorldAccess world, BlockPos pos, BlockState state) {
            if (world.getBlockState(pos).isAir() && state.canPlaceAt(world, pos)) world.setBlockState(pos, state, 2);
        }

        private static void chest(StructureWorldAccess world, BlockPos pos, Random random) {
            if (!solidBelow(world, pos)) return;
            world.setBlockState(pos, Blocks.CHEST.getDefaultState().with(ChestBlock.FACING, Direction.Type.HORIZONTAL.random(random)), 2);
            if (world.getBlockEntity(pos) instanceof ChestBlockEntity box) box.setLootTable(CAVE_LOOT, random.nextLong());
        }
    }

    public static final Feature<DefaultFeatureConfig> CAVE_RUIN = Registry.register(Registries.FEATURE,
            Identifier.of(DragonRealmMod.MOD_ID, "cave_ruin"), new CaveRuinFeature());

    public static void init() {
        BiomeModifications.addFeature(BiomeSelectors.foundInOverworld(), GenerationStep.Feature.UNDERGROUND_DECORATION,
                RegistryKey.of(RegistryKeys.PLACED_FEATURE, Identifier.of(DragonRealmMod.MOD_ID, "cave_ruin")));
    }
}
