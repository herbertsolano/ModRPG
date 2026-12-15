package com.mimod.entity;

import com.mimod.DragonRealmMod;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.block.Block;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.SpawnLocationTypes;
import net.minecraft.entity.SpawnRestriction;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.AbstractSkeletonEntity;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.EndermanEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.SkeletonEntity;
import net.minecraft.entity.mob.SpiderEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.ChickenEntity;
import net.minecraft.entity.passive.CowEntity;
import net.minecraft.entity.passive.RabbitEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;
import net.minecraft.registry.RegistryKey;
import net.minecraft.potion.Potions;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.registry.tag.StructureTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.Heightmap;

import java.util.ArrayList;
import java.util.List;

public final class ModEntities {
    private ModEntities() {}

    public static final List<Item> SPAWN_EGGS = new ArrayList<>();

    /** Bloques sobre los que aparece la fauna de las Tierras del Vacío (no depende de la luz). */
    public static final TagKey<Block> FAUNA_SPAWNABLE_ON =
            TagKey.of(RegistryKeys.BLOCK, Identifier.of(DragonRealmMod.MOD_ID, "fauna_spawnable_on"));

    // ---------------------------------------------------------------- enemigos
    public static final EntityType<DragonKnightEntity> DRAGON_KNIGHT = register("dragon_knight",
            EntityType.Builder.create(DragonKnightEntity::new, SpawnGroup.MONSTER)
                    .dimensions(0.7F, 2.4F).eyeHeight(2.1F).makeFireImmune().maxTrackingRange(10), 0x1E0A2E, 0xB37BFF);

    public static final EntityType<VoidSorcererEntity> VOID_SORCERER = register("void_sorcerer",
            EntityType.Builder.create(VoidSorcererEntity::new, SpawnGroup.MONSTER)
                    .dimensions(0.6F, 1.95F).passengerAttachments(2.0F).vehicleAttachment(-0.6F).maxTrackingRange(10), 0x120A1A, 0xE06CFF);

    public static final EntityType<VoidWyvernEntity> VOID_WYVERN = register("void_wyvern",
            EntityType.Builder.create(VoidWyvernEntity::new, SpawnGroup.MONSTER)
                    .dimensions(0.9F, 0.5F).eyeHeight(0.175F).maxTrackingRange(8), 0x0B0614, 0x5E2B9C);

    public static final EntityType<VoidTitanEntity> VOID_TITAN = register("void_titan",
            EntityType.Builder.create(VoidTitanEntity::new, SpawnGroup.MONSTER)
                    .dimensions(1.95F, 2.2F).maxTrackingRange(12).makeFireImmune(), 0x24202F, 0xBE5AFF);

    public static final EntityType<VoidWatcherEntity> VOID_WATCHER = register("void_watcher",
            EntityType.Builder.create(VoidWatcherEntity::new, SpawnGroup.MONSTER)
                    .dimensions(0.6F, 1.95F).eyeHeight(1.74F).maxTrackingRange(8), 0x3A1E60, 0x6EE6FA);

    public static final EntityType<AbyssalDragonEntity> ABYSSAL_DRAGON = register("abyssal_dragon",
            EntityType.Builder.create(AbyssalDragonEntity::new, SpawnGroup.MONSTER)
                    .dimensions(2.4F, 1.6F).eyeHeight(1.2F).makeFireImmune().maxTrackingRange(10), 0x14081F, 0xD23CFF);

    public static final EntityType<RealmCrossbowmanEntity> VOID_CROSSBOWMAN = register("void_crossbowman",
            EntityType.Builder.<RealmCrossbowmanEntity>create((type, world) -> new RealmCrossbowmanEntity(type, world, 0.4F, null), SpawnGroup.MONSTER)
                    .dimensions(0.6F, 1.95F).passengerAttachments(2.0F).vehicleAttachment(-0.6F).maxTrackingRange(8), 0x2A1848, 0x9C6BFF);

    public static final EntityType<RealmCrossbowmanEntity> CRYSTAL_STALKER = register("crystal_stalker",
            EntityType.Builder.<RealmCrossbowmanEntity>create((type, world) -> new RealmCrossbowmanEntity(type, world, 0.25F, Potions.POISON), SpawnGroup.MONSTER)
                    .dimensions(0.6F, 1.95F).passengerAttachments(2.0F).vehicleAttachment(-0.6F).maxTrackingRange(8), 0xBFEAF5, 0x2F8F9D);

    // ---------------------------------------------------------------- minas abandonadas (mundo normal)
    public static final EntityType<LostMinerEntity> LOST_MINER = register("lost_miner",
            EntityType.Builder.create(LostMinerEntity::new, SpawnGroup.MONSTER)
                    .dimensions(0.6F, 1.95F).eyeHeight(1.74F).maxTrackingRange(8), 0x6B5236, 0xF0C232);

    public static final EntityType<MineWeaverEntity> MINE_WEAVER = register("mine_weaver",
            EntityType.Builder.create(MineWeaverEntity::new, SpawnGroup.MONSTER)
                    .dimensions(1.4F, 0.9F).eyeHeight(0.65F).maxTrackingRange(8), 0x4A4A4A, 0xE8E8E8);

    public static final EntityType<ShaftWraithEntity> SHAFT_WRAITH = register("shaft_wraith",
            EntityType.Builder.create(ShaftWraithEntity::new, SpawnGroup.MONSTER)
                    .dimensions(0.4F, 0.8F).eyeHeight(0.51875F).maxTrackingRange(8).makeFireImmune(), 0x9FB6C0, 0x3D4F57);

    public static final EntityType<OreSlimeEntity> ORE_SLIME = register("ore_slime",
            EntityType.Builder.create(OreSlimeEntity::new, SpawnGroup.MONSTER)
                    .dimensions(0.52F, 0.52F).eyeHeight(0.325F).maxTrackingRange(10), 0x6F6F6F, 0xD8AF93);

    // ---------------------------------------------------------------- Abismo de Sculk
    public static final EntityType<SculkMonsterEntity> SCULK_STALKER = register("sculk_stalker",
            EntityType.Builder.<SculkMonsterEntity>create((type, world) -> new SculkMonsterEntity(type, world, StatusEffects.DARKNESS, 80, 1.5F, 0), SpawnGroup.MONSTER)
                    .dimensions(0.6F, 2.1F).eyeHeight(1.9F).maxTrackingRange(8), 0x081E26, 0x28E6D7);

    public static final EntityType<SculkMonsterEntity> SCULK_BRUTE = register("sculk_brute",
            EntityType.Builder.<SculkMonsterEntity>create((type, world) -> new SculkMonsterEntity(type, world, null, 0, 0.7F, 0.6), SpawnGroup.MONSTER)
                    .dimensions(1.4F, 2.2F).eyeHeight(1.9F).maxTrackingRange(10), 0x0E2C34, 0x9CE6DC);

    public static final EntityType<SculkMonsterEntity> SCULK_MITE = register("sculk_mite",
            EntityType.Builder.<SculkMonsterEntity>create((type, world) -> new SculkMonsterEntity(type, world, StatusEffects.HUNGER, 100, 2.0F, 0), SpawnGroup.MONSTER)
                    .dimensions(0.5F, 0.4F).eyeHeight(0.25F).maxTrackingRange(8), 0x0A242C, 0x50FFF0);

    public static final EntityType<DeepCrawlerEntity> DEEP_CRAWLER = register("deep_crawler",
            EntityType.Builder.create(DeepCrawlerEntity::new, SpawnGroup.MONSTER)
                    .dimensions(1.2F, 0.7F).eyeHeight(0.5F).maxTrackingRange(8), 0x0C2830, 0x1EB4A8);

    public static final EntityType<EchoWraithEntity> ECHO_WRAITH = register("echo_wraith",
            EntityType.Builder.create(EchoWraithEntity::new, SpawnGroup.MONSTER)
                    .dimensions(0.6F, 0.9F).eyeHeight(0.6F).maxTrackingRange(8).makeFireImmune(), 0xC4CEC4, 0x28E6D7);

    public static final EntityType<EchoArcherEntity> ECHO_ARCHER = register("echo_archer",
            EntityType.Builder.create(EchoArcherEntity::new, SpawnGroup.MONSTER)
                    .dimensions(0.6F, 1.99F).eyeHeight(1.74F).maxTrackingRange(8), 0xC4CEC4, 0x0A2430);

    // ---------------------------------------------------------------- fauna
    public static final EntityType<VoidBisonEntity> VOID_BISON = register("void_bison",
            EntityType.Builder.create(VoidBisonEntity::new, SpawnGroup.CREATURE)
                    .dimensions(0.9F, 1.4F).eyeHeight(1.3F).maxTrackingRange(10), 0x2C245C, 0x9682DC);

    public static final EntityType<AshFowlEntity> ASH_FOWL = register("ash_fowl",
            EntityType.Builder.create(AshFowlEntity::new, SpawnGroup.CREATURE)
                    .dimensions(0.4F, 0.7F).eyeHeight(0.644F).maxTrackingRange(10), 0x787070, 0xF07828);

    public static final EntityType<CrystalHareEntity> CRYSTAL_HARE = register("crystal_hare",
            EntityType.Builder.create(CrystalHareEntity::new, SpawnGroup.CREATURE)
                    .dimensions(0.4F, 0.5F).maxTrackingRange(8), 0xC8EBF5, 0x78DCFF);

    // ---------------------------------------------------------------- todas las dimensiones
    public static final EntityType<MineWormEntity> MINE_WORM = register("mine_worm",
            EntityType.Builder.create(MineWormEntity::new, SpawnGroup.MONSTER)
                    .dimensions(0.6F, 0.4F).eyeHeight(0.25F).maxTrackingRange(8), 0xAA645A, 0x3C1919);

    public static final EntityType<CyclopsEntity> CYCLOPS = register("cyclops",
            EntityType.Builder.create(CyclopsEntity::new, SpawnGroup.MONSTER)
                    .dimensions(1.4F, 3.0F).eyeHeight(2.6F).maxTrackingRange(10), 0x8C7050, 0xEEEEDC);

    // ---------------------------------------------------------------- jefes finales (se invocan con su ofrenda)
    public static final EntityType<CyclopsKingEntity> CYCLOPS_KING = register("cyclops_king",
            EntityType.Builder.create(CyclopsKingEntity::new, SpawnGroup.MONSTER)
                    .dimensions(2.4F, 5.2F).eyeHeight(4.6F).maxTrackingRange(16), 0xE6B832, 0x6E1E8C);
    public static final EntityType<SculkQueenEntity> SCULK_QUEEN = register("sculk_queen",
            EntityType.Builder.create(SculkQueenEntity::new, SpawnGroup.MONSTER)
                    .dimensions(2.2F, 3.6F).eyeHeight(3.1F).maxTrackingRange(16), 0x0A1E26, 0x28E6D7);
    public static final EntityType<VoidLordEntity> VOID_LORD = register("void_lord",
            EntityType.Builder.create(VoidLordEntity::new, SpawnGroup.MONSTER)
                    .dimensions(1.0F, 3.3F).eyeHeight(2.9F).maxTrackingRange(16), 0x0A0412, 0x6EEBFA);
    public static final EntityType<ArchmageEntity> ARCHMAGE = register("archmage",
            EntityType.Builder.create(ArchmageEntity::new, SpawnGroup.MONSTER)
                    .dimensions(0.8F, 2.6F).eyeHeight(2.3F).maxTrackingRange(16), 0x1A2A6E, 0xF0D060);
    /** Jefes que salen debilitados en las mazmorras y en el eclipse. */
    public static final EntityType<VoidGuardianEntity> VOID_GUARDIAN = register("void_guardian",
            EntityType.Builder.create(VoidGuardianEntity::new, SpawnGroup.MONSTER).dimensions(0.85F, 0.85F).maxTrackingRange(8), 0x2A1048, 0x6EEBFA);
    public static final EntityType<LeviathanEntity> LEVIATHAN = register("leviathan",
            EntityType.Builder.create(LeviathanEntity::new, SpawnGroup.MONSTER).dimensions(0.85F, 0.85F).maxTrackingRange(10), 0x0B3550, 0x2BC4B8);
    public static final EntityType<CastleEmperorEntity> CASTLE_EMPEROR = register("castle_emperor",
            EntityType.Builder.create(CastleEmperorEntity::new, SpawnGroup.MONSTER)
                    .dimensions(0.7F, 2.4F).eyeHeight(2.1F).makeFireImmune().maxTrackingRange(16), 0x1A1208, 0xF2C230);
    public static final List<EntityType<? extends net.minecraft.entity.mob.MobEntity>> BOSSES = List.of(VOID_TITAN, CYCLOPS_KING, SCULK_QUEEN, VOID_LORD, ARCHMAGE,
            com.mimod.nether.NetherMobs.PIGLIN_KING);
    // ---------------------------------------------------------------- mascota (sin huevo de aparición: sale del huevo de dragón)
    public static final EntityType<DragonPetEntity> DRAGON_PET = Registry.register(Registries.ENTITY_TYPE, Identifier.of(DragonRealmMod.MOD_ID, "dragon_pet"),
            EntityType.Builder.create(DragonPetEntity::new, SpawnGroup.CREATURE).dimensions(2.4F, 1.6F).eyeHeight(1.2F)
                    .passengerAttachments(1.5F).makeFireImmune().maxTrackingRange(10).build("mimod:dragon_pet"));
    public static final Item ABYSSAL_EGG = Registry.register(Registries.ITEM, Identifier.of(DragonRealmMod.MOD_ID, "abyssal_egg"),
            new DragonEggItem(new Item.Settings().maxCount(1).rarity(net.minecraft.util.Rarity.EPIC).fireproof()));

    public static final List<Item> BOSS_SUMMONS = List.of(
            summonItem("cyclops_crown", () -> CYCLOPS_KING, null),
            summonItem("sculk_heart", () -> SCULK_QUEEN, DragonRealmMod.SCULK_ABYSS),
            summonItem("void_sigil", () -> VOID_LORD, DragonRealmMod.VOID_LANDS));

    private static Item summonItem(String name, java.util.function.Supplier<EntityType<?>> boss, RegistryKey<net.minecraft.world.World> dimension) {
        return Registry.register(Registries.ITEM, Identifier.of(DragonRealmMod.MOD_ID, name),
                new BossSummonItem(boss, dimension, new Item.Settings().maxCount(16).rarity(net.minecraft.util.Rarity.EPIC)));
    }

    // ---------------------------------------------------------------- mini monstruos vanilla (la escala 0.5 la da el atributo)
    public static final EntityType<SkeletonEntity> MINI_SKELETON = register("mini_skeleton",
            EntityType.Builder.create(mini(SkeletonEntity::new), SpawnGroup.MONSTER).dimensions(0.6F, 1.99F).eyeHeight(1.74F).maxTrackingRange(8), 0xC1C1C1, 0x494949);
    public static final EntityType<CreeperEntity> MINI_CREEPER = register("mini_creeper",
            EntityType.Builder.<CreeperEntity>create(mini((type, world) -> {
                CreeperEntity creeper = new CreeperEntity(type, world);
                ((com.mimod.mixin.CreeperEntityAccessor) creeper).mimod$setExplosionRadius(2);
                return creeper;
            }), SpawnGroup.MONSTER).dimensions(0.6F, 1.7F).maxTrackingRange(8), 0x0DA70B, 0x000000);
    public static final EntityType<SpiderEntity> MINI_SPIDER = register("mini_spider",
            EntityType.Builder.create(mini(SpiderEntity::new), SpawnGroup.MONSTER).dimensions(1.4F, 0.9F).eyeHeight(0.65F).maxTrackingRange(8), 0x342D27, 0xA80E0E);
    public static final EntityType<EndermanEntity> MINI_ENDERMAN = register("mini_enderman",
            EntityType.Builder.create(mini(EndermanEntity::new), SpawnGroup.MONSTER).dimensions(0.6F, 2.9F).eyeHeight(2.55F).maxTrackingRange(8), 0x161616, 0x000000);
    /** La escala por defecto del atributo no recalcula la caja de colisión: se hace al crearlos. */
    private static <T extends MobEntity> EntityType.EntityFactory<T> mini(EntityType.EntityFactory<T> factory) {
        return (type, world) -> {
            T entity = factory.create(type, world);
            entity.calculateDimensions();
            return entity;
        };
    }

    public static final List<EntityType<? extends HostileEntity>> MINI_MOBS = List.of(MINI_SKELETON, MINI_CREEPER, MINI_SPIDER, MINI_ENDERMAN);

    public static <T extends MobEntity> EntityType<T> register(String name, EntityType.Builder<T> builder, int eggPrimary, int eggSecondary) {
        Identifier id = Identifier.of(DragonRealmMod.MOD_ID, name);
        EntityType<T> type = Registry.register(Registries.ENTITY_TYPE, id, builder.build(id.toString()));
        SPAWN_EGGS.add(Registry.register(Registries.ITEM, Identifier.of(DragonRealmMod.MOD_ID, name + "_spawn_egg"),
                new SpawnEggItem(type, eggPrimary, eggSecondary, new Item.Settings())));
        return type;
    }

    private static <T extends MobEntity> void faunaSpawn(EntityType<T> type) {
        SpawnRestriction.register(type, SpawnLocationTypes.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,
                (t, world, reason, pos, random) -> world.getBlockState(pos.down()).isIn(FAUNA_SPAWNABLE_ON));
    }

    private static <T extends HostileEntity> void monsterSpawn(EntityType<T> type) {
        SpawnRestriction.register(type, SpawnLocationTypes.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, HostileEntity::canSpawnInDark);
    }

    /** Solo dentro de las piezas de una mina abandonada, bajo tierra y a oscuras. */
    private static <T extends MobEntity> void mineshaftSpawn(EntityType<T> type) {
        SpawnRestriction.register(type, SpawnLocationTypes.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,
                (t, world, reason, pos, random) -> world.getDifficulty() != Difficulty.PEACEFUL
                        && !world.isSkyVisible(pos) && HostileEntity.isSpawnDark(world, pos, random)
                        && MobEntity.canMobSpawn(t, world, reason, pos, random)
                        && world.toServerWorld().getStructureAccessor().getStructureContaining(pos, StructureTags.MINESHAFT).hasChildren());
    }

    private static DefaultAttributeContainer.Builder mini(DefaultAttributeContainer.Builder vanilla, double health, double speed) {
        return vanilla.add(EntityAttributes.GENERIC_SCALE, 0.5).add(EntityAttributes.GENERIC_MAX_HEALTH, health)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, speed);
    }

    public static void init() {
        com.mimod.ore.OreGolems.init();
        Mounts.init();
        com.mimod.nether.NetherMobs.init();
        com.mimod.nether.NetherBeasts.init();
        com.mimod.adventure.AdventureMobs.init();
        com.mimod.adventure.SkyBosses.init();
        com.mimod.adventure.RealmBosses.init();
        com.mimod.adventure.FinalBoss.init();
        com.mimod.village.Townsfolk.init();
        Wildlife.init();
        QuirkyFauna.init();
        Goblins.init();
        OverworldMonsters.init();
        FabricDefaultAttributeRegistry.register(DRAGON_KNIGHT, DragonKnightEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(VOID_SORCERER, VoidSorcererEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(VOID_WYVERN, VoidWyvernEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(VOID_TITAN, VoidTitanEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(VOID_WATCHER, VoidWatcherEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(ABYSSAL_DRAGON, AbyssalDragonEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(VOID_BISON, CowEntity.createCowAttributes());
        FabricDefaultAttributeRegistry.register(ASH_FOWL, ChickenEntity.createChickenAttributes());
        FabricDefaultAttributeRegistry.register(CRYSTAL_HARE, RabbitEntity.createRabbitAttributes());

        FabricDefaultAttributeRegistry.register(VOID_CROSSBOWMAN, RealmCrossbowmanEntity.createAttributes(32.0, 0.33));
        FabricDefaultAttributeRegistry.register(CRYSTAL_STALKER, RealmCrossbowmanEntity.createAttributes(26.0, 0.38));
        FabricDefaultAttributeRegistry.register(LOST_MINER, LostMinerEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(MINE_WEAVER, MineWeaverEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(SHAFT_WRAITH, ShaftWraithEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(ORE_SLIME, HostileEntity.createHostileAttributes());

        monsterSpawn(VOID_WATCHER);
        monsterSpawn(VOID_CROSSBOWMAN);
        monsterSpawn(CRYSTAL_STALKER);
        for (EntityType<? extends MobEntity> type : List.of(LOST_MINER, MINE_WEAVER, SHAFT_WRAITH, ORE_SLIME)) {
            mineshaftSpawn(type);
            BiomeModifications.addSpawn(BiomeSelectors.foundInOverworld(), SpawnGroup.MONSTER, type, 25, 1, 2);
        }
        monsterSpawn(ABYSSAL_DRAGON);

        FabricDefaultAttributeRegistry.register(SCULK_STALKER, SculkMonsterEntity.createAttributes(30.0, 6.0, 0.32, 2.0, 0.0));
        FabricDefaultAttributeRegistry.register(SCULK_BRUTE, SculkMonsterEntity.createAttributes(80.0, 14.0, 0.25, 8.0, 0.8));
        FabricDefaultAttributeRegistry.register(SCULK_MITE, SculkMonsterEntity.createAttributes(6.0, 2.0, 0.36, 0.0, 0.0));
        FabricDefaultAttributeRegistry.register(DEEP_CRAWLER, DeepCrawlerEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(ECHO_WRAITH, EchoWraithEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(ECHO_ARCHER, EchoArcherEntity.createAttributes());
        for (EntityType<? extends HostileEntity> type : List.<EntityType<? extends HostileEntity>>of(SCULK_STALKER, SCULK_BRUTE, SCULK_MITE, DEEP_CRAWLER, ECHO_WRAITH, ECHO_ARCHER)) {
            monsterSpawn(type);
        }
        // Gusano de mina: bajo techo y a oscuras, en cualquier dimensión.
        FabricDefaultAttributeRegistry.register(MINE_WORM, MineWormEntity.createAttributes());
        SpawnRestriction.register(MINE_WORM, SpawnLocationTypes.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,
                (t, world, reason, pos, random) -> world.getDifficulty() != Difficulty.PEACEFUL && !world.isSkyVisible(pos)
                        && HostileEntity.isSpawnDark(world, pos, random) && MobEntity.canMobSpawn(t, world, reason, pos, random));
        var everyDimension = BiomeSelectors.foundInOverworld().or(BiomeSelectors.foundInTheNether()).or(BiomeSelectors.foundInTheEnd())
                .or(BiomeSelectors.includeByKey(List.of("void_forest", "crystal_fields", "ashen_wastes", "dragon_highlands", "sculk_caverns", "echo_hollows", "silent_depths")
                        .stream().map(b -> RegistryKey.of(RegistryKeys.BIOME, Identifier.of(DragonRealmMod.MOD_ID, b))).toList()));
        BiomeModifications.addSpawn(everyDimension, SpawnGroup.MONSTER, MINE_WORM, 30, 1, 3);
        // Cíclope: raro, en todas las dimensiones (de noche o en sitios oscuros, como cualquier monstruo).
        FabricDefaultAttributeRegistry.register(CYCLOPS, CyclopsEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(CYCLOPS_KING, CyclopsKingEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(DRAGON_PET, DragonPetEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(SCULK_QUEEN, SculkMonsterEntity.createAttributes(675.0, 15.0, 0.27, 10.0, 1.0));
        FabricDefaultAttributeRegistry.register(VOID_LORD, VoidLordEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(CASTLE_EMPEROR, CastleEmperorEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(ARCHMAGE, ArchmageEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(VOID_GUARDIAN, VoidGuardianEntity.createAttributes());
        net.minecraft.entity.SpawnRestriction.register(VOID_GUARDIAN, net.minecraft.entity.SpawnLocationTypes.IN_WATER,
                net.minecraft.world.Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, net.minecraft.entity.mob.GuardianEntity::canSpawn);
        FabricDefaultAttributeRegistry.register(LEVIATHAN, LeviathanEntity.createAttributes());
        net.minecraft.entity.SpawnRestriction.register(LEVIATHAN, net.minecraft.entity.SpawnLocationTypes.IN_WATER,
                net.minecraft.world.Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, LeviathanEntity::canSpawn);
        monsterSpawn(CYCLOPS);
        BiomeModifications.addSpawn(everyDimension, SpawnGroup.MONSTER, CYCLOPS, 3, 1, 1);
        // Mini monstruos: la mitad de tamaño y de vida, más rápidos.
        FabricDefaultAttributeRegistry.register(MINI_SKELETON, mini(AbstractSkeletonEntity.createAbstractSkeletonAttributes(), 10, 0.32));
        FabricDefaultAttributeRegistry.register(MINI_CREEPER, mini(CreeperEntity.createCreeperAttributes(), 10, 0.32));
        FabricDefaultAttributeRegistry.register(MINI_SPIDER, mini(SpiderEntity.createSpiderAttributes(), 8, 0.38));
        FabricDefaultAttributeRegistry.register(MINI_ENDERMAN, mini(EndermanEntity.createEndermanAttributes(), 20, 0.38));
        for (EntityType<? extends HostileEntity> type : MINI_MOBS) {
            monsterSpawn(type);
            BiomeModifications.addSpawn(BiomeSelectors.foundInOverworld(), SpawnGroup.MONSTER, type, 15, 1, 2);
        }
        faunaSpawn(VOID_BISON);
        faunaSpawn(ASH_FOWL);
        faunaSpawn(CRYSTAL_HARE);

        ItemGroupEvents.modifyEntriesEvent(ItemGroups.SPAWN_EGGS).register(entries -> SPAWN_EGGS.forEach(entries::add));
    }
}
