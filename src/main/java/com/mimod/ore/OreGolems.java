package com.mimod.ore;

import com.mimod.entity.Brawler;
import com.mimod.entity.ModEntities;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.advancement.criterion.Criteria;
import net.minecraft.block.Blocks;
import net.minecraft.block.CarvedPumpkinBlock;
import net.minecraft.block.pattern.BlockPattern;
import net.minecraft.block.pattern.BlockPatternBuilder;
import net.minecraft.block.pattern.CachedBlockPosition;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.SpawnLocationTypes;
import net.minecraft.entity.SpawnRestriction;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

/** Un gólem por mena (el de hierro ya es vanilla). Se construyen como el de hierro: 4 bloques en T y una calabaza tallada. */
public final class OreGolems {
    private OreGolems() {}

    public static final Map<OreKind, EntityType<OreGolemEntity>> TYPES = new EnumMap<>(OreKind.class);
    public static final Map<EntityType<?>, OreKind> ORE_OF = new HashMap<>();
    private static final Map<OreKind, BlockPattern> PATTERNS = new EnumMap<>(OreKind.class);
    public static final EntityType<CorruptedGolemEntity> CORRUPTED = ModEntities.register("corrupted_golem",
            EntityType.Builder.create(CorruptedGolemEntity::new, SpawnGroup.MONSTER).dimensions(1.4F, 2.7F).maxTrackingRange(10), 0x2A1A3A, 0xB050FF);

    static {
        for (OreKind ore : OreKind.values()) {
            if (ore == OreKind.IRON) continue;
            EntityType.Builder<OreGolemEntity> builder = EntityType.Builder.create(OreGolemEntity::new, SpawnGroup.MISC)
                    .dimensions(1.4F, 2.7F).maxTrackingRange(10);
            if (ore == OreKind.NETHERITE || ore == OreKind.DRACONITE || ore == OreKind.COAL) builder = builder.makeFireImmune();
            EntityType<OreGolemEntity> type = ModEntities.register(ore.id + "_golem", builder, ore.color, ore.accent);
            TYPES.put(ore, type);
            ORE_OF.put(type, ore);
            PATTERNS.put(ore, BlockPatternBuilder.start().aisle("~^~", "###", "~#~")
                    .where('^', pos -> pos.getBlockState().isOf(Blocks.CARVED_PUMPKIN) || pos.getBlockState().isOf(Blocks.JACK_O_LANTERN))
                    .where('#', CachedBlockPosition.matchesBlockState(state -> state.isOf(ore.block)))
                    .where('~', pos -> pos.getBlockState().isAir()).build());
        }
    }

    public static void init() {
        FabricDefaultAttributeRegistry.register(CORRUPTED, Brawler.attributes(180, 14, 8, 0.23, 0.8, 24));
        SpawnRestriction.register(CORRUPTED, SpawnLocationTypes.ON_GROUND,
                Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, (t, world, reason, pos, random) -> pos.getY() < 30
                        && !world.isSkyVisible(pos) && HostileEntity.canSpawnInDark(t, world, reason, pos, random));
        BiomeModifications.addSpawn(BiomeSelectors.foundInOverworld(),
                SpawnGroup.MONSTER, CORRUPTED, 3, 1, 1);
        TYPES.forEach((ore, type) -> FabricDefaultAttributeRegistry.register(type, IronGolemEntity.createIronGolemAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, ore.health).add(EntityAttributes.GENERIC_ATTACK_DAMAGE, ore.damage)
                .add(EntityAttributes.GENERIC_ARMOR, ore.armor).add(EntityAttributes.GENERIC_MOVEMENT_SPEED, ore.speed)));
    }

    /** Llamado al poner una calabaza tallada: si forma un gólem de mena, lo crea. Devuelve el gólem o null. */
    public static OreGolemEntity trySpawn(World world, BlockPos pumpkin) {
        if (world.isClient) return null;
        for (var entry : PATTERNS.entrySet()) {
            BlockPattern.Result result = entry.getValue().searchAround(world, pumpkin);
            if (result == null) continue;
            OreGolemEntity golem = TYPES.get(entry.getKey()).create(world);
            if (golem == null) return null;
            CarvedPumpkinBlock.breakPatternBlocks(world, result);
            BlockPos at = result.translate(1, 2, 0).getBlockPos();
            golem.setPlayerCreated(true);
            golem.refreshPositionAndAngles(at.getX() + 0.5, at.getY() + 0.05, at.getZ() + 0.5, 0.0F, 0.0F);
            world.spawnEntity(golem);
            for (var player : world.getNonSpectatingEntities(ServerPlayerEntity.class, golem.getBoundingBox().expand(5))) {
                Criteria.SUMMONED_ENTITY.trigger(player, golem);
            }
            CarvedPumpkinBlock.updatePatternBlocks(world, result);
            return golem;
        }
        return null;
    }
}
