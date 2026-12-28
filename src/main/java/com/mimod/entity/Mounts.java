package com.mimod.entity;

import com.mimod.Register;
import com.mimod.world.CrystalForest;
import com.mimod.world.StrangeCaves;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.SpawnLocationTypes;
import net.minecraft.entity.SpawnRestriction;
import net.minecraft.item.Item;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.BiomeTags;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.Rarity;
import net.minecraft.world.Heightmap;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeKeys;

import java.util.Map;

import static com.mimod.DragonRealmMod.id;

/** Monturas y mascotas domables (zorro de fuego en sabanas y badlands, búho en bosques oscuros y taigas): lobo gigante (taigas y nieve), escarabajo del vacío (Tierras del Vacío) y grifo (bosque de cristal y prados). */
public final class Mounts {
    private Mounts() {}

    public static final EntityType<MountEntity> GIANT_WOLF = ModEntities.register("giant_wolf", EntityType.Builder.create(MountEntity::new,
            SpawnGroup.CREATURE).dimensions(1.3F, 1.9F).eyeHeight(1.6F).passengerAttachments(1.75F).maxTrackingRange(10),
            MountEntity.Kind.GIANT_WOLF.attributes(), 0x8E8E94, 0xE0E0E6);
    public static final EntityType<MountEntity> VOID_BEETLE = ModEntities.register("void_beetle", EntityType.Builder.create(MountEntity::new,
            SpawnGroup.CREATURE).dimensions(1.6F, 1.2F).eyeHeight(0.8F).passengerAttachments(1.15F).maxTrackingRange(10),
            MountEntity.Kind.VOID_BEETLE.attributes(), 0x1E0E32, 0xB070FF);
    public static final EntityType<MountEntity> GRIFFIN = ModEntities.register("griffin", EntityType.Builder.create(MountEntity::new,
            SpawnGroup.CREATURE).dimensions(1.5F, 1.8F).eyeHeight(1.6F).passengerAttachments(1.7F).maxTrackingRange(10),
            MountEntity.Kind.GRIFFIN.attributes(), 0x8A5A30, 0xF0F0F0);
    public static final EntityType<MountEntity> FIRE_FOX = ModEntities.register("fire_fox", EntityType.Builder.create(MountEntity::new,
            SpawnGroup.CREATURE).dimensions(0.6F, 0.7F).eyeHeight(0.5F).makeFireImmune().maxTrackingRange(10),
            MountEntity.Kind.FIRE_FOX.attributes(), 0xE0601A, 0xFFD040);
    public static final EntityType<MountEntity> OWL = ModEntities.register("owl", EntityType.Builder.create(MountEntity::new,
            SpawnGroup.CREATURE).dimensions(0.5F, 0.8F).eyeHeight(0.65F).maxTrackingRange(10),
            MountEntity.Kind.OWL.attributes(), 0x6E5034, 0xE8D8B0);
    public static final EntityType<AbyssalMantaEntity> ABYSSAL_MANTA = ModEntities.register("abyssal_manta", EntityType.Builder.create(AbyssalMantaEntity::new,
            SpawnGroup.WATER_CREATURE).dimensions(2.2F, 0.7F).eyeHeight(0.4F).passengerAttachments(0.7F).maxTrackingRange(10),
            MountEntity.Kind.ABYSSAL_MANTA.attributes(), 0x14306B, 0x2BC4B8);
    public static final EntityType<MountEntity> LEVIATHAN_HATCHLING = ModEntities.register("leviathan_hatchling", EntityType.Builder.create(MountEntity::new,
            SpawnGroup.CREATURE).dimensions(0.8F, 0.7F).eyeHeight(0.5F).maxTrackingRange(10),
            MountEntity.Kind.LEVIATHAN_HATCHLING.attributes(), 0x0E3A44, 0x30C8B8);
    /** Huevo que suelta a veces el leviatán: al ponerlo nace una cría ya domada. */
    public static final Item LEVIATHAN_EGG = Register.item("leviathan_egg", new SummonItem(() -> LEVIATHAN_HATCHLING, null, new Item.Settings().maxCount(1)
                    .rarity(Rarity.EPIC)));
    /** Raptor de las cuevas primitivas (world/StrangeCaves); el huevo en ámbar lo hace nacer domado. */
    public static final EntityType<MountEntity> RAPTOR = ModEntities.register("raptor", EntityType.Builder.create(MountEntity::new,
            SpawnGroup.CREATURE).dimensions(1.1F, 1.7F).eyeHeight(1.5F).passengerAttachments(1.35F).maxTrackingRange(10),
            MountEntity.Kind.RAPTOR.attributes(), 0x5A783C, 0xE0A040);
    public static final Item RAPTOR_EGG = Register.item("raptor_egg", new SummonItem(() -> RAPTOR, null, new Item.Settings().maxCount(1).rarity(Rarity.RARE)));
    public static final Map<EntityType<?>, MountEntity.Kind> KIND_OF = Map.of(
            GIANT_WOLF, MountEntity.Kind.GIANT_WOLF, VOID_BEETLE, MountEntity.Kind.VOID_BEETLE, GRIFFIN, MountEntity.Kind.GRIFFIN,
            FIRE_FOX, MountEntity.Kind.FIRE_FOX, OWL, MountEntity.Kind.OWL, ABYSSAL_MANTA, MountEntity.Kind.ABYSSAL_MANTA,
            LEVIATHAN_HATCHLING, MountEntity.Kind.LEVIATHAN_HATCHLING, RAPTOR, MountEntity.Kind.RAPTOR);

    public static void init() {
        KIND_OF.forEach((type, kind) -> {
            @SuppressWarnings("unchecked") EntityType<MountEntity> mount = (EntityType<MountEntity>) type;
            if (kind == MountEntity.Kind.ABYSSAL_MANTA) {
                SpawnRestriction.register(mount, SpawnLocationTypes.IN_WATER, Heightmap.Type.OCEAN_FLOOR,
                        (t, world, reason, pos, random) -> world.getFluidState(pos).isIn(FluidTags.WATER));
                return;
            }
            SpawnRestriction.register(mount, SpawnLocationTypes.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,
                    (t, world, reason, pos, random) -> world.getBlockState(pos.down()).isIn(BlockTags.ANIMALS_SPAWNABLE_ON)
                            || world.getBlockState(pos.down()).isIn(BlockTags.SAND) || world.getBlockState(pos.down()).isOf(Blocks.MOSS_BLOCK)
                            || world.getBlockState(pos.down()).isIn(ModEntities.FAUNA_SPAWNABLE_ON));
        });
        BiomeModifications.addSpawn(BiomeSelectors.tag(BiomeTags.IS_TAIGA).or(BiomeSelectors.includeByKey(BiomeKeys.SNOWY_PLAINS,
                BiomeKeys.SNOWY_TAIGA, BiomeKeys.GROVE)), SpawnGroup.CREATURE, GIANT_WOLF, 4, 1, 2);
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(biome("void_forest"), biome("ashen_wastes"), biome("crystal_fields")),
                SpawnGroup.CREATURE, VOID_BEETLE, 8, 1, 2);
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(CrystalForest.KEY, BiomeKeys.MEADOW, BiomeKeys.WINDSWEPT_HILLS),
                SpawnGroup.CREATURE, GRIFFIN, 5, 1, 1);
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(StrangeCaves.PRIMAL), SpawnGroup.CREATURE, RAPTOR, 10, 1, 3);
        BiomeModifications.addSpawn(BiomeSelectors.tag(BiomeTags.IS_SAVANNA).or(BiomeSelectors.tag(BiomeTags.IS_BADLANDS)),
                SpawnGroup.CREATURE, FIRE_FOX, 6, 1, 2);
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(BiomeKeys.DARK_FOREST, BiomeKeys.OLD_GROWTH_PINE_TAIGA,
                BiomeKeys.OLD_GROWTH_SPRUCE_TAIGA, BiomeKeys.TAIGA, CrystalForest.KEY), SpawnGroup.CREATURE, OWL, 5, 1, 1);
    }

    private static RegistryKey<Biome> biome(String name) {
        return RegistryKey.of(RegistryKeys.BIOME, id(name));
    }
}
