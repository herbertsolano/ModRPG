package com.mimod.entity;

import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.block.Blocks;
import net.minecraft.entity.AreaEffectCloudEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.SpawnLocationTypes;
import net.minecraft.entity.SpawnRestriction;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.tag.BiomeTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeKeys;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Variantes de creeper: al explotar dejan un efecto propio además de la explosión normal. */
public final class CreeperVariants {
    public enum Kind { FROST, MAGMA, TOXIC, STORM, ENDER }

    private static final Map<EntityType<?>, Kind> KIND_OF = new HashMap<>();

    public static final EntityType<VariantCreeper> FROST_CREEPER = creeper("frost_creeper", Kind.FROST, false, 0xBFE6F5, 0x3A6EA5);
    public static final EntityType<VariantCreeper> MAGMA_CREEPER = creeper("magma_creeper", Kind.MAGMA, true, 0x4A1A0A, 0xFF8A1A);
    public static final EntityType<VariantCreeper> TOXIC_CREEPER = creeper("toxic_creeper", Kind.TOXIC, false, 0x4A6A1A, 0xA6E02A);
    public static final EntityType<VariantCreeper> STORM_CREEPER = creeper("storm_creeper", Kind.STORM, false, 0x5A6470, 0xF2E35A);
    public static final EntityType<VariantCreeper> ENDER_CREEPER = creeper("ender_creeper", Kind.ENDER, false, 0x1A1024, 0xC77DFF);
    public static final List<EntityType<VariantCreeper>> ALL = List.of(FROST_CREEPER, MAGMA_CREEPER, TOXIC_CREEPER, STORM_CREEPER, ENDER_CREEPER);

    private CreeperVariants() {}

    private static EntityType<VariantCreeper> creeper(String name, Kind kind, boolean fireImmune, int egg1, int egg2) {
        var builder = EntityType.Builder.<VariantCreeper>create(VariantCreeper::new, SpawnGroup.MONSTER).dimensions(0.6F, 1.7F).maxTrackingRange(8);
        if (fireImmune) builder.makeFireImmune();
        EntityType<VariantCreeper> type = ModEntities.register(name, builder, egg1, egg2);
        KIND_OF.put(type, kind);
        return type;
    }

    public static void init() {
        for (var type : ALL) {
            FabricDefaultAttributeRegistry.register(type, CreeperEntity.createCreeperAttributes());
            SpawnRestriction.register(type, SpawnLocationTypes.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, HostileEntity::canSpawnInDark);
        }
        BiomeModifications.addSpawn(BiomeSelectors.tag(BiomeTags.IS_OVERWORLD).and(c -> c.getBiome().getTemperature() < 0.15F),
                SpawnGroup.MONSTER, FROST_CREEPER, 40, 1, 2);
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(BiomeKeys.DESERT).or(BiomeSelectors.tag(BiomeTags.IS_BADLANDS))
                .or(BiomeSelectors.foundInTheNether()), SpawnGroup.MONSTER, MAGMA_CREEPER, 30, 1, 2);
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(BiomeKeys.SWAMP, BiomeKeys.MANGROVE_SWAMP).or(BiomeSelectors.tag(BiomeTags.IS_JUNGLE)),
                SpawnGroup.MONSTER, TOXIC_CREEPER, 40, 1, 2);
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(BiomeKeys.PLAINS, BiomeKeys.MEADOW, BiomeKeys.WINDSWEPT_HILLS, BiomeKeys.STONY_PEAKS),
                SpawnGroup.MONSTER, STORM_CREEPER, 20, 1, 1);
        BiomeModifications.addSpawn(BiomeSelectors.foundInTheEnd(), SpawnGroup.MONSTER, ENDER_CREEPER, 15, 1, 2);
    }

    public static class VariantCreeper extends CreeperEntity {
        public VariantCreeper(EntityType<? extends CreeperEntity> type, World world) {
            super(type, world);
        }

        public Kind kind() {
            return KIND_OF.get(getType());
        }

        @Override
        public boolean canFreeze() {
            return kind() != Kind.FROST && super.canFreeze();
        }

        /** El de ender salta junto a su objetivo cuando está lejos. */
        @Override
        protected void mobTick() {
            super.mobTick();
            LivingEntity target = getTarget();
            if (kind() == Kind.ENDER && target != null && age % 60 == 0) {
                double d = squaredDistanceTo(target);
                if (d > 6 * 6 && d < 24 * 24) teleport(target.getX() + random.nextInt(5) - 2, target.getY(), target.getZ() + random.nextInt(5) - 2, true);
            }
        }

        /** explode() marca {@code dead} y descarta con vida: así se distingue de morir a golpes. */
        @Override
        public void remove(RemovalReason reason) {
            if (reason == RemovalReason.DISCARDED && dead && getHealth() > 0 && getWorld() instanceof ServerWorld world) {
                aftermath(world, getBlockPos(), kind());
            }
            super.remove(reason);
        }
    }

    /** Efecto propio de cada variante, después de la explosión. */
    public static void aftermath(ServerWorld world, BlockPos pos, Kind kind) {
        List<PlayerEntity> players = world.getEntitiesByClass(PlayerEntity.class, new Box(pos).expand(6), p -> !p.isSpectator());
        switch (kind) {
            case FROST -> {
                for (PlayerEntity p : players) {
                    p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 120, 2));
                    p.setFrozenTicks(Math.max(p.getFrozenTicks(), 300));
                }
                for (BlockPos p : BlockPos.iterate(pos.add(-3, -2, -3), pos.add(3, 2, 3))) {
                    if (world.getFluidState(p).isStill() && world.getBlockState(p).isOf(Blocks.WATER)) world.setBlockState(p, Blocks.ICE.getDefaultState());
                    else if (world.isAir(p) && world.getBlockState(p.down()).isSolidBlock(world, p.down()) && world.random.nextInt(2) == 0)
                        world.setBlockState(p, Blocks.SNOW.getDefaultState());
                }
            }
            case MAGMA -> {
                for (PlayerEntity p : players) p.setOnFireFor(6);
                for (BlockPos p : BlockPos.iterate(pos.add(-3, -2, -3), pos.add(3, 2, 3))) {
                    if (world.isAir(p) && world.getBlockState(p.down()).isSolidBlock(world, p.down()) && world.random.nextInt(3) == 0)
                        world.setBlockState(p, Blocks.FIRE.getDefaultState());
                }
            }
            case TOXIC -> {
                AreaEffectCloudEntity cloud = new AreaEffectCloudEntity(world, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
                cloud.setRadius(3.5F);
                cloud.setDuration(200);
                cloud.setRadiusGrowth(-3.5F / 200);
                cloud.addEffect(new StatusEffectInstance(StatusEffects.POISON, 160, 1));
                world.spawnEntity(cloud);
            }
            case STORM -> {
                lightning(world, pos);
                for (PlayerEntity p : players) lightning(world, p.getBlockPos());
            }
            case ENDER -> {
                for (PlayerEntity p : players) {
                    for (int i = 0; i < 16; i++) {
                        if (p.teleport(p.getX() + (world.random.nextDouble() - 0.5) * 16, p.getY() + world.random.nextInt(9) - 4,
                                p.getZ() + (world.random.nextDouble() - 0.5) * 16, true)) break;
                    }
                }
            }
        }
    }

    private static void lightning(ServerWorld world, BlockPos pos) {
        LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(world);
        if (bolt == null) return;
        bolt.refreshPositionAfterTeleport(pos.toBottomCenterPos());
        world.spawnEntity(bolt);
    }
}
