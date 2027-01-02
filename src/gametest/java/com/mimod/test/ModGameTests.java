package com.mimod.test;

import com.google.common.collect.Iterables;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mimod.DefaultModels;
import com.mimod.DragonRealmMod;
import com.mimod.ModBlocks;
import com.mimod.adventure.AdventureMobs;
import com.mimod.adventure.Adventures;
import com.mimod.adventure.FinalBoss;
import com.mimod.adventure.ForgeLord;
import com.mimod.adventure.LichKing;
import com.mimod.adventure.RealmBosses;
import com.mimod.adventure.SkyBosses;
import com.mimod.artifact.ArtifactInventory;
import com.mimod.artifact.ArtifactItem;
import com.mimod.artifact.ArtifactScreenHandler;
import com.mimod.artifact.ArtifactSlot;
import com.mimod.artifact.Artifacts;
import com.mimod.artifact.Mimic;
import com.mimod.artifact.RelicItem;
import com.mimod.artifact.Trinkets;
import com.mimod.backpack.BackpackItem;
import com.mimod.backpack.BackpackScreenHandler;
import com.mimod.backpack.BackpackUpgrades;
import com.mimod.backpack.Backpacks;
import com.mimod.client.MapPoints;
import com.mimod.client.MapShading;
import com.mimod.client.SkyDefinition;
import com.mimod.client.Ui;
import com.mimod.client.UiLayout;
import com.mimod.config.ServerConfig;
import com.mimod.decor.Decorations;
import com.mimod.decor.SleepingBags;
import com.mimod.decor.Supplies;
import com.mimod.dusk.DuskBosses;
import com.mimod.dusk.DuskFarm;
import com.mimod.dusk.DuskFauna;
import com.mimod.dusk.DuskForest;
import com.mimod.dusk.DuskGear;
import com.mimod.dusk.DuskLabyrinth;
import com.mimod.entity.BigCreatures;
import com.mimod.entity.BossBarSupport;
import com.mimod.entity.CreeperVariants;
import com.mimod.entity.CrystalHareEntity;
import com.mimod.entity.DimensionMobs;
import com.mimod.entity.DimensionVariant;
import com.mimod.entity.DragonPetEntity;
import com.mimod.entity.ElementalDragonEntity;
import com.mimod.entity.ElementalDragons;
import com.mimod.entity.Goblins;
import com.mimod.entity.LeviathanEntity;
import com.mimod.entity.ModEntities;
import com.mimod.entity.MountEntity;
import com.mimod.entity.Mounts;
import com.mimod.entity.OverworldMonsters;
import com.mimod.entity.PetAbilities;
import com.mimod.entity.QuirkyFauna;
import com.mimod.entity.Vessels;
import com.mimod.entity.VoidBisonEntity;
import com.mimod.entity.Wildlife;
import com.mimod.farm.Cooking;
import com.mimod.farm.Diet;
import com.mimod.farm.Ecology;
import com.mimod.farm.Farming;
import com.mimod.farm.Fishing;
import com.mimod.farm.FoodBagItem;
import com.mimod.farm.Winery;
import com.mimod.gem.EnchanterScreenHandler;
import com.mimod.gem.Gems;
import com.mimod.guild.Guilds;
import com.mimod.info.InventorySort;
import com.mimod.info.LookInfo;
import com.mimod.info.RecipeLookup;
import com.mimod.item.Appearance;
import com.mimod.item.ArmorSets;
import com.mimod.item.BossFragments;
import com.mimod.item.CraftRarity;
import com.mimod.item.CreativeTab;
import com.mimod.item.Durability;
import com.mimod.item.ExperienceFlaskItem;
import com.mimod.item.Gear;
import com.mimod.item.GemTools;
import com.mimod.item.MagnetItem;
import com.mimod.item.ModItems;
import com.mimod.item.ModPotions;
import com.mimod.item.OreBagItem;
import com.mimod.item.OreWeapons;
import com.mimod.item.OverworldGems;
import com.mimod.item.SwordAbilities;
import com.mimod.item.totem.Totems;
import com.mimod.machine.FactoryFurnaceBlockEntity;
import com.mimod.machine.Machines;
import com.mimod.machine.Processing;
import com.mimod.magic.Magic;
import com.mimod.nether.NetherBeasts;
import com.mimod.nether.NetherMobs;
import com.mimod.ore.CorruptedGolemEntity;
import com.mimod.ore.OreApples;
import com.mimod.ore.OreGolems;
import com.mimod.ore.OreKind;
import com.mimod.portal.ModPortals;
import com.mimod.portal.PortalLink;
import com.mimod.quest.Bounties;
import com.mimod.quest.Guide;
import com.mimod.quest.Quest;
import com.mimod.quest.QuestManager;
import com.mimod.quest.QuestProgress;
import com.mimod.quest.Quests;
import com.mimod.quest.Story;
import com.mimod.realm.RealmState;
import com.mimod.rpg.ArmorRequirements;
import com.mimod.rpg.BanditDeals;
import com.mimod.rpg.Bestiary;
import com.mimod.rpg.Champions;
import com.mimod.rpg.Classes;
import com.mimod.rpg.ForgeScreenHandler;
import com.mimod.rpg.HealthBars;
import com.mimod.rpg.Reputation;
import com.mimod.rpg.SkillTree;
import com.mimod.rpg.Skills;
import com.mimod.rpg.Titles;
import com.mimod.rpg.WeaponUpgrade;
import com.mimod.storage.BigChests;
import com.mimod.storage.Drawers;
import com.mimod.storage.Storage;
import com.mimod.storage.StorageCableBlock;
import com.mimod.storage.StorageNetwork;
import com.mimod.storage.StoragePortBlock;
import com.mimod.storage.StorageScreenHandler;
import com.mimod.village.ModVillagers;
import com.mimod.village.Townsfolk;
import com.mimod.village.VillageGuards;
import com.mimod.village.VillagerLife;
import com.mimod.waystone.Waystones;
import com.mimod.world.BetterDungeons;
import com.mimod.world.BiomePalette;
import com.mimod.world.BiomeTowers;
import com.mimod.world.Caravans;
import com.mimod.world.CrystalForest;
import com.mimod.world.DimensionEvents;
import com.mimod.world.ModParticles;
import com.mimod.world.ModSounds;
import org.slf4j.LoggerFactory;
import net.minecraft.entity.vehicle.BoatEntity;
import com.mimod.world.Dungeons;
import com.mimod.world.EndlessTower;
import com.mimod.world.Excavation;
import com.mimod.world.GrandCastle;
import com.mimod.world.Graves;
import com.mimod.world.GuardianTorch;
import com.mimod.world.Guideposts;
import com.mimod.world.HandLights;
import com.mimod.world.MobProgression;
import com.mimod.world.PersonalLoot;
import com.mimod.world.PlayerHome;
import com.mimod.world.QualityOfLife;
import com.mimod.world.RandomDungeons;
import com.mimod.world.Seasons;
import com.mimod.world.Shapes;
import com.mimod.world.StrangeCaves;
import com.mimod.world.StructureNights;
import com.mimod.world.Underground;
import com.mimod.world.VillagePieces;
import com.mimod.world.VillageSiege;
import com.mimod.world.Waves;
import com.mimod.world.Weather;
import com.mimod.world.Woods;
import com.mimod.world.WorldEvents;
import com.mojang.authlib.GameProfile;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.ConnectingBlock;
import net.minecraft.block.CropBlock;
import net.minecraft.block.FarmlandBlock;
import net.minecraft.block.LeavesBlock;
import net.minecraft.block.LightBlock;
import net.minecraft.block.SaplingBlock;
import net.minecraft.block.SnowBlock;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.block.entity.LootableContainerBlockEntity;
import net.minecraft.block.enums.BedPart;
import net.minecraft.block.enums.SlabType;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.AttributeModifierSlot;
import net.minecraft.component.type.AttributeModifiersComponent;
import net.minecraft.component.type.ContainerComponent;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.AreaEffectCloudEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.SpawnRestriction;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.passive.CowEntity;
import net.minecraft.entity.passive.PigEntity;
import net.minecraft.entity.passive.TraderLlamaEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.DragonFireballEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.inventory.StackReference;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.item.Items;
import net.minecraft.loot.LootTable;
import net.minecraft.loot.context.LootContextParameterSet;
import net.minecraft.loot.context.LootContextParameters;
import net.minecraft.loot.context.LootContextTypes;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.ClientConnection;
import net.minecraft.network.NetworkSide;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.potion.Potion;
import net.minecraft.potion.Potions;
import net.minecraft.recipe.RecipeEntry;
import net.minecraft.recipe.RecipeType;
import net.minecraft.recipe.SmithingTransformRecipe;
import net.minecraft.recipe.input.SmithingRecipeInput;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.BiomeTags;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.EnchantmentTags;
import net.minecraft.registry.tag.EntityTypeTags;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.registry.tag.PointOfInterestTypeTags;
import net.minecraft.screen.AnvilScreenHandler;
import net.minecraft.screen.ScreenHandlerContext;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.server.network.ConnectedClientData;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.test.GameTest;
import net.minecraft.test.GameTestException;
import net.minecraft.test.TestContext;
import net.minecraft.text.TextColor;
import net.minecraft.text.TranslatableTextContent;
import net.minecraft.util.ClickType;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.GlobalPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.village.TradeOffer;
import net.minecraft.village.TradeOfferList;
import net.minecraft.village.TradeOffers;
import net.minecraft.village.TradedItem;
import net.minecraft.village.VillagerProfession;
import net.minecraft.world.Difficulty;
import net.minecraft.world.GameMode;
import net.minecraft.world.Heightmap;
import net.minecraft.world.StructureSpawns;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeKeys;
import net.minecraft.world.biome.source.MultiNoiseBiomeSourceParameterList;
import net.minecraft.world.biome.source.MultiNoiseBiomeSourceParameterLists;
import net.minecraft.world.gen.WorldPresets;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.minecraft.world.gen.chunk.NoiseChunkGenerator;
import net.minecraft.world.gen.chunk.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.gen.chunk.placement.StructurePlacementCalculator;
import net.minecraft.world.gen.feature.util.PlacedFeatureIndexer;
import net.minecraft.world.gen.noise.NoiseConfig;
import net.minecraft.world.poi.PointOfInterestTypes;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import java.util.function.ToDoubleFunction;
import java.util.function.ToIntFunction;
import java.util.stream.IntStream;
import java.util.stream.StreamSupport;

import static com.mimod.DragonRealmMod.id;

public class ModGameTests implements FabricGameTest {
    static {
        MobProgression.automatic = false;
    }

    // ------------------------------------------------------------------ portales

    /** Construye un marco vertical (eje X) de 4 x 5 con interior 2 x 3; devuelve la posición relativa del bloque inferior. */
    private static BlockPos buildFrame(TestContext ctx, Block frame) {
        for (int x = 0; x <= 3; x++) {
            for (int y = 1; y <= 5; y++) {
                boolean interior = x >= 1 && x <= 2 && y >= 2 && y <= 4;
                ctx.setBlockState(new BlockPos(x, y, 1), interior ? Blocks.AIR : frame);
            }
        }
        return new BlockPos(1, 1, 1);
    }

    private static void assertInteriorIs(TestContext ctx, Block block) {
        for (int x = 1; x <= 2; x++) for (int y = 2; y <= 4; y++) ctx.expectBlock(block, new BlockPos(x, y, 1));
    }

    private static void ignite(TestContext ctx, PortalLink link, BlockPos relFrame, boolean expected) {
        boolean lit = link.tryIgnite(ctx.getWorld(), ctx.getAbsolutePos(relFrame), Direction.UP);
        ctx.assertTrue(lit == expected, "tryIgnite devolvió " + lit + ", se esperaba " + expected);
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void voidPortalLightsWithCryingObsidianFrame(TestContext ctx) {
        BlockPos bottom = buildFrame(ctx, ModBlocks.DRACONIC_OBSIDIAN);
        ignite(ctx, ModPortals.VOID_LANDS, bottom, true);
        assertInteriorIs(ctx, ModBlocks.VOID_PORTAL);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void dragonPortalLightsWithEndStoneFrame(TestContext ctx) {
        BlockPos bottom = buildFrame(ctx, Blocks.END_STONE);
        ignite(ctx, ModPortals.DRAGON_REALM, bottom, true);
        assertInteriorIs(ctx, ModBlocks.DRAGON_PORTAL);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void portalDoesNotLightWithWrongFrameOrGap(TestContext ctx) {
        BlockPos bottom = buildFrame(ctx, ModBlocks.DRACONIC_OBSIDIAN);
        ignite(ctx, ModPortals.DRAGON_REALM, bottom, false); // marco de otro portal
        ctx.setBlockState(new BlockPos(3, 3, 1), Blocks.AIR); // hueco en el marco
        ignite(ctx, ModPortals.VOID_LANDS, bottom, false);
        assertInteriorIs(ctx, Blocks.AIR);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void portalCollapsesWhenFrameBreaks(TestContext ctx) {
        BlockPos bottom = buildFrame(ctx, ModBlocks.DRACONIC_OBSIDIAN);
        ignite(ctx, ModPortals.VOID_LANDS, bottom, true);
        ctx.setBlockState(new BlockPos(0, 3, 1), Blocks.AIR);
        ctx.runAtTick(2, () -> {
            assertInteriorIs(ctx, Blocks.AIR);
            ctx.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 600)
    public void portalTeleportsEntityToVoidLandsHub(TestContext ctx) {
        BlockPos bottom = buildFrame(ctx, ModBlocks.DRACONIC_OBSIDIAN);
        ignite(ctx, ModPortals.VOID_LANDS, bottom, true);
        PigEntity pig = ctx.spawnEntity(EntityType.PIG, new BlockPos(1, 2, 1));
        ServerWorld voidLands = ctx.getWorld().getServer().getWorld(DragonRealmMod.VOID_LANDS);
        ctx.assertTrue(voidLands != null, "No existe la dimensión mimod:void_lands");
        ctx.addInstantFinalTask(() -> {
            ctx.assertTrue(pig.isRemoved(), "El cerdo sigue en el overworld");
            RealmState state = RealmState.get(ctx.getWorld().getServer());
            int y = state.getHubY(DragonRealmMod.VOID_LANDS);
            ctx.assertTrue(voidLands.getBlockState(new BlockPos(0, y, 4)).isOf(ModBlocks.VOID_PORTAL), "Falta el portal de vuelta en el hub");
            ctx.assertTrue(voidLands.getBlockState(new BlockPos(0, y - 1, 0)).isOf(ModBlocks.VOID_STONE_BRICKS), "Falta el suelo del hub");
            List<PigEntity> arrived = voidLands.getEntitiesByType(EntityType.PIG, new Box(new BlockPos(0, y, 0)).expand(4), p -> true);
            ctx.assertTrue(!arrived.isEmpty(), "El cerdo no llegó al hub de las Tierras del Vacío");
        });
    }

    // ------------------------------------------------------------------ dimensión

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 400)
    public void voidLandsHasThreeBiomesAndOwnBlocks(TestContext ctx) {
        ServerWorld world = ctx.getWorld().getServer().getWorld(DragonRealmMod.VOID_LANDS);
        ctx.assertTrue(world != null, "No existe la dimensión mimod:void_lands");

        Set<String> expected = Set.of("mimod:void_forest", "mimod:ashen_wastes", "mimod:crystal_fields");
        Set<String> actual = new HashSet<>();
        world.getChunkManager().getChunkGenerator().getBiomeSource().getBiomes()
                .forEach(b -> actual.add(b.getKey().orElseThrow().getValue().toString()));
        ctx.assertTrue(actual.equals(expected), "Biomas: " + actual);

        for (String id : expected) {
            RegistryKey<Biome> key = RegistryKey.of(RegistryKeys.BIOME, Identifier.of(id));
            var found = world.locateBiome(b -> b.matchesKey(key), BlockPos.ORIGIN, 4000, 32, 64);
            ctx.assertTrue(found != null, "No se encuentra el bioma " + id + " en 4000 bloques");
        }

        // La superficie de un chunk generado solo usa bloques del mod (o aire/roca madre).
        world.getChunk(0, 0);
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                int top = world.getTopY(Heightmap.Type.WORLD_SURFACE, x, z) - 1;
                Identifier id = Registries.BLOCK.getId(world.getBlockState(new BlockPos(x, top, z)).getBlock());
                ctx.assertTrue(id.getNamespace().equals("mimod") || Set.of("bedrock", "chest", "ladder", "spawner").contains(id.getPath()),
                        "Bloque vanilla en la superficie: " + id + " en " + x + "," + top + "," + z);
            }
        }
        ctx.complete();
    }

    // ------------------------------------------------------------------ criaturas

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 100)
    public void allModCreaturesSpawnAndSurvive(TestContext ctx) {
        List<EntityType<? extends MobEntity>> types = List.of(ModEntities.DRAGON_KNIGHT, ModEntities.VOID_SORCERER,
                ModEntities.VOID_WYVERN, ModEntities.VOID_TITAN, ModEntities.VOID_WATCHER, ModEntities.ABYSSAL_DRAGON,
                ModEntities.VOID_CROSSBOWMAN, ModEntities.CRYSTAL_STALKER, ModEntities.LOST_MINER, ModEntities.MINE_WEAVER,
                ModEntities.SHAFT_WRAITH, ModEntities.ORE_SLIME, ModEntities.VOID_BISON, ModEntities.ASH_FOWL, ModEntities.CRYSTAL_HARE,
                ModEntities.SCULK_STALKER, ModEntities.SCULK_BRUTE, ModEntities.SCULK_MITE, ModEntities.DEEP_CRAWLER,
                ModEntities.ECHO_WRAITH, ModEntities.ECHO_ARCHER);
        List<MobEntity> mobs = types.stream().map(t -> (MobEntity) ctx.spawnMob(t, new BlockPos(2, 2, 2))).toList();
        ctx.runAtTick(60, () -> {
            for (MobEntity mob : mobs) ctx.assertTrue(mob.isAlive(), mob.getType() + " murió o desapareció");
            ctx.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void faunaBreedsItsOwnSpecies(TestContext ctx) {
        ServerWorld world = ctx.getWorld();
        VoidBisonEntity bison = ModEntities.VOID_BISON.create(world);
        CrystalHareEntity hare = ModEntities.CRYSTAL_HARE.create(world);
        ctx.assertTrue(bison.createChild(world, bison) instanceof VoidBisonEntity, "La cría de bisonte no es un bisonte");
        ctx.assertTrue(hare.createChild(world, hare) instanceof CrystalHareEntity, "La cría de liebre no es una liebre");
        ctx.assertTrue(ModEntities.ASH_FOWL.create(world).createChild(world, null).getType() == ModEntities.ASH_FOWL, "La cría de ave no es un ave");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 600)
    public void killingActiveBossAdvancesProgression(TestContext ctx) {
        var server = ctx.getWorld().getServer();
        ServerWorld world = server.getWorld(DragonRealmMod.VOID_LANDS);
        RealmState state = RealmState.get(server);
        int stageBefore = state.getStage();
        state.setStage(RealmState.STAGE_KNIGHT);

        var knight = ModEntities.DRAGON_KNIGHT.create(world);
        world.setChunkForced(0, 0, true); // para que el caballero haga su animación de muerte
        knight.refreshPositionAndAngles(0.5, world.getTopY(Heightmap.Type.MOTION_BLOCKING, 0, 0) + 1, 0.5, 0, 0);
        world.spawnEntity(knight);
        state.setActiveBoss(knight.getUuid(), world.getTime());
        knight.kill();
        // Si el chunk del Vacío no llega a procesar entidades a tiempo, la animación de muerte no termina: se retira como muerto.
        ctx.runAtTick(100, () -> {
            if (knight.isRemoved()) return;
            knight.remove(Entity.RemovalReason.KILLED);
            if (state.getActiveBoss() != null) ServerEntityEvents.ENTITY_UNLOAD.invoker().onUnload(knight, world);
        });

        // En un mundo nuevo el chunk tarda en estar listo para procesar entidades: se reintenta cada tick.
        ctx.addInstantFinalTask(() -> {
            ctx.assertTrue(state.getStage() == RealmState.STAGE_SORCERER, "Etapa tras matar al caballero: " + state.getStage());
            ctx.assertTrue(state.getActiveBoss() == null, "El jefe sigue marcado como activo");
            state.setStage(stageBefore);
            world.setChunkForced(0, 0, false);
        });
    }

    // ------------------------------------------------------------------ equipo

    private static final List<Item> VOID_SET = List.of(ModItems.VOID_ARMOR.get(0), ModItems.VOID_ARMOR.get(1), ModItems.VOID_ARMOR.get(2), ModItems.VOID_ARMOR.get(3));
    private static final List<Item> WARDEN_SET = List.of(ModItems.WARDEN_ARMOR.get(0), ModItems.WARDEN_ARMOR.get(1), ModItems.WARDEN_ARMOR.get(2), ModItems.WARDEN_ARMOR.get(3));
    private static final List<Item> WITHER_SET = List.of(ModItems.WITHER_ARMOR.get(0), ModItems.WITHER_ARMOR.get(1), ModItems.WITHER_ARMOR.get(2), ModItems.WITHER_ARMOR.get(3));
    private static final EquipmentSlot[] ARMOR_SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private static ZombieEntity armoredZombie(TestContext ctx, List<Item> armor) {
        ZombieEntity zombie = ctx.spawnEntity(EntityType.ZOMBIE, new BlockPos(1, 2, 1));
        for (int i = 0; i < armor.size(); i++) zombie.equipStack(ARMOR_SLOTS[i], new ItemStack(armor.get(i)));
        return zombie;
    }

    private static float healthLost(TestContext ctx, List<Item> armor, EntityType<? extends LivingEntity> attackerType) {
        ZombieEntity target = armoredZombie(ctx, armor);
        LivingEntity attacker = (LivingEntity) attackerType.create(ctx.getWorld());
        float before = target.getHealth();
        target.damage(ctx.getWorld().getDamageSources().mobAttack(attacker), 10.0F);
        return before - target.getHealth();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void voidArmorReducesOnlyModEnemyDamage(TestContext ctx) {
        float fromKnight = healthLost(ctx, VOID_SET, ModEntities.DRAGON_KNIGHT);
        float fromZombie = healthLost(ctx, VOID_SET, EntityType.ZOMBIE);
        float knightNoArmor = healthLost(ctx, List.of(), ModEntities.DRAGON_KNIGHT);
        float zombieNoArmor = healthLost(ctx, List.of(), EntityType.ZOMBIE);
        ctx.assertTrue(Math.abs(fromKnight - fromZombie * 0.6F) < 0.01F,
                "Con armadura: caballero " + fromKnight + " vs zombi " + fromZombie + " (esperado 60 %)");
        ctx.assertTrue(Math.abs(knightNoArmor - zombieNoArmor) < 0.01F, "Sin armadura el daño debe ser igual");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void voidGearSitsBetweenDiamondAndNetherite(TestContext ctx) {
        ctx.assertTrue(attack(ModItems.VOID_SWORD) > attack(Items.DIAMOND_SWORD)
                && attack(ModItems.VOID_SWORD) < attack(Items.NETHERITE_SWORD), "Daño de la espada del vacío");
        ctx.assertTrue(attack(ModItems.WITHER_SWORD) == 7.0, "Daño de la espada del Wither: " + attack(ModItems.WITHER_SWORD));
        ctx.assertTrue(attack(ModItems.DRAGON_SWORD) == 9.0, "Daño de la espada del dragón: " + attack(ModItems.DRAGON_SWORD));
        int voidDurability = new ItemStack(ModItems.VOID_ARMOR.get(1)).getMaxDamage();
        ctx.assertTrue(voidDurability > new ItemStack(Items.DIAMOND_CHESTPLATE).getMaxDamage()
                && voidDurability < new ItemStack(Items.NETHERITE_CHESTPLATE).getMaxDamage(), "Durabilidad de la pechera");
        ctx.complete();
    }

    private static float hitWith(TestContext ctx, EntityType<? extends LivingEntity> targetType, Item weapon) {
        LivingEntity target = ctx.spawnEntity(targetType, new BlockPos(1, 2, 1));
        ZombieEntity attacker = EntityType.ZOMBIE.create(ctx.getWorld());
        attacker.equipStack(EquipmentSlot.MAINHAND, new ItemStack(weapon));
        float before = target.getHealth();
        target.damage(ctx.getWorld().getDamageSources().mobAttack(attacker), 10.0F);
        return before - target.getHealth();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void dragonSwordHitsRealmEnemiesHarder(TestContext ctx) {
        float knight = hitWith(ctx, ModEntities.DRAGON_KNIGHT, ModItems.DRAGON_SWORD);
        float knightPlain = hitWith(ctx, ModEntities.DRAGON_KNIGHT, ModItems.WITHER_SWORD);
        float zombie = hitWith(ctx, EntityType.ZOMBIE, ModItems.DRAGON_SWORD);
        float zombiePlain = hitWith(ctx, EntityType.ZOMBIE, ModItems.WITHER_SWORD);
        ctx.assertTrue(knightPlain > 0 && Math.abs(knight - knightPlain * 1.3F) < 0.01F,
                "Caballero: " + knight + " vs " + knightPlain + " (esperado +30 %)");
        ctx.assertTrue(Math.abs(zombie - zombiePlain) < 0.01F, "Sin bonus contra mobs normales: " + zombie + " vs " + zombiePlain);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void enderDragonDropsOneHeart(TestContext ctx) {
        // Si hay un jugador cerca (otra prueba en paralelo), el corazón va a su inventario.
        IntSupplier inPlayers = () -> ctx.getWorld().getPlayers().stream()
                .mapToInt(p -> p.getInventory().count(ModItems.DRAGON_HEART)).sum();
        int before = inPlayers.getAsInt();
        var dragon = ctx.spawnEntity(EntityType.ENDER_DRAGON, new BlockPos(1, 2, 1));
        dragon.remove(Entity.RemovalReason.KILLED);
        int hearts = ctx.getWorld().getEntitiesByClass(ItemEntity.class,
                        new Box(ctx.getAbsolutePos(BlockPos.ORIGIN)).expand(16), e -> e.getStack().isOf(ModItems.DRAGON_HEART))
                .stream().mapToInt(e -> e.getStack().getCount()).sum() + inPlayers.getAsInt() - before;
        ctx.assertTrue(hearts == 1, "Corazones soltados: " + hearts);
        ctx.complete();
    }

    /**
     * Jugador de prueba en supervivencia, encima de (1, y, 1) mirando hacia abajo. El de vanilla
     * (createMockCreativeServerPlayerInWorld) siempre dice ser creativo. Hay que quitarlo con {@link #removePlayer}.
     */
    private static ServerPlayerEntity survivalPlayer(TestContext ctx, double y) {
        ServerWorld world = ctx.getWorld();
        var data = ConnectedClientData.createDefault(new GameProfile(UUID.randomUUID(), "test-survival-player"), false);
        ServerPlayerEntity player = new ServerPlayerEntity(world.getServer(), world, data.gameProfile(), data.syncedOptions());
        ClientConnection connection = new ClientConnection(NetworkSide.SERVERBOUND);
        new EmbeddedChannel(connection);
        world.getServer().getPlayerManager().onPlayerConnect(connection, player, data);
        player.changeGameMode(GameMode.SURVIVAL);
        Vec3d pos = ctx.getAbsolute(new Vec3d(1.5, y, 1.5));
        player.teleport(world, pos.x, pos.y, pos.z, 0, 90);
        return player;
    }

    private static void removePlayer(TestContext ctx, ServerPlayerEntity player) {
        ctx.getWorld().getServer().getPlayerManager().remove(player);
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void hammerBreaks3x3UnlessSneaking(TestContext ctx) {
        for (int x = 0; x < 3; x++) for (int z = 0; z < 3; z++) {
            ctx.setBlockState(new BlockPos(x, 1, z), Blocks.STONE);
            ctx.setBlockState(new BlockPos(x, 0, z), Blocks.STONE);
        }
        ctx.setBlockState(new BlockPos(0, 1, 0), Blocks.DIRT);  // no es de pico: no se rompe
        var player = survivalPlayer(ctx, 3.0);
        player.setStackInHand(Hand.MAIN_HAND, new ItemStack(ModItems.HAMMERS.get(2))); // hierro
        player.interactionManager.tryBreakBlock(ctx.getAbsolutePos(new BlockPos(1, 1, 1)));
        int broken = 0;
        for (int x = 0; x < 3; x++) for (int z = 0; z < 3; z++) if (ctx.getBlockState(new BlockPos(x, 1, z)).isAir()) broken++;
        ctx.assertTrue(broken == 8 && ctx.getBlockState(new BlockPos(0, 1, 0)).isOf(Blocks.DIRT), "Bloques rotos con el mazo: " + broken);
        ctx.assertTrue(player.getMainHandStack().getDamage() == 8, "Desgaste del mazo: " + player.getMainHandStack().getDamage());

        player.setSneaking(true);
        player.interactionManager.tryBreakBlock(ctx.getAbsolutePos(new BlockPos(1, 0, 1)));
        ctx.assertTrue(ctx.getBlockState(new BlockPos(1, 0, 1)).isAir() && ctx.getBlockState(new BlockPos(0, 0, 1)).isOf(Blocks.STONE),
                "Agachado solo debe romper 1 bloque");
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void bigHammersMineWiderAndDeeperAndShowDurability(TestContext ctx) {
        ctx.assertTrue(ModItems.BIG_HAMMERS.size() == 48, "Mazos grandes: " + ModItems.BIG_HAMMERS.size());
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) for (int y = 0; y < 2; y++) ctx.setBlockState(new BlockPos(x, y, z), Blocks.STONE);
        var player = survivalPlayer(ctx, 3.0);
        var eye = ctx.getAbsolute(new Vec3d(2.5, 3.0, 2.5));
        player.teleport(ctx.getWorld(), eye.x, eye.y, eye.z, 0, 90);
        Item reinforced = Registries.ITEM.get(id("reinforced_iron_hammer"));
        player.setStackInHand(Hand.MAIN_HAND, new ItemStack(reinforced));
        player.interactionManager.tryBreakBlock(ctx.getAbsolutePos(new BlockPos(2, 1, 2)));
        int broken = 0;
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) if (ctx.getBlockState(new BlockPos(x, 1, z)).isAir()) broken++;
        ctx.assertTrue(broken == 25 && ctx.getBlockState(new BlockPos(2, 0, 2)).isOf(Blocks.STONE), "Mazo reforzado (5x5): " + broken);

        for (int x = 1; x < 4; x++) for (int z = 1; z < 4; z++) for (int y = 1; y < 4; y++) ctx.setBlockState(new BlockPos(x, y, z), Blocks.STONE);
        eye = ctx.getAbsolute(new Vec3d(2.5, 5.0, 2.5));
        player.teleport(ctx.getWorld(), eye.x, eye.y, eye.z, 0, 90);
        Item impact = Registries.ITEM.get(id("impact_iron_hammer"));
        player.setStackInHand(Hand.MAIN_HAND, new ItemStack(impact));
        player.interactionManager.tryBreakBlock(ctx.getAbsolutePos(new BlockPos(2, 3, 2)));
        broken = 0;
        for (int x = 1; x < 4; x++) for (int z = 1; z < 4; z++) for (int y = 1; y < 4; y++) if (ctx.getBlockState(new BlockPos(x, y, z)).isAir()) broken++;
        ctx.assertTrue(broken == 27 && ctx.getBlockState(new BlockPos(2, 0, 2)).isOf(Blocks.STONE), "Mazo de impacto (3x3x3): " + broken);
        removePlayer(ctx, player);

        ItemStack worn = new ItemStack(impact);
        ctx.assertTrue(Durability.state(worn).equals("pristine") && !Durability.low(worn), "Mazo nuevo");
        worn.setDamage(worn.getMaxDamage() * 95 / 100);
        ctx.assertTrue(Durability.state(worn).equals("nearly_broken") && Durability.low(worn), "Mazo gastado");
        for (var mode : Durability.Mode.values()) {
            ctx.assertTrue((Durability.line(worn, mode) == null) == (mode == Durability.Mode.OFF), "Línea " + mode);
        }
        ctx.assertTrue(Durability.line(new ItemStack(Items.DIRT), Durability.Mode.BAR) == null, "La tierra no se gasta");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void hammersExistForEveryMaterial(TestContext ctx) {
        ctx.assertTrue(ModItems.HAMMERS.size() == 16, "Mazos: " + ModItems.HAMMERS.size());
        var recipes = ctx.getWorld().getRecipeManager();
        for (Item hammer : Iterables.concat(ModItems.HAMMERS, ModItems.BIG_HAMMERS, ModItems.HAMMER_CORES)) {
            ctx.assertTrue(recipes.get(Registries.ITEM.getId(hammer)).isPresent(), "Falta la receta de " + hammer);
        }
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 100)
    public void watcherGazeAppliesFatigueAndSlowness(TestContext ctx) {
        var watcher = ctx.spawnMob(ModEntities.VOID_WATCHER, new BlockPos(1, 2, 4));
        var player = survivalPlayer(ctx, 2.0);
        player.setPitch(0);
        ctx.addInstantFinalTask(() -> {
            var fatigue = player.getStatusEffect(StatusEffects.MINING_FATIGUE);
            var slowness = player.getStatusEffect(StatusEffects.SLOWNESS);
            ctx.assertTrue(fatigue != null && fatigue.getDuration() > 20 * 25 && fatigue.getAmplifier() == 0, "Fatiga minera: " + fatigue);
            ctx.assertTrue(slowness != null && slowness.getDuration() <= 20 * 10 && slowness.getAmplifier() == 0, "Lentitud I: " + slowness);
            ctx.assertTrue(watcher.isAlive(), "El vigía murió");
            removePlayer(ctx, player);
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void crossbowmenNeverDropTheirCrossbow(TestContext ctx) {
        ServerWorld world = ctx.getWorld();
        int enchanted = 0, total = 40;
        for (int i = 0; i < total; i++) {
            var type = i % 2 == 0 ? ModEntities.VOID_CROSSBOWMAN : ModEntities.CRYSTAL_STALKER;
            var mob = ctx.spawnMob(type, new BlockPos(1, 2, 1));
            mob.initialize(world, world.getLocalDifficulty(mob.getBlockPos()), SpawnReason.NATURAL, null);
            ItemStack weapon = mob.getMainHandStack();
            ctx.assertTrue(weapon.isOf(Items.CROSSBOW), type + " sin ballesta: " + weapon);
            if (weapon.hasEnchantments()) enchanted++;
            mob.kill();
        }
        ctx.assertTrue(enchanted > 2 && enchanted < 30, "Ballestas encantadas: " + enchanted + "/" + total);
        ItemStack stalkerArrow = ModEntities.CRYSTAL_STALKER.create(world).getProjectileType(new ItemStack(Items.CROSSBOW));
        ctx.assertTrue(stalkerArrow.isOf(Items.TIPPED_ARROW), "El acechador debe disparar flechas de veneno: " + stalkerArrow);
        ctx.runAtTick(2, () -> {
            var drops = world.getEntitiesByClass(ItemEntity.class,
                    new Box(ctx.getAbsolutePos(BlockPos.ORIGIN)).expand(8), e -> e.getStack().isOf(Items.CROSSBOW));
            ctx.assertTrue(drops.isEmpty(), "Soltaron " + drops.size() + " ballestas");
            ctx.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void mineMobsOnlySpawnInsideMineshafts(TestContext ctx) {
        ServerWorld world = ctx.getWorld();
        BlockPos pos = ctx.getAbsolutePos(new BlockPos(1, 1, 1));
        for (var type : List.of(ModEntities.LOST_MINER, ModEntities.MINE_WEAVER, ModEntities.SHAFT_WRAITH, ModEntities.ORE_SLIME)) {
            ctx.assertTrue(!SpawnRestriction.canSpawn(type, world, SpawnReason.NATURAL, pos, world.random),
                    type + " puede aparecer fuera de una mina");
            ctx.assertTrue(world.getBiome(pos).value().getSpawnSettings().getSpawnEntries(SpawnGroup.MONSTER)
                    .getEntries().stream().anyMatch(e -> e.type == type), type + " no está en los biomas del mundo normal");
        }
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void wardenDropsExactlyOneIngot(TestContext ctx) {
        for (int i = 0; i < 20; i++) {
            int ingots = loot(ctx, EntityType.WARDEN).stream().filter(s -> s.isOf(ModItems.WARDEN_INGOT)).mapToInt(ItemStack::getCount).sum();
            ctx.assertTrue(ingots == 1, "Lingotes del Warden: " + ingots);
        }
        ctx.assertTrue(attack(ModItems.WARDEN_SWORD) == 10.0, "Daño de la espada del Warden: " + attack(ModItems.WARDEN_SWORD));
        var recipes = ctx.getWorld().getRecipeManager();
        for (String piece : List.of("helmet", "chestplate", "leggings", "boots", "sword")) {
            ctx.assertTrue(recipes.get(id("warden_" + piece)).isPresent(), "Falta la receta warden_" + piece);
        }
        ctx.complete();
    }

    /**
     * El servidor de pruebas crea el mundo con las estructuras desactivadas, así que no se puede usar /locate:
     * se comprueba que cada estructura tiene plantilla, colocación en las Tierras del Vacío y que en su
     * chunk de inicio de la región (0, 0) se genera con los biomas reales.
     */
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void structuresGenerateInTheirDimensions(TestContext ctx) {
        var server = ctx.getWorld().getServer();
        assertStructureGenerates(ctx, server.getWorld(DragonRealmMod.VOID_LANDS), "void_ruins");
        assertStructureGenerates(ctx, server.getWorld(DragonRealmMod.VOID_LANDS), "void_watchtower");
        assertStructureGenerates(ctx, server.getWorld(DragonRealmMod.VOID_LANDS), "void_fortress");
        assertStructureGenerates(ctx, server.getWorld(DragonRealmMod.DRAGON_REALM), "dragon_citadel");
        assertStructureGenerates(ctx, server.getWorld(DragonRealmMod.SCULK_ABYSS), "sculk_cathedral");
        // El mundo de las pruebas es plano y sin estructuras: se usa el generador del mundo normal por defecto.
        var registries = server.getRegistryManager();
        var overworld = registries.get(RegistryKeys.WORLD_PRESET).getOrThrow(WorldPresets.DEFAULT).getOverworld().orElseThrow();
        var generator = overworld.chunkGenerator();
        var noise = NoiseConfig.create(((NoiseChunkGenerator) generator).getSettings().value(),
                registries.getWrapperOrThrow(RegistryKeys.NOISE_PARAMETERS), 12345L);
        var calculator = generator.createStructurePlacementCalculator(registries.getWrapperOrThrow(RegistryKeys.STRUCTURE_SET), noise, 12345L);
        for (String name : List.of("traveler_camp", "stone_ruin", "abandoned_cabin")) {
            assertStructureGenerates(ctx, server.getOverworld(), name, generator, noise, calculator, 12345L);
        }
        // La ciudadela no sale en el End vanilla (el Reino del Dragón tiene su propio bioma).
        var citadel = server.getOverworld().getRegistryManager().get(RegistryKeys.STRUCTURE).getEntry(
                RegistryKey.of(RegistryKeys.STRUCTURE, id("dragon_citadel"))).orElseThrow();
        ctx.assertTrue(server.getWorld(World.END).getChunkManager().getStructurePlacementCalculator().getPlacements(citadel).isEmpty(),
                "La ciudadela no debe generarse en el End");
        ctx.complete();
    }

    /** La estructura tiene plantilla y algún inicio válido en las primeras regiones de su dimensión. */
    private static void assertStructureGenerates(TestContext ctx, ServerWorld world, String name) {
        var chunkManager = world.getChunkManager();
        assertStructureGenerates(ctx, world, name, chunkManager.getChunkGenerator(), chunkManager.getNoiseConfig(),
                chunkManager.getStructurePlacementCalculator(), world.getSeed());
    }

    private static void assertStructureGenerates(TestContext ctx, ServerWorld world, String name, ChunkGenerator generator,
                                                 NoiseConfig noise,
                                                 StructurePlacementCalculator calculator, long seed) {
        var structures = world.getRegistryManager().get(RegistryKeys.STRUCTURE);
        Identifier id = id(name);
        ctx.assertTrue(world.getStructureTemplateManager().getTemplate(id).isPresent(), "Falta la plantilla " + id);
        var entry = structures.getEntry(RegistryKey.of(RegistryKeys.STRUCTURE, id)).orElseThrow();
        var placements = calculator.getPlacements(entry);
        ctx.assertTrue(placements.size() == 1, "Sin colocación en " + world.getRegistryKey().getValue() + ": " + id);
        var placement = (RandomSpreadStructurePlacement) placements.get(0);
        for (int rx = -4; rx <= 4; rx++) {
            for (int rz = -4; rz <= 4; rz++) {
                var startChunk = placement.getStartChunk(calculator.getStructureSeed(), rx, rz);
                var start = entry.value().createStructureStart(world.getRegistryManager(), generator, generator.getBiomeSource(),
                        noise, world.getStructureTemplateManager(), seed, startChunk, 0,
                        world, b -> entry.value().getValidBiomes().contains(b));
                if (start.hasChildren()) return;
            }
        }
        throw new GameTestException(id + " no se genera en ninguna de las 81 regiones probadas");
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void chestArmorIsRarerTheBetterItIs(TestContext ctx) {
        ServerWorld world = ctx.getWorld();
        var table = world.getServer().getReloadableRegistries().getLootTable(
                RegistryKey.of(RegistryKeys.LOOT_TABLE, id("chests/void_ruins")));
        var params = new LootContextParameterSet.Builder(world)
                .add(LootContextParameters.ORIGIN, Vec3d.ZERO).build(LootContextTypes.CHEST);
        Map<String, Integer> counts = new HashMap<>();
        for (int i = 0; i < 3000; i++) {
            for (ItemStack stack : table.generateLoot(params)) {
                String path = Registries.ITEM.getId(stack.getItem()).getPath();
                if (stack.getItem() instanceof ArmorItem) counts.merge(path.substring(0, path.indexOf('_')), 1, Integer::sum);
            }
        }
        List<String> order = List.of("leather", "chainmail", "iron", "golden", "diamond", "void", "netherite");
        for (int i = 1; i < order.size(); i++) {
            ctx.assertTrue(counts.getOrDefault(order.get(i - 1), 0) > counts.getOrDefault(order.get(i), 0), "Rareza de armaduras: " + counts);
        }
        ctx.assertTrue(counts.getOrDefault("netherite", 0) > 0, "Nunca sale netherita: " + counts);
        ctx.complete();
    }

    private static double attack(Item item) {
        // Daño base del jugador (1) + modificadores de daño de ataque del objeto.
        return 1.0 + item.getComponents().getOrDefault(DataComponentTypes.ATTRIBUTE_MODIFIERS,
                        AttributeModifiersComponent.DEFAULT).modifiers().stream()
                .filter(e -> e.attribute().equals(EntityAttributes.GENERIC_ATTACK_DAMAGE))
                .mapToDouble(e -> e.modifier().value()).sum();
    }

    private static List<ItemStack> loot(TestContext ctx, EntityType<?> type) {
        ServerWorld world = ctx.getWorld();
        var entity = type.create(world);
        entity.refreshPositionAndAngles(ctx.getAbsolutePos(BlockPos.ORIGIN), 0, 0);
        DamageSource source = world.getDamageSources().generic();
        var params = new LootContextParameterSet.Builder(world)
                .add(LootContextParameters.THIS_ENTITY, entity)
                .add(LootContextParameters.ORIGIN, entity.getPos())
                .add(LootContextParameters.DAMAGE_SOURCE, source)
                .build(LootContextTypes.ENTITY);
        return world.getServer().getReloadableRegistries().getLootTable(type.getLootTableId()).generateLoot(params);
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void bossesDropTheirMaterials(TestContext ctx) {
        ctx.assertTrue(loot(ctx, EntityType.WITHER).stream().anyMatch(s -> s.isOf(ModItems.WITHER_ESSENCE)), "El Wither no suelta esencia");
        ctx.assertTrue(loot(ctx, ModEntities.VOID_SORCERER).stream().anyMatch(s -> s.isOf(ModItems.VOID_SHARD)), "El hechicero no suelta fragmentos");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void sorcererSometimesDropsAModTotem(TestContext ctx) {
        int totems = 0, rolls = 2000;
        for (int i = 0; i < rolls; i++) {
            for (ItemStack stack : loot(ctx, ModEntities.VOID_SORCERER)) {
                ctx.assertTrue(!stack.isOf(Items.TOTEM_OF_UNDYING), "El hechicero no debe soltar el tótem normal");
                if (Totems.DEATH.contains(stack.getItem()) || Totems.PASSIVE.contains(stack.getItem())) totems++;
            }
        }
        ctx.assertTrue(totems > rolls * 0.11 && totems < rolls * 0.19, "Tótems nuevos: " + totems + " de " + rolls + " (debía ser ~15 %)");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 220)
    public void abyssalDragonFliesHigh(TestContext ctx) {
        // Se suelta por encima del techo de barreras del área de prueba; sin gravedad no cae y planea alto.
        var dragon = ctx.spawnEntity(ModEntities.ABYSSAL_DRAGON, new BlockPos(1, 14, 1));
        double ground = ctx.getAbsolutePos(BlockPos.ORIGIN).getY();
        Vec3d start = dragon.getPos();
        ctx.runAtTick(200, () -> {
            ctx.assertTrue(dragon.getY() - ground >= 11, "El dragón bajó: está a " + (dragon.getY() - ground) + " bloques del suelo");
            ctx.assertTrue(dragon.getPos().distanceTo(start) > 4, "El dragón no se movió (atascado en " + dragon.getPos() + ")");
            dragon.discard();
            ctx.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void abyssalDragonFliesStraightAndStops(TestContext ctx) {
        // Antes iba lento y, con la inercia, orbitaba su destino: «solo pasa girando». Ahora llega rápido y se para.
        var dragon = ctx.spawnEntity(ModEntities.ABYSSAL_DRAGON, new BlockPos(1, 30, 1));
        Vec3d start = dragon.getPos();
        Vec3d goal = start.add(16, 0, 0);
        double[] at40 = new double[1];
        for (int t = 1; t <= 80; t++) ctx.runAtTick(t, () -> {
            dragon.setTarget(null);
            if (dragon.getMoveControl().isMoving() || dragon.getPos().distanceTo(goal) > 2) dragon.getMoveControl().moveTo(goal.x, goal.y, goal.z, 1.1);
        });
        ctx.runAtTick(40, () -> at40[0] = dragon.getPos().distanceTo(goal));
        ctx.runAtTick(81, () -> {
            ctx.assertTrue(at40[0] < 6, "El dragón vuela demasiado lento: le faltan " + at40[0] + " bloques a los 2 s");
            ctx.assertTrue(dragon.getPos().distanceTo(goal) < 2.5, "El dragón no se para en su destino: está a " + dragon.getPos().distanceTo(goal));
            dragon.discard();
            ctx.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void recipesAreLoaded(TestContext ctx) {
        var recipes = ctx.getWorld().getRecipeManager();
        for (String name : List.of("void_sword", "void_axe", "void_pickaxe", "void_helmet", "void_chestplate",
                "void_leggings", "void_boots", "wither_sword", "void_planks", "void_stone_bricks", "dragon_sword", "draconic_obsidian",
                "wither_helmet", "wither_chestplate", "wither_leggings", "wither_boots", "refining_crystal", "quest_book", "sculk_obsidian")) {
            ctx.assertTrue(recipes.get(id(name)).isPresent(), "Falta la receta " + name);
        }
        var frame = recipes.get(id("draconic_obsidian")).orElseThrow().value()
                .getResult(ctx.getWorld().getRegistryManager());
        ctx.assertTrue(frame.isOf(ModBlocks.DRACONIC_OBSIDIAN.asItem()) && frame.getCount() == 5, "El corazón debe dar 5 bloques: " + frame);
        ctx.complete();
    }

    // ------------------------------------------------------------------ Warden y Wither

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void wardenArmorProtectsAgainstTheWarden(TestContext ctx) {
        float fromWarden = healthLost(ctx, WARDEN_SET, EntityType.WARDEN);
        float fromZombie = healthLost(ctx, WARDEN_SET, EntityType.ZOMBIE);
        ctx.assertTrue(fromZombie > 0 && Math.abs(fromWarden - fromZombie * 0.4F) < 0.01F,
                "Warden " + fromWarden + " vs zombi " + fromZombie + " (esperado 40 %)");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void wardenBootsMakeNoVibrations(TestContext ctx) {
        ctx.assertTrue(armoredZombie(ctx, List.of(ModItems.WARDEN_ARMOR.get(0))).occludeVibrationSignals() == false, "Sin botas hace ruido");
        ZombieEntity silent = armoredZombie(ctx, WARDEN_SET);
        ctx.assertTrue(silent.occludeVibrationSignals(), "Con las botas del Warden no debe generar vibraciones");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void wardenSwordHitsWardenHarder(TestContext ctx) {
        float warden = hitWith(ctx, EntityType.WARDEN, ModItems.WARDEN_SWORD);
        float wardenPlain = hitWith(ctx, EntityType.WARDEN, Items.NETHERITE_SWORD);
        float zombie = hitWith(ctx, EntityType.ZOMBIE, ModItems.WARDEN_SWORD);
        float zombiePlain = hitWith(ctx, EntityType.ZOMBIE, Items.NETHERITE_SWORD);
        ctx.assertTrue(Math.abs(warden - wardenPlain * 1.15F) < 0.01F, "Warden: " + warden + " vs " + wardenPlain + " (esperado +15 %)");
        ctx.assertTrue(Math.abs(zombie - zombiePlain) < 0.01F, "Sin bonus contra otros mobs");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void witherArmorWithersTheAttacker(TestContext ctx) {
        ZombieEntity attacker = ctx.spawnEntity(EntityType.ZOMBIE, new BlockPos(3, 2, 3));
        armoredZombie(ctx, WITHER_SET).damage(ctx.getWorld().getDamageSources().mobAttack(attacker), 4.0F);
        var effect = attacker.getStatusEffect(StatusEffects.WITHER);
        ctx.assertTrue(effect != null && effect.getDuration() <= 40 && effect.getAmplifier() == 1, "Set completo: Wither II 2 s, efecto " + effect);
        ZombieEntity other = ctx.spawnEntity(EntityType.ZOMBIE, new BlockPos(3, 2, 1));
        armoredZombie(ctx, List.of(ModItems.WITHER_ARMOR.get(0))).damage(ctx.getWorld().getDamageSources().mobAttack(other), 4.0F);
        effect = other.getStatusEffect(StatusEffects.WITHER);
        ctx.assertTrue(effect != null && effect.getAmplifier() == 0, "Una pieza: Wither I, efecto " + effect);
        ctx.complete();
    }

    // ------------------------------------------------------------------ rareza y habilidades

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void craftedGearGetsRarityAndRarityShortensCooldown(TestContext ctx) {
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.onCraftByPlayer(ctx.getWorld(), player, 1);
        ctx.assertTrue(sword.contains(CraftRarity.COMPONENT), "La espada fabricada no tiene rareza");
        SwordAbilities.set(sword, SwordAbilities.Ability.CROSS_CUT);
        ItemStack sticks = new ItemStack(Items.STICK, 4);
        sticks.onCraftByPlayer(ctx.getWorld(), player, 4);
        ctx.assertTrue(!sticks.contains(CraftRarity.COMPONENT), "Los objetos apilables no llevan rareza");

        sword.set(CraftRarity.COMPONENT, CraftRarity.COMMON.ordinal());
        int common = SwordAbilities.cooldownTicks(sword);
        sword.set(CraftRarity.COMPONENT, CraftRarity.EPIC.ordinal());
        ctx.assertTrue(CraftRarity.upgrade(sword, ctx.getWorld().random) && CraftRarity.of(sword) == CraftRarity.MYTHIC, "El cristal sube de épica a mítica");
        ctx.assertTrue(!CraftRarity.upgrade(sword, ctx.getWorld().random), "No se puede subir más allá de mítica");
        SwordAbilities.set(sword, SwordAbilities.Ability.CROSS_CUT); // refinar vuelve a tirar la habilidad
        int mythic = SwordAbilities.cooldownTicks(sword);
        ctx.assertTrue(common == 200 && mythic == 80, "Enfriamiento común " + common + ", mítico " + mythic);
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void wardenSwordSonicBoomHitsInALine(TestContext ctx) {
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        player.refreshPositionAndAngles(player.getX(), player.getY(), player.getZ(), 0, 0); // mirando al sur (+Z)
        ItemStack sword = new ItemStack(ModItems.WARDEN_SWORD);
        player.setStackInHand(Hand.MAIN_HAND, sword);
        ZombieEntity inFront = ctx.spawnEntity(EntityType.ZOMBIE, new BlockPos(1, 2, 8));
        ZombieEntity behind = ctx.spawnEntity(EntityType.ZOMBIE, new BlockPos(1, 2, 0));
        inFront.setAiDisabled(true);
        behind.setAiDisabled(true);
        SwordAbilities.activate(ctx.getWorld(), player, sword);
        ctx.assertTrue(inFront.getHealth() < inFront.getMaxHealth(), "La onda no dañó al zombi de delante");
        ctx.assertTrue(behind.getHealth() == behind.getMaxHealth(), "La onda dañó al zombi de detrás");
        ctx.assertTrue(player.getItemCooldownManager().isCoolingDown(ModItems.WARDEN_SWORD), "Sin enfriamiento");
        ctx.assertTrue(SwordAbilities.of(Items.WOODEN_SWORD) == SwordAbilities.Ability.DASH
                && SwordAbilities.of(ModItems.VOID_SWORD) == SwordAbilities.Ability.VOID_STEP, "Habilidad por material");
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 100)
    public void swordAbilitiesHaveGradesAndRollByRarity(TestContext ctx) {
        for (var grade : SwordAbilities.Grade.values()) {
            long n = Arrays.stream(SwordAbilities.Ability.values()).filter(a -> a.grade == grade).count();
            ctx.assertTrue(n >= 3, "Categoría " + grade + " con " + n + " habilidades");
        }
        // Mejor material y rareza = categoría media más alta.
        var random = ctx.getWorld().random;
        double low = 0, high = 0;
        for (int i = 0; i < 2000; i++) {
            low += SwordAbilities.rollGrade(0, CraftRarity.COMMON, random).ordinal();
            high += SwordAbilities.rollGrade(4, CraftRarity.MYTHIC, random).ordinal();
        }
        ctx.assertTrue(high / 2000 > low / 2000 + 1.5, "Media común de madera " + low / 2000 + ", mítica del mod " + high / 2000);

        // Fabricada con habilidad = lleva una tirada; refinar nunca baja de categoría.
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        for (int i = 0; i < 50; i++) {
            ItemStack sword = new ItemStack(Items.IRON_SWORD);
            sword.onCraftByPlayer(ctx.getWorld(), player, 1);
            ctx.assertTrue(sword.contains(SwordAbilities.COMPONENT) == CraftRarity.hasAbility(sword), "Tirada de habilidad al fabricar");
        }
        ItemStack best = new ItemStack(Items.IRON_SWORD);
        best.set(CraftRarity.COMPONENT, CraftRarity.COMMON.ordinal());
        SwordAbilities.set(best, SwordAbilities.Ability.TIME_STOP);
        for (int i = 0; i < 4; i++) CraftRarity.upgrade(best, random);
        ctx.assertTrue(SwordAbilities.of(best).grade == SwordAbilities.Grade.SS, "Refinar bajó la categoría");

        // Cada habilidad se lanza sin errores y pone su enfriamiento.
        ZombieEntity zombie = ctx.spawnEntity(EntityType.ZOMBIE, new BlockPos(1, 2, 4));
        zombie.setAiDisabled(true);
        ctx.runAtTick(70, () -> {
            for (var ability : SwordAbilities.Ability.values()) {
                ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
                SwordAbilities.set(sword, ability);
                player.getItemCooldownManager().remove(sword.getItem());
                zombie.setHealth(zombie.getMaxHealth());
                zombie.clearStatusEffects();
                SwordAbilities.activate(ctx.getWorld(), player, sword);
                ctx.assertTrue(player.getItemCooldownManager().isCoolingDown(sword.getItem()), ability + " sin enfriamiento");
            }
            ctx.assertTrue(zombie.hasStatusEffect(StatusEffects.SLOWNESS), "Tiempo detenido no paralizó al zombi");
            removePlayer(ctx, player);
            ctx.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 100)
    public void otherWeaponsHaveAbilitiesAndFullSetsGiveBonuses(TestContext ctx) {
        ctx.assertTrue(SwordAbilities.of(Items.IRON_AXE) == SwordAbilities.Ability.WHIRL
                && SwordAbilities.of(Items.TRIDENT) != null && SwordAbilities.of(Items.BOW) != null
                && SwordAbilities.of(Items.CROSSBOW) != null && SwordAbilities.of(Items.IRON_PICKAXE) == null,
                "Hachas, tridentes, arcos y ballestas tienen habilidad; los picos no");
        ctx.assertTrue(SwordAbilities.needsSneak(Items.BOW) && !SwordAbilities.needsSneak(Items.IRON_AXE),
                "Arcos con Mayúsculas, hachas con clic normal");
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        for (int i = 0; i < 30; i++) {
            ItemStack axe = new ItemStack(Items.DIAMOND_AXE);
            axe.onCraftByPlayer(ctx.getWorld(), player, 1);
            ctx.assertTrue(axe.contains(SwordAbilities.COMPONENT) == CraftRarity.hasAbility(axe), "El hacha fabricada no tiró habilidad");
        }
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        for (int i = 0; i < 4; i++) player.equipStack(slots[i], new ItemStack(ModItems.DRACONITE_ARMOR.get(i)));
        ctx.assertTrue(ArmorSets.bonusKey(ModItems.DRACONITE_ARMOR.get(0)) != null, "Sin texto de bonus");
        ArmorSets.tick(player, true);
        ctx.assertTrue(player.hasStatusEffect(StatusEffects.FIRE_RESISTANCE), "El set de draconita no da resistencia al fuego");
        player.clearStatusEffects();
        player.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
        ArmorSets.tick(player, true);
        ctx.assertTrue(!player.hasStatusEffect(StatusEffects.FIRE_RESISTANCE), "Con 3 piezas no hay bonus");
        removePlayer(ctx, player);
        ctx.complete();
    }

    // ------------------------------------------------------------------ gemas y encantador

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void gemsSocketByRarityAndApplyTheirEffects(TestContext ctx) {
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        ToDoubleFunction<ItemStack> damage = stack -> stack.getOrDefault(DataComponentTypes.ATTRIBUTE_MODIFIERS,
                AttributeModifiersComponent.DEFAULT).modifiers().stream()
                .filter(e -> e.attribute().equals(EntityAttributes.GENERIC_ATTACK_DAMAGE))
                .mapToDouble(e -> e.modifier().value()).sum();
        double before = damage.applyAsDouble(sword);
        ctx.assertTrue(!Gems.socket(sword, Gems.Type.SAPPHIRE), "El zafiro es de armadura");
        ctx.assertTrue(Gems.socket(sword, Gems.Type.RUBY), "El rubí no encajó");
        ctx.assertTrue(!Gems.socket(sword, Gems.Type.RUBY), "Común: solo 1 hueco");
        ctx.assertTrue(damage.applyAsDouble(sword) == before + 2, "El rubí debía sumar 2 de daño");
        ItemStack mythic = new ItemStack(Items.IRON_HELMET);
        mythic.set(CraftRarity.COMPONENT, CraftRarity.MYTHIC.ordinal());
        ctx.assertTrue(Gems.sockets(mythic) == 3, "Mítica: 3 huecos");

        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        ItemStack blood = new ItemStack(Items.IRON_SWORD);
        Gems.socket(blood, Gems.Type.BLOODSTONE);
        player.setStackInHand(Hand.MAIN_HAND, blood);
        player.setHealth(10);
        ZombieEntity zombie = ctx.spawnEntity(EntityType.ZOMBIE, new BlockPos(1, 2, 3));
        zombie.damage(ctx.getWorld().getDamageSources().playerAttack(player), 10);
        ctx.assertTrue(player.getHealth() > 10, "La piedra de sangre no curó");
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void runicEnchanterAppliesTheChosenEnchantment(TestContext ctx) {
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        var handler = new EnchanterScreenHandler(0, player.getInventory());
        handler.slots.get(0).setStack(new ItemStack(Items.DIAMOND_SWORD));
        handler.slots.get(1).setStack(new ItemStack(Items.EMERALD, 5));
        player.experienceLevel = 30;
        var options = EnchanterScreenHandler.options(handler.target(), ctx.getWorld().getRegistryManager());
        ctx.assertTrue(options.stream().noneMatch(o -> o.enchantment().isIn(EnchantmentTags.CURSE)), "Sin maldiciones");
        ctx.assertTrue(options.stream().noneMatch(o -> o.enchantment().matchesKey(Enchantments.EFFICIENCY)), "Eficiencia no va en espadas");
        int sharpness = -1;
        for (int i = 0; i < options.size(); i++) if (options.get(i).enchantment().matchesKey(Enchantments.SHARPNESS)) sharpness = i;
        ctx.assertTrue(sharpness >= 0, "Falta Afilado");
        ctx.assertTrue(handler.onButtonClick(player, sharpness), "No se aplicó");
        var entry = options.get(sharpness).enchantment();
        ctx.assertTrue(EnchantmentHelper.getLevel(entry, handler.target()) == 1, "Afilado I");
        ctx.assertTrue(player.experienceLevel == 26 && handler.payment().getCount() == 4, "Coste: 4 niveles y 1 gema");
        var after = EnchanterScreenHandler.options(handler.target(), ctx.getWorld().getRegistryManager());
        ctx.assertTrue(after.stream().noneMatch(o -> o.enchantment().matchesKey(Enchantments.SMITE)), "Castigo es incompatible con Afilado");
        sharpness = after.indexOf(after.stream().filter(o -> o.enchantment().equals(entry)).findFirst().orElseThrow());
        ctx.assertTrue(handler.onButtonClick(player, sharpness) && EnchantmentHelper.getLevel(entry, handler.target()) == 2, "Afilado II");
        player.experienceLevel = 0;
        ctx.assertTrue(!handler.onButtonClick(player, sharpness), "Sin niveles no debe encantar");
        removePlayer(ctx, player);
        ctx.complete();
    }

    // ------------------------------------------------------------------ jefes finales

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 100)
    public void finalBossesAreSummonedAndEnterPhaseTwo(TestContext ctx) {
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        BlockPos floor = ctx.getAbsolutePos(new BlockPos(2, 0, 2));
        var hit = new BlockHitResult(Vec3d.ofCenter(floor), Direction.UP, floor, false);
        ItemStack heart = new ItemStack(ModEntities.BOSS_SUMMONS.get(1));
        player.setStackInHand(Hand.MAIN_HAND, heart);
        heart.useOnBlock(new ItemUsageContext(player, Hand.MAIN_HAND, hit));
        ctx.assertTrue(heart.getCount() == 1, "El corazón de sculk no debe funcionar fuera del Abismo");
        ItemStack crown = new ItemStack(ModEntities.BOSS_SUMMONS.get(0));
        player.setStackInHand(Hand.MAIN_HAND, crown);
        crown.useOnBlock(new ItemUsageContext(player, Hand.MAIN_HAND, hit));
        ctx.assertTrue(crown.isEmpty(), "La corona no se gastó");
        var kings = ctx.getWorld().getEntitiesByType(ModEntities.CYCLOPS_KING, new Box(floor).expand(4), e -> true);
        ctx.assertTrue(kings.size() == 1, "No apareció el Rey Cíclope");
        var king = kings.get(0);
        king.setHealth(king.getMaxHealth() * 0.4F);
        for (var type : List.of(ModEntities.CYCLOPS_KING, ModEntities.SCULK_QUEEN, ModEntities.VOID_LORD)) {
            var drops = loot(ctx, type);
            ctx.assertTrue(drops.stream().anyMatch(st -> st.isOf(ModItems.REFINING_CRYSTAL)), type + " no suelta cristales");
            ctx.assertTrue(drops.stream().anyMatch(st -> Totems.DEATH.contains(st.getItem())), type + " no suelta tótem");
        }
        ctx.runAtTick(20, () -> {
            ctx.assertTrue(king.getCommandTags().contains(BossBarSupport.PHASE_TWO), "Sin segunda fase");
            ctx.assertTrue(ctx.getWorld().getEntitiesByType(ModEntities.CYCLOPS, king.getBoundingBox().expand(6), e -> true).size() >= 2,
                    "En la segunda fase debía llamar a 2 cíclopes");
            ctx.getWorld().getEntitiesByClass(MobEntity.class, king.getBoundingBox().expand(8), e -> true).forEach(Entity::discard);
            removePlayer(ctx, player);
            ctx.complete();
        });
    }

    // ------------------------------------------------------------------ mascota y montura

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void dragonPetHatchesLevelsUpAndCanBeRidden(TestContext ctx) {
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        BlockPos floor = ctx.getAbsolutePos(new BlockPos(2, 0, 2));
        ItemStack egg = new ItemStack(ModEntities.ABYSSAL_EGG);
        player.setStackInHand(Hand.MAIN_HAND, egg);
        egg.useOnBlock(new ItemUsageContext(player, Hand.MAIN_HAND,
                new BlockHitResult(Vec3d.ofCenter(floor), Direction.UP, floor, false)));
        var pets = ctx.getWorld().getEntitiesByType(ModEntities.DRAGON_PET, new Box(floor).expand(4), e -> true);
        ctx.assertTrue(pets.size() == 1 && pets.get(0).isOwner(player), "No nació una cría domesticada");
        var pet = pets.get(0);
        float smallScale = pet.getScale();
        double health = pet.getMaxHealth();
        pet.addXp(40);
        ctx.assertTrue(pet.getLevel() == 2 && pet.getMaxHealth() > health && pet.getScale() > smallScale, "No subió de nivel");
        player.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);
        pet.interactMob(player, Hand.MAIN_HAND);
        ctx.assertTrue(!player.hasVehicle(), "Una cría no se puede montar");
        pet.addXp(100000);
        ctx.assertTrue(pet.getLevel() == DragonPetEntity.MAX_LEVEL && Math.abs(pet.getScale() - 1.0F) < 0.01F, "Nivel máximo = tamaño adulto");
        pet.setSitting(false);
        pet.interactMob(player, Hand.MAIN_HAND);
        ctx.assertTrue(player.getVehicle() == pet && pet.getControllingPassenger() == player, "El dragón adulto debía poder montarse");
        player.stopRiding();
        ctx.assertTrue(loot(ctx, ModEntities.VOID_LORD).stream().anyMatch(st -> st.isOf(ModEntities.ABYSSAL_EGG)), "El Señor del Vacío debe soltar el huevo");
        pet.discard();
        removePlayer(ctx, player);
        ctx.complete();
    }

    // ------------------------------------------------------------------ niveles y talentos

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void balanceBossesAreTougherAndChestsStingier(TestContext ctx) {
        for (int x = 0; x < 9; x++) for (int z = 0; z < 9; z++) ctx.setBlockState(new BlockPos(x, 1, z), Blocks.STONE);
        var titan = ctx.spawnMob(ModEntities.VOID_TITAN, new BlockPos(4, 2, 4));
        ctx.assertTrue(titan.getMaxHealth() >= 900, "El Titán del Vacío debía tener 900 de vida y tiene " + titan.getMaxHealth());
        titan.discard();
        var loot = ctx.getWorld().getServer().getReloadableRegistries().getLootTable(
                RegistryKey.of(RegistryKeys.LOOT_TABLE, id("chests/dungeon")));
        int diamonds = 0;
        var random = Random.create(7);
        for (int i = 0; i < 200; i++) {
            var params = new LootContextParameterSet.Builder(ctx.getWorld())
                    .add(LootContextParameters.ORIGIN, Vec3d.ZERO)
                    .build(LootContextTypes.CHEST);
            for (ItemStack stack : loot.generateLoot(params, random.nextLong())) {
                if (stack.isOf(Items.DIAMOND)) diamonds++;
            }
        }
        // antes salían ~0,9 montones de diamantes por cofre; ahora ~0,45
        ctx.assertTrue(diamonds > 0 && diamonds < 140, "Diamantes en 200 cofres de mazmorra: " + diamonds);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void sharpnessAddsDamageToModSwords(TestContext ctx) {
        ItemStack sword = new ItemStack(ModItems.WARDEN_SWORD);
        var sharpness = ctx.getWorld().getRegistryManager().get(RegistryKeys.ENCHANTMENT).getEntry(Enchantments.SHARPNESS).orElseThrow();
        sword.addEnchantment(sharpness, 8);
        var pig = ctx.spawnEntity(EntityType.PIG, new BlockPos(1, 2, 1));
        float damage = EnchantmentHelper.getDamage(ctx.getWorld(), sword, pig, ctx.getWorld().getDamageSources().generic(), 10.0F);
        ctx.assertTrue(Math.abs(damage - 14.5F) < 0.01F, "Filo VIII debía dar 14,5 de daño y da " + damage);
        pig.discard();
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void oreWeaponsHaveTheirPerks(TestContext ctx) {
        for (var list : OreWeapons.ITEMS.values()) ctx.assertTrue(list.size() == OreWeapons.MATERIALS.size() && list.size() == 11, "Faltan armas de algún material");
        var zombie = ctx.spawnEntity(EntityType.ZOMBIE, 2, 2, 2);
        zombie.setAiDisabled(true);
        zombie.setBodyYaw(0); // mira hacia +Z
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        var dagger = (OreWeapons.Dagger) OreWeapons.ITEMS.get(OreWeapons.Kind.DAGGER).get(0);
        player.setPosition(zombie.getX(), zombie.getY(), zombie.getZ() - 1.5);
        ctx.assertTrue(dagger.getBonusAttackDamage(zombie, 5, ctx.getWorld().getDamageSources().playerAttack(player)) == 5, "La daga no dobla por la espalda");
        player.setPosition(zombie.getX(), zombie.getY(), zombie.getZ() + 1.5);
        ctx.assertTrue(dagger.getBonusAttackDamage(zombie, 5, ctx.getWorld().getDamageSources().playerAttack(player)) == 0, "La daga dobla de frente");
        ItemStack spear = new ItemStack(OreWeapons.ITEMS.get(OreWeapons.Kind.SPEAR).get(0));
        ctx.assertTrue(spear.getOrDefault(DataComponentTypes.ATTRIBUTE_MODIFIERS, AttributeModifiersComponent.DEFAULT)
                .modifiers().stream().anyMatch(m -> m.attribute().equals(EntityAttributes.PLAYER_ENTITY_INTERACTION_RANGE)), "La lanza no da alcance");
        var others = List.of(ctx.spawnEntity(EntityType.ZOMBIE, 3, 2, 2), ctx.spawnEntity(EntityType.ZOMBIE, 2, 2, 3));
        ctx.assertTrue(OreWeapons.Scythe.reap(ctx.getWorld(), zombie, player) >= 2
                && others.stream().allMatch(z -> z.getHealth() < z.getMaxHealth()), "La guadaña no golpea alrededor");
        others.forEach(Entity::discard);
        zombie.discard();
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void gemToolsUseTheirAbilities(TestContext ctx) {
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        // Umbrita: veta entera.
        for (int y = 1; y <= 3; y++) ctx.setBlockState(new BlockPos(1, y, 1), Blocks.IRON_ORE);
        player.setStackInHand(Hand.MAIN_HAND, new ItemStack(GemTools.UMBRITE_PICKAXE));
        player.interactionManager.tryBreakBlock(ctx.getAbsolutePos(new BlockPos(1, 1, 1)));
        for (int y = 1; y <= 3; y++) ctx.expectBlock(Blocks.AIR, new BlockPos(1, y, 1));
        // Hacha: árbol entero.
        for (int y = 1; y <= 4; y++) ctx.setBlockState(new BlockPos(3, y, 3), Blocks.OAK_LOG);
        player.setStackInHand(Hand.MAIN_HAND, new ItemStack(GemTools.AXES.get(0)));
        player.interactionManager.tryBreakBlock(ctx.getAbsolutePos(new BlockPos(3, 1, 3)));
        for (int y = 1; y <= 4; y++) ctx.expectBlock(Blocks.AIR, new BlockPos(3, y, 3));
        // Draconita: sale fundido.
        ctx.setBlockState(new BlockPos(1, 1, 3), Blocks.IRON_ORE);
        player.setStackInHand(Hand.MAIN_HAND, new ItemStack(GemTools.DRACONITE_PICKAXE));
        player.interactionManager.tryBreakBlock(ctx.getAbsolutePos(new BlockPos(1, 1, 3)));
        ctx.expectBlock(Blocks.AIR, new BlockPos(1, 1, 3));
        ctx.assertTrue(!ctx.getWorld().getEntitiesByClass(ItemEntity.class, new Box(ctx.getAbsolutePos(new BlockPos(1, 1, 3))).expand(2),
                e -> e.getStack().isOf(Items.IRON_INGOT)).isEmpty(), "El pico de draconita no funde");
        ctx.assertTrue(GemTools.isAreaTool(new ItemStack(GemTools.RESONITE_PICKAXE)), "El pico de resonita no mina 3x3");
        ctx.getWorld().getEntitiesByClass(ItemEntity.class, new Box(ctx.getAbsolutePos(BlockPos.ORIGIN)).expand(8), e -> true)
                .forEach(Entity::discard);
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void magnetPullsItemsAndHealthBarsShow(TestContext ctx) {
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        var item = new ItemEntity(ctx.getWorld(), player.getX() + 5, player.getY(), player.getZ(), new ItemStack(Items.STONE));
        item.setToDefaultPickupDelay();
        item.setPickupDelay(0);
        ctx.getWorld().spawnEntity(item);
        ctx.assertTrue(MagnetItem.pull(ctx.getWorld(), player, 8) >= 1 && item.getVelocity().x < 0, "El imán no atrae");
        item.discard();
        String bar = HealthBars.text(10, 20, 2).getString();
        ctx.assertTrue(bar.contains("10/20") && bar.chars().filter(c -> c == '|').count() == HealthBars.SEGMENTS, "Barra de vida mal: " + bar);
        var zombie = ctx.spawnEntity(EntityType.ZOMBIE, 1, 2, 1);
        ctx.assertTrue(!HealthBars.shows(zombie, false) && HealthBars.shows(zombie, true), "Barra visible sin herir");
        zombie.setHealth(5);
        ctx.assertTrue(HealthBars.shows(zombie, false) && !HealthBars.shows(player, true), "Barra mal en herido o jugador");
        zombie.discard();
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void crystalForestIsInTheOverworld(TestContext ctx) {
        var key = CrystalForest.KEY;
        ctx.assertTrue(ctx.getWorld().getRegistryManager().get(RegistryKeys.BIOME).contains(key), "No existe el bioma bosque de cristal");
        ctx.assertTrue(MultiNoiseBiomeSourceParameterList.Preset.OVERWORLD.biomeStream().anyMatch(key::equals),
                "El bosque de cristal no está en el mundo normal");
        ctx.assertTrue(MultiNoiseBiomeSourceParameterList.Preset.OVERWORLD.biomeStream()
                .anyMatch(BiomeKeys.BIRCH_FOREST::equals), "Desaparecieron los bosques de abedules");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void mountsAreTamedWithFoodAndRidden(TestContext ctx) {
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        for (var type : List.of(Mounts.GIANT_WOLF, Mounts.VOID_BEETLE, Mounts.GRIFFIN)) {
            var mount = ctx.spawnEntity(type, 2, 2, 2);
            ItemStack food = new ItemStack(switch (mount.kind()) {
                case GIANT_WOLF -> Items.BEEF;
                case VOID_BEETLE -> Items.CHORUS_FRUIT;
                case GRIFFIN -> Items.RABBIT;
                default -> Items.SWEET_BERRIES;
            }, 64);
            player.setStackInHand(Hand.MAIN_HAND, food);
            for (int i = 0; i < 40 && !mount.isTamed(); i++) mount.interactMob(player, Hand.MAIN_HAND);
            ctx.assertTrue(mount.isTamed() && mount.isOwner(player), "No se domestica: " + type);
            player.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);
            mount.interactMob(player, Hand.MAIN_HAND);
            ctx.assertTrue(player.getVehicle() == mount && mount.getControllingPassenger() == player, "No se puede montar: " + type);
            ctx.assertTrue(mount.canJump() == (mount.kind() != MountEntity.Kind.GRIFFIN), "Salto mal: " + type);
            player.stopRiding();
            mount.discard();
        }
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 400)
    public void villageSiegeHasThreeWavesAndRewards(TestContext ctx) {
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        ctx.assertTrue(VillageSiege.start(ctx.getWorld(), player.getBlockPos()), "No empezó el asedio");
        int[] maxWave = {0};
        ctx.runAtEveryTick(() -> {
            if (VillageSiege.active()) {
                maxWave[0] = Math.max(maxWave[0], VillageSiege.wave());
                Waves.alive(ctx.getWorld(), VillageSiege.center(), 96, VillageSiege.TAG)
                        .forEach(LivingEntity::kill);
                return;
            }
            ctx.assertTrue(maxWave[0] == VillageSiege.WAVES.size(), "No pasó por las 3 oleadas: " + maxWave[0]);
            ctx.assertTrue(player.hasStatusEffect(StatusEffects.HERO_OF_THE_VILLAGE)
                    && player.getInventory().count(Items.EMERALD) >= 16, "No dio la recompensa del asedio");
            removePlayer(ctx, player);
            ctx.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void mobDifficultyChangesAreAnnounced(TestContext ctx) {
        var harder = MobProgression.announcement(4, 5);
        ctx.assertTrue(harder != null && harder.getContent() instanceof TranslatableTextContent t
                && t.getKey().equals("progression.mimod.harder"), "No avisa al subir la dificultad");
        ctx.assertTrue(MobProgression.announcement(5, 6) == null, "Avisa sin cambio de nivel");
        var easier = MobProgression.announcement(20, 3);
        ctx.assertTrue(easier != null && easier.getContent() instanceof TranslatableTextContent t
                && t.getKey().equals("progression.mimod.easier"), "No avisa al bajar la dificultad");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void newEnchantmentsAndHigherVanillaLevels(TestContext ctx) {
        var registry = ctx.getWorld().getRegistryManager().get(RegistryKeys.ENCHANTMENT);
        for (String name : List.of("thunder", "blinding", "withering", "weightless", "void_bane", "reach", "stride", "leaping", "steadfast", "fortune_seeker")) {
            ctx.assertTrue(registry.containsId(id(name)), "Falta el encantamiento mimod:" + name);
        }
        ToIntFunction<String> max = id -> registry.get(Identifier.ofVanilla(id)).getMaxLevel();
        ctx.assertTrue(max.applyAsInt("sharpness") == 8 && max.applyAsInt("protection") == 7 && max.applyAsInt("unbreaking") == 6
                && max.applyAsInt("fortune") == 6, "Los vanilla no subieron 3 niveles");
        ctx.assertTrue(max.applyAsInt("mending") == 1 && max.applyAsInt("silk_touch") == 1 && max.applyAsInt("infinity") == 1, "Subió uno de nivel único");
        var zombie = ctx.spawnEntity(EntityType.ZOMBIE, 1, 2, 1);
        ItemStack boots = new ItemStack(Items.IRON_BOOTS);
        boots.addEnchantment(registry.getEntry(registry.get(id("stride"))), 2);
        zombie.equipStack(EquipmentSlot.FEET, boots);
        ctx.runAtTick(5, () -> {
            ctx.assertTrue(zombie.getAttributeValue(EntityAttributes.GENERIC_STEP_HEIGHT) > 1.5, "Zancada no sube la altura de paso");
            zombie.discard();
            ctx.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void oreApplesGiveTheirOreEffect(TestContext ctx) {
        ctx.assertTrue(OreApples.NORMAL.size() == 12 && OreApples.ENCHANTED.size() == 12, "Faltan manzanas de mena");
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        new ItemStack(OreApples.NORMAL.get(OreKind.DIAMOND)).finishUsing(ctx.getWorld(), player);
        var strength = player.getStatusEffect(StatusEffects.STRENGTH);
        ctx.assertTrue(strength != null && strength.getAmplifier() == 0, "La manzana de diamante no da Fuerza I");
        new ItemStack(OreApples.ENCHANTED.get(OreKind.DIAMOND)).finishUsing(ctx.getWorld(), player);
        strength = player.getStatusEffect(StatusEffects.STRENGTH);
        ctx.assertTrue(strength != null && strength.getAmplifier() == 1
                && player.getStatusEffect(StatusEffects.ABSORPTION).getAmplifier() == 3, "La encantada no es más fuerte");
        new ItemStack(OreApples.ENCHANTED.get(OreKind.NETHERITE)).finishUsing(ctx.getWorld(), player);
        for (var effect : List.of(StatusEffects.RESISTANCE, StatusEffects.HEALTH_BOOST,
                StatusEffects.FIRE_RESISTANCE)) {
            ctx.assertTrue(player.getStatusEffect(effect) != null && player.getStatusEffect(effect).getAmplifier() == 1, "Netherita encantada sin " + effect.getIdAsString());
        }
        for (var ore : List.of(OreKind.UMBRITE, OreKind.DRACONITE, OreKind.RESONITE)) {
            ctx.assertTrue(ore.extra.size() >= 3, "La manzana de " + ore.id + " no tiene efectos extra");
        }
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void oreGolemsAreBuiltLikeTheIronGolem(TestContext ctx) {
        ctx.assertTrue(OreGolems.TYPES.size() == 12, "Faltan gólems de mena");
        for (BlockPos rel : List.of(new BlockPos(2, 1, 2), new BlockPos(2, 2, 2), new BlockPos(1, 2, 2), new BlockPos(3, 2, 2))) {
            ctx.setBlockState(rel, Blocks.DIAMOND_BLOCK);
        }
        ctx.setBlockState(new BlockPos(2, 3, 2), Blocks.CARVED_PUMPKIN);
        var golems = ctx.getWorld().getEntitiesByType(OreGolems.TYPES.get(OreKind.DIAMOND),
                new Box(ctx.getAbsolutePos(BlockPos.ORIGIN)).expand(6), e -> true);
        ctx.assertTrue(golems.size() == 1 && golems.get(0).isPlayerCreated() && golems.get(0).getMaxHealth() == 150, "No se creó el gólem de diamante");
        ctx.expectBlock(Blocks.AIR, new BlockPos(2, 2, 2));
        var zombie = ctx.spawnEntity(EntityType.ZOMBIE, 1, 2, 1);
        var redstone = OreGolems.TYPES.get(OreKind.REDSTONE).create(ctx.getWorld());
        redstone.onHit(zombie);
        ctx.assertTrue(zombie.hasStatusEffect(StatusEffects.SLOWNESS), "El gólem de redstone no ralentiza");
        golems.forEach(Entity::discard);
        zombie.discard();
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void villageReputationChangesPricesAndRareTrades(TestContext ctx) {
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        var offers = new TradeOfferList();
        offers.add(new TradeOffer(new TradedItem(Items.EMERALD, 10),
                new ItemStack(Items.BREAD), 12, 1, 0.05F));
        Reputation.prepare(offers, player);
        ctx.assertTrue(offers.size() == 1 && offers.get(0).getDisplayedFirstBuyItem().getCount() == 10, "Sin reputación no cambia nada");
        Reputation.add(player, 350);
        ctx.assertTrue(Reputation.standing(player) == Reputation.Standing.ALLY, "350 puntos = aliado");
        offers.get(0).clearSpecialPrice();
        Reputation.prepare(offers, player);
        ctx.assertTrue(offers.get(0).getDisplayedFirstBuyItem().getCount() == 8 && offers.size() == 3, "Aliado: -20 % y 2 tratos raros; hay " + offers.size());
        Reputation.cleanup(offers, player);
        ctx.assertTrue(offers.size() == 1, "Los tratos raros debían quitarse al cerrar");
        var villager = ctx.spawnEntity(EntityType.VILLAGER, 2, 2, 2);
        villager.damage(ctx.getWorld().getDamageSources().playerAttack(player), 1);
        ctx.assertTrue(Reputation.get(player) == 345, "Herir a un aldeano debía bajar 5: " + Reputation.get(player));
        Reputation.add(player, 300);
        ctx.assertTrue(Titles.has(player, Titles.Title.VILLAGE_HERO), "Héroe debía dar su título");
        // Leyenda (900): -35 % y tótem de la inmortalidad.
        Reputation.add(player, 300);
        ctx.assertTrue(Reputation.standing(player) == Reputation.Standing.LEGEND, "900 puntos = leyenda");
        ctx.assertTrue(Reputation.rareOffers(player).stream().anyMatch(o -> o.getSellItem().isOf(Items.TOTEM_OF_UNDYING)), "Leyenda: falta el tótem");
        // Mal visto (-150): +50 % y aún comercia; odiado (-400): no comercia y los gólems atacan.
        Reputation.add(player, -Reputation.get(player) - 150);
        offers.get(0).clearSpecialPrice();
        Reputation.prepare(offers, player);
        ctx.assertTrue(Reputation.canTrade(player) && offers.get(0).getDisplayedFirstBuyItem().getCount() == 15,
                "Mal visto: +50 % (15); cuesta " + offers.get(0).getDisplayedFirstBuyItem().getCount());
        Reputation.add(player, -250);
        ctx.assertTrue(!Reputation.canTrade(player), "Odiado: no debería poder comerciar");
        var golem = ctx.spawnEntity(EntityType.IRON_GOLEM, 4, 2, 2);
        ctx.assertTrue(Reputation.angerGolems(player) >= 1 && golem.getTarget() == player, "Odiado: el gólem debía atacarte");
        golem.discard();
        Reputation.forgive(player);
        ctx.assertTrue(Reputation.get(player) == -390, "El perdón diario debía subir 10: " + Reputation.get(player));
        villager.discard();
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void weaponUpgradeReachesTenAndCanFail(TestContext ctx) {
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        player.getInventory().setStack(5, new ItemStack(ModItems.REFINING_CRYSTAL, 64));
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        for (int i = 0; i < 10; i++) {
            ctx.assertTrue(WeaponUpgrade.upgrade(player, sword, 0F) == WeaponUpgrade.Result.SUCCESS, "Falló la mejora " + i);
        }
        double bonus = sword.get(DataComponentTypes.ATTRIBUTE_MODIFIERS).modifiers().stream()
                .filter(m -> m.modifier().id().getPath().equals("weapon_upgrade")).mapToDouble(m -> m.modifier().value()).sum();
        ctx.assertTrue(WeaponUpgrade.level(sword) == 10 && Math.abs(bonus - 6.0) < 0.001
                && player.getInventory().count(ModItems.REFINING_CRYSTAL) == 42, "+10 debía dar +6 de daño y costar 22 cristales: " + bonus);
        ctx.assertTrue(sword.get(DataComponentTypes.ATTRIBUTE_MODIFIERS).modifiers().size() == 3, "Se perdió el daño base");
        ctx.assertTrue(Titles.has(player, Titles.Title.MASTER_SMITH), "+10 debía dar el título de maestro herrero");
        ctx.assertTrue(WeaponUpgrade.upgrade(player, sword, 0F) == WeaponUpgrade.Result.MAXED, "Pasó de +10");
        ItemStack pick = new ItemStack(Items.IRON_PICKAXE);
        for (int i = 0; i < 3; i++) WeaponUpgrade.upgrade(player, pick, 0F);
        double speed = pick.get(DataComponentTypes.ATTRIBUTE_MODIFIERS).modifiers().stream()
                .filter(m -> m.modifier().id().getPath().equals("tool_upgrade")).mapToDouble(m -> m.modifier().value()).sum();
        ctx.assertTrue(WeaponUpgrade.level(pick) == 3 && Math.abs(speed - 4.5) < 0.001, "el pico +3 debía picar más rápido: " + speed);
        WeaponUpgrade.setLevel(sword, 5);
        ctx.assertTrue(WeaponUpgrade.upgrade(player, sword, 0.99F) == WeaponUpgrade.Result.DOWNGRADE
                && WeaponUpgrade.level(sword) == 4, "Fallar desde +5 debía bajar a +4");
        WeaponUpgrade.setLevel(sword, 2);
        ctx.assertTrue(WeaponUpgrade.upgrade(player, sword, 0.95F) == WeaponUpgrade.Result.FAIL
                && WeaponUpgrade.level(sword) == 2, "Fallar desde +2 no baja");
        ctx.assertTrue(WeaponUpgrade.upgrade(player, new ItemStack(Items.STICK), 0F)
                == WeaponUpgrade.Result.NOT_A_WEAPON, "Un palo no se mejora");
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void titlesAreShownAsTeamPrefix(TestContext ctx) {
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        ctx.assertTrue(Titles.cycle(player) == null, "Sin méritos no hay títulos");
        for (var line : Skills.Line.values()) Skills.add(player, line, 400);
        ctx.assertTrue(Titles.cycle(player) == Titles.Title.ADVENTURER, "Nivel total 25 debía dar Aventurero");
        var team = ctx.getWorld().getScoreboard().getScoreHolderTeam(player.getNameForScoreboard());
        ctx.assertTrue(team != null && team.getName().equals("mimod_title_adventurer"), "El título no está sobre el nombre");
        ctx.assertTrue(!Titles.has(player, Titles.Title.BOSS_HUNTER), "Cazajefes sin el logro");
        Titles.select(player, null);
        ctx.assertTrue(ctx.getWorld().getScoreboard().getScoreHolderTeam(player.getNameForScoreboard()) == null, "Quitar el título");
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void explorerJournalRecordsKills(TestContext ctx) {
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        var pig = ctx.spawnEntity(EntityType.PIG, 2, 2, 2);
        pig.damage(ctx.getWorld().getDamageSources().playerAttack(player), 100);
        var entry = Bestiary.entries(player).get("minecraft:pig");
        ctx.assertTrue(entry != null && entry.kills() == 1 && entry.health() == 10 && !entry.biomes().isEmpty(), "El diario no anotó al cerdo: " + entry);
        ctx.assertTrue(entry.drops().contains("minecraft:porkchop"), "No anotó el botín: " + entry.drops());
        ctx.getWorld().getEntitiesByClass(ItemEntity.class, new Box(ctx.getAbsolutePos(BlockPos.ORIGIN)).expand(8), e -> true)
                .forEach(Entity::discard);
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void skillLinesLevelIndependentlyWithoutCap(TestContext ctx) {
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        double damage = player.getAttributeValue(EntityAttributes.GENERIC_ATTACK_DAMAGE);
        Skills.add(player, Skills.Line.COMBAT, Skills.xpToNext(1) + 5);
        var p = Skills.progress(player);
        ctx.assertTrue(p.level(Skills.Line.COMBAT) == 2 && p.progress(Skills.Line.COMBAT) == 5, "Combate debía subir a nivel 2");
        ctx.assertTrue(p.level(Skills.Line.MAGIC) == 1 && p.level(Skills.Line.FARMING) == 1, "Las otras líneas no suben");
        ctx.assertTrue(player.getAttributeValue(EntityAttributes.GENERIC_ATTACK_DAMAGE) > damage, "Combate no da daño");
        Skills.add(player, Skills.Line.MAGIC, 5_000_000);
        ctx.assertTrue(Skills.level(player, Skills.Line.MAGIC) > 100, "Sin nivel máximo");
        ctx.assertTrue(Math.abs(Skills.cooldownMultiplier(player) - 0.6F) < 0.001F, "La ventaja de magia tiene tope del 40 %");
        ctx.assertTrue(Champions.playerLevel(player) == 2, "Los campeones escalan con el combate");
        Skills.add(player, Skills.Line.COMBAT, 5_000_000);
        // como una espada de diamante en la mano (+6)
        player.getAttributeInstance(EntityAttributes.GENERIC_ATTACK_DAMAGE).addTemporaryModifier(
                new EntityAttributeModifier(id("test_sword"), 6,
                        EntityAttributeModifier.Operation.ADD_VALUE));
        double sword = player.getAttributeValue(EntityAttributes.GENERIC_ATTACK_DAMAGE);
        ctx.assertTrue(Math.abs(sword - 7 * 1.25) < 0.01, "Combate en el tope debía dar +25 % al arma (8,75) y da " + sword);
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void everyPhaseRaisesItsLine(TestContext ctx) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) ctx.setBlockState(new BlockPos(x, 1, z), Blocks.FARMLAND);
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        ZombieEntity zombie = ctx.spawnEntity(EntityType.ZOMBIE, new BlockPos(1, 2, 3));
        zombie.damage(ctx.getWorld().getDamageSources().playerAttack(player), 1000);
        ctx.assertTrue(Skills.progress(player).xp(Skills.Line.COMBAT) == 10, "Matar un zombi (20 de vida) da 10 de combate");
        ctx.setBlockState(new BlockPos(3, 2, 3), Farming.Crop.TOMATO.block.withAge(7));
        player.interactionManager.tryBreakBlock(ctx.getAbsolutePos(new BlockPos(3, 2, 3)));
        ctx.assertTrue(Skills.progress(player).xp(Skills.Line.FARMING) > 0, "Cosechar no subió agricultura");
        new ItemStack(Items.STICK, 4).onCraftByPlayer(ctx.getWorld(), player, 4);
        ctx.assertTrue(Skills.progress(player).xp(Skills.Line.CRAFTING) == 4, "Fabricar no subió artesanía");
        player.applyEnchantmentCosts(new ItemStack(Items.BOOK), 2);
        ctx.assertTrue(Skills.progress(player).xp(Skills.Line.MAGIC) == 20, "Encantar no subió magia");
        var villager = ctx.spawnEntity(EntityType.VILLAGER, new BlockPos(1, 2, 1));
        VillagerLife.change(villager, player, 5);
        ctx.assertTrue(Skills.progress(player).xp(Skills.Line.RELATIONS) == 10, "Hablar con aldeanos no subió relaciones");
        Skills.onTrade(player);
        ctx.assertTrue(Skills.progress(player).xp(Skills.Line.TRADE) == 4, "Comerciar no subió comercio");
        ctx.assertTrue(Skills.Line.forQuest(Quest.Type.EXPLORE) == Skills.Line.EXPLORATION, "Explorar va a exploración");
        villager.discard();
        ctx.getWorld().getEntitiesByClass(ItemEntity.class, new Box(ctx.getAbsolutePos(BlockPos.ORIGIN)).expand(8), e -> true)
                .forEach(Entity::discard);
        removePlayer(ctx, player);
        ctx.complete();
    }

    // ------------------------------------------------------------------ misiones diarias y aldeanos

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void dailyQuestsChangeEachDayAndAdvance(TestContext ctx) {
        ctx.assertTrue(Quests.daily(5).size() == Quests.DAILY_COUNT && Quests.daily(5).equals(Quests.daily(5)), "Mismas diarias en el mismo día");
        boolean changes = false;
        for (long day = 6; day < 12; day++) changes |= !Quests.daily(day).stream().map(Quest::target).toList()
                .equals(Quests.daily(5).stream().map(Quest::target).toList());
        ctx.assertTrue(changes, "Las diarias no cambian de un día a otro");
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        Quest quest = Quests.daily(Quests.day(ctx.getWorld())).get(0);
        if (quest.type() == Quest.Type.KILL) {
            QuestManager.onKill(player, Registries.ENTITY_TYPE.get(quest.target()).create(ctx.getWorld()));
        } else {
            player.getInventory().insertStack(new ItemStack(Registries.ITEM.get(quest.target())));
            QuestManager.checkPlayer(player);
        }
        ctx.assertTrue(QuestManager.progress(player).get(quest) == 1, "La diaria de hoy no avanzó: " + quest.id());
        for (Quest q : Quests.dailyPool()) {
            ctx.assertTrue(Registries.ITEM.containsId(q.reward()) && (q.type() == Quest.Type.KILL
                    ? Registries.ENTITY_TYPE.containsId(q.target()) : Registries.ITEM.containsId(q.target())), "Diaria mal escrita: " + q.id());
        }
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 400)
    public void mageAltarSummonsTheArchmageAndBecomesAChest(TestContext ctx) {
        BlockPos rel = new BlockPos(2, 1, 2);
        ctx.setBlockState(rel, Dungeons.MAGE_ALTAR);
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        boolean[] sawMage = {false};
        ctx.runAtEveryTick(() -> {
            if (ctx.getBlockEntity(rel) instanceof Dungeons.CoreEntity core) {
                var alive = core.alive(ctx.getWorld());
                if (alive.stream().anyMatch(e -> e.getType() == ModEntities.ARCHMAGE && !e.getCommandTags().contains(BossBarSupport.WEAKENED))) {
                    sawMage[0] = true;
                }
                alive.forEach(LivingEntity::kill);
                return;
            }
            ctx.assertTrue(sawMage[0], "El altar no invocó al archimago (sin debilitar)");
            ctx.assertTrue(ctx.getBlockEntity(rel) instanceof ChestBlockEntity chest && chest.getLootTable() != null,
                    "El altar no se convirtió en cofre con botín");
            for (String name : List.of("wizard_tower", "void_shipwreck", "sunken_temple")) {
                ctx.assertTrue(ctx.getWorld().getStructureTemplateManager().getTemplate(id(name)).isPresent(), "Falta la plantilla " + name);
            }
            removePlayer(ctx, player);
            ctx.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void eclipseSummonsEveryBossWeakened(TestContext ctx) {
        var bosses = WorldEvents.eclipse(ctx.getWorld(), ctx.getAbsolutePos(new BlockPos(2, 2, 2)));
        ctx.assertTrue(bosses.size() == ModEntities.BOSSES.size(), "El eclipse no trajo a todos los jefes: " + bosses.size());
        for (var boss : bosses) {
            double base = boss.getAttributeBaseValue(EntityAttributes.GENERIC_MAX_HEALTH);
            ctx.assertTrue(Math.abs(boss.getMaxHealth() - base / 2) < 0.01 && boss.getHealth() == boss.getMaxHealth()
                    && boss.getCommandTags().contains(BossBarSupport.WEAKENED), "Jefe sin debilitar: " + boss.getType());
            boss.discard();
        }
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void firefoxBurnsAndOwlWarnsOfMonsters(TestContext ctx) {
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        var pig = ctx.spawnEntity(EntityType.PIG, 1, 2, 1);
        var fox = ctx.spawnEntity(Mounts.FIRE_FOX, 3, 2, 3);
        ctx.assertTrue(!fox.kind().rideable() && fox.isFireImmune(), "El zorro de fuego no es mascota inmune al fuego");
        ctx.assertTrue(fox.tryAttack(pig) && pig.isOnFire(), "El zorro de fuego no quema");
        var owl = ctx.spawnEntity(Mounts.OWL, 3, 2, 1);
        owl.setOwner(player);
        var zombie = ctx.spawnEntity(EntityType.ZOMBIE, 1, 2, 3);
        ctx.assertTrue(owl.warn(player) >= 1 && zombie.hasStatusEffect(StatusEffects.GLOWING), "El búho no avisa");
        List.of(pig, fox, owl, zombie).forEach(Entity::discard);
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 200)
    public void meteorFallsFromTheSkyAndHerbsExplainThemselves(TestContext ctx) {
        for (int x = 0; x <= 2; x++) for (int z = 0; z <= 2; z++) ctx.setBlockState(new BlockPos(x, 1, z), Blocks.STONE);
        BlockPos ground = ctx.getAbsolutePos(new BlockPos(1, 2, 1));
        var rock = WorldEvents.launchMeteor(ctx.getWorld(), ground);
        ctx.assertTrue(rock != null && rock.getY() > ground.getY() + 30, "El meteorito no empieza en el cielo");
        ctx.runAtTick(5, () -> ctx.assertTrue(rock.isAlive() && rock.getY() > ground.getY(), "El meteorito no está cayendo"));
        ctx.waitAndRun(60, () -> {
            ctx.assertTrue(!rock.isAlive(), "El meteorito no llegó al suelo");
            // Cae sobre lo primero que encuentra en su columna (en el área de prueba, el techo de barreras).
            var drops = ctx.getWorld().getEntitiesByClass(ItemEntity.class, new Box(ground).expand(3, 12, 3), e -> true);
            ctx.assertTrue(!drops.isEmpty() && WorldEvents.fallingMeteors() == 0, "El meteorito no dejó su mineral al caer");
            drops.forEach(Entity::discard);
            for (var herb : List.of(Farming.CHAMOMILE_ITEM, Farming.HEALING_HERB_ITEM, Farming.ALOE_ITEM, Farming.HERBAL_REMEDY)) {
                ctx.assertTrue(json(res("assets/mimod/lang/en_us.json")).has(herb.getTranslationKey() + ".desc"), "Falta la descripción de " + herb);
            }
            ctx.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void bloodMoonSpawnsExtraStrongMonsters(TestContext ctx) {
        ctx.setBlockState(new BlockPos(1, 1, 1), Blocks.STONE);
        var mob = WorldEvents.bloodMoonSpawn(ctx.getWorld(), ctx.getAbsolutePos(new BlockPos(1, 2, 1)));
        ctx.assertTrue(mob != null && mob.hasStatusEffect(StatusEffects.STRENGTH), "La luna de sangre no hizo aparecer un monstruo fuerte");
        ctx.assertTrue(WorldEvents.bloodMoonSpawn(ctx.getWorld(), ctx.getAbsolutePos(new BlockPos(5, 2, 5))) == null, "Apareció sin suelo");
        mob.discard();
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void hirelingPanelFollowsExtendsAndFires(TestContext ctx) {
        for (int x = 0; x <= 9; x++) for (int z = 0; z <= 9; z++) ctx.setBlockState(new BlockPos(x, 1, z), Blocks.STONE);
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        player.getInventory().setStack(0, new ItemStack(Items.EMERALD, 64));
        var worker = ctx.spawnEntity(Townsfolk.Job.MINER.type(), new BlockPos(7, 2, 7));
        ctx.assertTrue(worker.hire(player) && worker.daysLeft() == 3, "No se contrató");
        var menu = Townsfolk.menu(worker);
        ctx.assertTrue(menu.numbers().get(0) == 3 && menu.job().equals("miner") && menu.numbers().get(3) == 0, "Panel mal: " + menu.numbers());
        ctx.assertTrue(worker.act(player, "FOLLOW") && worker.following(), "No te sigue");
        ctx.assertTrue(worker.act(player, "EXTEND") && worker.daysLeft() == 6, "No alargó el contrato: " + worker.daysLeft());
        ctx.runAtTick(40, () -> {
            ctx.assertTrue(worker.squaredDistanceTo(player) < 6 * 6, "El jornalero no se acercó al dueño");
            ctx.assertTrue(worker.act(player, "FIRE") && !worker.isHired(), "No se pudo despedir");
            worker.discard();
            removePlayer(ctx, player);
            ctx.complete();
        });
    }

    /** Un diario con todas las criaturas del juego cabe en un paquete (32 KB) y llega igual al cliente. */
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void fullJournalFitsInAPacket(TestContext ctx) {
        var registries = ctx.getWorld().getRegistryManager();
        List<String> drops = Registries.ITEM.getIds().stream().skip(500).limit(Bestiary.MAX_DROPS).map(Identifier::toString).toList();
        List<String> biomes = registries.get(RegistryKeys.BIOME).getIds().stream().limit(Bestiary.MAX_BIOMES).map(Identifier::toString).toList();
        var full = new HashMap<String, Bestiary.Entry>();
        for (Identifier id : Registries.ENTITY_TYPE.getIds()) full.put(id.toString(), new Bestiary.Entry(5000, 1024, drops, biomes));
        var buf = new RegistryByteBuf(Unpooled.buffer(), registries);
        Bestiary.PACKET_CODEC.encode(buf, full);
        ctx.assertTrue(full.size() > 250 && buf.readableBytes() < 32_000, "El diario lleno ocupa " + buf.readableBytes() + " bytes");
        ctx.assertTrue(full.equals(Bestiary.PACKET_CODEC.decode(buf)), "El diario llega distinto al cliente");
        // Lo mismo con todas las misiones hechas y todo explorado.
        buf.clear();
        var quests = new HashMap<String, Integer>();
        for (Quest quest : Quests.ALL) quests.put(quest.id(), 64);
        PacketCodecs.codec(QuestProgress.CODEC).encode(buf, new QuestProgress(quests, quests.keySet()));
        ctx.assertTrue(buf.readableBytes() < 32_000, "Las misiones ocupan " + buf.readableBytes() + " bytes");
        buf.clear();
        List<String> places = registries.get(RegistryKeys.BIOME).getIds().stream().map(Identifier::toString).toList(), structures = registries.get(RegistryKeys.STRUCTURE).getIds().stream().map(Identifier::toString).toList();
        PacketCodecs.codec(Skills.Progress.CODEC).encode(buf, new Skills.Progress(Map.of("COMBAT", 1), places, structures));
        ctx.assertTrue(buf.readableBytes() < 32_000, "Lo explorado ocupa " + buf.readableBytes() + " bytes");
        ctx.complete();
    }

    /** Interfaz: las ventanas caben en cualquier pantalla con sus pestañas, las barras de desplazamiento van y vuelven y cada tinta se lee sobre cada fondo. */
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void interfaceFitsAndReads(TestContext ctx) {
        for (int[] screen : new int[][]{{320, 240}, {427, 240}, {480, 270}, {640, 360}, {960, 540}}) for (int rail : new int[]{0, UiLayout.TAB}) {
            int[] w = UiLayout.window(screen[0], screen[1], 396, 240, rail > 0);
            ctx.assertTrue(w[0] - rail >= 2 && w[1] >= 2 && w[0] + w[2] <= screen[0] - 2 && w[1] + w[3] <= screen[1] - 2, "La ventana no cabe en " + screen[0] + "x" + screen[1]);
        }
        for (int pos = 0; pos <= 300; pos += 20) {
            int[] thumb = UiLayout.thumb(100, 100, 400, pos);
            ctx.assertTrue(thumb[0] >= 0 && thumb[0] + thumb[1] <= 100 && Math.abs(UiLayout.scrolled(100, 100, 400, thumb[0]) - pos) <= 4, "La barra no va y vuelve en " + pos);
        }
        for (int ink : new int[]{Ui.TEXT, Ui.MUTED, Ui.BRASS, Ui.GOOD, Ui.BAD, Ui.MANA}) for (int back : new int[]{Ui.PANEL, Ui.HEAD, Ui.CARD, Ui.HOVER, Ui.PICK, Ui.WELL})
            ctx.assertTrue(contrast(ink, back) >= 4.5, "Contraste bajo: " + Integer.toHexString(ink) + " sobre " + Integer.toHexString(back));
        ctx.complete();
    }

    /** Contraste entre dos colores según WCAG (de 1 a 21; 4,5 = texto normal legible). */
    private static double contrast(int a, int b) {
        double la = luminance(a), lb = luminance(b);
        return (Math.max(la, lb) + 0.05) / (Math.min(la, lb) + 0.05);
    }

    private static double luminance(int rgb) {
        double sum = 0;
        for (int i = 0; i < 3; i++) {
            double v = (rgb >> 16 - 8 * i & 0xFF) / 255.0;
            sum += new double[]{0.2126, 0.7152, 0.0722}[i] * (v <= 0.03928 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4));
        }
        return sum;
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void miniMapSitsTopRightBelowEffects(TestContext ctx) {
        int[] plain = UiLayout.miniMap(400, 0), withEffects = UiLayout.miniMap(400, 2);
        // Sombreado del mapa: relieve (lo alto, más claro), agua más oscura cuanto más honda y tinte de bioma RGB → ABGR.
        ctx.assertTrue(MapShading.relief(70, 66, 66) > 1.2F && MapShading.relief(60, 64, 64) < 0.8F
                && MapShading.relief(64, 64, 64) == 1.0F, "El relieve no sombrea");
        ctx.assertTrue(MapShading.depth(1) > MapShading.depth(10)
                && MapShading.depth(10) > MapShading.depth(30), "El agua honda no se oscurece");
        ctx.assertTrue(MapShading.fromRgb(0x3F76E4) == 0xFFE4763F
                && MapShading.shade(0xFF808080, 0.5F) == 0xFF404040, "Los colores del mapa no se convierten bien");
        ctx.assertTrue(plain[0] + UiLayout.MAP <= 400 && plain[0] > 300 && plain[1] < 10, "El minimapa no está arriba a la derecha");
        ctx.assertTrue(withEffects[1] >= 52, "El minimapa tapa los iconos de efectos");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void medievalVillageHasNoNaturalMonsters(TestContext ctx) {
        var village = ctx.getWorld().getRegistryManager().get(RegistryKeys.STRUCTURE).get(id("medieval_village"));
        var monsters = village.getStructureSpawns().get(SpawnGroup.MONSTER);
        ctx.assertTrue(monsters != null && monsters.spawns().isEmpty()
                && monsters.boundingBox() == StructureSpawns.BoundingBox.STRUCTURE, "En la aldea medieval siguen saliendo monstruos");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void lootEnchantedBooksAlwaysHaveEnchantments(TestContext ctx) {
        // enchant_randomly no encanta un «enchanted_book» (no es objeto encantable): salía vacío. Debe partir de un libro.
        var world = ctx.getWorld();
        var params = new LootContextParameterSet.Builder(world)
                .add(LootContextParameters.ORIGIN, Vec3d.ZERO).build(LootContextTypes.CHEST);
        int books = 0;
        for (String name : List.of("castle_throne", "grand_castle", "dungeon", "wind_temple", "sculk_cathedral", "biome_tower_forest")) {
            var table = world.getServer().getReloadableRegistries().getLootTable(
                    RegistryKey.of(RegistryKeys.LOOT_TABLE, id("chests/" + name)));
            for (int i = 0; i < 60; i++) {
                for (ItemStack stack : table.generateLoot(params)) {
                    if (!stack.isOf(Items.ENCHANTED_BOOK)) continue;
                    books++;
                    ctx.assertTrue(!stack.getOrDefault(DataComponentTypes.STORED_ENCHANTMENTS,
                            ItemEnchantmentsComponent.DEFAULT).isEmpty(), "Libro encantado vacío en " + name);
                }
            }
        }
        ctx.assertTrue(books > 0, "No salió ningún libro encantado");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void treasureMapGivesOneMapPerClickAndSculkAbyssIsBrighter(TestContext ctx) {
        var player = ctx.createMockCreativeServerPlayerInWorld();
        player.setStackInHand(Hand.MAIN_HAND, new ItemStack(Adventures.TREASURE_MAP, 2));
        Adventures.TREASURE_MAP.use(ctx.getWorld(), player, Hand.MAIN_HAND);
        ctx.assertTrue(player.getItemCooldownManager().isCoolingDown(Adventures.TREASURE_MAP), "El mapa del tesoro no espera entre clics");
        var sculk = ctx.getWorld().getServer().getWorld(RegistryKey.of(RegistryKeys.WORLD, id("sculk_abyss")));
        ctx.assertTrue(sculk != null && sculk.getDimension().ambientLight() >= 0.2F, "El Abismo de Sculk sigue muy oscuro");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void corruptedGolemGlowsAndWaveMobsStayNearTheCore(TestContext ctx) {
        var golem = ctx.spawnEntity(OreGolems.CORRUPTED, 2, 2, 2);
        ctx.runAtTick(2, () -> {
            ctx.assertTrue(golem.isGlowing(), "El gólem corrupto no brilla");
            golem.discard();
        });
        // Un monstruo de la oleada que se aleja del núcleo vuelve a su lado.
        BlockPos core = new BlockPos(1, 1, 1);
        for (int x = -6; x <= 25; x++) for (int z = -6; z <= 7; z++) ctx.setBlockState(new BlockPos(x, 0, z), Blocks.STONE);
        ctx.setBlockState(core, Dungeons.CORE);
        var entity = (Dungeons.CoreEntity) ctx.getBlockEntity(core);
        var mob = ctx.spawnEntity(EntityType.VILLAGER, new BlockPos(22, 1, 1));
        mob.addCommandTag("mimod_dungeon_" + ctx.getAbsolutePos(core).asLong());
        ctx.runAtTick(3, () -> {
            ctx.assertTrue(entity.leash(ctx.getWorld()) == 1, "No trae de vuelta al monstruo alejado");
            ctx.assertTrue(mob.squaredDistanceTo(ctx.getAbsolutePos(core).toCenterPos()) <= 14 * 14, "El monstruo sigue lejos del núcleo");
            ctx.assertTrue(mob.hasPositionTarget(), "El monstruo no queda atado al núcleo");
            mob.discard();
            ctx.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void corruptedGolemWithersAndDropsOreBlocks(TestContext ctx) {
        var golem = ctx.spawnEntity(OreGolems.CORRUPTED, 2, 2, 2);
        golem.setOre(OreKind.DIAMOND);
        ctx.assertTrue(golem.getName().getString().contains("Diamond") && golem.texture().getPath().endsWith("corrupted_golem_diamond.png"),
                "Nombre o textura mal: " + golem.getName().getString());
        var pig = ctx.spawnEntity(EntityType.PIG, 1, 2, 1);
        ctx.assertTrue(golem.tryAttack(pig) && pig.hasStatusEffect(StatusEffects.WITHER), "El gólem corrupto no marchita");
        pig.discard();
        golem.kill();
        int blocks = ctx.getWorld().getEntitiesByClass(ItemEntity.class, new Box(ctx.getAbsolutePos(BlockPos.ORIGIN)).expand(8),
                e -> e.getStack().isOf(Items.DIAMOND_BLOCK)).stream().mapToInt(e -> e.getStack().getCount()).sum();
        ctx.assertTrue(blocks >= 2 && blocks <= 4, "Debía soltar 2-4 bloques de diamante: " + blocks);
        var guardian = ctx.spawnEntity(ModEntities.VOID_GUARDIAN, 3, 2, 3);
        var target = ctx.spawnEntity(EntityType.PIG, 1, 2, 3);
        ctx.assertTrue(guardian.getMaxHealth() == 50 && guardian.tryAttack(target) && target.hasStatusEffect(StatusEffects.WITHER),
                "El guardián del vacío no es más fuerte o no marchita");
        guardian.discard();
        target.discard();
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void oreBagCollectsStonesAndEmpties(TestContext ctx) {
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        player.getInventory().selectedSlot = 0;
        player.getInventory().setStack(0, new ItemStack(ModItems.ORE_BAG));
        ItemStack bag = player.getInventory().getStack(0);
        ctx.assertTrue(player.getInventory().insertStack(new ItemStack(Items.COBBLESTONE, 40))
                && player.getInventory().insertStack(new ItemStack(Items.RAW_IRON, 5)), "No entró en la bolsa");
        ctx.assertTrue(OreBagItem.total(bag) == 45 && player.getInventory().count(Items.COBBLESTONE) == 0,
                "La bolsa no guardó la piedra: " + OreBagItem.contents(bag));
        player.getInventory().insertStack(new ItemStack(Items.STICK, 3));
        ctx.assertTrue(player.getInventory().count(Items.STICK) == 3 && OreBagItem.total(bag) == 45, "Guardó un palo");
        bag.use(ctx.getWorld(), player, Hand.MAIN_HAND);
        ctx.assertTrue(OreBagItem.total(bag) == 0 && player.getInventory().count(Items.COBBLESTONE) == 40,
                "La bolsa no se vació");
        // Niveles: cada uno guarda el doble y se mejora en la herrería conservando lo que lleva.
        var bags = ModItems.ORE_BAGS;
        ctx.assertTrue(bags.size() == 6 && OreBagItem.capacity(new ItemStack(bags.get(5))) == 32 * OreBagItem.capacity(new ItemStack(bags.get(0))),
                "Los niveles de la bolsa no duplican la capacidad");
        player.getInventory().insertStack(new ItemStack(Items.COBBLESTONE, 10));
        var upgrade = new SmithingRecipeInput(new ItemStack(Items.CHEST), bag, new ItemStack(Items.IRON_BLOCK));
        var recipe = ctx.getWorld().getRecipeManager().getFirstMatch(RecipeType.SMITHING, upgrade, ctx.getWorld());
        ctx.assertTrue(recipe.isPresent(), "No hay mejora de la bolsa en la herrería");
        ItemStack iron = recipe.get().value().craft(upgrade, ctx.getWorld().getRegistryManager());
        ctx.assertTrue(iron.isOf(bags.get(1)) && OreBagItem.total(iron) == 10, "La mejora perdió el contenido");
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void modAdvancementsAreLoaded(TestContext ctx) {
        var loader = ctx.getWorld().getServer().getAdvancementLoader();
        for (String name : List.of("root", "void_lands", "boss_hunter", "archmage", "sunken_temple", "tamer", "ore_golem", "corrupted_golem", "ore_bag",
                "enchanted_apple", "sky_realm", "sea_abyss", "dusk_forest", "piglin_king", "crystal_golem", "champion", "married")) {
            ctx.assertTrue(loader.get(id(name)) != null, "Falta el logro " + name);
        }
        var boss = loader.get(id("boss_hunter")).value();
        ctx.assertTrue(boss.requirements().getLength() == 6 && boss.rewards().experience() == 1000, "Cazajefes mal configurado");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 600)
    public void dungeonCoreSpawnsWavesAndBecomesAChest(TestContext ctx) {
        BlockPos rel = new BlockPos(2, 1, 2);
        ctx.setBlockState(rel, Dungeons.CORE);
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        int[] maxWave = {0};
        ctx.runAtEveryTick(() -> {
            if (ctx.getBlockEntity(rel) instanceof Dungeons.CoreEntity core) {
                maxWave[0] = Math.max(maxWave[0], core.wave());
                core.alive(ctx.getWorld()).forEach(LivingEntity::kill);
                return;
            }
            ctx.assertTrue(maxWave[0] == Dungeons.TOTAL_WAVES && maxWave[0] == 6, "No pasó por las 6 oleadas: " + maxWave[0]);
            ctx.assertTrue(ctx.getBlockEntity(rel) instanceof ChestBlockEntity chest && chest.getLootTable() != null,
                    "El núcleo no se convirtió en cofre con botín");
            ctx.assertTrue(ctx.getWorld().getRegistryManager().get(RegistryKeys.STRUCTURE).containsId(id("dungeon")),
                    "No existe la estructura de mazmorra");
            removePlayer(ctx, player);
            ctx.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void appearanceMirrorChangesTheArmorLook(TestContext ctx) {
        var player = survivalPlayer(ctx, 2);
        ItemStack chest = new ItemStack(Items.NETHERITE_CHESTPLATE);
        player.equipStack(EquipmentSlot.CHEST, chest);
        ctx.assertTrue(Appearance.use(player, new ItemStack(Items.IRON_HELMET)) == 0, "Acepta una pieza de otro hueco");
        ctx.assertTrue(Appearance.use(player, new ItemStack(Items.GOLDEN_CHESTPLATE)) == 1
                && Appearance.visible(player.getEquippedStack(EquipmentSlot.CHEST)).isOf(Items.GOLDEN_CHESTPLATE),
                "No toma el aspecto");
        ctx.assertTrue(player.getEquippedStack(EquipmentSlot.CHEST).isOf(Items.NETHERITE_CHESTPLATE), "Cambia la pieza de verdad");
        player.setSneaking(true);
        ctx.assertTrue(Appearance.use(player, ItemStack.EMPTY) == 1
                && Appearance.visible(player.getEquippedStack(EquipmentSlot.CHEST)).isOf(Items.NETHERITE_CHESTPLATE),
                "Agachado no quita el aspecto");
        removePlayer(ctx, player);
        ctx.complete();
    }

    /** Bloques: texturas de 16×16 (las más altas son animaciones y necesitan su .mcmeta) y ninguna repetida con otro nombre. */
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void blockTexturesAreDistinctAndAnimated(TestContext ctx) {
        List<String> errors = new ArrayList<>();
        Map<Integer, String> seen = new HashMap<>();
        try (var files = Files.list(res("assets/mimod/textures/block"))) {
            for (Path png : files.filter(p -> p.toString().endsWith(".png")).toList()) {
                String name = png.getFileName().toString();
                byte[] data = Files.readAllBytes(png);
                int width = ByteBuffer.wrap(data, 16, 4).getInt(), height = ByteBuffer.wrap(data, 20, 4).getInt();
                if (width != 16 || height % 16 != 0) errors.add(name + " mide " + width + "×" + height);
                if (height > width && !exists("assets/mimod/textures/block/" + name + ".mcmeta")) errors.add(name + " no se anima");
                String twin = seen.put(Arrays.hashCode(data), name);
                if (twin != null) errors.add(name + " es igual que " + twin);
            }
        } catch (IOException e) {
            errors.add(e.getMessage());
        }
        ctx.assertTrue(errors.isEmpty() && seen.size() > 300, "Texturas de bloque: " + seen.size() + " " + errors);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void particlesAreDrawnAndUsed(TestContext ctx) {
        Set<String> drawings = new HashSet<>();
        ModParticles.ALL.forEach((name, type) -> {
            ctx.assertTrue(type == Registries.PARTICLE_TYPE.get(Identifier.of("mimod", name)), name + " sin registrar");
            var frames = json(res("assets/mimod/particles/" + name + ".json")).getAsJsonArray("textures");
            ctx.assertTrue(frames.size() >= 3, name + " tiene pocos dibujos");
            for (var frame : frames) {
                String texture = frame.getAsString().substring("mimod:".length());
                ctx.assertTrue(texture.startsWith(name) && exists("assets/mimod/textures/particle/" + texture + ".png") && drawings.add(texture), "Falta " + texture);
            }
        });
        for (String biome : List.of("dragon_highlands", "void_forest", "sculk_caverns", "sky_gardens", "abyssal_trench", "dusk_woods")) {
            String type = json(res("data/mimod/worldgen/biome/" + biome + ".json")).getAsJsonObject("effects").getAsJsonObject("particle")
                    .getAsJsonObject("options").get("type").getAsString();
            ctx.assertTrue(type.startsWith("mimod:") && ModParticles.ALL.containsKey(type.substring(6)), biome + " usa " + type);
        }
        ctx.complete();
    }

    /** Personas y variantes de criaturas del juego: suenan como en vanilla. */
    private static final Set<String> VANILLA_VOICES = Set.of("void_crossbowman", "lost_miner", "ore_slime", "mini_skeleton", "mini_creeper", "mini_spider",
            "mini_enderman", "archmage", "fire_fox", "giant_wolf", "piglin_king", "dwarf_smith", "village_blacksmith", "hired_farmer", "hired_miner", "hired_guard", "hired_lumberjack",
            "hired_merchant", "village_guard", "bandit", "bandit_chief", "goblin_trader", "nether_goblin_trader", "frost_creeper", "magma_creeper",
            "toxic_creeper", "storm_creeper", "ender_creeper", "magma_bull", "crimson_sheep", "ember_hen", "ash_hare", "basalt_goat", "firefly");

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void everySoundExistsAndEveryCreatureHasAVoice(TestContext ctx) throws IOException {
        JsonObject sounds = json(res("assets/mimod/sounds.json")).getAsJsonObject(), lang = json(res("assets/mimod/lang/en_us.json")).getAsJsonObject();
        ctx.assertTrue(sounds.keySet().equals(ModSounds.ALL.keySet()), "sounds.json y ModSounds no coinciden");
        for (String name : sounds.keySet()) {
            JsonObject entry = sounds.getAsJsonObject(name);
            boolean ambient = name.startsWith("ambient.");
            ctx.assertTrue(ambient || lang.has(entry.get("subtitle").getAsString()), name + " sin subtítulo");
            for (var take : entry.getAsJsonArray("sounds")) {
                byte[] ogg = Files.readAllBytes(res("assets/mimod/sounds/" + take.getAsJsonObject().get("name").getAsString().substring(6) + ".ogg"));
                ctx.assertTrue(new String(ogg, 29, 6, StandardCharsets.US_ASCII).equals("vorbis"), name + " no es OGG Vorbis");
                ctx.assertTrue(ogg[39] == (take.getAsJsonObject().has("stream") ? 2 : 1), name + ": en estéreo no se sabría de dónde viene");
            }
        }
        Set<String> silent = new HashSet<>(), unknown = new HashSet<>(ModSounds.VOICES.keySet());
        for (EntityType<?> type : Registries.ENTITY_TYPE) {
            Identifier id = EntityType.getId(type);
            if (!id.getNamespace().equals("mimod") || !(type.create(ctx.getWorld()) instanceof MobEntity mob)) continue;
            unknown.remove(id.getPath());
            if (ModSounds.voice(mob) == null && !VANILLA_VOICES.contains(id.getPath())) silent.add(id.getPath());
        }
        ctx.assertTrue(silent.isEmpty() && unknown.isEmpty(), "Sin voz: " + silent + "; voz sin criatura: " + unknown);
        float worm = ((MobEntity) Registries.ENTITY_TYPE.get(Identifier.of("mimod", "great_worm")).create(ctx.getWorld())).getSoundPitch();
        ctx.assertTrue(worm < 0.91F, "El gusano habla con voz aguda: " + worm);
        for (String biome : List.of("dragon_highlands", "void_forest", "sculk_caverns", "sky_gardens", "abyssal_trench", "dusk_woods")) {
            JsonObject effects = json(res("data/mimod/worldgen/biome/" + biome + ".json")).getAsJsonObject().getAsJsonObject("effects");
            String loop = effects.get("ambient_sound").getAsString(), far = effects.getAsJsonObject("additions_sound").get("sound").getAsString();
            ctx.assertTrue(ModSounds.ALL.containsKey(loop.substring(6)) && far.equals(loop + ".far"), biome + " suena a " + loop);
        }
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void openDimensionsHaveTheirOwnSky(TestContext ctx) {
        for (ServerWorld world : ctx.getWorld().getServer().getWorlds()) {
            Identifier id = world.getRegistryKey().getValue();
            if (!id.getNamespace().equals("mimod")) continue;
            ctx.assertTrue(world.getDimension().hasCeiling() != SkyDefinition.DIMENSIONS.contains(id.getPath()), "Cielo de " + id);
        }
        Set<Integer> zeniths = new HashSet<>();
        for (String name : SkyDefinition.DIMENSIONS) {
            SkyDefinition sky = SkyDefinition.load(name);
            ctx.assertTrue(zeniths.add(sky.zenith()[0]) && sky.layers().size() >= 4 && sky.stars().count() > 500, "Cielo pobre o repetido: " + name);
            for (SkyDefinition.Layer layer : sky.layers()) {
                ctx.assertTrue(exists("assets/mimod/textures/environment/" + layer.texture() + ".png"), name + ": falta " + layer.texture());
                ctx.assertTrue(layer.band() ? layer.high() > layer.low() && layer.repeat() == Math.round(layer.repeat()) : layer.size() > 5, name + ": " + layer);
            }
            ctx.assertTrue(sky.gradient(200, -40, 1, 0x123456) == 0x123456, "El horizonte de " + name + " no se funde con la niebla");
            ctx.assertTrue(sky.gradient(200, 90, 1, 0x123456) == sky.zenith()[0], "Cénit de " + name);
        }
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void itemTexturesAreDistinct(TestContext ctx) {
        List<String> errors = new ArrayList<>();
        Map<Integer, String> seen = new HashMap<>();
        Path folder = res("assets/mimod/textures/item");
        try (var files = Files.walk(folder)) {
            for (Path png : files.filter(p -> p.toString().endsWith(".png")).toList()) {
                String name = folder.relativize(png).toString();
                byte[] data = Files.readAllBytes(png);
                int width = ByteBuffer.wrap(data, 16, 4).getInt(), height = ByteBuffer.wrap(data, 20, 4).getInt();
                if (width != height || width != 16 && width != 32 && width != 64) errors.add(name + " mide " + width + "×" + height);
                String twin = seen.put(Arrays.hashCode(data), name);
                if (twin != null) errors.add(name + " es igual que " + twin);
            }
        } catch (IOException e) {
            errors.add(e.getMessage());
        }
        ctx.assertTrue(errors.isEmpty() && seen.size() > 500, "Texturas de objeto: " + seen.size() + " " + errors);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void creatureTexturesAreHighResolution(TestContext ctx) {
        List<String> low = new ArrayList<>();
        List<String> creatures = new ArrayList<>(List.of("abyssal_dragon"));
        try (var rigs = Files.list(res("assets/mimod/rigs"))) {
            rigs.map(p -> p.getFileName().toString().replace(".json", "")).forEach(creatures::add);
        } catch (IOException e) {
            low.add(e.getMessage());
        }
        ctx.assertTrue(creatures.size() > 140, "Faltan modelos: " + creatures.size());
        for (String creature : creatures) {
            Path rig = res("assets/mimod/rigs/" + creature + ".json");
            Path png = res("assets/mimod/textures/entity/" + creature + ".png");
            if (png == null) {
                low.add(creature + " (sin textura)");
                continue;
            }
            try {
                int width = ByteBuffer.wrap(Files.readAllBytes(png), 16, 4).getInt();
                int model = rig == null ? 128 : json(rig).getAsJsonArray("texture").get(0).getAsInt();   // dragón abisal: modelo propio de 128
                if (width != 2 * model) low.add(creature + " " + width + "/" + model);
            } catch (IOException e) {
                low.add(creature + " " + e.getMessage());
            }
        }
        ctx.assertTrue(low.isEmpty(), "Criaturas sin textura doble: " + low);
        ctx.complete();
    }

    /** Cada armadura del mod tiene modelo con volumen: las partes que pide ArmorModel, algo más que la cáscara en cada pieza e iconos de 32×32. */
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void armorHasItsOwnModel(TestContext ctx) {
        List<String> errors = new ArrayList<>();
        Set<String> sets = new HashSet<>();
        for (Item item : Registries.ITEM) {
            Identifier id = Registries.ITEM.getId(item);
            if (!(item instanceof ArmorItem armor) || !id.getNamespace().equals(DragonRealmMod.MOD_ID)) continue;
            String set = armor.getMaterial().value().layers().getFirst().getTexture(false).getPath().replaceAll(".*/|_layer_.*", "");
            sets.add(set);
            Path rig = res("assets/mimod/rigs/armor_" + set + ".json");
            if (rig == null || !exists("assets/mimod/textures/entity/armor_" + set + ".png") || !exists("assets/mimod/textures/entity/armor_" + set + "_glow.png")) {
                errors.add(id + " sin modelo");
                continue;
            }
            for (String path : switch (armor.getSlotType()) {
                case HEAD -> List.of("head", "hat");
                case CHEST -> List.of("body/chest", "right_arm", "left_arm");
                case LEGS -> List.of("body/belt", "right_leg/greave", "left_leg/greave");
                default -> List.of("right_leg/boot", "left_leg/boot");
            }) {
                JsonObject part = null;
                JsonArray parts = json(rig).getAsJsonArray("parts");
                for (String name : path.split("/")) {
                    part = parts.asList().stream().map(JsonElement::getAsJsonObject).filter(p -> p.get("name").getAsString().equals(name)).findFirst().orElse(null);
                    if (part == null) break;
                    parts = part.getAsJsonArray("children");
                }
                if (part == null) errors.add(id + " sin la parte " + path);
                else if (!path.equals("hat") && !path.equals("body/belt") && part.getAsJsonArray("boxes").size() + parts.size() < 2) errors.add(id + " sin volumen en " + path);
            }
            try {
                int width = ByteBuffer.wrap(Files.readAllBytes(res("assets/mimod/textures/item/" + id.getPath() + ".png")), 16, 4).getInt();
                if (width != 32) errors.add(id + " con icono de " + width);
            } catch (IOException e) {
                errors.add(id + " " + e.getMessage());
            }
        }
        ctx.assertTrue(sets.size() == 15, "Sets de armadura: " + sets);
        ctx.assertTrue(errors.isEmpty(), "Armaduras: " + errors);
        ctx.complete();
    }

    /** Lo que más costaba por tick: el susto de los jefes tiene un tope de rutas y las diarias se calculan una vez al día. */
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void costlySystemsAreLimited(TestContext ctx) {
        ServerWorld world = ctx.getWorld();
        BlockPos o = ctx.getAbsolutePos(new BlockPos(0, 1, 0));
        for (int x = 0; x < 8; x++) for (int z = 0; z < 8; z++) world.setBlockState(o.add(x, 0, z), Blocks.STONE.getDefaultState(), 2);
        for (int i = 0; i < 30; i++) ctx.spawnEntity(EntityType.COW, 1 + i % 6, 2, 1 + i / 6);
        var golem = ctx.spawnEntity(EntityType.IRON_GOLEM, 3, 2, 3);
        ctx.runAtTick(5, () -> {
            int walking = (int) ctx.getWorld().getEntitiesByClass(CowEntity.class, golem.getBoundingBox().expand(8), c -> !c.getNavigation().isIdle()).size();
            int fled = BigCreatures.scare(golem, 8);
            ctx.assertTrue(fled > 0 && fled <= BigCreatures.MAX_PATHS + walking, "Huyen " + fled + " de una vez");
            ctx.assertTrue(Quests.daily(500) == Quests.daily(500) && !Quests.daily(501).equals(Quests.daily(500)), "Las diarias se recalculan o no cambian de día");
            ctx.complete();
        });
    }

    /** Casa propia: dueño único, nivel por variedad de muebles, terreno protegido, ventajas y /casa con espera. */
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void playerHomeProtectsAndRewards(TestContext ctx) {
        ServerWorld world = ctx.getWorld();
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        BlockPos stone = ctx.getAbsolutePos(new BlockPos(4, 2, 4)), second = stone.add(2, 0, 0);
        for (int x = -4; x < 4; x++) for (int z = -4; z < 4; z++) world.setBlockState(stone.add(x, -1, z), Blocks.STONE.getDefaultState(), 2);
        ctx.assertTrue(PlayerHome.goHome(player) != null, "Vuelve a casa sin tenerla");
        for (BlockPos p : List.of(second, stone)) {
            world.setBlockState(p, PlayerHome.HOME_STONE.getDefaultState());
            PlayerHome.claim(player, p);
        }
        var home = PlayerHome.of(player);
        ctx.assertTrue(home != null && home.getPos().equals(stone)
                && ((PlayerHome.HomeEntity) world.getBlockEntity(second)).owner() == null, "Tiene dos casas o ninguna");
        world.removeBlock(second, false);
        var before = home.rescan(); // los tests vecinos pueden tener muebles a menos de 8 bloques
        var furniture = List.of(Blocks.CHEST, Blocks.FURNACE, Blocks.BOOKSHELF, Blocks.CRAFTING_TABLE, Blocks.GLASS, Blocks.GLOWSTONE,
                Blocks.ENCHANTING_TABLE, Blocks.CAMPFIRE, Blocks.OAK_STAIRS, Blocks.WHITE_CARPET, Blocks.POTTED_POPPY, Supplies.JAR);
        for (int i = 0; i < furniture.size(); i++) world.setBlockState(stone.add(-3 + i % 6, 0, i < 6 ? -3 : -2), furniture.get(i).getDefaultState(), 2 | 16);
        var after = home.rescan();
        var placed = EnumSet.complementOf(EnumSet.of(PlayerHome.Comfort.BED, PlayerHome.Comfort.DOOR,
                PlayerHome.Comfort.GARDEN));
        ctx.assertTrue(before.size() < 12 && after.containsAll(placed) && home.level() == PlayerHome.MAX_LEVEL, "Comodidades: " + before + " -> " + after);
        // protección: el creeper no rompe dentro, sí fuera
        BlockPos out = stone.up(PlayerHome.RADIUS + 6), in = stone.up(6);
        for (BlockPos p : List.of(in, out)) {
            world.setBlockState(p, Blocks.DIRT.getDefaultState(), 2);
            world.createExplosion(null, p.getX() + 0.5, p.getY() + 1.2, p.getZ() + 0.5, 2F, World.ExplosionSourceType.BLOCK);
        }
        ctx.assertTrue(world.getBlockState(in).isOf(Blocks.DIRT) && world.getBlockState(out).isAir(), "La explosión rompe dentro de casa o no rompe fuera");
        var zombie = EntityType.ZOMBIE.create(world);
        zombie.refreshPositionAndAngles(in, 0, 0);
        ctx.assertFalse(zombie.canSpawn(world, SpawnReason.NATURAL), "Aparecen monstruos en casa");
        // ventajas y vuelta
        PlayerHome.comfort(player);
        ctx.assertTrue(player.hasStatusEffect(StatusEffects.RESISTANCE) && PlayerHome.rest(player)
                && player.hasStatusEffect(StatusEffects.ABSORPTION), "La casa no da ventajas");
        player.teleport(world, stone.getX(), stone.getY() + 60, stone.getZ(), 0, 0);
        ctx.assertTrue(PlayerHome.goHome(player) == null && player.getBlockPos().isWithinDistance(stone, 4), "/casa no lleva a casa");
        ctx.assertTrue(PlayerHome.goHome(player) != null, "/casa sin espera");
        world.removeBlock(stone, false);
        ctx.assertTrue(PlayerHome.of(player) == null && !PlayerHome.protects(world, stone), "La casa sigue tras romper la piedra");
        world.removeBlock(in, false);
        removePlayer(ctx, player);
        ctx.complete();
    }

    /** Estaciones: orden y duración, cultivos, nieve de invierno que cuaja y se derrite, y colores. */
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void seasonsChangeCropsSnowAndColors(TestContext ctx) {
        var spring = Seasons.Season.SPRING;
        ctx.assertTrue(Seasons.at(0, 10) == spring && Seasons.at(10 * 24000L, 10) == Seasons.Season.SUMMER
                && Seasons.at(39 * 24000L, 10) == Seasons.Season.WINTER && Seasons.at(40 * 24000L, 10) == spring
                && Seasons.at(5, 0) == null && Seasons.daysLeft(9 * 24000L, 10) == 1, "Orden o duración de las estaciones");
        ServerWorld world = ctx.getWorld();
        long time = world.getTimeOfDay();
        BlockPos farm = ctx.getAbsolutePos(new BlockPos(2, 1, 2)), crop = farm.up();
        var wheat = (CropBlock) Blocks.WHEAT;
        for (int y = 2; y < 12; y++) world.setBlockState(farm.up(y), Blocks.AIR.getDefaultState(), 2 | 16);
        try {
            int[] grown = new int[4];
            for (var season : Seasons.Season.values()) {
                Seasons.skipTo(world, season);
                ctx.assertTrue(Seasons.current(world) == season, "skipTo no llega a " + season);
                for (int i = 0; i < 3000; i++) {
                    world.setBlockState(farm, Blocks.FARMLAND.getDefaultState().with(FarmlandBlock.MOISTURE, 7), 2 | 16);
                    world.setBlockState(crop, wheat.getDefaultState(), 2 | 16);
                    world.getBlockState(crop).randomTick(world, crop, world.random);
                    grown[season.ordinal()] += wheat.getAge(world.getBlockState(crop));
                }
            }
            ctx.assertTrue(grown[0] > grown[1] && grown[1] > grown[2] && grown[2] > grown[3] * 1.4, "Crecimiento por estación: " + Arrays.toString(grown));
            // otoño: cerca de la mitad de las cosechas dan un trigo de más; en las demás, ninguna
            Seasons.skipTo(world, Seasons.Season.AUTUMN);
            int extra = 0;
            for (int i = 0; i < 200; i++) if (Seasons.autumnCrop(world, crop, wheat.withAge(7)).isOf(Items.WHEAT)) extra++;
            ctx.assertTrue(extra > 60 && extra < 140 && Seasons.autumnCrop(world, crop, wheat.withAge(3)).isEmpty(), "Extra de otoño: " + extra);
            Seasons.skipTo(world, spring);
            ctx.assertTrue(Seasons.autumnCrop(world, crop, wheat.withAge(7)).isEmpty(), "Extra fuera de otoño");
            // nieve
            world.setBlockState(farm, Blocks.STONE.getDefaultState(), 2);
            world.setBlockState(crop, Blocks.AIR.getDefaultState(), 2);
            ctx.assertTrue(Seasons.settles(world, crop) && !Seasons.settles(world, farm), "La nieve no cuaja donde debe");
            var plains = world.getRegistryManager().get(RegistryKeys.BIOME).get(BiomeKeys.PLAINS);
            var desert = world.getRegistryManager().get(RegistryKeys.BIOME).get(BiomeKeys.DESERT);
            ctx.assertTrue(Seasons.isTemperate(plains) && !Seasons.isTemperate(desert), "Biomas templados mal elegidos");
            world.setBlockState(crop, Blocks.SNOW.getDefaultState().with(SnowBlock.LAYERS, 2), 2);
            boolean temperateHere = Seasons.isTemperate(world.getBiome(crop).value());
            world.getBlockState(crop).randomTick(world, crop, world.random);
            world.getBlockState(crop).randomTick(world, crop, world.random);
            ctx.assertTrue(world.getBlockState(crop).isAir() == temperateHere, "La nieve no se derrite en primavera");
        } finally {
            world.setTimeOfDay(time);
            world.getEntitiesByClass(ItemEntity.class, new Box(crop).expand(4), e -> true).forEach(Entity::discard);
        }
        for (var season : Seasons.Season.values())
            ctx.assertTrue(Seasons.tint(season, 0x59AE30, true) >>> 24 == 0, "Color fuera de rango en " + season);
        ctx.assertTrue(Seasons.tint(Seasons.Season.SUMMER, 0x59AE30, true) == 0x59AE30
                && (Seasons.tint(Seasons.Season.AUTUMN, 0x59AE30, true) >> 16) > 0xA0, "Las hojas de otoño no son naranjas");
        ctx.complete();
    }

    /** La guía se da una vez, cada capítulo tiene texto con sus teclas e icono, y los primeros pasos se marcan solos. */
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void guideBookTracksTheFirstSteps(TestContext ctx) throws IOException {
        var lang = JsonParser.parseString(Files.readString(res("assets/mimod/lang/en_us.json"))).getAsJsonObject();
        for (var chapter : Guide.CHAPTERS) {
            ctx.assertTrue(lang.has(chapter.key()) && lang.has(chapter.key() + ".text"), "Capítulo sin texto: " + chapter.id());
            int slots = lang.get(chapter.key() + ".text").getAsString().split("%s", -1).length - 1;
            ctx.assertTrue(slots == chapter.keys().size(), chapter.id() + ": " + slots + " huecos y " + chapter.keys().size() + " teclas");
            ctx.assertTrue(chapter.keys().stream().allMatch(k -> lang.has("key.mimod." + k)), "Tecla sin nombre en " + chapter.id());
            ctx.assertTrue(Registries.ITEM.containsId(Identifier.of(chapter.icon())), "Icono inexistente: " + chapter.icon());
        }
        for (var step : Guide.FirstStep.values()) ctx.assertTrue(lang.has(step.key()), "Paso sin texto: " + step);
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        player.getInventory().clear();
        Guide.give(player);
        int before = player.getInventory().count(ModItems.GUIDE_BOOK);
        ctx.assertTrue(!Guide.give(player) && player.getInventory().count(ModItems.GUIDE_BOOK) == before, "La guía se da dos veces");
        ctx.assertTrue(Guide.doneBits(player) == 0, "Pasos hechos de fábrica: " + Guide.doneBits(player));
        Artifacts.inventory(player).setStack(0, new ItemStack(Items.STICK));
        Magic.learn(player, Magic.Spell.FIREBALL);
        int bits = Guide.doneBits(player);
        ctx.assertTrue(Guide.FirstStep.ARTIFACT.in(bits) && Guide.FirstStep.SPELL.in(bits)
                && !Guide.FirstStep.BOSS.in(bits), "Los pasos no se marcan: " + bits);
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void skillTreeAndArmorRequirements(TestContext ctx) {
        ItemStack ultimateStack = new ItemStack(BossFragments.ULTIMATE_ARMOR.get(1));
        int iron = ArmorRequirements.requirement(new ItemStack(Items.IRON_CHESTPLATE));
        int diamond = ArmorRequirements.requirement(new ItemStack(Items.DIAMOND_CHESTPLATE));
        int netherite = ArmorRequirements.requirement(new ItemStack(Items.NETHERITE_HELMET));
        int ultimate = ArmorRequirements.requirement(ultimateStack);
        ctx.assertTrue(iron == 0 && diamond > 0 && netherite > diamond && ultimate > netherite,
                "Requisitos raros: " + iron + " " + diamond + " " + netherite + " " + ultimate);
        var option = ServerConfig.Option.ARMOR_REQUIREMENTS;
        ServerConfig.set(ctx.getWorld().getServer(), option, 0);
        int off = ArmorRequirements.requirement(ultimateStack);
        ServerConfig.set(ctx.getWorld().getServer(), option, 1);
        ctx.assertTrue(off == 0, "La opción no apaga los requisitos");
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        player.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.NETHERITE_CHESTPLATE));
        ctx.assertTrue(ArmorRequirements.penalize(player) == 1 && player.hasStatusEffect(StatusEffects.SLOWNESS), "La armadura no pesa");
        ctx.assertTrue(SkillTree.points(player) == 0 && !SkillTree.learn(player, "strength"), "Aprende sin puntos");
        Skills.add(player, Skills.Line.COMBAT, 20000);
        ctx.assertTrue(ArmorRequirements.unmet(player) == 0, "Con nivel sigue pesando");
        int points = SkillTree.points(player);
        ctx.assertTrue(!SkillTree.learn(player, "vitality"), "Aprende sin el nodo anterior");
        ctx.assertTrue(SkillTree.learn(player, "strength") && SkillTree.points(player) == points - 1, "No gasta el punto");
        ctx.assertTrue(player.getAttributeInstance(EntityAttributes.GENERIC_ATTACK_DAMAGE)
                .getModifier(id("tree_strength")) != null, "Fuerza sin modificador");
        ctx.assertTrue(SkillTree.learn(player, "vitality") && SkillTree.learn(player, "bearer")
                && ArmorRequirements.requirement(player, ultimateStack) == ultimate - SkillTree.BEARER_REDUCTION,
                "El portador no baja el requisito");
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void petsLearnAbilitiesWithLevel(TestContext ctx) {
        ctx.assertTrue(PetAbilities.known(1, 5, false).isEmpty(), "Nivel 1 ya sabe algo");
        ctx.assertTrue(PetAbilities.known(5, 5, false).size() == 3, "Al máximo no sabe todo");
        ctx.assertTrue(!PetAbilities.known(10, 10, true).contains(PetAbilities.Ability.BREATH), "El dragón repite aliento");
        var all = PetAbilities.known(5, 5, false);
        ctx.assertTrue(PetAbilities.choose(all, 4) == PetAbilities.Ability.ROAR, "Con muchos enemigos no ruge");
        ctx.assertTrue(PetAbilities.choose(all, 1) == PetAbilities.Ability.BREATH, "Con uno no usa aliento");
        ctx.assertTrue(PetAbilities.choose(PetAbilities.known(2, 5, false), 1) == PetAbilities.Ability.CHARGE, "No embiste");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void endlessTowerGetsHarderAndHasBosses(TestContext ctx) {
        ctx.assertTrue(EndlessTower.mobCount(1) == 3 && EndlessTower.mobCount(15) > 3
                && EndlessTower.mobCount(999) == 12, "Número de monstruos raro");
        ctx.assertTrue(EndlessTower.mobLevel(30) > EndlessTower.mobLevel(1), "El nivel no sube");
        ctx.assertTrue(EndlessTower.isBossFloor(5) && !EndlessTower.isBossFloor(4), "Pisos de jefe mal");
        ServerWorld world = ctx.getWorld();
        BlockPos origin = ctx.getAbsolutePos(new BlockPos(0, 2, 0));
        EndlessTower.buildFloor(world, origin, 5);
        ctx.assertTrue(!world.getBlockState(origin.down()).isAir() && world.getBlockState(origin.add(2, 1, 2)).isAir(), "La sala no se construye");
        var mobs = EndlessTower.spawnFloor(world, origin, 5, world.random);
        ctx.assertTrue(mobs.size() == EndlessTower.mobCount(5) + 1, "El piso 5 no trae jefe: " + mobs.size());
        ctx.assertTrue(mobs.stream().allMatch(m -> m.getCommandTags().contains(EndlessTower.TAG)), "Monstruos sin marca");
        mobs.forEach(Entity::discard);
        ctx.assertTrue(EndlessTower.reward(10).size() >= 2, "El piso de jefe no da premio extra");
        var player = survivalPlayer(ctx, 2);
        ctx.assertTrue(EndlessTower.record(player, 7) && !EndlessTower.record(player, 3)
                && player.getAttachedOrElse(EndlessTower.BEST, 0) == 7, "El récord no se guarda");
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void healthWeaponsCountFromTheInventory(TestContext ctx) {
        var player = survivalPlayer(ctx, 2);
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        sword.set(DataComponentTypes.ATTRIBUTE_MODIFIERS, AttributeModifiersComponent.builder()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, new EntityAttributeModifier(
                        id("test_hp"), 4, EntityAttributeModifier.Operation.ADD_VALUE),
                        AttributeModifierSlot.MAINHAND).build());
        player.getInventory().selectedSlot = 0;
        player.getInventory().main.set(5, sword);
        float base = player.getMaxHealth();
        CraftRarity.applyCarriedHealth(player);
        ctx.assertTrue(player.getMaxHealth() == base + 4, "La vida del arma no cuenta en el inventario: " + player.getMaxHealth());
        player.getInventory().main.set(5, ItemStack.EMPTY);
        player.getInventory().main.set(0, sword);
        CraftRarity.applyCarriedHealth(player);
        ctx.assertTrue(player.getMaxHealth() == base, "Cuenta doble el arma de la mano");
        for (int i = 1; i < 36; i++) player.getInventory().main.set(i, sword.copy());
        CraftRarity.applyCarriedHealth(player);
        int cap = 2 * ServerConfig.get(ServerConfig.Option.CARRIED_HEARTS);
        ctx.assertTrue(player.getMaxHealth() == base + cap, "La vida del inventario no tiene tope: " + player.getMaxHealth());
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void worldEventsRollAndApplyTheirEffects(TestContext ctx) {
        var counts = new HashMap<String, Integer>();
        var random = Random.create(3);
        for (int i = 0; i < 2000; i++) counts.merge(String.valueOf(WorldEvents.roll(random)), 1, Integer::sum);
        ctx.assertTrue(counts.size() == 7 && counts.get("null") > 1050, "Reparto de eventos raro: " + counts);
        int early = 0, late = 0;
        for (int i = 0; i < 2000; i++) {
            var a = WorldEvents.roll(random, 0);
            var b = WorldEvents.roll(random, 5);
            if (a == WorldEvents.Type.BLOOD_MOON || a == WorldEvents.Type.VOID_INVASION) early++;
            if (b == WorldEvents.Type.BLOOD_MOON || b == WorldEvents.Type.VOID_INVASION) late++;
        }
        ctx.assertTrue(late > early * 2, "Los eventos con monstruos no aumentan con los días: " + early + " → " + late);
        ctx.assertTrue(DimensionEvents.odds("overworld", 5) < DimensionEvents.odds("overworld", 0)
                && DimensionEvents.odds("void_lands", 5) >= 4, "Las hordas de dimensión no aumentan con los días");
        ServerWorld world = ctx.getWorld();
        var zombie = ctx.spawnEntity(EntityType.ZOMBIE, 1, 2, 1);
        WorldEvents.bloodMoon(zombie);
        ctx.assertTrue(zombie.hasStatusEffect(StatusEffects.STRENGTH), "La luna de sangre no fortalece");
        zombie.discard();
        ctx.setBlockState(new BlockPos(3, 1, 3), Blocks.STONE);
        BlockPos ground = ctx.getAbsolutePos(new BlockPos(3, 2, 3));
        var drop = WorldEvents.meteor(world, ground);
        ctx.assertTrue(!drop.getStack().isEmpty() && world.getBlockState(ground.down()).isOf(Blocks.MAGMA_BLOCK), "El meteorito no deja mineral ni magma");
        drop.discard();
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        int spawned = WorldEvents.invade(world, player);
        var invaders = world.getEntitiesByClass(MobEntity.class, player.getBoundingBox().expand(48),
                e -> e.getCommandTags().contains(WorldEvents.INVADER_TAG));
        ctx.assertTrue(spawned >= 1 && invaders.size() >= spawned, "La invasión no trae enemigos del vacío");
        invaders.forEach(MobEntity::discard);
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void explorerCompassSearchesModStructures(TestContext ctx) {
        var structures = ctx.getWorld().getRegistryManager().get(RegistryKeys.STRUCTURE);
        var tag = structures.getEntryList(Dungeons.EXPLORABLE);
        ctx.assertTrue(tag.isPresent() && tag.get().size() == 68, "La etiqueta mimod:explorable no tiene las 68 estructuras");
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        player.setStackInHand(Hand.MAIN_HAND, new ItemStack(Dungeons.EXPLORER_COMPASS));
        player.getMainHandStack().use(ctx.getWorld(), player, Hand.MAIN_HAND);
        ctx.assertTrue(player.getItemCooldownManager().isCoolingDown(Dungeons.EXPLORER_COMPASS), "La brújula no se usó");
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 2400)
    public void unemployedVillagerTakesTheTotemAltar(TestContext ctx) {
        var pois = ctx.getWorld().getRegistryManager().get(RegistryKeys.POINT_OF_INTEREST_TYPE);
        for (var key : List.of(ModVillagers.JEWELER_POI, ModVillagers.TOTEM_CARVER_POI)) {
            ctx.assertTrue(pois.entryOf(key).isIn(PointOfInterestTypeTags.ACQUIRABLE_JOB_SITE),
                    "Los aldeanos no buscan " + key.getValue() + " como trabajo");
        }
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) ctx.setBlockState(new BlockPos(x, 1, z), Blocks.STONE);
        // Paredes: si el aldeano se cae de la plataforma, el test falla al azar.
        for (int i = 0; i < 5; i++) for (int y = 2; y <= 3; y++) for (var p : List.of(new BlockPos(i, y, 0), new BlockPos(i, y, 4), new BlockPos(0, y, i), new BlockPos(4, y, i)))
            ctx.setBlockState(p, Blocks.GLASS);
        ctx.setBlockState(new BlockPos(1, 2, 1), ModVillagers.TOTEM_ALTAR);
        var villager = ctx.spawnEntity(EntityType.VILLAGER, 3, 2, 3);
        ctx.runAtEveryTick(() -> {
            if (villager.getVillagerData().getProfession() != ModVillagers.TOTEM_CARVER) return;
            villager.discard();
            ctx.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void newVillagersWorkAtTheirStationAndTrade(TestContext ctx) {
        var poi = PointOfInterestTypes.getTypeForState(Gems.RUNIC_ENCHANTER.getDefaultState());
        ctx.assertTrue(poi.isPresent() && poi.get().matchesKey(ModVillagers.JEWELER_POI), "El encantador rúnico no es la mesa del joyero");
        var altar = PointOfInterestTypes.getTypeForState(ModVillagers.TOTEM_ALTAR.getDefaultState());
        ctx.assertTrue(altar.isPresent() && altar.get().matchesKey(ModVillagers.TOTEM_CARVER_POI), "El altar no es la mesa del tallador");
        var villager = EntityType.VILLAGER.create(ctx.getWorld());
        for (var profession : List.of(ModVillagers.JEWELER, ModVillagers.TOTEM_CARVER)) {
            var levels = TradeOffers.PROFESSION_TO_LEVELED_TRADE.get(profession);
            ctx.assertTrue(levels != null && levels.size() == 5, "Faltan niveles de trueque");
            for (var factories : levels.values()) {
                for (var factory : factories) ctx.assertTrue(factory.create(villager, ctx.getWorld().random) != null, "Trueque vacío");
            }
        }
        var first = TradeOffers.PROFESSION_TO_LEVELED_TRADE.get(ModVillagers.TOTEM_CARVER).get(5)[0]
                .create(villager, ctx.getWorld().random);
        ctx.assertTrue(Totems.DEATH.contains(first.getSellItem().getItem()), "El tallador maestro debe vender tótems que salvan de morir");
        ctx.complete();
    }

    // ------------------------------------------------------------------ pociones

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void combinedPotionsBrewAndHaveSeveralEffects(TestContext ctx) {
        var brewing = ctx.getWorld().getBrewingRecipeRegistry();
        record Case(RegistryEntry<Potion> in, Item ingredient,
                    RegistryEntry<Potion> out) {}
        for (Case c : List.of(new Case(Potions.STRENGTH, Items.SUGAR, ModPotions.BERSERKER),
                new Case(Potions.REGENERATION, Items.IRON_INGOT, ModPotions.GUARDIAN),
                new Case(Potions.NIGHT_VISION, Items.PRISMARINE_CRYSTALS, ModPotions.EXPLORER),
                new Case(Potions.FIRE_RESISTANCE, Items.GHAST_TEAR, ModPotions.PHOENIX),
                new Case(Potions.INVISIBILITY, Items.RABBIT_FOOT, ModPotions.SHADOW),
                new Case(Potions.SLOW_FALLING, ModItems.VOID_SHARD, ModPotions.VOID_WALKER),
                new Case(Potions.NIGHT_VISION, Items.AMETHYST_SHARD, ModPotions.MINER),
                new Case(ModPotions.BERSERKER, Items.BLAZE_ROD, ModPotions.DRAGON_FURY),
                new Case(Potions.WEAKNESS, Items.WITHER_ROSE, ModPotions.DECAY))) {
            ItemStack input = PotionContentsComponent.createStack(Items.POTION, c.in());
            ItemStack result = brewing.craft(new ItemStack(c.ingredient()), input);
            var contents = result.get(DataComponentTypes.POTION_CONTENTS);
            ctx.assertTrue(contents != null && contents.matches(c.out()), c.ingredient() + " no da " + c.out().getIdAsString());
            ctx.assertTrue(c.out().value().getEffects().size() >= 2, c.out().getIdAsString() + " no combina efectos");

            // Nivel II con piedra luminosa: cada efecto sube un nivel y dura 2/3 de la normal.
            var strong = ModPotions.STRONG.get(c.out());
            ItemStack strongStack = brewing.craft(new ItemStack(Items.GLOWSTONE_DUST), result);
            var strongContents = strongStack.get(DataComponentTypes.POTION_CONTENTS);
            ctx.assertTrue(strongContents != null && strongContents.matches(strong), c.out().getIdAsString() + " no tiene nivel II");
            var normalEffects = c.out().value().getEffects();
            var strongEffects = strong.value().getEffects();
            for (int i = 0; i < normalEffects.size(); i++) {
                ctx.assertTrue(strongEffects.get(i).getAmplifier() == normalEffects.get(i).getAmplifier() + 1
                        && strongEffects.get(i).getDuration() * 3 / 2 == normalEffects.get(i).getDuration(), strong.getIdAsString() + " mal calculada");
            }
        }
        var berserker = ModPotions.BERSERKER.value().getEffects().getFirst();
        ctx.assertTrue(berserker.getDuration() == 5400, "La poción del berserker debía durar 4:30, dura " + berserker.getDuration());
        ctx.complete();
    }

    // ------------------------------------------------------------------ misiones

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void questTargetsAndRewardsExist(TestContext ctx) {
        var server = ctx.getWorld().getServer();
        for (Quest quest : Quests.ALL) {
            boolean exists = switch (quest.type()) {
                case KILL -> Registries.ENTITY_TYPE.containsId(quest.target());
                case OBTAIN -> Registries.ITEM.containsId(quest.target());
                case VISIT -> server.getWorld(RegistryKey.of(RegistryKeys.WORLD, quest.target())) != null
                        || server.getRegistryManager().get(RegistryKeys.BIOME).containsId(quest.target());
                case EXPLORE -> server.getRegistryManager().get(RegistryKeys.STRUCTURE).containsId(quest.target());
            };
            ctx.assertTrue(exists, "Objetivo inexistente: " + quest.id());
            ctx.assertTrue(Registries.ITEM.containsId(quest.reward()), "Recompensa inexistente: " + quest.id());
        }
        ctx.assertTrue(Quests.ALL.stream().map(Quest::id).distinct().count() == Quests.ALL.size(), "Ids de misión repetidos");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void questsTrackKillsAndItemsAndGiveRewards(TestContext ctx) {
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        player.getInventory().clear();
        Quest zombies = Quests.ALL.stream().filter(q -> q.id().equals("kill_minecraft_zombie")).findFirst().orElseThrow();
        Quest diamonds = Quests.ALL.stream().filter(q -> q.id().equals("obtain_minecraft_diamond")).findFirst().orElseThrow();
        ZombieEntity zombie = EntityType.ZOMBIE.create(ctx.getWorld());
        for (int i = 0; i < 9; i++) QuestManager.onKill(player, zombie);
        ctx.assertTrue(QuestManager.progress(player).get(zombies) == 9 && !QuestManager.progress(player).isDone(zombies), "Progreso 9/10");
        QuestManager.onKill(player, zombie);
        ctx.assertTrue(QuestManager.progress(player).isDone(zombies), "Misión de zombis sin completar");
        ctx.assertTrue(player.getInventory().count(zombies.rewardStack().getItem()) == zombies.rewardCount(), "Sin recompensa de la misión de zombis");

        player.getInventory().insertStack(new ItemStack(Items.DIAMOND, 3));
        QuestManager.checkPlayer(player);
        ctx.assertTrue(QuestManager.progress(player).get(diamonds) == 3, "Progreso de diamantes: " + QuestManager.progress(player).get(diamonds));
        player.getInventory().insertStack(new ItemStack(Items.DIAMOND, 2));
        QuestManager.checkPlayer(player);
        ctx.assertTrue(QuestManager.progress(player).isDone(diamonds), "Misión de diamantes sin completar");
        QuestManager.onKill(player, zombie);
        ctx.assertTrue(player.getInventory().count(zombies.rewardStack().getItem()) == zombies.rewardCount(), "Recompensa repetida");
        removePlayer(ctx, player);
        ctx.complete();
    }

    // ------------------------------------------------------------------ Abismo de Sculk

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 600)
    public void sculkPortalLeadsToTheSculkAbyss(TestContext ctx) {
        BlockPos bottom = buildFrame(ctx, ModBlocks.SCULK_OBSIDIAN);
        ignite(ctx, ModPortals.VOID_LANDS, bottom, false);
        ignite(ctx, ModPortals.SCULK_ABYSS, bottom, true);
        assertInteriorIs(ctx, ModBlocks.SCULK_PORTAL);
        ServerWorld abyss = ctx.getWorld().getServer().getWorld(DragonRealmMod.SCULK_ABYSS);
        ctx.assertTrue(abyss != null && abyss.getDimension().hasCeiling(), "No existe la dimensión mimod:sculk_abyss con techo");
        Set<String> biomes = new HashSet<>();
        abyss.getChunkManager().getChunkGenerator().getBiomeSource().getBiomes()
                .forEach(b -> biomes.add(b.getKey().orElseThrow().getValue().toString()));
        ctx.assertTrue(biomes.equals(Set.of("mimod:sculk_caverns", "mimod:echo_hollows", "mimod:silent_depths")), "Biomas: " + biomes);
        PigEntity pig = ctx.spawnEntity(EntityType.PIG, new BlockPos(1, 2, 1));
        ctx.addInstantFinalTask(() -> {
            ctx.assertTrue(pig.isRemoved(), "El cerdo sigue en el overworld");
            int y = RealmState.get(ctx.getWorld().getServer()).getHubY(DragonRealmMod.SCULK_ABYSS);
            ctx.assertTrue(y > abyss.getSeaLevel() && y < 120, "Hub fuera de las cavernas: y=" + y);
            ctx.assertTrue(abyss.getBlockState(new BlockPos(0, y, 4)).isOf(ModBlocks.SCULK_PORTAL), "Falta el portal de vuelta");
            ctx.assertTrue(abyss.getBlockState(new BlockPos(0, y + 1, 0)).isAir(), "No hay hueco para el jugador en el hub");
        });
    }

    // ------------------------------------------------------------------ artefactos

    private static ItemStack artifact(Item item, CraftRarity rarity) {
        ItemStack stack = new ItemStack(item);
        stack.set(CraftRarity.COMPONENT, rarity.ordinal());
        return stack;
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void artifactsRaiseMaxHealthByRarity(TestContext ctx) {
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        ArtifactInventory inventory = Artifacts.inventory(player);
        inventory.setStack(0, artifact(ModItems.LIFE_RING, CraftRarity.COMMON));
        inventory.setStack(3, artifact(ModItems.VOID_BELT, CraftRarity.COMMON));
        Artifacts.update(player);
        ctx.assertTrue(player.getMaxHealth() == 28, "Anillo (+2) y cinturón (+6): vida máxima " + player.getMaxHealth());
        inventory.setStack(3, artifact(ModItems.VOID_BELT, CraftRarity.MYTHIC));
        Artifacts.update(player);
        ctx.assertTrue(player.getMaxHealth() == 32, "Cinturón mítico (+10): vida máxima " + player.getMaxHealth());
        player.setHealth(32);
        inventory.clear();
        Artifacts.update(player);
        ctx.assertTrue(player.getMaxHealth() == 20 && player.getHealth() == 20, "Sin artefactos: " + player.getHealth() + "/" + player.getMaxHealth());
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void artifactSlotsOnlyAcceptTheirType(TestContext ctx) {
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        ArtifactInventory inventory = Artifacts.inventory(player);
        ArtifactScreenHandler handler = new ArtifactScreenHandler(1, player.getInventory(), inventory);
        ctx.assertTrue(handler.slots.get(0).canInsert(new ItemStack(ModItems.ECHO_RING)), "La ranura de anillo admite anillos");
        ctx.assertTrue(!handler.slots.get(0).canInsert(new ItemStack(ModItems.VOID_BELT)), "La ranura de anillo no admite cinturones");
        ctx.assertTrue(!handler.slots.get(4).canInsert(new ItemStack(Items.DIAMOND)), "Un diamante no es un artefacto");
        // Mayúsculas+clic desde la barra rápida (ranuras 32-40 del menú) los coloca en su sitio.
        int hotbar = 5 + 27;
        player.getInventory().setStack(0, new ItemStack(ModItems.DRAGON_TALISMAN));
        player.getInventory().setStack(1, new ItemStack(ModItems.LIFE_RING));
        player.getInventory().setStack(2, new ItemStack(ModItems.ECHO_RING));
        player.getInventory().setStack(3, new ItemStack(Items.DIAMOND));
        for (int i = 0; i < 4; i++) handler.quickMove(player, hotbar + i);
        ctx.assertTrue(inventory.getStack(4).isOf(ModItems.DRAGON_TALISMAN) && inventory.getStack(0).isOf(ModItems.LIFE_RING)
                && inventory.getStack(1).isOf(ModItems.ECHO_RING), "Los artefactos no fueron a su ranura");
        ctx.assertTrue(player.getInventory().getStack(3).isOf(Items.DIAMOND), "El diamante debía quedarse");
        handler.quickMove(player, 4);
        ctx.assertTrue(inventory.getStack(4).isEmpty() && player.getInventory().contains(new ItemStack(ModItems.DRAGON_TALISMAN)),
                "Mayúsculas+clic en la ranura devuelve el talismán al inventario");

        // Se guardan con el jugador.
        var ops = ctx.getWorld().getRegistryManager().getOps(NbtOps.INSTANCE);
        var nbt = ArtifactInventory.CODEC.encodeStart(ops, inventory).getOrThrow();
        ArtifactInventory loaded = ArtifactInventory.CODEC.parse(ops, nbt).getOrThrow();
        ctx.assertTrue(loaded.getStack(0).isOf(ModItems.LIFE_RING) && loaded.getStack(1).isOf(ModItems.ECHO_RING)
                && loaded.getStack(4).isEmpty(), "Las ranuras no se guardan bien");
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void artifactsDropOnDeath(TestContext ctx) {
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        Artifacts.inventory(player).setStack(2, new ItemStack(ModItems.VITALITY_AMULET));
        player.kill();
        ctx.assertTrue(Artifacts.inventory(player).isEmpty(), "Las ranuras debían vaciarse al morir");
        ctx.expectItem(ModItems.VITALITY_AMULET);
        removePlayer(ctx, player);
        ctx.complete();
    }

    // ------------------------------------------------------------------ menas y sus armaduras

    /** Cuenta la mena en un bloque de 6x6 chunks: como mucho 1 por chunk y no en todos. */
    private static void assertSparseOre(TestContext ctx, String dimension, Block ore, int firstChunkX, int firstChunkZ) {
        ServerWorld world = ctx.getWorld().getServer().getWorld(RegistryKey.of(RegistryKeys.WORLD, Identifier.of(dimension)));
        int chunks = 0, withOre = 0;
        for (int cx = 0; cx < 6; cx++) for (int cz = 0; cz < 6; cz++) {
            var chunk = world.getChunk(firstChunkX + cx, firstChunkZ + cz);
            int count = 0;
            for (var section : chunk.getSectionArray()) {
                if (section.isEmpty() || !section.hasAny(state -> state.isOf(ore))) continue;
                for (int x = 0; x < 16; x++) for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) {
                    if (section.getBlockState(x, y, z).isOf(ore)) count++;
                }
            }
            ctx.assertTrue(count <= 1, ore + ": " + count + " en el chunk " + chunk.getPos());
            chunks++;
            if (count == 1) withOre++;
        }
        ctx.assertTrue(withOre > 0 && withOre < chunks, ore + " aparece en " + withOre + " de " + chunks + " chunks");
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 1200)
    public void dimensionOresAreOnePerChunkAndNotEverywhere(TestContext ctx) {
        assertSparseOre(ctx, "mimod:void_lands", ModBlocks.UMBRITE_ORE, 40, 40);
        assertSparseOre(ctx, "mimod:dragon_realm", ModBlocks.DRACONITE_ORE, -3, -3);
        assertSparseOre(ctx, "mimod:sculk_abyss", ModBlocks.RESONITE_ORE, 40, 40);
        // En el End normal (mismo bioma que el Reino del Dragón) no debe aparecer draconita.
        ServerWorld end = ctx.getWorld().getServer().getWorld(World.END);
        if (end != null) {
            for (int cx = -3; cx < 3; cx++) for (int cz = -3; cz < 3; cz++) {
                for (var section : end.getChunk(cx, cz).getSectionArray()) {
                    ctx.assertTrue(section.isEmpty() || !section.hasAny(state -> state.isOf(ModBlocks.DRACONITE_ORE)), "Hay draconita en el End");
                }
            }
        }
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void gemArmorIsCraftedFromDiamondArmor(TestContext ctx) {
        var recipes = ctx.getWorld().getRecipeManager();
        int[] gems = {2, 4, 3, 2};
        for (List<Item> set : List.of(ModItems.UMBRITE_ARMOR, ModItems.DRACONITE_ARMOR, ModItems.RESONITE_ARMOR)) {
            for (int i = 0; i < 4; i++) {
                Identifier id = Registries.ITEM.getId(set.get(i));
                var recipe = recipes.get(id);
                ctx.assertTrue(recipe.isPresent(), "Falta la receta de " + id);
                var ingredients = recipe.get().value().getIngredients();
                ctx.assertTrue(ingredients.size() == 1 + gems[i], id + " usa " + (ingredients.size() - 1) + " gemas");
            }
            ctx.assertTrue(((ArmorItem) set.get(1)).getProtection() == 8, "El peto debía tener 8 de defensa");
        }
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void overworldGemsHaveOresGearAndSetBonus(TestContext ctx) {
        var recipes = ctx.getWorld().getRecipeManager();
        var placed = ctx.getWorld().getRegistryManager().get(RegistryKeys.PLACED_FEATURE);
        var effects = List.of(StatusEffects.REGENERATION, StatusEffects.WATER_BREATHING,
                StatusEffects.STRENGTH);
        var slots = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                EquipmentSlot.LEGS, EquipmentSlot.FEET);
        for (var gem : OverworldGems.Gem.values()) {
            ctx.assertTrue(gem.ore.getDefaultState().isToolRequired() && gem.deepslateOre.getDefaultState().isToolRequired(), gem.id + ": la mena no pide pico");
            ctx.assertTrue(placed.containsId(id(gem.id + "_ore")), "Falta la generación de " + gem.id);
            ctx.assertTrue(((ArmorItem) gem.armor.get(1)).getProtection() == 8, gem.id + ": el peto debía tener 8 de defensa");
            for (Item item : Iterables.concat(gem.armor, gem.tools)) {
                ctx.assertTrue(recipes.get(Registries.ITEM.getId(item)).isPresent(), "Falta la receta de " + item);
            }
            for (var kind : OreWeapons.Kind.values()) {
                ctx.assertTrue(Registries.ITEM.containsId(id(gem.id + "_" + kind.name().toLowerCase())), "Falta el arma " + kind + " de " + gem.id);
            }
            ServerPlayerEntity player = survivalPlayer(ctx, 2);
            for (int i = 0; i < 4; i++) player.equipStack(slots.get(i), new ItemStack(gem.armor.get(i)));
            ArmorSets.tick(player, true);
            ctx.assertTrue(player.hasStatusEffect(effects.get(gem.ordinal())), gem.id + ": el set completo no da su bonus");
            removePlayer(ctx, player);
        }
        ctx.complete();
    }

    // ------------------------------------------------------------------ encantamientos

    private static RegistryEntry<Enchantment> enchantment(TestContext ctx, String name) {
        return ctx.getWorld().getRegistryManager().get(RegistryKeys.ENCHANTMENT)
                .getEntry(RegistryKey.of(RegistryKeys.ENCHANTMENT, id(name))).orElseThrow();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void modEnchantmentsWork(TestContext ctx) {
        for (String name : List.of("lifesteal", "venom", "frost", "vitality", "swiftness", "wisdom")) enchantment(ctx, name);
        ZombieEntity zombie = ctx.spawnMob(EntityType.ZOMBIE, new BlockPos(1, 2, 1));
        zombie.setAiDisabled(true);
        ItemStack chest = new ItemStack(Items.IRON_CHESTPLATE);
        chest.addEnchantment(enchantment(ctx, "vitality"), 3);
        zombie.equipStack(EquipmentSlot.CHEST, chest);

        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.addEnchantment(enchantment(ctx, "venom"), 2);
        player.setStackInHand(Hand.MAIN_HAND, sword);
        PigEntity pig = ctx.spawnMob(EntityType.PIG, new BlockPos(2, 2, 1));
        player.attack(pig);
        ctx.assertTrue(pig.hasStatusEffect(StatusEffects.POISON), "Veneno no envenena");
        removePlayer(ctx, player);
        ctx.runAtTick(5, () -> {
            ctx.assertTrue(zombie.getMaxHealth() == 26, "Vitalidad III debía dar +6 de vida, el zombi tiene " + zombie.getMaxHealth());
            ctx.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void lowRaritySwordsMayLackAbility(TestContext ctx) {
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        int common = 0, commonWithAbility = 0;
        for (int i = 0; i < 600; i++) {
            ItemStack sword = new ItemStack(Items.IRON_SWORD);
            sword.onCraftByPlayer(ctx.getWorld(), player, 1);
            CraftRarity rarity = CraftRarity.of(sword);
            ctx.assertTrue(sword.contains(CraftRarity.ABILITY), "La espada fabricada no tiró la habilidad");
            if (rarity.ordinal() >= CraftRarity.EPIC.ordinal()) ctx.assertTrue(CraftRarity.hasAbility(sword), "Épica/mítica siempre tienen habilidad");
            if (rarity == CraftRarity.COMMON) {
                common++;
                if (CraftRarity.hasAbility(sword)) commonWithAbility++;
            }
        }
        ctx.assertTrue(commonWithAbility > 0 && commonWithAbility < common, "Comunes con habilidad: " + commonWithAbility + " de " + common);
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        sword.set(CraftRarity.COMPONENT, CraftRarity.EPIC.ordinal());
        sword.set(CraftRarity.ABILITY, false);
        CraftRarity.upgrade(sword, ctx.getWorld().random);
        ctx.assertTrue(CraftRarity.hasAbility(sword), "Al refinar a mítica debía ganar la habilidad");
        ctx.assertTrue(CraftRarity.hasAbility(new ItemStack(Items.IRON_SWORD)), "Las espadas sin fabricar conservan la habilidad");
        removePlayer(ctx, player);
        ctx.complete();
    }

    // ------------------------------------------------------------------ frasco de experiencia

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void experienceFlaskStoresAndReturnsExperience(TestContext ctx) {
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        player.setStackInHand(Hand.MAIN_HAND, new ItemStack(ModItems.EXPERIENCE_FLASK));
        player.addExperience(ExperienceFlaskItem.pointsForLevel(10) + 5);
        ItemStack flask = player.getMainHandStack();
        flask.use(ctx.getWorld(), player, Hand.MAIN_HAND);
        int stored = flask.getOrDefault(ExperienceFlaskItem.STORED, 0);
        ctx.assertTrue(stored == 165 && player.experienceLevel == 0, "Guardó " + stored + ", el jugador quedó en nivel " + player.experienceLevel);
        player.setSneaking(true);
        flask.use(ctx.getWorld(), player, Hand.MAIN_HAND);
        ctx.assertTrue(player.experienceLevel == 10 && !flask.contains(ExperienceFlaskItem.STORED),
                "Al recuperarla debía volver a nivel 10, está en " + player.experienceLevel);
        removePlayer(ctx, player);
        ctx.complete();
    }

    // ------------------------------------------------------------------ horno factoría

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 200)
    public void factoryFurnaceSmeltsSeveralAtOnce(TestContext ctx) {
        BlockPos pos = new BlockPos(1, 1, 1);
        ctx.setBlockState(pos, Machines.BASIC_FACTORY);
        var factory = (FactoryFurnaceBlockEntity) ctx.getBlockEntity(pos);
        // Las tolvas reparten: con la primera entrada ocupada, la siguiente es la que acepta.
        factory.setStack(factory.input(0), new ItemStack(Items.RAW_IRON));
        ctx.assertTrue(!factory.canInsert(factory.input(0), new ItemStack(Items.RAW_IRON), Direction.UP)
                && factory.canInsert(factory.input(1), new ItemStack(Items.RAW_IRON), Direction.UP),
                "La tolva no reparte entre las entradas");
        factory.setStack(factory.input(1), new ItemStack(Items.RAW_GOLD));
        factory.setStack(factory.input(2), new ItemStack(Items.SAND));
        factory.setStack(FactoryFurnaceBlockEntity.FUEL, new ItemStack(Items.COAL));
        // Un horno tarda 200 ticks por objeto; el básico funde los tres a la vez al doble de velocidad.
        ctx.runAtTick(105, () -> {
            ctx.assertTrue(factory.getStack(factory.output(0)).isOf(Items.IRON_INGOT)
                    && factory.getStack(factory.output(1)).isOf(Items.GOLD_INGOT)
                    && factory.getStack(factory.output(2)).isOf(Items.GLASS), "No fundió las tres entradas a la vez");
            ctx.assertTrue(factory.getStack(FactoryFurnaceBlockEntity.FUEL).isEmpty(), "Debía gastar un solo carbón");
            ctx.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 100)
    public void draconicFactoryNeedsNoFuel(TestContext ctx) {
        BlockPos pos = new BlockPos(1, 1, 1);
        ctx.setBlockState(pos, Machines.DRACONIC_FACTORY);
        var factory = (FactoryFurnaceBlockEntity) ctx.getBlockEntity(pos);
        factory.setStack(factory.input(0), new ItemStack(Items.RAW_IRON));
        // Sin combustible y a ×6: 200 / 6 ≈ 34 ticks.
        ctx.runAtTick(40, () -> {
            ctx.assertTrue(factory.getStack(factory.output(0)).isOf(Items.IRON_INGOT), "El dracónico no funde sin combustible");
            ctx.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void basketShowsItsItemsAndStrongHerbsWork(TestContext ctx) {
        ctx.setBlockState(new BlockPos(0, 1, 0), Decorations.BASKET);
        var basket = (Decorations.BasketEntity) ctx.getBlockEntity(new BlockPos(0, 1, 0));
        basket.setStack(0, new ItemStack(Items.APPLE, 3));
        basket.setStack(4, new ItemStack(Farming.MINT_ITEM));
        ctx.assertTrue(basket.shown().size() == 2, "El cesto no dice qué tiene dentro");
        ctx.assertTrue(basket.toInitialChunkDataNbt(ctx.getWorld().getRegistryManager()).contains("Items"), "El cesto no manda sus objetos al cliente");
        ServerPlayerEntity player = survivalPlayer(ctx, 3);
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.POISON, 200));
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, 200));
        new ItemStack(Farming.MANDRAKE_ITEM).finishUsing(ctx.getWorld(), player);
        ctx.assertTrue(!player.hasStatusEffect(StatusEffects.POISON) && !player.hasStatusEffect(StatusEffects.BLINDNESS)
                && player.hasStatusEffect(StatusEffects.RESISTANCE), "La mandrágora no cura ni protege");
        player.setHealth(4F);
        new ItemStack(Farming.HERBAL_ELIXIR).finishUsing(ctx.getWorld(), player);
        ctx.assertTrue(player.getHealth() >= 19F && player.hasStatusEffect(StatusEffects.STRENGTH), "El elixir no cura 16 ni da fuerza");
        ctx.assertTrue(Farming.STRONG_HERBS.size() == 5, "Faltan plantas medicinales");
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void lookPanelAndRecipeViewerFindWhatYouNeed(TestContext ctx) {
        ServerPlayerEntity player = survivalPlayer(ctx, 3);
        ctx.setBlockState(new BlockPos(0, 1, 0), Blocks.STONE);
        var stone = LookInfo.block(ctx.getWorld(), ctx.getAbsolutePos(new BlockPos(0, 1, 0)), player);
        ctx.assertTrue("pickaxe".equals(LookInfo.tool(Blocks.STONE.getDefaultState())), "La piedra no pide pico");
        ctx.assertTrue(stone.get(stone.size() - 1).getString().equals("Minecraft"), "No dice de qué mod es");
        ctx.assertTrue(LookInfo.growth(Blocks.WHEAT.getDefaultState().with(CropBlock.AGE, 7)) == 100
                && LookInfo.growth(Blocks.WHEAT.getDefaultState()) == 0, "No mide el crecimiento");
        var pet = ctx.spawnEntity(Mounts.LEVIATHAN_HATCHLING, new BlockPos(2, 2, 2));
        var lines = LookInfo.entity(pet);
        ctx.assertTrue(lines.get(lines.size() - 1).getString().equals("Dragon Realm") && lines.get(1).getString().contains("/ 36"), "Panel de criatura incompleto");
        var manager = ctx.getWorld().getRecipeManager();
        var registries = ctx.getWorld().getRegistryManager();
        ctx.assertTrue(RecipeLookup.recipesFor(manager, ModItems.LEVIATHAN_TOOLS.get(0), registries).size() == 1, "No encuentra la receta de la espada");
        ctx.assertTrue(RecipeLookup.usesOf(manager, ModItems.LEVIATHAN_SCALE).size() >= 12, "No encuentra los usos de la escama");
        // Lista de objetos junto al inventario: a la derecha del panel y sin pisarlo; si no cabe, no se muestra.
        int[] grid = UiLayout.itemPanel(640, 360, 408);
        ctx.assertTrue(grid[2] == 9 && grid[0] >= 408 && grid[0] + grid[2] * UiLayout.CELL <= 640 && grid[3] >= 10, "La lista de objetos no cabe junto al inventario");
        ctx.assertTrue(UiLayout.itemPanel(320, 240, 248)[2] == 3, "Con poco sitio debería estrecharse");
        ctx.assertTrue(UiLayout.itemPanel(200, 240, 188)[2] == 0, "Sin sitio no debería mostrarse");
        // Mesa de herrería: el visor enseña sus tres huecos aunque la receta no los declare.
        var smithing = manager.values().stream().map(RecipeEntry::value).filter(r -> r instanceof SmithingTransformRecipe).toList();
        ctx.assertTrue(!smithing.isEmpty() && smithing.stream().allMatch(r -> RecipeLookup.ingredients(r).stream()
                .filter(i -> !i.isEmpty()).count() >= 2), "El visor no enseña los ingredientes de herrería");
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void coastMineSwampMountainAndArenaStructures(TestContext ctx) {
        var manager = ctx.getWorld().getStructureTemplateManager();
        Map<String, List<String>> expected = Map.of(
                "lighthouse", List.of("minecraft:sea_lantern", "mimod:chests/lighthouse", "minecraft:ladder"),
                "abandoned_mine", List.of("minecraft:rail", "minecraft:chest_minecart", "mimod:iron_golem", "minecraft:diamond_ore", "minecraft:ladder",
                        "minecraft:blast_furnace", "minecraft:cave_spider", "minecraft:campfire"),
                "abandoned_mine_2", List.of("minecraft:deepslate_diamond_ore", "minecraft:dark_oak_fence", "mimod:gold_golem"),
                "abandoned_mine_3", List.of("minecraft:spruce_log", "minecraft:chest_minecart", "minecraft:lava"),
                "witch_tower", List.of("mimod:mandrake", "minecraft:water_cauldron", "minecraft:brewing_stand"),
                "mountain_monastery", List.of("minecraft:bookshelf", "minecraft:enchanting_table", "mimod:chests/mountain_monastery"),
                "pirate_ship", List.of("mimod:chests/pirate_ship", "minecraft:white_wool", "minecraft:dispenser"),
                "gladiator_arena", List.of("mimod:arena_core", "minecraft:sand"));
        expected.forEach((name, parts) -> {
            var t = manager.getTemplate(id(name));
            ctx.assertTrue(t.isPresent(), "Falta la estructura " + name);
            String nbt = t.get().writeNbt(new NbtCompound()).toString();
            for (String part : parts) ctx.assertTrue(nbt.contains(part), name + " no tiene " + part);
        });
        // La arena: 5 oleadas sin jefe y premio en su cofre.
        ctx.assertTrue(Dungeons.ARENA_CORE.totalWaves() == 5, "La arena no tiene 5 oleadas");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void villagePeopleNightsVillagePiecesRelicsAndSeaRuins(TestContext ctx) {
        // 1. Aldeanos normales como personas: textura por oficio, tono y hombre/mujer.
        for (String job : List.of("none", "farmer", "librarian", "cleric", "armorer", "tavern_keeper"))
            for (String v : List.of("0m", "0f", "1m", "1f"))
                ctx.assertTrue(exists("assets/mimod/textures/entity/village_person" + ((job + v).equals("none0m") ? "" : "_" + job + "_" + v) + ".png"),
                        "Falta el aspecto de aldeano " + job + "_" + v);
        // 3. Noches con evento: el cementerio saca a sus muertos (con un espectro de tumba).
        BlockPos center = ctx.getAbsolutePos(new BlockPos(1, 2, 1));
        var dead = StructureNights.start(ctx.getWorld(), center, StructureNights.Night.CEMETERY);
        ctx.assertTrue(dead.size() >= 4 && dead.stream().anyMatch(m -> m.getType() == DimensionMobs.BY_DIMENSION.get("overworld").get(0)),
                "El cementerio no sacó a sus muertos");
        ctx.assertTrue(dead.stream().filter(m -> m.getType() == DimensionMobs.GHOST).count() >= 2 && dead.stream()
                .filter(m -> m.getType() == DimensionMobs.GHOST).allMatch(m -> m.hasNoGravity()), "El cementerio no sacó fantasmas que flotan");
        dead.forEach(Entity::discard);
        // 4. Fuente, mercado y taberna en los pools de casas de las 5 aldeas.
        VillagePieces.addAll(ctx.getWorld().getRegistryManager());
        for (String biome : VillagePieces.BIOMES) {
            ctx.assertTrue(VillagePieces.count(ctx.getWorld().getRegistryManager(), biome) == 3L * VillagePieces.WEIGHT,
                    "Faltan las piezas nuevas en la aldea " + biome);
            for (String piece : VillagePieces.PIECES)
                ctx.assertTrue(ctx.getWorld().getStructureTemplateManager().getTemplate(id("village/" + biome + "/" + piece)).isPresent(),
                        "Falta la plantilla " + biome + "/" + piece);
        }
        // 5. Reliquias: dan su efecto puestas en las ranuras de artefactos.
        var player = ctx.createMockPlayer(GameMode.SURVIVAL);
        Artifacts.inventory(player).setStack(0, new ItemStack(ModItems.LEVIATHAN_CROWN));
        ctx.assertTrue(RelicItem.apply(player) == 1 && player.hasStatusEffect(StatusEffects.CONDUIT_POWER),
                "La corona del leviatán no da su efecto");
        ctx.assertTrue(ModItems.RELICS.size() == 8, "Debe haber 8 reliquias");
        // 6. Barco hundido y ruinas de coral, llenos de agua y con pociones de respiración en el botín.
        var manager = ctx.getWorld().getStructureTemplateManager();
        for (String name : List.of("abyss_shipwreck", "coral_ruins")) {
            String nbt = manager.getTemplate(id(name)).orElseThrow().writeNbt(new NbtCompound()).toString();
            ctx.assertTrue(nbt.contains("minecraft:water") && !nbt.contains("minecraft:air\"") && nbt.contains("mimod:chests/" + name), name + " mal hecho");
        }
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void fishingHasLocalAndLegendaryFishAndRods(TestContext ctx) {
        var world = ctx.getWorld();
        BlockPos pos = ctx.getAbsolutePos(new BlockPos(1, 1, 1));
        ctx.assertTrue(Fishing.FISH.size() >= 14 && Fishing.ALL.size() == 19, "Faltan peces");
        // el mundo de prueba está bajo y=30: agua de cueva
        ctx.assertTrue(Fishing.catchable(world, pos).contains(Registries.ITEM.get(id("cave_fish"))),
                "Bajo tierra se pesca el pez ciego");
        ctx.assertTrue(Fishing.legendaryChance(1) == 0F && Fishing.legendaryChance(3) > 0F, "Legendarios solo con caña de diamante");
        var random = Random.create(7);
        boolean legendary = false, local = false;
        for (int i = 0; i < 600; i++) {
            ItemStack fish = Fishing.catchFish(world, pos, 3, random);
            legendary |= fish.getRarity() == Rarity.EPIC;
            local |= !fish.isEmpty() && fish.getRarity() != Rarity.EPIC;
        }
        ctx.assertTrue(legendary && local, "La caña de netherita debía sacar peces locales y algún legendario");
        ItemStack rod = new ItemStack(Items.FISHING_ROD);
        rod.set(Fishing.ROD_TIER, 2);
        ctx.assertTrue(Fishing.tier(rod) == 2 && Fishing.waitReduction(0, 2) == 200
                && Fishing.waitReduction(300, 3) == 400, "Nivel de caña o espera mal");
        for (String r : List.of("iron", "diamond", "netherite"))
            ctx.assertTrue(world.getRecipeManager().get(id(r + "_fishing_rod")).isPresent(), "Falta la mejora de caña " + r);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void lichKingRisesOnFullMoonWithBoneArmor(TestContext ctx) {
        var world = ctx.getWorld();
        BlockPos center = ctx.getAbsolutePos(new BlockPos(1, 2, 1));
        var normal = StructureNights.start(world, center, StructureNights.Night.CEMETERY, false);
        var full = StructureNights.start(world, center, StructureNights.Night.CEMETERY, true);
        ctx.assertTrue(normal.stream().noneMatch(m -> m.getType() == LichKing.LICH_KING)
                && full.stream().anyMatch(m -> m.getType() == LichKing.LICH_KING), "El rey liche solo sale con luna llena");
        normal.forEach(Entity::discard);
        var lich = (LichKing.LichKingEntity) full.stream().filter(m -> m.getType() == LichKing.LICH_KING).findFirst().orElseThrow();
        full.stream().filter(m -> m != lich).forEach(Entity::discard);
        ctx.assertTrue(lich.getMaxHealth() >= 300 && lich.getType().isIn(EntityTypeTags.UNDEAD), "El rey liche debe ser un no-muerto fuerte");
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        player.setPosition(lich.getX() + 2, lich.getY(), lich.getZ());
        ctx.assertTrue(lich.frostNova(world) == 1 && player.hasStatusEffect(StatusEffects.SLOWNESS), "La nova de escarcha no congela");
        ctx.assertTrue(lich.shootSkull(world, player) != null && lich.raiseDead(world) == 2, "El rey liche no lanza calaveras o no levanta muertos");
        ctx.assertTrue(LichKing.BONE_ARMOR.size() == 4
                && ArmorSets.BONUSES.containsKey(LichKing.BONE_ARMOR_MATERIAL), "El set de hueso no tiene bonus");
        lich.discard();
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 400)
    public void randomDungeonsChangeHaveKeyTrapsAndBoss(TestContext ctx) {
        // plano: cambia con cada semilla, siempre con entrada, llave y jefe tras la reja, todas las salas unidas
        var a = RandomDungeons.plan(Random.create(1));
        var b = RandomDungeons.plan(Random.create(2));
        ctx.assertTrue(!Arrays.equals(a.rooms(), b.rooms()) || a.boss() != b.boss(), "Dos mazmorras salieron iguales");
        for (var plan : List.of(a, b)) {
            var rooms = Arrays.asList(plan.rooms());
            ctx.assertTrue(rooms.stream().filter(r -> r == RandomDungeons.Room.BOSS).count() == 1
                    && rooms.stream().filter(r -> r == RandomDungeons.Room.KEY).count() == 1
                    && plan.rooms()[0] == RandomDungeons.Room.START && plan.links().size() >= 15 && plan.gate() >= 0, "Plano de mazmorra incompleto");
        }
        // construcción en la dimensión de mazmorras
        ServerWorld dungeon = RandomDungeons.dungeonWorld(ctx.getWorld().getServer());
        ctx.assertTrue(dungeon != null, "Falta la dimensión mimod:dungeon");
        var built = RandomDungeons.build(dungeon, new BlockPos(4096, 40, 4096), Random.create(3));
        ctx.assertTrue(dungeon.getBlockState(built.gate().up(2)).isOf(RandomDungeons.LOCK), "La sala del jefe no está cerrada");
        ctx.assertTrue(dungeon.getBlockEntity(built.keyChest()) instanceof ChestBlockEntity chest
                && chest.getStack(13).isOf(RandomDungeons.BOSS_KEY), "Falta la llave del jefe en su sala");
        ctx.assertTrue(built.boss() != null && built.boss().getCommandTags().contains(RandomDungeons.BOSS_TAG), "Falta el jefe");
        ctx.assertTrue(RandomDungeons.unlock(dungeon, built.gate().up(2)) == 12, "La llave no abrió la reja entera");
        BlockPos exit = RandomDungeons.onBossDeath(dungeon, built.boss());
        ctx.assertTrue(dungeon.getBlockState(exit).isOf(RandomDungeons.EXIT), "Al morir el jefe no apareció la salida");
        built.boss().discard();
        // entrar y salir con la llave
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        var from = player.getServerWorld().getRegistryKey();
        var run = RandomDungeons.enter(player);
        ctx.assertTrue(run != null && player.getServerWorld() == dungeon, "La llave no llevó a la mazmorra");
        RandomDungeons.leave(player);
        ctx.assertTrue(player.getServerWorld().getRegistryKey() == from, "La salida no devolvió al jugador");
        if (run.boss() != null) run.boss().discard();
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void townsfolkHaveWomenSkins(TestContext ctx) {
        for (String name : List.of("village_blacksmith", "hired_farmer", "hired_miner", "hired_guard", "hired_lumberjack", "hired_merchant"))
            for (int i = 0; i < 4; i++)
                ctx.assertTrue(ModGameTests.class.getResource("/assets/mimod/textures/entity/" + name + "_f" + i + ".png") != null,
                        "Falta la aldeana " + name + "_f" + i);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void dimensionMobsCemeteryAndAbyssTemple(TestContext ctx) {
        var dims = DimensionMobs.BY_DIMENSION;
        ctx.assertTrue(dims.size() == 8 && dims.values().stream().allMatch(l -> l.size() == 3)
                && DimensionMobs.ALL.size() == 28, "Deben ser 3 criaturas en cada una de las 8 dimensiones (y el fantasma y las 3 de las cuevas raras)");
        for (var type : DimensionMobs.ALL) {
            var spec = DimensionMobs.spec(type);
            var mob = ctx.spawnEntity(type, 1, 2, 1);
            ctx.assertTrue(Math.abs(mob.getMaxHealth() - DimensionMobs.maxHealth(spec)) < 0.01, spec.id() + " no tiene su vida");
            if (DimensionMobs.miniBoss(spec))
                ctx.assertTrue(mob.getScale() > 1.4F && mob.getMaxHealth() >= spec.health() * 3, spec.id() + " no es mini-jefe");
            var pig = ctx.spawnEntity(EntityType.PIG, 2, 2, 2);
            DimensionMobs.afflict(spec, mob, pig);
            if (spec.body() == DimensionMobs.Body.FLOATER)
                ctx.assertTrue(((DimensionMobs.Mob) mob).signature(ctx.getWorld(), spec, pig), spec.id() + " no usa su ataque propio");
            ctx.assertTrue(!pig.getStatusEffects().isEmpty() || pig.isOnFire(), spec.id() + " no aplica su efecto");
            mob.discard();
            pig.discard();
        }
        var manager = ctx.getWorld().getStructureTemplateManager();
        String cemetery = manager.getTemplate(id("cursed_cemetery")).orElseThrow().writeNbt(new NbtCompound()).toString();
        ctx.assertTrue(cemetery.contains("mimod:grave_wraith") && cemetery.contains("minecraft:iron_bars") && cemetery.contains("mimod:chests/cursed_cemetery"),
                "El cementerio no tiene verjas, espectro y cofre");
        String temple = manager.getTemplate(id("abyss_temple")).orElseThrow().writeNbt(new NbtCompound()).toString();
        ctx.assertTrue(temple.contains("mimod:abyss_throne") && temple.contains("minecraft:water") && !temple.contains("minecraft:air\""),
                "El templo debe estar lleno de agua y tener el trono");
        ctx.assertTrue(Dungeons.ABYSS_THRONE.totalWaves() == 4, "El trono del leviatán no tiene 3 oleadas + jefe");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void dragonStructuresHaveDragonsEggsAndHunter(TestContext ctx) {
        var manager = ctx.getWorld().getStructureTemplateManager();
        for (String element : List.of("fire", "ice", "lightning")) {
            var nest = manager.getTemplate(id("dragon_roost_" + element));
            ctx.assertTrue(nest.isPresent(), "Falta el nido de " + element);
            var nbt = nest.get().writeNbt(new NbtCompound()).toString();
            ctx.assertTrue(nbt.contains("mimod:" + element + "_dragon_egg") && nbt.contains("mimod:" + element + "_dragon\"")
                    && nbt.contains("minecraft:gold_block"), "El nido de " + element + " no tiene dragón, huevos y oro");
        }
        for (String cave : List.of("dragon_hoard_cave", "dragon_hoard_cave_2", "dragon_hoard_cave_3")) {
            var t = manager.getTemplate(id(cave));
            ctx.assertTrue(t.isPresent() && t.get().writeNbt(new NbtCompound()).toString().contains("_dragon\""), "La cueva no tiene dragón: " + cave);
        }
        var camp = manager.getTemplate(id("dragon_hunter_camp"));
        ctx.assertTrue(camp.isPresent() && camp.get().writeNbt(new NbtCompound()).toString().contains("mimod:fire_dragon_scale"),
                "El cazador no compra escamas");
        // Dormido en su nido: no ataca al que se acerca agachado; sí al que llega de pie.
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) ctx.setBlockState(x, 1, z, Blocks.STONE);
        var dragon = ctx.spawnEntity(ElementalDragons.Element.FIRE.type(), 2, 2, 2);
        dragon.setLevel(9);
        ctx.assertTrue(ElementalDragonEntity.SNEAK_WAKE_RANGE < ElementalDragonEntity.WAKE_RANGE,
                "Agachado debería poder acercarse más");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void elementalDragonsHatchGrowAndDropScales(TestContext ctx) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) ctx.setBlockState(x, 1, z, Blocks.STONE);
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        // Huevo de fuego junto a una fogata encendida: eclosiona y la cría es de quien lo puso.
        BlockPos eggPos = new BlockPos(1, 2, 1);
        ctx.setBlockState(eggPos, ElementalDragons.Element.FIRE.egg());
        BlockPos abs = ctx.getAbsolutePos(eggPos);
        var egg = (ElementalDragons.EggEntity) ctx.getWorld().getBlockEntity(abs);
        ctx.assertFalse(ElementalDragons.Element.FIRE.hatchesAt(ctx.getWorld(), abs), "Eclosiona sin fuego");
        ctx.setBlockState(new BlockPos(2, 2, 1), Blocks.CAMPFIRE);
        ctx.assertTrue(ElementalDragons.Element.FIRE.hatchesAt(ctx.getWorld(), abs), "No detecta la fogata");
        egg.owner = player.getUuid();
        egg.progress = ElementalDragons.HATCH_TICKS - 1;
        egg.tick(ctx.getWorld(), abs);
        ctx.assertTrue(ctx.getWorld().getBlockState(abs).isAir(), "El huevo no se rompió");
        var babies = ctx.getWorld().getEntitiesByClass(ElementalDragonEntity.class, new Box(abs).expand(2), e -> true);
        ctx.assertTrue(babies.size() == 1, "No nació la cría");
        var baby = babies.get(0);
        ctx.assertTrue(baby.isTamed() && player.getUuid().equals(baby.getOwnerUuid()) && baby.getLevel() == 1 && baby.stage() == 1
                && baby.element() == ElementalDragons.Element.FIRE && baby.isFireImmune(), "La cría no es de fuego, nivel 1 y tuya");
        // El de hielo necesita agua.
        BlockPos icePos = new BlockPos(3, 2, 3);
        ctx.setBlockState(icePos, ElementalDragons.Element.ICE.egg());
        ctx.assertFalse(ElementalDragons.Element.ICE.hatchesAt(ctx.getWorld(), ctx.getAbsolutePos(icePos)), "El de hielo eclosiona sin agua");
        ctx.setBlockState(new BlockPos(4, 2, 3), Blocks.WATER);
        ctx.assertTrue(ElementalDragons.Element.ICE.hatchesAt(ctx.getWorld(), ctx.getAbsolutePos(icePos)), "El de hielo no detecta el agua");
        // Un adulto salvaje: etapa 5, 200 de vida, tamaño completo; al morir suelta muchas escamas.
        var wild = ctx.spawnEntity(ElementalDragons.Element.ICE.type(), 2, 2, 3);
        wild.setLevel(10);
        ctx.assertTrue(wild.stage() == 5 && wild.getMaxHealth() == 200 && wild.getScale() == 1.0F && !wild.isTamed(), "El adulto no tiene sus estadísticas");
        wild.kill();
        int scales = ctx.getWorld().getEntitiesByClass(ItemEntity.class, wild.getBoundingBox().expand(4),
                e -> e.getStack().isOf(ElementalDragons.Element.ICE.scale())).stream().mapToInt(e -> e.getStack().getCount()).sum();
        ctx.assertTrue(scales >= 10, "El adulto soltó pocas escamas: " + scales);
        // Armadura de escamas de fuego: el set completo da su bonus.
        var armor = ElementalDragons.Element.FIRE.armor();
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                EquipmentSlot.LEGS, EquipmentSlot.FEET};
        for (int i = 0; i < 4; i++) player.equipStack(slots[i], new ItemStack(armor.get(i)));
        ctx.assertTrue(ArmorSets.fullSet(player) == ElementalDragons.Element.FIRE.armorMaterial(), "El set de escamas no da bonus");
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void leviathanGearAndHatchlingBlessesItsOwner(TestContext ctx) {
        String loot;
        try (var in = ctx.getWorld().getServer().getResourceManager().getResourceOrThrow(
                id("loot_table/entities/leviathan.json")).getInputStream()) {
            loot = new String(in.readAllBytes());
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        ctx.assertTrue(loot.contains("mimod:leviathan_scale") && loot.contains("mimod:leviathan_egg"), "El leviatán no suelta escamas ni huevo");
        ctx.assertTrue(ModItems.LEVIATHAN_ARMOR.size() == 4 && ModItems.LEVIATHAN_TOOLS.size() == 5, "Falta equipo de leviatán");
        ctx.assertTrue(OreWeapons.MATERIALS.containsKey("leviathan"), "Faltan armas de leviatán");
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) ctx.setBlockState(x, 1, z, Blocks.STONE);
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        var pet = ctx.spawnEntity(Mounts.LEVIATHAN_HATCHLING, new BlockPos(2, 2, 2));
        ctx.assertFalse(pet.blessOwner(), "Bendice sin estar domada");
        pet.setOwner(player);
        ctx.assertTrue(pet.blessOwner(), "La cría no bendice a su dueño cercano");
        ctx.assertTrue(player.hasStatusEffect(StatusEffects.WATER_BREATHING) && player.hasStatusEffect(StatusEffects.STRENGTH), "Faltan respiración y fuerza");
        ctx.assertTrue(player.getStatusEffect(StatusEffects.STRENGTH).getDuration() > 500, "La fuerza debería durar 30 s");
        pet.refreshPositionAndAngles(pet.getX() + 15, pet.getY(), pet.getZ(), 0, 0);
        ctx.assertTrue(pet.blessOwner(), "A 15 bloques debería seguir bendiciendo");
        pet.refreshPositionAndAngles(pet.getX() + 15, pet.getY(), pet.getZ(), 0, 0);
        ctx.assertFalse(pet.blessOwner(), "Bendice estando lejos");
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void duskForestPortalBossChainAndLocks(TestContext ctx) {
        BlockPos bottom = buildFrame(ctx, Blocks.MOSSY_STONE_BRICKS);
        ignite(ctx, ModPortals.DUSK_FOREST, bottom, true);
        assertInteriorIs(ctx, ModBlocks.DUSK_PORTAL);
        var world = ctx.getWorld();
        ctx.assertTrue(world.getServer().getWorld(DuskForest.DIMENSION) != null, "No existe el Bosque del Ocaso");
        var player = survivalPlayer(ctx, 2);
        // candado: sin vencer a la naga, las ruinas y el altar del liche no responden
        ctx.assertTrue(DuskForest.blocking(player, "dusk_ruins") == DuskForest.Boss.NAGA, "Las ruinas debían estar cerradas");
        BlockPos altarPos = new BlockPos(5, 1, 5);
        var altar = DuskGear.ALTARS.get(DuskForest.Boss.DUSK_LICH);
        ctx.setBlockState(altarPos, altar);
        ctx.assertTrue(altar.summon(world, ctx.getAbsolutePos(altarPos), player) == null, "El altar del liche respondió sin vencer a la naga");
        DuskForest.defeated(player, DuskForest.Boss.NAGA);
        ctx.assertTrue(DuskForest.progress(player) == 1 && DuskForest.blocking(player, "dusk_ruins") == null
                && DuskForest.blocking(player, "dusk_swamp") == DuskForest.Boss.DUSK_LICH, "La cadena no avanzó");
        var lich = (DuskBosses.DuskLichEntity) altar.summon(world, ctx.getAbsolutePos(altarPos), player);
        ctx.assertTrue(lich != null && ctx.getBlockState(altarPos).get(DuskGear.AltarBlock.USED)
                && altar.summon(world, ctx.getAbsolutePos(altarPos), player) == null, "El altar no sacó al liche una sola vez");
        // liche: copias falsas que mueren de un golpe y no cuentan
        var copies = lich.split(world, 2);
        ctx.assertTrue(copies.size() == 2 && copies.get(0).isDecoy() && !lich.isDecoy(), "El liche no se dividió");
        copies.get(0).damage(world.getDamageSources().generic(), 1F);
        ctx.assertTrue(copies.get(0).isRemoved(), "La copia falsa no desapareció de un golpe");
        copies.forEach(Entity::discard);
        lich.discard();
        // hidra: pierde cabezas; con fuego el muñón no vuelve a crecer
        var hydra = ctx.spawnEntity(DuskBosses.HYDRA, new BlockPos(4, 2, 4));
        hydra.damage(world.getDamageSources().generic(), 200F);
        ctx.assertTrue(hydra.heads() == 2 && hydra.hidesRigPart("neck_3") && !hydra.hidesRigPart("neck_1"), "La hidra no perdió una cabeza: " + hydra.heads());
        hydra.timeUntilRegen = 0;
        hydra.setOnFireFor(5);
        hydra.damage(world.getDamageSources().generic(), 200F);
        ctx.assertTrue(hydra.heads() == 1 && hydra.burned() == 1, "El fuego no cauterizó: " + hydra.heads() + " / " + hydra.burned());
        ctx.assertTrue(hydra.regrow() && hydra.heads() == 2 && !hydra.regrow(), "Volvió a crecer la cabeza quemada");
        hydra.discard();
        // reina de las nieves: invulnerable con escudos
        var queen = ctx.spawnEntity(DuskBosses.SNOW_QUEEN, new BlockPos(4, 2, 4));
        ctx.assertTrue(queen.raiseShields(world) == 4 && !queen.damage(world.getDamageSources().generic(), 5F), "Los escudos no la protegen");
        queen.shields().forEach(Entity::discard);
        ctx.assertTrue(queen.damage(world.getDamageSources().generic(), 5F), "Sin escudos debía recibir daño");
        queen.discard();
        // rey minotauro: golpe al suelo; vencer a la reina completa la cadena
        var king = ctx.spawnEntity(DuskBosses.MINOTAUR_KING, new BlockPos(2, 2, 3));
        ctx.assertTrue(king.slam(world) == 1, "El golpe al suelo no alcanzó al jugador");
        ctx.assertTrue(DuskBosses.credit(world, king, DuskForest.Boss.SNOW_QUEEN) >= 1
                && DuskForest.progress(player) == 5, "No completó la cadena");
        king.discard();
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void duskForestFarmFaunaGearAndLabyrinth(TestContext ctx) {
        var world = ctx.getWorld();
        for (int x = 0; x < 6; x++) for (int z = 0; z < 6; z++) ctx.setBlockState(new BlockPos(x, 0, z), Blocks.STONE);
        // arbusto de bayas de hierro maduro
        BlockPos bush = new BlockPos(1, 1, 1);
        ctx.setBlockState(bush, DuskFarm.IRON_BERRY_BUSH.getDefaultState().with(DuskFarm.OreBerryBush.AGE, 3));
        int got = DuskFarm.IRON_BERRY_BUSH.harvest(world, ctx.getAbsolutePos(bush), ctx.getBlockState(bush));
        ctx.assertTrue(got >= 1 && got <= 3 && ctx.getBlockState(bush).get(DuskFarm.OreBerryBush.AGE) == 1, "El arbusto no dio bayas");
        // tendedero: la carne se vuelve cecina
        BlockPos rackPos = new BlockPos(3, 1, 1);
        ctx.setBlockState(rackPos, DuskFarm.DRYING_RACK);
        var rack = (DuskFarm.RackEntity) ctx.getBlockEntity(rackPos);
        rack.hang(new ItemStack(Items.BEEF));
        rack.dry(DuskFarm.DRY_TICKS);
        ctx.assertTrue(rack.item.isOf(DuskFarm.JERKY), "No se secó la carne");
        // luciérnaga: con un frasco se atrapa
        var player = survivalPlayer(ctx, 1);
        var firefly = ctx.spawnEntity(DuskFauna.FIREFLY, new BlockPos(2, 2, 2));
        player.setStackInHand(Hand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE));
        player.interact(firefly, Hand.MAIN_HAND);
        ctx.assertTrue(firefly.isRemoved() && player.getInventory().count(DuskFarm.FIREFLY_JAR.asItem()) == 1, "No atrapó la luciérnaga");
        // cetro con cargas
        ItemStack scepter = new ItemStack(DuskGear.LICH_SCEPTER);
        int before = DuskGear.LICH_SCEPTER.charges(scepter);
        DuskGear.LICH_SCEPTER.fire(player, scepter);
        ctx.assertTrue(DuskGear.LICH_SCEPTER.charges(scepter) == before - 1
                && DuskGear.LICH_SCEPTER.canRepair(scepter, new ItemStack(DuskGear.NAGA_SCALE)), "El cetro no gastó una carga");
        removePlayer(ctx, player);
        // laberinto: todas las celdas abiertas y el rey minotauro al fondo
        var dungeon = RandomDungeons.dungeonWorld(world.getServer());
        var built = DuskLabyrinth.build(dungeon, new BlockPos(-5_000_000, DuskLabyrinth.BASE_Y, 5_000_000),
                Random.create(7));
        int cells = DuskLabyrinth.SIZE * DuskLabyrinth.SIZE;
        ctx.assertTrue(built.openCells() == cells && built.boss() != null && built.boss().getType() == DuskBosses.MINOTAUR_KING
                && built.boss().getCommandTags().contains(RandomDungeons.BOSS_TAG)
                && dungeon.getBlockState(built.start()).isAir(), "Laberinto mal hecho: " + built.openCells() + " celdas");
        built.boss().discard();
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void seaAbyssHasPortalBossMountAndStory(TestContext ctx) {
        // Portal: marco de prismarina oscura + concha de nautilo.
        BlockPos bottom = buildFrame(ctx, Blocks.DARK_PRISMARINE);
        ignite(ctx, ModPortals.SEA_ABYSS, bottom, true);
        assertInteriorIs(ctx, ModBlocks.SEA_PORTAL);
        ctx.assertTrue(ctx.getWorld().getServer().getWorld(DragonRealmMod.SEA_ABYSS) != null, "No existe la dimensión Abismo Marino");
        // Leviatán: jefe enorme con remolino que arrastra y da fatiga.
        var player = survivalPlayer(ctx, 2);
        var boss = ctx.spawnEntity(ModEntities.LEVIATHAN, new BlockPos(6, 2, 1));
        ctx.assertTrue(boss.getMaxHealth() >= 900 && boss.getScale() >= 3, "El leviatán no es un jefe: " + boss.getMaxHealth() + " / " + boss.getScale());
        int caught = boss.whirlpool(ctx.getWorld()); // puede haber jugadores de tests vecinos a menos de 16 bloques
        ctx.assertTrue(caught >= 1 && player.hasStatusEffect(StatusEffects.MINING_FATIGUE)
                && player.getVelocity().x > 0, "El remolino no arrastra al jugador");
        ctx.assertTrue(!LeviathanEntity.canSpawn(ModEntities.LEVIATHAN, ctx.getWorld(), SpawnReason.NATURAL,
                ctx.getAbsolutePos(new BlockPos(6, 2, 1)), Random.create()), "Con otro leviatán cerca no debe aparecer otro");
        boss.discard();
        // Manta: se doma con pescado y montada da respiración acuática.
        var manta = ctx.spawnEntity(Mounts.ABYSSAL_MANTA, new BlockPos(1, 2, 3));
        manta.setOwner(player);
        manta.setTamed(true, true);
        ctx.assertTrue(manta.kind().rideable() && manta.canBreatheInWater(), "La manta no es montura acuática");
        player.startRiding(manta, true);
        ctx.runAtTick(25, () -> {
            ctx.assertTrue(player.hasStatusEffect(StatusEffects.WATER_BREATHING), "La manta no da respiración acuática");
            var arc = Story.all().stream().filter(q -> q.target().getPath().equals("leviathan")).findFirst();
            ctx.assertTrue(arc.isPresent() && arc.get().reward().getPath().equals("tide_pendant"), "Falta el arco de historia del Abismo Marino");
            removePlayer(ctx, player);
            manta.discard();
            ctx.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void leviathanIsAGiantWhoseBodyBitesGrabsAndLashes(TestContext ctx) {
        ServerWorld world = ctx.getWorld();
        LeviathanEntity boss = ctx.spawnEntity(ModEntities.LEVIATHAN, new BlockPos(4, 60, 4));
        boss.setAiDisabled(true);
        boss.setNoGravity(true);
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        // Cuerpo: 16 tramos seguidos, unos 44 bloques, con las partes repartidas a lo largo.
        Vec3d[] nodes = boss.serpent().nodes(boss, 1F);
        ctx.assertTrue(nodes.length == 17 && nodes[0].distanceTo(nodes[16]) > 40, "El cuerpo mide " + nodes[0].distanceTo(nodes[16]));
        var parts = boss.placeParts();
        ctx.assertTrue(parts.size() == LeviathanEntity.PARTS.size() && parts.get(0).distanceTo(parts.get(8)) > 40, "Las partes no recorren el cuerpo");
        ctx.assertTrue(parts.get(0).multiplier() > parts.get(3).multiplier() && parts.get(3).multiplier() > parts.get(8).multiplier(), "La cabeza no es el punto débil");
        // Mordisco: hiere y rompe el bote. (Lejos del suelo: se coloca al jugador a mano.)
        Vec3d mouth = boss.mouth();
        LivingEntity cow = ctx.spawnEntity(EntityType.COW, new BlockPos(4, 60, 4));
        cow.setPosition(mouth.x, mouth.y - 1, mouth.z);
        var boat = new BoatEntity(world, mouth.x, mouth.y, mouth.z);
        world.spawnEntity(boat);
        ctx.assertTrue(boss.bite(world) >= 1 && cow.isDead(), "No muerde");
        ctx.assertTrue(boat.isRemoved(), "No rompe el bote");
        // Presa: queda sujeta en las fauces y se suelta a golpes.
        player.setPosition(mouth.x, mouth.y - 1, mouth.z);
        ctx.assertTrue(boss.grab(player) && player.getVehicle() == boss && boss.pose() == LeviathanEntity.Pose.GRIP, "No atrapa");
        boss.setTarget(player);
        boss.tickPose(world);
        ctx.assertTrue(player.getVehicle() == boss, "La suelta enseguida");
        boss.damage(world.getDamageSources().generic(), 200);
        boss.tickPose(world);
        ctx.assertTrue(player.getVehicle() == null && boss.gripped() == null, "Los golpes no lo sueltan");
        // Coletazo junto a la cola y elección de ataque.
        player.setPosition(nodes[10].x, nodes[10].y - 1, nodes[10].z);
        boss.start(LeviathanEntity.Pose.LASH);
        ctx.assertTrue(boss.lash(world) >= 1, "El coletazo no alcanza");
        // Última fase: sin placas.
        ctx.assertFalse(boss.hidesRigPart("plate_3"), "Pierde las placas demasiado pronto");
        boss.setHealth(boss.getMaxHealth() * 0.2F);
        ctx.assertTrue(boss.healthPhase() == 3 && boss.hidesRigPart("plate_3") && !boss.hidesRigPart("jaw"), "No pierde las placas");
        ctx.assertTrue(DimensionEvents.Event.of("sea_abyss").contains(DimensionEvents.Event.LEVIATHAN_HUNT), "El leviatán no sale de caza");
        boss.discard();
        removePlayer(ctx, player);
        ctx.complete();
    }

    /** En su mar, de verdad: nada tras una presa y termina cada ataque. */
    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 1200)
    public void leviathanHuntsInTheSeaAbyss(TestContext ctx) {
        ServerWorld sea = ctx.getWorld().getServer().getWorld(DragonRealmMod.SEA_ABYSS);
        int cx = 0, cz = 0;
        search:
        for (int r = 0; r < 12; r++) for (int[] d : new int[][]{{1, 0}, {0, 1}, {-1, 0}, {0, -1}}) {
            int x = d[0] * r * 64, z = d[1] * r * 64;
            sea.getChunk(x >> 4, z >> 4);
            if (sea.getTopY(Heightmap.Type.WORLD_SURFACE, x, z) - sea.getTopY(Heightmap.Type.OCEAN_FLOOR, x, z) > 40) {
                cx = x;
                cz = z;
                break search;
            }
        }
        int px = cx >> 4, pz = cz >> 4, top = sea.getTopY(Heightmap.Type.WORLD_SURFACE, cx, cz), depth = top - sea.getTopY(Heightmap.Type.OCEAN_FLOOR, cx, cz);
        ctx.assertTrue(depth > 40, "No hay fosa cerca: " + depth);
        for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) sea.setChunkForced(px + x, pz + z, true);
        BlockPos start = new BlockPos(cx, top - 20, cz);
        List<LeviathanEntity.Pose> seen = new ArrayList<>();
        List<LeviathanEntity.Pose> queue = new ArrayList<>(List.of(LeviathanEntity.Pose.ROAR, LeviathanEntity.Pose.LUNGE, LeviathanEntity.Pose.JET,
                LeviathanEntity.Pose.LASH, LeviathanEntity.Pose.BREACH, LeviathanEntity.Pose.MAELSTROM));
        LeviathanEntity[] boss = new LeviathanEntity[1];
        Entity[] prey = new Entity[1];
        double[] swum = new double[2];
        Vec3d[] last = new Vec3d[1];
        ctx.runAtTick(100, () -> {
            boss[0] = ModEntities.LEVIATHAN.spawn(sea, start, SpawnReason.COMMAND);
            prey[0] = EntityType.TURTLE.spawn(sea, start.add(20, 0, 0), SpawnReason.COMMAND);
            ((MobEntity) prey[0]).setAiDisabled(true);
            prey[0].setNoGravity(true);
            prey[0].setInvulnerable(true);
            last[0] = boss[0].getPos();
        });
        for (int t = 101; t < 900; t++) ctx.runAtTick(t, () -> {
            if (boss[0].isRemoved()) return;
            boss[0].setTarget((LivingEntity) prey[0]);
            if (boss[0].pose() == LeviathanEntity.Pose.NONE && !queue.isEmpty() && boss[0].age % 40 == 39) {
                seen.add(queue.get(0));
                boss[0].start(queue.remove(0));
            }
            swum[0] += boss[0].getPos().distanceTo(last[0]);
            swum[1] = Math.max(swum[1], boss[0].getPos().distanceTo(last[0]));
            last[0] = boss[0].getPos();
        });
        ctx.runAtTick(900, () -> {
            String report = "nadó " + swum[0] + ", punta " + swum[1] + ", poses " + seen + ", quedan " + queue + ", en " + boss[0].getPos() + " presa " + prey[0].getPos() + " agua " + boss[0].isTouchingWater();
            LoggerFactory.getLogger("leviathan").info(report);
            boolean fine = !boss[0].isRemoved() && swum[0] > 150 && swum[1] > 0.9 && queue.isEmpty() && boss[0].distanceTo(prey[0]) < 60;
            boss[0].discard();
            prey[0].discard();
            for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) sea.setChunkForced(px + x, pz + z, false);
            ctx.assertTrue(fine, report);
            ctx.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void guildsGiveTasksRanksAndPerks(TestContext ctx) {
        var player = survivalPlayer(ctx, 2);
        var hunters = Guilds.Guild.HUNTERS;
        ctx.setBlockState(new BlockPos(1, 2, 1), Guilds.HUNTERS_BOARD);
        ctx.useBlock(new BlockPos(1, 2, 1), player);
        ctx.assertTrue(Guilds.isMember(player, hunters), "El tablón no te une al gremio");
        var task = Guilds.current(player, hunters);
        ctx.assertTrue(task.type() == Quest.Type.KILL && task.target().equals(Identifier.of("minecraft", "zombie")), "Primera tarea mal: " + task.id());
        var zombie = EntityType.ZOMBIE.create(ctx.getWorld());
        for (int i = 0; i < task.count(); i++) QuestManager.onKill(player, zombie);
        ctx.assertTrue(Guilds.points(player, hunters) == Guilds.POINTS_PER_TASK
                && !Guilds.current(player, hunters).id().equals(task.id()), "Completar la tarea no da puntos ni la siguiente");
        double damage = player.getAttributeValue(EntityAttributes.GENERIC_ATTACK_DAMAGE);
        Guilds.onComplete(player, Guilds.current(player, hunters));
        Guilds.onComplete(player, Guilds.current(player, hunters));
        ctx.assertTrue(Guilds.rank(player, hunters) == 1
                && player.getAttributeValue(EntityAttributes.GENERIC_ATTACK_DAMAGE) > damage, "El rango no da su ventaja");
        ctx.assertTrue(Guilds.current(player, hunters).count() == 6, "Las tareas no crecen con el rango (4 bandidos × 1,5)");
        ctx.assertTrue(Guilds.rank(1000) == 4 && Guilds.rank(99) == 0, "Umbrales de rango mal");
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void anvilIsNeverTooExpensive(TestContext ctx) {
        var player = survivalPlayer(ctx, 2);
        player.experienceLevel = 1000;
        var anvil = new AnvilScreenHandler(1, player.getInventory(),
                ScreenHandlerContext.create(ctx.getWorld(), ctx.getAbsolutePos(new BlockPos(1, 2, 1))));
        // Espada con un coste de reparación enorme: en vanilla daría «¡Demasiado caro!» (sin resultado).
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.set(DataComponentTypes.REPAIR_COST, 60);
        sword.setDamage(500);
        anvil.getSlot(0).setStack(sword);
        anvil.getSlot(1).setStack(new ItemStack(Items.DIAMOND));
        anvil.updateResult();
        ctx.assertTrue(anvil.getLevelCost() >= 40 && !anvil.getSlot(2).getStack().isEmpty(), "El yunque sigue siendo demasiado caro: " + anvil.getLevelCost());
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void bigCreatureTechniquesWork(TestContext ctx) {
        for (int x = 0; x < 8; x++) for (int z = 0; z < 8; z++) ctx.setBlockState(new BlockPos(x, 1, z), Blocks.STONE);
        var world = ctx.getWorld();
        // Aliento: daña lo que está delante y no lo de detrás.
        var caster = ctx.spawnEntity(EntityType.COW, 1, 2, 4);
        var front = ctx.spawnEntity(EntityType.PIG, 4, 2, 4);
        var back = ctx.spawnEntity(EntityType.SHEEP, 0, 2, 4);
        Vec3d mouth = caster.getEyePos();
        BigCreatures.breathe(world, caster, mouth, new Vec3d(1, 0, 0), 6, 3F, BigCreatures.Breath.FIRE);
        ctx.assertTrue(front.isOnFire() && !back.isOnFire(), "El aliento no va en cono hacia delante");
        // Partes: se crean, siguen al cuerpo y le pasan el daño multiplicado.
        var specs = List.of(new BigCreatures.PartSpec("head", 2, 0.5, 0, 1F, 1.5F));
        var parts = BigCreatures.tickParts(caster, null, specs);
        float before = caster.getHealth();
        parts.get(0).damage(world.getDamageSources().generic(), 2F);
        ctx.assertTrue(parts.size() == 1 && Math.abs(before - caster.getHealth() - 3F) < 0.01F, "La cabeza no pasa ×1.5 de daño");
        var calf = ctx.spawnEntity(EntityType.CHICKEN, 3, 2, 5);
        // Destrucción: rompe un bloque blando delante al chocar.
        BlockPos dirt = new BlockPos(6, 2, 2);
        ctx.setBlockState(dirt, Blocks.DIRT);
        var smasher = ctx.spawnEntity(EntityType.COW, 6, 2, 1);
        smasher.setYaw(0F);
        smasher.horizontalCollision = true;
        ctx.assertTrue(BigCreatures.smash(smasher) > 0 && ctx.getBlockState(dirt).isAir(), "No rompe bloques al chocar");
        // Cría de dragón: guarida con tesoro.
        var player = survivalPlayer(ctx, 2);
        var pet = ctx.spawnEntity(ModEntities.DRAGON_PET, 3, 2, 6);
        pet.setOwner(player);
        player.setStackInHand(Hand.MAIN_HAND, new ItemStack(Items.GOLD_INGOT));
        pet.interactMob(player, Hand.MAIN_HAND);
        for (int i = 0; i < 4; i++) ctx.setBlockState(new BlockPos(1 + i, 2, 7), Blocks.GOLD_BLOCK);
        ctx.assertTrue(pet.home() != null && pet.countHoard() == 4 && pet.hunger() == 100, "La guarida o el tesoro no funcionan");
        parts.forEach(Entity::discard);
        removePlayer(ctx, player);
        // Miedo (cuando ya están en el suelo; recién aparecidos no pueden buscar camino).
        ctx.runAtTick(10, () -> {
            ctx.assertTrue(BigCreatures.scare(caster, 3) > 0 && calf.getNavigation().isFollowingPath(), "Los animales no huyen");
            ctx.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void structuresHaveVariantsAndWeathering(TestContext ctx) {
        var templates = ctx.getWorld().getStructureTemplateManager();
        for (String name : List.of("dungeon", "stone_ruin", "bandit_camp")) {
            for (String v : List.of("", "_2", "_3")) {
                ctx.assertTrue(templates.getTemplate(id(name + v)).isPresent(), "Falta la variante " + name + v);
            }
            var pool = ctx.getWorld().getRegistryManager().get(RegistryKeys.TEMPLATE_POOL).get(id(name + "/start"));
            ctx.assertTrue(pool != null && pool.getElementCount() == 3, "El pool de " + name + " no tiene 3 variantes");
        }
        ctx.assertTrue(ctx.getWorld().getRegistryManager().get(RegistryKeys.PROCESSOR_LIST).containsId(id("weathering")),
                "Falta el procesador de envejecido");
        var set = ctx.getWorld().getRegistryManager().get(RegistryKeys.STRUCTURE_SET).get(id("stone_ruin"));
        ctx.assertTrue(set != null && set.placement() instanceof RandomSpreadStructurePlacement, "Colocación mal");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void creeperVariantsLeaveTheirMark(TestContext ctx) {
        for (int x = 0; x < 7; x++) for (int z = 0; z < 7; z++) ctx.setBlockState(new BlockPos(x, 1, z), Blocks.STONE);
        var player = survivalPlayer(ctx, 3);
        BlockPos center = ctx.getAbsolutePos(new BlockPos(3, 2, 3));
        CreeperVariants.aftermath(ctx.getWorld(), center, CreeperVariants.Kind.FROST);
        ctx.assertTrue(player.hasStatusEffect(StatusEffects.SLOWNESS) && player.getFrozenTicks() > 0, "El de escarcha no congela");
        CreeperVariants.aftermath(ctx.getWorld(), center, CreeperVariants.Kind.TOXIC);
        ctx.assertTrue(!ctx.getWorld().getEntitiesByClass(AreaEffectCloudEntity.class, new Box(center).expand(2), e -> true).isEmpty(),
                "El tóxico no deja nube");
        CreeperVariants.aftermath(ctx.getWorld(), center, CreeperVariants.Kind.MAGMA);
        ctx.assertTrue(player.isOnFire(), "El de magma no quema");
        for (var type : CreeperVariants.ALL) {
            var creeper = type.create(ctx.getWorld());
            ctx.assertTrue(creeper != null && creeper.kind() != null, "Variante sin tipo: " + type);
        }
        ctx.assertTrue(CreeperVariants.MAGMA_CREEPER.isFireImmune(), "El de magma arde");
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 40)
    public void decorationsWork(TestContext ctx) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) ctx.setBlockState(new BlockPos(x, 1, z), Blocks.STONE);
        var player = survivalPlayer(ctx, 2);
        BlockPos chair = ctx.getAbsolutePos(new BlockPos(1, 2, 1));
        ctx.setBlockState(new BlockPos(1, 2, 1), Decorations.CHAIR);
        ctx.assertTrue(Decorations.sit(ctx.getWorld(), chair, player) && player.getVehicle() instanceof Decorations.SeatEntity,
                "No se puede sentar en la silla");
        player.stopRiding();
        BlockPos lamp = new BlockPos(3, 2, 1);
        ctx.setBlockState(lamp, Decorations.LAMP);
        ctx.useBlock(lamp, player);
        ctx.assertTrue(!ctx.getBlockState(lamp).get(Decorations.LampBlock.LIT), "La lámpara no se apaga");
        BlockPos basket = new BlockPos(1, 2, 3);
        ctx.setBlockState(basket, Decorations.BASKET);
        ctx.assertTrue(ctx.getBlockEntity(basket) instanceof Decorations.BasketEntity b && b.size() == 9, "El cesto no guarda 9");
        BlockPos fire = new BlockPos(3, 2, 3);
        ctx.setBlockState(fire, Decorations.FIREPLACE);
        Decorations.FireplaceBlock.warm(ctx.getWorld(), ctx.getAbsolutePos(fire));
        ctx.assertTrue(player.hasStatusEffect(StatusEffects.REGENERATION), "La chimenea no regenera");
        ctx.runAtTick(5, () -> {
            ctx.assertTrue(ctx.getWorld().getEntitiesByClass(Decorations.SeatEntity.class, new Box(chair), e -> true).isEmpty(),
                    "El asiento no desaparece al levantarse");
            removePlayer(ctx, player);
            ctx.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void grandCastleHasEveryMonsterAndTheEmperor(TestContext ctx) {
        var mobs = GrandCastle.mobs();
        ctx.assertTrue(mobs.size() >= 40 && mobs.contains(EntityType.ZOMBIE) && mobs.contains(EntityType.ENDERMAN)
                && mobs.contains(ModEntities.VOID_WATCHER), "Faltan monstruos en el castillo: " + mobs.size());
        ctx.assertTrue(mobs.stream().noneMatch(ModEntities.BOSSES::contains) && !mobs.contains(ModEntities.CASTLE_EMPEROR)
                && !mobs.contains(EntityType.WITHER), "Un jefe se coló en las oleadas");
        var throne = (Dungeons.CoreBlock) Dungeons.CASTLE_THRONE;
        ctx.assertTrue(throne.totalWaves() == GrandCastle.waveCount() + 1 && throne.totalWaves() >= 5, "Oleadas del castillo mal");
        var emperor = ModEntities.CASTLE_EMPEROR.create(ctx.getWorld());
        ctx.assertTrue(emperor.getMaxHealth() >= 1024, "El emperador es débil");
        var template = ctx.getWorld().getStructureTemplateManager().getTemplate(id("grand_castle"));
        ctx.assertTrue(template.isPresent() && template.get().getSize().getX() == 63, "Falta la plantilla del castillo");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void dungeonWavesGrowWithWorldDifficulty(TestContext ctx) {
        var wave = Dungeons.WAVES.get(0);
        ctx.assertTrue(Dungeons.CoreEntity.scaled(wave, 0).size() == wave.size(), "Al principio la oleada no debe crecer");
        ctx.assertTrue(Dungeons.CoreEntity.scaled(wave, 5).size() == wave.size() + 2, "Con nivel 5 deben salir 2 monstruos más");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void mountsLevelUpAndGetStronger(TestContext ctx) {
        ctx.setBlockState(new BlockPos(1, 1, 1), Blocks.STONE);
        var wolf = ctx.spawnEntity(Mounts.GIANT_WOLF, 1, 2, 1);
        double health = wolf.getMaxHealth(), speed = wolf.getAttributeValue(EntityAttributes.GENERIC_MOVEMENT_SPEED);
        ctx.assertTrue(MountEntity.levelFor(29) == 0 && MountEntity.levelFor(30) == 1
                && MountEntity.levelFor(100000) == MountEntity.MAX_LEVEL, "Umbrales de nivel mal");
        wolf.addMountXp(750);
        ctx.assertTrue(wolf.level() == 5 && wolf.getMaxHealth() > health * 1.4
                && wolf.getAttributeValue(EntityAttributes.GENERIC_MOVEMENT_SPEED) > speed, "La montura no mejora al subir de nivel");
        var nbt = new NbtCompound();
        wolf.writeCustomDataToNbt(nbt);
        ctx.assertTrue(nbt.getInt("MountXp") == 750, "El nivel no se guarda");
        wolf.discard();
        ctx.complete();
    }

    // ------------------------------------------------------------------ gusano de mina

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void mineWormLooksLikeItsDimension(TestContext ctx) {
        var server = ctx.getWorld().getServer();
        for (var variant : DimensionVariant.values()) {
            var key = RegistryKey.of(RegistryKeys.WORLD, variant.dimension);
            ctx.assertTrue(server.getWorld(key) != null, "No existe la dimensión " + variant.dimension);
            ctx.assertTrue(DimensionVariant.of(key) == variant, "Variante equivocada para " + variant.dimension);
        }
        var worm = ModEntities.MINE_WORM.spawn(ctx.getWorld(), ctx.getAbsolutePos(new BlockPos(1, 2, 1)), SpawnReason.NATURAL);
        ctx.assertTrue(worm != null && worm.getVariant() == DimensionVariant.OVERWORLD, "El gusano del mundo normal no tiene su variante");
        ctx.assertTrue(server.getReloadableRegistries().getLootTable(ModEntities.MINE_WORM.getLootTableId()) != LootTable.EMPTY,
                "Falta el botín del gusano");
        ctx.complete();
    }

    // ------------------------------------------------------------------ almacenamiento

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void storageCablesLinkDistantChestsToTheTerminal(TestContext ctx) {
        BlockPos terminal = new BlockPos(0, 1, 0), far = new BlockPos(4, 1, 0);
        ctx.setBlockState(terminal, Storage.TERMINAL);
        ctx.setBlockState(far, Blocks.CHEST);
        ((Inventory) ctx.getBlockEntity(far)).setStack(0, new ItemStack(Items.DIAMOND, 5));
        var world = ctx.getWorld();
        ctx.assertTrue(StorageNetwork.scan(world, ctx.getAbsolutePos(terminal)).containers() == 0, "Sin tubos no debía verlo");
        for (int x = 1; x < 4; x++) {
            BlockPos abs = ctx.getAbsolutePos(new BlockPos(x, 1, 0));
            world.setBlockState(abs, StorageCableBlock.withConnections(world, abs, Storage.CABLE.getDefaultState()));
        }
        var cable = ctx.getBlockState(new BlockPos(1, 1, 0));
        ctx.assertTrue(cable.get(ConnectingBlock.WEST) && cable.get(ConnectingBlock.EAST)
                && !cable.get(ConnectingBlock.UP), "El tubo no se unió a sus vecinos");
        ctx.assertTrue(ctx.getBlockState(new BlockPos(3, 1, 0)).get(ConnectingBlock.EAST), "El tubo no se unió al cofre");
        var network = StorageNetwork.scan(world, ctx.getAbsolutePos(terminal));
        ctx.assertTrue(network.containers() == 1 && network.contents().getFirst().count() == 5, "El tubo no llevó al cofre");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void storageImporterAndExporterMoveItemsWithTheirFilter(TestContext ctx) {
        BlockPos terminal = new BlockPos(0, 1, 0), netChest = new BlockPos(1, 1, 0), source = new BlockPos(3, 1, 0), dest = new BlockPos(1, 1, 2);
        ctx.setBlockState(terminal, Storage.TERMINAL);
        ctx.setBlockState(netChest, Blocks.CHEST);
        ctx.setBlockState(source, Blocks.CHEST);
        ctx.setBlockState(dest, Blocks.CHEST);
        ctx.setBlockState(new BlockPos(2, 1, 0), Storage.IMPORTER.getDefaultState()
                .with(StoragePortBlock.FACING, Direction.EAST));
        ctx.setBlockState(new BlockPos(1, 1, 1), Storage.EXPORTER.getDefaultState()
                .with(StoragePortBlock.FACING, Direction.SOUTH));
        var src = (Inventory) ctx.getBlockEntity(source);
        src.setStack(0, new ItemStack(Items.COBBLESTONE, 16));
        var world = ctx.getWorld();
        ctx.assertTrue(StorageNetwork.scan(world, ctx.getAbsolutePos(terminal)).containers() == 1,
                "Los cofres a los que miran los puertos no son de la red");
        var importer = (StoragePortBlock.PortEntity) ctx.getBlockEntity(new BlockPos(2, 1, 0));
        ctx.assertTrue(importer.transfer() == 8 && src.getStack(0).getCount() == 8, "El importador no metió 8");
        var netInv = (Inventory) ctx.getBlockEntity(netChest);
        ctx.assertTrue(netInv.count(Items.COBBLESTONE) == 8, "La red no recibió la roca");
        var exporter = (StoragePortBlock.PortEntity) ctx.getBlockEntity(new BlockPos(1, 1, 1));
        ctx.assertTrue(exporter.transfer() == 0, "Sin filtro el exportador no saca nada");
        exporter.filter = new ItemStack(Items.COBBLESTONE);
        ctx.assertTrue(exporter.transfer() == 8, "El exportador no sacó 8");
        ctx.assertTrue(((Inventory) ctx.getBlockEntity(dest)).count(Items.COBBLESTONE) == 8
                && netInv.count(Items.COBBLESTONE) == 0, "La roca no llegó al cofre del exportador");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void backpackUpgradesFeedAndRestock(TestContext ctx) {
        var player = survivalPlayer(ctx, 1);
        var item = (BackpackItem) Backpacks.BACKPACK;
        ItemStack bag = new ItemStack(item);
        bag.set(DataComponentTypes.CONTAINER, ContainerComponent.fromStacks(
                List.of(new ItemStack(Items.BREAD, 2), new ItemStack(Items.TORCH, 30))));
        ctx.assertTrue(BackpackUpgrades.add(bag, BackpackUpgrades.Upgrade.FEEDING)
                && !BackpackUpgrades.add(bag, BackpackUpgrades.Upgrade.FEEDING), "Mejora repetida");
        player.getHungerManager().setFoodLevel(6);
        ctx.assertTrue(BackpackUpgrades.feed(player, bag, item) && player.getHungerManager().getFoodLevel() > 6, "No comió de la mochila");
        player.getInventory().selectedSlot = 0;
        player.getInventory().setStack(0, new ItemStack(Items.TORCH, 2));
        ctx.assertTrue(BackpackUpgrades.restock(player, bag, item) && player.getMainHandStack().getCount() == 32, "No repuso la mano");
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void personalLootGravesAndDiet(TestContext ctx) {
        var a = survivalPlayer(ctx, 1);
        var b = survivalPlayer(ctx, 1);
        // Botín por jugador: cada uno ve su cofre.
        BlockPos chestPos = new BlockPos(3, 1, 3);
        ctx.setBlockState(chestPos, Blocks.CHEST);
        var box = (LootableContainerBlockEntity) ctx.getBlockEntity(chestPos);
        box.setLootTable(RegistryKey.of(RegistryKeys.LOOT_TABLE, Identifier.ofVanilla("chests/simple_dungeon")), 42L);
        var mine = PersonalLoot.personal(a, box);
        ctx.assertTrue(mine != null && !mine.isEmpty() && box.getLootTable() == null, "El cofre no dio botín propio");
        mine.clear();
        ctx.assertTrue(PersonalLoot.personal(a, box).isEmpty(), "No se guardó lo que sacó el jugador");
        ctx.assertTrue(!PersonalLoot.personal(b, box).isEmpty(), "El otro jugador se quedó sin botín");
        // Tumba: guarda todo y solo el dueño la abre.
        for (int x = 0; x < 3; x++) for (int z = 0; z < 3; z++) ctx.setBlockState(new BlockPos(x, 0, z), Blocks.STONE);
        a.getInventory().clear();
        a.getInventory().insertStack(new ItemStack(Items.DIAMOND, 3));
        a.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
        ctx.assertTrue(Graves.bury(a) && a.getInventory().isEmpty(), "No se hizo la tumba");
        BlockPos gravePos = a.getBlockPos();
        ctx.assertTrue(ctx.getWorld().getBlockEntity(gravePos) instanceof Graves.GraveEntity, "No hay tumba donde murió");
        var grave = (Graves.GraveEntity) ctx.getWorld().getBlockEntity(gravePos);
        ctx.assertTrue(!grave.canOpen(b) && grave.canOpen(a) && grave.items.size() == 2, "La tumba no es solo del dueño");
        Graves.restore(a, grave);
        ctx.assertTrue(a.getEquippedStack(EquipmentSlot.CHEST).isOf(Items.IRON_CHESTPLATE) && a.getInventory().count(Items.DIAMOND) == 3,
                "La tumba no devolvió las cosas");
        ctx.getWorld().removeBlock(gravePos, false);
        // Variedad: repetir la misma comida alimenta menos.
        a.getHungerManager().setFoodLevel(0);
        ItemStack bread = new ItemStack(Items.BREAD, 5);
        var food = bread.get(DataComponentTypes.FOOD);
        a.eatFood(ctx.getWorld(), bread, food);
        a.eatFood(ctx.getWorld(), bread, food);
        ctx.assertTrue(a.getHungerManager().getFoodLevel() == 9 && Diet.factor(a.getAttachedOrCreate(Diet.RECENT), Items.BREAD) == 0.5F,
                "El pan repetido llena igual: " + a.getHungerManager().getFoodLevel());
        removePlayer(ctx, a);
        removePlayer(ctx, b);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void quirkyFaunaHaveTheirHabits(TestContext ctx) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) ctx.setBlockState(new BlockPos(x, 0, z), Blocks.DIRT);
        ctx.setBlockState(new BlockPos(4, 1, 4), Blocks.CHEST);
        var chest = (Inventory) ctx.getBlockEntity(new BlockPos(4, 1, 4));
        chest.setStack(0, new ItemStack(Items.BREAD, 2));
        var raccoon = ctx.spawnEntity(QuirkyFauna.RACCOON, new BlockPos(2, 1, 2));
        ctx.assertTrue(raccoon.steal() && raccoon.getMainHandStack().isOf(Items.BREAD) && chest.getStack(0).getCount() == 1, "El mapache no robó comida");
        ctx.setBlockState(new BlockPos(2, 1, 2), Blocks.WATER);
        raccoon.refreshPositionAndAngles(ctx.getAbsolute(new Vec3d(2.5, 1, 2.5)), 0, 0);
        for (int i = 0; i < 8; i++) raccoon.wash();
        ctx.assertTrue(raccoon.getMainHandStack().isEmpty(), "El mapache no lavó ni se comió la comida");
        var pangolin = ctx.spawnEntity(QuirkyFauna.PANGOLIN, new BlockPos(1, 1, 3));
        var hit = ctx.getWorld().getDamageSources().generic();
        pangolin.damage(hit, 2);
        float before = pangolin.getHealth();
        pangolin.timeUntilRegen = 0;
        pangolin.damage(hit, 5);
        ctx.assertTrue(pangolin.rolled() && before - pangolin.getHealth() <= 1.01F, "El pangolín no se enrolló: " + (before - pangolin.getHealth()));
        var mole = ctx.spawnEntity(QuirkyFauna.MOLE, new BlockPos(3, 1, 1));
        ctx.runAtTick(5, () -> {
            ctx.assertTrue(mole.dig(), "El topo no desenterró nada");
            ctx.assertTrue(!ctx.getWorld().getEntitiesByClass(ItemEntity.class, mole.getBoundingBox().expand(2), e -> true).isEmpty(), "No hay hallazgo");
            ctx.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void betterDungeonsAndMineshafts(TestContext ctx) {
        var world = ctx.getWorld();
        BlockPos o = ctx.getAbsolutePos(new BlockPos(5, 2, 5));
        for (BlockPos p : BlockPos.iterate(o.add(-4, -1, -4), o.add(4, 5, 4))) world.setBlockState(p, Blocks.STONE.getDefaultState());
        for (int y = 0; y < 2; y++) world.setBlockState(o.add(4, y, 0), Blocks.AIR.getDefaultState()); // una abertura
        ctx.assertTrue(BetterDungeons.canPlace(world, o), "La cripta no cabe en una cueva cerrada con una abertura");
        BetterDungeons.build(world, o, world.getRandom(), BetterDungeons.Variant.CRYPT);
        ctx.assertTrue(world.getBlockState(o).isOf(Blocks.SPAWNER), "La cripta no tiene generador");
        long chests = StreamSupport.stream(BlockPos.iterate(o.add(-4, 0, -4), o.add(4, 0, 4)).spliterator(), false)
                .filter(p -> world.getBlockState(p).isOf(Blocks.CHEST)).count();
        ctx.assertTrue(chests >= 2 && world.isAir(o.add(4, 0, 0)), "La cripta no tiene cofres o tapó la abertura: " + chests);
        // Soporte de mina: dos postes y una viga de tres tablas.
        BlockPos m = ctx.getAbsolutePos(new BlockPos(2, 1, 12));
        for (int y = 0; y < 2; y++) { world.setBlockState(m.add(-1, y, 0), Blocks.OAK_FENCE.getDefaultState()); world.setBlockState(m.add(1, y, 0), Blocks.OAK_FENCE.getDefaultState()); }
        for (int x = -1; x <= 1; x++) world.setBlockState(m.add(x, 2, 0), Blocks.OAK_PLANKS.getDefaultState());
        world.setBlockState(m.down(), Blocks.STONE.getDefaultState());
        world.setBlockState(m, Blocks.RAIL.getDefaultState());
        BetterDungeons.decorateMine(world, m.add(-2, -1, -1), m.add(2, 3, 1), world.getRandom(), 1F);
        ctx.assertTrue(world.getBlockState(m.up()).isOf(Blocks.LANTERN), "No colgó el farolillo en la viga");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void spouseBringsGiftsAndDivorceEndsMarriage(TestContext ctx) {
        var player = survivalPlayer(ctx, 1);
        var villager = ctx.spawnEntity(EntityType.VILLAGER, new BlockPos(2, 1, 2));
        var l = VillagerLife.life(villager);
        villager.setAttached(VillagerLife.LIFE, new VillagerLife.Life(l.name(), l.female(), l.personality(), l.likes(),
                l.dislikes(), l.relations(), l.days(), player.getUuidAsString(), l.parent()));
        player.setAttached(VillagerLife.SPOUSE, villager.getUuidAsString());
        int before = player.getInventory().main.stream().mapToInt(ItemStack::getCount).sum();
        ctx.assertTrue(VillagerLife.giveSpouseGift(player) && !VillagerLife.giveSpouseGift(player), "El cónyuge no dio un regalo al día");
        ctx.assertTrue(player.getInventory().main.stream().mapToInt(ItemStack::getCount).sum() == before + 1, "No llegó el regalo");
        VillagerLife.act(player, villager, VillagerLife.Action.DIVORCE, 0);
        ctx.assertTrue(player.getAttachedOrElse(VillagerLife.SPOUSE, "").isEmpty()
                && VillagerLife.life(villager).spouse().isEmpty(), "El divorcio no deshizo la boda");
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void forgeLordTelegraphsAttacksByPhase(TestContext ctx) {
        for (int x = 0; x < 9; x++) for (int z = 0; z < 9; z++) ctx.setBlockState(new BlockPos(x, 0, z), Blocks.STONE);
        var world = ctx.getWorld();
        var boss = ForgeLord.summon(world, ctx.getAbsolutePos(new BlockPos(4, 1, 4)));
        var player = survivalPlayer(ctx, 1);
        player.refreshPositionAndAngles(boss.getX() + 2, boss.getY(), boss.getZ(), 0, 0);
        ctx.assertTrue(boss.healthPhase() == 1 && boss.choose(2) != ForgeLord.Pose.CHARGE, "Fase 1 mal elegida");
        boss.start(ForgeLord.Pose.SLAM);
        ctx.assertTrue("slam".equals(boss.rigPose()), "Sin pose de martillazo");
        for (int i = 0; i < 17; i++) boss.tickPose(world);
        ctx.assertTrue(boss.slam(world) == 1, "El martillazo no alcanzó al jugador cercano");
        for (int i = 0; i < 20; i++) boss.tickPose(world);
        ctx.assertTrue(boss.pose() == ForgeLord.Pose.NONE && boss.cooldown > 0, "La pose no terminó");
        boss.setHealth(boss.getMaxHealth() * 0.2F);
        boss.phase = boss.healthPhase();
        ctx.assertTrue(boss.phase == 3 && boss.choose(10) != ForgeLord.Pose.SLAM, "La fase 3 no cambia de ataques");
        boss.start(ForgeLord.Pose.ERUPT);
        boss.tickPose(world);
        ctx.assertTrue(!boss.eruptions.isEmpty(), "La erupción no marcó sitios antes de estallar");
        boss.discard();
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void foodBagsSkipRepetitionWhenVaried(TestContext ctx) {
        var player = survivalPlayer(ctx, 1);
        var bags = FoodBagItem.SMALL;
        ItemStack bag = new ItemStack(bags);
        ctx.assertTrue(bags.insert(bag, new ItemStack(Items.BREAD, 10)) == 10 && bags.insert(bag, new ItemStack(Items.APPLE, 10)) == 10
                && bags.insert(bag, new ItemStack(Items.COOKED_COD, 5)) == 5 && bags.insert(bag, new ItemStack(Items.CARROT, 5)) == 0
                && bags.insert(bag, new ItemStack(Items.BREAD, 3)) == 3, "La bolsa pequeña no guarda 3 tipos");
        // Variada: comer pan seguido llena siempre igual.
        player.getHungerManager().setFoodLevel(0);
        for (int i = 0; i < 3; i++) {
            ItemStack only = new ItemStack(bags);
            bags.insert(only, new ItemStack(Items.BREAD, 5));
            bags.insert(only, new ItemStack(Items.APPLE, 1));
            bags.insert(only, new ItemStack(Items.COOKED_COD, 1));
            Diet.bagKinds = 3;
            player.eatFood(ctx.getWorld(), new ItemStack(Items.BREAD), Items.BREAD.getComponents().get(DataComponentTypes.FOOD));
            Diet.bagKinds = 0;
        }
        ctx.assertTrue(player.getHungerManager().getFoodLevel() == 15, "Con bolsa variada contó la repetición: " + player.getHungerManager().getFoodLevel());
        // Un solo tipo: cuenta, pero menos que sin bolsa (5 + 4,5 → 5 + 5 redondeado... usa el factor).
        var recent = player.getAttachedOrCreate(Diet.RECENT);
        ctx.assertTrue(Diet.bagFactor(recent, Items.BREAD) > Diet.factor(recent, Items.BREAD), "La bolsa de un tipo no castiga menos");
        // Comer directamente: elige la menos repetida y la saca de la bolsa.
        player.getHungerManager().setFoodLevel(0);
        ItemStack eaten = FoodBagItem.eatFrom(player, bag);
        ctx.assertTrue(!eaten.isOf(Items.BREAD) && !eaten.isEmpty() && player.getHungerManager().getFoodLevel() > 0, "No comió de la bolsa la comida menos repetida");
        ItemStack big = new ItemStack(FoodBagItem.LARGE);
        Item[] six = {Items.BREAD, Items.APPLE, Items.CARROT, Items.COOKED_COD, Items.BAKED_POTATO, Items.COOKIE};
        for (Item i : six) FoodBagItem.LARGE.insert(big, new ItemStack(i));
        ctx.assertTrue(FoodBagItem.contents(big).size() == 6 && FoodBagItem.LARGE.insert(big, new ItemStack(Items.BEEF)) == 0,
                "La bolsa grande no guarda 6 tipos");
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void guardianTorchStopsNaturalMonsters(TestContext ctx) {
        var zombie = EntityType.ZOMBIE.create(ctx.getWorld());
        zombie.refreshPositionAndAngles(ctx.getAbsolute(new Vec3d(10.5, 1, 10.5)), 0, 0);
        ctx.assertTrue(!GuardianTorch.blocks(zombie, ctx.getWorld(), SpawnReason.NATURAL), "Bloquea sin antorcha");
        ctx.setBlockState(new BlockPos(1, 1, 1), GuardianTorch.TORCH);
        ctx.assertTrue(GuardianTorch.blocks(zombie, ctx.getWorld(), SpawnReason.NATURAL)
                && !zombie.canSpawn(ctx.getWorld(), SpawnReason.NATURAL), "La antorcha no impide la aparición natural");
        ctx.assertTrue(!GuardianTorch.blocks(zombie, ctx.getWorld(), SpawnReason.SPAWNER), "Bloquea también los generadores");
        ctx.setBlockState(new BlockPos(1, 1, 1), Blocks.AIR);
        ctx.assertTrue(!GuardianTorch.blocks(zombie, ctx.getWorld(), SpawnReason.NATURAL), "Sigue protegiendo tras romperla");
        zombie.discard();
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void handLightFollowsTheTorch(TestContext ctx) {
        var player = survivalPlayer(ctx, 1);
        player.setStackInHand(Hand.MAIN_HAND, new ItemStack(Items.TORCH));
        HandLights.update(player);
        BlockPos at = HandLights.placed(player);
        ctx.assertTrue(at != null && ctx.getWorld().getBlockState(at).isOf(Blocks.LIGHT)
                && ctx.getWorld().getBlockState(at).get(LightBlock.LEVEL_15) == 14, "La antorcha en la mano no da luz");
        player.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);
        HandLights.update(player);
        ctx.assertTrue(HandLights.placed(player) == null && ctx.getWorld().getBlockState(at).isAir(), "La luz no se quitó al guardar la antorcha");
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void jarUrnAndBunting(TestContext ctx) {
        ctx.setBlockState(new BlockPos(1, 1, 1), Supplies.JAR);
        var jar = (Supplies.JarEntity) ctx.getBlockEntity(new BlockPos(1, 1, 1));
        ItemStack cookies = new ItemStack(Items.COOKIE, 40);
        ctx.assertTrue(jar.insert(cookies) == 40 && jar.insert(new ItemStack(Items.APPLE)) == 0 && jar.insert(new ItemStack(Items.COOKIE, 30)) == 24,
                "El frasco no guarda un solo tipo hasta un montón");
        ctx.assertTrue(jar.take(1).getCount() == 1 && jar.stack.getCount() == 63, "No se saca del frasco");
        var urnLoot = ctx.getWorld().getServer().getReloadableRegistries().getLootTable(RegistryKey.of(
                RegistryKeys.LOOT_TABLE, id("gameplay/urn_contents")));
        var drops = urnLoot.generateLoot(new LootContextParameterSet.Builder(ctx.getWorld()).build(LootContextTypes.EMPTY));
        ctx.assertTrue(!drops.isEmpty(), "La vasija no suelta nada");
        ctx.setBlockState(new BlockPos(3, 1, 1), Supplies.BUNTING);
        ctx.assertTrue(ctx.getBlockState(new BlockPos(3, 1, 1)).getCollisionShape(ctx.getWorld(), ctx.getAbsolutePos(new BlockPos(3, 1, 1))).isEmpty(), "Los banderines estorban");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void newCropsGrowAndCookIntoDishes(TestContext ctx) {
        var crop = Farming.Crop.EGGPLANT;
        ctx.setBlockState(new BlockPos(1, 0, 1), Blocks.FARMLAND);
        ctx.setBlockState(new BlockPos(1, 1, 1), crop.block.withAge(crop.block.getMaxAge()));
        ctx.assertTrue(crop.block.isMature(ctx.getBlockState(new BlockPos(1, 1, 1))) && crop.produce.getComponents().contains(DataComponentTypes.FOOD),
                "La berenjena no crece o no se come");
        ctx.assertTrue(Cooking.match(List.of(Farming.Crop.ONION.produce, Farming.Crop.BELL_PEPPER.produce,
                crop.produce, Farming.Crop.TOMATO.produce)) == Cooking.RATATOUILLE, "No sale el pisto");
        ctx.assertTrue(Cooking.match(List.of(Farming.Crop.PEANUT.produce, Cooking.CHICKEN_CUTS,
                Farming.Crop.CHILI.produce, Farming.Crop.ONION.produce)) == Cooking.PEANUT_STEW, "No sale el guiso de cacahuete");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void harvestLeavesAndOrbs(TestContext ctx) {
        var player = survivalPlayer(ctx, 1);
        BlockPos crop = new BlockPos(2, 1, 2);
        ctx.setBlockState(crop.down(), Blocks.FARMLAND);
        ctx.setBlockState(crop, ((CropBlock) Blocks.WHEAT).withAge(7));
        QualityOfLife.harvest(ctx.getWorld(), ctx.getAbsolutePos(crop), player);
        ctx.assertTrue(ctx.getBlockState(crop).isOf(Blocks.WHEAT) && ((CropBlock) Blocks.WHEAT).getAge(ctx.getBlockState(crop)) == 0,
                "El trigo no se replantó");
        ctx.assertTrue(!ctx.getWorld().getEntitiesByClass(ItemEntity.class, new Box(ctx.getAbsolutePos(crop)).expand(2),
                e -> e.getStack().isOf(Items.WHEAT)).isEmpty(), "No soltó el trigo");
        BlockPos leaf = new BlockPos(5, 1, 5);
        ctx.setBlockState(leaf, Blocks.OAK_LEAVES.getDefaultState().with(LeavesBlock.DISTANCE, 7));
        QualityOfLife.leavesAround(ctx.getWorld(), ctx.getAbsolutePos(leaf));
        ctx.runAtTick(70, () -> {
            QualityOfLife.tickDecay();
            ctx.assertTrue(ctx.getBlockState(leaf).isAir(), "Las hojas sin tronco no cayeron");
            var orb = new ExperienceOrbEntity(ctx.getWorld(), player.getX(), player.getY(), player.getZ(), 7);
            var orb2 = new ExperienceOrbEntity(ctx.getWorld(), player.getX() + 1, player.getY(), player.getZ(), 5);
            ctx.getWorld().spawnEntity(orb);
            ctx.getWorld().spawnEntity(orb2);
            int before = player.totalExperience;
            ctx.assertTrue(QualityOfLife.gatherOrbs(player) == 2 && player.totalExperience == before + 12, "No recogió los orbes de golpe");
            removePlayer(ctx, player);
            ctx.complete();
        });
    }

    /** Suma de un atributo del objeto puesto en su sitio, como la cuenta el juego. */
    private static double worn(ItemStack stack, RegistryEntry<EntityAttribute> attribute) {
        double[] total = {0};
        EquipmentSlot slot = stack.getItem() instanceof ArmorItem armor ? armor.getSlotType() : EquipmentSlot.MAINHAND;
        stack.applyAttributeModifiers(slot, (key, modifier) -> {
            if (key.equals(attribute) && !CraftRarity.isAffix(modifier)) total[0] += modifier.value();
        });
        return total[0];
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void mapPointsAreSavedPerWorld(TestContext ctx) {
        try {
            Path one = Files.createTempDirectory("mapa"), two = Files.createTempDirectory("mapa");
            MapPoints.load(one);
            MapPoints.add("Casa", "minecraft:overworld", 10, 64, -20).color = 4;
            MapPoints.add("Mina ñ", "minecraft:the_nether", -5, null, 7);
            MapPoints.save();
            MapPoints.load(two);
            ctx.assertTrue(MapPoints.ALL.isEmpty(), "Los puntos de un mundo salen en otro");
            MapPoints.load(one);
            var home = MapPoints.ALL.getFirst();
            ctx.assertTrue(MapPoints.ALL.size() == 2 && home.name.equals("Casa") && home.x == 10 && home.y == 64 && home.z == -20 && home.color == 4
                    && MapPoints.ALL.get(1).y == null && MapPoints.ALL.get(1).name.equals("Mina ñ"), "Los puntos no se guardan bien");
            Files.writeString(one.resolve("puntos.json"), "[{");
            MapPoints.load(one);
            ctx.assertTrue(MapPoints.ALL.isEmpty(), "Un archivo estropeado no debe cerrar el juego");
        } catch (IOException e) {
            throw new AssertionError(e);
        }
        ctx.assertTrue(Arrays.equals(UiLayout.toEdge(10, -5, 28, 28), new int[]{10, -5}) && Arrays.equals(UiLayout.toEdge(280, -140, 28, 28), new int[]{28, -14}),
                "Una marca lejana va al borde en su misma dirección");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void forgeWindowUpgradesLevelRarityAndGems(TestContext ctx) {
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        var inv = player.getInventory();
        BlockPos pos = new BlockPos(2, 2, 2);
        ctx.setBlockState(pos, WeaponUpgrade.FORGE);
        Supplier<ForgeScreenHandler> open = () -> {
            ctx.getBlockState(pos).onUse(ctx.getWorld(), player, new BlockHitResult(Vec3d.ofCenter(ctx.getAbsolutePos(pos)), Direction.UP, ctx.getAbsolutePos(pos), false));
            return (ForgeScreenHandler) player.currentScreenHandler;
        };
        inv.selectedSlot = 4;
        inv.setStack(4, new ItemStack(Items.DIAMOND_SWORD));
        ForgeScreenHandler forge = open.get();
        int level = ForgeScreenHandler.Action.LEVEL.ordinal(), rarity = ForgeScreenHandler.Action.RARITY.ordinal(), gem = ForgeScreenHandler.Action.GEM.ordinal();
        ctx.assertTrue(forge.target().isOf(Items.DIAMOND_SWORD) && inv.getStack(4).isEmpty(), "La espada de la mano debía pasar a la ranura");
        ctx.assertTrue(!forge.onButtonClick(player, level) && !forge.onButtonClick(player, rarity) && !forge.onButtonClick(player, gem), "Sin pagar no se mejora");
        inv.setStack(20, new ItemStack(ModItems.REFINING_CRYSTAL, 3));
        ctx.assertTrue(forge.onButtonClick(player, level) && WeaponUpgrade.level(forge.target()) == 1
                && ForgeScreenHandler.outcome(forge.news()) == ForgeScreenHandler.Outcome.FORGED, "De +0 a +1 no puede fallar");
        ctx.assertTrue(forge.onButtonClick(player, rarity) && CraftRarity.of(forge.target()) == CraftRarity.UNCOMMON
                && inv.count(ModItems.REFINING_CRYSTAL) == 1, "Nivel y rareza cuestan un cristal cada uno");
        forge.getSlot(1).setStack(new ItemStack(Gems.ITEMS.get(Gems.Type.SAPPHIRE)));
        ctx.assertTrue(!forge.onButtonClick(player, gem), "El zafiro es de armadura");
        forge.getSlot(1).setStack(new ItemStack(Gems.ITEMS.get(Gems.Type.RUBY), 2));
        ctx.assertTrue(forge.onButtonClick(player, gem) && !forge.onButtonClick(player, gem) && forge.gem().getCount() == 1
                && Gems.gems(forge.target()).equals(List.of(Gems.Type.RUBY)), "Un hueco, una gema");
        player.closeHandledScreen();
        ctx.assertTrue(WeaponUpgrade.level(inv.getStack(4)) == 1 && inv.count(Gems.ITEMS.get(Gems.Type.RUBY)) == 1, "Al cerrar todo vuelve a su sitio");
        inv.setStack(4, new ItemStack(Items.IRON_CHESTPLATE));
        forge = open.get();
        ctx.assertTrue(!forge.onButtonClick(player, level) && forge.onButtonClick(player, rarity) && worn(forge.target(), EntityAttributes.GENERIC_ARMOR) == 6,
                "La armadura sube de rareza, no de nivel, y conserva su protección");
        player.closeHandledScreen();
        inv.setStack(4, new ItemStack(Items.WATER_BUCKET));
        ctx.assertTrue(open.get().target().isEmpty() && inv.getStack(4).isOf(Items.WATER_BUCKET), "Un cubo no se forja");
        player.closeHandledScreen();
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void upgradesKeepTheArmorOfEachPiece(TestContext ctx) {
        var random = ctx.getWorld().getRandom();
        for (Item item : Registries.ITEM) {
            if (!(item instanceof ArmorItem) || !CraftRarity.canHave(new ItemStack(item))) continue;
            ItemStack piece = new ItemStack(item);
            double armor = worn(piece, EntityAttributes.GENERIC_ARMOR), tough = worn(piece, EntityAttributes.GENERIC_ARMOR_TOUGHNESS);
            CraftRarity.set(piece, CraftRarity.RARE, random);
            CraftRarity.upgrade(piece, random);
            Gems.socket(piece, Gems.Type.SAPPHIRE);
            ctx.assertTrue(armor > 0 && worn(piece, EntityAttributes.GENERIC_ARMOR) == armor && worn(piece, EntityAttributes.GENERIC_ARMOR_TOUGHNESS) == tough,
                    item + " perdió su armadura al mejorarla");
            ctx.assertTrue(CraftRarity.affixCount(piece) == 3, item + " perdió sus atributos extra");
        }
        ItemStack broken = new ItemStack(Items.IRON_CHESTPLATE);                       // como quedaban las de versiones anteriores
        broken.set(DataComponentTypes.ATTRIBUTE_MODIFIERS, AttributeModifiersComponent.DEFAULT.with(EntityAttributes.GENERIC_MAX_HEALTH,
                new EntityAttributeModifier(id("affix_0_chest"), 2.9, EntityAttributeModifier.Operation.ADD_VALUE), AttributeModifierSlot.CHEST));
        ctx.assertTrue(worn(broken, EntityAttributes.GENERIC_ARMOR) == 0, "El caso roto ya no se reproduce");
        Gear.repairAttributes(broken);
        ctx.assertTrue(worn(broken, EntityAttributes.GENERIC_ARMOR) == 6 && CraftRarity.affixCount(broken) == 1, "La pieza estropeada no se arregla");
        ItemStack diamond = new ItemStack(Items.DIAMOND_SWORD);
        CraftRarity.set(diamond, CraftRarity.EPIC, random);
        ItemStack netherite = diamond.copyComponentsToNewStack(Items.NETHERITE_SWORD, 1);
        Gear.repairAttributes(netherite);
        ctx.assertTrue(worn(netherite, EntityAttributes.GENERIC_ATTACK_DAMAGE) == worn(new ItemStack(Items.NETHERITE_SWORD), EntityAttributes.GENERIC_ATTACK_DAMAGE)
                && CraftRarity.affixCount(netherite) == 3, "La espada de netherita conserva el daño de la de diamante");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void rarityRollsAffixesLootAndColor(TestContext ctx) {
        var random = ctx.getWorld().getRandom();
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        CraftRarity.set(sword, CraftRarity.EPIC, random);
        ctx.assertTrue(CraftRarity.affixCount(sword) == 3, "La espada épica no tiene 3 atributos: " + CraftRarity.affixCount(sword));
        var mods = sword.get(DataComponentTypes.ATTRIBUTE_MODIFIERS);
        ctx.assertTrue(mods.modifiers().stream().anyMatch(e -> e.attribute().equals(EntityAttributes.GENERIC_ATTACK_DAMAGE)
                && !CraftRarity.isAffix(e.modifier())), "La espada perdió su daño base");
        CraftRarity.upgrade(sword, random);
        ctx.assertTrue(CraftRarity.affixCount(sword) == 4, "La espada mítica no tiene 4 atributos");
        ctx.assertTrue(sword.getName().getStyle().getColor() != null
                && sword.getName().getStyle().getColor().equals(TextColor.fromFormatting(Formatting.GOLD)), "El nombre no es dorado");
        ItemStack helmet = new ItemStack(Items.DIAMOND_HELMET);
        CraftRarity.set(helmet, CraftRarity.RARE, random);
        ctx.assertTrue(helmet.get(DataComponentTypes.ATTRIBUTE_MODIFIERS).modifiers().stream()
                .filter(e -> CraftRarity.isAffix(e.modifier())).allMatch(e -> e.slot() == AttributeModifierSlot.HEAD),
                "Los atributos del casco no van en la cabeza");
        ItemStack loot = new ItemStack(Items.IRON_CHESTPLATE);
        CraftRarity.rollLoot(loot, random);
        ctx.assertTrue(loot.contains(CraftRarity.COMPONENT), "El botín no recibió rareza");
        ItemStack bread = new ItemStack(Items.BREAD);
        CraftRarity.rollLoot(bread, random);
        ctx.assertFalse(bread.contains(CraftRarity.COMPONENT), "La comida no debería tener rareza");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void netherFarmAnimalsAttack(TestContext ctx) {
        var world = ctx.getWorld();
        Supplier<PigEntity> victim = () -> ctx.spawnEntity(EntityType.PIG, new BlockPos(2, 2, 3));
        var bull = ctx.spawnEntity(NetherBeasts.MAGMA_BULL, new BlockPos(2, 2, 2));
        var pig = victim.get();
        ctx.assertTrue(bull.tryAttack(pig) && pig.isOnFire(), "El toro de magma no quema");
        var sheep = ctx.spawnEntity(NetherBeasts.CRIMSON_SHEEP, new BlockPos(2, 2, 2));
        pig = victim.get();
        ctx.assertTrue(sheep.tryAttack(pig) && pig.hasStatusEffect(StatusEffects.WEAKNESS), "La oveja carmesí no debilita");
        var hare = ctx.spawnEntity(NetherBeasts.ASH_HARE, new BlockPos(2, 2, 2));
        pig = victim.get();
        ctx.assertTrue(hare.tryAttack(pig) && pig.hasStatusEffect(StatusEffects.WITHER), "El conejo de ceniza no marchita");
        var goat = ctx.spawnEntity(NetherBeasts.BASALT_GOAT, new BlockPos(2, 2, 2));
        pig = victim.get();
        ctx.assertTrue(goat.tryAttack(pig) && pig.hasStatusEffect(StatusEffects.SLOWNESS), "La cabra de basalto no ralentiza");
        var hen = ctx.spawnEntity(NetherBeasts.EMBER_HEN, new BlockPos(2, 2, 2));
        pig = victim.get();
        ctx.assertTrue(hen.spit(pig).getOwner() == hen, "La gallina de brasa no escupe fuego");
        for (var type : NetherBeasts.ALL)
            ctx.assertTrue(type.getSpawnGroup() == SpawnGroup.MONSTER && type.isFireImmune(), "No es un monstruo del Nether: " + type);
        world.getEntitiesByClass(Entity.class, new Box(ctx.getAbsolutePos(BlockPos.ORIGIN)).expand(12),
                e -> !(e instanceof PlayerEntity)).forEach(Entity::discard);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 60)
    public void newWoodTreesGrowAndStrip(TestContext ctx) {
        ctx.runAtTick(10, () -> {
        int i = 0;
        List<String> failed = new ArrayList<>();
        for (var wood : Woods.Wood.values()) {
            BlockPos pos = new BlockPos(8, 2, 8);
            ctx.assertTrue(ctx.getWorld().getRegistryManager().get(RegistryKeys.CONFIGURED_FEATURE).containsId(id(wood.id + "_tree")), "Falta el árbol " + wood.id);
            i++;
            for (BlockPos p : BlockPos.iterate(ctx.getAbsolutePos(pos).add(-6, 0, -6), ctx.getAbsolutePos(pos).add(6, 40, 6))) ctx.getWorld().setBlockState(p, Blocks.AIR.getDefaultState(), 2 | 16);
            for (BlockPos d : BlockPos.iterate(pos.add(-1, -1, -1), pos.add(2, -1, 2))) ctx.setBlockState(d, Blocks.DIRT);
            ctx.setBlockState(pos, wood.sapling);
            var sapling = (SaplingBlock) wood.sapling;
            for (int t = 0; t < 6 && ctx.getBlockState(pos).isOf(wood.sapling); t++)
                sapling.generate(ctx.getWorld(), ctx.getAbsolutePos(pos), ctx.getBlockState(pos), ctx.getWorld().getRandom());
            if (!ctx.getBlockState(pos).isOf(wood.log)) failed.add(wood.id + "=" + ctx.getBlockState(pos));
            ctx.assertTrue(wood.log.getDefaultState().isIn(BlockTags.LOGS) && wood.planks.getDefaultState().isIn(BlockTags.PLANKS),
                    "La madera de " + wood.id + " no tiene sus etiquetas");
        }
        ctx.assertTrue(failed.isEmpty(), "No crecieron: " + failed);
        ctx.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void bigChestsHoldMoreAndSort(TestContext ctx) {
        int[] sizes = {36, 45, 54, 72, 90};
        var blocks = List.of(BigChests.COPPER, BigChests.IRON, BigChests.GOLD,
                BigChests.DIAMOND, BigChests.NETHERITE);
        for (int i = 0; i < 5; i++) {
            BlockPos pos = new BlockPos(1 + 2 * i, 1, 1);
            ctx.setBlockState(pos, blocks.get(i));
            var chest = (BigChests.BigChestEntity) ctx.getBlockEntity(pos);
            ctx.assertTrue(chest.size() == sizes[i], "Tamaño equivocado: " + chest.size());
            chest.setStack(chest.size() - 1, new ItemStack(Items.DIAMOND, 3));
            InventorySort.sort(chest, 0, chest.size());
            ctx.assertTrue(chest.getStack(0).isOf(Items.DIAMOND), "No se ordenó el cofre");
        }
        BlockPos kit = new BlockPos(2, 1, 4);
        ctx.setBlockState(kit, Blocks.CHEST);
        ((ChestBlockEntity) ctx.getBlockEntity(kit)).setStack(5, new ItemStack(Items.EMERALD, 7));
        ctx.assertTrue(BigChests.COPPER_KIT.upgrade(ctx.getWorld(), ctx.getAbsolutePos(kit), null), "El kit de cobre no mejoró el cofre");
        ctx.assertTrue(ctx.getBlockState(kit).get(BigChests.WOOD) == BigChests.ChestWood.OAK, "El cofre no empezó de roble");
        ctx.assertTrue(BigChests.repaint(ctx.getWorld(), ctx.getAbsolutePos(kit), new ItemStack(Woods.Wood.REDWOOD.planks))
                && ctx.getBlockState(kit).get(BigChests.WOOD) == BigChests.ChestWood.REDWOOD, "No se pintó de secuoya");
        for (var k : List.of( BigChests.IRON_KIT, BigChests.GOLD_KIT,
                BigChests.DIAMOND_KIT, BigChests.NETHERITE_KIT))
            ctx.assertTrue(k.upgrade(ctx.getWorld(), ctx.getAbsolutePos(kit), null), "El kit no mejoró el cofre");
        ctx.assertTrue(ctx.getBlockState(kit).get(BigChests.WOOD) == BigChests.ChestWood.REDWOOD, "La mejora perdió la madera");
        ctx.assertTrue(ctx.getBlockState(kit).isOf(BigChests.NETHERITE)
                && ((BigChests.BigChestEntity) ctx.getBlockEntity(kit)).getStack(5).getCount() == 7, "Se perdió el contenido al mejorar");
        ctx.assertTrue(ctx.getWorld().getEntitiesByClass(ItemEntity.class, new Box(ctx.getAbsolutePos(kit)).expand(3), e -> true).isEmpty(),
                "La mejora soltó objetos");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void explorerCompassCyclesTargets(TestContext ctx) {
        var world = ctx.getWorld();
        ItemStack compass = new ItemStack(Dungeons.EXPLORER_COMPASS);
        var targets = Dungeons.ExplorerCompass.targets(world);
        ctx.assertTrue(!targets.isEmpty(), "No hay estructuras para esta dimensión");
        ctx.assertTrue(Dungeons.ExplorerCompass.cycle(world, compass).equals(targets.get(0)), "No pasó a la primera estructura");
        for (int i = 1; i < targets.size(); i++) Dungeons.ExplorerCompass.cycle(world, compass);
        ctx.assertTrue(Dungeons.ExplorerCompass.cycle(world, compass).isEmpty(), "No volvió a «cualquiera»");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 40)
    public void timberAndVeinMinerEnchantments(TestContext ctx) {
        var player = survivalPlayer(ctx, 1);
        var world = ctx.getWorld();
        var reg = world.getRegistryManager().get(RegistryKeys.ENCHANTMENT);
        ItemStack axe = new ItemStack(Items.IRON_AXE);
        axe.addEnchantment(reg.getEntry(Excavation.TIMBER).orElseThrow(), 1);
        player.setStackInHand(Hand.MAIN_HAND, axe);
        for (int y = 1; y <= 4; y++) ctx.setBlockState(new BlockPos(2, y, 2), Blocks.OAK_LOG);
        ctx.setBlockState(new BlockPos(2, 5, 2), Blocks.OAK_LEAVES);
        ctx.setBlockState(new BlockPos(2, 1, 2), Blocks.AIR);
        int logs = Excavation.onBreak(world, player, ctx.getAbsolutePos(new BlockPos(2, 1, 2)), Blocks.OAK_LOG.getDefaultState());
        ctx.assertTrue(logs == 3 && ctx.getBlockState(new BlockPos(2, 4, 2)).isAir(), "El Leñador no taló el árbol: " + logs);
        ItemStack pick = new ItemStack(Items.IRON_PICKAXE);
        pick.addEnchantment(reg.getEntry(Excavation.VEIN_MINER).orElseThrow(), 1);
        player.setStackInHand(Hand.MAIN_HAND, pick);
        for (int x = 5; x <= 7; x++) ctx.setBlockState(new BlockPos(x, 1, 5), Blocks.IRON_ORE);
        ctx.setBlockState(new BlockPos(5, 1, 5), Blocks.AIR);
        player.setSneaking(true);
        ctx.assertTrue(Excavation.onBreak(world, player, ctx.getAbsolutePos(new BlockPos(5, 1, 5)), Blocks.IRON_ORE.getDefaultState()) == 0,
                "Agachado no debería minar la veta");
        player.setSneaking(false);
        int ores = Excavation.onBreak(world, player, ctx.getAbsolutePos(new BlockPos(5, 1, 5)), Blocks.IRON_ORE.getDefaultState());
        ctx.assertTrue(ores == 2 && ctx.getBlockState(new BlockPos(7, 1, 5)).isAir(), "El Minero de vetas no sacó la veta: " + ores);
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void sleepingBagKeepsYourSpawnPoint(TestContext ctx) {
        var player = survivalPlayer(ctx, 1);
        BlockPos home = new BlockPos(100, 70, 100);
        player.setSpawnPoint(World.OVERWORLD, home, 0, false, false);
        boolean changed = SleepingBags.keepSpawn(player,
                () -> player.setSpawnPoint(World.OVERWORLD, new BlockPos(5, 70, 5), 0, false, false));
        ctx.assertTrue(changed && home.equals(player.getSpawnPointPosition()), "El saco cambió el punto de reaparición");
        BlockPos bag = new BlockPos(2, 1, 2);
        ctx.setBlockState(bag.down(), Blocks.STONE);
        ctx.setBlockState(bag, SleepingBags.SLEEPING_BAG.getDefaultState()
                .with(BedBlock.PART, BedPart.HEAD));
        ctx.assertTrue(ctx.getBlockState(bag).getBlock() instanceof BedBlock, "El saco no es una cama");
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void sortInventoryAndSitOnStairs(TestContext ctx) {
        var inv = new SimpleInventory(6);
        inv.setStack(0, new ItemStack(Items.STONE, 40));
        inv.setStack(2, new ItemStack(Items.APPLE, 3));
        inv.setStack(4, new ItemStack(Items.STONE, 40));
        InventorySort.sort(inv, 0, 6);
        ctx.assertTrue(inv.getStack(0).isOf(Items.APPLE) && inv.getStack(1).isOf(Items.STONE) && inv.getStack(1).getCount() == 64
                && inv.getStack(2).getCount() == 16 && inv.getStack(3).isEmpty(), "No ordenó: " + inv.getHeldStacks());
        ctx.assertTrue(InventorySort.seat(Blocks.OAK_STAIRS.getDefaultState())
                && InventorySort.seat(Blocks.STONE_SLAB.getDefaultState())
                && !InventorySort.seat(Blocks.STONE_SLAB.getDefaultState().with(Properties.SLAB_TYPE,
                SlabType.DOUBLE)) && !InventorySort.seat(Blocks.STONE.getDefaultState()), "Asientos mal");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void cuttingBoardAndCookingPotMakeStews(TestContext ctx) {
        var player = survivalPlayer(ctx, 1);
        player.getInventory().clear();
        ItemStack beef = new ItemStack(Items.BEEF, 2);
        ctx.assertTrue(Cooking.cut(ctx.getWorld(), ctx.getAbsolutePos(new BlockPos(0, 1, 0)), player, beef)
                && beef.getCount() == 1 && player.getInventory().count(Cooking.BEEF_PATTY) == 2, "La tabla no cortó");
        player.getInventory().clear();
        removePlayer(ctx, player);
        BlockPos fire = new BlockPos(2, 1, 2), potPos = new BlockPos(2, 2, 2);
        ctx.setBlockState(fire.down(), Blocks.STONE);
        ctx.setBlockState(potPos, Cooking.COOKING_POT);
        var pot = (Cooking.PotEntity) ctx.getBlockEntity(potPos);
        ctx.assertTrue(pot.add(Cooking.BEEF_PATTY) && pot.add(Items.POTATO) && pot.add(Items.CARROT) && !pot.add(Items.DIAMOND),
                "La olla no acepta ingredientes");
        ctx.assertTrue(pot.serve().isEmpty(), "Cocinó sin fuego");
        ctx.setBlockState(fire, Blocks.MAGMA_BLOCK);
        ctx.assertTrue(pot.serve().isOf(Cooking.BEEF_STEW) && pot.servings == 2 && pot.contents.isEmpty(), "No salió el estofado");
        pot.serve();
        pot.serve();
        ctx.assertTrue(pot.servings == 0 && pot.serve().isEmpty(), "Dio más de 3 raciones");
        ctx.assertTrue(Cooking.match(List.of(Items.EGG, Items.BREAD, Cooking.BACON)) == Cooking.BACON_AND_EGGS
                && Cooking.match(List.of(Items.EGG, Items.BREAD)) == null, "Las recetas no casan bien");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void bountyBoardAcceptsHuntsAndPaysDeliveries(TestContext ctx) {
        long day = Quests.day(ctx.getWorld());
        var bounties = Bounties.today(day);
        ctx.assertTrue(bounties.size() == 5 && bounties.equals(Bounties.today(day))
                && !bounties.equals(Bounties.today(day + 1)), "Las recompensas no cambian por día");
        var player = survivalPlayer(ctx, 1);
        var delivery = bounties.get(3);
        Item item = Registries.ITEM.get(delivery.target());
        player.getInventory().clear();
        player.getInventory().offerOrDrop(new ItemStack(item, delivery.count()));
        Bounties.use(player);
        ctx.assertTrue(player.getInventory().count(item) == 0 && player.getInventory().count(delivery.rewardStack().getItem()) >= delivery.rewardCount(),
                "La entrega no se cobró");
        ctx.assertTrue(Bounties.tracked(player).size() == Bounties.HUNTS + 1, "No aceptó las cacerías");
        ctx.assertTrue(!Bounties.deliver(player, delivery), "Se cobró dos veces");
        var contract = bounties.get(0);
        ctx.assertTrue(BossFragments.BOSSES.contains(contract.target().getPath()), "El primer encargo no es un jefe");
        player.getInventory().clear();
        QuestManager.advance(player, contract, 1);
        var fragment = BossFragments.FRAGMENTS.get(contract.target().getPath());
        int slot = player.getInventory().getSlotWithStack(new ItemStack(fragment));
        ctx.assertTrue(player.getInventory().count(fragment) == 1 && player.getUuid().equals(BossFragments.owner(
                player.getInventory().main.stream().filter(st -> st.isOf(fragment)).findFirst().orElse(ItemStack.EMPTY))),
                "El contrato no da el fragmento ligado al jugador");
        player.getInventory().clear();
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void villageGuardsDefendAndHateOutcasts(TestContext ctx) {
        var guard = VillageGuards.GUARD.create(ctx.getWorld());
        ctx.assertTrue(guard.getMainHandStack().isOf(Items.IRON_SWORD) && guard.getMaxHealth() == 30, "El guardia no va armado");
        guard.post(ctx.getAbsolutePos(new BlockPos(1, 1, 1)));
        var nbt = new NbtCompound();
        guard.writeCustomDataToNbt(nbt);
        ctx.assertTrue(nbt.contains("Post"), "El guardia no guarda su puesto");
        var player = survivalPlayer(ctx, 1);
        ctx.assertTrue(!VillageGuards.GuardEntity.hates(player), "Odia a un jugador normal");
        Reputation.add(player, -2000);
        ctx.assertTrue(VillageGuards.GuardEntity.hates(player), "No odia al jugador odiado");
        Reputation.add(player, 2000);
        removePlayer(ctx, player);
        guard.discard();
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void badReputationLetsYouDealWithBanditsWhoMayScamYou(TestContext ctx) {
        var player = survivalPlayer(ctx, 1);
        var bandit = OverworldMonsters.BANDIT.create(ctx.getWorld());
        bandit.refreshPositionAndAngles(ctx.getAbsolutePos(new BlockPos(2, 1, 2)), 0, 0);
        ctx.assertTrue(!BanditDeals.canDeal(player) && bandit.canTarget(player), "Con buena fama no debería poder tratar");
        Reputation.add(player, -500);
        ctx.assertTrue(BanditDeals.canDeal(player) && !bandit.canTarget(player), "Con mala fama el bandido sigue atacando");
        // reparto de la tirada: 40 justo, 20 nada, 20 peor, 15 tirar, 5 robar
        int[] counts = new int[5];
        for (int roll = 0; roll < 100; roll++) counts[BanditDeals.outcome(roll).ordinal()]++;
        ctx.assertTrue(Arrays.equals(counts, new int[]{40, 20, 20, 15, 5}), "Probabilidades mal: " + Arrays.toString(counts));
        var deal = BanditDeals.dealOf(bandit);
        var inv = player.getInventory();
        inv.clear();
        inv.setStack(5, new ItemStack(Items.BREAD, 3));
        BanditDeals.resolve(bandit, player, deal, BanditDeals.Outcome.FAIR);
        ctx.assertTrue(inv.count(deal.item()) == deal.count(), "El trato justo no dio el objeto");
        BanditDeals.resolve(bandit, player, deal, BanditDeals.Outcome.NOTHING);
        ctx.assertTrue(inv.count(deal.item()) == deal.count(), "La estafa dio algo");
        inv.clear();
        inv.setStack(5, new ItemStack(Items.BREAD, 3));
        BanditDeals.resolve(bandit, player, deal, BanditDeals.Outcome.STEAL);
        ctx.assertTrue(inv.count(Items.BREAD) == 0 && bandit.getOffHandStack().isOf(Items.BREAD), "No robó el pan");
        inv.setStack(6, new ItemStack(Items.APPLE, 2));
        BanditDeals.resolve(bandit, player, deal, BanditDeals.Outcome.DROP);
        ctx.assertTrue(inv.count(Items.APPLE) == 0, "No tiró la manzana");
        BanditDeals.resolve(bandit, player, deal, BanditDeals.Outcome.WORSE);
        ctx.assertTrue(inv.count(deal.item()) == 0 && !inv.isEmpty(), "No dio la basura");
        // con las esmeraldas en la mano se cierra el trato y se cobran
        inv.clear();
        player.setStackInHand(Hand.MAIN_HAND, new ItemStack(Items.EMERALD, 64));
        ctx.assertTrue(BanditDeals.interact(bandit, player, player.getMainHandStack())
                && player.getMainHandStack().getCount() == 64 - deal.price(), "No cobró el trato");
        Reputation.add(player, 500);
        inv.clear();
        removePlayer(ctx, player);
        bandit.discard();
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void sdfShapesMakeBouldersAndStalactites(TestContext ctx) {
        var shape = Shapes.sphere(0, 0, 0, 2).union(Shapes.sphere(5, 0, 0, 1));
        ctx.assertTrue(shape.distance(0, 0, 0) < 0 && shape.distance(5, 0, 0) < 0 && shape.distance(3, 0, 0) > 0, "La unión de esferas está mal");
        var cone = Shapes.cone(0, 10, 0, 2, -5);
        ctx.assertTrue(cone.distance(0, 9, 0) < 0 && cone.distance(1.9, 9.9, 0) < 0 && cone.distance(1.5, 6, 0) > 0, "El cono está mal");
        var world = ctx.getWorld();
        for (int x = 0; x < 9; x++) for (int z = 0; z < 9; z++) {
            ctx.setBlockState(new BlockPos(x, 0, z), Blocks.STONE);
            ctx.setBlockState(new BlockPos(x, 9, z), Blocks.DEEPSLATE);
        }
        int rock = Shapes.boulder(world, ctx.getAbsolutePos(new BlockPos(4, 1, 4)), world.getRandom());
        ctx.assertTrue(rock > 8 && world.getBlockState(ctx.getAbsolutePos(new BlockPos(4, 1, 4))).isOf(Blocks.STONE), "No salió la roca: " + rock);
        for (int x = 0; x < 9; x++) for (int z = 0; z < 9; z++) for (int y = 1; y < 9; y++) ctx.setBlockState(new BlockPos(x, y, z), Blocks.AIR);
        int spike = Shapes.stalactite(world, ctx.getAbsolutePos(new BlockPos(4, 4, 4)), world.getRandom());
        ctx.assertTrue(spike > 2 && world.getBlockState(ctx.getAbsolutePos(new BlockPos(4, 8, 4))).isOf(Blocks.DEEPSLATE), "No salió la estalactita: " + spike);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void ecologyCoconutsSyrupThinIceAndCrabs(TestContext ctx) {
        BlockPos leaves = new BlockPos(1, 3, 1), ice = new BlockPos(3, 1, 3), log = new BlockPos(5, 1, 1);
        ctx.setBlockState(leaves, Blocks.JUNGLE_LEAVES.getDefaultState().with(LeavesBlock.PERSISTENT, true));
        ctx.assertTrue(Ecology.COCONUT.getDefaultState().canPlaceAt(ctx.getWorld(), ctx.getAbsolutePos(leaves.down())), "El coco no cuelga de las hojas");
        ctx.assertTrue(!Ecology.COCONUT.getDefaultState().canPlaceAt(ctx.getWorld(), ctx.getAbsolutePos(new BlockPos(1, 1, 4))), "El coco flota");
        ctx.setBlockState(ice, Ecology.THIN_ICE);
        Ecology.ThinIceBlock.crack(ctx.getWorld(), ctx.getAbsolutePos(ice));
        ctx.expectBlock(Blocks.WATER, ice);
        ctx.setBlockState(log, Farming.MAPLE_LOG);
        var player = survivalPlayer(ctx, 2);
        boolean filled = false;
        for (int i = 0; i < 60 && !filled; i++) {
            ItemStack bottle = new ItemStack(Items.GLASS_BOTTLE);
            filled = Ecology.tap(ctx.getWorld(), ctx.getAbsolutePos(log), player, bottle);
        }
        ctx.assertTrue(filled && player.getInventory().count(Ecology.MAPLE_SYRUP) == 1, "El arce no dio jarabe");
        removePlayer(ctx, player);
        var registry = ctx.getWorld().getRegistryManager().get(RegistryKeys.PLACED_FEATURE);
        for (String f : List.of("palm_tree", "seashells", "thin_ice"))
            ctx.assertTrue(registry.containsId(id(f)), "Falta la generación " + f);
        ctx.assertTrue(Ecology.COCONUT_CRAB.create(ctx.getWorld()) != null, "Falta el cangrejo");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void netherFormationsAndBiomePalette(TestContext ctx) {
        var manager = ctx.getWorld().getStructureTemplateManager();
        for (String name : List.of("basalt_hut", "blackstone_ruin", "nether_camp", "wart_farm", "giant_ribcage", "quartz_spires", "anchor_altar", "lava_shrine"))
            ctx.assertTrue(manager.getTemplate(id(name)).isPresent(), "Falta la plantilla " + name);
        var stairs = Blocks.OAK_STAIRS.getDefaultState().with(Properties.HORIZONTAL_FACING, Direction.EAST);
        var swapped = BiomePalette.swapWood(stairs, "spruce");
        ctx.assertTrue(swapped.isOf(Blocks.SPRUCE_STAIRS) && swapped.get(Properties.HORIZONTAL_FACING) == Direction.EAST,
                "No cambió la madera conservando la forma");
        ctx.assertTrue(BiomePalette.swapWood(Blocks.STRIPPED_OAK_LOG.getDefaultState(), "dark_oak").isOf(Blocks.STRIPPED_DARK_OAK_LOG)
                && BiomePalette.swapWood(Blocks.STONE.getDefaultState(), "jungle").isOf(Blocks.STONE), "Madera mal");
        ctx.assertTrue(BiomePalette.biomeAt(ctx.getWorld(), ctx.getAbsolutePos(BlockPos.ORIGIN)) != null, "Sin bioma");
        BlockPos head = new BlockPos(10, 64, 10);
        var headState = Blocks.RED_BED.getDefaultState().with(Properties.HORIZONTAL_FACING, Direction.NORTH)
                .with(Properties.BED_PART, BedPart.HEAD);
        var footState = headState.with(Properties.BED_PART, BedPart.FOOT);
        ctx.assertTrue(BiomePalette.recolorBed(headState, head).getBlock()
                == BiomePalette.recolorBed(footState, head.offset(Direction.SOUTH)).getBlock(), "Las dos mitades de la cama no coinciden");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void trinketsGrantPowersAndMimicDropsThem(TestContext ctx) {
        var player = survivalPlayer(ctx, 1);
        var inv = Artifacts.inventory(player);
        ctx.assertTrue(Trinkets.ITEMS.size() == 27, "Faltan baratijas");
        Item gauntlet = Registries.ITEM.get(id("power_gauntlet"));
        Item monocle = Registries.ITEM.get(id("owl_monocle"));
        Item leech = Registries.ITEM.get(id("leech_ring"));
        double base = player.getAttributeValue(EntityAttributes.GENERIC_ATTACK_DAMAGE);
        inv.setStack(0, new ItemStack(gauntlet));
        inv.setStack(1, new ItemStack(leech));
        inv.setStack(4, new ItemStack(monocle));
        Trinkets.apply(player);
        ctx.assertTrue(player.getAttributeValue(EntityAttributes.GENERIC_ATTACK_DAMAGE) == base + 3, "El guantelete no da fuerza");
        ctx.assertTrue(player.hasStatusEffect(StatusEffects.NIGHT_VISION), "El monóculo no da visión nocturna");
        player.setHealth(10);
        var zombie = ctx.spawnEntity(EntityType.ZOMBIE, 2, 1, 2);
        Trinkets.onHit(player, zombie, 10);
        ctx.assertTrue(player.getHealth() == 12, "La sanguijuela no cura: " + player.getHealth());
        inv.setStack(0, ItemStack.EMPTY);
        Trinkets.apply(player);
        ctx.assertTrue(player.getAttributeValue(EntityAttributes.GENERIC_ATTACK_DAMAGE) == base, "No se quitó la fuerza");
        inv.clear();
        removePlayer(ctx, player);
        var table = ctx.getWorld().getServer().getReloadableRegistries().getLootTable(RegistryKey.of(
                RegistryKeys.LOOT_TABLE, id("entities/mimic")));
        ctx.assertTrue(table != LootTable.EMPTY, "El mímico no tiene botín");
        var mimic = Mimic.MIMIC.create(ctx.getWorld());
        ctx.assertTrue(mimic != null && mimic.disguised(), "El mímico no está disfrazado");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void serverOptionsAreClampedAndChangeTheGame(TestContext ctx) {
        var stacks = ServerConfig.Option.DRAWER_STACKS;
        BlockPos pos = new BlockPos(1, 1, 1);
        ctx.setBlockState(pos, Drawers.DRAWER);
        var drawer = (Drawers.DrawerEntity) ctx.getBlockEntity(pos);
        int before = drawer.capacity();
        ServerConfig.set(ctx.getWorld().getServer(), stacks, 64);
        int doubled = drawer.capacity();
        ServerConfig.set(ctx.getWorld().getServer(), stacks, 100000);
        int clamped = ServerConfig.get(stacks);
        ServerConfig.set(ctx.getWorld().getServer(), stacks, stacks.def);
        ctx.assertTrue(doubled == before * 2 && clamped == stacks.max, "La opción de cajones no cambia la capacidad o no se acota");
        ctx.assertTrue(ServerConfig.Option.GOBLINS.toggle() && ServerConfig.Option.GOBLINS.next(1) == 0
                && stacks.next(stacks.max) == stacks.min, "Los botones no dan la vuelta");
        var copy = ServerConfig.values();
        ServerConfig.apply(copy);
        ctx.assertTrue(ServerConfig.values().equals(copy) && copy.size() == ServerConfig.Option.values().length,
                "La sincronización pierde valores");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void explorifyStyleStructuresAndGuidepost(TestContext ctx) {
        var manager = ctx.getWorld().getStructureTemplateManager();
        for (String name : List.of("inn", "campsite", "farmstead", "watchtower", "mausoleum", "supply_cache", "guidepost", "badlands_pyramid", "end_shipwreck")) {
            ctx.assertTrue(manager.getTemplate(id(name)).isPresent(), "Falta la plantilla " + name);
            ctx.assertTrue(ctx.getWorld().getRegistryManager().get(RegistryKeys.STRUCTURE).containsId(id(name)),
                    "Falta la estructura " + name);
        }
        BlockPos o = BlockPos.ORIGIN;
        ctx.assertTrue(Guideposts.direction(o, new BlockPos(0, 0, -50)).equals("north")
                && Guideposts.direction(o, new BlockPos(50, 0, 0)).equals("east")
                && Guideposts.direction(o, new BlockPos(-40, 0, 40)).equals("southwest"), "El poste señala mal");
        BlockPos post = new BlockPos(1, 1, 1);
        ctx.setBlockState(post, Guideposts.GUIDEPOST);
        ctx.assertTrue(Guideposts.describe(ctx.getWorld(), ctx.getAbsolutePos(post)) != null, "El poste no dice nada");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void goblinTradersSellRareGoodsAndLeave(TestContext ctx) {
        var world = ctx.getWorld();
        for (int x = 0; x < 17; x++) for (int z = 0; z < 17; z++) ctx.setBlockState(new BlockPos(x, 0, z), Blocks.STONE);
        var goblin = Goblins.GOBLIN_TRADER.create(world);
        var nether = Goblins.NETHER_GOBLIN_TRADER.create(world);
        ctx.assertTrue(goblin.getOffers().size() >= 5 && goblin.getDespawnDelay() == Goblins.STAY, "El goblin no tiene ofertas o no se va");
        ctx.assertTrue(goblin.getOffers().stream().anyMatch(o -> o.getOriginalFirstBuyItem().isOf(Items.EMERALD)), "El goblin no cobra en esmeraldas");
        ctx.assertTrue(nether.getOffers().stream().anyMatch(o -> o.getOriginalFirstBuyItem().isOf(Items.GOLD_INGOT))
                && nether.isFireImmune(), "El goblin del Nether no cobra en oro");
        BlockPos spot = Goblins.spot(world, ctx.getAbsolutePos(new BlockPos(8, 1, 8)), world.getRandom());
        ctx.assertTrue(spot != null && world.getBlockState(spot.down()).isOf(Blocks.STONE), "No encontró sitio para el goblin");
        ctx.assertTrue(Goblins.kindFor(world, ctx.getAbsolutePos(new BlockPos(2, 1, 2))) != Goblins.NETHER_GOBLIN_TRADER,
                "En el mundo normal salió el del Nether");
        goblin.discard();
        nether.discard();
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void drawersCompactUpgradeAndWorkWithTheNetwork(TestContext ctx) {
        BlockPos terminal = new BlockPos(0, 1, 0), drawerPos = new BlockPos(1, 1, 0), chestPos = new BlockPos(2, 1, 0), ctrlPos = new BlockPos(1, 1, 1);
        ctx.setBlockState(terminal, Storage.TERMINAL);
        ctx.setBlockState(drawerPos, Drawers.DRAWER);
        ctx.setBlockState(chestPos, Blocks.CHEST);
        ctx.setBlockState(ctrlPos, Drawers.CONTROLLER);
        var drawer = (Drawers.DrawerEntity) ctx.getBlockEntity(drawerPos);
        var cobble = Items.COBBLESTONE;
        ctx.assertTrue(drawer.insert(new ItemStack(cobble, 100)).isEmpty() && drawer.count == 100, "El cajón no guardó 100");
        ctx.assertTrue(drawer.insert(new ItemStack(Items.DIRT, 5)).getCount() == 5, "Aceptó otro tipo");
        var world = ctx.getWorld();
        var network = StorageNetwork.scan(world, ctx.getAbsolutePos(terminal));
        ctx.assertTrue(network.containers() == 2 && network.contents().getFirst().count() == 100, "La red no ve el cajón");
        ctx.assertTrue(network.insert(new ItemStack(cobble, 10)).isEmpty() && drawer.count == 110
                && ((Inventory) ctx.getBlockEntity(chestPos)).isEmpty(), "La red no llenó primero el cajón");
        ctx.assertTrue(network.extract(new ItemStack(cobble), 64).getCount() == 64 && drawer.count == 46, "La red no sacó del cajón");
        // controlador: una tolva (o la mano) mete en los cajones de la red
        var ctrl = (Drawers.ControllerEntity) ctx.getBlockEntity(ctrlPos);
        ctx.assertTrue(ctrl.canInsert(0, new ItemStack(cobble), Direction.UP), "El controlador no acepta");
        ctrl.setStack(0, new ItemStack(cobble, 4));
        ctx.assertTrue(drawer.count == 50, "El controlador no metió en el cajón: " + drawer.count);
        // ranuras para tolvas: la última mete, las de nivel sacan
        ctx.assertTrue(drawer.canInsert(3, new ItemStack(cobble), Direction.UP) && !drawer.canInsert(0, new ItemStack(cobble), Direction.UP)
                && drawer.removeStack(0, 1).getCount() == 1 && drawer.count == 49, "Ranuras de tolva mal");
        // mejoras: capacidad y vacío
        int cap = drawer.capacity();
        ctx.assertTrue(drawer.addUpgrade(Drawers.Upgrade.CAPACITY_1) && drawer.capacity() == cap * 2, "La mejora de capacidad no duplica");
        drawer.addUpgrade(Drawers.Upgrade.VOID);
        ctx.assertTrue(drawer.insert(new ItemStack(cobble, 64)).isEmpty(), "El vacío no se tragó lo que sobra");
        // llaves: bloquear conserva el tipo vacío; personal
        var player = survivalPlayer(ctx, 3);
        drawer.toggle(Drawers.Key.LOCK, player);
        drawer.take(0, 100000);
        while (drawer.count > 0) drawer.take(0, 64);
        ctx.assertTrue(!drawer.empty() && drawer.locked, "La llave no conservó el tipo");
        drawer.toggle(Drawers.Key.PERSONAL, player);
        ctx.assertTrue(drawer.owner != null && drawer.mayUse(player), "La llave personal no es del jugador");
        removePlayer(ctx, player);
        // compactador de 3 niveles: bloque ↔ lingote ↔ pepita
        BlockPos compPos = new BlockPos(4, 1, 4);
        ctx.setBlockState(compPos, Drawers.COMPACTING_3);
        var comp = (Drawers.DrawerEntity) ctx.getBlockEntity(compPos);
        comp.insert(new ItemStack(Items.IRON_INGOT, 2));
        ctx.assertTrue(comp.tiers.size() == 3 && comp.tiers.get(0).item().isOf(Items.IRON_BLOCK)
                && comp.tiers.get(2).item().isOf(Items.IRON_NUGGET) && comp.count == 18, "Cadena mal: " + comp.tiers + " " + comp.count);
        ctx.assertTrue(comp.take(2, 5).getCount() == 5 && comp.available(1) == 1 && comp.count == 13, "No partió el lingote en pepitas");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void storageTerminalSeesAndMovesItemsInConnectedContainers(TestContext ctx) {
        BlockPos terminal = new BlockPos(0, 1, 0), chest = new BlockPos(1, 1, 0), barrel = new BlockPos(2, 1, 0);
        ctx.setBlockState(terminal, Storage.TERMINAL);
        ctx.setBlockState(chest, Blocks.CHEST);
        ctx.setBlockState(barrel, Blocks.BARREL);
        ctx.setBlockState(new BlockPos(0, 1, 2), Blocks.CHEST); // no toca a nadie: no cuenta
        ((Inventory) ctx.getBlockEntity(chest)).setStack(0, new ItemStack(Items.COBBLESTONE, 40));
        ((Inventory) ctx.getBlockEntity(barrel)).setStack(3, new ItemStack(Items.COBBLESTONE, 30));
        ((Inventory) ctx.getBlockEntity(new BlockPos(0, 1, 2))).setStack(0, new ItemStack(Items.DIAMOND, 9));
        var network = StorageNetwork.scan(ctx.getWorld(), ctx.getAbsolutePos(terminal));
        ctx.assertTrue(network.containers() == 2, "La red tiene " + network.containers() + " contenedores");
        var contents = network.contents();
        ctx.assertTrue(contents.size() == 1 && contents.getFirst().count() == 70, "Debía ver 70 de roca");
        ItemStack taken = network.extract(new ItemStack(Items.COBBLESTONE), 64);
        ctx.assertTrue(taken.getCount() == 64 && network.contents().getFirst().count() == 6, "No sacó un stack");
        ctx.assertTrue(network.insert(new ItemStack(Items.TORCH, 10)).isEmpty(), "No guardó las antorchas");

        // Mando inalámbrico: enlazar y abrir desde lejos.
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        ItemStack remote = new ItemStack(Storage.WIRELESS_TERMINAL);
        remote.set(Storage.LINKED_TERMINAL, GlobalPos.create(ctx.getWorld().getRegistryKey(), ctx.getAbsolutePos(terminal)));
        player.setStackInHand(Hand.MAIN_HAND, remote);
        player.teleport(ctx.getWorld(), player.getX() + 200, player.getY(), player.getZ(), 0, 0);
        remote.use(ctx.getWorld(), player, Hand.MAIN_HAND);
        ctx.assertTrue(player.currentScreenHandler instanceof StorageScreenHandler handler && handler.canUse(player),
                "El mando no abrió el terminal a 200 bloques");
        var handler = (StorageScreenHandler) player.currentScreenHandler;
        handler.clickGrid(player, new ItemStack(Items.TORCH), 0, true);
        ctx.assertTrue(player.getInventory().count(Items.TORCH) == 10, "Mayúsculas+clic debía dar las antorchas");
        player.closeHandledScreen();
        removePlayer(ctx, player);
        ctx.complete();
    }

    // ------------------------------------------------------------------ mochilas

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void backpacksHoldItemsAndExcellentOnePicksUp(TestContext ctx) {
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        var inv = player.getInventory();
        ItemStack basic = new ItemStack(Backpacks.BACKPACK);
        inv.setStack(0, basic);
        var handler = new BackpackScreenHandler(1, inv, 3, 0, basic);
        ctx.assertTrue(!handler.slots.get(0).canInsert(new ItemStack(Backpacks.BACKPACK)), "Mochila dentro de mochila");
        handler.slots.get(5).setStack(new ItemStack(Items.APPLE, 12));
        ctx.assertTrue(basic.get(DataComponentTypes.CONTAINER).iterateNonEmpty().iterator().next().getCount() == 12, "La mochila no guardó las manzanas");
        int lockedSlot = 27 + 27; // hotbar 0 dentro del menú: 27 ranuras de mochila + 27 del inventario
        handler.onSlotClick(lockedSlot, 0, SlotActionType.PICKUP, player);
        ctx.assertTrue(handler.getCursorStack().isEmpty() && inv.getStack(0) == basic, "Se pudo coger la mochila abierta");

        ItemStack excellent = new ItemStack(Backpacks.EXCELLENT_BACKPACK);
        inv.setStack(1, excellent);
        for (int i = 2; i < 36; i++) inv.setStack(i, new ItemStack(Items.STONE, 64));
        ItemStack diamonds = new ItemStack(Items.DIAMOND, 5);
        ctx.assertTrue(inv.insertStack(diamonds) && diamonds.isEmpty(), "Con el inventario lleno los diamantes debían ir a la mochila excelente");
        ctx.assertTrue(excellent.get(DataComponentTypes.CONTAINER).iterateNonEmpty().iterator().next().isOf(Items.DIAMOND),
                "La mochila excelente no tiene los diamantes");
        ctx.assertTrue(ctx.getWorld().getRecipeManager().get(id("excellent_backpack")).isPresent(), "Falta la mejora");
        removePlayer(ctx, player);
        ctx.complete();
    }

    // ------------------------------------------------------------------ illagers y monstruos que se hacen fuertes

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void illagersDropNoLoot(TestContext ctx) {
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        for (EntityType<? extends MobEntity> type : List.<EntityType<? extends MobEntity>>of(EntityType.EVOKER, EntityType.VINDICATOR, EntityType.PILLAGER, EntityType.WITCH)) {
            var mob = ctx.spawnMob(type, new BlockPos(1, 2, 1));
            mob.equipStack(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            mob.damage(ctx.getWorld().getDamageSources().playerAttack(player), 1000);
        }
        removePlayer(ctx, player);
        ctx.runAtTick(3, () -> {
            ctx.assertTrue(ctx.getWorld().getEntitiesByClass(ItemEntity.class, new Box(ctx.getAbsolutePos(BlockPos.ORIGIN)).expand(8),
                    e -> true).isEmpty(), "Los illagers no deben soltar botín");
            ctx.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void monstersGetTougherAsDaysPass(TestContext ctx) {
        ctx.assertTrue(MobProgression.tierForDay(0) == 0 && MobProgression.tierForDay(5) == 1 && MobProgression.tierForDay(100) == 5, "Niveles por día");
        boolean strongArmor = false;
        for (int i = 0; i < 20; i++) {
            ZombieEntity zombie = EntityType.ZOMBIE.create(ctx.getWorld());
            zombie.refreshPositionAndAngles(ctx.getAbsolutePos(new BlockPos(1, 2, 1)), 0, 0);
            for (EquipmentSlot slot : EquipmentSlot.values()) zombie.equipStack(slot, ItemStack.EMPTY);
            MobProgression.apply(zombie, 5, ctx.getWorld());
            int level = MobProgression.level(zombie);
            ctx.assertTrue(level >= 15 && level <= 19, "Etapa 5 = nivel 15..19, tiene " + level);
            ctx.assertTrue(Math.abs(zombie.getMaxHealth() - 20F * (1 + MobProgression.HEALTH_PER_LEVEL * (level - 1))) < 0.01F, "Vida según el nivel: " + zombie.getMaxHealth());
            var chest = zombie.getEquippedStack(EquipmentSlot.CHEST);
            strongArmor |= chest.isOf(Items.DIAMOND_CHESTPLATE) || chest.isOf(Items.NETHERITE_CHESTPLATE);
        }
        ctx.assertTrue(strongArmor, "En el nivel 5 algún zombi debía llevar pechera de diamante o netherita");
        CreeperEntity creeper = EntityType.CREEPER.create(ctx.getWorld());
        MobProgression.apply(creeper, 0, ctx.getWorld());
        int lv = MobProgression.level(creeper);
        ctx.assertTrue(lv >= 1 && lv <= 4 && creeper.getEquippedStack(EquipmentSlot.HEAD).isEmpty(), "Al principio nivel 1..4 y sin armadura: " + lv);
        ctx.assertTrue(MobProgression.minLevel(1) == 3 && MobProgression.maxLevel(1) == 7 && MobProgression.maxLevel(0) == 4, "Rangos 1..4 y 3..7");
        var rnd = Random.create(3);
        for (int i = 0; i < 50; i++) {
            int r = MobProgression.rollLevel(1, rnd);
            ctx.assertTrue(r >= 3 && r <= 7, "Etapa 1 fuera de rango: " + r);
        }
        MobProgression.setLevel(creeper, 1);
        ctx.assertTrue(MobProgression.level(creeper) == 1 && creeper.getMaxHealth() == 20.0F, "Nivel 1 = vida normal");
        ctx.assertTrue(HealthBars.level(creeper, 0) == 1, "La barra muestra el nivel");
        // efectos al azar: ~5 % cada uno; luna de sangre ~15 % y nivel al máximo
        int normal = 0, blood = 0;
        for (int i = 0; i < 200; i++) {
            CreeperEntity a = EntityType.CREEPER.create(ctx.getWorld());
            MobProgression.apply(a, 1, ctx.getWorld(), false);
            normal += a.getStatusEffects().size();
            CreeperEntity b = EntityType.CREEPER.create(ctx.getWorld());
            MobProgression.apply(b, 1, ctx.getWorld(), true);
            blood += b.getStatusEffects().size();
            ctx.assertTrue(MobProgression.level(b) == MobProgression.maxLevel(1), "En luna de sangre el nivel es el máximo");
        }
        // esperado: 200 × 6 × 5 % = 60 y 200 × 6 × 15 % = 180
        ctx.assertTrue(normal > 25 && normal < 100 && blood > 130 && blood < 240, "Efectos normal=" + normal + " sangre=" + blood);
        ctx.complete();
    }

    // ------------------------------------------------------------------ mini monstruos y cíclope

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void miniMobsAreHalfSizeAndFaster(TestContext ctx) {
        for (var type : ModEntities.MINI_MOBS) {
            var mini = ctx.spawnMob(type, new BlockPos(1, 2, 1));
            ctx.assertTrue(mini.getScale() == 0.5F, Registries.ENTITY_TYPE.getId(type) + " no está a media escala");
            ctx.assertTrue(mini.getHeight() < type.getHeight() * 0.6F, Registries.ENTITY_TYPE.getId(type) + " no es más pequeño");
            ctx.assertTrue(ctx.getWorld().getServer().getReloadableRegistries().getLootTable(type.getLootTableId()) != LootTable.EMPTY,
                    "Falta el botín de " + Registries.ENTITY_TYPE.getId(type));
            mini.discard();
        }
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void cyclopsStompsAndLooksLikeItsDimension(TestContext ctx) {
        var cyclops = ModEntities.CYCLOPS.spawn(ctx.getWorld(), ctx.getAbsolutePos(new BlockPos(1, 2, 1)), SpawnReason.NATURAL);
        ctx.assertTrue(cyclops != null && cyclops.getVariant() == DimensionVariant.OVERWORLD, "Variante del cíclope");
        ctx.assertTrue(cyclops.texture().getPath().equals("textures/entity/cyclops.png"), "Textura " + cyclops.texture());
        cyclops.setAiDisabled(true);
        PigEntity pig = ctx.spawnMob(EntityType.PIG, new BlockPos(3, 2, 1));
        cyclops.stomp();
        ctx.assertTrue(pig.getHealth() < pig.getMaxHealth() && pig.getVelocity().y > 0.3, "El pisotón no dañó ni lanzó al cerdo");
        ctx.assertTrue(ctx.getWorld().getServer().getReloadableRegistries().getLootTable(ModEntities.CYCLOPS.getLootTableId()) != LootTable.EMPTY,
                "Falta el botín del cíclope");
        ctx.complete();
    }

    // ------------------------------------------------------------------ tótems

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 200)
    public void modTotemsSaveFromDeathAndPassiveOnesGiveEffects(TestContext ctx) {
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        ZombieEntity zombie = ctx.spawnMob(EntityType.ZOMBIE, new BlockPos(3, 2, 1));
        zombie.setAiDisabled(true);
        // Al entrar, el jugador es invulnerable 3 s.
        ctx.runAtTick(70, () -> {
            player.setStackInHand(Hand.MAIN_HAND, new ItemStack(Totems.FLAME));
            player.damage(ctx.getWorld().getDamageSources().generic(), 1000); // en pacífico el daño de criaturas es 0
            ctx.assertTrue(player.isAlive() && player.getMainHandStack().isEmpty(), "El tótem de llamas debía salvarte y gastarse");
            ctx.assertTrue(player.hasStatusEffect(StatusEffects.FIRE_RESISTANCE) && zombie.isOnFire(), "Efecto de llamas");

            player.setHealth(player.getMaxHealth());
            player.timeUntilRegen = 0; // sin la inmunidad de medio segundo tras el golpe anterior
            player.setStackInHand(Hand.OFF_HAND, new ItemStack(Totems.VOID));
            player.damage(ctx.getWorld().getDamageSources().outOfWorld(), 1000);
            ctx.assertTrue(player.isAlive() && player.getOffHandStack().isEmpty(), "El tótem del vacío debía salvar del vacío");

            player.getInventory().setStack(20, new ItemStack(Totems.NIGHT));
            Totems.applyPassive(player);
            ctx.assertTrue(player.hasStatusEffect(StatusEffects.NIGHT_VISION), "El tótem nocturno no da visión nocturna");
            removePlayer(ctx, player);
            ctx.complete();
        });
    }

    // ------------------------------------------------------------------ piedras de viaje

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void waystonesAreDiscoveredAndTravelCostsLevels(TestContext ctx) {
        BlockPos stone = new BlockPos(1, 1, 1);
        ctx.setBlockState(stone, Waystones.WAYSTONE);
        BlockPos abs = ctx.getAbsolutePos(stone);
        var global = GlobalPos.create(ctx.getWorld().getRegistryKey(), abs);
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        Waystones.discover(player, ctx.getWorld(), abs);
        ctx.assertTrue(Waystones.known(player).stream().anyMatch(e -> e.pos().equals(global) && !e.name().isEmpty()), "La piedra no quedó descubierta");
        player.teleport(ctx.getWorld(), player.getX() + 100, player.getY(), player.getZ(), 0, 0);
        ctx.assertTrue(!Waystones.travel(player, global), "Sin niveles no se puede viajar");
        player.setExperienceLevel(5);
        ctx.assertTrue(Waystones.travel(player, global), "No viajó");
        ctx.assertTrue(player.getBlockPos().isWithinDistance(abs, 2) && player.experienceLevel == 5 - Waystones.COST_SAME_DIMENSION,
                "Debía llegar a la piedra y gastar " + Waystones.COST_SAME_DIMENSION + " nivel");
        ctx.setBlockState(stone, Blocks.AIR);
        ctx.assertTrue(Waystones.known(player).isEmpty(), "Al romper la piedra debía desaparecer de la lista");
        removePlayer(ctx, player);
        ctx.complete();
    }

    // ------------------------------------------------------------------ misiones de exploración

    // ------------------------------------------------------------------ cielo, enanos, tesoros, deseos, cristal y Nether

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void skyPortalLightsWithQuartzAndTheSkyRealmExists(TestContext ctx) {
        BlockPos bottom = buildFrame(ctx, Blocks.QUARTZ_BLOCK);
        ignite(ctx, ModPortals.SKY_REALM, bottom, true);
        assertInteriorIs(ctx, ModBlocks.SKY_PORTAL);
        ctx.assertTrue(ctx.getWorld().getServer().getWorld(DragonRealmMod.SKY_REALM) != null, "No existe la dimensión del cielo");
        ctx.assertTrue(Adventures.CLOUD.getDefaultState().isSolidBlock(ctx.getWorld(), BlockPos.ORIGIN), "La nube no es sólida");
        ctx.assertTrue(Adventures.GLOW_CRYSTAL.getDefaultState().getLuminance() >= 10, "El cristal no da luz");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void skyRealmHasThreeBiomes(TestContext ctx) {
        var sky = ctx.getWorld().getServer().getWorld(DragonRealmMod.SKY_REALM);
        var biomes = sky.getChunkManager().getChunkGenerator().getBiomeSource().getBiomes();
        for (String id : List.of("sky_islands", "sky_gardens", "frost_spires")) {
            ctx.assertTrue(biomes.stream().anyMatch(b -> b.matchesId(id(id))), "Falta el bioma del cielo " + id);
        }
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void netherMobsApplyTheirEffects(TestContext ctx) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) ctx.setBlockState(new BlockPos(x, 1, z), Blocks.STONE);
        for (var type : List.of(NetherMobs.MAGMA_HOUND, NetherMobs.SOUL_WISP, NetherMobs.CRIMSON_SPIDER)) {
            var mob = ctx.spawnMob(type, new BlockPos(1, 2, 1));
            mob.setAiDisabled(true);
            PigEntity pig = ctx.spawnMob(EntityType.PIG, new BlockPos(2, 2, 1));
            mob.tryAttack(pig);
            boolean ok = type == NetherMobs.MAGMA_HOUND ? pig.isOnFire()
                    : type == NetherMobs.SOUL_WISP ? pig.hasStatusEffect(StatusEffects.WITHER) : pig.hasStatusEffect(StatusEffects.POISON);
            ctx.assertTrue(ok, "El golpe de " + type.getUntranslatedName() + " no aplicó su efecto");
            mob.discard();
            pig.discard();
        }
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 100)
    public void piglinKingCallsBrutesAndThrowsFireballs(TestContext ctx) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) ctx.setBlockState(new BlockPos(x, 1, z), Blocks.STONE);
        var king = ctx.spawnMob(NetherMobs.PIGLIN_KING, new BlockPos(2, 2, 2));
        PigEntity pig = ctx.spawnMob(EntityType.PIG, new BlockPos(2, 2, 4));
        pig.setAiDisabled(true);
        ctx.assertTrue(king.fireballs(ctx.getWorld(), pig) == 3, "No lanzó 3 bolas de fuego");
        ctx.assertTrue(ctx.getWorld().getEntitiesByType(EntityType.SMALL_FIREBALL, king.getBoundingBox().expand(4), e -> true).size() == 3,
                "No aparecieron las bolas de fuego");
        king.setHealth(king.getMaxHealth() / 3);
        ctx.runAtEveryTick(() -> {
            var brutes = ctx.getWorld().getEntitiesByType(EntityType.PIGLIN_BRUTE, king.getBoundingBox().expand(8), e -> true);
            if (brutes.size() >= 2 && king.hasStatusEffect(StatusEffects.STRENGTH)) {
                brutes.forEach(Entity::discard);
                ctx.getWorld().getEntitiesByType(EntityType.SMALL_FIREBALL, king.getBoundingBox().expand(16), e -> true).forEach(Entity::discard);
                ctx.complete();
            }
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void crystalGolemShatterHurtsNearby(TestContext ctx) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) ctx.setBlockState(new BlockPos(x, 1, z), Blocks.STONE);
        var golem = ctx.spawnMob(AdventureMobs.CRYSTAL_GOLEM, new BlockPos(1, 2, 1));
        golem.setAiDisabled(true);
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        player.setPosition(ctx.getAbsolute(new Vec3d(4, 2, 4)));
        ctx.assertTrue(golem.shatter(ctx.getWorld()) == 1, "El estallido no alcanzó al jugador");
        // (el servidor de pruebas está en pacífico: el daño de monstruos a jugadores es 0, así que se mira la Lentitud)
        ctx.assertTrue(player.hasStatusEffect(StatusEffects.SLOWNESS), "El estallido de cristal no ralentizó al jugador");
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void dwarfSmithUpgradesWithOres(TestContext ctx) {
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        var dwarf = ctx.spawnMob(AdventureMobs.DWARF_SMITH, new BlockPos(1, 2, 1));
        dwarf.setAiDisabled(true);
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        player.getInventory().insertStack(new ItemStack(Items.IRON_INGOT, 8));
        ctx.assertTrue(dwarf.smith(player, sword, 0F) == WeaponUpgrade.Result.SUCCESS && WeaponUpgrade.level(sword) == 1,
                "El enano no mejoró la espada");
        ctx.assertTrue(player.getInventory().count(Items.IRON_INGOT) == 0, "No cobró los 8 lingotes de hierro");
        ctx.assertTrue(dwarf.smith(player, sword, 0F) == WeaponUpgrade.Result.NO_CRYSTALS, "Mejoró sin pagar");
        WeaponUpgrade.setLevel(sword, 5);
        player.getInventory().insertStack(new ItemStack(Items.GOLD_INGOT, 6));
        ctx.assertTrue(dwarf.smith(player, sword, 0.999F) == WeaponUpgrade.Result.FAIL && WeaponUpgrade.level(sword) == 5
                && player.getInventory().count(Items.GOLD_INGOT) == 0, "Con el enano el arma no debe bajar de nivel (y cobra oro)");
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void wishingWellGrantsEveryKindOfWish(TestContext ctx) {
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        var seen = EnumSet.noneOf(Adventures.Wish.class);
        var random = Random.create(42);
        for (int i = 0; i < 200; i++) seen.add(Adventures.wish(player, random));
        ctx.assertTrue(seen.size() == 4, "Faltan resultados del pozo: " + seen);
        ctx.assertTrue(!player.getStatusEffects().isEmpty(), "El pozo no dio ningún efecto");
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 200)
    public void treasureMapBuriesAChestWithLootOfItsDimension(TestContext ctx) {
        // el mundo de pruebas es plano y vacío: se prueba en el Nether (cuevas con techo)
        ServerWorld nether = ctx.getWorld().getServer().getWorld(World.NETHER);
        BlockPos origin = new BlockPos(2000, 64, 2000);
        var pos = Adventures.bury(nether, origin, Random.create(7));
        ctx.assertTrue(pos.isPresent(), "No se enterró el cofre");
        BlockPos chest = pos.get();
        ctx.assertTrue(nether.getBlockEntity(chest) instanceof ChestBlockEntity box
                && box.getLootTable() != null && box.getLootTable().getValue().getPath().equals("chests/treasure_nether"), "El cofre no tiene el botín del Nether");
        double distance = Math.sqrt(chest.getSquaredDistance(origin.getX(), chest.getY(), origin.getZ()));
        ctx.assertTrue(distance >= 110 && distance <= 310, "Cofre a " + distance + " bloques");
        nether.setBlockState(chest, Blocks.AIR.getDefaultState());
        ctx.assertTrue(Adventures.treasureLoot(World.OVERWORLD).getValue().getPath().equals("chests/treasure_overworld"),
                "Botín del mundo normal");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 400)
    public void throneAndHeartSummonTheirBosses(TestContext ctx) {
        BlockPos throne = new BlockPos(1, 1, 1), heart = new BlockPos(3, 1, 3);
        ctx.setBlockState(throne, Dungeons.PIGLIN_THRONE);
        ctx.setBlockState(heart, Dungeons.CRYSTAL_HEART);
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        var seen = new HashSet<EntityType<?>>();
        ctx.runAtEveryTick(() -> {
            boolean active = false;
            for (BlockPos rel : List.of(throne, heart)) {
                if (ctx.getBlockEntity(rel) instanceof Dungeons.CoreEntity core) {
                    active = true;
                    var alive = core.alive(ctx.getWorld());
                    alive.forEach(e -> seen.add(e.getType()));
                    alive.forEach(LivingEntity::kill);
                }
            }
            if (active) return;
            ctx.assertTrue(seen.contains(NetherMobs.PIGLIN_KING) && seen.contains(AdventureMobs.CRYSTAL_GOLEM),
                    "Los núcleos no invocaron a sus jefes: " + seen);
            for (BlockPos rel : List.of(throne, heart)) {
                ctx.assertTrue(ctx.getBlockEntity(rel) instanceof ChestBlockEntity chest && chest.getLootTable() != null,
                        "El núcleo no se convirtió en cofre");
            }
            for (String name : List.of("wind_temple", "dwarf_city", "wishing_well", "crystal_geode", "piglin_fortress")) {
                ctx.assertTrue(ctx.getWorld().getStructureTemplateManager().getTemplate(id(name)).isPresent(), "Falta la plantilla " + name);
            }
            ctx.assertTrue(ctx.getWorld().getStructureTemplateManager().getTemplate(id("dwarf_city")).get().getSize().getX() == 27,
                    "Ciudad enana");
            removePlayer(ctx, player);
            ctx.complete();
        });
    }

    // ------------------------------------------------------------------ fase 1: torres de jefe por bioma y campeones

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void championsScaleWithLevelAndDropScaledLoot(TestContext ctx) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) ctx.setBlockState(new BlockPos(x, 1, z), Blocks.STONE);
        var low = ctx.spawnMob(EntityType.HUSK, new BlockPos(1, 2, 1));
        var high = ctx.spawnMob(EntityType.HUSK, new BlockPos(3, 2, 3));
        var boss = BiomeTowers.BiomeBoss.DESERT;
        Champions.promote(low, 1, 200, 10, 1.6, boss.title(), boss.loot());
        Champions.promote(high, 20, 200, 10, 1.6, boss.title(), boss.loot());
        ctx.assertTrue(Champions.isChampion(high) && Champions.level(high) == 20, "Nivel del campeón");
        ctx.assertTrue(low.getMaxHealth() >= 200 && high.getMaxHealth() > low.getMaxHealth() * 1.5, "La vida no escala con el nivel: " + high.getMaxHealth());
        ctx.assertTrue(high.getScale() > 1.5F && high.getCustomName() != null, "Tamaño o nombre del campeón");
        ctx.assertTrue(Champions.lootRolls(20, Difficulty.HARD) > Champions.lootRolls(1, Difficulty.EASY)
                && Champions.experience(20) > Champions.experience(1), "El botín no escala");
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        high.damage(ctx.getWorld().getDamageSources().playerAttack(player), 100000F);
        var drops = ctx.getWorld().getEntitiesByClass(ItemEntity.class, high.getBoundingBox().expand(4), e -> true);
        ctx.assertTrue(!drops.isEmpty(), "El campeón no soltó su botín");
        ctx.assertTrue(!ctx.getWorld().getEntitiesByClass(ExperienceOrbEntity.class, high.getBoundingBox().expand(4), e -> true).isEmpty(),
                "El campeón no soltó experiencia");
        drops.forEach(Entity::discard);
        low.discard();
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void eachBiomeHasItsBoss(TestContext ctx) {
        var biomes = ctx.getWorld().getRegistryManager().get(RegistryKeys.BIOME);
        Function<RegistryKey<Biome>, BiomeTowers.BiomeBoss> of =
                key -> BiomeTowers.BiomeBoss.of(biomes.entryOf(key));
        ctx.assertTrue(of.apply(BiomeKeys.DESERT) == BiomeTowers.BiomeBoss.DESERT, "desierto");
        ctx.assertTrue(of.apply(BiomeKeys.SNOWY_PLAINS) == BiomeTowers.BiomeBoss.SNOW, "nieve");
        ctx.assertTrue(of.apply(BiomeKeys.JUNGLE) == BiomeTowers.BiomeBoss.JUNGLE, "jungla");
        ctx.assertTrue(of.apply(BiomeKeys.SWAMP) == BiomeTowers.BiomeBoss.SWAMP, "pantano");
        ctx.assertTrue(of.apply(BiomeKeys.JAGGED_PEAKS) == BiomeTowers.BiomeBoss.MOUNTAIN, "montaña");
        ctx.assertTrue(of.apply(BiomeKeys.DEEP_OCEAN) == BiomeTowers.BiomeBoss.OCEAN, "océano");
        ctx.assertTrue(of.apply(BiomeKeys.SAVANNA) == BiomeTowers.BiomeBoss.SAVANNA, "sabana");
        ctx.assertTrue(of.apply(BiomeKeys.FOREST) == BiomeTowers.BiomeBoss.FOREST, "bosque");
        for (var boss : BiomeTowers.BiomeBoss.values()) {
            ctx.assertTrue(ctx.getWorld().getServer().getReloadableRegistries().getLootTable(boss.loot()) != LootTable.EMPTY,
                    "Falta el botín de " + boss);
            ctx.assertTrue(ctx.getWorld().getStructureTemplateManager().getTemplate(id("biome_tower_" + boss.key())).isPresent(),
                    "Falta la torre " + boss);
        }
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void skyBiomesHaveTheirBossesAndTheyBlast(TestContext ctx) {
        var biomes = ctx.getWorld().getRegistryManager().get(RegistryKeys.BIOME);
        Function<String, BiomeTowers.BiomeBoss> of = id -> BiomeTowers.BiomeBoss.of(
                biomes.entryOf(RegistryKey.of(RegistryKeys.BIOME, id(id))));
        ctx.assertTrue(of.apply("sky_gardens").champion().boss() == SkyBosses.CHERRY_GUARDIAN, "jardines del cielo");
        ctx.assertTrue(of.apply("frost_spires").champion().boss() == SkyBosses.FROST_QUEEN, "agujas heladas");
        for (int x = 0; x < 7; x++) for (int z = 0; z < 7; z++) ctx.setBlockState(new BlockPos(x, 1, z), Blocks.STONE);
        for (var type : SkyBosses.ALL) {
            ServerPlayerEntity player = survivalPlayer(ctx, 2);
            var boss = ctx.spawnMob(type, new BlockPos(3, 2, 3));
            ctx.assertTrue(boss.blast(ctx.getWorld()) == 1, type.getUntranslatedName() + " no alcanzó al jugador");
            ctx.assertTrue(type == SkyBosses.CHERRY_GUARDIAN ? player.hasStatusEffect(StatusEffects.LEVITATION)
                    : player.getFrozenTicks() > 0, type.getUntranslatedName() + " no aplicó su efecto");
            boss.discard();
            removePlayer(ctx, player);
        }
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void caravansGetAmbushedAndPayTheirEscort(TestContext ctx) {
        for (int x = 0; x < 9; x++) for (int z = 0; z < 9; z++) ctx.setBlockState(new BlockPos(x, 1, z), Blocks.GRASS_BLOCK);
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        var trader = Caravans.spawn(ctx.getWorld(), ctx.getAbsolutePos(new BlockPos(4, 2, 4)));
        ctx.assertTrue(trader != null && trader.getCommandTags().contains(Caravans.TAG), "No salió la caravana");
        var llamas = ctx.getWorld().getEntitiesByClass(TraderLlamaEntity.class, trader.getBoundingBox().expand(4),
                l -> l.getLeashHolder() == trader);
        ctx.assertTrue(llamas.size() == 2, "La caravana debía llevar 2 llamas y lleva " + llamas.size());
        var bandits = Caravans.ambush(ctx.getWorld(), trader);
        ctx.assertTrue(!bandits.isEmpty() && bandits.stream().allMatch(b -> b.getTarget() == trader), "Los bandidos no van a por el comerciante");
        int emeralds = player.getInventory().count(Items.EMERALD);
        int paid = Caravans.arrive(ctx.getWorld(), trader);
        int now = player.getInventory().count(Items.EMERALD);
        ctx.assertTrue(paid >= 1 && now > emeralds, "La escolta no cobró: pagados " + paid + ", esmeraldas " + emeralds + " -> " + now
                + ", distancia " + player.distanceTo(trader));
        var raid = Caravans.raid(ctx.getWorld(), ctx.getAbsolutePos(new BlockPos(4, 2, 4)));
        ctx.assertTrue(raid.stream().anyMatch(m -> m.getType() == OverworldMonsters.BANDIT_CHIEF), "El asalto no trae a su jefe");
        var chief = (OverworldMonsters.Monster) raid.stream().filter(m -> m.getType() == OverworldMonsters.BANDIT_CHIEF)
                .findFirst().orElseThrow();
        var called = chief.callBandits(ctx.getWorld());
        ctx.assertTrue(called.size() == 2, "El jefe no llamó a sus bandidos");
        ctx.assertTrue(ctx.getWorld().getStructureTemplateManager().getTemplate(id("bandit_camp")).isPresent(), "Falta el campamento");
        bandits.forEach(Entity::discard);
        raid.forEach(Entity::discard);
        called.forEach(Entity::discard);
        llamas.forEach(Entity::discard);
        trader.discard();
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void bigBossesFitAndDoNotSuffocate(TestContext ctx) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) {
            ctx.setBlockState(new BlockPos(x, 1, z), Blocks.STONE);
            ctx.setBlockState(new BlockPos(x, 4, z), Blocks.STONE);
        }
        BlockPos core = ctx.getAbsolutePos(new BlockPos(2, 2, 2));
        var king = ModEntities.CYCLOPS_KING.create(ctx.getWorld());
        king.refreshPositionAndAngles(core.getX() + 0.5, core.getY(), core.getZ() + 0.5, 0, 0);
        king.addCommandTag("mimod_dungeon_test");
        ctx.getWorld().spawnEntity(king);
        ctx.assertTrue(!ctx.getWorld().isSpaceEmpty(king), "El rey debía empezar atascado bajo el techo");
        Dungeons.fit(ctx.getWorld(), core, king);
        ctx.assertTrue(ctx.getWorld().isSpaceEmpty(king), "El jefe sigue atascado en los bloques");
        float health = king.getHealth();
        king.damage(ctx.getWorld().getDamageSources().inWall(), 5F);
        ctx.assertTrue(king.getHealth() == health, "El jefe de mazmorra se asfixia");
        king.discard();
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 400)
    public void bossAltarSummonsALevelledChampion(TestContext ctx) {
        BlockPos rel = new BlockPos(2, 1, 2);
        ctx.setBlockState(rel, BiomeTowers.ALTAR);
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        boolean[] sawChampion = {false};
        ctx.runAtEveryTick(() -> {
            if (ctx.getBlockEntity(rel) instanceof Dungeons.CoreEntity core) {
                var alive = core.alive(ctx.getWorld());
                if (alive.stream().anyMatch(Champions::isChampion)) sawChampion[0] = true;
                alive.forEach(LivingEntity::kill);
                return;
            }
            ctx.assertTrue(sawChampion[0], "El altar no invocó a un campeón");
            ctx.assertTrue(ctx.getBlockEntity(rel) instanceof ChestBlockEntity chest && chest.getLootTable() != null
                    && chest.getLootTable().getValue().getPath().startsWith("chests/biome_tower_"), "El altar no dejó el cofre del bioma");
            removePlayer(ctx, player);
            ctx.complete();
        });
    }

    // ------------------------------------------------------------------ fase 6: agricultura, hierbas y árboles

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void cropsGrowWildAndDropProduce(TestContext ctx) {
        for (var crop : Farming.Crop.values()) {
            var mature = crop.block.withAge(7);
            BlockPos grass = ctx.getAbsolutePos(new BlockPos(1, 1, 1));
            ctx.getWorld().setBlockState(grass, Blocks.GRASS_BLOCK.getDefaultState());
            ctx.assertTrue(mature.canPlaceAt(ctx.getWorld(), grass.up()), "Silvestre maduro no vive en la hierba: " + crop);
            ctx.assertTrue(!crop.block.withAge(0).canPlaceAt(ctx.getWorld(), grass.up()), "El brote no debía crecer en hierba: " + crop);
            var drops = Block.getDroppedStacks(mature, ctx.getWorld(), grass.up(), null);
            ctx.assertTrue(drops.stream().anyMatch(s -> s.isOf(crop.produce)), "La planta madura no soltó " + crop);
            ctx.assertTrue(crop.produce.getComponents().contains(DataComponentTypes.FOOD), "No se come: " + crop);
            ctx.assertTrue(ctx.getWorld().getRegistryManager().get(RegistryKeys.PLACED_FEATURE)
                    .containsId(id("wild_" + crop.key())), "No crece silvestre: " + crop);
        }
        BlockPos farm = ctx.getAbsolutePos(new BlockPos(3, 1, 3));
        ctx.getWorld().setBlockState(farm, Blocks.FARMLAND.getDefaultState());
        ctx.getWorld().setBlockState(farm.up(), Farming.Crop.CORN.block.getDefaultState());
        Farming.Crop.CORN.block.applyGrowth(ctx.getWorld(), farm.up(), ctx.getWorld().getBlockState(farm.up()));
        ctx.assertTrue(Farming.Crop.CORN.block.getAge(ctx.getWorld().getBlockState(farm.up())) > 0, "El maíz no creció");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void herbsAndRemediesHeal(TestContext ctx) {
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        player.setHealth(6F);
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.POISON, 400));
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 400));
        ItemStack rest = Farming.HERBAL_REMEDY.finishUsing(new ItemStack(Farming.HERBAL_REMEDY), ctx.getWorld(), player);
        ctx.assertTrue(player.getHealth() >= 14F, "El remedio no curó: " + player.getHealth());
        ctx.assertTrue(!player.hasStatusEffect(StatusEffects.POISON)
                && !player.hasStatusEffect(StatusEffects.WEAKNESS), "El remedio no quitó los efectos malos");
        ctx.assertTrue(rest.isOf(Items.GLASS_BOTTLE), "El remedio no devolvió la botella");
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.POISON, 400));
        Farming.CHAMOMILE_ITEM.finishUsing(new ItemStack(Farming.CHAMOMILE_ITEM), ctx.getWorld(), player);
        ctx.assertTrue(!player.hasStatusEffect(StatusEffects.POISON), "La manzanilla no quitó el veneno");
        var recipes = ctx.getWorld().getRecipeManager();
        for (String id : List.of("herbal_remedy", "salad", "salsa", "vegetable_soup", "garlic_bread", "roasted_corn_from_smelting", "maple_planks")) {
            ctx.assertTrue(recipes.get(id(id)).isPresent(), "Falta la receta " + id);
        }
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void mapleSaplingGrowsATree(TestContext ctx) {
        BlockPos dirt = ctx.getAbsolutePos(new BlockPos(2, 1, 2));
        ctx.getWorld().setBlockState(dirt, Blocks.DIRT.getDefaultState());
        ctx.getWorld().setBlockState(dirt.up(), Farming.MAPLE_SAPLING.getDefaultState());
        boolean grew = Farming.MAPLE_GENERATOR.generate(ctx.getWorld(), ctx.getWorld().getChunkManager().getChunkGenerator(),
                dirt.up(), ctx.getWorld().getBlockState(dirt.up()), ctx.getWorld().getRandom());
        ctx.assertTrue(grew && ctx.getWorld().getBlockState(dirt.up()).isOf(Farming.MAPLE_LOG), "El arce no creció");
        for (String id : List.of("maple_trees", "giant_oak_trees", "healing_herb_patch", "chamomile_patch", "aloe_patch")) {
            ctx.assertTrue(ctx.getWorld().getRegistryManager().get(RegistryKeys.PLACED_FEATURE)
                    .containsId(id(id)), "Falta " + id);
        }
        for (BlockPos p : BlockPos.iterate(dirt.add(-6, 0, -6), dirt.add(6, 16, 6))) ctx.getWorld().setBlockState(p, Blocks.AIR.getDefaultState(), 2 | 16);
        ctx.complete();
    }

    // ------------------------------------------------------------------ fase 5: fauna realista

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void wildAnimalsLiveInTheirHabitats(TestContext ctx) {
        var biomes = ctx.getWorld().getRegistryManager().get(RegistryKeys.BIOME);
        BiPredicate<RegistryKey<Biome>, EntityType<?>> lives = (biome, type) ->
                biomes.get(biome).getSpawnSettings().getSpawnEntries(SpawnGroup.CREATURE).getEntries().stream().anyMatch(e -> e.type == type);
        ctx.assertTrue(lives.test(BiomeKeys.FOREST, Wildlife.DEER), "ciervo en el bosque");
        ctx.assertTrue(lives.test(BiomeKeys.TAIGA, Wildlife.BROWN_BEAR), "oso en la taiga");
        ctx.assertTrue(lives.test(BiomeKeys.SNOWY_BEACH, Wildlife.SEAL), "foca en la playa nevada");
        ctx.assertTrue(lives.test(BiomeKeys.JUNGLE, Wildlife.MONKEY), "mono en la jungla");
        ctx.assertTrue(lives.test(BiomeKeys.SWAMP, Wildlife.CROCODILE), "cocodrilo en el pantano");
        ctx.assertTrue(lives.test(BiomeKeys.DESERT, EntityType.CAMEL), "camello en el desierto");
        ctx.assertTrue(Wildlife.isPrey(Wildlife.BROWN_BEAR, Wildlife.DEER)
                && !Wildlife.isPrey(Wildlife.DEER, Wildlife.BROWN_BEAR), "Cadena depredador-presa");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void newOverworldAnimalsAndMonstersSpawnAndStrike(TestContext ctx) {
        var biomes = ctx.getWorld().getRegistryManager().get(RegistryKeys.BIOME);
        BiPredicate<RegistryKey<Biome>, EntityType<?>> lives = (biome, type) ->
                Arrays.stream(SpawnGroup.values()).anyMatch(g ->
                        biomes.get(biome).getSpawnSettings().getSpawnEntries(g).getEntries().stream().anyMatch(e -> e.type == type));
        ctx.assertTrue(lives.test(BiomeKeys.FOREST, Wildlife.BOAR), "jabalí en el bosque");
        ctx.assertTrue(lives.test(BiomeKeys.SAVANNA, Wildlife.OSTRICH), "avestruz en la sabana");
        ctx.assertTrue(lives.test(BiomeKeys.TAIGA, Wildlife.MOOSE), "alce en la taiga");
        ctx.assertTrue(lives.test(BiomeKeys.SWAMP, Wildlife.CAPYBARA), "capibara en el pantano");
        ctx.assertTrue(lives.test(BiomeKeys.PLAINS, OverworldMonsters.BANDIT), "bandido en las llanuras");
        ctx.assertTrue(lives.test(BiomeKeys.DESERT, OverworldMonsters.SCORPION), "escorpión en el desierto");
        ctx.assertTrue(lives.test(BiomeKeys.SWAMP, OverworldMonsters.BOG_LURKER), "acechador en el pantano");
        ctx.assertTrue(lives.test(BiomeKeys.SNOWY_PLAINS, OverworldMonsters.FROST_WRAITH), "espectro en la nieve");
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) ctx.setBlockState(new BlockPos(x, 1, z), Blocks.STONE);
        var checks = Map.of(OverworldMonsters.SCORPION, StatusEffects.POISON,
                OverworldMonsters.BOG_LURKER, StatusEffects.SLOWNESS,
                OverworldMonsters.FROST_WRAITH, StatusEffects.MINING_FATIGUE);
        checks.forEach((type, effect) -> {
            var mob = ctx.spawnMob(type, new BlockPos(1, 2, 1));
            var victim = ctx.spawnMob(EntityType.PIG, new BlockPos(2, 2, 1));
            mob.tryAttack(victim);
            ctx.assertTrue(victim.hasStatusEffect(effect), type.getUntranslatedName() + " no aplica su efecto");
            mob.discard();
            victim.discard();
        });
        ctx.assertTrue(Wildlife.isPrey(EntityType.WOLF, Wildlife.CAPYBARA), "el lobo no caza capibaras");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void storyChainsStepsThroughVillagerDialogue(TestContext ctx) {
        var world = ctx.getWorld();
        var structures = world.getRegistryManager().get(RegistryKeys.STRUCTURE);
        for (var step : Story.all()) {
            boolean exists = switch (step.type()) {
                case KILL -> Registries.ENTITY_TYPE.containsId(step.target());
                case EXPLORE -> structures.containsId(step.target());
                case VISIT -> world.getServer().getWorld(RegistryKey.of(RegistryKeys.WORLD, step.target())) != null
                        || world.getRegistryManager().get(RegistryKeys.BIOME).containsId(step.target()); // dimensión o bioma
                case OBTAIN -> Registries.ITEM.containsId(step.target());
            };
            ctx.assertTrue(exists && Registries.ITEM.containsId(step.reward()), "paso roto: " + step.id());
        }
        ctx.assertTrue(Story.ARCS.size() == 9, "faltan arcos por dimensión");
        var player = survivalPlayer(ctx, 2);
        var first = Story.current(QuestManager.progress(player));
        ctx.assertTrue(first.id().equals("story_overworld_0"), "la historia no empieza con los bandidos");
        ctx.assertTrue(Story.tracked(QuestManager.progress(player)).isEmpty(), "cuenta sin hablar");
        var bandit = ctx.spawnMob(OverworldMonsters.BANDIT, new BlockPos(1, 2, 1));
        QuestManager.onKill(player, bandit);
        ctx.assertTrue(QuestManager.progress(player).get(first) == 0, "contó antes de aceptar");
        var said = Story.talk(player);
        ctx.assertTrue(said.getContent() instanceof TranslatableTextContent t && t.getKey().equals("story.mimod.overworld_0"),
                "el aldeano no cuenta el primer paso");
        for (int i = 0; i < 3; i++) QuestManager.onKill(player, bandit);
        var progress = QuestManager.progress(player);
        ctx.assertTrue(progress.isDone(first), "el paso no se completó");
        ctx.assertTrue(Story.current(progress).id().equals("story_overworld_1"), "no avanza al siguiente paso");
        ctx.assertTrue(player.getInventory().count(Items.EMERALD) >= 8, "sin recompensa del paso");
        bandit.discard();
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void snowstormsFreezeAndDroughtsBringScorpions(TestContext ctx) {
        var world = ctx.getWorld();
        var biomes = world.getRegistryManager().get(RegistryKeys.BIOME);
        ctx.assertTrue(Weather.isCold(biomes.get(BiomeKeys.SNOWY_PLAINS)), "la nieve no es fría");
        ctx.assertTrue(Weather.isArid(biomes.get(BiomeKeys.DESERT)), "el desierto no es árido");
        ctx.assertFalse(Weather.isArid(biomes.get(BiomeKeys.PLAINS)), "la llanura es árida");
        var player = survivalPlayer(ctx, 2);
        Weather.affect(player, Weather.Kind.SNOWSTORM);
        ctx.assertTrue(player.hasStatusEffect(StatusEffects.SLOWNESS) && player.getFrozenTicks() > 0, "la ventisca no congela");
        Weather.affect(player, Weather.Kind.DROUGHT);
        ctx.assertTrue(player.hasStatusEffect(StatusEffects.HUNGER), "la sequía no da hambre");
        var fed = survivalPlayer(ctx, 2);
        fed.addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 200));
        fed.addStatusEffect(new StatusEffectInstance(StatusEffects.WATER_BREATHING, 200));
        Weather.affect(fed, Weather.Kind.SNOWSTORM);
        Weather.affect(fed, Weather.Kind.DROUGHT);
        ctx.assertTrue(fed.getFrozenTicks() == 0 && !fed.hasStatusEffect(StatusEffects.HUNGER), "chile y ensalada no protegen del clima");
        BlockPos center = ctx.getAbsolutePos(new BlockPos(1, 2, 1));
        var storm = Weather.spawnFor(world, center, Weather.Kind.SNOWSTORM);
        ctx.assertTrue(storm.size() == 1 && (storm.get(0).getType() == OverworldMonsters.FROST_WRAITH
                || storm.get(0).getType() == EntityType.STRAY), "la ventisca no trae espectros");
        var dry = Weather.spawnFor(world, center, Weather.Kind.DROUGHT);
        ctx.assertTrue(dry.size() == 1 && (dry.get(0).getType() == OverworldMonsters.SCORPION
                || dry.get(0).getType() == EntityType.HUSK), "la sequía no trae escorpiones");
        storm.forEach(m -> m.discard());
        dry.forEach(m -> m.discard());
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void ostrichAndMooseAreRiddenAndCapybaraBecomesAPet(TestContext ctx) {
        for (int x = 0; x < 6; x++) for (int z = 0; z < 6; z++) ctx.setBlockState(new BlockPos(x, 1, z), Blocks.GRASS_BLOCK);
        var player = survivalPlayer(ctx, 2);
        var ostrich = (Wildlife.WildAnimal) ctx.spawnEntity(Wildlife.OSTRICH, new BlockPos(1, 2, 1));
        player.setStackInHand(Hand.MAIN_HAND, new ItemStack(Items.SADDLE));
        ostrich.interactMob(player, Hand.MAIN_HAND);
        ctx.assertTrue(ostrich.isSaddled() && player.getMainHandStack().isEmpty(), "El avestruz no aceptó la silla");
        ostrich.interactMob(player, Hand.MAIN_HAND);
        ctx.assertTrue(player.getVehicle() == ostrich && ostrich.getControllingPassenger() == player, "No se monta el avestruz");
        player.stopRiding();
        var moose = (Wildlife.WildAnimal) ctx.spawnEntity(Wildlife.MOOSE, new BlockPos(4, 2, 4));
        ctx.assertTrue(moose.canBeSaddled() && moose.getAttributeValue(EntityAttributes.GENERIC_STEP_HEIGHT) >= 1,
                "El alce no es montura");
        var capybara = (Wildlife.WildAnimal) ctx.spawnEntity(Wildlife.CAPYBARA, new BlockPos(3, 2, 1));
        ctx.assertFalse(capybara.canBeSaddled(), "El capibara no se ensilla");
        capybara.tame(player, true);
        ctx.assertTrue(player.getUuid().equals(capybara.friend) && capybara.isTamedByPlayer(), "El capibara no se domó");
        ctx.assertTrue(new ItemStack(Farming.COOKED_BOAR).isIn(ItemTags.MEAT), "carne fuera del tag");
        var stew = new ItemStack(Farming.BOAR_STEW).get(DataComponentTypes.FOOD);
        ctx.assertTrue(stew != null && stew.effects().get(0).effect().getEffectType() == StatusEffects.STRENGTH,
                "El estofado no da Fuerza");
        var recipes = ctx.getWorld().getRecipeManager();
        for (String r : List.of("cooked_boar_from_smelting", "cooked_moose_from_smoking", "boar_stew", "hunter_skewer", "moose_roast", "spicy_chili")) {
            ctx.assertTrue(recipes.get(id(r)).isPresent(), "falta receta " + r);
        }
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 200)
    public void hungryPredatorsHuntAndHerbivoresEat(TestContext ctx) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) ctx.setBlockState(new BlockPos(x, 1, z), Blocks.GRASS_BLOCK);
        var bear = (Wildlife.WildAnimal) ctx.spawnEntity(Wildlife.BROWN_BEAR, new BlockPos(1, 2, 1));
        var deer = (Wildlife.WildAnimal) ctx.spawnEntity(Wildlife.DEER, new BlockPos(3, 2, 3));
        var other = (Wildlife.WildAnimal) ctx.spawnEntity(Wildlife.DEER, new BlockPos(4, 2, 4));
        deer.hunger = Wildlife.HUNGRY;
        deer.onEatingGrass();
        ctx.assertTrue(deer.hunger == 0 && !deer.isHungry(), "El ciervo no comió");
        ctx.assertTrue(Wildlife.HerdGoal.herdCenter(deer) != null, "El ciervo no ve a su manada");
        bear.hunger = Wildlife.HUNGRY * 2;
        ctx.runAtEveryTick(() -> {
            if (bear.getTarget() == deer || bear.getTarget() == other) {
                bear.discard();
                deer.discard();
                other.discard();
                ctx.complete();
            }
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 200)
    public void deerFleeFromPlayers(TestContext ctx) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) ctx.setBlockState(new BlockPos(x, 1, z), Blocks.GRASS_BLOCK);
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        var deer = (Wildlife.WildAnimal) ctx.spawnEntity(Wildlife.DEER, new BlockPos(3, 2, 3));
        double start = deer.squaredDistanceTo(player);
        ctx.runAtEveryTick(() -> {
            if (deer.squaredDistanceTo(player) > start + 9) {
                deer.discard();
                removePlayer(ctx, player);
                ctx.complete();
            }
        });
    }

    // ------------------------------------------------------------------ fase 4: subterráneo y cuevas

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void undergroundLairsExistWithLoot(TestContext ctx) {
        for (var lair : Underground.Lair.values()) {
            if (lair == Underground.Lair.NONE) continue;
            ctx.assertTrue(lair.champion().boss() != null && !lair.champion().minions().isEmpty(), "Guarida sin jefe: " + lair);
            ctx.assertTrue(ctx.getWorld().getServer().getReloadableRegistries().getLootTable(lair.loot()) != LootTable.EMPTY,
                    "Falta el botín de " + lair);
        }
        for (String name : List.of("underground_ruins", "buried_temple", "crypt", "lost_city")) {
            ctx.assertTrue(ctx.getWorld().getStructureTemplateManager().getTemplate(id(name)).isPresent(), "Falta la plantilla " + name);
            ctx.assertTrue(ctx.getWorld().getRegistryManager().get(RegistryKeys.STRUCTURE)
                    .containsId(id(name)), "Falta la estructura " + name);
        }
        ctx.assertTrue(ctx.getWorld().getServer().getReloadableRegistries().getLootTable(Underground.CAVE_LOOT)
                != LootTable.EMPTY, "Falta el botín de las ruinas de cueva");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 400)
    public void cryptAltarSummonsItsLord(TestContext ctx) {
        BlockPos rel = new BlockPos(2, 1, 2);
        ctx.setBlockState(rel, BiomeTowers.ALTAR.getDefaultState()
                .with(BiomeTowers.AltarBlock.LAIR, Underground.Lair.CRYPT));
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        boolean[] sawLord = {false};
        ctx.runAtEveryTick(() -> {
            if (ctx.getBlockEntity(rel) instanceof Dungeons.CoreEntity core) {
                var alive = core.alive(ctx.getWorld());
                if (alive.stream().anyMatch(m -> Champions.isChampion(m) && m.getType() == EntityType.WITHER_SKELETON)) sawLord[0] = true;
                alive.forEach(LivingEntity::kill);
                return;
            }
            ctx.assertTrue(sawLord[0], "La cripta no invocó a su señor");
            ctx.assertTrue(ctx.getBlockEntity(rel) instanceof ChestBlockEntity chest && chest.getLootTable() != null
                    && chest.getLootTable().getValue().getPath().equals("chests/crypt"), "El altar no dejó el cofre de la cripta");
            removePlayer(ctx, player);
            ctx.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void caveRuinsDecorateTheFloor(TestContext ctx) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) ctx.setBlockState(new BlockPos(x, 1, z), Blocks.STONE);
        ctx.assertTrue(ctx.getWorld().getRegistryManager().get(RegistryKeys.PLACED_FEATURE)
                .containsId(id("cave_ruin")), "Falta la decoración de cuevas");
        BlockPos floor = ctx.getAbsolutePos(new BlockPos(2, 2, 2));
        int placed = 0;
        for (long seed = 0; seed < 5; seed++) {
            Underground.CaveRuinFeature.decorate(ctx.getWorld(), floor, Random.create(seed));
            for (BlockPos p : BlockPos.iterate(floor.add(-1, 0, -1), floor.add(1, 3, 1))) if (!ctx.getWorld().getBlockState(p).isAir()) placed++;
            for (BlockPos p : BlockPos.iterate(floor.add(-4, 0, -4), floor.add(4, 4, 4))) ctx.getWorld().setBlockState(p, Blocks.AIR.getDefaultState());
        }
        ctx.assertTrue(placed >= 5, "Las ruinas de cueva no colocaron nada: " + placed);
        ctx.complete();
    }

    // ------------------------------------------------------------------ fase 2: aldea medieval, herrero y jornaleros

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void villageBlacksmithRepairsWithOres(TestContext ctx) {
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        var smith = ctx.spawnMob(Townsfolk.BLACKSMITH, new BlockPos(1, 2, 1));
        smith.setAiDisabled(true);
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        sword.setDamage(sword.getMaxDamage() - 1);
        ctx.assertTrue(Townsfolk.repairMaterial(sword) == Items.IRON_INGOT && Townsfolk.repairCost(sword) == 4, "Coste de la espada");
        ctx.assertTrue(smith.repair(player, sword) == Townsfolk.Repair.NO_PAYMENT, "Reparó sin cobrar");
        player.getInventory().insertStack(new ItemStack(Items.IRON_INGOT, 5));
        ctx.assertTrue(smith.repair(player, sword) == Townsfolk.Repair.DONE && sword.getDamage() == 0
                && player.getInventory().count(Items.IRON_INGOT) == 1, "No reparó la espada o cobró mal");
        ItemStack chest = new ItemStack(Items.DIAMOND_CHESTPLATE);
        chest.setDamage(10);
        ctx.assertTrue(Townsfolk.repairMaterial(chest) == Items.DIAMOND && Townsfolk.repairCost(chest) == 1, "Coste del peto");
        ctx.assertTrue(smith.repair(player, new ItemStack(Items.BREAD)) == Townsfolk.Repair.NOT_DAMAGED, "Reparó pan");
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 300)
    public void hiredFarmerHarvestsIntoTheChest(TestContext ctx) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) ctx.setBlockState(new BlockPos(x, 1, z), Blocks.STONE);
        ctx.setBlockState(new BlockPos(3, 1, 3), Blocks.FARMLAND);
        ctx.setBlockState(new BlockPos(3, 2, 3), ((CropBlock) Blocks.WHEAT).withAge(7));
        ctx.setBlockState(new BlockPos(1, 2, 3), Blocks.CHEST);
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        var farmer = (Townsfolk.HirelingEntity) ctx.spawnMob(Townsfolk.Job.FARMER.type(), new BlockPos(2, 2, 2));
        ctx.assertTrue(!farmer.hire(player), "Se dejó contratar sin esmeraldas");
        player.getInventory().insertStack(new ItemStack(Items.EMERALD, 4));
        ctx.assertTrue(farmer.hire(player) && farmer.isHired() && farmer.daysLeft() == 3 && player.getInventory().count(Items.EMERALD) == 0, "Contrato");
        ctx.runAtEveryTick(() -> {
            if (ctx.getBlockEntity(new BlockPos(1, 2, 3)) instanceof ChestBlockEntity box
                    && box.count(Items.WHEAT) > 0 && ctx.getBlockState(new BlockPos(3, 2, 3)).isOf(Blocks.WHEAT)
                    && !((CropBlock) Blocks.WHEAT).isMature(ctx.getBlockState(new BlockPos(3, 2, 3)))) {
                removePlayer(ctx, player);
                ctx.complete();
            }
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void hiredWorkersChopMineAndSell(TestContext ctx) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) ctx.setBlockState(new BlockPos(x, 1, z), Blocks.DIRT);
        for (int y = 2; y <= 5; y++) ctx.setBlockState(new BlockPos(3, y, 3), Blocks.OAK_LOG);
        ctx.setBlockState(new BlockPos(3, 6, 3), Blocks.OAK_LEAVES);
        ctx.setBlockState(new BlockPos(1, 2, 1), Blocks.CHEST);
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        player.getInventory().insertStack(new ItemStack(Items.EMERALD, 64));
        var world = ctx.getWorld();
        var lumberjack = (Townsfolk.HirelingEntity) ctx.spawnMob(Townsfolk.Job.LUMBERJACK.type(), new BlockPos(3, 2, 2));
        lumberjack.setAiDisabled(true);
        lumberjack.hire(player);
        ctx.assertTrue(lumberjack.work(world), "El leñador no taló");
        ctx.assertTrue(ctx.getBlockState(new BlockPos(3, 2, 3)).isOf(Blocks.OAK_SAPLING) && ctx.getBlockState(new BlockPos(3, 5, 3)).isAir(), "No taló el árbol entero ni replantó");
        var box = (ChestBlockEntity) ctx.getBlockEntity(new BlockPos(1, 2, 1));
        ctx.assertTrue(box.count(Items.OAK_LOG) == 4, "Troncos en el cofre: " + box.count(Items.OAK_LOG));
        var miner = (Townsfolk.HirelingEntity) ctx.spawnMob(Townsfolk.Job.MINER.type(), new BlockPos(2, 2, 2));
        miner.setAiDisabled(true);
        miner.hire(player);
        int before = 0;
        for (int i = 0; i < box.size(); i++) before += box.getStack(i).getCount();
        for (int i = 0; i < 30; i++) miner.work(world);
        int after = 0;
        for (int i = 0; i < box.size(); i++) after += box.getStack(i).getCount();
        ctx.assertTrue(after > before, "El minero no trajo nada");
        box.clear();
        box.setStack(0, new ItemStack(Items.WHEAT, 40));
        var merchant = (Townsfolk.HirelingEntity) ctx.spawnMob(Townsfolk.Job.MERCHANT.type(), new BlockPos(2, 2, 1));
        merchant.setAiDisabled(true);
        merchant.hire(player);
        for (int i = 0; i < 60; i++) merchant.work(world);
        ctx.assertTrue(box.count(Items.EMERALD) == 2 && box.count(Items.WHEAT) == 0, "El comerciante no vendió el trigo");
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void medievalShopsHaveTradesAndTheVillageExists(TestContext ctx) {
        for (var profession : List.of(ModVillagers.SHOPKEEPER, ModVillagers.COBBLER,
                ModVillagers.TAILOR, ModVillagers.TAVERN_KEEPER)) {
            var trades = TradeOffers.PROFESSION_TO_LEVELED_TRADE.get(profession);
            ctx.assertTrue(trades != null && trades.size() == 5 && trades.get(1).length >= 2, "Faltan tratos de " + profession.id());
            ctx.assertTrue(ctx.getWorld().getRegistryManager().get(RegistryKeys.POINT_OF_INTEREST_TYPE)
                    .getEntry(id(profession.id())).orElseThrow().isIn(PointOfInterestTypeTags.ACQUIRABLE_JOB_SITE),
                    "Puesto de trabajo no adquirible: " + profession.id());
        }
        var village = ctx.getWorld().getStructureTemplateManager().getTemplate(id("medieval_village"));
        ctx.assertTrue(village.isPresent() && village.get().getSize().getX() == 47, "Falta la aldea medieval");
        ctx.complete();
    }

    // ------------------------------------------------------------------ fase 3: aldeanos con vida propia

    private static VillagerEntity villagerOnFloor(TestContext ctx) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) ctx.setBlockState(new BlockPos(x, 1, z), Blocks.STONE);
        var villager = ctx.spawnMob(EntityType.VILLAGER, new BlockPos(2, 2, 2));
        villager.setAiDisabled(true);
        return villager;
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void villagersHaveALifeAndRelationsChange(TestContext ctx) {
        var villager = villagerOnFloor(ctx);
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        var life = VillagerLife.life(villager);
        ctx.assertTrue(!life.name().isEmpty() && life.likes().size() == 3 && life.dislikes().size() == 2 && villager.getCustomName() != null,
                "El aldeano no tiene nombre o gustos");
        ctx.assertTrue(VillagerLife.life(villager).name().equals(life.name()), "El nombre cambia");
        VillagerLife.act(player, villager, VillagerLife.Action.TALK, 100);
        int afterTalk = VillagerLife.life(villager).relation(player);
        ctx.assertTrue(afterTalk >= 1, "Hablar no subió la relación");
        VillagerLife.act(player, villager, VillagerLife.Action.TALK, 100);
        ctx.assertTrue(VillagerLife.life(villager).relation(player) == afterTalk, "Hablar dos veces el mismo día sube");
        var liked = Registries.ITEM.get(Identifier.of(life.likes().get(0)));
        player.setStackInHand(Hand.MAIN_HAND, new ItemStack(liked));
        VillagerLife.act(player, villager, VillagerLife.Action.GIFT, 100);
        ctx.assertTrue(VillagerLife.life(villager).relation(player) >= afterTalk + 8 && player.getMainHandStack().isEmpty(), "Regalo que le gusta");
        int before = VillagerLife.life(villager).relation(player);
        player.setStackInHand(Hand.MAIN_HAND, new ItemStack(Registries.ITEM.get(Identifier.of(life.dislikes().get(0)))));
        VillagerLife.act(player, villager, VillagerLife.Action.GIFT, 101);
        ctx.assertTrue(VillagerLife.life(villager).relation(player) == before - 6, "Regalo que odia");
        ctx.assertTrue((VillagerLife.flags(player, villager) & VillagerLife.Menu.CAN_PROPOSE) == 0, "Boda sin relación");
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void villagerMarriageAndChildren(TestContext ctx) {
        var villager = villagerOnFloor(ctx);
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        VillagerLife.setRelation(villager, player, 85);
        VillagerLife.act(player, villager, VillagerLife.Action.PROPOSE, 10);
        ctx.assertTrue(!VillagerLife.life(villager).marriedTo(player), "Se casó sin anillo");
        player.setStackInHand(Hand.MAIN_HAND, new ItemStack(VillagerLife.RING));
        var said = VillagerLife.act(player, villager, VillagerLife.Action.PROPOSE, 10);
        ctx.assertTrue(VillagerLife.life(villager).marriedTo(player) && !player.getMainHandStack().isOf(VillagerLife.RING)
                && player.getAttached(VillagerLife.SPOUSE).equals(villager.getUuidAsString()), "No se casaron: " + said.getString()
                + " / " + VillagerLife.life(villager).spouse() + " / " + player.getMainHandStack());
        VillagerLife.setRelation(villager, player, 95);
        VillagerLife.act(player, villager, VillagerLife.Action.CHILD, 10);
        var babies = ctx.getWorld().getEntitiesByClass(VillagerEntity.class, villager.getBoundingBox().expand(3),
                v -> v.isBaby() && VillagerLife.life(v).parent().equals(player.getUuidAsString()));
        ctx.assertTrue(babies.size() == 1, "No nació el hijo");
        VillagerLife.act(player, villager, VillagerLife.Action.CHILD, 11);
        ctx.assertTrue(ctx.getWorld().getEntitiesByClass(VillagerEntity.class, villager.getBoundingBox().expand(3),
                VillagerEntity::isBaby).size() == 1, "Tuvo otro hijo antes de 3 días");
        babies.forEach(Entity::discard);
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void villagerMenuTradesAndHires(TestContext ctx) {
        var villager = villagerOnFloor(ctx);
        villager.setVillagerData(villager.getVillagerData().withProfession(VillagerProfession.FARMER).withLevel(2));
        villager.setExperience(1);
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        player.setPosition(villager.getPos().add(1, 0, 0));
        // el clic normal abre el menú, no el comercio
        villager.interact(player, Hand.MAIN_HAND);
        ctx.assertTrue(villager.getCustomer() == null, "El clic abrió el comercio en vez del menú");
        VillagerLife.act(player, villager, VillagerLife.Action.TRADE, 5);
        ctx.assertTrue(villager.getCustomer() == player, "Comerciar no abrió el comercio");
        player.closeHandledScreen();
        VillagerLife.act(player, villager, VillagerLife.Action.HIRE, 5);
        ctx.assertTrue(villager.isAlive(), "Se dejó contratar siendo desconocido");
        VillagerLife.setRelation(villager, player, 30);
        player.getInventory().insertStack(new ItemStack(Items.EMERALD, 4));
        String name = VillagerLife.life(villager).name();
        VillagerLife.act(player, villager, VillagerLife.Action.HIRE, 5);
        var workers = ctx.getWorld().getEntitiesByClass(Townsfolk.HirelingEntity.class, villager.getBoundingBox().expand(2), e -> true);
        ctx.assertTrue(villager.isRemoved() && workers.size() == 1 && workers.get(0).job() == Townsfolk.Job.FARMER
                && workers.get(0).isHired() && workers.get(0).getName().getString().equals(name), "El aldeano granjero no pasó a jornalero");
        workers.forEach(Entity::discard);
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void storyArcsEndWithAnArtifactAndFaunaHasQuests(TestContext ctx) {
        for (var arc : Story.ARCS) {
            var last = arc.steps().get(arc.steps().size() - 1);
            ctx.assertTrue(Registries.ITEM.get(last.reward()) instanceof ArtifactItem, "La historia " + arc.key() + " no da artefacto");
        }
        for (String mob : List.of("void_wyvern", "void_bison", "ash_fowl", "crystal_hare")) {
            ctx.assertTrue(Quests.ALL.stream().anyMatch(q -> q.type() == Quest.Type.KILL
                    && q.target().equals(id(mob))), "Falta misión de " + mob);
        }
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void realmBossesHavePhasesAndThrones(TestContext ctx) {
        ServerWorld world = ctx.getWorld();
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        for (var type : RealmBosses.ALL) {
            var boss = type.create(world);
            boss.refreshPositionAndAngles(ctx.getAbsolute(new Vec3d(3, 2, 2)).x, ctx.getAbsolute(new Vec3d(3, 2, 2)).y, ctx.getAbsolute(new Vec3d(3, 2, 2)).z, 0, 0);
            world.spawnEntity(boss);
            ctx.assertTrue(boss.phase() == 0 && boss.getMaxHealth() >= 500, "Fase inicial o vida: " + type);
            boss.setHealth(boss.getMaxHealth() * 0.5F);
            ctx.assertTrue(boss.phase() == 1, "Fase 2: " + type);
            boss.setHealth(boss.getMaxHealth() * 0.2F);
            ctx.assertTrue(boss.phase() == 2, "Fase 3: " + type);
            for (int i = 0; i < 3; i++) boss.ability(world, i, player);
            boss.discard();
        }
        ctx.assertTrue(Dungeons.REALM_THRONES.size() == 5
                && Dungeons.REALM_THRONES.stream().allMatch(t -> t.totalWaves() == 4), "Tronos sin 3 oleadas + jefe");
        ctx.assertTrue(world.getRegistryManager().get(RegistryKeys.STRUCTURE)
                .containsId(id("kraken_grotto")), "Falta la gruta del kraken");
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void bossFragmentsAreBoundAndForgeUltimateArmor(TestContext ctx) {
        ServerWorld world = ctx.getWorld();
        ServerPlayerEntity player = survivalPlayer(ctx, 2), other = survivalPlayer(ctx, 2);
        var boss = RealmBosses.ECHO_GUARDIAN.create(world);
        boss.refreshPositionAndAngles(ctx.getAbsolute(new Vec3d(3, 2, 2)).x, ctx.getAbsolute(new Vec3d(3, 2, 2)).y, ctx.getAbsolute(new Vec3d(3, 2, 2)).z, 0, 0);
        ctx.assertTrue(BossFragments.FRAGMENTS.size() == 24, "No hay 24 fragmentos");
        var item = BossFragments.drop(world, boss, player, 0.1F);
        ctx.assertTrue(item != null && player.getUuid().equals(BossFragments.owner(item.getStack())), "El fragmento no queda ligado");
        ctx.assertTrue(BossFragments.drop(world, boss, player, 0.5F) == null, "Más del 20 %");
        ctx.assertTrue(BossFragments.drop(world, boss, boss, 0.1F) == null, "Sin jugador no hay fragmento");
        BossBarSupport.weaken(boss);
        ctx.assertTrue(BossFragments.drop(world, boss, player, 0.1F) == null, "Un jefe debilitado no suelta fragmento");
        ItemStack stack = item.getStack().copy();
        item.discard();
        other.getInventory().setStack(0, stack);
        stack.getItem().inventoryTick(stack, world, other, 0, false);
        ctx.assertTrue(stack.isEmpty(), "Otro jugador puede guardar el fragmento");
        ctx.assertTrue(world.getRecipeManager().get(id("ultimate_chestplate")).isPresent(), "Falta la receta");
        for (Item piece : BossFragments.ULTIMATE_ARMOR) player.equipStack(((ArmorItem) piece).getSlotType(), new ItemStack(piece));
        ctx.assertTrue(BossFragments.wearsFullSet(player), "No detecta la armadura definitiva");
        boss.discard();
        world.getEntitiesByClass(ItemEntity.class, boss.getBoundingBox().expand(8), e -> true).forEach(Entity::discard);
        removePlayer(ctx, player);
        removePlayer(ctx, other);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void finalBossHasFivePhasesAndShield(TestContext ctx) {
        ServerWorld world = ctx.getWorld();
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        player.setStackInHand(Hand.MAIN_HAND, new ItemStack(FinalBoss.REALM_SIGIL));
        FinalBoss.REALM_SIGIL.use(world, player, Hand.MAIN_HAND);
        ctx.assertTrue(player.getMainHandStack().isOf(FinalBoss.REALM_SIGIL), "El sello funciona sin la armadura definitiva");
        for (Item piece : BossFragments.ULTIMATE_ARMOR) player.equipStack(((ArmorItem) piece).getSlotType(), new ItemStack(piece));
        FinalBoss.REALM_SIGIL.use(world, player, Hand.MAIN_HAND);
        ctx.assertTrue(player.getMainHandStack().isEmpty(), "El sello no se gasta con la armadura puesta");
        var boss = world.getEntitiesByType(FinalBoss.REALM_DEVOURER, player.getBoundingBox().expand(12), e -> true);
        ctx.assertTrue(boss.size() == 1, "El sello no invoca al Devorador");
        var devourer = boss.get(0);
        ctx.assertTrue(devourer.phase() == 0 && FinalBoss.summonCount(0) == 4 && FinalBoss.summonCount(4) == 12,
                "Fases: 4 + 2 jefes por fase");
        int spawned = devourer.startPhase(world, 0);
        ctx.assertTrue(spawned == 4 && devourer.shielded(), "No invocó 4 jefes o no tiene escudo");
        float health = devourer.getHealth();
        devourer.damage(world.getDamageSources().playerAttack(player), 50F);
        ctx.assertTrue(devourer.getHealth() == health, "El escudo no protege");
        for (var id : List.copyOf(devourer.minions())) {
            var minion = world.getEntity(id);
            ctx.assertTrue(minion != null && minion.getCommandTags().contains(BossBarSupport.WEAKENED), "Jefe invocado sin debilitar");
            minion.discard();
        }
        ctx.assertTrue(!devourer.shielded(), "El escudo sigue sin jefes");
        devourer.setHealth(devourer.getMaxHealth() * 0.1F);
        ctx.assertTrue(devourer.phase() == 4, "No llega a la quinta fase");
        devourer.discard();
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void finalBossHasFifteenVariedAttacks(TestContext ctx) {
        ServerWorld world = ctx.getWorld();
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        player.getAbilities().invulnerable = true;
        var boss = FinalBoss.REALM_DEVOURER.create(world);
        Vec3d at = ctx.getAbsolute(new Vec3d(4, 2, 4));
        boss.refreshPositionAndAngles(at.x, at.y, at.z, 0, 0);
        var attacks = FinalBoss.Attack.values();
        ctx.assertTrue(attacks.length == 15, "No hay 15 ataques");
        for (int phase = 0; phase < 5; phase++) {
            ctx.assertTrue(FinalBoss.Attack.unlocked(phase).size() == 3 * (phase + 1), "Cada fase debe sumar 3 ataques");
        }
        for (var attack : attacks) {
            if (attack == FinalBoss.Attack.DEVOUR) {
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 200, 1));
            }
            boss.perform(world, attack, player);
            switch (attack) {
                case VOID_CHAINS -> ctx.assertTrue(player.hasStatusEffect(StatusEffects.SLOWNESS), "Las cadenas no ralentizan");
                case DARK_ECHO -> ctx.assertTrue(player.hasStatusEffect(StatusEffects.DARKNESS), "El eco no oscurece");
                case FROST_LANCES -> ctx.assertTrue(player.getFrozenTicks() > 0, "Las lanzas no congelan");
                case ABYSSAL_TIDE -> ctx.assertTrue(player.hasStatusEffect(StatusEffects.MINING_FATIGUE), "La marea no cansa");
                case DEVOUR -> ctx.assertTrue(!player.hasStatusEffect(StatusEffects.SPEED), "Devorar no roba los efectos buenos");
                default -> {}
            }
        }
        boss.begin(world, FinalBoss.Attack.SINGULARITY);
        ctx.assertTrue(boss.pending() == FinalBoss.Attack.SINGULARITY, "El ataque no se carga antes de lanzarse");
        boss.discard();
        world.getEntitiesByClass(Entity.class, player.getBoundingBox().expand(24), e -> e instanceof LightningEntity
                || e instanceof DragonFireballEntity).forEach(Entity::discard);
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void artifactsLevelUpAndScaleWithRarity(TestContext ctx) {
        ServerWorld world = ctx.getWorld();
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        var gauntlet = Trinkets.ITEMS.stream().filter(t -> t.spec.power() == Trinkets.Power.STRENGTH).findFirst().orElseThrow();
        ItemStack stack = new ItemStack(gauntlet);
        int base = ArtifactItem.health(stack);
        // nivel por frascos de experiencia
        ItemStack bottles = new ItemStack(Items.EXPERIENCE_BOTTLE, 2);
        ctx.assertTrue(gauntlet.onClicked(stack, bottles, null, ClickType.RIGHT, player, StackReference.EMPTY)
                && bottles.getCount() == 1 && ArtifactItem.xp(stack) == ArtifactItem.BOTTLE_XP, "El frasco no da experiencia");
        // nivel por matar con él puesto
        int slot = IntStream.range(0, ArtifactSlot.LAYOUT.length)
                .filter(i -> ArtifactInventory.fits(i, stack)).findFirst().orElseThrow();
        Artifacts.inventory(player).setStack(slot, stack);
        var boss = RealmBosses.ECHO_GUARDIAN.create(world);
        ctx.assertTrue(Artifacts.onKill(player, boss) == 1 && ArtifactItem.level(stack) == 1, "Matar no sube el nivel");
        ArtifactItem.addXp(stack, 100000);
        ctx.assertTrue(ArtifactItem.level(stack) == ArtifactItem.MAX_LEVEL, "No llega al nivel máximo");
        ctx.assertTrue(ArtifactItem.health(stack) > base, "El nivel no sube la vida");
        // el poder de la baratija crece con nivel y rareza
        stack.set(CraftRarity.COMPONENT, CraftRarity.MYTHIC.ordinal());
        Trinkets.apply(player);
        var mod = player.getAttributeInstance(EntityAttributes.GENERIC_ATTACK_DAMAGE)
                .getModifier(id("trinket_strength"));
        ctx.assertTrue(mod != null && Math.abs(mod.value() - 3 * ArtifactItem.power(stack)) < 1e-4 && mod.value() > 3, "La baratija no escala");
        ctx.assertTrue(RelicItem.bonusAmplifier(stack) == 2, "La reliquia no sube su efecto");
        // los artefactos del botín salen con rareza
        ItemStack loot = new ItemStack(gauntlet);
        CraftRarity.rollLoot(loot, world.random);
        ctx.assertTrue(loot.contains(CraftRarity.COMPONENT), "El artefacto del botín no tiene rareza");
        Artifacts.inventory(player).clear();
        Trinkets.apply(player);
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void newChaptersHaveQuests(TestContext ctx) {
        for (Quest.Chapter chapter : List.of(Quest.Chapter.EXPLORATION, Quest.Chapter.INVENTIONS)) {
            ctx.assertTrue(Quests.ALL.stream().filter(q -> q.chapter() == chapter).count() >= 6, "Capítulo con pocas misiones: " + chapter);
        }
        ctx.assertTrue(Quests.ALL.stream().filter(q -> q.type() == Quest.Type.EXPLORE).count() == 69, "Una misión por estructura nueva");
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        ctx.assertTrue(!QuestManager.insideStructure(player, id("stone_ruin")), "Fuera de cualquier estructura");
        removePlayer(ctx, player);
        ctx.complete();
    }

    // ------------------------------------------------------------------ recursos (lo visual sin abrir el juego)

    private static Path res(String path) {
        return FabricLoader.getInstance().getModContainer(DragonRealmMod.MOD_ID).orElseThrow()
                .findPath(path).orElse(null);
    }

    private static void uniqueParts(String rig, JsonArray parts, List<String> errors) {
        if (parts == null) return;
        Set<String> seen = new HashSet<>();
        for (var e : parts) {
            var part = e.getAsJsonObject();
            if (!seen.add(part.get("name").getAsString())) errors.add("rig " + rig + " con partes repetidas: " + part.get("name").getAsString());
            uniqueParts(rig, part.getAsJsonArray("children"), errors);
        }
    }

    private static boolean exists(String path) {
        return res(path) != null;
    }

    private static List<Path> files(String dir, String ext) {
        Path root = res(dir);
        if (root == null) return List.of();
        try (var walk = Files.walk(root)) {
            return walk.filter(p -> p.toString().endsWith(ext)).toList();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private static JsonObject json(Path path) {
        try {
            return JsonParser.parseString(Files.readString(path)).getAsJsonObject();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    /** Recoge cada texto "mimod:..." bajo la clave dada (texturas, padres, modelos), a cualquier profundidad. */
    private static void collect(JsonElement e, String key, String parentKey, Set<String> out) {
        if (e.isJsonObject()) {
            for (var entry : e.getAsJsonObject().entrySet()) collect(entry.getValue(), key, entry.getKey(), out);
        } else if (e.isJsonArray()) {
            for (var child : e.getAsJsonArray()) collect(child, key, parentKey, out);
        } else if (e.isJsonPrimitive() && key.equals(parentKey) && e.getAsString().startsWith(DragonRealmMod.MOD_ID + ":")) {
            out.add(e.getAsString().substring(DragonRealmMod.MOD_ID.length() + 1));
        }
    }

    /**
     * Revisa lo que solo se ve en el cliente: cada objeto, bloque y criatura tiene modelo y texturas que existen
     * (nada de cubos morados), cada nombre tiene su traducción, y cada receta y botín se carga sin errores.
     */
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void assetsAndTranslationsAreComplete(TestContext ctx) {
        List<String> errors = new ArrayList<>();
        String a = "assets/mimod/";
        JsonObject lang = json(res(a + "lang/en_us.json"));
        Consumer<String> translated = key -> {
            if (!lang.has(key)) errors.add("falta traducción: " + key);
        };

        Set<String> models = new TreeSet<>();
        for (Item item : Registries.ITEM) {
            Identifier id = Registries.ITEM.getId(item);
            if (!id.getNamespace().equals(DragonRealmMod.MOD_ID)) continue;
            models.add("item/" + id.getPath());
            translated.accept(item.getTranslationKey());
        }
        for (Block block : Registries.BLOCK) {
            Identifier id = Registries.BLOCK.getId(block);
            if (id.getNamespace().equals(DragonRealmMod.MOD_ID) && !exists(a + "blockstates/" + id.getPath() + ".json")) {
                DefaultModels.variants(block).forEach(v -> models.add(v.model()));
            }
        }
        for (EntityType<?> type : Registries.ENTITY_TYPE) {
            Identifier id = Registries.ENTITY_TYPE.getId(type);
            if (!id.getNamespace().equals(DragonRealmMod.MOD_ID)) continue;
            translated.accept(type.getTranslationKey());
            String name = id.getPath();
            if (name.startsWith("mini_") || name.equals("abyssal_dragon") || name.equals("dragon_pet") || name.equals("void_guardian") || name.equals("seat") || name.equals("creature_part") || name.equals("village_guard")) continue; // renderizadores propios o vanilla
            Path rig = res(a + "rigs/" + name + ".json");
            if (rig == null) {
                errors.add("criatura sin modelo (rig): " + id);
                continue;
            }
            if (!exists(a + "textures/entity/" + name + ".png")) errors.add("criatura sin textura: " + id);
            if (json(rig).get("glow").getAsBoolean() && !exists(a + "textures/entity/" + name + "_glow.png")) {
                errors.add("criatura sin textura brillante: " + id);
            }
        }
        for (EntityType<?> type : List.of(ModEntities.MINE_WORM, ModEntities.CYCLOPS)) {
            for (var variant : DimensionVariant.values()) {
                if (variant == DimensionVariant.OVERWORLD) continue; // usa la textura de base
                String tex = "textures/entity/" + Registries.ENTITY_TYPE.getId(type).getPath() + "_" + variant.id() + ".png";
                if (!exists(a + tex)) errors.add("falta variante: " + tex);
            }
        }
        for (var ore : CorruptedGolemEntity.ORES) {
            if (ore != CorruptedGolemEntity.ORES.getFirst() && !exists(a + "textures/entity/corrupted_golem_" + ore.id + ".png")) errors.add("falta variante del gólem corrupto: " + ore.id);
        }
        for (var ability : SwordAbilities.Ability.values()) {
            translated.accept("ability.mimod." + ability.name().toLowerCase());
            translated.accept("ability.mimod." + ability.name().toLowerCase() + ".desc");
        }
        for (var effect : Registries.STATUS_EFFECT) {
            if (Registries.STATUS_EFFECT.getId(effect).getNamespace().equals(DragonRealmMod.MOD_ID)) translated.accept(effect.getTranslationKey());
        }
        var registries = ctx.getWorld().getRegistryManager();
        registries.get(RegistryKeys.BIOME).getKeys().stream().map(RegistryKey::getValue)
                .filter(id -> id.getNamespace().equals(DragonRealmMod.MOD_ID))
                .forEach(id -> translated.accept("biome.mimod." + id.getPath()));
        var enchantments = registries.get(RegistryKeys.ENCHANTMENT);
        for (var enchantment : enchantments) {
            if (enchantments.getId(enchantment).getNamespace().equals(DragonRealmMod.MOD_ID)
                    && enchantment.description().getContent() instanceof TranslatableTextContent t) translated.accept(t.getKey());
        }

        // Modelos y blockstates: cada textura, padre o modelo "mimod:..." existe (en un archivo o deducido por DefaultModels).
        for (var state : files(a + "blockstates", ".json")) collect(json(state), "model", "", models);
        Path root = res(a + "models");
        for (var file : files(a + "models", ".json")) models.add(root.relativize(file).toString().replace('\\', '/').replace(".json", ""));
        for (var pending = new ArrayDeque<>(models); !pending.isEmpty(); ) {
            String name = pending.poll();
            Path file = res(a + "models/" + name + ".json");
            String inferred = file == null ? DefaultModels.model(name, p -> exists(a + p)) : null;
            if (file == null && inferred == null) {
                errors.add("falta modelo " + name);
                continue;
            }
            JsonObject model = file == null ? JsonParser.parseString(inferred).getAsJsonObject() : json(file);
            Set<String> textures = new TreeSet<>(), parents = new TreeSet<>();
            if (model.has("textures")) model.getAsJsonObject("textures").entrySet().forEach(t -> collect(t.getValue(), t.getKey(), t.getKey(), textures));
            collect(model, "parent", "", parents);
            textures.forEach(t -> { if (!exists(a + "textures/" + t + ".png")) errors.add(name + ": falta textura " + t); });
            parents.forEach(p -> { if (models.add(p)) pending.add(p); });
        }

        // Recetas y botines: un archivo que no carga (objeto mal escrito, formato viejo) no rompe la compilación.
        var server = ctx.getWorld().getServer();
        Set<Identifier> recipes = new HashSet<>();
        server.getRecipeManager().keys().forEach(recipes::add);
        for (var file : files("data/mimod/recipe", ".json")) {
            Identifier id = id(file.getFileName().toString().replace(".json", ""));
            if (!recipes.contains(id)) errors.add("receta que no carga: " + id);
        }
        for (String ns : List.of(DragonRealmMod.MOD_ID, "minecraft")) {
            Path tables = res("data/" + ns + "/loot_table");
            for (var file : files("data/" + ns + "/loot_table", ".json")) {
                String path = tables.relativize(file).toString().replace('\\', '/').replace(".json", "");
                var key = RegistryKey.of(RegistryKeys.LOOT_TABLE, Identifier.of(ns, path));
                if (server.getReloadableRegistries().getLootTable(key) == LootTable.EMPTY
                        && !json(file).getAsJsonArray("pools").isEmpty()) {
                    errors.add("botín que no carga: " + key.getValue());
                }
            }
        }

        // Partes con el mismo nombre se pisan en el modelo (el dragón perdía dos patas).
        for (var rig : files(a + "rigs", ".json")) uniqueParts(rig.getFileName().toString(), json(rig).getAsJsonArray("parts"), errors);
        if (!errors.isEmpty()) throw new AssertionError(errors.size() + " problemas:\n" + String.join("\n", errors));
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void playerClassesHavePassivesCooldownsAndAbilities(TestContext ctx) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) ctx.setBlockState(x, 1, z, Blocks.STONE);
        var player = survivalPlayer(ctx, 2.0);
        ctx.assertTrue(Classes.choose(player, Classes.PlayerClass.WARRIOR), "la primera clase es gratis");
        ctx.assertTrue(player.getMaxHealth() == 26F, "el guerrero tiene +3 corazones: " + player.getMaxHealth());
        ctx.assertFalse(Classes.use(player, 1), "la 2.ª habilidad está bloqueada a nivel 0");
        player.setExperienceLevel(30);
        ctx.assertTrue(Classes.use(player, 1), "grito de guerra");
        ctx.assertTrue(player.hasStatusEffect(StatusEffects.STRENGTH), "el grito da fuerza");
        ctx.assertFalse(Classes.use(player, 1), "en espera no se repite");
        ctx.assertTrue(Classes.remaining(player, 1) > 0, "queda tiempo de espera");
        var pig = ctx.spawnEntity(EntityType.PIG, 2, 2, 2);
        ctx.assertTrue(Classes.whirlwind(player) >= 1 && pig.getHealth() < pig.getMaxHealth(), "el torbellino golpea al cerdo");

        ctx.assertTrue(Classes.choose(player, Classes.PlayerClass.MAGE), "cambia a mago");
        ctx.assertTrue(player.experienceLevel == 30 - Classes.CHANGE_COST, "cambiar cuesta niveles");
        ctx.assertTrue(player.getMaxHealth() == 20F, "pierde la pasiva del guerrero");
        ctx.assertTrue(Classes.cooldown(Classes.PlayerClass.MAGE, 0) < Classes.COOLDOWN[0], "el mago espera menos");
        ctx.assertTrue(Classes.use(player, 1) && player.getAbsorptionAmount() > 0, "escudo arcano");

        ctx.assertTrue(Classes.choose(player, Classes.PlayerClass.ROGUE), "cambia a pícaro");
        ctx.assertTrue(Classes.use(player, 0) && player.hasStatusEffect(StatusEffects.INVISIBILITY), "sigilo vuelve invisible");
        ctx.assertTrue(Classes.smokeBomb(player) >= 1
                && pig.hasStatusEffect(StatusEffects.BLINDNESS), "la bomba de humo ciega");
        player.setExperienceLevel(2);
        ctx.assertFalse(Classes.choose(player, Classes.PlayerClass.ARCHER), "sin niveles no se cambia");
        ctx.assertTrue(Classes.get(player) == Classes.PlayerClass.ROGUE, "sigue siendo pícaro");
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void magicHasManaStaffsAndSpellBooks(TestContext ctx) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) ctx.setBlockState(x, 1, z, Blocks.STONE);
        var player = survivalPlayer(ctx, 2.0);
        ItemStack staff = new ItemStack(Magic.WOODEN_STAFF);
        player.setStackInHand(Hand.MAIN_HAND, staff);
        ctx.assertFalse(Magic.cast(player, staff), "sin hechizos no se lanza nada");
        ItemStack book = new ItemStack(Magic.BOOKS.get(Magic.Spell.FROST_NOVA));
        book.use(ctx.getWorld(), player, Hand.OFF_HAND);
        player.setStackInHand(Hand.OFF_HAND, book);
        ctx.assertTrue(Magic.learn(player, Magic.Spell.HEAL), "aprende curar");
        ctx.assertFalse(Magic.learn(player, Magic.Spell.HEAL), "no aprende dos veces");
        ctx.assertTrue(Magic.known(player).contains(Magic.Spell.FROST_NOVA), "el libro enseña la nova");
        ctx.assertTrue(Magic.selected(player) == Magic.Spell.FROST_NOVA, "el primero queda elegido");
        ctx.assertTrue(Magic.cycle(player) == Magic.Spell.HEAL
                && Magic.cycle(player) == Magic.Spell.FROST_NOVA, "B pasa al siguiente");
        int max = Magic.maxMana(player);
        ctx.assertTrue(Magic.mana(player) == max && max >= 50, "empieza con el maná lleno: " + max);
        var pig = ctx.spawnEntity(EntityType.PIG, 2, 2, 2);
        ctx.assertTrue(Magic.cast(player, staff), "lanza la nova");
        ctx.assertTrue(Magic.mana(player) == max - Magic.Spell.FROST_NOVA.cost, "gasta maná");
        ctx.assertTrue(pig.hasStatusEffect(StatusEffects.SLOWNESS) && pig.getHealth() < pig.getMaxHealth(), "la nova congela al cerdo");
        ctx.assertFalse(Magic.cast(player, staff), "el báculo está en espera");
        Magic.setMana(player, 0);
        player.getItemCooldownManager().remove(Magic.WOODEN_STAFF);
        ctx.assertFalse(Magic.cast(player, staff), "sin maná no se lanza");
        // más poder con mejor báculo y con el mago
        Classes.choose(player, Classes.PlayerClass.MAGE);
        ctx.assertTrue(Magic.maxMana(player) == max + 50, "el mago tiene más maná");
        ctx.assertTrue(Magic.DRAGON_STAFF.power > Magic.WOODEN_STAFF.power
                && WeaponUpgrade.upgradable(new ItemStack(Magic.DRAGON_STAFF)), "el báculo de dragón es mejor y se forja");
        player.setHealth(10F);
        Magic.perform(player, Magic.Spell.HEAL, 1F);
        ctx.assertTrue(player.getHealth() >= 16F, "curar devuelve vida");
        Magic.perform(player, Magic.Spell.STONE_WALL, 1F);
        ctx.assertTrue(Magic.perform(player, Magic.Spell.SHADOW_WOLVES, 1F) == 2, "invoca dos lobos");
        // grimorio: 5 rangos × 6 escuelas, un divino y con él solo un alto de otros elementos
        ctx.assertTrue(Magic.Spell.values().length == 234, "234 hechizos");
        Function<Magic.Spell[], String> check = list -> Magic.problem(List.of(list));
        ctx.assertTrue(check.apply(new Magic.Spell[]{Magic.Spell.INFERNO, Magic.Spell.METEOR,
                Magic.Spell.BLIZZARD, Magic.Spell.HEAL, Magic.Spell.PUSH}) == null, "divino + 1 alto + bajos vale");
        ctx.assertTrue(check.apply(new Magic.Spell[]{Magic.Spell.INFERNO, Magic.Spell.BLIZZARD,
                Magic.Spell.CURSE}) != null, "dos altos de otros elementos no");
        ctx.assertTrue(check.apply(new Magic.Spell[]{Magic.Spell.INFERNO, Magic.Spell.STORM}) != null, "rey de otro elemento no");
        ctx.assertTrue(check.apply(new Magic.Spell[]{Magic.Spell.INFERNO, Magic.Spell.ECLIPSE}) != null, "dos divinos no");
        ctx.assertTrue(check.apply(new Magic.Spell[]{Magic.Spell.STORM, Magic.Spell.ICE_PRISON,
                Magic.Spell.BLIZZARD}) != null, "con reyes no entra un alto");
        ctx.assertTrue(check.apply(new Magic.Spell[]{Magic.Spell.STORM, Magic.Spell.ICE_PRISON,
                Magic.Spell.METEOR, Magic.Spell.FROST_NOVA, Magic.Spell.HEAL}) == null, "3 reyes + medio/bajo vale");
        ctx.assertTrue(check.apply(new Magic.Spell[]{Magic.Spell.STORM, Magic.Spell.ICE_PRISON,
                Magic.Spell.METEOR, Magic.Spell.SANCTUARY}) != null, "4 reyes no");
        Magic.learn(player, Magic.Spell.ECLIPSE);
        Magic.learn(player, Magic.Spell.ICE_PRISON);
        ctx.assertTrue(Magic.equipped(player).contains(Magic.Spell.ECLIPSE)
                && !Magic.equipped(player).contains(Magic.Spell.ICE_PRISON), "con el eclipse no entra un rey de hielo");
        ctx.assertTrue(Magic.equip(player, Magic.Spell.ECLIPSE, false)
                && Magic.equip(player, Magic.Spell.ICE_PRISON, true), "quitando el divino sí entra");
        int[] perTier = new int[5];
        for (var sp : Magic.Spell.values()) if (sp.school == Magic.School.FIRE) perTier[sp.tier.ordinal()]++;
        ctx.assertTrue(Arrays.equals(perTier, new int[]{15, 9, 7, 5, 3}), "por elemento: 15 bajos, 9 medios, 7 altos, 5 reyes, 3 divinos: " + Arrays.toString(perTier));
        var storm = Magic.Spell.STORM;
        var judgment = Magic.Spell.valueOf("LIGHTNING_JUDGMENT");
        var dominion = Magic.Spell.valueOf("LIGHTNING_DOMINION");
        ctx.assertTrue(check.apply(new Magic.Spell[]{storm, judgment, dominion}) != null, "3 reyes del mismo elemento no");
        ctx.assertTrue(check.apply(new Magic.Spell[]{storm, judgment, Magic.Spell.METEOR}) == null, "2 del mismo + 1 de otro sí");
        Magic.perform(player, Magic.Spell.valueOf("FIRE_AVATAR"), 1F);
        ctx.assertTrue(player.hasStatusEffect(StatusEffects.FIRE_RESISTANCE), "avatar de fuego da resistencia al fuego");
        Magic.perform(player, Magic.Spell.STONE_SKIN, 1F);
        ctx.assertTrue(player.hasStatusEffect(StatusEffects.RESISTANCE), "piel de piedra da resistencia");
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void dimensionEventsAndGreatWorm(TestContext ctx) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) ctx.setBlockState(x, 1, z, Blocks.STONE);
        var player = survivalPlayer(ctx, 2.0);
        var world = ctx.getWorld();
        // cada dimensión del mod (y Nether/End) tiene eventos
        for (String dim : List.of("overworld", "the_nether", "the_end", "void_lands", "dragon_realm", "sculk_abyss", "sky_realm", "sea_abyss"))
            ctx.assertFalse(DimensionEvents.Event.of(dim).isEmpty(), "sin eventos en " + dim);
        ctx.assertTrue(DimensionEvents.spawnHorde(world, player, DimensionEvents.Event.SOUL_HUNT, 3, 6) == 3, "la horda saca criaturas");
        int drops = 0;
        for (int i = 0; i < 20; i++) drops += DimensionEvents.tickPlayer(world, player, DimensionEvents.Event.STARFALL);
        ctx.assertTrue(drops > 0 && player.hasStatusEffect(StatusEffects.SLOW_FALLING), "la lluvia de estrellas trae objetos");
        player.getInventory().clear();
        DimensionEvents.start(world, DimensionEvents.Event.CRYSTAL_RAIN);
        ctx.assertTrue(DimensionEvents.active(world) == DimensionEvents.Event.CRYSTAL_RAIN, "evento activo");
        DimensionEvents.credit(player);
        DimensionEvents.stop(world);
        ctx.assertTrue(DimensionEvents.active(world) == null && !player.getInventory().isEmpty(), "al acabar da botín a quien luchó");
        // gusano colosal
        ctx.assertTrue(DimensionEvents.choices("overworld", 0).isEmpty() && DimensionEvents.choices("overworld", 1).contains(DimensionEvents.Event.TREMORS),
                "el gusano colosal no sale al empezar la partida");
        var young = DimensionEvents.spawnWorm(world, player, 1);
        ctx.assertTrue(young != null && young.getMaxHealth() == 130F, "los primeros días el gusano colosal sale debilitado");
        young.discard();
        var worm = DimensionEvents.spawnWorm(world, player, 3);
        ctx.assertTrue(worm != null && worm.getMaxHealth() == 260F, "gusano colosal con 260 de vida");
        worm.burrow();
        ctx.assertTrue(worm.isBurrowed() && worm.isInvisible() && worm.isInvulnerable(), "se entierra");
        ctx.assertTrue(worm.emerge(world, player) == 1 && player.getVelocity().y > 0.5 && !worm.isInvisible(), "sale bajo el jugador y lo lanza");
        ctx.assertTrue(worm.spit(world, player) != null, "escupe ácido");
        worm.discard();
        removePlayer(ctx, player);
        ctx.complete();
    }

    /** Pone una máquina de procesado, mete entrada y combustible, y la hace funcionar hasta acabar. */
    private static ItemStack runMachine(TestContext ctx, Processing.Process process, ItemStack input, ItemStack gas, int upgrades) {
        BlockPos rel = new BlockPos(1 + process.ordinal(), 1, 1);
        ctx.setBlockState(rel, Processing.BLOCKS.get(process).getDefaultState());
        BlockPos pos = ctx.getAbsolutePos(rel);
        var be = (Processing.MachineEntity) ctx.getWorld().getBlockEntity(pos);
        be.setStack(Processing.MachineEntity.INPUT, input);
        be.setStack(Processing.MachineEntity.FUEL, new ItemStack(Items.COAL, 8));
        be.setStack(Processing.MachineEntity.GAS, gas);
        if (upgrades > 0) be.setStack(Processing.MachineEntity.UPGRADE, new ItemStack(Processing.SPEED_UPGRADE, upgrades));
        for (int i = 0; i < 1000; i++)
            Processing.MachineEntity.tick(ctx.getWorld(), pos, ctx.getWorld().getBlockState(pos), be);
        return be.getStack(Processing.MachineEntity.OUTPUT);
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void oreProcessingMachinesMultiplyOres(TestContext ctx) {
        var iron = Processing.Metal.IRON;
        ItemStack two = runMachine(ctx, Processing.Process.ENRICHMENT, new ItemStack(Items.RAW_IRON, 1), ItemStack.EMPTY, 0);
        ctx.assertTrue(two.isOf(Processing.DUST.get(iron)) && two.getCount() == 2, "enriquecer: 1 mena = 2 polvos, salió " + two);
        ItemStack none = runMachine(ctx, Processing.Process.PURIFICATION, new ItemStack(Items.RAW_IRON, 1), ItemStack.EMPTY, 0);
        ctx.assertTrue(none.isEmpty(), "sin oxígeno el purificador no funciona");
        ItemStack three = runMachine(ctx, Processing.Process.PURIFICATION, new ItemStack(Items.RAW_IRON, 1),
                new ItemStack(Processing.OXYGEN_CAPSULE), 0);
        ctx.assertTrue(three.isOf(Processing.CLUMP.get(iron)) && three.getCount() == 3, "purificar: 3 grumos, salió " + three);
        ItemStack four = runMachine(ctx, Processing.Process.INJECTION, new ItemStack(Items.RAW_GOLD, 1),
                new ItemStack(Processing.ACID_VIAL), 0);
        ctx.assertTrue(four.isOf(Processing.SHARD.get(Processing.Metal.GOLD)) && four.getCount() == 4, "inyectar: 4 esquirlas, salió " + four);
        ItemStack dirty = runMachine(ctx, Processing.Process.CRUSHING, new ItemStack(Processing.CLUMP.get(iron), 3), ItemStack.EMPTY, 2);
        ctx.assertTrue(dirty.isOf(Processing.DIRTY_DUST.get(iron)) && dirty.getCount() == 3, "triturar grumos: polvo sucio, salió " + dirty);
        ctx.assertTrue(Processing.Process.ENRICHMENT.result(Processing.DIRTY_DUST.get(iron).asItem())
                .isOf(Processing.DUST.get(iron)), "el polvo sucio se enriquece");
        var be = (Processing.MachineEntity) ctx.getWorld().getBlockEntity(ctx.getAbsolutePos(new BlockPos(1 + Processing.Process.CRUSHING.ordinal(), 1, 1)));
        ctx.assertTrue(be.processTime() == Processing.BASE_TIME / 3, "2 mejoras = 3 veces más rápido");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void strangeCavesHaveBiomesResourcesAndMount(TestContext ctx) {
        ServerWorld world = ctx.getWorld();
        var biomes = world.getRegistryManager().get(RegistryKeys.BIOME);
        var placed = new HashSet<RegistryKey<Biome>>();
        world.getRegistryManager().get(RegistryKeys.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST).get(MultiNoiseBiomeSourceParameterLists.OVERWORLD)
                .getEntries().getEntries().forEach(p -> placed.add(p.getSecond().getKey().orElseThrow()));
        for (var cave : StrangeCaves.ALL) {
            ctx.assertTrue(biomes.contains(cave) && placed.contains(cave), "No se genera " + cave.getValue());
            ctx.assertTrue(biomes.getEntry(cave).orElseThrow().isIn(BiomeTags.IS_OVERWORLD), "Falta la etiqueta de " + cave.getValue());
        }
        // Un ciclo en el orden de los rasgos cerraría el juego al generar el mundo
        PlacedFeatureIndexer.collectIndexedFeatures(List.copyOf(placed),
                key -> biomes.getEntry(key).orElseThrow().value().getGenerationSettings().getFeatures(), false);
        for (BlockPos p : BlockPos.iterate(0, 1, 0, 6, 6, 6)) ctx.setBlockState(p, p.getY() == 1 ? Blocks.STONE : Blocks.AIR);
        var config = new StrangeCaves.PatchConfig(StrangeCaves.TOXIC_ROCK.getDefaultState(),
                StrangeCaves.TOXIC_ORE.getDefaultState(), List.of());
        int changed = StrangeCaves.patch(world, ctx.getAbsolutePos(new BlockPos(3, 2, 3)), world.getRandom(), config, 3);
        ctx.assertTrue(changed >= 9, "La cueva no cambia la piedra: " + changed);
        var pig = ctx.spawnEntity(EntityType.PIG, 3, 2, 3);
        BlockPos floor = ctx.getAbsolutePos(new BlockPos(3, 1, 3));
        StrangeCaves.TOXIC_ROCK.onSteppedOn(world, floor, StrangeCaves.TOXIC_ROCK.getDefaultState(), pig);
        ctx.assertTrue(pig.hasStatusEffect(StatusEffects.POISON), "La roca tóxica no envenena");
        pig.discard();
        var player = ctx.createMockPlayer(GameMode.SURVIVAL);
        player.refreshPositionAndAngles(ctx.getAbsolute(new Vec3d(1.5, 2, 3.5)), 0, 0);
        var item = ctx.spawnItem(Items.IRON_INGOT, 5.5F, 2, 3.5F);
        StrangeCaves.pulse(world, player, false);
        ctx.assertTrue(item.getVelocity().x < 0, "El guantelete no atrae");
        StrangeCaves.pulse(world, player, true);
        ctx.assertTrue(item.getVelocity().x > 0, "El guantelete no empuja");
        item.discard();
        var raptor = ctx.spawnEntity(Mounts.RAPTOR, new BlockPos(3, 2, 3));
        ctx.assertTrue(raptor.kind().rideable() && raptor.canJump(), "El raptor no se puede montar");
        raptor.discard();
        ctx.complete();
    }

    /** La vid duerme en invierno, trepa y se vendimia; el barril envejece la bebida, más deprisa en otoño y en bodega, y pasarse marea. */
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void vineyardsGrowBySeasonAndBarrelsAgeDrinks(TestContext ctx) {
        ServerWorld world = ctx.getWorld();
        long time = world.getTimeOfDay();
        BlockPos dirt = ctx.getAbsolutePos(new BlockPos(2, 1, 2)), low = dirt.up(), high = low.up(), cask = ctx.getAbsolutePos(new BlockPos(5, 2, 5));
        var grape = Winery.TrellisBlock.GRAPE;
        var age = Winery.TrellisBlock.AGE;
        var player = ctx.createMockPlayer(GameMode.SURVIVAL);
        try {
            world.setBlockState(dirt, Blocks.DIRT.getDefaultState());
            world.setBlockState(low, Winery.TRELLIS.getDefaultState());
            world.setBlockState(high, Winery.TRELLIS.getDefaultState());
            var grapes = new ItemStack(Winery.RED_GRAPES, 2);
            player.setStackInHand(Hand.MAIN_HAND, grapes);
            for (BlockPos p : List.of(high, low)) world.getBlockState(p).onUseWithItem(grapes, world, player, Hand.MAIN_HAND,
                    new BlockHitResult(p.toCenterPos(), Direction.NORTH, p, false));
            ctx.assertTrue(grapes.getCount() == 1 && world.getBlockState(high).get(grape) == Winery.Grape.NONE
                    && world.getBlockState(low).get(grape) == Winery.Grape.RED, "La vid solo se planta sobre tierra");
            ctx.assertTrue(!Winery.TrellisBlock.advance(world.getBlockState(low), world, low, Seasons.Season.WINTER), "La vid crece en invierno");
            for (int i = 0; i < 4; i++) Winery.TrellisBlock.advance(world.getBlockState(low), world, low, Seasons.Season.SPRING);
            ctx.assertTrue(world.getBlockState(low).get(age) == 2, "Las uvas maduran en primavera");
            ctx.assertTrue(world.getBlockState(high).get(grape) == Winery.Grape.RED, "La vid no trepa");
            Winery.TrellisBlock.advance(world.getBlockState(low), world, low, Seasons.Season.SUMMER);
            ctx.assertTrue(world.getBlockState(low).get(age) == 3, "Las uvas no maduran en verano");
            Seasons.skipTo(world, Seasons.Season.AUTUMN);
            ctx.assertTrue(Winery.TrellisBlock.pick(world, low, world.getBlockState(low)) >= 4 && world.getBlockState(low).get(age) == 1, "Vendimia de otoño");

            world.setBlockState(cask, Winery.BARREL.getDefaultState());
            world.setBlockState(cask.up(), Blocks.STONE.getDefaultState());
            var barrel = (Winery.BarrelEntity) world.getBlockEntity(cask);
            ctx.assertTrue(!barrel.add(Items.SUGAR) && !barrel.add(Items.DIAMOND), "El barril acepta lo que no debe");
            for (int i = 0; i < 4; i++) ctx.assertTrue(barrel.add(Winery.RED_GRAPES), "No entra la uva " + i);
            ctx.assertTrue(!barrel.add(Winery.RED_GRAPES) && barrel.add(Items.SUGAR) && barrel.sealed()
                    && world.getBlockState(cask).get(Winery.BarrelBlock.SEALED) && barrel.speed >= 1.25F, "El barril no se cierra: " + barrel.speed);
            ctx.assertTrue(barrel.pour().isEmpty(), "Sale vino sin fermentar");
            barrel.speed = 1F;
            world.setTimeOfDay(barrel.sealedAt + 7 * 24000L);
            var copy = new Winery.BarrelEntity(cask, world.getBlockState(cask));
            copy.read(barrel.createNbt(world.getRegistryManager()), world.getRegistryManager());
            ctx.assertTrue(copy.brew == barrel.brew && copy.servings == 4 && copy.sealedAt == barrel.sealedAt, "El barril no se guarda");
            ItemStack wine = barrel.pour();
            ctx.assertTrue(wine.isOf(Winery.Brew.RED_WINE.drink) && wine.getOrDefault(Winery.VINTAGE, 0) == 2, "A los 7 días no es reserva");
            for (int i = 0; i < 3; i++) ctx.assertTrue(!barrel.pour().isEmpty(), "Faltan botellas");
            ctx.assertTrue(!barrel.sealed() && barrel.pour().isEmpty() && !world.getBlockState(cask).get(Winery.BarrelBlock.SEALED), "El barril no se vacía");
            for (int i = 1; i <= 4; i++) {
                ItemStack rest = wine.copy().finishUsing(world, player);
                ctx.assertTrue(rest.isOf(Items.GLASS_BOTTLE), "No devuelve la botella");
                ctx.assertTrue(player.hasStatusEffect(StatusEffects.NAUSEA) == (i > Winery.LIMIT), "Mareo en la copa " + i);
            }
            ctx.assertTrue(player.getStatusEffect(StatusEffects.STRENGTH).getAmplifier() == 1, "La reserva no da fuerza II");
            for (var brew : Winery.Brew.values()) ctx.assertTrue(Winery.Brew.of(brew.base()) == brew, "Ingrediente repetido: " + brew);
        } finally {
            world.setTimeOfDay(time);
        }
        ctx.complete();
    }

    /** Los barcos flotan y avanzan, las aeronaves suben con carbón y bajan sin él, y la bodega se guarda y cae al romperlas. */
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void vesselsFloatFlyAndCarryCargo(TestContext ctx) {
        ServerWorld world = ctx.getWorld();
        for (BlockPos p : BlockPos.iterate(0, 1, 0, 7, 7, 7)) {
            boolean wall = p.getX() == 0 || p.getX() == 7 || p.getZ() == 0 || p.getZ() == 7 || p.getY() == 1;
            ctx.setBlockState(p, p.getY() > 3 ? Blocks.AIR : wall ? Blocks.GLASS : Blocks.WATER);
        }
        double surface = ctx.getAbsolutePos(new BlockPos(0, 3, 0)).getY() + 0.89;
        var center = ctx.getAbsolute(new Vec3d(4, 4, 3));
        for (var kind : Vessels.Kind.values()) {
            var vessel = Vessels.TYPES.get(kind).create(world);
            ctx.assertTrue(vessel.kind() == kind && vessel.size() == kind.cols * kind.rows && vessel.hasNoGravity() == kind.flies, "Nave mal creada: " + kind);
            for (int i = 0; i < kind.seats; i++) ctx.assertTrue(EntityType.PIG.create(world).startRiding(vessel, true), "Falta sitio en " + kind);
            ctx.assertTrue(!EntityType.PIG.create(world).startRiding(vessel), "Cabe de más en " + kind);
            vessel.removeAllPassengers();
        }
        var sloop = Vessels.ITEMS.get(Vessels.Kind.SLOOP).place(world, center, 0);
        ctx.assertTrue(sloop != null, "La balandra no cabe");
        for (int i = 0; i < 80; i++) sloop.drive(0, 0, 0, false);
        ctx.assertTrue(Math.abs(surface - sloop.getY() - 0.5) < 0.25, "La balandra no flota: " + (surface - sloop.getY()));
        double z = sloop.getZ();
        for (int i = 0; i < 8; i++) sloop.drive(1, 0, 0, true);
        ctx.assertTrue(sloop.getZ() > z + 0.4, "La balandra no avanza: " + (sloop.getZ() - z));
        sloop.drive(0, 1, 0, true);
        ctx.assertTrue(sloop.getYaw() < 0, "A no gira a la izquierda");

        var player = ctx.createMockPlayer(GameMode.SURVIVAL);
        player.refreshPositionAndAngles(sloop.getX(), sloop.getY() + 1, sloop.getZ(), 0, 0);
        var pig = ctx.spawnEntity(EntityType.PIG, 4, 4, 3);
        pig.attachLeash(player, true);
        sloop.interact(player, Hand.MAIN_HAND);
        ctx.assertTrue(pig.getVehicle() == sloop && !pig.isLeashed() && sloop.getControllingPassenger() == null, "El cerdo no subió");
        sloop.interact(player, Hand.MAIN_HAND);
        ctx.assertTrue(player.getVehicle() == sloop && sloop.getControllingPassenger() == player, "El jugador no lleva el timón");
        player.stopRiding();
        pig.discard();

        sloop.setStack(53, new ItemStack(Items.DIAMOND, 5));
        var menu = sloop.createMenu(1, player.getInventory(), player);
        ctx.assertTrue(menu.slots.size() == 54 + 36 && menu.getSlot(53).getStack().isOf(Items.DIAMOND), "La bodega no se abre bien");
        var nbt = new NbtCompound();
        sloop.writeNbt(nbt);
        var copy = Vessels.TYPES.get(Vessels.Kind.SLOOP).create(world);
        copy.readNbt(nbt);
        ctx.assertTrue(copy.getStack(53).getCount() == 5, "La bodega no se guarda");
        for (int i = 0; i < 20 && !sloop.isRemoved(); i++) sloop.damage(world.getDamageSources().playerAttack(player), 4);
        var drops = world.getEntitiesByClass(ItemEntity.class, new Box(BlockPos.ofFloored(center)).expand(6), e -> true);
        int diamonds = drops.stream().filter(e -> e.getStack().isOf(Items.DIAMOND)).mapToInt(e -> e.getStack().getCount()).sum();
        ctx.assertTrue(sloop.isRemoved() && diamonds == 5 && drops.stream().anyMatch(e -> e.getStack().isOf(Vessels.ITEMS.get(Vessels.Kind.SLOOP))),
                "Al romperla no cae todo: " + diamonds);
        drops.forEach(Entity::discard);

        var gyro = Vessels.ITEMS.get(Vessels.Kind.GYROCOPTER).place(world, center, 0);
        gyro.setStack(0, new ItemStack(Items.OAK_PLANKS, 4));
        gyro.burn(true);
        ctx.assertTrue(!gyro.burning() && gyro.getStack(0).getCount() == 4, "Quema la carga de madera");
        gyro.setStack(1, new ItemStack(Items.COAL, 2));
        gyro.burn(true);
        ctx.assertTrue(gyro.burning() && gyro.getStack(1).getCount() == 1, "No quema el carbón");
        double y = gyro.getY();
        for (int i = 0; i < 10; i++) gyro.drive(1, 0, -80, true);
        ctx.assertTrue(gyro.getY() > y + 1, "El girocóptero no sube: " + (gyro.getY() - y));
        for (int i = 0; i < 30; i++) gyro.drive(0, 0, 0, true);
        y = gyro.getY();
        for (int i = 0; i < 10; i++) gyro.drive(0, 0, 0, true);
        ctx.assertTrue(Math.abs(gyro.getY() - y) < 0.05, "No se queda quieto en el aire");
        for (int i = 0; i < 20; i++) gyro.drive(0, 0, 0, false);
        ctx.assertTrue(gyro.getY() < y - 0.5, "Sin piloto no baja");
        gyro.resetInventory();
        gyro.discard();
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void creativeTabsHoldEveryItem(TestContext ctx) {
        var display = new ItemGroup.DisplayContext(ctx.getWorld().getEnabledFeatures(), true, ctx.getWorld().getRegistryManager());
        int shown = 0;
        for (CreativeTab tab : CreativeTab.values()) {
            ItemGroup group = Registries.ITEM_GROUP.get(id("dragon_realm_" + tab.name().toLowerCase()));
            group.updateEntries(display);
            ctx.assertTrue(!tab.items().isEmpty() && group.getDisplayStacks().size() == tab.items().size(), "Pestaña mal llena: " + tab);
            shown += group.getDisplayStacks().size();
        }
        long all = Registries.ITEM.getIds().stream().filter(i -> i.getNamespace().equals(DragonRealmMod.MOD_ID)).count();
        ctx.assertTrue(shown == all, "En las pestañas hay " + shown + " objetos de " + all);
        ctx.assertTrue(CreativeTab.of(ModItems.VOID_SWORD) == CreativeTab.WEAPONS && CreativeTab.of(ModItems.VOID_ARMOR.get(3)) == CreativeTab.ARMOR
                && CreativeTab.of(Magic.WOODEN_STAFF) == CreativeTab.MAGIC && CreativeTab.of(ModEntities.ABYSSAL_EGG) == CreativeTab.CREATURES
                && CreativeTab.of(Farming.HERBAL_REMEDY) == CreativeTab.FOOD && CreativeTab.of(Storage.TERMINAL.asItem()) == CreativeTab.BLOCKS, "Pestaña equivocada");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void sortButtonOrdersTheBackpack(TestContext ctx) {
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        ItemStack bag = new ItemStack(Backpacks.BACKPACK);
        bag.set(DataComponentTypes.CONTAINER, ContainerComponent.fromStacks(List.of(new ItemStack(Items.STONE, 10), ItemStack.EMPTY,
                new ItemStack(Items.APPLE, 3), new ItemStack(Items.STONE, 60))));
        player.getInventory().setStack(0, bag);
        player.currentScreenHandler = new BackpackScreenHandler(1, player.getInventory(), ((BackpackItem) bag.getItem()).size() / 9, 0, bag);
        InventorySort.sortFor(player);
        var items = bag.get(DataComponentTypes.CONTAINER).stream().toList();
        ctx.assertTrue(items.size() == 3 && items.get(0).isOf(Items.APPLE) && items.get(1).getCount() == 64 && items.get(2).getCount() == 6,
                "La mochila no se ordena: " + items);
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void structuresAreWellBuilt(TestContext ctx) {
        List<String> errors = new ArrayList<>();
        StructureAudit.all(ctx.getWorld()).values().forEach(s -> s.check().forEach(e -> errors.add(s.name + ": " + e)));
        errors.forEach(DragonRealmMod.LOGGER::warn);
        ctx.assertTrue(errors.isEmpty(), errors.size() + " fallos de construcción: " + errors.stream().limit(5).toList());
        ctx.complete();
    }

    /** Cada jefe tiene sitio para pelear en su sala (y en las salas de la torre infinita y de las mazmorras al azar). */
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void bossesFitInTheirRooms(TestContext ctx) {
        Map<String, List<? extends EntityType<?>>> bosses = new HashMap<>(Map.of("wizard_tower", List.of(ModEntities.ARCHMAGE), "piglin_fortress", List.of(NetherMobs.PIGLIN_KING),
                "crystal_geode", List.of(AdventureMobs.CRYSTAL_GOLEM), "grand_castle", List.of(ModEntities.CASTLE_EMPEROR), "gladiator_arena", List.of(EntityType.RAVAGER),
                "abyss_temple", List.of(ModEntities.LEVIATHAN), "matriarch_nest", List.of(RealmBosses.DRAGON_MATRIARCH), "herald_bastion", List.of(RealmBosses.SCALE_HERALD),
                "echo_sanctum", List.of(RealmBosses.ECHO_GUARDIAN), "weaver_lair", List.of(RealmBosses.SCULK_WEAVER)));
        bosses.put("kraken_grotto", List.of(RealmBosses.ABYSSAL_KRAKEN));
        for (String variant : List.of("", "_2", "_3")) bosses.put("dungeon" + variant, ModEntities.BOSSES);
        Map<String, BiomeTowers.BossSpec> champions = new HashMap<>(Map.of("crypt", Underground.Lair.CRYPT, "buried_temple", Underground.Lair.TEMPLE, "lost_city", Underground.Lair.CITY));
        for (BiomeTowers.BiomeBoss boss : BiomeTowers.BiomeBoss.values()) champions.put("biome_tower_" + boss.key(), boss);
        champions.forEach((name, spec) -> bosses.put(name, List.of(spec.champion().boss())));
        for (StructureAudit s : StructureAudit.all(ctx.getWorld()).values()) {
            if (s.core() == null) continue;
            ctx.assertTrue(bosses.containsKey(s.name), "Falta el jefe de " + s.name + " en la prueba");
            double scale = champions.containsKey(s.name) ? champions.get(s.name).champion().scale() : 1;
            for (EntityType<?> type : bosses.remove(s.name)) {
                Entity boss = type.create(ctx.getWorld());
                boss.calculateDimensions();
                int room = s.room((float) (boss.getWidth() * scale), (float) (boss.getHeight() * scale));
                ctx.assertTrue(room >= StructureAudit.ROOM, type.getName().getString() + " no cabe en " + s.name + ": " + room + " celdas libres");
            }
        }
        ctx.assertTrue(bosses.isEmpty(), "Estructuras sin núcleo: " + bosses.keySet());
        for (EntityType<?> type : EndlessTower.bossPool()) {
            Entity boss = type.create(ctx.getWorld());
            boss.calculateDimensions();
            ctx.assertTrue(boss.getHeight() + 2 <= EndlessTower.WALL && boss.getWidth() + 8 <= EndlessTower.SIZE, type.getName().getString() + " no cabe en la torre");
        }
        for (EntityType<?> type : RandomDungeons.bosses()) {
            Entity boss = type.create(ctx.getWorld());
            boss.calculateDimensions();
            ctx.assertTrue(boss.getHeight() + 2 <= RandomDungeons.HEIGHT - 2 && boss.getWidth() + 8 <= RandomDungeons.CELL - 3, type.getName().getString() + " no cabe en la mazmorra");
        }
        ctx.complete();
    }
}
