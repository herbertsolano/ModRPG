package com.mimod.test;

import net.minecraft.entity.mob.CreeperEntity;
import com.mimod.waystone.Waystones;
import com.mimod.item.totem.Totems;
import com.mimod.world.MobProgression;
import com.mimod.DragonRealmMod;
import com.mimod.ModBlocks;
import com.mimod.entity.ModEntities;
import com.mimod.entity.VoidBisonEntity;
import com.mimod.entity.CrystalHareEntity;
import com.mimod.artifact.ArtifactInventory;
import com.mimod.artifact.ArtifactScreenHandler;
import com.mimod.artifact.Artifacts;
import com.mimod.client.MapShading;
import com.mimod.client.Ui;
import com.mimod.client.UiLayout;
import com.mimod.item.CraftRarity;
import com.mimod.item.ModItems;
import com.mimod.item.ModPotions;
import com.mimod.item.SwordAbilities;
import com.mimod.quest.Quest;
import com.mimod.quest.QuestManager;
import com.mimod.quest.Quests;
import com.mimod.portal.ModPortals;
import com.mimod.portal.PortalLink;
import com.mimod.realm.RealmState;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.passive.PigEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.loot.context.LootContextParameterSet;
import net.minecraft.loot.context.LootContextParameters;
import net.minecraft.loot.context.LootContextTypes;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.minecraft.world.biome.Biome;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.network.ClientConnection;
import net.minecraft.network.NetworkSide;
import net.minecraft.server.network.ConnectedClientData;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.world.GameMode;

import java.util.List;
import java.util.UUID;
import java.util.Set;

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
        Set<String> actual = new java.util.HashSet<>();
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
            knight.remove(net.minecraft.entity.Entity.RemovalReason.KILLED);
            if (state.getActiveBoss() != null) net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.ENTITY_UNLOAD.invoker().onUnload(knight, world);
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

    private static final List<Item> VOID_SET = List.of(ModItems.VOID_HELMET, ModItems.VOID_CHESTPLATE, ModItems.VOID_LEGGINGS, ModItems.VOID_BOOTS);
    private static final List<Item> WARDEN_SET = List.of(ModItems.WARDEN_HELMET, ModItems.WARDEN_CHESTPLATE, ModItems.WARDEN_LEGGINGS, ModItems.WARDEN_BOOTS);
    private static final List<Item> WITHER_SET = List.of(ModItems.WITHER_HELMET, ModItems.WITHER_CHESTPLATE, ModItems.WITHER_LEGGINGS, ModItems.WITHER_BOOTS);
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
        ctx.assertTrue(attack(ModItems.VOID_SWORD) > attack(net.minecraft.item.Items.DIAMOND_SWORD)
                && attack(ModItems.VOID_SWORD) < attack(net.minecraft.item.Items.NETHERITE_SWORD), "Daño de la espada del vacío");
        ctx.assertTrue(attack(ModItems.WITHER_SWORD) == 7.0, "Daño de la espada del Wither: " + attack(ModItems.WITHER_SWORD));
        ctx.assertTrue(attack(ModItems.DRAGON_SWORD) == 9.0, "Daño de la espada del dragón: " + attack(ModItems.DRAGON_SWORD));
        int voidDurability = new ItemStack(ModItems.VOID_CHESTPLATE).getMaxDamage();
        ctx.assertTrue(voidDurability > new ItemStack(net.minecraft.item.Items.DIAMOND_CHESTPLATE).getMaxDamage()
                && voidDurability < new ItemStack(net.minecraft.item.Items.NETHERITE_CHESTPLATE).getMaxDamage(), "Durabilidad de la pechera");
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
        java.util.function.IntSupplier inPlayers = () -> ctx.getWorld().getPlayers().stream()
                .mapToInt(p -> p.getInventory().count(ModItems.DRAGON_HEART)).sum();
        int before = inPlayers.getAsInt();
        var dragon = ctx.spawnEntity(EntityType.ENDER_DRAGON, new BlockPos(1, 2, 1));
        dragon.remove(net.minecraft.entity.Entity.RemovalReason.KILLED);
        int hearts = ctx.getWorld().getEntitiesByClass(net.minecraft.entity.ItemEntity.class,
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
        player.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, new ItemStack(ModItems.HAMMERS.get(2))); // hierro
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
        var eye = ctx.getAbsolute(new net.minecraft.util.math.Vec3d(2.5, 3.0, 2.5));
        player.teleport(ctx.getWorld(), eye.x, eye.y, eye.z, 0, 90);
        Item reinforced = net.minecraft.registry.Registries.ITEM.get(net.minecraft.util.Identifier.of("mimod", "reinforced_iron_hammer"));
        player.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, new ItemStack(reinforced));
        player.interactionManager.tryBreakBlock(ctx.getAbsolutePos(new BlockPos(2, 1, 2)));
        int broken = 0;
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) if (ctx.getBlockState(new BlockPos(x, 1, z)).isAir()) broken++;
        ctx.assertTrue(broken == 25 && ctx.getBlockState(new BlockPos(2, 0, 2)).isOf(Blocks.STONE), "Mazo reforzado (5x5): " + broken);

        for (int x = 1; x < 4; x++) for (int z = 1; z < 4; z++) for (int y = 1; y < 4; y++) ctx.setBlockState(new BlockPos(x, y, z), Blocks.STONE);
        eye = ctx.getAbsolute(new net.minecraft.util.math.Vec3d(2.5, 5.0, 2.5));
        player.teleport(ctx.getWorld(), eye.x, eye.y, eye.z, 0, 90);
        Item impact = net.minecraft.registry.Registries.ITEM.get(net.minecraft.util.Identifier.of("mimod", "impact_iron_hammer"));
        player.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, new ItemStack(impact));
        player.interactionManager.tryBreakBlock(ctx.getAbsolutePos(new BlockPos(2, 3, 2)));
        broken = 0;
        for (int x = 1; x < 4; x++) for (int z = 1; z < 4; z++) for (int y = 1; y < 4; y++) if (ctx.getBlockState(new BlockPos(x, y, z)).isAir()) broken++;
        ctx.assertTrue(broken == 27 && ctx.getBlockState(new BlockPos(2, 0, 2)).isOf(Blocks.STONE), "Mazo de impacto (3x3x3): " + broken);
        removePlayer(ctx, player);

        ItemStack worn = new ItemStack(impact);
        ctx.assertTrue(com.mimod.item.Durability.state(worn).equals("pristine") && !com.mimod.item.Durability.low(worn), "Mazo nuevo");
        worn.setDamage(worn.getMaxDamage() * 95 / 100);
        ctx.assertTrue(com.mimod.item.Durability.state(worn).equals("nearly_broken") && com.mimod.item.Durability.low(worn), "Mazo gastado");
        for (var mode : com.mimod.item.Durability.Mode.values()) {
            ctx.assertTrue((com.mimod.item.Durability.line(worn, mode) == null) == (mode == com.mimod.item.Durability.Mode.OFF), "Línea " + mode);
        }
        ctx.assertTrue(com.mimod.item.Durability.line(new ItemStack(net.minecraft.item.Items.DIRT), com.mimod.item.Durability.Mode.BAR) == null, "La tierra no se gasta");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void hammersExistForEveryMaterial(TestContext ctx) {
        ctx.assertTrue(ModItems.HAMMERS.size() == 16, "Mazos: " + ModItems.HAMMERS.size());
        var recipes = ctx.getWorld().getRecipeManager();
        for (Item hammer : com.google.common.collect.Iterables.concat(ModItems.HAMMERS, ModItems.BIG_HAMMERS, ModItems.HAMMER_CORES)) {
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
            var fatigue = player.getStatusEffect(net.minecraft.entity.effect.StatusEffects.MINING_FATIGUE);
            var slowness = player.getStatusEffect(net.minecraft.entity.effect.StatusEffects.SLOWNESS);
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
            mob.initialize(world, world.getLocalDifficulty(mob.getBlockPos()), net.minecraft.entity.SpawnReason.NATURAL, null);
            ItemStack weapon = mob.getMainHandStack();
            ctx.assertTrue(weapon.isOf(net.minecraft.item.Items.CROSSBOW), type + " sin ballesta: " + weapon);
            if (weapon.hasEnchantments()) enchanted++;
            mob.kill();
        }
        ctx.assertTrue(enchanted > 2 && enchanted < 30, "Ballestas encantadas: " + enchanted + "/" + total);
        ItemStack stalkerArrow = ModEntities.CRYSTAL_STALKER.create(world).getProjectileType(new ItemStack(net.minecraft.item.Items.CROSSBOW));
        ctx.assertTrue(stalkerArrow.isOf(net.minecraft.item.Items.TIPPED_ARROW), "El acechador debe disparar flechas de veneno: " + stalkerArrow);
        ctx.runAtTick(2, () -> {
            var drops = world.getEntitiesByClass(net.minecraft.entity.ItemEntity.class,
                    new Box(ctx.getAbsolutePos(BlockPos.ORIGIN)).expand(8), e -> e.getStack().isOf(net.minecraft.item.Items.CROSSBOW));
            ctx.assertTrue(drops.isEmpty(), "Soltaron " + drops.size() + " ballestas");
            ctx.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void mineMobsOnlySpawnInsideMineshafts(TestContext ctx) {
        ServerWorld world = ctx.getWorld();
        BlockPos pos = ctx.getAbsolutePos(new BlockPos(1, 1, 1));
        for (var type : List.of(ModEntities.LOST_MINER, ModEntities.MINE_WEAVER, ModEntities.SHAFT_WRAITH, ModEntities.ORE_SLIME)) {
            ctx.assertTrue(!net.minecraft.entity.SpawnRestriction.canSpawn(type, world, net.minecraft.entity.SpawnReason.NATURAL, pos, world.random),
                    type + " puede aparecer fuera de una mina");
            ctx.assertTrue(world.getBiome(pos).value().getSpawnSettings().getSpawnEntries(net.minecraft.entity.SpawnGroup.MONSTER)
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
            ctx.assertTrue(recipes.get(Identifier.of(DragonRealmMod.MOD_ID, "warden_" + piece)).isPresent(), "Falta la receta warden_" + piece);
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
        var overworld = registries.get(RegistryKeys.WORLD_PRESET).getOrThrow(net.minecraft.world.gen.WorldPresets.DEFAULT).getOverworld().orElseThrow();
        var generator = overworld.chunkGenerator();
        var noise = net.minecraft.world.gen.noise.NoiseConfig.create(((net.minecraft.world.gen.chunk.NoiseChunkGenerator) generator).getSettings().value(),
                registries.getWrapperOrThrow(RegistryKeys.NOISE_PARAMETERS), 12345L);
        var calculator = generator.createStructurePlacementCalculator(registries.getWrapperOrThrow(RegistryKeys.STRUCTURE_SET), noise, 12345L);
        for (String name : List.of("traveler_camp", "stone_ruin", "abandoned_cabin")) {
            assertStructureGenerates(ctx, server.getOverworld(), name, generator, noise, calculator, 12345L);
        }
        // La ciudadela no sale en el End vanilla (el Reino del Dragón tiene su propio bioma).
        var citadel = server.getOverworld().getRegistryManager().get(RegistryKeys.STRUCTURE).getEntry(
                RegistryKey.of(RegistryKeys.STRUCTURE, Identifier.of(DragonRealmMod.MOD_ID, "dragon_citadel"))).orElseThrow();
        ctx.assertTrue(server.getWorld(net.minecraft.world.World.END).getChunkManager().getStructurePlacementCalculator().getPlacements(citadel).isEmpty(),
                "La ciudadela no debe generarse en el End");
        ctx.complete();
    }

    /** La estructura tiene plantilla y algún inicio válido en las primeras regiones de su dimensión. */
    private static void assertStructureGenerates(TestContext ctx, ServerWorld world, String name) {
        var chunkManager = world.getChunkManager();
        assertStructureGenerates(ctx, world, name, chunkManager.getChunkGenerator(), chunkManager.getNoiseConfig(),
                chunkManager.getStructurePlacementCalculator(), world.getSeed());
    }

    private static void assertStructureGenerates(TestContext ctx, ServerWorld world, String name, net.minecraft.world.gen.chunk.ChunkGenerator generator,
                                                 net.minecraft.world.gen.noise.NoiseConfig noise,
                                                 net.minecraft.world.gen.chunk.placement.StructurePlacementCalculator calculator, long seed) {
        var structures = world.getRegistryManager().get(RegistryKeys.STRUCTURE);
        Identifier id = Identifier.of(DragonRealmMod.MOD_ID, name);
        ctx.assertTrue(world.getStructureTemplateManager().getTemplate(id).isPresent(), "Falta la plantilla " + id);
        var entry = structures.getEntry(RegistryKey.of(RegistryKeys.STRUCTURE, id)).orElseThrow();
        var placements = calculator.getPlacements(entry);
        ctx.assertTrue(placements.size() == 1, "Sin colocación en " + world.getRegistryKey().getValue() + ": " + id);
        var placement = (net.minecraft.world.gen.chunk.placement.RandomSpreadStructurePlacement) placements.get(0);
        for (int rx = -4; rx <= 4; rx++) {
            for (int rz = -4; rz <= 4; rz++) {
                var startChunk = placement.getStartChunk(calculator.getStructureSeed(), rx, rz);
                var start = entry.value().createStructureStart(world.getRegistryManager(), generator, generator.getBiomeSource(),
                        noise, world.getStructureTemplateManager(), seed, startChunk, 0,
                        world, b -> entry.value().getValidBiomes().contains(b));
                if (start.hasChildren()) return;
            }
        }
        throw new net.minecraft.test.GameTestException(id + " no se genera en ninguna de las 81 regiones probadas");
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void chestArmorIsRarerTheBetterItIs(TestContext ctx) {
        ServerWorld world = ctx.getWorld();
        var table = world.getServer().getReloadableRegistries().getLootTable(
                RegistryKey.of(RegistryKeys.LOOT_TABLE, Identifier.of(DragonRealmMod.MOD_ID, "chests/void_ruins")));
        var params = new LootContextParameterSet.Builder(world)
                .add(LootContextParameters.ORIGIN, net.minecraft.util.math.Vec3d.ZERO).build(LootContextTypes.CHEST);
        java.util.Map<String, Integer> counts = new java.util.HashMap<>();
        for (int i = 0; i < 3000; i++) {
            for (ItemStack stack : table.generateLoot(params)) {
                String path = Registries.ITEM.getId(stack.getItem()).getPath();
                if (stack.getItem() instanceof net.minecraft.item.ArmorItem) counts.merge(path.substring(0, path.indexOf('_')), 1, Integer::sum);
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
        return 1.0 + item.getComponents().getOrDefault(net.minecraft.component.DataComponentTypes.ATTRIBUTE_MODIFIERS,
                        net.minecraft.component.type.AttributeModifiersComponent.DEFAULT).modifiers().stream()
                .filter(e -> e.attribute().equals(net.minecraft.entity.attribute.EntityAttributes.GENERIC_ATTACK_DAMAGE))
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
                ctx.assertTrue(!stack.isOf(net.minecraft.item.Items.TOTEM_OF_UNDYING), "El hechicero no debe soltar el tótem normal");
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
            ctx.assertTrue(recipes.get(Identifier.of(DragonRealmMod.MOD_ID, name)).isPresent(), "Falta la receta " + name);
        }
        var frame = recipes.get(Identifier.of(DragonRealmMod.MOD_ID, "draconic_obsidian")).orElseThrow().value()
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
        ctx.assertTrue(armoredZombie(ctx, List.of(ModItems.WARDEN_HELMET)).occludeVibrationSignals() == false, "Sin botas hace ruido");
        ZombieEntity silent = armoredZombie(ctx, WARDEN_SET);
        ctx.assertTrue(silent.occludeVibrationSignals(), "Con las botas del Warden no debe generar vibraciones");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void wardenSwordHitsWardenHarder(TestContext ctx) {
        float warden = hitWith(ctx, EntityType.WARDEN, ModItems.WARDEN_SWORD);
        float wardenPlain = hitWith(ctx, EntityType.WARDEN, net.minecraft.item.Items.NETHERITE_SWORD);
        float zombie = hitWith(ctx, EntityType.ZOMBIE, ModItems.WARDEN_SWORD);
        float zombiePlain = hitWith(ctx, EntityType.ZOMBIE, net.minecraft.item.Items.NETHERITE_SWORD);
        ctx.assertTrue(Math.abs(warden - wardenPlain * 1.15F) < 0.01F, "Warden: " + warden + " vs " + wardenPlain + " (esperado +15 %)");
        ctx.assertTrue(Math.abs(zombie - zombiePlain) < 0.01F, "Sin bonus contra otros mobs");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void witherArmorWithersTheAttacker(TestContext ctx) {
        ZombieEntity attacker = ctx.spawnEntity(EntityType.ZOMBIE, new BlockPos(3, 2, 3));
        armoredZombie(ctx, WITHER_SET).damage(ctx.getWorld().getDamageSources().mobAttack(attacker), 4.0F);
        var effect = attacker.getStatusEffect(net.minecraft.entity.effect.StatusEffects.WITHER);
        ctx.assertTrue(effect != null && effect.getDuration() <= 40 && effect.getAmplifier() == 1, "Set completo: Wither II 2 s, efecto " + effect);
        ZombieEntity other = ctx.spawnEntity(EntityType.ZOMBIE, new BlockPos(3, 2, 1));
        armoredZombie(ctx, List.of(ModItems.WITHER_HELMET)).damage(ctx.getWorld().getDamageSources().mobAttack(other), 4.0F);
        effect = other.getStatusEffect(net.minecraft.entity.effect.StatusEffects.WITHER);
        ctx.assertTrue(effect != null && effect.getAmplifier() == 0, "Una pieza: Wither I, efecto " + effect);
        ctx.complete();
    }

    // ------------------------------------------------------------------ rareza y habilidades

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void craftedGearGetsRarityAndRarityShortensCooldown(TestContext ctx) {
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        ItemStack sword = new ItemStack(net.minecraft.item.Items.DIAMOND_SWORD);
        sword.onCraftByPlayer(ctx.getWorld(), player, 1);
        ctx.assertTrue(sword.contains(CraftRarity.COMPONENT), "La espada fabricada no tiene rareza");
        SwordAbilities.set(sword, SwordAbilities.Ability.CROSS_CUT);
        ItemStack sticks = new ItemStack(net.minecraft.item.Items.STICK, 4);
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
        player.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, sword);
        ZombieEntity inFront = ctx.spawnEntity(EntityType.ZOMBIE, new BlockPos(1, 2, 8));
        ZombieEntity behind = ctx.spawnEntity(EntityType.ZOMBIE, new BlockPos(1, 2, 0));
        inFront.setAiDisabled(true);
        behind.setAiDisabled(true);
        SwordAbilities.activate(ctx.getWorld(), player, sword);
        ctx.assertTrue(inFront.getHealth() < inFront.getMaxHealth(), "La onda no dañó al zombi de delante");
        ctx.assertTrue(behind.getHealth() == behind.getMaxHealth(), "La onda dañó al zombi de detrás");
        ctx.assertTrue(player.getItemCooldownManager().isCoolingDown(ModItems.WARDEN_SWORD), "Sin enfriamiento");
        ctx.assertTrue(SwordAbilities.of(net.minecraft.item.Items.WOODEN_SWORD) == SwordAbilities.Ability.DASH
                && SwordAbilities.of(ModItems.VOID_SWORD) == SwordAbilities.Ability.VOID_STEP, "Habilidad por material");
        removePlayer(ctx, player);
        ctx.complete();
    }


    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 100)
    public void swordAbilitiesHaveGradesAndRollByRarity(TestContext ctx) {
        for (var grade : SwordAbilities.Grade.values()) {
            long n = java.util.Arrays.stream(SwordAbilities.Ability.values()).filter(a -> a.grade == grade).count();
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
            ItemStack sword = new ItemStack(net.minecraft.item.Items.IRON_SWORD);
            sword.onCraftByPlayer(ctx.getWorld(), player, 1);
            ctx.assertTrue(sword.contains(SwordAbilities.COMPONENT) == CraftRarity.hasAbility(sword), "Tirada de habilidad al fabricar");
        }
        ItemStack best = new ItemStack(net.minecraft.item.Items.IRON_SWORD);
        best.set(CraftRarity.COMPONENT, CraftRarity.COMMON.ordinal());
        SwordAbilities.set(best, SwordAbilities.Ability.TIME_STOP);
        for (int i = 0; i < 4; i++) CraftRarity.upgrade(best, random);
        ctx.assertTrue(SwordAbilities.of(best).grade == SwordAbilities.Grade.SS, "Refinar bajó la categoría");

        // Cada habilidad se lanza sin errores y pone su enfriamiento.
        ZombieEntity zombie = ctx.spawnEntity(EntityType.ZOMBIE, new BlockPos(1, 2, 4));
        zombie.setAiDisabled(true);
        ctx.runAtTick(70, () -> {
            for (var ability : SwordAbilities.Ability.values()) {
                ItemStack sword = new ItemStack(net.minecraft.item.Items.DIAMOND_SWORD);
                SwordAbilities.set(sword, ability);
                player.getItemCooldownManager().remove(sword.getItem());
                zombie.setHealth(zombie.getMaxHealth());
                zombie.clearStatusEffects();
                SwordAbilities.activate(ctx.getWorld(), player, sword);
                ctx.assertTrue(player.getItemCooldownManager().isCoolingDown(sword.getItem()), ability + " sin enfriamiento");
            }
            ctx.assertTrue(zombie.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.SLOWNESS), "Tiempo detenido no paralizó al zombi");
            removePlayer(ctx, player);
            ctx.complete();
        });
    }


    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 100)
    public void otherWeaponsHaveAbilitiesAndFullSetsGiveBonuses(TestContext ctx) {
        ctx.assertTrue(SwordAbilities.of(net.minecraft.item.Items.IRON_AXE) == SwordAbilities.Ability.WHIRL
                && SwordAbilities.of(net.minecraft.item.Items.TRIDENT) != null && SwordAbilities.of(net.minecraft.item.Items.BOW) != null
                && SwordAbilities.of(net.minecraft.item.Items.CROSSBOW) != null && SwordAbilities.of(net.minecraft.item.Items.IRON_PICKAXE) == null,
                "Hachas, tridentes, arcos y ballestas tienen habilidad; los picos no");
        ctx.assertTrue(SwordAbilities.needsSneak(net.minecraft.item.Items.BOW) && !SwordAbilities.needsSneak(net.minecraft.item.Items.IRON_AXE),
                "Arcos con Mayúsculas, hachas con clic normal");
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        for (int i = 0; i < 30; i++) {
            ItemStack axe = new ItemStack(net.minecraft.item.Items.DIAMOND_AXE);
            axe.onCraftByPlayer(ctx.getWorld(), player, 1);
            ctx.assertTrue(axe.contains(SwordAbilities.COMPONENT) == CraftRarity.hasAbility(axe), "El hacha fabricada no tiró habilidad");
        }
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        for (int i = 0; i < 4; i++) player.equipStack(slots[i], new ItemStack(ModItems.DRACONITE_ARMOR.get(i)));
        ctx.assertTrue(com.mimod.item.ArmorSets.bonusKey(ModItems.DRACONITE_ARMOR.get(0)) != null, "Sin texto de bonus");
        com.mimod.item.ArmorSets.tick(player, true);
        ctx.assertTrue(player.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.FIRE_RESISTANCE), "El set de draconita no da resistencia al fuego");
        player.clearStatusEffects();
        player.equipStack(EquipmentSlot.HEAD, new ItemStack(net.minecraft.item.Items.DIAMOND_HELMET));
        com.mimod.item.ArmorSets.tick(player, true);
        ctx.assertTrue(!player.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.FIRE_RESISTANCE), "Con 3 piezas no hay bonus");
        removePlayer(ctx, player);
        ctx.complete();
    }


    // ------------------------------------------------------------------ gemas y encantador

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void gemsSocketByRarityAndApplyTheirEffects(TestContext ctx) {
        ItemStack sword = new ItemStack(net.minecraft.item.Items.IRON_SWORD);
        java.util.function.ToDoubleFunction<ItemStack> damage = stack -> stack.getOrDefault(net.minecraft.component.DataComponentTypes.ATTRIBUTE_MODIFIERS,
                net.minecraft.component.type.AttributeModifiersComponent.DEFAULT).modifiers().stream()
                .filter(e -> e.attribute().equals(net.minecraft.entity.attribute.EntityAttributes.GENERIC_ATTACK_DAMAGE))
                .mapToDouble(e -> e.modifier().value()).sum();
        double before = damage.applyAsDouble(sword);
        ctx.assertTrue(!com.mimod.gem.Gems.socket(sword, com.mimod.gem.Gems.Type.SAPPHIRE), "El zafiro es de armadura");
        ctx.assertTrue(com.mimod.gem.Gems.socket(sword, com.mimod.gem.Gems.Type.RUBY), "El rubí no encajó");
        ctx.assertTrue(!com.mimod.gem.Gems.socket(sword, com.mimod.gem.Gems.Type.RUBY), "Común: solo 1 hueco");
        ctx.assertTrue(damage.applyAsDouble(sword) == before + 2, "El rubí debía sumar 2 de daño");
        ItemStack mythic = new ItemStack(net.minecraft.item.Items.IRON_HELMET);
        mythic.set(CraftRarity.COMPONENT, CraftRarity.MYTHIC.ordinal());
        ctx.assertTrue(com.mimod.gem.Gems.sockets(mythic) == 3, "Mítica: 3 huecos");

        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        ItemStack blood = new ItemStack(net.minecraft.item.Items.IRON_SWORD);
        com.mimod.gem.Gems.socket(blood, com.mimod.gem.Gems.Type.BLOODSTONE);
        player.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, blood);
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
        var handler = new com.mimod.gem.EnchanterScreenHandler(0, player.getInventory());
        handler.slots.get(0).setStack(new ItemStack(net.minecraft.item.Items.DIAMOND_SWORD));
        handler.slots.get(1).setStack(new ItemStack(net.minecraft.item.Items.EMERALD, 5));
        player.experienceLevel = 30;
        var options = com.mimod.gem.EnchanterScreenHandler.options(handler.target(), ctx.getWorld().getRegistryManager());
        ctx.assertTrue(options.stream().noneMatch(o -> o.enchantment().isIn(net.minecraft.registry.tag.EnchantmentTags.CURSE)), "Sin maldiciones");
        ctx.assertTrue(options.stream().noneMatch(o -> o.enchantment().matchesKey(net.minecraft.enchantment.Enchantments.EFFICIENCY)), "Eficiencia no va en espadas");
        int sharpness = -1;
        for (int i = 0; i < options.size(); i++) if (options.get(i).enchantment().matchesKey(net.minecraft.enchantment.Enchantments.SHARPNESS)) sharpness = i;
        ctx.assertTrue(sharpness >= 0, "Falta Afilado");
        ctx.assertTrue(handler.onButtonClick(player, sharpness), "No se aplicó");
        var entry = options.get(sharpness).enchantment();
        ctx.assertTrue(net.minecraft.enchantment.EnchantmentHelper.getLevel(entry, handler.target()) == 1, "Afilado I");
        ctx.assertTrue(player.experienceLevel == 26 && handler.payment().getCount() == 4, "Coste: 4 niveles y 1 gema");
        var after = com.mimod.gem.EnchanterScreenHandler.options(handler.target(), ctx.getWorld().getRegistryManager());
        ctx.assertTrue(after.stream().noneMatch(o -> o.enchantment().matchesKey(net.minecraft.enchantment.Enchantments.SMITE)), "Castigo es incompatible con Afilado");
        sharpness = after.indexOf(after.stream().filter(o -> o.enchantment().equals(entry)).findFirst().orElseThrow());
        ctx.assertTrue(handler.onButtonClick(player, sharpness) && net.minecraft.enchantment.EnchantmentHelper.getLevel(entry, handler.target()) == 2, "Afilado II");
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
        var hit = new net.minecraft.util.hit.BlockHitResult(Vec3d.ofCenter(floor), Direction.UP, floor, false);
        ItemStack heart = new ItemStack(ModEntities.BOSS_SUMMONS.get(1));
        player.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, heart);
        heart.useOnBlock(new net.minecraft.item.ItemUsageContext(player, net.minecraft.util.Hand.MAIN_HAND, hit));
        ctx.assertTrue(heart.getCount() == 1, "El corazón de sculk no debe funcionar fuera del Abismo");
        ItemStack crown = new ItemStack(ModEntities.BOSS_SUMMONS.get(0));
        player.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, crown);
        crown.useOnBlock(new net.minecraft.item.ItemUsageContext(player, net.minecraft.util.Hand.MAIN_HAND, hit));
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
            ctx.assertTrue(king.getCommandTags().contains(com.mimod.entity.BossBarSupport.PHASE_TWO), "Sin segunda fase");
            ctx.assertTrue(ctx.getWorld().getEntitiesByType(ModEntities.CYCLOPS, king.getBoundingBox().expand(6), e -> true).size() >= 2,
                    "En la segunda fase debía llamar a 2 cíclopes");
            ctx.getWorld().getEntitiesByClass(MobEntity.class, king.getBoundingBox().expand(8), e -> true).forEach(net.minecraft.entity.Entity::discard);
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
        player.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, egg);
        egg.useOnBlock(new net.minecraft.item.ItemUsageContext(player, net.minecraft.util.Hand.MAIN_HAND,
                new net.minecraft.util.hit.BlockHitResult(Vec3d.ofCenter(floor), Direction.UP, floor, false)));
        var pets = ctx.getWorld().getEntitiesByType(ModEntities.DRAGON_PET, new Box(floor).expand(4), e -> true);
        ctx.assertTrue(pets.size() == 1 && pets.get(0).isOwner(player), "No nació una cría domesticada");
        var pet = pets.get(0);
        float smallScale = pet.getScale();
        double health = pet.getMaxHealth();
        pet.addXp(40);
        ctx.assertTrue(pet.getLevel() == 2 && pet.getMaxHealth() > health && pet.getScale() > smallScale, "No subió de nivel");
        player.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, ItemStack.EMPTY);
        pet.interactMob(player, net.minecraft.util.Hand.MAIN_HAND);
        ctx.assertTrue(!player.hasVehicle(), "Una cría no se puede montar");
        pet.addXp(100000);
        ctx.assertTrue(pet.getLevel() == com.mimod.entity.DragonPetEntity.MAX_LEVEL && Math.abs(pet.getScale() - 1.0F) < 0.01F, "Nivel máximo = tamaño adulto");
        pet.setSitting(false);
        pet.interactMob(player, net.minecraft.util.Hand.MAIN_HAND);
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
                RegistryKey.of(RegistryKeys.LOOT_TABLE, Identifier.of(DragonRealmMod.MOD_ID, "chests/dungeon")));
        int diamonds = 0;
        var random = net.minecraft.util.math.random.Random.create(7);
        for (int i = 0; i < 200; i++) {
            var params = new net.minecraft.loot.context.LootContextParameterSet.Builder(ctx.getWorld())
                    .add(net.minecraft.loot.context.LootContextParameters.ORIGIN, net.minecraft.util.math.Vec3d.ZERO)
                    .build(net.minecraft.loot.context.LootContextTypes.CHEST);
            for (ItemStack stack : loot.generateLoot(params, random.nextLong())) {
                if (stack.isOf(net.minecraft.item.Items.DIAMOND)) diamonds++;
            }
        }
        // antes salían ~0,9 montones de diamantes por cofre; ahora ~0,45
        ctx.assertTrue(diamonds > 0 && diamonds < 140, "Diamantes en 200 cofres de mazmorra: " + diamonds);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void sharpnessAddsDamageToModSwords(TestContext ctx) {
        ItemStack sword = new ItemStack(ModItems.WARDEN_SWORD);
        var sharpness = ctx.getWorld().getRegistryManager().get(RegistryKeys.ENCHANTMENT).getEntry(net.minecraft.enchantment.Enchantments.SHARPNESS).orElseThrow();
        sword.addEnchantment(sharpness, 8);
        var pig = ctx.spawnEntity(EntityType.PIG, new BlockPos(1, 2, 1));
        float damage = net.minecraft.enchantment.EnchantmentHelper.getDamage(ctx.getWorld(), sword, pig, ctx.getWorld().getDamageSources().generic(), 10.0F);
        ctx.assertTrue(Math.abs(damage - 14.5F) < 0.01F, "Filo VIII debía dar 14,5 de daño y da " + damage);
        pig.discard();
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void oreWeaponsHaveTheirPerks(TestContext ctx) {
        for (var list : com.mimod.item.OreWeapons.ITEMS.values()) ctx.assertTrue(list.size() == com.mimod.item.OreWeapons.MATERIALS.size() && list.size() == 11, "Faltan armas de algún material");
        var zombie = ctx.spawnEntity(EntityType.ZOMBIE, 2, 2, 2);
        zombie.setAiDisabled(true);
        zombie.setBodyYaw(0); // mira hacia +Z
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        var dagger = (com.mimod.item.OreWeapons.Dagger) com.mimod.item.OreWeapons.ITEMS.get(com.mimod.item.OreWeapons.Kind.DAGGER).get(0);
        player.setPosition(zombie.getX(), zombie.getY(), zombie.getZ() - 1.5);
        ctx.assertTrue(dagger.getBonusAttackDamage(zombie, 5, ctx.getWorld().getDamageSources().playerAttack(player)) == 5, "La daga no dobla por la espalda");
        player.setPosition(zombie.getX(), zombie.getY(), zombie.getZ() + 1.5);
        ctx.assertTrue(dagger.getBonusAttackDamage(zombie, 5, ctx.getWorld().getDamageSources().playerAttack(player)) == 0, "La daga dobla de frente");
        ItemStack spear = new ItemStack(com.mimod.item.OreWeapons.ITEMS.get(com.mimod.item.OreWeapons.Kind.SPEAR).get(0));
        ctx.assertTrue(spear.getOrDefault(net.minecraft.component.DataComponentTypes.ATTRIBUTE_MODIFIERS, net.minecraft.component.type.AttributeModifiersComponent.DEFAULT)
                .modifiers().stream().anyMatch(m -> m.attribute().equals(net.minecraft.entity.attribute.EntityAttributes.PLAYER_ENTITY_INTERACTION_RANGE)), "La lanza no da alcance");
        var others = List.of(ctx.spawnEntity(EntityType.ZOMBIE, 3, 2, 2), ctx.spawnEntity(EntityType.ZOMBIE, 2, 2, 3));
        ctx.assertTrue(com.mimod.item.OreWeapons.Scythe.reap(ctx.getWorld(), zombie, player) >= 2
                && others.stream().allMatch(z -> z.getHealth() < z.getMaxHealth()), "La guadaña no golpea alrededor");
        others.forEach(net.minecraft.entity.Entity::discard);
        zombie.discard();
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void gemToolsUseTheirAbilities(TestContext ctx) {
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        // Umbrita: veta entera.
        for (int y = 1; y <= 3; y++) ctx.setBlockState(new BlockPos(1, y, 1), Blocks.IRON_ORE);
        player.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, new ItemStack(com.mimod.item.GemTools.UMBRITE_PICKAXE));
        player.interactionManager.tryBreakBlock(ctx.getAbsolutePos(new BlockPos(1, 1, 1)));
        for (int y = 1; y <= 3; y++) ctx.expectBlock(Blocks.AIR, new BlockPos(1, y, 1));
        // Hacha: árbol entero.
        for (int y = 1; y <= 4; y++) ctx.setBlockState(new BlockPos(3, y, 3), Blocks.OAK_LOG);
        player.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, new ItemStack(com.mimod.item.GemTools.AXES.get(0)));
        player.interactionManager.tryBreakBlock(ctx.getAbsolutePos(new BlockPos(3, 1, 3)));
        for (int y = 1; y <= 4; y++) ctx.expectBlock(Blocks.AIR, new BlockPos(3, y, 3));
        // Draconita: sale fundido.
        ctx.setBlockState(new BlockPos(1, 1, 3), Blocks.IRON_ORE);
        player.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, new ItemStack(com.mimod.item.GemTools.DRACONITE_PICKAXE));
        player.interactionManager.tryBreakBlock(ctx.getAbsolutePos(new BlockPos(1, 1, 3)));
        ctx.expectBlock(Blocks.AIR, new BlockPos(1, 1, 3));
        ctx.assertTrue(!ctx.getWorld().getEntitiesByClass(net.minecraft.entity.ItemEntity.class, new Box(ctx.getAbsolutePos(new BlockPos(1, 1, 3))).expand(2),
                e -> e.getStack().isOf(net.minecraft.item.Items.IRON_INGOT)).isEmpty(), "El pico de draconita no funde");
        ctx.assertTrue(com.mimod.item.GemTools.isAreaTool(new ItemStack(com.mimod.item.GemTools.RESONITE_PICKAXE)), "El pico de resonita no mina 3x3");
        ctx.getWorld().getEntitiesByClass(net.minecraft.entity.ItemEntity.class, new Box(ctx.getAbsolutePos(BlockPos.ORIGIN)).expand(8), e -> true)
                .forEach(net.minecraft.entity.Entity::discard);
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void magnetPullsItemsAndHealthBarsShow(TestContext ctx) {
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        var item = new net.minecraft.entity.ItemEntity(ctx.getWorld(), player.getX() + 5, player.getY(), player.getZ(), new ItemStack(net.minecraft.item.Items.STONE));
        item.setToDefaultPickupDelay();
        item.setPickupDelay(0);
        ctx.getWorld().spawnEntity(item);
        ctx.assertTrue(com.mimod.item.MagnetItem.pull(ctx.getWorld(), player, 8) >= 1 && item.getVelocity().x < 0, "El imán no atrae");
        item.discard();
        String bar = com.mimod.rpg.HealthBars.text(10, 20, 2).getString();
        ctx.assertTrue(bar.contains("10/20") && bar.chars().filter(c -> c == '|').count() == com.mimod.rpg.HealthBars.SEGMENTS, "Barra de vida mal: " + bar);
        var zombie = ctx.spawnEntity(EntityType.ZOMBIE, 1, 2, 1);
        ctx.assertTrue(!com.mimod.rpg.HealthBars.shows(zombie, false) && com.mimod.rpg.HealthBars.shows(zombie, true), "Barra visible sin herir");
        zombie.setHealth(5);
        ctx.assertTrue(com.mimod.rpg.HealthBars.shows(zombie, false) && !com.mimod.rpg.HealthBars.shows(player, true), "Barra mal en herido o jugador");
        zombie.discard();
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void crystalForestIsInTheOverworld(TestContext ctx) {
        var key = com.mimod.world.CrystalForest.KEY;
        ctx.assertTrue(ctx.getWorld().getRegistryManager().get(RegistryKeys.BIOME).contains(key), "No existe el bioma bosque de cristal");
        ctx.assertTrue(net.minecraft.world.biome.source.MultiNoiseBiomeSourceParameterList.Preset.OVERWORLD.biomeStream().anyMatch(key::equals),
                "El bosque de cristal no está en el mundo normal");
        ctx.assertTrue(net.minecraft.world.biome.source.MultiNoiseBiomeSourceParameterList.Preset.OVERWORLD.biomeStream()
                .anyMatch(net.minecraft.world.biome.BiomeKeys.BIRCH_FOREST::equals), "Desaparecieron los bosques de abedules");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void mountsAreTamedWithFoodAndRidden(TestContext ctx) {
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        for (var type : List.of(com.mimod.entity.Mounts.GIANT_WOLF, com.mimod.entity.Mounts.VOID_BEETLE, com.mimod.entity.Mounts.GRIFFIN)) {
            var mount = ctx.spawnEntity(type, 2, 2, 2);
            ItemStack food = new ItemStack(switch (mount.kind()) {
                case GIANT_WOLF -> net.minecraft.item.Items.BEEF;
                case VOID_BEETLE -> net.minecraft.item.Items.CHORUS_FRUIT;
                case GRIFFIN -> net.minecraft.item.Items.RABBIT;
                default -> net.minecraft.item.Items.SWEET_BERRIES;
            }, 64);
            player.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, food);
            for (int i = 0; i < 40 && !mount.isTamed(); i++) mount.interactMob(player, net.minecraft.util.Hand.MAIN_HAND);
            ctx.assertTrue(mount.isTamed() && mount.isOwner(player), "No se domestica: " + type);
            player.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, ItemStack.EMPTY);
            mount.interactMob(player, net.minecraft.util.Hand.MAIN_HAND);
            ctx.assertTrue(player.getVehicle() == mount && mount.getControllingPassenger() == player, "No se puede montar: " + type);
            ctx.assertTrue(mount.canJump() == (mount.kind() != com.mimod.entity.MountEntity.Kind.GRIFFIN), "Salto mal: " + type);
            player.stopRiding();
            mount.discard();
        }
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 400)
    public void villageSiegeHasThreeWavesAndRewards(TestContext ctx) {
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        ctx.assertTrue(com.mimod.world.VillageSiege.start(ctx.getWorld(), player.getBlockPos()), "No empezó el asedio");
        int[] maxWave = {0};
        ctx.runAtEveryTick(() -> {
            if (com.mimod.world.VillageSiege.active()) {
                maxWave[0] = Math.max(maxWave[0], com.mimod.world.VillageSiege.wave());
                com.mimod.world.Waves.alive(ctx.getWorld(), com.mimod.world.VillageSiege.center(), 96, com.mimod.world.VillageSiege.TAG)
                        .forEach(LivingEntity::kill);
                return;
            }
            ctx.assertTrue(maxWave[0] == com.mimod.world.VillageSiege.WAVES.size(), "No pasó por las 3 oleadas: " + maxWave[0]);
            ctx.assertTrue(player.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.HERO_OF_THE_VILLAGE)
                    && player.getInventory().count(net.minecraft.item.Items.EMERALD) >= 16, "No dio la recompensa del asedio");
            removePlayer(ctx, player);
            ctx.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void mobDifficultyChangesAreAnnounced(TestContext ctx) {
        var harder = com.mimod.world.MobProgression.announcement(4, 5);
        ctx.assertTrue(harder != null && harder.getContent() instanceof net.minecraft.text.TranslatableTextContent t
                && t.getKey().equals("progression.mimod.harder"), "No avisa al subir la dificultad");
        ctx.assertTrue(com.mimod.world.MobProgression.announcement(5, 6) == null, "Avisa sin cambio de nivel");
        var easier = com.mimod.world.MobProgression.announcement(20, 3);
        ctx.assertTrue(easier != null && easier.getContent() instanceof net.minecraft.text.TranslatableTextContent t
                && t.getKey().equals("progression.mimod.easier"), "No avisa al bajar la dificultad");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void newEnchantmentsAndHigherVanillaLevels(TestContext ctx) {
        var registry = ctx.getWorld().getRegistryManager().get(RegistryKeys.ENCHANTMENT);
        for (String name : List.of("thunder", "blinding", "withering", "weightless", "void_bane", "reach", "stride", "leaping", "steadfast", "fortune_seeker")) {
            ctx.assertTrue(registry.containsId(Identifier.of("mimod", name)), "Falta el encantamiento mimod:" + name);
        }
        java.util.function.ToIntFunction<String> max = id -> registry.get(Identifier.ofVanilla(id)).getMaxLevel();
        ctx.assertTrue(max.applyAsInt("sharpness") == 8 && max.applyAsInt("protection") == 7 && max.applyAsInt("unbreaking") == 6
                && max.applyAsInt("fortune") == 6, "Los vanilla no subieron 3 niveles");
        ctx.assertTrue(max.applyAsInt("mending") == 1 && max.applyAsInt("silk_touch") == 1 && max.applyAsInt("infinity") == 1, "Subió uno de nivel único");
        var zombie = ctx.spawnEntity(EntityType.ZOMBIE, 1, 2, 1);
        ItemStack boots = new ItemStack(net.minecraft.item.Items.IRON_BOOTS);
        boots.addEnchantment(registry.getEntry(registry.get(Identifier.of("mimod", "stride"))), 2);
        zombie.equipStack(EquipmentSlot.FEET, boots);
        ctx.runAtTick(5, () -> {
            ctx.assertTrue(zombie.getAttributeValue(net.minecraft.entity.attribute.EntityAttributes.GENERIC_STEP_HEIGHT) > 1.5, "Zancada no sube la altura de paso");
            zombie.discard();
            ctx.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void oreApplesGiveTheirOreEffect(TestContext ctx) {
        ctx.assertTrue(com.mimod.ore.OreApples.NORMAL.size() == 12 && com.mimod.ore.OreApples.ENCHANTED.size() == 12, "Faltan manzanas de mena");
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        new ItemStack(com.mimod.ore.OreApples.NORMAL.get(com.mimod.ore.OreKind.DIAMOND)).finishUsing(ctx.getWorld(), player);
        var strength = player.getStatusEffect(net.minecraft.entity.effect.StatusEffects.STRENGTH);
        ctx.assertTrue(strength != null && strength.getAmplifier() == 0, "La manzana de diamante no da Fuerza I");
        new ItemStack(com.mimod.ore.OreApples.ENCHANTED.get(com.mimod.ore.OreKind.DIAMOND)).finishUsing(ctx.getWorld(), player);
        strength = player.getStatusEffect(net.minecraft.entity.effect.StatusEffects.STRENGTH);
        ctx.assertTrue(strength != null && strength.getAmplifier() == 1
                && player.getStatusEffect(net.minecraft.entity.effect.StatusEffects.ABSORPTION).getAmplifier() == 3, "La encantada no es más fuerte");
        new ItemStack(com.mimod.ore.OreApples.ENCHANTED.get(com.mimod.ore.OreKind.NETHERITE)).finishUsing(ctx.getWorld(), player);
        for (var effect : List.of(net.minecraft.entity.effect.StatusEffects.RESISTANCE, net.minecraft.entity.effect.StatusEffects.HEALTH_BOOST,
                net.minecraft.entity.effect.StatusEffects.FIRE_RESISTANCE)) {
            ctx.assertTrue(player.getStatusEffect(effect) != null && player.getStatusEffect(effect).getAmplifier() == 1, "Netherita encantada sin " + effect.getIdAsString());
        }
        for (var ore : List.of(com.mimod.ore.OreKind.UMBRITE, com.mimod.ore.OreKind.DRACONITE, com.mimod.ore.OreKind.RESONITE)) {
            ctx.assertTrue(ore.extra.size() >= 3, "La manzana de " + ore.id + " no tiene efectos extra");
        }
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void oreGolemsAreBuiltLikeTheIronGolem(TestContext ctx) {
        ctx.assertTrue(com.mimod.ore.OreGolems.TYPES.size() == 12, "Faltan gólems de mena");
        for (BlockPos rel : List.of(new BlockPos(2, 1, 2), new BlockPos(2, 2, 2), new BlockPos(1, 2, 2), new BlockPos(3, 2, 2))) {
            ctx.setBlockState(rel, Blocks.DIAMOND_BLOCK);
        }
        ctx.setBlockState(new BlockPos(2, 3, 2), Blocks.CARVED_PUMPKIN);
        var golems = ctx.getWorld().getEntitiesByType(com.mimod.ore.OreGolems.TYPES.get(com.mimod.ore.OreKind.DIAMOND),
                new Box(ctx.getAbsolutePos(BlockPos.ORIGIN)).expand(6), e -> true);
        ctx.assertTrue(golems.size() == 1 && golems.get(0).isPlayerCreated() && golems.get(0).getMaxHealth() == 150, "No se creó el gólem de diamante");
        ctx.expectBlock(Blocks.AIR, new BlockPos(2, 2, 2));
        var zombie = ctx.spawnEntity(EntityType.ZOMBIE, 1, 2, 1);
        var redstone = com.mimod.ore.OreGolems.TYPES.get(com.mimod.ore.OreKind.REDSTONE).create(ctx.getWorld());
        redstone.onHit(zombie);
        ctx.assertTrue(zombie.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.SLOWNESS), "El gólem de redstone no ralentiza");
        golems.forEach(net.minecraft.entity.Entity::discard);
        zombie.discard();
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void villageReputationChangesPricesAndRareTrades(TestContext ctx) {
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        var offers = new net.minecraft.village.TradeOfferList();
        offers.add(new net.minecraft.village.TradeOffer(new net.minecraft.village.TradedItem(net.minecraft.item.Items.EMERALD, 10),
                new ItemStack(net.minecraft.item.Items.BREAD), 12, 1, 0.05F));
        com.mimod.rpg.Reputation.prepare(offers, player);
        ctx.assertTrue(offers.size() == 1 && offers.get(0).getDisplayedFirstBuyItem().getCount() == 10, "Sin reputación no cambia nada");
        com.mimod.rpg.Reputation.add(player, 350);
        ctx.assertTrue(com.mimod.rpg.Reputation.standing(player) == com.mimod.rpg.Reputation.Standing.ALLY, "350 puntos = aliado");
        offers.get(0).clearSpecialPrice();
        com.mimod.rpg.Reputation.prepare(offers, player);
        ctx.assertTrue(offers.get(0).getDisplayedFirstBuyItem().getCount() == 8 && offers.size() == 3, "Aliado: -20 % y 2 tratos raros; hay " + offers.size());
        com.mimod.rpg.Reputation.cleanup(offers, player);
        ctx.assertTrue(offers.size() == 1, "Los tratos raros debían quitarse al cerrar");
        var villager = ctx.spawnEntity(EntityType.VILLAGER, 2, 2, 2);
        villager.damage(ctx.getWorld().getDamageSources().playerAttack(player), 1);
        ctx.assertTrue(com.mimod.rpg.Reputation.get(player) == 345, "Herir a un aldeano debía bajar 5: " + com.mimod.rpg.Reputation.get(player));
        com.mimod.rpg.Reputation.add(player, 300);
        ctx.assertTrue(com.mimod.rpg.Titles.has(player, com.mimod.rpg.Titles.Title.VILLAGE_HERO), "Héroe debía dar su título");
        // Leyenda (900): -35 % y tótem de la inmortalidad.
        com.mimod.rpg.Reputation.add(player, 300);
        ctx.assertTrue(com.mimod.rpg.Reputation.standing(player) == com.mimod.rpg.Reputation.Standing.LEGEND, "900 puntos = leyenda");
        ctx.assertTrue(com.mimod.rpg.Reputation.rareOffers(player).stream().anyMatch(o -> o.getSellItem().isOf(net.minecraft.item.Items.TOTEM_OF_UNDYING)), "Leyenda: falta el tótem");
        // Mal visto (-150): +50 % y aún comercia; odiado (-400): no comercia y los gólems atacan.
        com.mimod.rpg.Reputation.add(player, -com.mimod.rpg.Reputation.get(player) - 150);
        offers.get(0).clearSpecialPrice();
        com.mimod.rpg.Reputation.prepare(offers, player);
        ctx.assertTrue(com.mimod.rpg.Reputation.canTrade(player) && offers.get(0).getDisplayedFirstBuyItem().getCount() == 15,
                "Mal visto: +50 % (15); cuesta " + offers.get(0).getDisplayedFirstBuyItem().getCount());
        com.mimod.rpg.Reputation.add(player, -250);
        ctx.assertTrue(!com.mimod.rpg.Reputation.canTrade(player), "Odiado: no debería poder comerciar");
        var golem = ctx.spawnEntity(EntityType.IRON_GOLEM, 4, 2, 2);
        ctx.assertTrue(com.mimod.rpg.Reputation.angerGolems(player) >= 1 && golem.getTarget() == player, "Odiado: el gólem debía atacarte");
        golem.discard();
        com.mimod.rpg.Reputation.forgive(player);
        ctx.assertTrue(com.mimod.rpg.Reputation.get(player) == -390, "El perdón diario debía subir 10: " + com.mimod.rpg.Reputation.get(player));
        villager.discard();
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void weaponUpgradeReachesTenAndCanFail(TestContext ctx) {
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        player.getInventory().setStack(5, new ItemStack(ModItems.REFINING_CRYSTAL, 64));
        ItemStack sword = new ItemStack(net.minecraft.item.Items.DIAMOND_SWORD);
        for (int i = 0; i < 10; i++) {
            ctx.assertTrue(com.mimod.rpg.WeaponUpgrade.upgrade(player, sword, 0F) == com.mimod.rpg.WeaponUpgrade.Result.SUCCESS, "Falló la mejora " + i);
        }
        double bonus = sword.get(net.minecraft.component.DataComponentTypes.ATTRIBUTE_MODIFIERS).modifiers().stream()
                .filter(m -> m.modifier().id().getPath().equals("weapon_upgrade")).mapToDouble(m -> m.modifier().value()).sum();
        ctx.assertTrue(com.mimod.rpg.WeaponUpgrade.level(sword) == 10 && Math.abs(bonus - 6.0) < 0.001
                && player.getInventory().count(ModItems.REFINING_CRYSTAL) == 42, "+10 debía dar +6 de daño y costar 22 cristales: " + bonus);
        ctx.assertTrue(sword.get(net.minecraft.component.DataComponentTypes.ATTRIBUTE_MODIFIERS).modifiers().size() == 3, "Se perdió el daño base");
        ctx.assertTrue(com.mimod.rpg.Titles.has(player, com.mimod.rpg.Titles.Title.MASTER_SMITH), "+10 debía dar el título de maestro herrero");
        ctx.assertTrue(com.mimod.rpg.WeaponUpgrade.upgrade(player, sword, 0F) == com.mimod.rpg.WeaponUpgrade.Result.MAXED, "Pasó de +10");
        ItemStack pick = new ItemStack(net.minecraft.item.Items.IRON_PICKAXE);
        for (int i = 0; i < 3; i++) com.mimod.rpg.WeaponUpgrade.upgrade(player, pick, 0F);
        double speed = pick.get(net.minecraft.component.DataComponentTypes.ATTRIBUTE_MODIFIERS).modifiers().stream()
                .filter(m -> m.modifier().id().getPath().equals("tool_upgrade")).mapToDouble(m -> m.modifier().value()).sum();
        ctx.assertTrue(com.mimod.rpg.WeaponUpgrade.level(pick) == 3 && Math.abs(speed - 4.5) < 0.001, "el pico +3 debía picar más rápido: " + speed);
        com.mimod.rpg.WeaponUpgrade.setLevel(sword, 5);
        ctx.assertTrue(com.mimod.rpg.WeaponUpgrade.upgrade(player, sword, 0.99F) == com.mimod.rpg.WeaponUpgrade.Result.DOWNGRADE
                && com.mimod.rpg.WeaponUpgrade.level(sword) == 4, "Fallar desde +5 debía bajar a +4");
        com.mimod.rpg.WeaponUpgrade.setLevel(sword, 2);
        ctx.assertTrue(com.mimod.rpg.WeaponUpgrade.upgrade(player, sword, 0.95F) == com.mimod.rpg.WeaponUpgrade.Result.FAIL
                && com.mimod.rpg.WeaponUpgrade.level(sword) == 2, "Fallar desde +2 no baja");
        ctx.assertTrue(com.mimod.rpg.WeaponUpgrade.upgrade(player, new ItemStack(net.minecraft.item.Items.STICK), 0F)
                == com.mimod.rpg.WeaponUpgrade.Result.NOT_A_WEAPON, "Un palo no se mejora");
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void titlesAreShownAsTeamPrefix(TestContext ctx) {
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        ctx.assertTrue(com.mimod.rpg.Titles.cycle(player) == null, "Sin méritos no hay títulos");
        for (var line : com.mimod.rpg.Skills.Line.values()) com.mimod.rpg.Skills.add(player, line, 400);
        ctx.assertTrue(com.mimod.rpg.Titles.cycle(player) == com.mimod.rpg.Titles.Title.ADVENTURER, "Nivel total 25 debía dar Aventurero");
        var team = ctx.getWorld().getScoreboard().getScoreHolderTeam(player.getNameForScoreboard());
        ctx.assertTrue(team != null && team.getName().equals("mimod_title_adventurer"), "El título no está sobre el nombre");
        ctx.assertTrue(!com.mimod.rpg.Titles.has(player, com.mimod.rpg.Titles.Title.BOSS_HUNTER), "Cazajefes sin el logro");
        com.mimod.rpg.Titles.select(player, null);
        ctx.assertTrue(ctx.getWorld().getScoreboard().getScoreHolderTeam(player.getNameForScoreboard()) == null, "Quitar el título");
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void explorerJournalRecordsKills(TestContext ctx) {
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        var pig = ctx.spawnEntity(EntityType.PIG, 2, 2, 2);
        pig.damage(ctx.getWorld().getDamageSources().playerAttack(player), 100);
        var entry = com.mimod.rpg.Bestiary.entries(player).get("minecraft:pig");
        ctx.assertTrue(entry != null && entry.kills() == 1 && entry.health() == 10 && !entry.biomes().isEmpty(), "El diario no anotó al cerdo: " + entry);
        ctx.assertTrue(entry.drops().contains("minecraft:porkchop"), "No anotó el botín: " + entry.drops());
        ctx.getWorld().getEntitiesByClass(net.minecraft.entity.ItemEntity.class, new Box(ctx.getAbsolutePos(BlockPos.ORIGIN)).expand(8), e -> true)
                .forEach(net.minecraft.entity.Entity::discard);
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void skillLinesLevelIndependentlyWithoutCap(TestContext ctx) {
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        double damage = player.getAttributeValue(net.minecraft.entity.attribute.EntityAttributes.GENERIC_ATTACK_DAMAGE);
        com.mimod.rpg.Skills.add(player, com.mimod.rpg.Skills.Line.COMBAT, com.mimod.rpg.Skills.xpToNext(1) + 5);
        var p = com.mimod.rpg.Skills.progress(player);
        ctx.assertTrue(p.level(com.mimod.rpg.Skills.Line.COMBAT) == 2 && p.progress(com.mimod.rpg.Skills.Line.COMBAT) == 5, "Combate debía subir a nivel 2");
        ctx.assertTrue(p.level(com.mimod.rpg.Skills.Line.MAGIC) == 1 && p.level(com.mimod.rpg.Skills.Line.FARMING) == 1, "Las otras líneas no suben");
        ctx.assertTrue(player.getAttributeValue(net.minecraft.entity.attribute.EntityAttributes.GENERIC_ATTACK_DAMAGE) > damage, "Combate no da daño");
        com.mimod.rpg.Skills.add(player, com.mimod.rpg.Skills.Line.MAGIC, 5_000_000);
        ctx.assertTrue(com.mimod.rpg.Skills.level(player, com.mimod.rpg.Skills.Line.MAGIC) > 100, "Sin nivel máximo");
        ctx.assertTrue(Math.abs(com.mimod.rpg.Skills.cooldownMultiplier(player) - 0.6F) < 0.001F, "La ventaja de magia tiene tope del 40 %");
        ctx.assertTrue(com.mimod.rpg.Champions.playerLevel(player) == 2, "Los campeones escalan con el combate");
        com.mimod.rpg.Skills.add(player, com.mimod.rpg.Skills.Line.COMBAT, 5_000_000);
        // como una espada de diamante en la mano (+6)
        player.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_ATTACK_DAMAGE).addTemporaryModifier(
                new net.minecraft.entity.attribute.EntityAttributeModifier(Identifier.of("mimod", "test_sword"), 6,
                        net.minecraft.entity.attribute.EntityAttributeModifier.Operation.ADD_VALUE));
        double sword = player.getAttributeValue(net.minecraft.entity.attribute.EntityAttributes.GENERIC_ATTACK_DAMAGE);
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
        ctx.assertTrue(com.mimod.rpg.Skills.progress(player).xp(com.mimod.rpg.Skills.Line.COMBAT) == 10, "Matar un zombi (20 de vida) da 10 de combate");
        ctx.setBlockState(new BlockPos(3, 2, 3), com.mimod.farm.Farming.Crop.TOMATO.block.withAge(7));
        player.interactionManager.tryBreakBlock(ctx.getAbsolutePos(new BlockPos(3, 2, 3)));
        ctx.assertTrue(com.mimod.rpg.Skills.progress(player).xp(com.mimod.rpg.Skills.Line.FARMING) > 0, "Cosechar no subió agricultura");
        new ItemStack(net.minecraft.item.Items.STICK, 4).onCraftByPlayer(ctx.getWorld(), player, 4);
        ctx.assertTrue(com.mimod.rpg.Skills.progress(player).xp(com.mimod.rpg.Skills.Line.CRAFTING) == 4, "Fabricar no subió artesanía");
        player.applyEnchantmentCosts(new ItemStack(net.minecraft.item.Items.BOOK), 2);
        ctx.assertTrue(com.mimod.rpg.Skills.progress(player).xp(com.mimod.rpg.Skills.Line.MAGIC) == 20, "Encantar no subió magia");
        var villager = ctx.spawnEntity(EntityType.VILLAGER, new BlockPos(1, 2, 1));
        com.mimod.village.VillagerLife.change(villager, player, 5);
        ctx.assertTrue(com.mimod.rpg.Skills.progress(player).xp(com.mimod.rpg.Skills.Line.RELATIONS) == 10, "Hablar con aldeanos no subió relaciones");
        com.mimod.rpg.Skills.onTrade(player);
        ctx.assertTrue(com.mimod.rpg.Skills.progress(player).xp(com.mimod.rpg.Skills.Line.TRADE) == 4, "Comerciar no subió comercio");
        ctx.assertTrue(com.mimod.rpg.Skills.Line.forQuest(com.mimod.quest.Quest.Type.EXPLORE) == com.mimod.rpg.Skills.Line.EXPLORATION, "Explorar va a exploración");
        villager.discard();
        ctx.getWorld().getEntitiesByClass(net.minecraft.entity.ItemEntity.class, new Box(ctx.getAbsolutePos(BlockPos.ORIGIN)).expand(8), e -> true)
                .forEach(net.minecraft.entity.Entity::discard);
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
        ctx.setBlockState(rel, com.mimod.world.Dungeons.MAGE_ALTAR);
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        boolean[] sawMage = {false};
        ctx.runAtEveryTick(() -> {
            if (ctx.getBlockEntity(rel) instanceof com.mimod.world.Dungeons.CoreEntity core) {
                var alive = core.alive(ctx.getWorld());
                if (alive.stream().anyMatch(e -> e.getType() == ModEntities.ARCHMAGE && !e.getCommandTags().contains(com.mimod.entity.BossBarSupport.WEAKENED))) {
                    sawMage[0] = true;
                }
                alive.forEach(LivingEntity::kill);
                return;
            }
            ctx.assertTrue(sawMage[0], "El altar no invocó al archimago (sin debilitar)");
            ctx.assertTrue(ctx.getBlockEntity(rel) instanceof net.minecraft.block.entity.ChestBlockEntity chest && chest.getLootTable() != null,
                    "El altar no se convirtió en cofre con botín");
            for (String name : List.of("wizard_tower", "void_shipwreck", "sunken_temple")) {
                ctx.assertTrue(ctx.getWorld().getStructureTemplateManager().getTemplate(Identifier.of("mimod", name)).isPresent(), "Falta la plantilla " + name);
            }
            removePlayer(ctx, player);
            ctx.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void eclipseSummonsEveryBossWeakened(TestContext ctx) {
        var bosses = com.mimod.world.WorldEvents.eclipse(ctx.getWorld(), ctx.getAbsolutePos(new BlockPos(2, 2, 2)));
        ctx.assertTrue(bosses.size() == ModEntities.BOSSES.size(), "El eclipse no trajo a todos los jefes: " + bosses.size());
        for (var boss : bosses) {
            double base = boss.getAttributeBaseValue(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MAX_HEALTH);
            ctx.assertTrue(Math.abs(boss.getMaxHealth() - base / 2) < 0.01 && boss.getHealth() == boss.getMaxHealth()
                    && boss.getCommandTags().contains(com.mimod.entity.BossBarSupport.WEAKENED), "Jefe sin debilitar: " + boss.getType());
            boss.discard();
        }
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void firefoxBurnsAndOwlWarnsOfMonsters(TestContext ctx) {
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        var pig = ctx.spawnEntity(EntityType.PIG, 1, 2, 1);
        var fox = ctx.spawnEntity(com.mimod.entity.Mounts.FIRE_FOX, 3, 2, 3);
        ctx.assertTrue(!fox.kind().rideable() && fox.isFireImmune(), "El zorro de fuego no es mascota inmune al fuego");
        ctx.assertTrue(fox.tryAttack(pig) && pig.isOnFire(), "El zorro de fuego no quema");
        var owl = ctx.spawnEntity(com.mimod.entity.Mounts.OWL, 3, 2, 1);
        owl.setOwner(player);
        var zombie = ctx.spawnEntity(EntityType.ZOMBIE, 1, 2, 3);
        ctx.assertTrue(owl.warn(player) >= 1 && zombie.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.GLOWING), "El búho no avisa");
        List.of(pig, fox, owl, zombie).forEach(net.minecraft.entity.Entity::discard);
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 200)
    public void meteorFallsFromTheSkyAndHerbsExplainThemselves(TestContext ctx) {
        for (int x = 0; x <= 2; x++) for (int z = 0; z <= 2; z++) ctx.setBlockState(new BlockPos(x, 1, z), Blocks.STONE);
        BlockPos ground = ctx.getAbsolutePos(new BlockPos(1, 2, 1));
        var rock = com.mimod.world.WorldEvents.launchMeteor(ctx.getWorld(), ground);
        ctx.assertTrue(rock != null && rock.getY() > ground.getY() + 30, "El meteorito no empieza en el cielo");
        ctx.runAtTick(5, () -> ctx.assertTrue(rock.isAlive() && rock.getY() > ground.getY(), "El meteorito no está cayendo"));
        ctx.waitAndRun(60, () -> {
            ctx.assertTrue(!rock.isAlive(), "El meteorito no llegó al suelo");
            // Cae sobre lo primero que encuentra en su columna (en el área de prueba, el techo de barreras).
            var drops = ctx.getWorld().getEntitiesByClass(net.minecraft.entity.ItemEntity.class, new net.minecraft.util.math.Box(ground).expand(3, 12, 3), e -> true);
            ctx.assertTrue(!drops.isEmpty() && com.mimod.world.WorldEvents.fallingMeteors() == 0, "El meteorito no dejó su mineral al caer");
            drops.forEach(net.minecraft.entity.Entity::discard);
            for (var herb : List.of(com.mimod.farm.Farming.CHAMOMILE_ITEM, com.mimod.farm.Farming.HEALING_HERB_ITEM, com.mimod.farm.Farming.ALOE_ITEM, com.mimod.farm.Farming.HERBAL_REMEDY)) {
                var lines = new java.util.ArrayList<net.minecraft.text.Text>();
                herb.appendTooltip(new ItemStack(herb), net.minecraft.item.Item.TooltipContext.DEFAULT, lines, net.minecraft.item.tooltip.TooltipType.BASIC);
                ctx.assertTrue(!lines.isEmpty() && net.minecraft.util.Language.getInstance().hasTranslation(herb.getTranslationKey() + ".desc") || !lines.isEmpty(),
                        "Falta la descripción de " + herb);
            }
            ctx.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void bloodMoonSpawnsExtraStrongMonsters(TestContext ctx) {
        ctx.setBlockState(new BlockPos(1, 1, 1), Blocks.STONE);
        var mob = com.mimod.world.WorldEvents.bloodMoonSpawn(ctx.getWorld(), ctx.getAbsolutePos(new BlockPos(1, 2, 1)));
        ctx.assertTrue(mob != null && mob.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.STRENGTH), "La luna de sangre no hizo aparecer un monstruo fuerte");
        ctx.assertTrue(com.mimod.world.WorldEvents.bloodMoonSpawn(ctx.getWorld(), ctx.getAbsolutePos(new BlockPos(5, 2, 5))) == null, "Apareció sin suelo");
        mob.discard();
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void hirelingPanelFollowsExtendsAndFires(TestContext ctx) {
        for (int x = 0; x <= 9; x++) for (int z = 0; z <= 9; z++) ctx.setBlockState(new BlockPos(x, 1, z), Blocks.STONE);
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        player.getInventory().setStack(0, new ItemStack(net.minecraft.item.Items.EMERALD, 64));
        var worker = ctx.spawnEntity(com.mimod.village.Townsfolk.Job.MINER.type(), new BlockPos(7, 2, 7));
        ctx.assertTrue(worker.hire(player) && worker.daysLeft() == 3, "No se contrató");
        var menu = com.mimod.village.Townsfolk.menu(worker);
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
        List<String> drops = Registries.ITEM.getIds().stream().skip(500).limit(com.mimod.rpg.Bestiary.MAX_DROPS).map(Identifier::toString).toList();
        List<String> biomes = registries.get(RegistryKeys.BIOME).getIds().stream().limit(com.mimod.rpg.Bestiary.MAX_BIOMES).map(Identifier::toString).toList();
        var full = new java.util.HashMap<String, com.mimod.rpg.Bestiary.Entry>();
        for (Identifier id : Registries.ENTITY_TYPE.getIds()) full.put(id.toString(), new com.mimod.rpg.Bestiary.Entry(5000, 1024, drops, biomes));
        var buf = new net.minecraft.network.RegistryByteBuf(io.netty.buffer.Unpooled.buffer(), registries);
        com.mimod.rpg.Bestiary.PACKET_CODEC.encode(buf, full);
        ctx.assertTrue(full.size() > 250 && buf.readableBytes() < 32_000, "El diario lleno ocupa " + buf.readableBytes() + " bytes");
        ctx.assertTrue(full.equals(com.mimod.rpg.Bestiary.PACKET_CODEC.decode(buf)), "El diario llega distinto al cliente");
        // Lo mismo con todas las misiones hechas y todo explorado.
        buf.clear();
        var quests = new java.util.HashMap<String, Integer>();
        for (Quest quest : Quests.ALL) quests.put(quest.id(), 64);
        net.minecraft.network.codec.PacketCodecs.codec(com.mimod.quest.QuestProgress.CODEC).encode(buf, new com.mimod.quest.QuestProgress(quests, quests.keySet()));
        ctx.assertTrue(buf.readableBytes() < 32_000, "Las misiones ocupan " + buf.readableBytes() + " bytes");
        buf.clear();
        List<String> places = registries.get(RegistryKeys.BIOME).getIds().stream().map(Identifier::toString).toList(), structures = registries.get(RegistryKeys.STRUCTURE).getIds().stream().map(Identifier::toString).toList();
        net.minecraft.network.codec.PacketCodecs.codec(com.mimod.rpg.Skills.Progress.CODEC).encode(buf, new com.mimod.rpg.Skills.Progress(java.util.Map.of("COMBAT", 1), places, structures));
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
        var village = ctx.getWorld().getRegistryManager().get(RegistryKeys.STRUCTURE).get(Identifier.of("mimod", "medieval_village"));
        var monsters = village.getStructureSpawns().get(net.minecraft.entity.SpawnGroup.MONSTER);
        ctx.assertTrue(monsters != null && monsters.spawns().isEmpty()
                && monsters.boundingBox() == net.minecraft.world.StructureSpawns.BoundingBox.STRUCTURE, "En la aldea medieval siguen saliendo monstruos");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void lootEnchantedBooksAlwaysHaveEnchantments(TestContext ctx) {
        // enchant_randomly no encanta un «enchanted_book» (no es objeto encantable): salía vacío. Debe partir de un libro.
        var world = ctx.getWorld();
        var params = new net.minecraft.loot.context.LootContextParameterSet.Builder(world)
                .add(net.minecraft.loot.context.LootContextParameters.ORIGIN, Vec3d.ZERO).build(net.minecraft.loot.context.LootContextTypes.CHEST);
        int books = 0;
        for (String name : List.of("castle_throne", "grand_castle", "dungeon", "wind_temple", "sculk_cathedral", "biome_tower_forest")) {
            var table = world.getServer().getReloadableRegistries().getLootTable(
                    net.minecraft.registry.RegistryKey.of(RegistryKeys.LOOT_TABLE, Identifier.of("mimod", "chests/" + name)));
            for (int i = 0; i < 60; i++) {
                for (ItemStack stack : table.generateLoot(params)) {
                    if (!stack.isOf(net.minecraft.item.Items.ENCHANTED_BOOK)) continue;
                    books++;
                    ctx.assertTrue(!stack.getOrDefault(net.minecraft.component.DataComponentTypes.STORED_ENCHANTMENTS,
                            net.minecraft.component.type.ItemEnchantmentsComponent.DEFAULT).isEmpty(), "Libro encantado vacío en " + name);
                }
            }
        }
        ctx.assertTrue(books > 0, "No salió ningún libro encantado");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void treasureMapGivesOneMapPerClickAndSculkAbyssIsBrighter(TestContext ctx) {
        var player = ctx.createMockCreativeServerPlayerInWorld();
        player.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, new ItemStack(com.mimod.adventure.Adventures.TREASURE_MAP, 2));
        com.mimod.adventure.Adventures.TREASURE_MAP.use(ctx.getWorld(), player, net.minecraft.util.Hand.MAIN_HAND);
        ctx.assertTrue(player.getItemCooldownManager().isCoolingDown(com.mimod.adventure.Adventures.TREASURE_MAP), "El mapa del tesoro no espera entre clics");
        var sculk = ctx.getWorld().getServer().getWorld(net.minecraft.registry.RegistryKey.of(RegistryKeys.WORLD, Identifier.of("mimod", "sculk_abyss")));
        ctx.assertTrue(sculk != null && sculk.getDimension().ambientLight() >= 0.2F, "El Abismo de Sculk sigue muy oscuro");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void corruptedGolemGlowsAndWaveMobsStayNearTheCore(TestContext ctx) {
        var golem = ctx.spawnEntity(com.mimod.ore.OreGolems.CORRUPTED, 2, 2, 2);
        ctx.runAtTick(2, () -> {
            ctx.assertTrue(golem.isGlowing(), "El gólem corrupto no brilla");
            golem.discard();
        });
        // Un monstruo de la oleada que se aleja del núcleo vuelve a su lado.
        BlockPos core = new BlockPos(1, 1, 1);
        for (int x = -6; x <= 25; x++) for (int z = -6; z <= 7; z++) ctx.setBlockState(new BlockPos(x, 0, z), Blocks.STONE);
        ctx.setBlockState(core, com.mimod.world.Dungeons.CORE);
        var entity = (com.mimod.world.Dungeons.CoreEntity) ctx.getBlockEntity(core);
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
        var golem = ctx.spawnEntity(com.mimod.ore.OreGolems.CORRUPTED, 2, 2, 2);
        golem.setOre(com.mimod.ore.OreKind.DIAMOND);
        ctx.assertTrue(golem.getName().getString().contains("Diamond") && golem.texture().getPath().endsWith("corrupted_golem_diamond.png"),
                "Nombre o textura mal: " + golem.getName().getString());
        var pig = ctx.spawnEntity(EntityType.PIG, 1, 2, 1);
        ctx.assertTrue(golem.tryAttack(pig) && pig.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.WITHER), "El gólem corrupto no marchita");
        pig.discard();
        golem.kill();
        int blocks = ctx.getWorld().getEntitiesByClass(net.minecraft.entity.ItemEntity.class, new Box(ctx.getAbsolutePos(BlockPos.ORIGIN)).expand(8),
                e -> e.getStack().isOf(net.minecraft.item.Items.DIAMOND_BLOCK)).stream().mapToInt(e -> e.getStack().getCount()).sum();
        ctx.assertTrue(blocks >= 2 && blocks <= 4, "Debía soltar 2-4 bloques de diamante: " + blocks);
        var guardian = ctx.spawnEntity(ModEntities.VOID_GUARDIAN, 3, 2, 3);
        var target = ctx.spawnEntity(EntityType.PIG, 1, 2, 3);
        ctx.assertTrue(guardian.getMaxHealth() == 50 && guardian.tryAttack(target) && target.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.WITHER),
                "El guardián del vacío no es más fuerte o no marchita");
        guardian.discard();
        target.discard();
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void oreBagCollectsStonesAndEmpties(TestContext ctx) {
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        player.getInventory().selectedSlot = 0;
        player.getInventory().setStack(0, new ItemStack(com.mimod.item.ModItems.ORE_BAG));
        ItemStack bag = player.getInventory().getStack(0);
        ctx.assertTrue(player.getInventory().insertStack(new ItemStack(net.minecraft.item.Items.COBBLESTONE, 40))
                && player.getInventory().insertStack(new ItemStack(net.minecraft.item.Items.RAW_IRON, 5)), "No entró en la bolsa");
        ctx.assertTrue(com.mimod.item.OreBagItem.total(bag) == 45 && player.getInventory().count(net.minecraft.item.Items.COBBLESTONE) == 0,
                "La bolsa no guardó la piedra: " + com.mimod.item.OreBagItem.contents(bag));
        player.getInventory().insertStack(new ItemStack(net.minecraft.item.Items.STICK, 3));
        ctx.assertTrue(player.getInventory().count(net.minecraft.item.Items.STICK) == 3 && com.mimod.item.OreBagItem.total(bag) == 45, "Guardó un palo");
        bag.use(ctx.getWorld(), player, net.minecraft.util.Hand.MAIN_HAND);
        ctx.assertTrue(com.mimod.item.OreBagItem.total(bag) == 0 && player.getInventory().count(net.minecraft.item.Items.COBBLESTONE) == 40,
                "La bolsa no se vació");
        // Niveles: cada uno guarda el doble y se mejora en la herrería conservando lo que lleva.
        var bags = com.mimod.item.ModItems.ORE_BAGS;
        ctx.assertTrue(bags.size() == 6 && com.mimod.item.OreBagItem.capacity(new ItemStack(bags.get(5))) == 32 * com.mimod.item.OreBagItem.capacity(new ItemStack(bags.get(0))),
                "Los niveles de la bolsa no duplican la capacidad");
        player.getInventory().insertStack(new ItemStack(net.minecraft.item.Items.COBBLESTONE, 10));
        var upgrade = new net.minecraft.recipe.input.SmithingRecipeInput(new ItemStack(net.minecraft.item.Items.CHEST), bag, new ItemStack(net.minecraft.item.Items.IRON_BLOCK));
        var recipe = ctx.getWorld().getRecipeManager().getFirstMatch(net.minecraft.recipe.RecipeType.SMITHING, upgrade, ctx.getWorld());
        ctx.assertTrue(recipe.isPresent(), "No hay mejora de la bolsa en la herrería");
        ItemStack iron = recipe.get().value().craft(upgrade, ctx.getWorld().getRegistryManager());
        ctx.assertTrue(iron.isOf(bags.get(1)) && com.mimod.item.OreBagItem.total(iron) == 10, "La mejora perdió el contenido");
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void modAdvancementsAreLoaded(TestContext ctx) {
        var loader = ctx.getWorld().getServer().getAdvancementLoader();
        for (String name : List.of("root", "void_lands", "boss_hunter", "archmage", "sunken_temple", "tamer", "ore_golem", "corrupted_golem", "ore_bag",
                "enchanted_apple", "sky_realm", "sea_abyss", "dusk_forest", "piglin_king", "crystal_golem", "champion", "married")) {
            ctx.assertTrue(loader.get(Identifier.of("mimod", name)) != null, "Falta el logro " + name);
        }
        var boss = loader.get(Identifier.of("mimod", "boss_hunter")).value();
        ctx.assertTrue(boss.requirements().getLength() == 6 && boss.rewards().experience() == 1000, "Cazajefes mal configurado");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 600)
    public void dungeonCoreSpawnsWavesAndBecomesAChest(TestContext ctx) {
        BlockPos rel = new BlockPos(2, 1, 2);
        ctx.setBlockState(rel, com.mimod.world.Dungeons.CORE);
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        int[] maxWave = {0};
        ctx.runAtEveryTick(() -> {
            if (ctx.getBlockEntity(rel) instanceof com.mimod.world.Dungeons.CoreEntity core) {
                maxWave[0] = Math.max(maxWave[0], core.wave());
                core.alive(ctx.getWorld()).forEach(LivingEntity::kill);
                return;
            }
            ctx.assertTrue(maxWave[0] == com.mimod.world.Dungeons.TOTAL_WAVES && maxWave[0] == 6, "No pasó por las 6 oleadas: " + maxWave[0]);
            ctx.assertTrue(ctx.getBlockEntity(rel) instanceof net.minecraft.block.entity.ChestBlockEntity chest && chest.getLootTable() != null,
                    "El núcleo no se convirtió en cofre con botín");
            ctx.assertTrue(ctx.getWorld().getRegistryManager().get(RegistryKeys.STRUCTURE).containsId(Identifier.of("mimod", "dungeon")),
                    "No existe la estructura de mazmorra");
            removePlayer(ctx, player);
            ctx.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void appearanceMirrorChangesTheArmorLook(TestContext ctx) {
        var player = survivalPlayer(ctx, 2);
        ItemStack chest = new ItemStack(Items.NETHERITE_CHESTPLATE);
        player.equipStack(net.minecraft.entity.EquipmentSlot.CHEST, chest);
        ctx.assertTrue(com.mimod.item.Appearance.use(player, new ItemStack(Items.IRON_HELMET)) == 0, "Acepta una pieza de otro hueco");
        ctx.assertTrue(com.mimod.item.Appearance.use(player, new ItemStack(Items.GOLDEN_CHESTPLATE)) == 1
                && com.mimod.item.Appearance.visible(player.getEquippedStack(net.minecraft.entity.EquipmentSlot.CHEST)).isOf(Items.GOLDEN_CHESTPLATE),
                "No toma el aspecto");
        ctx.assertTrue(player.getEquippedStack(net.minecraft.entity.EquipmentSlot.CHEST).isOf(Items.NETHERITE_CHESTPLATE), "Cambia la pieza de verdad");
        player.setSneaking(true);
        ctx.assertTrue(com.mimod.item.Appearance.use(player, ItemStack.EMPTY) == 1
                && com.mimod.item.Appearance.visible(player.getEquippedStack(net.minecraft.entity.EquipmentSlot.CHEST)).isOf(Items.NETHERITE_CHESTPLATE),
                "Agachado no quita el aspecto");
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void bossTexturesAreHighResolution(TestContext ctx) {
        List<String> low = new java.util.ArrayList<>();
        java.util.List<String> bosses = new java.util.ArrayList<>(com.mimod.item.BossFragments.BOSSES);
        bosses.addAll(List.of("realm_devourer", "great_worm", "highland_troll", "sculk_horror", "crystal_golem"));
        for (String boss : bosses) {
            java.nio.file.Path rig = res("assets/mimod/rigs/" + boss + ".json");
            java.nio.file.Path png = res("assets/mimod/textures/entity/" + boss + ".png");
            if (png == null) {
                low.add(boss + " (sin textura)");
                continue;
            }
            try {
                int width = java.nio.ByteBuffer.wrap(java.nio.file.Files.readAllBytes(png), 16, 4).getInt();
                int model = rig == null ? 128 : json(rig).getAsJsonArray("texture").get(0).getAsInt();   // dragón abisal: modelo propio de 128
                if (width != 2 * model) low.add(boss + " " + width + "/" + model);
            } catch (java.io.IOException e) {
                low.add(boss + " " + e.getMessage());
            }
        }
        ctx.assertTrue(low.isEmpty(), "Jefes sin textura doble: " + low);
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
            int walking = (int) ctx.getWorld().getEntitiesByClass(net.minecraft.entity.passive.CowEntity.class, golem.getBoundingBox().expand(8), c -> !c.getNavigation().isIdle()).size();
            int fled = com.mimod.entity.BigCreatures.scare(golem, 8);
            ctx.assertTrue(fled > 0 && fled <= com.mimod.entity.BigCreatures.MAX_PATHS + walking, "Huyen " + fled + " de una vez");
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
        ctx.assertTrue(com.mimod.world.PlayerHome.goHome(player) != null, "Vuelve a casa sin tenerla");
        for (BlockPos p : java.util.List.of(second, stone)) {
            world.setBlockState(p, com.mimod.world.PlayerHome.HOME_STONE.getDefaultState());
            com.mimod.world.PlayerHome.claim(player, p);
        }
        var home = com.mimod.world.PlayerHome.of(player);
        ctx.assertTrue(home != null && home.getPos().equals(stone)
                && ((com.mimod.world.PlayerHome.HomeEntity) world.getBlockEntity(second)).owner() == null, "Tiene dos casas o ninguna");
        world.removeBlock(second, false);
        var before = home.rescan(); // los tests vecinos pueden tener muebles a menos de 8 bloques
        var furniture = java.util.List.of(Blocks.CHEST, Blocks.FURNACE, Blocks.BOOKSHELF, Blocks.CRAFTING_TABLE, Blocks.GLASS, Blocks.GLOWSTONE,
                Blocks.ENCHANTING_TABLE, Blocks.CAMPFIRE, Blocks.OAK_STAIRS, Blocks.WHITE_CARPET, Blocks.POTTED_POPPY, com.mimod.decor.Supplies.JAR);
        for (int i = 0; i < furniture.size(); i++) world.setBlockState(stone.add(-3 + i % 6, 0, i < 6 ? -3 : -2), furniture.get(i).getDefaultState(), 2 | 16);
        var after = home.rescan();
        var placed = java.util.EnumSet.complementOf(java.util.EnumSet.of(com.mimod.world.PlayerHome.Comfort.BED, com.mimod.world.PlayerHome.Comfort.DOOR,
                com.mimod.world.PlayerHome.Comfort.GARDEN));
        ctx.assertTrue(before.size() < 12 && after.containsAll(placed) && home.level() == com.mimod.world.PlayerHome.MAX_LEVEL, "Comodidades: " + before + " -> " + after);
        // protección: el creeper no rompe dentro, sí fuera
        BlockPos out = stone.up(com.mimod.world.PlayerHome.RADIUS + 6), in = stone.up(6);
        for (BlockPos p : java.util.List.of(in, out)) {
            world.setBlockState(p, Blocks.DIRT.getDefaultState(), 2);
            world.createExplosion(null, p.getX() + 0.5, p.getY() + 1.2, p.getZ() + 0.5, 2F, net.minecraft.world.World.ExplosionSourceType.BLOCK);
        }
        ctx.assertTrue(world.getBlockState(in).isOf(Blocks.DIRT) && world.getBlockState(out).isAir(), "La explosión rompe dentro de casa o no rompe fuera");
        var zombie = EntityType.ZOMBIE.create(world);
        zombie.refreshPositionAndAngles(in, 0, 0);
        ctx.assertFalse(zombie.canSpawn(world, net.minecraft.entity.SpawnReason.NATURAL), "Aparecen monstruos en casa");
        // ventajas y vuelta
        com.mimod.world.PlayerHome.comfort(player);
        ctx.assertTrue(player.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.RESISTANCE) && com.mimod.world.PlayerHome.rest(player)
                && player.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.ABSORPTION), "La casa no da ventajas");
        player.teleport(world, stone.getX(), stone.getY() + 60, stone.getZ(), 0, 0);
        ctx.assertTrue(com.mimod.world.PlayerHome.goHome(player) == null && player.getBlockPos().isWithinDistance(stone, 4), "/casa no lleva a casa");
        ctx.assertTrue(com.mimod.world.PlayerHome.goHome(player) != null, "/casa sin espera");
        world.removeBlock(stone, false);
        ctx.assertTrue(com.mimod.world.PlayerHome.of(player) == null && !com.mimod.world.PlayerHome.protects(world, stone), "La casa sigue tras romper la piedra");
        world.removeBlock(in, false);
        removePlayer(ctx, player);
        ctx.complete();
    }

    /** Estaciones: orden y duración, cultivos, nieve de invierno que cuaja y se derrite, y colores. */
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void seasonsChangeCropsSnowAndColors(TestContext ctx) {
        var spring = com.mimod.world.Seasons.Season.SPRING;
        ctx.assertTrue(com.mimod.world.Seasons.at(0, 10) == spring && com.mimod.world.Seasons.at(10 * 24000L, 10) == com.mimod.world.Seasons.Season.SUMMER
                && com.mimod.world.Seasons.at(39 * 24000L, 10) == com.mimod.world.Seasons.Season.WINTER && com.mimod.world.Seasons.at(40 * 24000L, 10) == spring
                && com.mimod.world.Seasons.at(5, 0) == null && com.mimod.world.Seasons.daysLeft(9 * 24000L, 10) == 1, "Orden o duración de las estaciones");
        ServerWorld world = ctx.getWorld();
        long time = world.getTimeOfDay();
        BlockPos farm = ctx.getAbsolutePos(new BlockPos(2, 1, 2)), crop = farm.up();
        var wheat = (net.minecraft.block.CropBlock) Blocks.WHEAT;
        for (int y = 2; y < 12; y++) world.setBlockState(farm.up(y), Blocks.AIR.getDefaultState(), 2 | 16);
        try {
            int[] grown = new int[4];
            for (var season : com.mimod.world.Seasons.Season.values()) {
                com.mimod.world.Seasons.skipTo(world, season);
                ctx.assertTrue(com.mimod.world.Seasons.current(world) == season, "skipTo no llega a " + season);
                for (int i = 0; i < 3000; i++) {
                    world.setBlockState(farm, Blocks.FARMLAND.getDefaultState().with(net.minecraft.block.FarmlandBlock.MOISTURE, 7), 2 | 16);
                    world.setBlockState(crop, wheat.getDefaultState(), 2 | 16);
                    world.getBlockState(crop).randomTick(world, crop, world.random);
                    grown[season.ordinal()] += wheat.getAge(world.getBlockState(crop));
                }
            }
            ctx.assertTrue(grown[0] > grown[1] && grown[1] > grown[2] && grown[2] > grown[3] * 1.4, "Crecimiento por estación: " + java.util.Arrays.toString(grown));
            // otoño: cerca de la mitad de las cosechas dan un trigo de más; en las demás, ninguna
            com.mimod.world.Seasons.skipTo(world, com.mimod.world.Seasons.Season.AUTUMN);
            int extra = 0;
            for (int i = 0; i < 200; i++) if (com.mimod.world.Seasons.autumnCrop(world, crop, wheat.withAge(7)).isOf(Items.WHEAT)) extra++;
            ctx.assertTrue(extra > 60 && extra < 140 && com.mimod.world.Seasons.autumnCrop(world, crop, wheat.withAge(3)).isEmpty(), "Extra de otoño: " + extra);
            com.mimod.world.Seasons.skipTo(world, spring);
            ctx.assertTrue(com.mimod.world.Seasons.autumnCrop(world, crop, wheat.withAge(7)).isEmpty(), "Extra fuera de otoño");
            // nieve
            world.setBlockState(farm, Blocks.STONE.getDefaultState(), 2);
            world.setBlockState(crop, Blocks.AIR.getDefaultState(), 2);
            ctx.assertTrue(com.mimod.world.Seasons.settles(world, crop) && !com.mimod.world.Seasons.settles(world, farm), "La nieve no cuaja donde debe");
            var plains = world.getRegistryManager().get(RegistryKeys.BIOME).get(net.minecraft.world.biome.BiomeKeys.PLAINS);
            var desert = world.getRegistryManager().get(RegistryKeys.BIOME).get(net.minecraft.world.biome.BiomeKeys.DESERT);
            ctx.assertTrue(com.mimod.world.Seasons.isTemperate(plains) && !com.mimod.world.Seasons.isTemperate(desert), "Biomas templados mal elegidos");
            world.setBlockState(crop, Blocks.SNOW.getDefaultState().with(net.minecraft.block.SnowBlock.LAYERS, 2), 2);
            boolean temperateHere = com.mimod.world.Seasons.isTemperate(world.getBiome(crop).value());
            world.getBlockState(crop).randomTick(world, crop, world.random);
            world.getBlockState(crop).randomTick(world, crop, world.random);
            ctx.assertTrue(world.getBlockState(crop).isAir() == temperateHere, "La nieve no se derrite en primavera");
        } finally {
            world.setTimeOfDay(time);
            world.getEntitiesByClass(net.minecraft.entity.ItemEntity.class, new net.minecraft.util.math.Box(crop).expand(4), e -> true).forEach(net.minecraft.entity.Entity::discard);
        }
        for (var season : com.mimod.world.Seasons.Season.values())
            ctx.assertTrue(com.mimod.world.Seasons.tint(season, 0x59AE30, true) >>> 24 == 0, "Color fuera de rango en " + season);
        ctx.assertTrue(com.mimod.world.Seasons.tint(com.mimod.world.Seasons.Season.SUMMER, 0x59AE30, true) == 0x59AE30
                && (com.mimod.world.Seasons.tint(com.mimod.world.Seasons.Season.AUTUMN, 0x59AE30, true) >> 16) > 0xA0, "Las hojas de otoño no son naranjas");
        ctx.complete();
    }

    /** La guía se da una vez, cada capítulo tiene texto con sus teclas e icono, y los primeros pasos se marcan solos. */
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void guideBookTracksTheFirstSteps(TestContext ctx) throws java.io.IOException {
        var lang = com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(res("assets/mimod/lang/es_es.json"))).getAsJsonObject();
        for (var chapter : com.mimod.quest.Guide.CHAPTERS) {
            ctx.assertTrue(lang.has(chapter.key()) && lang.has(chapter.key() + ".text"), "Capítulo sin texto: " + chapter.id());
            int slots = lang.get(chapter.key() + ".text").getAsString().split("%s", -1).length - 1;
            ctx.assertTrue(slots == chapter.keys().size(), chapter.id() + ": " + slots + " huecos y " + chapter.keys().size() + " teclas");
            ctx.assertTrue(chapter.keys().stream().allMatch(k -> lang.has("key.mimod." + k)), "Tecla sin nombre en " + chapter.id());
            ctx.assertTrue(Registries.ITEM.containsId(Identifier.of(chapter.icon())), "Icono inexistente: " + chapter.icon());
        }
        for (var step : com.mimod.quest.Guide.FirstStep.values()) ctx.assertTrue(lang.has(step.key()), "Paso sin texto: " + step);
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        player.getInventory().clear();
        com.mimod.quest.Guide.give(player);
        int before = player.getInventory().count(com.mimod.item.ModItems.GUIDE_BOOK);
        ctx.assertTrue(!com.mimod.quest.Guide.give(player) && player.getInventory().count(com.mimod.item.ModItems.GUIDE_BOOK) == before, "La guía se da dos veces");
        ctx.assertTrue(com.mimod.quest.Guide.doneBits(player) == 0, "Pasos hechos de fábrica: " + com.mimod.quest.Guide.doneBits(player));
        com.mimod.artifact.Artifacts.inventory(player).setStack(0, new ItemStack(Items.STICK));
        com.mimod.magic.Magic.learn(player, com.mimod.magic.Magic.Spell.FIREBALL);
        int bits = com.mimod.quest.Guide.doneBits(player);
        ctx.assertTrue(com.mimod.quest.Guide.FirstStep.ARTIFACT.in(bits) && com.mimod.quest.Guide.FirstStep.SPELL.in(bits)
                && !com.mimod.quest.Guide.FirstStep.BOSS.in(bits), "Los pasos no se marcan: " + bits);
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void skillTreeAndArmorRequirements(TestContext ctx) {
        ItemStack ultimateStack = new ItemStack(com.mimod.item.BossFragments.ULTIMATE_ARMOR.get(1));
        int iron = com.mimod.rpg.ArmorRequirements.requirement(new ItemStack(Items.IRON_CHESTPLATE));
        int diamond = com.mimod.rpg.ArmorRequirements.requirement(new ItemStack(Items.DIAMOND_CHESTPLATE));
        int netherite = com.mimod.rpg.ArmorRequirements.requirement(new ItemStack(Items.NETHERITE_HELMET));
        int ultimate = com.mimod.rpg.ArmorRequirements.requirement(ultimateStack);
        ctx.assertTrue(iron == 0 && diamond > 0 && netherite > diamond && ultimate > netherite,
                "Requisitos raros: " + iron + " " + diamond + " " + netherite + " " + ultimate);
        var option = com.mimod.config.ServerConfig.Option.ARMOR_REQUIREMENTS;
        com.mimod.config.ServerConfig.set(ctx.getWorld().getServer(), option, 0);
        int off = com.mimod.rpg.ArmorRequirements.requirement(ultimateStack);
        com.mimod.config.ServerConfig.set(ctx.getWorld().getServer(), option, 1);
        ctx.assertTrue(off == 0, "La opción no apaga los requisitos");
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        player.equipStack(EquipmentSlot.CHEST, new ItemStack(Items.NETHERITE_CHESTPLATE));
        ctx.assertTrue(com.mimod.rpg.ArmorRequirements.penalize(player) == 1 && player.hasStatusEffect(StatusEffects.SLOWNESS), "La armadura no pesa");
        ctx.assertTrue(com.mimod.rpg.SkillTree.points(player) == 0 && !com.mimod.rpg.SkillTree.learn(player, "strength"), "Aprende sin puntos");
        com.mimod.rpg.Skills.add(player, com.mimod.rpg.Skills.Line.COMBAT, 20000);
        ctx.assertTrue(com.mimod.rpg.ArmorRequirements.unmet(player) == 0, "Con nivel sigue pesando");
        int points = com.mimod.rpg.SkillTree.points(player);
        ctx.assertTrue(!com.mimod.rpg.SkillTree.learn(player, "vitality"), "Aprende sin el nodo anterior");
        ctx.assertTrue(com.mimod.rpg.SkillTree.learn(player, "strength") && com.mimod.rpg.SkillTree.points(player) == points - 1, "No gasta el punto");
        ctx.assertTrue(player.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_ATTACK_DAMAGE)
                .getModifier(Identifier.of("mimod", "tree_strength")) != null, "Fuerza sin modificador");
        ctx.assertTrue(com.mimod.rpg.SkillTree.learn(player, "vitality") && com.mimod.rpg.SkillTree.learn(player, "bearer")
                && com.mimod.rpg.ArmorRequirements.requirement(player, ultimateStack) == ultimate - com.mimod.rpg.SkillTree.BEARER_REDUCTION,
                "El portador no baja el requisito");
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void petsLearnAbilitiesWithLevel(TestContext ctx) {
        ctx.assertTrue(com.mimod.entity.PetAbilities.known(1, 5, false).isEmpty(), "Nivel 1 ya sabe algo");
        ctx.assertTrue(com.mimod.entity.PetAbilities.known(5, 5, false).size() == 3, "Al máximo no sabe todo");
        ctx.assertTrue(!com.mimod.entity.PetAbilities.known(10, 10, true).contains(com.mimod.entity.PetAbilities.Ability.BREATH), "El dragón repite aliento");
        var all = com.mimod.entity.PetAbilities.known(5, 5, false);
        ctx.assertTrue(com.mimod.entity.PetAbilities.choose(all, 4) == com.mimod.entity.PetAbilities.Ability.ROAR, "Con muchos enemigos no ruge");
        ctx.assertTrue(com.mimod.entity.PetAbilities.choose(all, 1) == com.mimod.entity.PetAbilities.Ability.BREATH, "Con uno no usa aliento");
        ctx.assertTrue(com.mimod.entity.PetAbilities.choose(com.mimod.entity.PetAbilities.known(2, 5, false), 1) == com.mimod.entity.PetAbilities.Ability.CHARGE, "No embiste");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void endlessTowerGetsHarderAndHasBosses(TestContext ctx) {
        ctx.assertTrue(com.mimod.world.EndlessTower.mobCount(1) == 3 && com.mimod.world.EndlessTower.mobCount(15) > 3
                && com.mimod.world.EndlessTower.mobCount(999) == 12, "Número de monstruos raro");
        ctx.assertTrue(com.mimod.world.EndlessTower.mobLevel(30) > com.mimod.world.EndlessTower.mobLevel(1), "El nivel no sube");
        ctx.assertTrue(com.mimod.world.EndlessTower.isBossFloor(5) && !com.mimod.world.EndlessTower.isBossFloor(4), "Pisos de jefe mal");
        ServerWorld world = ctx.getWorld();
        BlockPos origin = ctx.getAbsolutePos(new BlockPos(0, 2, 0));
        com.mimod.world.EndlessTower.buildFloor(world, origin, 5);
        ctx.assertTrue(!world.getBlockState(origin.down()).isAir() && world.getBlockState(origin.add(2, 1, 2)).isAir(), "La sala no se construye");
        var mobs = com.mimod.world.EndlessTower.spawnFloor(world, origin, 5, world.random);
        ctx.assertTrue(mobs.size() == com.mimod.world.EndlessTower.mobCount(5) + 1, "El piso 5 no trae jefe: " + mobs.size());
        ctx.assertTrue(mobs.stream().allMatch(m -> m.getCommandTags().contains(com.mimod.world.EndlessTower.TAG)), "Monstruos sin marca");
        mobs.forEach(net.minecraft.entity.Entity::discard);
        ctx.assertTrue(com.mimod.world.EndlessTower.reward(10).size() >= 2, "El piso de jefe no da premio extra");
        var player = survivalPlayer(ctx, 2);
        ctx.assertTrue(com.mimod.world.EndlessTower.record(player, 7) && !com.mimod.world.EndlessTower.record(player, 3)
                && player.getAttachedOrElse(com.mimod.world.EndlessTower.BEST, 0) == 7, "El récord no se guarda");
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void healthWeaponsCountFromTheInventory(TestContext ctx) {
        var player = survivalPlayer(ctx, 2);
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        sword.set(net.minecraft.component.DataComponentTypes.ATTRIBUTE_MODIFIERS, net.minecraft.component.type.AttributeModifiersComponent.builder()
                .add(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MAX_HEALTH, new net.minecraft.entity.attribute.EntityAttributeModifier(
                        Identifier.of("mimod", "test_hp"), 4, net.minecraft.entity.attribute.EntityAttributeModifier.Operation.ADD_VALUE),
                        net.minecraft.component.type.AttributeModifierSlot.MAINHAND).build());
        player.getInventory().selectedSlot = 0;
        player.getInventory().main.set(5, sword);
        float base = player.getMaxHealth();
        com.mimod.item.CraftRarity.applyCarriedHealth(player);
        ctx.assertTrue(player.getMaxHealth() == base + 4, "La vida del arma no cuenta en el inventario: " + player.getMaxHealth());
        player.getInventory().main.set(5, ItemStack.EMPTY);
        player.getInventory().main.set(0, sword);
        com.mimod.item.CraftRarity.applyCarriedHealth(player);
        ctx.assertTrue(player.getMaxHealth() == base, "Cuenta doble el arma de la mano");
        for (int i = 1; i < 36; i++) player.getInventory().main.set(i, sword.copy());
        com.mimod.item.CraftRarity.applyCarriedHealth(player);
        int cap = 2 * com.mimod.config.ServerConfig.get(com.mimod.config.ServerConfig.Option.CARRIED_HEARTS);
        ctx.assertTrue(player.getMaxHealth() == base + cap, "La vida del inventario no tiene tope: " + player.getMaxHealth());
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void worldEventsRollAndApplyTheirEffects(TestContext ctx) {
        var counts = new java.util.HashMap<String, Integer>();
        var random = net.minecraft.util.math.random.Random.create(3);
        for (int i = 0; i < 2000; i++) counts.merge(String.valueOf(com.mimod.world.WorldEvents.roll(random)), 1, Integer::sum);
        ctx.assertTrue(counts.size() == 7 && counts.get("null") > 1050, "Reparto de eventos raro: " + counts);
        int early = 0, late = 0;
        for (int i = 0; i < 2000; i++) {
            var a = com.mimod.world.WorldEvents.roll(random, 0);
            var b = com.mimod.world.WorldEvents.roll(random, 5);
            if (a == com.mimod.world.WorldEvents.Type.BLOOD_MOON || a == com.mimod.world.WorldEvents.Type.VOID_INVASION) early++;
            if (b == com.mimod.world.WorldEvents.Type.BLOOD_MOON || b == com.mimod.world.WorldEvents.Type.VOID_INVASION) late++;
        }
        ctx.assertTrue(late > early * 2, "Los eventos con monstruos no aumentan con los días: " + early + " → " + late);
        ctx.assertTrue(com.mimod.world.DimensionEvents.odds("overworld", 5) < com.mimod.world.DimensionEvents.odds("overworld", 0)
                && com.mimod.world.DimensionEvents.odds("void_lands", 5) >= 4, "Las hordas de dimensión no aumentan con los días");
        ServerWorld world = ctx.getWorld();
        var zombie = ctx.spawnEntity(EntityType.ZOMBIE, 1, 2, 1);
        com.mimod.world.WorldEvents.bloodMoon(zombie);
        ctx.assertTrue(zombie.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.STRENGTH), "La luna de sangre no fortalece");
        zombie.discard();
        ctx.setBlockState(new BlockPos(3, 1, 3), Blocks.STONE);
        BlockPos ground = ctx.getAbsolutePos(new BlockPos(3, 2, 3));
        var drop = com.mimod.world.WorldEvents.meteor(world, ground);
        ctx.assertTrue(!drop.getStack().isEmpty() && world.getBlockState(ground.down()).isOf(Blocks.MAGMA_BLOCK), "El meteorito no deja mineral ni magma");
        drop.discard();
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        int spawned = com.mimod.world.WorldEvents.invade(world, player);
        var invaders = world.getEntitiesByClass(MobEntity.class, player.getBoundingBox().expand(48),
                e -> e.getCommandTags().contains(com.mimod.world.WorldEvents.INVADER_TAG));
        ctx.assertTrue(spawned >= 1 && invaders.size() >= spawned, "La invasión no trae enemigos del vacío");
        invaders.forEach(MobEntity::discard);
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void explorerCompassSearchesModStructures(TestContext ctx) {
        var structures = ctx.getWorld().getRegistryManager().get(RegistryKeys.STRUCTURE);
        var tag = structures.getEntryList(com.mimod.world.Dungeons.EXPLORABLE);
        ctx.assertTrue(tag.isPresent() && tag.get().size() == 68, "La etiqueta mimod:explorable no tiene las 68 estructuras");
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        player.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, new ItemStack(com.mimod.world.Dungeons.EXPLORER_COMPASS));
        player.getMainHandStack().use(ctx.getWorld(), player, net.minecraft.util.Hand.MAIN_HAND);
        ctx.assertTrue(player.getItemCooldownManager().isCoolingDown(com.mimod.world.Dungeons.EXPLORER_COMPASS), "La brújula no se usó");
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 2400)
    public void unemployedVillagerTakesTheTotemAltar(TestContext ctx) {
        var pois = ctx.getWorld().getRegistryManager().get(RegistryKeys.POINT_OF_INTEREST_TYPE);
        for (var key : List.of(com.mimod.village.ModVillagers.JEWELER_POI, com.mimod.village.ModVillagers.TOTEM_CARVER_POI)) {
            ctx.assertTrue(pois.entryOf(key).isIn(net.minecraft.registry.tag.PointOfInterestTypeTags.ACQUIRABLE_JOB_SITE),
                    "Los aldeanos no buscan " + key.getValue() + " como trabajo");
        }
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) ctx.setBlockState(new BlockPos(x, 1, z), Blocks.STONE);
        // Paredes: si el aldeano se cae de la plataforma, el test falla al azar.
        for (int i = 0; i < 5; i++) for (int y = 2; y <= 3; y++) for (var p : List.of(new BlockPos(i, y, 0), new BlockPos(i, y, 4), new BlockPos(0, y, i), new BlockPos(4, y, i)))
            ctx.setBlockState(p, Blocks.GLASS);
        ctx.setBlockState(new BlockPos(1, 2, 1), com.mimod.village.ModVillagers.TOTEM_ALTAR);
        var villager = ctx.spawnEntity(EntityType.VILLAGER, 3, 2, 3);
        ctx.runAtEveryTick(() -> {
            if (villager.getVillagerData().getProfession() != com.mimod.village.ModVillagers.TOTEM_CARVER) return;
            villager.discard();
            ctx.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void newVillagersWorkAtTheirStationAndTrade(TestContext ctx) {
        var poi = net.minecraft.world.poi.PointOfInterestTypes.getTypeForState(com.mimod.gem.Gems.RUNIC_ENCHANTER.getDefaultState());
        ctx.assertTrue(poi.isPresent() && poi.get().matchesKey(com.mimod.village.ModVillagers.JEWELER_POI), "El encantador rúnico no es la mesa del joyero");
        var altar = net.minecraft.world.poi.PointOfInterestTypes.getTypeForState(com.mimod.village.ModVillagers.TOTEM_ALTAR.getDefaultState());
        ctx.assertTrue(altar.isPresent() && altar.get().matchesKey(com.mimod.village.ModVillagers.TOTEM_CARVER_POI), "El altar no es la mesa del tallador");
        var villager = EntityType.VILLAGER.create(ctx.getWorld());
        for (var profession : List.of(com.mimod.village.ModVillagers.JEWELER, com.mimod.village.ModVillagers.TOTEM_CARVER)) {
            var levels = net.minecraft.village.TradeOffers.PROFESSION_TO_LEVELED_TRADE.get(profession);
            ctx.assertTrue(levels != null && levels.size() == 5, "Faltan niveles de trueque");
            for (var factories : levels.values()) {
                for (var factory : factories) ctx.assertTrue(factory.create(villager, ctx.getWorld().random) != null, "Trueque vacío");
            }
        }
        var first = net.minecraft.village.TradeOffers.PROFESSION_TO_LEVELED_TRADE.get(com.mimod.village.ModVillagers.TOTEM_CARVER).get(5)[0]
                .create(villager, ctx.getWorld().random);
        ctx.assertTrue(Totems.DEATH.contains(first.getSellItem().getItem()), "El tallador maestro debe vender tótems que salvan de morir");
        ctx.complete();
    }

    // ------------------------------------------------------------------ pociones

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void combinedPotionsBrewAndHaveSeveralEffects(TestContext ctx) {
        var brewing = ctx.getWorld().getBrewingRecipeRegistry();
        record Case(net.minecraft.registry.entry.RegistryEntry<net.minecraft.potion.Potion> in, Item ingredient,
                    net.minecraft.registry.entry.RegistryEntry<net.minecraft.potion.Potion> out) {}
        for (Case c : List.of(new Case(net.minecraft.potion.Potions.STRENGTH, net.minecraft.item.Items.SUGAR, ModPotions.BERSERKER),
                new Case(net.minecraft.potion.Potions.REGENERATION, net.minecraft.item.Items.IRON_INGOT, ModPotions.GUARDIAN),
                new Case(net.minecraft.potion.Potions.NIGHT_VISION, net.minecraft.item.Items.PRISMARINE_CRYSTALS, ModPotions.EXPLORER),
                new Case(net.minecraft.potion.Potions.FIRE_RESISTANCE, net.minecraft.item.Items.GHAST_TEAR, ModPotions.PHOENIX),
                new Case(net.minecraft.potion.Potions.INVISIBILITY, net.minecraft.item.Items.RABBIT_FOOT, ModPotions.SHADOW),
                new Case(net.minecraft.potion.Potions.SLOW_FALLING, ModItems.VOID_SHARD, ModPotions.VOID_WALKER),
                new Case(net.minecraft.potion.Potions.NIGHT_VISION, net.minecraft.item.Items.AMETHYST_SHARD, ModPotions.MINER),
                new Case(ModPotions.BERSERKER, net.minecraft.item.Items.BLAZE_ROD, ModPotions.DRAGON_FURY),
                new Case(net.minecraft.potion.Potions.WEAKNESS, net.minecraft.item.Items.WITHER_ROSE, ModPotions.DECAY))) {
            ItemStack input = net.minecraft.component.type.PotionContentsComponent.createStack(net.minecraft.item.Items.POTION, c.in());
            ItemStack result = brewing.craft(new ItemStack(c.ingredient()), input);
            var contents = result.get(net.minecraft.component.DataComponentTypes.POTION_CONTENTS);
            ctx.assertTrue(contents != null && contents.matches(c.out()), c.ingredient() + " no da " + c.out().getIdAsString());
            ctx.assertTrue(c.out().value().getEffects().size() >= 2, c.out().getIdAsString() + " no combina efectos");

            // Nivel II con piedra luminosa: cada efecto sube un nivel y dura 2/3 de la normal.
            var strong = ModPotions.STRONG.get(c.out());
            ItemStack strongStack = brewing.craft(new ItemStack(net.minecraft.item.Items.GLOWSTONE_DUST), result);
            var strongContents = strongStack.get(net.minecraft.component.DataComponentTypes.POTION_CONTENTS);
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

        player.getInventory().insertStack(new ItemStack(net.minecraft.item.Items.DIAMOND, 3));
        QuestManager.checkPlayer(player);
        ctx.assertTrue(QuestManager.progress(player).get(diamonds) == 3, "Progreso de diamantes: " + QuestManager.progress(player).get(diamonds));
        player.getInventory().insertStack(new ItemStack(net.minecraft.item.Items.DIAMOND, 2));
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
        Set<String> biomes = new java.util.HashSet<>();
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
        ctx.assertTrue(!handler.slots.get(4).canInsert(new ItemStack(net.minecraft.item.Items.DIAMOND)), "Un diamante no es un artefacto");
        // Mayúsculas+clic desde la barra rápida (ranuras 32-40 del menú) los coloca en su sitio.
        int hotbar = 5 + 27;
        player.getInventory().setStack(0, new ItemStack(ModItems.DRAGON_TALISMAN));
        player.getInventory().setStack(1, new ItemStack(ModItems.LIFE_RING));
        player.getInventory().setStack(2, new ItemStack(ModItems.ECHO_RING));
        player.getInventory().setStack(3, new ItemStack(net.minecraft.item.Items.DIAMOND));
        for (int i = 0; i < 4; i++) handler.quickMove(player, hotbar + i);
        ctx.assertTrue(inventory.getStack(4).isOf(ModItems.DRAGON_TALISMAN) && inventory.getStack(0).isOf(ModItems.LIFE_RING)
                && inventory.getStack(1).isOf(ModItems.ECHO_RING), "Los artefactos no fueron a su ranura");
        ctx.assertTrue(player.getInventory().getStack(3).isOf(net.minecraft.item.Items.DIAMOND), "El diamante debía quedarse");
        handler.quickMove(player, 4);
        ctx.assertTrue(inventory.getStack(4).isEmpty() && player.getInventory().contains(new ItemStack(ModItems.DRAGON_TALISMAN)),
                "Mayúsculas+clic en la ranura devuelve el talismán al inventario");

        // Se guardan con el jugador.
        var ops = ctx.getWorld().getRegistryManager().getOps(net.minecraft.nbt.NbtOps.INSTANCE);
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
        ServerWorld end = ctx.getWorld().getServer().getWorld(net.minecraft.world.World.END);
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
            ctx.assertTrue(((net.minecraft.item.ArmorItem) set.get(1)).getProtection() == 8, "El peto debía tener 8 de defensa");
        }
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void overworldGemsHaveOresGearAndSetBonus(TestContext ctx) {
        var recipes = ctx.getWorld().getRecipeManager();
        var placed = ctx.getWorld().getRegistryManager().get(RegistryKeys.PLACED_FEATURE);
        var effects = List.of(net.minecraft.entity.effect.StatusEffects.REGENERATION, net.minecraft.entity.effect.StatusEffects.WATER_BREATHING,
                net.minecraft.entity.effect.StatusEffects.STRENGTH);
        var slots = List.of(net.minecraft.entity.EquipmentSlot.HEAD, net.minecraft.entity.EquipmentSlot.CHEST,
                net.minecraft.entity.EquipmentSlot.LEGS, net.minecraft.entity.EquipmentSlot.FEET);
        for (var gem : com.mimod.item.OverworldGems.Gem.values()) {
            ctx.assertTrue(gem.ore.getDefaultState().isToolRequired() && gem.deepslateOre.getDefaultState().isToolRequired(), gem.id + ": la mena no pide pico");
            ctx.assertTrue(placed.containsId(Identifier.of(DragonRealmMod.MOD_ID, gem.id + "_ore")), "Falta la generación de " + gem.id);
            ctx.assertTrue(((net.minecraft.item.ArmorItem) gem.armor.get(1)).getProtection() == 8, gem.id + ": el peto debía tener 8 de defensa");
            for (Item item : com.google.common.collect.Iterables.concat(gem.armor, gem.tools)) {
                ctx.assertTrue(recipes.get(Registries.ITEM.getId(item)).isPresent(), "Falta la receta de " + item);
            }
            for (var kind : com.mimod.item.OreWeapons.Kind.values()) {
                ctx.assertTrue(Registries.ITEM.containsId(Identifier.of(DragonRealmMod.MOD_ID, gem.id + "_" + kind.name().toLowerCase())), "Falta el arma " + kind + " de " + gem.id);
            }
            ServerPlayerEntity player = survivalPlayer(ctx, 2);
            for (int i = 0; i < 4; i++) player.equipStack(slots.get(i), new ItemStack(gem.armor.get(i)));
            com.mimod.item.ArmorSets.tick(player, true);
            ctx.assertTrue(player.hasStatusEffect(effects.get(gem.ordinal())), gem.id + ": el set completo no da su bonus");
            removePlayer(ctx, player);
        }
        ctx.complete();
    }

    // ------------------------------------------------------------------ encantamientos

    private static net.minecraft.registry.entry.RegistryEntry<net.minecraft.enchantment.Enchantment> enchantment(TestContext ctx, String name) {
        return ctx.getWorld().getRegistryManager().get(RegistryKeys.ENCHANTMENT)
                .getEntry(RegistryKey.of(RegistryKeys.ENCHANTMENT, Identifier.of(DragonRealmMod.MOD_ID, name))).orElseThrow();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void modEnchantmentsWork(TestContext ctx) {
        for (String name : List.of("lifesteal", "venom", "frost", "vitality", "swiftness", "wisdom")) enchantment(ctx, name);
        ZombieEntity zombie = ctx.spawnMob(EntityType.ZOMBIE, new BlockPos(1, 2, 1));
        zombie.setAiDisabled(true);
        ItemStack chest = new ItemStack(net.minecraft.item.Items.IRON_CHESTPLATE);
        chest.addEnchantment(enchantment(ctx, "vitality"), 3);
        zombie.equipStack(EquipmentSlot.CHEST, chest);

        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        ItemStack sword = new ItemStack(net.minecraft.item.Items.DIAMOND_SWORD);
        sword.addEnchantment(enchantment(ctx, "venom"), 2);
        player.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, sword);
        PigEntity pig = ctx.spawnMob(EntityType.PIG, new BlockPos(2, 2, 1));
        player.attack(pig);
        ctx.assertTrue(pig.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.POISON), "Veneno no envenena");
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
            ItemStack sword = new ItemStack(net.minecraft.item.Items.IRON_SWORD);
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
        ItemStack sword = new ItemStack(net.minecraft.item.Items.IRON_SWORD);
        sword.set(CraftRarity.COMPONENT, CraftRarity.EPIC.ordinal());
        sword.set(CraftRarity.ABILITY, false);
        CraftRarity.upgrade(sword, ctx.getWorld().random);
        ctx.assertTrue(CraftRarity.hasAbility(sword), "Al refinar a mítica debía ganar la habilidad");
        ctx.assertTrue(CraftRarity.hasAbility(new ItemStack(net.minecraft.item.Items.IRON_SWORD)), "Las espadas sin fabricar conservan la habilidad");
        removePlayer(ctx, player);
        ctx.complete();
    }

    // ------------------------------------------------------------------ frasco de experiencia

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void experienceFlaskStoresAndReturnsExperience(TestContext ctx) {
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        player.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, new ItemStack(ModItems.EXPERIENCE_FLASK));
        player.addExperience(com.mimod.item.ExperienceFlaskItem.pointsForLevel(10) + 5);
        ItemStack flask = player.getMainHandStack();
        flask.use(ctx.getWorld(), player, net.minecraft.util.Hand.MAIN_HAND);
        int stored = flask.getOrDefault(com.mimod.item.ExperienceFlaskItem.STORED, 0);
        ctx.assertTrue(stored == 165 && player.experienceLevel == 0, "Guardó " + stored + ", el jugador quedó en nivel " + player.experienceLevel);
        player.setSneaking(true);
        flask.use(ctx.getWorld(), player, net.minecraft.util.Hand.MAIN_HAND);
        ctx.assertTrue(player.experienceLevel == 10 && !flask.contains(com.mimod.item.ExperienceFlaskItem.STORED),
                "Al recuperarla debía volver a nivel 10, está en " + player.experienceLevel);
        removePlayer(ctx, player);
        ctx.complete();
    }

    // ------------------------------------------------------------------ horno factoría

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 200)
    public void factoryFurnaceSmeltsSeveralAtOnce(TestContext ctx) {
        BlockPos pos = new BlockPos(1, 1, 1);
        ctx.setBlockState(pos, com.mimod.machine.Machines.BASIC_FACTORY);
        var factory = (com.mimod.machine.FactoryFurnaceBlockEntity) ctx.getBlockEntity(pos);
        // Las tolvas reparten: con la primera entrada ocupada, la siguiente es la que acepta.
        factory.setStack(factory.input(0), new ItemStack(net.minecraft.item.Items.RAW_IRON));
        ctx.assertTrue(!factory.canInsert(factory.input(0), new ItemStack(net.minecraft.item.Items.RAW_IRON), net.minecraft.util.math.Direction.UP)
                && factory.canInsert(factory.input(1), new ItemStack(net.minecraft.item.Items.RAW_IRON), net.minecraft.util.math.Direction.UP),
                "La tolva no reparte entre las entradas");
        factory.setStack(factory.input(1), new ItemStack(net.minecraft.item.Items.RAW_GOLD));
        factory.setStack(factory.input(2), new ItemStack(net.minecraft.item.Items.SAND));
        factory.setStack(com.mimod.machine.FactoryFurnaceBlockEntity.FUEL, new ItemStack(net.minecraft.item.Items.COAL));
        // Un horno tarda 200 ticks por objeto; el básico funde los tres a la vez al doble de velocidad.
        ctx.runAtTick(105, () -> {
            ctx.assertTrue(factory.getStack(factory.output(0)).isOf(net.minecraft.item.Items.IRON_INGOT)
                    && factory.getStack(factory.output(1)).isOf(net.minecraft.item.Items.GOLD_INGOT)
                    && factory.getStack(factory.output(2)).isOf(net.minecraft.item.Items.GLASS), "No fundió las tres entradas a la vez");
            ctx.assertTrue(factory.getStack(com.mimod.machine.FactoryFurnaceBlockEntity.FUEL).isEmpty(), "Debía gastar un solo carbón");
            ctx.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 100)
    public void draconicFactoryNeedsNoFuel(TestContext ctx) {
        BlockPos pos = new BlockPos(1, 1, 1);
        ctx.setBlockState(pos, com.mimod.machine.Machines.DRACONIC_FACTORY);
        var factory = (com.mimod.machine.FactoryFurnaceBlockEntity) ctx.getBlockEntity(pos);
        factory.setStack(factory.input(0), new ItemStack(net.minecraft.item.Items.RAW_IRON));
        // Sin combustible y a ×6: 200 / 6 ≈ 34 ticks.
        ctx.runAtTick(40, () -> {
            ctx.assertTrue(factory.getStack(factory.output(0)).isOf(net.minecraft.item.Items.IRON_INGOT), "El dracónico no funde sin combustible");
            ctx.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void basketShowsItsItemsAndStrongHerbsWork(TestContext ctx) {
        ctx.setBlockState(new BlockPos(0, 1, 0), com.mimod.decor.Decorations.BASKET);
        var basket = (com.mimod.decor.Decorations.BasketEntity) ctx.getBlockEntity(new BlockPos(0, 1, 0));
        basket.setStack(0, new ItemStack(net.minecraft.item.Items.APPLE, 3));
        basket.setStack(4, new ItemStack(com.mimod.farm.Farming.MINT_ITEM));
        ctx.assertTrue(basket.shown().size() == 2, "El cesto no dice qué tiene dentro");
        ctx.assertTrue(basket.toInitialChunkDataNbt(ctx.getWorld().getRegistryManager()).contains("Items"), "El cesto no manda sus objetos al cliente");
        ServerPlayerEntity player = survivalPlayer(ctx, 3);
        player.addStatusEffect(new net.minecraft.entity.effect.StatusEffectInstance(StatusEffects.POISON, 200));
        player.addStatusEffect(new net.minecraft.entity.effect.StatusEffectInstance(StatusEffects.BLINDNESS, 200));
        new ItemStack(com.mimod.farm.Farming.MANDRAKE_ITEM).finishUsing(ctx.getWorld(), player);
        ctx.assertTrue(!player.hasStatusEffect(StatusEffects.POISON) && !player.hasStatusEffect(StatusEffects.BLINDNESS)
                && player.hasStatusEffect(StatusEffects.RESISTANCE), "La mandrágora no cura ni protege");
        player.setHealth(4F);
        new ItemStack(com.mimod.farm.Farming.HERBAL_ELIXIR).finishUsing(ctx.getWorld(), player);
        ctx.assertTrue(player.getHealth() >= 19F && player.hasStatusEffect(StatusEffects.STRENGTH), "El elixir no cura 16 ni da fuerza");
        ctx.assertTrue(com.mimod.farm.Farming.STRONG_HERBS.size() == 5, "Faltan plantas medicinales");
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void lookPanelAndRecipeViewerFindWhatYouNeed(TestContext ctx) {
        ServerPlayerEntity player = survivalPlayer(ctx, 3);
        ctx.setBlockState(new BlockPos(0, 1, 0), Blocks.STONE);
        var stone = com.mimod.info.LookInfo.block(ctx.getWorld(), ctx.getAbsolutePos(new BlockPos(0, 1, 0)), player);
        ctx.assertTrue("pickaxe".equals(com.mimod.info.LookInfo.tool(Blocks.STONE.getDefaultState())), "La piedra no pide pico");
        ctx.assertTrue(stone.get(stone.size() - 1).getString().equals("Minecraft"), "No dice de qué mod es");
        ctx.assertTrue(com.mimod.info.LookInfo.growth(Blocks.WHEAT.getDefaultState().with(net.minecraft.block.CropBlock.AGE, 7)) == 100
                && com.mimod.info.LookInfo.growth(Blocks.WHEAT.getDefaultState()) == 0, "No mide el crecimiento");
        var pet = ctx.spawnEntity(com.mimod.entity.Mounts.LEVIATHAN_HATCHLING, new BlockPos(2, 2, 2));
        var lines = com.mimod.info.LookInfo.entity(pet);
        ctx.assertTrue(lines.get(lines.size() - 1).getString().equals("Dragon Realm") && lines.get(1).getString().contains("/ 36"), "Panel de criatura incompleto");
        var manager = ctx.getWorld().getRecipeManager();
        var registries = ctx.getWorld().getRegistryManager();
        ctx.assertTrue(com.mimod.info.RecipeLookup.recipesFor(manager, ModItems.LEVIATHAN_SWORD, registries).size() == 1, "No encuentra la receta de la espada");
        ctx.assertTrue(com.mimod.info.RecipeLookup.usesOf(manager, ModItems.LEVIATHAN_SCALE).size() >= 12, "No encuentra los usos de la escama");
        // Lista de objetos junto al inventario: a la derecha del panel y sin pisarlo; si no cabe, no se muestra.
        int[] grid = UiLayout.itemPanel(640, 360, 408);
        ctx.assertTrue(grid[2] == 9 && grid[0] >= 408 && grid[0] + grid[2] * UiLayout.CELL <= 640 && grid[3] >= 10, "La lista de objetos no cabe junto al inventario");
        ctx.assertTrue(UiLayout.itemPanel(320, 240, 248)[2] == 3, "Con poco sitio debería estrecharse");
        ctx.assertTrue(UiLayout.itemPanel(200, 240, 188)[2] == 0, "Sin sitio no debería mostrarse");
        // Mesa de herrería: el visor enseña sus tres huecos aunque la receta no los declare.
        var smithing = manager.values().stream().map(net.minecraft.recipe.RecipeEntry::value).filter(r -> r instanceof net.minecraft.recipe.SmithingTransformRecipe).toList();
        ctx.assertTrue(!smithing.isEmpty() && smithing.stream().allMatch(r -> com.mimod.info.RecipeLookup.ingredients(r).stream()
                .filter(i -> !i.isEmpty()).count() >= 2), "El visor no enseña los ingredientes de herrería");
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void coastMineSwampMountainAndArenaStructures(TestContext ctx) {
        var manager = ctx.getWorld().getStructureTemplateManager();
        java.util.Map<String, List<String>> expected = java.util.Map.of(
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
            var t = manager.getTemplate(Identifier.of("mimod", name));
            ctx.assertTrue(t.isPresent(), "Falta la estructura " + name);
            String nbt = t.get().writeNbt(new net.minecraft.nbt.NbtCompound()).toString();
            for (String part : parts) ctx.assertTrue(nbt.contains(part), name + " no tiene " + part);
        });
        // La arena: 5 oleadas sin jefe y premio en su cofre.
        ctx.assertTrue(com.mimod.world.Dungeons.ARENA_CORE.totalWaves() == 5, "La arena no tiene 5 oleadas");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void villagePeopleNightsVillagePiecesRelicsAndSeaRuins(TestContext ctx) {
        // 1. Aldeanos normales como personas: textura por oficio, tono y hombre/mujer.
        for (String job : List.of("none", "farmer", "librarian", "cleric", "armorer", "tavern_keeper"))
            for (String v : List.of("0m", "0f", "1m", "1f"))
                ctx.assertTrue(ModGameTests.class.getResource("/assets/mimod/textures/entity/village_person_" + job + "_" + v + ".png") != null,
                        "Falta el aspecto de aldeano " + job + "_" + v);
        // 3. Noches con evento: el cementerio saca a sus muertos (con un espectro de tumba).
        BlockPos center = ctx.getAbsolutePos(new BlockPos(1, 2, 1));
        var dead = com.mimod.world.StructureNights.start(ctx.getWorld(), center, com.mimod.world.StructureNights.Night.CEMETERY);
        ctx.assertTrue(dead.size() >= 4 && dead.stream().anyMatch(m -> m.getType() == com.mimod.entity.DimensionMobs.BY_DIMENSION.get("overworld").get(0)),
                "El cementerio no sacó a sus muertos");
        ctx.assertTrue(dead.stream().filter(m -> m.getType() == com.mimod.entity.DimensionMobs.GHOST).count() >= 2 && dead.stream()
                .filter(m -> m.getType() == com.mimod.entity.DimensionMobs.GHOST).allMatch(m -> m.hasNoGravity()), "El cementerio no sacó fantasmas que flotan");
        dead.forEach(net.minecraft.entity.Entity::discard);
        // 4. Fuente, mercado y taberna en los pools de casas de las 5 aldeas.
        com.mimod.world.VillagePieces.addAll(ctx.getWorld().getRegistryManager());
        for (String biome : com.mimod.world.VillagePieces.BIOMES) {
            ctx.assertTrue(com.mimod.world.VillagePieces.count(ctx.getWorld().getRegistryManager(), biome) == 3L * com.mimod.world.VillagePieces.WEIGHT,
                    "Faltan las piezas nuevas en la aldea " + biome);
            for (String piece : com.mimod.world.VillagePieces.PIECES)
                ctx.assertTrue(ctx.getWorld().getStructureTemplateManager().getTemplate(Identifier.of("mimod", "village/" + biome + "/" + piece)).isPresent(),
                        "Falta la plantilla " + biome + "/" + piece);
        }
        // 5. Reliquias: dan su efecto puestas en las ranuras de artefactos.
        var player = ctx.createMockPlayer(GameMode.SURVIVAL);
        com.mimod.artifact.Artifacts.inventory(player).setStack(0, new ItemStack(ModItems.LEVIATHAN_CROWN));
        ctx.assertTrue(com.mimod.artifact.RelicItem.apply(player) == 1 && player.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.CONDUIT_POWER),
                "La corona del leviatán no da su efecto");
        ctx.assertTrue(ModItems.RELICS.size() == 8, "Debe haber 8 reliquias");
        // 6. Barco hundido y ruinas de coral, llenos de agua y con pociones de respiración en el botín.
        var manager = ctx.getWorld().getStructureTemplateManager();
        for (String name : List.of("abyss_shipwreck", "coral_ruins")) {
            String nbt = manager.getTemplate(Identifier.of("mimod", name)).orElseThrow().writeNbt(new net.minecraft.nbt.NbtCompound()).toString();
            ctx.assertTrue(nbt.contains("minecraft:water") && !nbt.contains("minecraft:air\"") && nbt.contains("mimod:chests/" + name), name + " mal hecho");
        }
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void fishingHasLocalAndLegendaryFishAndRods(TestContext ctx) {
        var world = ctx.getWorld();
        BlockPos pos = ctx.getAbsolutePos(new BlockPos(1, 1, 1));
        ctx.assertTrue(com.mimod.farm.Fishing.FISH.size() >= 14 && com.mimod.farm.Fishing.ALL.size() == 19, "Faltan peces");
        // el mundo de prueba está bajo y=30: agua de cueva
        ctx.assertTrue(com.mimod.farm.Fishing.catchable(world, pos).contains(net.minecraft.registry.Registries.ITEM.get(Identifier.of("mimod", "cave_fish"))),
                "Bajo tierra se pesca el pez ciego");
        ctx.assertTrue(com.mimod.farm.Fishing.legendaryChance(1) == 0F && com.mimod.farm.Fishing.legendaryChance(3) > 0F, "Legendarios solo con caña de diamante");
        var random = net.minecraft.util.math.random.Random.create(7);
        boolean legendary = false, local = false;
        for (int i = 0; i < 600; i++) {
            ItemStack fish = com.mimod.farm.Fishing.catchFish(world, pos, 3, random);
            legendary |= fish.getRarity() == net.minecraft.util.Rarity.EPIC;
            local |= !fish.isEmpty() && fish.getRarity() != net.minecraft.util.Rarity.EPIC;
        }
        ctx.assertTrue(legendary && local, "La caña de netherita debía sacar peces locales y algún legendario");
        ItemStack rod = new ItemStack(Items.FISHING_ROD);
        rod.set(com.mimod.farm.Fishing.ROD_TIER, 2);
        ctx.assertTrue(com.mimod.farm.Fishing.tier(rod) == 2 && com.mimod.farm.Fishing.waitReduction(0, 2) == 200
                && com.mimod.farm.Fishing.waitReduction(300, 3) == 400, "Nivel de caña o espera mal");
        for (String r : List.of("iron", "diamond", "netherite"))
            ctx.assertTrue(world.getRecipeManager().get(Identifier.of("mimod", r + "_fishing_rod")).isPresent(), "Falta la mejora de caña " + r);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void lichKingRisesOnFullMoonWithBoneArmor(TestContext ctx) {
        var world = ctx.getWorld();
        BlockPos center = ctx.getAbsolutePos(new BlockPos(1, 2, 1));
        var normal = com.mimod.world.StructureNights.start(world, center, com.mimod.world.StructureNights.Night.CEMETERY, false);
        var full = com.mimod.world.StructureNights.start(world, center, com.mimod.world.StructureNights.Night.CEMETERY, true);
        ctx.assertTrue(normal.stream().noneMatch(m -> m.getType() == com.mimod.adventure.LichKing.LICH_KING)
                && full.stream().anyMatch(m -> m.getType() == com.mimod.adventure.LichKing.LICH_KING), "El rey liche solo sale con luna llena");
        normal.forEach(net.minecraft.entity.Entity::discard);
        var lich = (com.mimod.adventure.LichKing.LichKingEntity) full.stream().filter(m -> m.getType() == com.mimod.adventure.LichKing.LICH_KING).findFirst().orElseThrow();
        full.stream().filter(m -> m != lich).forEach(net.minecraft.entity.Entity::discard);
        ctx.assertTrue(lich.getMaxHealth() >= 300 && lich.getType().isIn(net.minecraft.registry.tag.EntityTypeTags.UNDEAD), "El rey liche debe ser un no-muerto fuerte");
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        player.setPosition(lich.getX() + 2, lich.getY(), lich.getZ());
        ctx.assertTrue(lich.frostNova(world) == 1 && player.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.SLOWNESS), "La nova de escarcha no congela");
        ctx.assertTrue(lich.shootSkull(world, player) != null && lich.raiseDead(world) == 2, "El rey liche no lanza calaveras o no levanta muertos");
        ctx.assertTrue(com.mimod.adventure.LichKing.BONE_ARMOR.size() == 4
                && com.mimod.item.ArmorSets.BONUSES.containsKey(com.mimod.adventure.LichKing.BONE_ARMOR_MATERIAL), "El set de hueso no tiene bonus");
        lich.discard();
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 400)
    public void randomDungeonsChangeHaveKeyTrapsAndBoss(TestContext ctx) {
        // plano: cambia con cada semilla, siempre con entrada, llave y jefe tras la reja, todas las salas unidas
        var a = com.mimod.world.RandomDungeons.plan(net.minecraft.util.math.random.Random.create(1));
        var b = com.mimod.world.RandomDungeons.plan(net.minecraft.util.math.random.Random.create(2));
        ctx.assertTrue(!java.util.Arrays.equals(a.rooms(), b.rooms()) || a.boss() != b.boss(), "Dos mazmorras salieron iguales");
        for (var plan : List.of(a, b)) {
            var rooms = java.util.Arrays.asList(plan.rooms());
            ctx.assertTrue(rooms.stream().filter(r -> r == com.mimod.world.RandomDungeons.Room.BOSS).count() == 1
                    && rooms.stream().filter(r -> r == com.mimod.world.RandomDungeons.Room.KEY).count() == 1
                    && plan.rooms()[0] == com.mimod.world.RandomDungeons.Room.START && plan.links().size() >= 15 && plan.gate() >= 0, "Plano de mazmorra incompleto");
        }
        // construcción en la dimensión de mazmorras
        ServerWorld dungeon = com.mimod.world.RandomDungeons.dungeonWorld(ctx.getWorld().getServer());
        ctx.assertTrue(dungeon != null, "Falta la dimensión mimod:dungeon");
        var built = com.mimod.world.RandomDungeons.build(dungeon, new BlockPos(4096, 40, 4096), net.minecraft.util.math.random.Random.create(3));
        ctx.assertTrue(dungeon.getBlockState(built.gate().up(2)).isOf(com.mimod.world.RandomDungeons.LOCK), "La sala del jefe no está cerrada");
        ctx.assertTrue(dungeon.getBlockEntity(built.keyChest()) instanceof net.minecraft.block.entity.ChestBlockEntity chest
                && chest.getStack(13).isOf(com.mimod.world.RandomDungeons.BOSS_KEY), "Falta la llave del jefe en su sala");
        ctx.assertTrue(built.boss() != null && built.boss().getCommandTags().contains(com.mimod.world.RandomDungeons.BOSS_TAG), "Falta el jefe");
        ctx.assertTrue(com.mimod.world.RandomDungeons.unlock(dungeon, built.gate().up(2)) == 12, "La llave no abrió la reja entera");
        BlockPos exit = com.mimod.world.RandomDungeons.onBossDeath(dungeon, built.boss());
        ctx.assertTrue(dungeon.getBlockState(exit).isOf(com.mimod.world.RandomDungeons.EXIT), "Al morir el jefe no apareció la salida");
        built.boss().discard();
        // entrar y salir con la llave
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        var from = player.getServerWorld().getRegistryKey();
        var run = com.mimod.world.RandomDungeons.enter(player);
        ctx.assertTrue(run != null && player.getServerWorld() == dungeon, "La llave no llevó a la mazmorra");
        com.mimod.world.RandomDungeons.leave(player);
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
        var dims = com.mimod.entity.DimensionMobs.BY_DIMENSION;
        ctx.assertTrue(dims.size() == 8 && dims.values().stream().allMatch(l -> l.size() == 3)
                && com.mimod.entity.DimensionMobs.ALL.size() == 28, "Deben ser 3 criaturas en cada una de las 8 dimensiones (y el fantasma y las 3 de las cuevas raras)");
        for (var type : com.mimod.entity.DimensionMobs.ALL) {
            var spec = com.mimod.entity.DimensionMobs.spec(type);
            var mob = ctx.spawnEntity(type, 1, 2, 1);
            ctx.assertTrue(Math.abs(mob.getMaxHealth() - com.mimod.entity.DimensionMobs.maxHealth(spec)) < 0.01, spec.id() + " no tiene su vida");
            if (com.mimod.entity.DimensionMobs.miniBoss(spec))
                ctx.assertTrue(mob.getScale() > 1.4F && mob.getMaxHealth() >= spec.health() * 3, spec.id() + " no es mini-jefe");
            var pig = ctx.spawnEntity(EntityType.PIG, 2, 2, 2);
            com.mimod.entity.DimensionMobs.afflict(spec, mob, pig);
            if (spec.body() == com.mimod.entity.DimensionMobs.Body.FLOATER)
                ctx.assertTrue(((com.mimod.entity.DimensionMobs.Mob) mob).signature(ctx.getWorld(), spec, pig), spec.id() + " no usa su ataque propio");
            ctx.assertTrue(!pig.getStatusEffects().isEmpty() || pig.isOnFire(), spec.id() + " no aplica su efecto");
            mob.discard();
            pig.discard();
        }
        var manager = ctx.getWorld().getStructureTemplateManager();
        String cemetery = manager.getTemplate(Identifier.of("mimod", "cursed_cemetery")).orElseThrow().writeNbt(new net.minecraft.nbt.NbtCompound()).toString();
        ctx.assertTrue(cemetery.contains("mimod:grave_wraith") && cemetery.contains("minecraft:iron_bars") && cemetery.contains("mimod:chests/cursed_cemetery"),
                "El cementerio no tiene verjas, espectro y cofre");
        String temple = manager.getTemplate(Identifier.of("mimod", "abyss_temple")).orElseThrow().writeNbt(new net.minecraft.nbt.NbtCompound()).toString();
        ctx.assertTrue(temple.contains("mimod:abyss_throne") && temple.contains("minecraft:water") && !temple.contains("minecraft:air\""),
                "El templo debe estar lleno de agua y tener el trono");
        ctx.assertTrue(com.mimod.world.Dungeons.ABYSS_THRONE.totalWaves() == 4, "El trono del leviatán no tiene 3 oleadas + jefe");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void dragonStructuresHaveDragonsEggsAndHunter(TestContext ctx) {
        var manager = ctx.getWorld().getStructureTemplateManager();
        for (String element : List.of("fire", "ice", "lightning")) {
            var nest = manager.getTemplate(Identifier.of("mimod", "dragon_roost_" + element));
            ctx.assertTrue(nest.isPresent(), "Falta el nido de " + element);
            var nbt = nest.get().writeNbt(new net.minecraft.nbt.NbtCompound()).toString();
            ctx.assertTrue(nbt.contains("mimod:" + element + "_dragon_egg") && nbt.contains("mimod:" + element + "_dragon\"")
                    && nbt.contains("minecraft:gold_block"), "El nido de " + element + " no tiene dragón, huevos y oro");
        }
        for (String cave : List.of("dragon_hoard_cave", "dragon_hoard_cave_2", "dragon_hoard_cave_3")) {
            var t = manager.getTemplate(Identifier.of("mimod", cave));
            ctx.assertTrue(t.isPresent() && t.get().writeNbt(new net.minecraft.nbt.NbtCompound()).toString().contains("_dragon\""), "La cueva no tiene dragón: " + cave);
        }
        var camp = manager.getTemplate(Identifier.of("mimod", "dragon_hunter_camp"));
        ctx.assertTrue(camp.isPresent() && camp.get().writeNbt(new net.minecraft.nbt.NbtCompound()).toString().contains("mimod:fire_dragon_scale"),
                "El cazador no compra escamas");
        // Dormido en su nido: no ataca al que se acerca agachado; sí al que llega de pie.
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) ctx.setBlockState(x, 1, z, Blocks.STONE);
        var dragon = ctx.spawnEntity(com.mimod.entity.ElementalDragons.Element.FIRE.type(), 2, 2, 2);
        dragon.setLevel(9);
        ctx.assertTrue(com.mimod.entity.ElementalDragonEntity.SNEAK_WAKE_RANGE < com.mimod.entity.ElementalDragonEntity.WAKE_RANGE,
                "Agachado debería poder acercarse más");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void elementalDragonsHatchGrowAndDropScales(TestContext ctx) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) ctx.setBlockState(x, 1, z, Blocks.STONE);
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        // Huevo de fuego junto a una fogata encendida: eclosiona y la cría es de quien lo puso.
        BlockPos eggPos = new BlockPos(1, 2, 1);
        ctx.setBlockState(eggPos, com.mimod.entity.ElementalDragons.Element.FIRE.egg());
        BlockPos abs = ctx.getAbsolutePos(eggPos);
        var egg = (com.mimod.entity.ElementalDragons.EggEntity) ctx.getWorld().getBlockEntity(abs);
        ctx.assertFalse(com.mimod.entity.ElementalDragons.Element.FIRE.hatchesAt(ctx.getWorld(), abs), "Eclosiona sin fuego");
        ctx.setBlockState(new BlockPos(2, 2, 1), Blocks.CAMPFIRE);
        ctx.assertTrue(com.mimod.entity.ElementalDragons.Element.FIRE.hatchesAt(ctx.getWorld(), abs), "No detecta la fogata");
        egg.owner = player.getUuid();
        egg.progress = com.mimod.entity.ElementalDragons.HATCH_TICKS - 1;
        egg.tick(ctx.getWorld(), abs);
        ctx.assertTrue(ctx.getWorld().getBlockState(abs).isAir(), "El huevo no se rompió");
        var babies = ctx.getWorld().getEntitiesByClass(com.mimod.entity.ElementalDragonEntity.class, new net.minecraft.util.math.Box(abs).expand(2), e -> true);
        ctx.assertTrue(babies.size() == 1, "No nació la cría");
        var baby = babies.get(0);
        ctx.assertTrue(baby.isTamed() && player.getUuid().equals(baby.getOwnerUuid()) && baby.getLevel() == 1 && baby.stage() == 1
                && baby.element() == com.mimod.entity.ElementalDragons.Element.FIRE && baby.isFireImmune(), "La cría no es de fuego, nivel 1 y tuya");
        // El de hielo necesita agua.
        BlockPos icePos = new BlockPos(3, 2, 3);
        ctx.setBlockState(icePos, com.mimod.entity.ElementalDragons.Element.ICE.egg());
        ctx.assertFalse(com.mimod.entity.ElementalDragons.Element.ICE.hatchesAt(ctx.getWorld(), ctx.getAbsolutePos(icePos)), "El de hielo eclosiona sin agua");
        ctx.setBlockState(new BlockPos(4, 2, 3), Blocks.WATER);
        ctx.assertTrue(com.mimod.entity.ElementalDragons.Element.ICE.hatchesAt(ctx.getWorld(), ctx.getAbsolutePos(icePos)), "El de hielo no detecta el agua");
        // Un adulto salvaje: etapa 5, 200 de vida, tamaño completo; al morir suelta muchas escamas.
        var wild = ctx.spawnEntity(com.mimod.entity.ElementalDragons.Element.ICE.type(), 2, 2, 3);
        wild.setLevel(10);
        ctx.assertTrue(wild.stage() == 5 && wild.getMaxHealth() == 200 && wild.getScale() == 1.0F && !wild.isTamed(), "El adulto no tiene sus estadísticas");
        wild.kill();
        int scales = ctx.getWorld().getEntitiesByClass(net.minecraft.entity.ItemEntity.class, wild.getBoundingBox().expand(4),
                e -> e.getStack().isOf(com.mimod.entity.ElementalDragons.Element.ICE.scale())).stream().mapToInt(e -> e.getStack().getCount()).sum();
        ctx.assertTrue(scales >= 10, "El adulto soltó pocas escamas: " + scales);
        // Armadura de escamas de fuego: el set completo da su bonus.
        var armor = com.mimod.entity.ElementalDragons.Element.FIRE.armor();
        net.minecraft.entity.EquipmentSlot[] slots = {net.minecraft.entity.EquipmentSlot.HEAD, net.minecraft.entity.EquipmentSlot.CHEST,
                net.minecraft.entity.EquipmentSlot.LEGS, net.minecraft.entity.EquipmentSlot.FEET};
        for (int i = 0; i < 4; i++) player.equipStack(slots[i], new ItemStack(armor.get(i)));
        ctx.assertTrue(com.mimod.item.ArmorSets.fullSet(player) == com.mimod.entity.ElementalDragons.Element.FIRE.armorMaterial(), "El set de escamas no da bonus");
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void leviathanGearAndHatchlingBlessesItsOwner(TestContext ctx) {
        String loot;
        try (var in = ctx.getWorld().getServer().getResourceManager().getResourceOrThrow(
                Identifier.of("mimod", "loot_table/entities/leviathan.json")).getInputStream()) {
            loot = new String(in.readAllBytes());
        } catch (java.io.IOException e) {
            throw new RuntimeException(e);
        }
        ctx.assertTrue(loot.contains("mimod:leviathan_scale") && loot.contains("mimod:leviathan_egg"), "El leviatán no suelta escamas ni huevo");
        ctx.assertTrue(ModItems.LEVIATHAN_ARMOR.size() == 4 && ModItems.LEVIATHAN_TOOLS.size() == 5, "Falta equipo de leviatán");
        ctx.assertTrue(com.mimod.item.OreWeapons.MATERIALS.containsKey("leviathan"), "Faltan armas de leviatán");
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) ctx.setBlockState(x, 1, z, Blocks.STONE);
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        var pet = ctx.spawnEntity(com.mimod.entity.Mounts.LEVIATHAN_HATCHLING, new BlockPos(2, 2, 2));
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
        ctx.assertTrue(world.getServer().getWorld(com.mimod.dusk.DuskForest.DIMENSION) != null, "No existe el Bosque del Ocaso");
        var player = survivalPlayer(ctx, 2);
        // candado: sin vencer a la naga, las ruinas y el altar del liche no responden
        ctx.assertTrue(com.mimod.dusk.DuskForest.blocking(player, "dusk_ruins") == com.mimod.dusk.DuskForest.Boss.NAGA, "Las ruinas debían estar cerradas");
        BlockPos altarPos = new BlockPos(5, 1, 5);
        var altar = com.mimod.dusk.DuskGear.ALTARS.get(com.mimod.dusk.DuskForest.Boss.DUSK_LICH);
        ctx.setBlockState(altarPos, altar);
        ctx.assertTrue(altar.summon(world, ctx.getAbsolutePos(altarPos), player) == null, "El altar del liche respondió sin vencer a la naga");
        com.mimod.dusk.DuskForest.defeated(player, com.mimod.dusk.DuskForest.Boss.NAGA);
        ctx.assertTrue(com.mimod.dusk.DuskForest.progress(player) == 1 && com.mimod.dusk.DuskForest.blocking(player, "dusk_ruins") == null
                && com.mimod.dusk.DuskForest.blocking(player, "dusk_swamp") == com.mimod.dusk.DuskForest.Boss.DUSK_LICH, "La cadena no avanzó");
        var lich = (com.mimod.dusk.DuskBosses.DuskLichEntity) altar.summon(world, ctx.getAbsolutePos(altarPos), player);
        ctx.assertTrue(lich != null && ctx.getBlockState(altarPos).get(com.mimod.dusk.DuskGear.AltarBlock.USED)
                && altar.summon(world, ctx.getAbsolutePos(altarPos), player) == null, "El altar no sacó al liche una sola vez");
        // liche: copias falsas que mueren de un golpe y no cuentan
        var copies = lich.split(world, 2);
        ctx.assertTrue(copies.size() == 2 && copies.get(0).isDecoy() && !lich.isDecoy(), "El liche no se dividió");
        copies.get(0).damage(world.getDamageSources().generic(), 1F);
        ctx.assertTrue(copies.get(0).isRemoved(), "La copia falsa no desapareció de un golpe");
        copies.forEach(net.minecraft.entity.Entity::discard);
        lich.discard();
        // hidra: pierde cabezas; con fuego el muñón no vuelve a crecer
        var hydra = ctx.spawnEntity(com.mimod.dusk.DuskBosses.HYDRA, new BlockPos(4, 2, 4));
        hydra.damage(world.getDamageSources().generic(), 200F);
        ctx.assertTrue(hydra.heads() == 2 && hydra.hidesRigPart("neck_3") && !hydra.hidesRigPart("neck_1"), "La hidra no perdió una cabeza: " + hydra.heads());
        hydra.timeUntilRegen = 0;
        hydra.setOnFireFor(5);
        hydra.damage(world.getDamageSources().generic(), 200F);
        ctx.assertTrue(hydra.heads() == 1 && hydra.burned() == 1, "El fuego no cauterizó: " + hydra.heads() + " / " + hydra.burned());
        ctx.assertTrue(hydra.regrow() && hydra.heads() == 2 && !hydra.regrow(), "Volvió a crecer la cabeza quemada");
        hydra.discard();
        // reina de las nieves: invulnerable con escudos
        var queen = ctx.spawnEntity(com.mimod.dusk.DuskBosses.SNOW_QUEEN, new BlockPos(4, 2, 4));
        ctx.assertTrue(queen.raiseShields(world) == 4 && !queen.damage(world.getDamageSources().generic(), 5F), "Los escudos no la protegen");
        queen.shields().forEach(net.minecraft.entity.Entity::discard);
        ctx.assertTrue(queen.damage(world.getDamageSources().generic(), 5F), "Sin escudos debía recibir daño");
        queen.discard();
        // rey minotauro: golpe al suelo; vencer a la reina completa la cadena
        var king = ctx.spawnEntity(com.mimod.dusk.DuskBosses.MINOTAUR_KING, new BlockPos(2, 2, 3));
        ctx.assertTrue(king.slam(world) == 1, "El golpe al suelo no alcanzó al jugador");
        ctx.assertTrue(com.mimod.dusk.DuskBosses.credit(world, king, com.mimod.dusk.DuskForest.Boss.SNOW_QUEEN) >= 1
                && com.mimod.dusk.DuskForest.progress(player) == 5, "No completó la cadena");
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
        ctx.setBlockState(bush, com.mimod.dusk.DuskFarm.IRON_BERRY_BUSH.getDefaultState().with(com.mimod.dusk.DuskFarm.OreBerryBush.AGE, 3));
        int got = com.mimod.dusk.DuskFarm.IRON_BERRY_BUSH.harvest(world, ctx.getAbsolutePos(bush), ctx.getBlockState(bush));
        ctx.assertTrue(got >= 1 && got <= 3 && ctx.getBlockState(bush).get(com.mimod.dusk.DuskFarm.OreBerryBush.AGE) == 1, "El arbusto no dio bayas");
        // tendedero: la carne se vuelve cecina
        BlockPos rackPos = new BlockPos(3, 1, 1);
        ctx.setBlockState(rackPos, com.mimod.dusk.DuskFarm.DRYING_RACK);
        var rack = (com.mimod.dusk.DuskFarm.RackEntity) ctx.getBlockEntity(rackPos);
        rack.hang(new ItemStack(net.minecraft.item.Items.BEEF));
        rack.dry(com.mimod.dusk.DuskFarm.DRY_TICKS);
        ctx.assertTrue(rack.item.isOf(com.mimod.dusk.DuskFarm.JERKY), "No se secó la carne");
        // luciérnaga: con un frasco se atrapa
        var player = survivalPlayer(ctx, 1);
        var firefly = ctx.spawnEntity(com.mimod.dusk.DuskFauna.FIREFLY, new BlockPos(2, 2, 2));
        player.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, new ItemStack(net.minecraft.item.Items.GLASS_BOTTLE));
        player.interact(firefly, net.minecraft.util.Hand.MAIN_HAND);
        ctx.assertTrue(firefly.isRemoved() && player.getInventory().count(com.mimod.dusk.DuskFarm.FIREFLY_JAR_ITEM) == 1, "No atrapó la luciérnaga");
        // cetro con cargas
        ItemStack scepter = new ItemStack(com.mimod.dusk.DuskGear.LICH_SCEPTER);
        int before = com.mimod.dusk.DuskGear.LICH_SCEPTER.charges(scepter);
        com.mimod.dusk.DuskGear.LICH_SCEPTER.fire(player, scepter);
        ctx.assertTrue(com.mimod.dusk.DuskGear.LICH_SCEPTER.charges(scepter) == before - 1
                && com.mimod.dusk.DuskGear.LICH_SCEPTER.canRepair(scepter, new ItemStack(com.mimod.dusk.DuskGear.NAGA_SCALE)), "El cetro no gastó una carga");
        removePlayer(ctx, player);
        // laberinto: todas las celdas abiertas y el rey minotauro al fondo
        var dungeon = com.mimod.world.RandomDungeons.dungeonWorld(world.getServer());
        var built = com.mimod.dusk.DuskLabyrinth.build(dungeon, new BlockPos(-5_000_000, com.mimod.dusk.DuskLabyrinth.BASE_Y, 5_000_000),
                net.minecraft.util.math.random.Random.create(7));
        int cells = com.mimod.dusk.DuskLabyrinth.SIZE * com.mimod.dusk.DuskLabyrinth.SIZE;
        ctx.assertTrue(built.openCells() == cells && built.boss() != null && built.boss().getType() == com.mimod.dusk.DuskBosses.MINOTAUR_KING
                && built.boss().getCommandTags().contains(com.mimod.world.RandomDungeons.BOSS_TAG)
                && dungeon.getBlockState(built.start()).isAir(), "Laberinto mal hecho: " + built.openCells() + " celdas");
        built.boss().discard();
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void seaAbyssHasPortalBossMountAndStory(TestContext ctx) {
        // Portal: marco de prismarina oscura + concha de nautilo.
        BlockPos bottom = buildFrame(ctx, net.minecraft.block.Blocks.DARK_PRISMARINE);
        ignite(ctx, ModPortals.SEA_ABYSS, bottom, true);
        assertInteriorIs(ctx, ModBlocks.SEA_PORTAL);
        ctx.assertTrue(ctx.getWorld().getServer().getWorld(com.mimod.DragonRealmMod.SEA_ABYSS) != null, "No existe la dimensión Abismo Marino");
        // Leviatán: jefe enorme con remolino que arrastra y da fatiga.
        var player = survivalPlayer(ctx, 2);
        var boss = ctx.spawnEntity(ModEntities.LEVIATHAN, new BlockPos(6, 2, 1));
        ctx.assertTrue(boss.getMaxHealth() >= 900 && boss.getScale() >= 3, "El leviatán no es un jefe: " + boss.getMaxHealth() + " / " + boss.getScale());
        int caught = boss.whirlpool(ctx.getWorld()); // puede haber jugadores de tests vecinos a menos de 16 bloques
        ctx.assertTrue(caught >= 1 && player.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.MINING_FATIGUE)
                && player.getVelocity().x > 0, "El remolino no arrastra al jugador");
        ctx.assertTrue(!boss.usesGuardianBeam(), "El leviatán aún usa el rayo del guardián");
        ctx.assertTrue(!com.mimod.entity.LeviathanEntity.canSpawn(ModEntities.LEVIATHAN, ctx.getWorld(), net.minecraft.entity.SpawnReason.NATURAL,
                ctx.getAbsolutePos(new BlockPos(6, 2, 1)), net.minecraft.util.math.random.Random.create()), "Con otro leviatán cerca no debe aparecer otro");
        boss.discard();
        // Manta: se doma con pescado y montada da respiración acuática.
        var manta = ctx.spawnEntity(com.mimod.entity.Mounts.ABYSSAL_MANTA, new BlockPos(1, 2, 3));
        manta.setOwner(player);
        manta.setTamed(true, true);
        ctx.assertTrue(manta.kind().rideable() && manta.canBreatheInWater(), "La manta no es montura acuática");
        player.startRiding(manta, true);
        ctx.runAtTick(25, () -> {
            ctx.assertTrue(player.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.WATER_BREATHING), "La manta no da respiración acuática");
            var arc = com.mimod.quest.Story.all().stream().filter(q -> q.target().getPath().equals("leviathan")).findFirst();
            ctx.assertTrue(arc.isPresent() && arc.get().reward().getPath().equals("tide_pendant"), "Falta el arco de historia del Abismo Marino");
            removePlayer(ctx, player);
            manta.discard();
            ctx.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void guildsGiveTasksRanksAndPerks(TestContext ctx) {
        var player = survivalPlayer(ctx, 2);
        var hunters = com.mimod.guild.Guilds.Guild.HUNTERS;
        ctx.setBlockState(new BlockPos(1, 2, 1), com.mimod.guild.Guilds.HUNTERS_BOARD);
        ctx.useBlock(new BlockPos(1, 2, 1), player);
        ctx.assertTrue(com.mimod.guild.Guilds.isMember(player, hunters), "El tablón no te une al gremio");
        var task = com.mimod.guild.Guilds.current(player, hunters);
        ctx.assertTrue(task.type() == Quest.Type.KILL && task.target().equals(Identifier.of("minecraft", "zombie")), "Primera tarea mal: " + task.id());
        var zombie = EntityType.ZOMBIE.create(ctx.getWorld());
        for (int i = 0; i < task.count(); i++) QuestManager.onKill(player, zombie);
        ctx.assertTrue(com.mimod.guild.Guilds.points(player, hunters) == com.mimod.guild.Guilds.POINTS_PER_TASK
                && !com.mimod.guild.Guilds.current(player, hunters).id().equals(task.id()), "Completar la tarea no da puntos ni la siguiente");
        double damage = player.getAttributeValue(net.minecraft.entity.attribute.EntityAttributes.GENERIC_ATTACK_DAMAGE);
        com.mimod.guild.Guilds.onComplete(player, com.mimod.guild.Guilds.current(player, hunters));
        com.mimod.guild.Guilds.onComplete(player, com.mimod.guild.Guilds.current(player, hunters));
        ctx.assertTrue(com.mimod.guild.Guilds.rank(player, hunters) == 1
                && player.getAttributeValue(net.minecraft.entity.attribute.EntityAttributes.GENERIC_ATTACK_DAMAGE) > damage, "El rango no da su ventaja");
        ctx.assertTrue(com.mimod.guild.Guilds.current(player, hunters).count() == 6, "Las tareas no crecen con el rango (4 bandidos × 1,5)");
        ctx.assertTrue(com.mimod.guild.Guilds.rank(1000) == 4 && com.mimod.guild.Guilds.rank(99) == 0, "Umbrales de rango mal");
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void anvilIsNeverTooExpensive(TestContext ctx) {
        var player = survivalPlayer(ctx, 2);
        player.experienceLevel = 1000;
        var anvil = new net.minecraft.screen.AnvilScreenHandler(1, player.getInventory(),
                net.minecraft.screen.ScreenHandlerContext.create(ctx.getWorld(), ctx.getAbsolutePos(new BlockPos(1, 2, 1))));
        // Espada con un coste de reparación enorme: en vanilla daría «¡Demasiado caro!» (sin resultado).
        ItemStack sword = new ItemStack(net.minecraft.item.Items.DIAMOND_SWORD);
        sword.set(net.minecraft.component.DataComponentTypes.REPAIR_COST, 60);
        sword.setDamage(500);
        anvil.getSlot(0).setStack(sword);
        anvil.getSlot(1).setStack(new ItemStack(net.minecraft.item.Items.DIAMOND));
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
        net.minecraft.util.math.Vec3d mouth = caster.getEyePos();
        com.mimod.entity.BigCreatures.breathe(world, caster, mouth, new net.minecraft.util.math.Vec3d(1, 0, 0), 6, 3F, com.mimod.entity.BigCreatures.Breath.FIRE);
        ctx.assertTrue(front.isOnFire() && !back.isOnFire(), "El aliento no va en cono hacia delante");
        // Partes: se crean, siguen al cuerpo y le pasan el daño multiplicado.
        var specs = List.of(new com.mimod.entity.BigCreatures.PartSpec("head", 2, 0.5, 0, 1F, 1.5F));
        var parts = com.mimod.entity.BigCreatures.tickParts(caster, null, specs);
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
        ctx.assertTrue(com.mimod.entity.BigCreatures.smash(smasher) > 0 && ctx.getBlockState(dirt).isAir(), "No rompe bloques al chocar");
        // Cría de dragón: guarida con tesoro.
        var player = survivalPlayer(ctx, 2);
        var pet = ctx.spawnEntity(ModEntities.DRAGON_PET, 3, 2, 6);
        pet.setOwner(player);
        player.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, new ItemStack(net.minecraft.item.Items.GOLD_INGOT));
        pet.interactMob(player, net.minecraft.util.Hand.MAIN_HAND);
        for (int i = 0; i < 4; i++) ctx.setBlockState(new BlockPos(1 + i, 2, 7), Blocks.GOLD_BLOCK);
        ctx.assertTrue(pet.home() != null && pet.countHoard() == 4 && pet.hunger() == 100, "La guarida o el tesoro no funcionan");
        parts.forEach(net.minecraft.entity.Entity::discard);
        removePlayer(ctx, player);
        // Miedo (cuando ya están en el suelo; recién aparecidos no pueden buscar camino).
        ctx.runAtTick(10, () -> {
            ctx.assertTrue(com.mimod.entity.BigCreatures.scare(caster, 3) > 0 && calf.getNavigation().isFollowingPath(), "Los animales no huyen");
            ctx.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void structuresHaveVariantsAndWeathering(TestContext ctx) {
        var templates = ctx.getWorld().getStructureTemplateManager();
        for (String name : List.of("dungeon", "stone_ruin", "bandit_camp")) {
            for (String v : List.of("", "_2", "_3")) {
                ctx.assertTrue(templates.getTemplate(Identifier.of("mimod", name + v)).isPresent(), "Falta la variante " + name + v);
            }
            var pool = ctx.getWorld().getRegistryManager().get(RegistryKeys.TEMPLATE_POOL).get(Identifier.of("mimod", name + "/start"));
            ctx.assertTrue(pool != null && pool.getElementCount() == 3, "El pool de " + name + " no tiene 3 variantes");
        }
        ctx.assertTrue(ctx.getWorld().getRegistryManager().get(RegistryKeys.PROCESSOR_LIST).containsId(Identifier.of("mimod", "weathering")),
                "Falta el procesador de envejecido");
        var set = ctx.getWorld().getRegistryManager().get(RegistryKeys.STRUCTURE_SET).get(Identifier.of("mimod", "stone_ruin"));
        ctx.assertTrue(set != null && set.placement() instanceof net.minecraft.world.gen.chunk.placement.RandomSpreadStructurePlacement, "Colocación mal");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void creeperVariantsLeaveTheirMark(TestContext ctx) {
        for (int x = 0; x < 7; x++) for (int z = 0; z < 7; z++) ctx.setBlockState(new BlockPos(x, 1, z), Blocks.STONE);
        var player = survivalPlayer(ctx, 3);
        BlockPos center = ctx.getAbsolutePos(new BlockPos(3, 2, 3));
        com.mimod.entity.CreeperVariants.aftermath(ctx.getWorld(), center, com.mimod.entity.CreeperVariants.Kind.FROST);
        ctx.assertTrue(player.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.SLOWNESS) && player.getFrozenTicks() > 0, "El de escarcha no congela");
        com.mimod.entity.CreeperVariants.aftermath(ctx.getWorld(), center, com.mimod.entity.CreeperVariants.Kind.TOXIC);
        ctx.assertTrue(!ctx.getWorld().getEntitiesByClass(net.minecraft.entity.AreaEffectCloudEntity.class, new net.minecraft.util.math.Box(center).expand(2), e -> true).isEmpty(),
                "El tóxico no deja nube");
        com.mimod.entity.CreeperVariants.aftermath(ctx.getWorld(), center, com.mimod.entity.CreeperVariants.Kind.MAGMA);
        ctx.assertTrue(player.isOnFire(), "El de magma no quema");
        for (var type : com.mimod.entity.CreeperVariants.ALL) {
            var creeper = type.create(ctx.getWorld());
            ctx.assertTrue(creeper != null && creeper.kind() != null, "Variante sin tipo: " + type);
        }
        ctx.assertTrue(com.mimod.entity.CreeperVariants.MAGMA_CREEPER.isFireImmune(), "El de magma arde");
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 40)
    public void decorationsWork(TestContext ctx) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) ctx.setBlockState(new BlockPos(x, 1, z), Blocks.STONE);
        var player = survivalPlayer(ctx, 2);
        BlockPos chair = ctx.getAbsolutePos(new BlockPos(1, 2, 1));
        ctx.setBlockState(new BlockPos(1, 2, 1), com.mimod.decor.Decorations.CHAIR);
        ctx.assertTrue(com.mimod.decor.Decorations.sit(ctx.getWorld(), chair, player) && player.getVehicle() instanceof com.mimod.decor.Decorations.SeatEntity,
                "No se puede sentar en la silla");
        player.stopRiding();
        BlockPos lamp = new BlockPos(3, 2, 1);
        ctx.setBlockState(lamp, com.mimod.decor.Decorations.LAMP);
        ctx.useBlock(lamp, player);
        ctx.assertTrue(!ctx.getBlockState(lamp).get(com.mimod.decor.Decorations.LampBlock.LIT), "La lámpara no se apaga");
        BlockPos basket = new BlockPos(1, 2, 3);
        ctx.setBlockState(basket, com.mimod.decor.Decorations.BASKET);
        ctx.assertTrue(ctx.getBlockEntity(basket) instanceof com.mimod.decor.Decorations.BasketEntity b && b.size() == 9, "El cesto no guarda 9");
        BlockPos fire = new BlockPos(3, 2, 3);
        ctx.setBlockState(fire, com.mimod.decor.Decorations.FIREPLACE);
        com.mimod.decor.Decorations.FireplaceBlock.warm(ctx.getWorld(), ctx.getAbsolutePos(fire));
        ctx.assertTrue(player.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.REGENERATION), "La chimenea no regenera");
        ctx.runAtTick(5, () -> {
            ctx.assertTrue(ctx.getWorld().getEntitiesByClass(com.mimod.decor.Decorations.SeatEntity.class, new net.minecraft.util.math.Box(chair), e -> true).isEmpty(),
                    "El asiento no desaparece al levantarse");
            removePlayer(ctx, player);
            ctx.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void grandCastleHasEveryMonsterAndTheEmperor(TestContext ctx) {
        var mobs = com.mimod.world.GrandCastle.mobs();
        ctx.assertTrue(mobs.size() >= 40 && mobs.contains(EntityType.ZOMBIE) && mobs.contains(EntityType.ENDERMAN)
                && mobs.contains(ModEntities.VOID_WATCHER), "Faltan monstruos en el castillo: " + mobs.size());
        ctx.assertTrue(mobs.stream().noneMatch(ModEntities.BOSSES::contains) && !mobs.contains(ModEntities.CASTLE_EMPEROR)
                && !mobs.contains(EntityType.WITHER), "Un jefe se coló en las oleadas");
        var throne = (com.mimod.world.Dungeons.CoreBlock) com.mimod.world.Dungeons.CASTLE_THRONE;
        ctx.assertTrue(throne.totalWaves() == com.mimod.world.GrandCastle.waveCount() + 1 && throne.totalWaves() >= 5, "Oleadas del castillo mal");
        var emperor = ModEntities.CASTLE_EMPEROR.create(ctx.getWorld());
        ctx.assertTrue(emperor.getMaxHealth() >= 1024, "El emperador es débil");
        var template = ctx.getWorld().getStructureTemplateManager().getTemplate(Identifier.of("mimod", "grand_castle"));
        ctx.assertTrue(template.isPresent() && template.get().getSize().getX() == 63, "Falta la plantilla del castillo");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void dungeonWavesGrowWithWorldDifficulty(TestContext ctx) {
        var wave = com.mimod.world.Dungeons.WAVES.get(0);
        ctx.assertTrue(com.mimod.world.Dungeons.CoreEntity.scaled(wave, 0).size() == wave.size(), "Al principio la oleada no debe crecer");
        ctx.assertTrue(com.mimod.world.Dungeons.CoreEntity.scaled(wave, 5).size() == wave.size() + 2, "Con nivel 5 deben salir 2 monstruos más");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void mountsLevelUpAndGetStronger(TestContext ctx) {
        ctx.setBlockState(new BlockPos(1, 1, 1), Blocks.STONE);
        var wolf = ctx.spawnEntity(com.mimod.entity.Mounts.GIANT_WOLF, 1, 2, 1);
        double health = wolf.getMaxHealth(), speed = wolf.getAttributeValue(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MOVEMENT_SPEED);
        ctx.assertTrue(com.mimod.entity.MountEntity.levelFor(29) == 0 && com.mimod.entity.MountEntity.levelFor(30) == 1
                && com.mimod.entity.MountEntity.levelFor(100000) == com.mimod.entity.MountEntity.MAX_LEVEL, "Umbrales de nivel mal");
        wolf.addMountXp(750);
        ctx.assertTrue(wolf.level() == 5 && wolf.getMaxHealth() > health * 1.4
                && wolf.getAttributeValue(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MOVEMENT_SPEED) > speed, "La montura no mejora al subir de nivel");
        var nbt = new net.minecraft.nbt.NbtCompound();
        wolf.writeCustomDataToNbt(nbt);
        ctx.assertTrue(nbt.getInt("MountXp") == 750, "El nivel no se guarda");
        wolf.discard();
        ctx.complete();
    }

    // ------------------------------------------------------------------ gusano de mina

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void mineWormLooksLikeItsDimension(TestContext ctx) {
        var server = ctx.getWorld().getServer();
        for (var variant : com.mimod.entity.DimensionVariant.values()) {
            var key = RegistryKey.of(RegistryKeys.WORLD, variant.dimension);
            ctx.assertTrue(server.getWorld(key) != null, "No existe la dimensión " + variant.dimension);
            ctx.assertTrue(com.mimod.entity.DimensionVariant.of(key) == variant, "Variante equivocada para " + variant.dimension);
        }
        var worm = ModEntities.MINE_WORM.spawn(ctx.getWorld(), ctx.getAbsolutePos(new BlockPos(1, 2, 1)), net.minecraft.entity.SpawnReason.NATURAL);
        ctx.assertTrue(worm != null && worm.getVariant() == com.mimod.entity.DimensionVariant.OVERWORLD, "El gusano del mundo normal no tiene su variante");
        ctx.assertTrue(server.getReloadableRegistries().getLootTable(ModEntities.MINE_WORM.getLootTableId()) != net.minecraft.loot.LootTable.EMPTY,
                "Falta el botín del gusano");
        ctx.complete();
    }

    // ------------------------------------------------------------------ almacenamiento

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void storageCablesLinkDistantChestsToTheTerminal(TestContext ctx) {
        BlockPos terminal = new BlockPos(0, 1, 0), far = new BlockPos(4, 1, 0);
        ctx.setBlockState(terminal, com.mimod.storage.Storage.TERMINAL);
        ctx.setBlockState(far, Blocks.CHEST);
        ((net.minecraft.inventory.Inventory) ctx.getBlockEntity(far)).setStack(0, new ItemStack(net.minecraft.item.Items.DIAMOND, 5));
        var world = ctx.getWorld();
        ctx.assertTrue(com.mimod.storage.StorageNetwork.scan(world, ctx.getAbsolutePos(terminal)).containers() == 0, "Sin tubos no debía verlo");
        for (int x = 1; x < 4; x++) {
            BlockPos abs = ctx.getAbsolutePos(new BlockPos(x, 1, 0));
            world.setBlockState(abs, com.mimod.storage.StorageCableBlock.withConnections(world, abs, com.mimod.storage.Storage.CABLE.getDefaultState()));
        }
        var cable = ctx.getBlockState(new BlockPos(1, 1, 0));
        ctx.assertTrue(cable.get(net.minecraft.block.ConnectingBlock.WEST) && cable.get(net.minecraft.block.ConnectingBlock.EAST)
                && !cable.get(net.minecraft.block.ConnectingBlock.UP), "El tubo no se unió a sus vecinos");
        ctx.assertTrue(ctx.getBlockState(new BlockPos(3, 1, 0)).get(net.minecraft.block.ConnectingBlock.EAST), "El tubo no se unió al cofre");
        var network = com.mimod.storage.StorageNetwork.scan(world, ctx.getAbsolutePos(terminal));
        ctx.assertTrue(network.containers() == 1 && network.contents().getFirst().count() == 5, "El tubo no llevó al cofre");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void storageImporterAndExporterMoveItemsWithTheirFilter(TestContext ctx) {
        BlockPos terminal = new BlockPos(0, 1, 0), netChest = new BlockPos(1, 1, 0), source = new BlockPos(3, 1, 0), dest = new BlockPos(1, 1, 2);
        ctx.setBlockState(terminal, com.mimod.storage.Storage.TERMINAL);
        ctx.setBlockState(netChest, Blocks.CHEST);
        ctx.setBlockState(source, Blocks.CHEST);
        ctx.setBlockState(dest, Blocks.CHEST);
        ctx.setBlockState(new BlockPos(2, 1, 0), com.mimod.storage.Storage.IMPORTER.getDefaultState()
                .with(com.mimod.storage.StoragePortBlock.FACING, net.minecraft.util.math.Direction.EAST));
        ctx.setBlockState(new BlockPos(1, 1, 1), com.mimod.storage.Storage.EXPORTER.getDefaultState()
                .with(com.mimod.storage.StoragePortBlock.FACING, net.minecraft.util.math.Direction.SOUTH));
        var src = (net.minecraft.inventory.Inventory) ctx.getBlockEntity(source);
        src.setStack(0, new ItemStack(net.minecraft.item.Items.COBBLESTONE, 16));
        var world = ctx.getWorld();
        ctx.assertTrue(com.mimod.storage.StorageNetwork.scan(world, ctx.getAbsolutePos(terminal)).containers() == 1,
                "Los cofres a los que miran los puertos no son de la red");
        var importer = (com.mimod.storage.StoragePortBlock.PortEntity) ctx.getBlockEntity(new BlockPos(2, 1, 0));
        ctx.assertTrue(importer.transfer() == 8 && src.getStack(0).getCount() == 8, "El importador no metió 8");
        var netInv = (net.minecraft.inventory.Inventory) ctx.getBlockEntity(netChest);
        ctx.assertTrue(netInv.count(net.minecraft.item.Items.COBBLESTONE) == 8, "La red no recibió la roca");
        var exporter = (com.mimod.storage.StoragePortBlock.PortEntity) ctx.getBlockEntity(new BlockPos(1, 1, 1));
        ctx.assertTrue(exporter.transfer() == 0, "Sin filtro el exportador no saca nada");
        exporter.filter = new ItemStack(net.minecraft.item.Items.COBBLESTONE);
        ctx.assertTrue(exporter.transfer() == 8, "El exportador no sacó 8");
        ctx.assertTrue(((net.minecraft.inventory.Inventory) ctx.getBlockEntity(dest)).count(net.minecraft.item.Items.COBBLESTONE) == 8
                && netInv.count(net.minecraft.item.Items.COBBLESTONE) == 0, "La roca no llegó al cofre del exportador");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void backpackUpgradesFeedAndRestock(TestContext ctx) {
        var player = survivalPlayer(ctx, 1);
        var item = (com.mimod.backpack.BackpackItem) com.mimod.backpack.Backpacks.BACKPACK;
        ItemStack bag = new ItemStack(item);
        bag.set(net.minecraft.component.DataComponentTypes.CONTAINER, net.minecraft.component.type.ContainerComponent.fromStacks(
                List.of(new ItemStack(Items.BREAD, 2), new ItemStack(Items.TORCH, 30))));
        ctx.assertTrue(com.mimod.backpack.BackpackUpgrades.add(bag, com.mimod.backpack.BackpackUpgrades.Upgrade.FEEDING)
                && !com.mimod.backpack.BackpackUpgrades.add(bag, com.mimod.backpack.BackpackUpgrades.Upgrade.FEEDING), "Mejora repetida");
        player.getHungerManager().setFoodLevel(6);
        ctx.assertTrue(com.mimod.backpack.BackpackUpgrades.feed(player, bag, item) && player.getHungerManager().getFoodLevel() > 6, "No comió de la mochila");
        player.getInventory().selectedSlot = 0;
        player.getInventory().setStack(0, new ItemStack(Items.TORCH, 2));
        ctx.assertTrue(com.mimod.backpack.BackpackUpgrades.restock(player, bag, item) && player.getMainHandStack().getCount() == 32, "No repuso la mano");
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
        var box = (net.minecraft.block.entity.LootableContainerBlockEntity) ctx.getBlockEntity(chestPos);
        box.setLootTable(net.minecraft.registry.RegistryKey.of(net.minecraft.registry.RegistryKeys.LOOT_TABLE, Identifier.ofVanilla("chests/simple_dungeon")), 42L);
        var mine = com.mimod.world.PersonalLoot.personal(a, box);
        ctx.assertTrue(mine != null && !mine.isEmpty() && box.getLootTable() == null, "El cofre no dio botín propio");
        mine.clear();
        ctx.assertTrue(com.mimod.world.PersonalLoot.personal(a, box).isEmpty(), "No se guardó lo que sacó el jugador");
        ctx.assertTrue(!com.mimod.world.PersonalLoot.personal(b, box).isEmpty(), "El otro jugador se quedó sin botín");
        // Tumba: guarda todo y solo el dueño la abre.
        for (int x = 0; x < 3; x++) for (int z = 0; z < 3; z++) ctx.setBlockState(new BlockPos(x, 0, z), Blocks.STONE);
        a.getInventory().clear();
        a.getInventory().insertStack(new ItemStack(Items.DIAMOND, 3));
        a.equipStack(net.minecraft.entity.EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
        ctx.assertTrue(com.mimod.world.Graves.bury(a) && a.getInventory().isEmpty(), "No se hizo la tumba");
        BlockPos gravePos = a.getBlockPos();
        ctx.assertTrue(ctx.getWorld().getBlockEntity(gravePos) instanceof com.mimod.world.Graves.GraveEntity, "No hay tumba donde murió");
        var grave = (com.mimod.world.Graves.GraveEntity) ctx.getWorld().getBlockEntity(gravePos);
        ctx.assertTrue(!grave.canOpen(b) && grave.canOpen(a) && grave.items.size() == 2, "La tumba no es solo del dueño");
        com.mimod.world.Graves.restore(a, grave);
        ctx.assertTrue(a.getEquippedStack(net.minecraft.entity.EquipmentSlot.CHEST).isOf(Items.IRON_CHESTPLATE) && a.getInventory().count(Items.DIAMOND) == 3,
                "La tumba no devolvió las cosas");
        ctx.getWorld().removeBlock(gravePos, false);
        // Variedad: repetir la misma comida alimenta menos.
        a.getHungerManager().setFoodLevel(0);
        ItemStack bread = new ItemStack(Items.BREAD, 5);
        var food = bread.get(net.minecraft.component.DataComponentTypes.FOOD);
        a.eatFood(ctx.getWorld(), bread, food);
        a.eatFood(ctx.getWorld(), bread, food);
        ctx.assertTrue(a.getHungerManager().getFoodLevel() == 9 && com.mimod.farm.Diet.factor(a.getAttachedOrCreate(com.mimod.farm.Diet.RECENT), Items.BREAD) == 0.5F,
                "El pan repetido llena igual: " + a.getHungerManager().getFoodLevel());
        removePlayer(ctx, a);
        removePlayer(ctx, b);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void quirkyFaunaHaveTheirHabits(TestContext ctx) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) ctx.setBlockState(new BlockPos(x, 0, z), Blocks.DIRT);
        ctx.setBlockState(new BlockPos(4, 1, 4), Blocks.CHEST);
        var chest = (net.minecraft.inventory.Inventory) ctx.getBlockEntity(new BlockPos(4, 1, 4));
        chest.setStack(0, new ItemStack(Items.BREAD, 2));
        var raccoon = ctx.spawnEntity(com.mimod.entity.QuirkyFauna.RACCOON, new BlockPos(2, 1, 2));
        ctx.assertTrue(raccoon.steal() && raccoon.getMainHandStack().isOf(Items.BREAD) && chest.getStack(0).getCount() == 1, "El mapache no robó comida");
        ctx.setBlockState(new BlockPos(2, 1, 2), Blocks.WATER);
        raccoon.refreshPositionAndAngles(ctx.getAbsolute(new net.minecraft.util.math.Vec3d(2.5, 1, 2.5)), 0, 0);
        for (int i = 0; i < 8; i++) raccoon.wash();
        ctx.assertTrue(raccoon.getMainHandStack().isEmpty(), "El mapache no lavó ni se comió la comida");
        var pangolin = ctx.spawnEntity(com.mimod.entity.QuirkyFauna.PANGOLIN, new BlockPos(1, 1, 3));
        var hit = ctx.getWorld().getDamageSources().generic();
        pangolin.damage(hit, 2);
        float before = pangolin.getHealth();
        pangolin.timeUntilRegen = 0;
        pangolin.damage(hit, 5);
        ctx.assertTrue(pangolin.rolled() && before - pangolin.getHealth() <= 1.01F, "El pangolín no se enrolló: " + (before - pangolin.getHealth()));
        var mole = ctx.spawnEntity(com.mimod.entity.QuirkyFauna.MOLE, new BlockPos(3, 1, 1));
        ctx.runAtTick(5, () -> {
            ctx.assertTrue(mole.dig(), "El topo no desenterró nada");
            ctx.assertTrue(!ctx.getWorld().getEntitiesByClass(net.minecraft.entity.ItemEntity.class, mole.getBoundingBox().expand(2), e -> true).isEmpty(), "No hay hallazgo");
            ctx.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void betterDungeonsAndMineshafts(TestContext ctx) {
        var world = ctx.getWorld();
        BlockPos o = ctx.getAbsolutePos(new BlockPos(5, 2, 5));
        for (BlockPos p : BlockPos.iterate(o.add(-4, -1, -4), o.add(4, 5, 4))) world.setBlockState(p, Blocks.STONE.getDefaultState());
        for (int y = 0; y < 2; y++) world.setBlockState(o.add(4, y, 0), Blocks.AIR.getDefaultState()); // una abertura
        ctx.assertTrue(com.mimod.world.BetterDungeons.canPlace(world, o), "La cripta no cabe en una cueva cerrada con una abertura");
        com.mimod.world.BetterDungeons.build(world, o, world.getRandom(), com.mimod.world.BetterDungeons.Variant.CRYPT);
        ctx.assertTrue(world.getBlockState(o).isOf(Blocks.SPAWNER), "La cripta no tiene generador");
        long chests = java.util.stream.StreamSupport.stream(BlockPos.iterate(o.add(-4, 0, -4), o.add(4, 0, 4)).spliterator(), false)
                .filter(p -> world.getBlockState(p).isOf(Blocks.CHEST)).count();
        ctx.assertTrue(chests >= 2 && world.isAir(o.add(4, 0, 0)), "La cripta no tiene cofres o tapó la abertura: " + chests);
        // Soporte de mina: dos postes y una viga de tres tablas.
        BlockPos m = ctx.getAbsolutePos(new BlockPos(2, 1, 12));
        for (int y = 0; y < 2; y++) { world.setBlockState(m.add(-1, y, 0), Blocks.OAK_FENCE.getDefaultState()); world.setBlockState(m.add(1, y, 0), Blocks.OAK_FENCE.getDefaultState()); }
        for (int x = -1; x <= 1; x++) world.setBlockState(m.add(x, 2, 0), Blocks.OAK_PLANKS.getDefaultState());
        world.setBlockState(m.down(), Blocks.STONE.getDefaultState());
        world.setBlockState(m, Blocks.RAIL.getDefaultState());
        com.mimod.world.BetterDungeons.decorateMine(world, m.add(-2, -1, -1), m.add(2, 3, 1), world.getRandom(), 1F);
        ctx.assertTrue(world.getBlockState(m.up()).isOf(Blocks.LANTERN), "No colgó el farolillo en la viga");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void spouseBringsGiftsAndDivorceEndsMarriage(TestContext ctx) {
        var player = survivalPlayer(ctx, 1);
        var villager = ctx.spawnEntity(EntityType.VILLAGER, new BlockPos(2, 1, 2));
        var l = com.mimod.village.VillagerLife.life(villager);
        villager.setAttached(com.mimod.village.VillagerLife.LIFE, new com.mimod.village.VillagerLife.Life(l.name(), l.female(), l.personality(), l.likes(),
                l.dislikes(), l.relations(), l.days(), player.getUuidAsString(), l.parent()));
        player.setAttached(com.mimod.village.VillagerLife.SPOUSE, villager.getUuidAsString());
        int before = player.getInventory().main.stream().mapToInt(ItemStack::getCount).sum();
        ctx.assertTrue(com.mimod.village.VillagerLife.giveSpouseGift(player) && !com.mimod.village.VillagerLife.giveSpouseGift(player), "El cónyuge no dio un regalo al día");
        ctx.assertTrue(player.getInventory().main.stream().mapToInt(ItemStack::getCount).sum() == before + 1, "No llegó el regalo");
        com.mimod.village.VillagerLife.act(player, villager, com.mimod.village.VillagerLife.Action.DIVORCE, 0);
        ctx.assertTrue(player.getAttachedOrElse(com.mimod.village.VillagerLife.SPOUSE, "").isEmpty()
                && com.mimod.village.VillagerLife.life(villager).spouse().isEmpty(), "El divorcio no deshizo la boda");
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void forgeLordTelegraphsAttacksByPhase(TestContext ctx) {
        for (int x = 0; x < 9; x++) for (int z = 0; z < 9; z++) ctx.setBlockState(new BlockPos(x, 0, z), Blocks.STONE);
        var world = ctx.getWorld();
        var boss = com.mimod.adventure.ForgeLord.summon(world, ctx.getAbsolutePos(new BlockPos(4, 1, 4)));
        var player = survivalPlayer(ctx, 1);
        player.refreshPositionAndAngles(boss.getX() + 2, boss.getY(), boss.getZ(), 0, 0);
        ctx.assertTrue(boss.healthPhase() == 1 && boss.choose(2) != com.mimod.adventure.ForgeLord.Pose.CHARGE, "Fase 1 mal elegida");
        boss.start(com.mimod.adventure.ForgeLord.Pose.SLAM);
        ctx.assertTrue("slam".equals(boss.rigPose()), "Sin pose de martillazo");
        for (int i = 0; i < 17; i++) boss.tickPose(world);
        ctx.assertTrue(boss.slam(world) == 1, "El martillazo no alcanzó al jugador cercano");
        for (int i = 0; i < 20; i++) boss.tickPose(world);
        ctx.assertTrue(boss.pose() == com.mimod.adventure.ForgeLord.Pose.NONE && boss.cooldown > 0, "La pose no terminó");
        boss.setHealth(boss.getMaxHealth() * 0.2F);
        boss.phase = boss.healthPhase();
        ctx.assertTrue(boss.phase == 3 && boss.choose(10) != com.mimod.adventure.ForgeLord.Pose.SLAM, "La fase 3 no cambia de ataques");
        boss.start(com.mimod.adventure.ForgeLord.Pose.ERUPT);
        boss.tickPose(world);
        ctx.assertTrue(!boss.eruptions.isEmpty(), "La erupción no marcó sitios antes de estallar");
        boss.discard();
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void foodBagsSkipRepetitionWhenVaried(TestContext ctx) {
        var player = survivalPlayer(ctx, 1);
        var bags = com.mimod.farm.FoodBagItem.SMALL;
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
            com.mimod.farm.Diet.bagKinds = 3;
            player.eatFood(ctx.getWorld(), new ItemStack(Items.BREAD), Items.BREAD.getComponents().get(net.minecraft.component.DataComponentTypes.FOOD));
            com.mimod.farm.Diet.bagKinds = 0;
        }
        ctx.assertTrue(player.getHungerManager().getFoodLevel() == 15, "Con bolsa variada contó la repetición: " + player.getHungerManager().getFoodLevel());
        // Un solo tipo: cuenta, pero menos que sin bolsa (5 + 4,5 → 5 + 5 redondeado... usa el factor).
        var recent = player.getAttachedOrCreate(com.mimod.farm.Diet.RECENT);
        ctx.assertTrue(com.mimod.farm.Diet.bagFactor(recent, Items.BREAD) > com.mimod.farm.Diet.factor(recent, Items.BREAD), "La bolsa de un tipo no castiga menos");
        // Comer directamente: elige la menos repetida y la saca de la bolsa.
        player.getHungerManager().setFoodLevel(0);
        ItemStack eaten = com.mimod.farm.FoodBagItem.eatFrom(player, bag);
        ctx.assertTrue(!eaten.isOf(Items.BREAD) && !eaten.isEmpty() && player.getHungerManager().getFoodLevel() > 0, "No comió de la bolsa la comida menos repetida");
        ItemStack big = new ItemStack(com.mimod.farm.FoodBagItem.LARGE);
        Item[] six = {Items.BREAD, Items.APPLE, Items.CARROT, Items.COOKED_COD, Items.BAKED_POTATO, Items.COOKIE};
        for (Item i : six) com.mimod.farm.FoodBagItem.LARGE.insert(big, new ItemStack(i));
        ctx.assertTrue(com.mimod.farm.FoodBagItem.contents(big).size() == 6 && com.mimod.farm.FoodBagItem.LARGE.insert(big, new ItemStack(Items.BEEF)) == 0,
                "La bolsa grande no guarda 6 tipos");
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void guardianTorchStopsNaturalMonsters(TestContext ctx) {
        var zombie = EntityType.ZOMBIE.create(ctx.getWorld());
        zombie.refreshPositionAndAngles(ctx.getAbsolute(new net.minecraft.util.math.Vec3d(10.5, 1, 10.5)), 0, 0);
        ctx.assertTrue(!com.mimod.world.GuardianTorch.blocks(zombie, ctx.getWorld(), net.minecraft.entity.SpawnReason.NATURAL), "Bloquea sin antorcha");
        ctx.setBlockState(new BlockPos(1, 1, 1), com.mimod.world.GuardianTorch.TORCH);
        ctx.assertTrue(com.mimod.world.GuardianTorch.blocks(zombie, ctx.getWorld(), net.minecraft.entity.SpawnReason.NATURAL)
                && !zombie.canSpawn(ctx.getWorld(), net.minecraft.entity.SpawnReason.NATURAL), "La antorcha no impide la aparición natural");
        ctx.assertTrue(!com.mimod.world.GuardianTorch.blocks(zombie, ctx.getWorld(), net.minecraft.entity.SpawnReason.SPAWNER), "Bloquea también los generadores");
        ctx.setBlockState(new BlockPos(1, 1, 1), Blocks.AIR);
        ctx.assertTrue(!com.mimod.world.GuardianTorch.blocks(zombie, ctx.getWorld(), net.minecraft.entity.SpawnReason.NATURAL), "Sigue protegiendo tras romperla");
        zombie.discard();
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void handLightFollowsTheTorch(TestContext ctx) {
        var player = survivalPlayer(ctx, 1);
        player.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, new ItemStack(Items.TORCH));
        com.mimod.world.HandLights.update(player);
        BlockPos at = com.mimod.world.HandLights.placed(player);
        ctx.assertTrue(at != null && ctx.getWorld().getBlockState(at).isOf(Blocks.LIGHT)
                && ctx.getWorld().getBlockState(at).get(net.minecraft.block.LightBlock.LEVEL_15) == 14, "La antorcha en la mano no da luz");
        player.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, ItemStack.EMPTY);
        com.mimod.world.HandLights.update(player);
        ctx.assertTrue(com.mimod.world.HandLights.placed(player) == null && ctx.getWorld().getBlockState(at).isAir(), "La luz no se quitó al guardar la antorcha");
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void jarUrnAndBunting(TestContext ctx) {
        ctx.setBlockState(new BlockPos(1, 1, 1), com.mimod.decor.Supplies.JAR);
        var jar = (com.mimod.decor.Supplies.JarEntity) ctx.getBlockEntity(new BlockPos(1, 1, 1));
        ItemStack cookies = new ItemStack(Items.COOKIE, 40);
        ctx.assertTrue(jar.insert(cookies) == 40 && jar.insert(new ItemStack(Items.APPLE)) == 0 && jar.insert(new ItemStack(Items.COOKIE, 30)) == 24,
                "El frasco no guarda un solo tipo hasta un montón");
        ctx.assertTrue(jar.take(1).getCount() == 1 && jar.stack.getCount() == 63, "No se saca del frasco");
        var urnLoot = ctx.getWorld().getServer().getReloadableRegistries().getLootTable(net.minecraft.registry.RegistryKey.of(
                net.minecraft.registry.RegistryKeys.LOOT_TABLE, Identifier.of("mimod", "gameplay/urn_contents")));
        var drops = urnLoot.generateLoot(new net.minecraft.loot.context.LootContextParameterSet.Builder(ctx.getWorld()).build(net.minecraft.loot.context.LootContextTypes.EMPTY));
        ctx.assertTrue(!drops.isEmpty(), "La vasija no suelta nada");
        ctx.setBlockState(new BlockPos(3, 1, 1), com.mimod.decor.Supplies.BUNTING);
        ctx.assertTrue(ctx.getBlockState(new BlockPos(3, 1, 1)).getCollisionShape(ctx.getWorld(), ctx.getAbsolutePos(new BlockPos(3, 1, 1))).isEmpty(), "Los banderines estorban");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void newCropsGrowAndCookIntoDishes(TestContext ctx) {
        var crop = com.mimod.farm.Farming.Crop.EGGPLANT;
        ctx.setBlockState(new BlockPos(1, 0, 1), Blocks.FARMLAND);
        ctx.setBlockState(new BlockPos(1, 1, 1), crop.block.withAge(crop.block.getMaxAge()));
        ctx.assertTrue(crop.block.isMature(ctx.getBlockState(new BlockPos(1, 1, 1))) && crop.produce.getComponents().contains(net.minecraft.component.DataComponentTypes.FOOD),
                "La berenjena no crece o no se come");
        ctx.assertTrue(com.mimod.farm.Cooking.match(List.of(com.mimod.farm.Farming.Crop.ONION.produce, com.mimod.farm.Farming.Crop.BELL_PEPPER.produce,
                crop.produce, com.mimod.farm.Farming.Crop.TOMATO.produce)) == com.mimod.farm.Cooking.RATATOUILLE, "No sale el pisto");
        ctx.assertTrue(com.mimod.farm.Cooking.match(List.of(com.mimod.farm.Farming.Crop.PEANUT.produce, com.mimod.farm.Cooking.CHICKEN_CUTS,
                com.mimod.farm.Farming.Crop.CHILI.produce, com.mimod.farm.Farming.Crop.ONION.produce)) == com.mimod.farm.Cooking.PEANUT_STEW, "No sale el guiso de cacahuete");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void harvestLeavesAndOrbs(TestContext ctx) {
        var player = survivalPlayer(ctx, 1);
        BlockPos crop = new BlockPos(2, 1, 2);
        ctx.setBlockState(crop.down(), Blocks.FARMLAND);
        ctx.setBlockState(crop, ((net.minecraft.block.CropBlock) Blocks.WHEAT).withAge(7));
        com.mimod.world.QualityOfLife.harvest(ctx.getWorld(), ctx.getAbsolutePos(crop), player);
        ctx.assertTrue(ctx.getBlockState(crop).isOf(Blocks.WHEAT) && ((net.minecraft.block.CropBlock) Blocks.WHEAT).getAge(ctx.getBlockState(crop)) == 0,
                "El trigo no se replantó");
        ctx.assertTrue(!ctx.getWorld().getEntitiesByClass(net.minecraft.entity.ItemEntity.class, new net.minecraft.util.math.Box(ctx.getAbsolutePos(crop)).expand(2),
                e -> e.getStack().isOf(Items.WHEAT)).isEmpty(), "No soltó el trigo");
        BlockPos leaf = new BlockPos(5, 1, 5);
        ctx.setBlockState(leaf, Blocks.OAK_LEAVES.getDefaultState().with(net.minecraft.block.LeavesBlock.DISTANCE, 7));
        com.mimod.world.QualityOfLife.leavesAround(ctx.getWorld(), ctx.getAbsolutePos(leaf));
        ctx.runAtTick(70, () -> {
            com.mimod.world.QualityOfLife.tickDecay();
            ctx.assertTrue(ctx.getBlockState(leaf).isAir(), "Las hojas sin tronco no cayeron");
            var orb = new net.minecraft.entity.ExperienceOrbEntity(ctx.getWorld(), player.getX(), player.getY(), player.getZ(), 7);
            var orb2 = new net.minecraft.entity.ExperienceOrbEntity(ctx.getWorld(), player.getX() + 1, player.getY(), player.getZ(), 5);
            ctx.getWorld().spawnEntity(orb);
            ctx.getWorld().spawnEntity(orb2);
            int before = player.totalExperience;
            ctx.assertTrue(com.mimod.world.QualityOfLife.gatherOrbs(player) == 2 && player.totalExperience == before + 12, "No recogió los orbes de golpe");
            removePlayer(ctx, player);
            ctx.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void rarityRollsAffixesLootAndColor(TestContext ctx) {
        var random = ctx.getWorld().getRandom();
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        com.mimod.item.CraftRarity.set(sword, com.mimod.item.CraftRarity.EPIC, random);
        ctx.assertTrue(com.mimod.item.CraftRarity.affixCount(sword) == 3, "La espada épica no tiene 3 atributos: " + com.mimod.item.CraftRarity.affixCount(sword));
        var mods = sword.get(net.minecraft.component.DataComponentTypes.ATTRIBUTE_MODIFIERS);
        ctx.assertTrue(mods.modifiers().stream().anyMatch(e -> e.attribute().equals(net.minecraft.entity.attribute.EntityAttributes.GENERIC_ATTACK_DAMAGE)
                && !com.mimod.item.CraftRarity.isAffix(e.modifier())), "La espada perdió su daño base");
        com.mimod.item.CraftRarity.upgrade(sword, random);
        ctx.assertTrue(com.mimod.item.CraftRarity.affixCount(sword) == 4, "La espada mítica no tiene 4 atributos");
        ctx.assertTrue(sword.getName().getStyle().getColor() != null
                && sword.getName().getStyle().getColor().equals(net.minecraft.text.TextColor.fromFormatting(net.minecraft.util.Formatting.GOLD)), "El nombre no es dorado");
        ItemStack helmet = new ItemStack(Items.DIAMOND_HELMET);
        com.mimod.item.CraftRarity.set(helmet, com.mimod.item.CraftRarity.RARE, random);
        ctx.assertTrue(helmet.get(net.minecraft.component.DataComponentTypes.ATTRIBUTE_MODIFIERS).modifiers().stream()
                .filter(e -> com.mimod.item.CraftRarity.isAffix(e.modifier())).allMatch(e -> e.slot() == net.minecraft.component.type.AttributeModifierSlot.HEAD),
                "Los atributos del casco no van en la cabeza");
        ItemStack loot = new ItemStack(Items.IRON_CHESTPLATE);
        com.mimod.item.CraftRarity.rollLoot(loot, random);
        ctx.assertTrue(loot.contains(com.mimod.item.CraftRarity.COMPONENT), "El botín no recibió rareza");
        ItemStack bread = new ItemStack(Items.BREAD);
        com.mimod.item.CraftRarity.rollLoot(bread, random);
        ctx.assertFalse(bread.contains(com.mimod.item.CraftRarity.COMPONENT), "La comida no debería tener rareza");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void netherFarmAnimalsAttack(TestContext ctx) {
        var world = ctx.getWorld();
        java.util.function.Supplier<net.minecraft.entity.passive.PigEntity> victim = () -> ctx.spawnEntity(EntityType.PIG, new BlockPos(2, 2, 3));
        var bull = ctx.spawnEntity(com.mimod.nether.NetherBeasts.MAGMA_BULL, new BlockPos(2, 2, 2));
        var pig = victim.get();
        ctx.assertTrue(bull.tryAttack(pig) && pig.isOnFire(), "El toro de magma no quema");
        var sheep = ctx.spawnEntity(com.mimod.nether.NetherBeasts.CRIMSON_SHEEP, new BlockPos(2, 2, 2));
        pig = victim.get();
        ctx.assertTrue(sheep.tryAttack(pig) && pig.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.WEAKNESS), "La oveja carmesí no debilita");
        var hare = ctx.spawnEntity(com.mimod.nether.NetherBeasts.ASH_HARE, new BlockPos(2, 2, 2));
        pig = victim.get();
        ctx.assertTrue(hare.tryAttack(pig) && pig.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.WITHER), "El conejo de ceniza no marchita");
        var goat = ctx.spawnEntity(com.mimod.nether.NetherBeasts.BASALT_GOAT, new BlockPos(2, 2, 2));
        pig = victim.get();
        ctx.assertTrue(goat.tryAttack(pig) && pig.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.SLOWNESS), "La cabra de basalto no ralentiza");
        var hen = ctx.spawnEntity(com.mimod.nether.NetherBeasts.EMBER_HEN, new BlockPos(2, 2, 2));
        pig = victim.get();
        ctx.assertTrue(hen.spit(pig).getOwner() == hen, "La gallina de brasa no escupe fuego");
        for (var type : com.mimod.nether.NetherBeasts.ALL)
            ctx.assertTrue(type.getSpawnGroup() == net.minecraft.entity.SpawnGroup.MONSTER && type.isFireImmune(), "No es un monstruo del Nether: " + type);
        world.getEntitiesByClass(net.minecraft.entity.Entity.class, new net.minecraft.util.math.Box(ctx.getAbsolutePos(BlockPos.ORIGIN)).expand(12),
                e -> !(e instanceof net.minecraft.entity.player.PlayerEntity)).forEach(net.minecraft.entity.Entity::discard);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 60)
    public void newWoodTreesGrowAndStrip(TestContext ctx) {
        ctx.runAtTick(10, () -> {
        int i = 0;
        List<String> failed = new java.util.ArrayList<>();
        for (var wood : com.mimod.world.Woods.Wood.values()) {
            BlockPos pos = new BlockPos(8, 2, 8);
            ctx.assertTrue(ctx.getWorld().getRegistryManager().get(net.minecraft.registry.RegistryKeys.CONFIGURED_FEATURE).containsId(Identifier.of("mimod", wood.id + "_tree")), "Falta el árbol " + wood.id);
            i++;
            for (BlockPos p : BlockPos.iterate(ctx.getAbsolutePos(pos).add(-6, 0, -6), ctx.getAbsolutePos(pos).add(6, 40, 6))) ctx.getWorld().setBlockState(p, Blocks.AIR.getDefaultState(), 2 | 16);
            for (BlockPos d : BlockPos.iterate(pos.add(-1, -1, -1), pos.add(2, -1, 2))) ctx.setBlockState(d, Blocks.DIRT);
            ctx.setBlockState(pos, wood.sapling);
            var sapling = (net.minecraft.block.SaplingBlock) wood.sapling;
            for (int t = 0; t < 6 && ctx.getBlockState(pos).isOf(wood.sapling); t++)
                sapling.generate(ctx.getWorld(), ctx.getAbsolutePos(pos), ctx.getBlockState(pos), ctx.getWorld().getRandom());
            if (!ctx.getBlockState(pos).isOf(wood.log)) failed.add(wood.id + "=" + ctx.getBlockState(pos));
            ctx.assertTrue(wood.log.getDefaultState().isIn(net.minecraft.registry.tag.BlockTags.LOGS) && wood.planks.getDefaultState().isIn(net.minecraft.registry.tag.BlockTags.PLANKS),
                    "La madera de " + wood.id + " no tiene sus etiquetas");
        }
        ctx.assertTrue(failed.isEmpty(), "No crecieron: " + failed);
        ctx.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void bigChestsHoldMoreAndSort(TestContext ctx) {
        int[] sizes = {36, 45, 54, 72, 90};
        var blocks = List.of(com.mimod.storage.BigChests.COPPER, com.mimod.storage.BigChests.IRON, com.mimod.storage.BigChests.GOLD,
                com.mimod.storage.BigChests.DIAMOND, com.mimod.storage.BigChests.NETHERITE);
        for (int i = 0; i < 5; i++) {
            BlockPos pos = new BlockPos(1 + 2 * i, 1, 1);
            ctx.setBlockState(pos, blocks.get(i));
            var chest = (com.mimod.storage.BigChests.BigChestEntity) ctx.getBlockEntity(pos);
            ctx.assertTrue(chest.size() == sizes[i], "Tamaño equivocado: " + chest.size());
            chest.setStack(chest.size() - 1, new ItemStack(Items.DIAMOND, 3));
            com.mimod.info.InventorySort.sort(chest, 0, chest.size());
            ctx.assertTrue(chest.getStack(0).isOf(Items.DIAMOND), "No se ordenó el cofre");
        }
        BlockPos kit = new BlockPos(2, 1, 4);
        ctx.setBlockState(kit, Blocks.CHEST);
        ((net.minecraft.block.entity.ChestBlockEntity) ctx.getBlockEntity(kit)).setStack(5, new ItemStack(Items.EMERALD, 7));
        ctx.assertTrue(com.mimod.storage.BigChests.COPPER_KIT.upgrade(ctx.getWorld(), ctx.getAbsolutePos(kit), null), "El kit de cobre no mejoró el cofre");
        ctx.assertTrue(ctx.getBlockState(kit).get(com.mimod.storage.BigChests.WOOD) == com.mimod.storage.BigChests.ChestWood.OAK, "El cofre no empezó de roble");
        ctx.assertTrue(com.mimod.storage.BigChests.repaint(ctx.getWorld(), ctx.getAbsolutePos(kit), new ItemStack(com.mimod.world.Woods.Wood.REDWOOD.planks))
                && ctx.getBlockState(kit).get(com.mimod.storage.BigChests.WOOD) == com.mimod.storage.BigChests.ChestWood.REDWOOD, "No se pintó de secuoya");
        for (var k : List.of( com.mimod.storage.BigChests.IRON_KIT, com.mimod.storage.BigChests.GOLD_KIT,
                com.mimod.storage.BigChests.DIAMOND_KIT, com.mimod.storage.BigChests.NETHERITE_KIT))
            ctx.assertTrue(k.upgrade(ctx.getWorld(), ctx.getAbsolutePos(kit), null), "El kit no mejoró el cofre");
        ctx.assertTrue(ctx.getBlockState(kit).get(com.mimod.storage.BigChests.WOOD) == com.mimod.storage.BigChests.ChestWood.REDWOOD, "La mejora perdió la madera");
        ctx.assertTrue(ctx.getBlockState(kit).isOf(com.mimod.storage.BigChests.NETHERITE)
                && ((com.mimod.storage.BigChests.BigChestEntity) ctx.getBlockEntity(kit)).getStack(5).getCount() == 7, "Se perdió el contenido al mejorar");
        ctx.assertTrue(ctx.getWorld().getEntitiesByClass(net.minecraft.entity.ItemEntity.class, new net.minecraft.util.math.Box(ctx.getAbsolutePos(kit)).expand(3), e -> true).isEmpty(),
                "La mejora soltó objetos");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void explorerCompassCyclesTargets(TestContext ctx) {
        var world = ctx.getWorld();
        ItemStack compass = new ItemStack(com.mimod.world.Dungeons.EXPLORER_COMPASS);
        var targets = com.mimod.world.Dungeons.ExplorerCompass.targets(world);
        ctx.assertTrue(!targets.isEmpty(), "No hay estructuras para esta dimensión");
        ctx.assertTrue(com.mimod.world.Dungeons.ExplorerCompass.cycle(world, compass).equals(targets.get(0)), "No pasó a la primera estructura");
        for (int i = 1; i < targets.size(); i++) com.mimod.world.Dungeons.ExplorerCompass.cycle(world, compass);
        ctx.assertTrue(com.mimod.world.Dungeons.ExplorerCompass.cycle(world, compass).isEmpty(), "No volvió a «cualquiera»");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 40)
    public void timberAndVeinMinerEnchantments(TestContext ctx) {
        var player = survivalPlayer(ctx, 1);
        var world = ctx.getWorld();
        var reg = world.getRegistryManager().get(net.minecraft.registry.RegistryKeys.ENCHANTMENT);
        ItemStack axe = new ItemStack(Items.IRON_AXE);
        axe.addEnchantment(reg.getEntry(com.mimod.world.Excavation.TIMBER).orElseThrow(), 1);
        player.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, axe);
        for (int y = 1; y <= 4; y++) ctx.setBlockState(new BlockPos(2, y, 2), Blocks.OAK_LOG);
        ctx.setBlockState(new BlockPos(2, 5, 2), Blocks.OAK_LEAVES);
        ctx.setBlockState(new BlockPos(2, 1, 2), Blocks.AIR);
        int logs = com.mimod.world.Excavation.onBreak(world, player, ctx.getAbsolutePos(new BlockPos(2, 1, 2)), Blocks.OAK_LOG.getDefaultState());
        ctx.assertTrue(logs == 3 && ctx.getBlockState(new BlockPos(2, 4, 2)).isAir(), "El Leñador no taló el árbol: " + logs);
        ItemStack pick = new ItemStack(Items.IRON_PICKAXE);
        pick.addEnchantment(reg.getEntry(com.mimod.world.Excavation.VEIN_MINER).orElseThrow(), 1);
        player.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, pick);
        for (int x = 5; x <= 7; x++) ctx.setBlockState(new BlockPos(x, 1, 5), Blocks.IRON_ORE);
        ctx.setBlockState(new BlockPos(5, 1, 5), Blocks.AIR);
        player.setSneaking(true);
        ctx.assertTrue(com.mimod.world.Excavation.onBreak(world, player, ctx.getAbsolutePos(new BlockPos(5, 1, 5)), Blocks.IRON_ORE.getDefaultState()) == 0,
                "Agachado no debería minar la veta");
        player.setSneaking(false);
        int ores = com.mimod.world.Excavation.onBreak(world, player, ctx.getAbsolutePos(new BlockPos(5, 1, 5)), Blocks.IRON_ORE.getDefaultState());
        ctx.assertTrue(ores == 2 && ctx.getBlockState(new BlockPos(7, 1, 5)).isAir(), "El Minero de vetas no sacó la veta: " + ores);
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void sleepingBagKeepsYourSpawnPoint(TestContext ctx) {
        var player = survivalPlayer(ctx, 1);
        BlockPos home = new BlockPos(100, 70, 100);
        player.setSpawnPoint(net.minecraft.world.World.OVERWORLD, home, 0, false, false);
        boolean changed = com.mimod.decor.SleepingBags.keepSpawn(player,
                () -> player.setSpawnPoint(net.minecraft.world.World.OVERWORLD, new BlockPos(5, 70, 5), 0, false, false));
        ctx.assertTrue(changed && home.equals(player.getSpawnPointPosition()), "El saco cambió el punto de reaparición");
        BlockPos bag = new BlockPos(2, 1, 2);
        ctx.setBlockState(bag.down(), Blocks.STONE);
        ctx.setBlockState(bag, com.mimod.decor.SleepingBags.SLEEPING_BAG.getDefaultState()
                .with(net.minecraft.block.BedBlock.PART, net.minecraft.block.enums.BedPart.HEAD));
        ctx.assertTrue(ctx.getBlockState(bag).getBlock() instanceof net.minecraft.block.BedBlock, "El saco no es una cama");
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void sortInventoryAndSitOnStairs(TestContext ctx) {
        var inv = new net.minecraft.inventory.SimpleInventory(6);
        inv.setStack(0, new ItemStack(Items.STONE, 40));
        inv.setStack(2, new ItemStack(Items.APPLE, 3));
        inv.setStack(4, new ItemStack(Items.STONE, 40));
        com.mimod.info.InventorySort.sort(inv, 0, 6);
        ctx.assertTrue(inv.getStack(0).isOf(Items.APPLE) && inv.getStack(1).isOf(Items.STONE) && inv.getStack(1).getCount() == 64
                && inv.getStack(2).getCount() == 16 && inv.getStack(3).isEmpty(), "No ordenó: " + inv.getHeldStacks());
        ctx.assertTrue(com.mimod.info.InventorySort.seat(Blocks.OAK_STAIRS.getDefaultState())
                && com.mimod.info.InventorySort.seat(Blocks.STONE_SLAB.getDefaultState())
                && !com.mimod.info.InventorySort.seat(Blocks.STONE_SLAB.getDefaultState().with(net.minecraft.state.property.Properties.SLAB_TYPE,
                net.minecraft.block.enums.SlabType.DOUBLE)) && !com.mimod.info.InventorySort.seat(Blocks.STONE.getDefaultState()), "Asientos mal");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void cuttingBoardAndCookingPotMakeStews(TestContext ctx) {
        var player = survivalPlayer(ctx, 1);
        player.getInventory().clear();
        ItemStack beef = new ItemStack(Items.BEEF, 2);
        ctx.assertTrue(com.mimod.farm.Cooking.cut(ctx.getWorld(), ctx.getAbsolutePos(new BlockPos(0, 1, 0)), player, beef)
                && beef.getCount() == 1 && player.getInventory().count(com.mimod.farm.Cooking.BEEF_PATTY) == 2, "La tabla no cortó");
        player.getInventory().clear();
        removePlayer(ctx, player);
        BlockPos fire = new BlockPos(2, 1, 2), potPos = new BlockPos(2, 2, 2);
        ctx.setBlockState(fire.down(), Blocks.STONE);
        ctx.setBlockState(potPos, com.mimod.farm.Cooking.COOKING_POT);
        var pot = (com.mimod.farm.Cooking.PotEntity) ctx.getBlockEntity(potPos);
        ctx.assertTrue(pot.add(com.mimod.farm.Cooking.BEEF_PATTY) && pot.add(Items.POTATO) && pot.add(Items.CARROT) && !pot.add(Items.DIAMOND),
                "La olla no acepta ingredientes");
        ctx.assertTrue(pot.serve().isEmpty(), "Cocinó sin fuego");
        ctx.setBlockState(fire, Blocks.MAGMA_BLOCK);
        ctx.assertTrue(pot.serve().isOf(com.mimod.farm.Cooking.BEEF_STEW) && pot.servings == 2 && pot.contents.isEmpty(), "No salió el estofado");
        pot.serve();
        pot.serve();
        ctx.assertTrue(pot.servings == 0 && pot.serve().isEmpty(), "Dio más de 3 raciones");
        ctx.assertTrue(com.mimod.farm.Cooking.match(List.of(Items.EGG, Items.BREAD, com.mimod.farm.Cooking.BACON)) == com.mimod.farm.Cooking.BACON_AND_EGGS
                && com.mimod.farm.Cooking.match(List.of(Items.EGG, Items.BREAD)) == null, "Las recetas no casan bien");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void bountyBoardAcceptsHuntsAndPaysDeliveries(TestContext ctx) {
        long day = com.mimod.quest.Quests.day(ctx.getWorld());
        var bounties = com.mimod.quest.Bounties.today(day);
        ctx.assertTrue(bounties.size() == 5 && bounties.equals(com.mimod.quest.Bounties.today(day))
                && !bounties.equals(com.mimod.quest.Bounties.today(day + 1)), "Las recompensas no cambian por día");
        var player = survivalPlayer(ctx, 1);
        var delivery = bounties.get(3);
        Item item = net.minecraft.registry.Registries.ITEM.get(delivery.target());
        player.getInventory().clear();
        player.getInventory().offerOrDrop(new ItemStack(item, delivery.count()));
        com.mimod.quest.Bounties.use(player);
        ctx.assertTrue(player.getInventory().count(item) == 0 && player.getInventory().count(delivery.rewardStack().getItem()) >= delivery.rewardCount(),
                "La entrega no se cobró");
        ctx.assertTrue(com.mimod.quest.Bounties.tracked(player).size() == com.mimod.quest.Bounties.HUNTS + 1, "No aceptó las cacerías");
        ctx.assertTrue(!com.mimod.quest.Bounties.deliver(player, delivery), "Se cobró dos veces");
        var contract = bounties.get(0);
        ctx.assertTrue(com.mimod.item.BossFragments.BOSSES.contains(contract.target().getPath()), "El primer encargo no es un jefe");
        player.getInventory().clear();
        com.mimod.quest.QuestManager.advance(player, contract, 1);
        var fragment = com.mimod.item.BossFragments.FRAGMENTS.get(contract.target().getPath());
        int slot = player.getInventory().getSlotWithStack(new ItemStack(fragment));
        ctx.assertTrue(player.getInventory().count(fragment) == 1 && player.getUuid().equals(com.mimod.item.BossFragments.owner(
                player.getInventory().main.stream().filter(st -> st.isOf(fragment)).findFirst().orElse(ItemStack.EMPTY))),
                "El contrato no da el fragmento ligado al jugador");
        player.getInventory().clear();
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void villageGuardsDefendAndHateOutcasts(TestContext ctx) {
        var guard = com.mimod.village.VillageGuards.GUARD.create(ctx.getWorld());
        ctx.assertTrue(guard.getMainHandStack().isOf(Items.IRON_SWORD) && guard.getMaxHealth() == 30, "El guardia no va armado");
        guard.post(ctx.getAbsolutePos(new BlockPos(1, 1, 1)));
        var nbt = new net.minecraft.nbt.NbtCompound();
        guard.writeCustomDataToNbt(nbt);
        ctx.assertTrue(nbt.contains("Post"), "El guardia no guarda su puesto");
        var player = survivalPlayer(ctx, 1);
        ctx.assertTrue(!com.mimod.village.VillageGuards.GuardEntity.hates(player), "Odia a un jugador normal");
        com.mimod.rpg.Reputation.add(player, -2000);
        ctx.assertTrue(com.mimod.village.VillageGuards.GuardEntity.hates(player), "No odia al jugador odiado");
        com.mimod.rpg.Reputation.add(player, 2000);
        removePlayer(ctx, player);
        guard.discard();
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void badReputationLetsYouDealWithBanditsWhoMayScamYou(TestContext ctx) {
        var player = survivalPlayer(ctx, 1);
        var bandit = com.mimod.entity.OverworldMonsters.BANDIT.create(ctx.getWorld());
        bandit.refreshPositionAndAngles(ctx.getAbsolutePos(new BlockPos(2, 1, 2)), 0, 0);
        ctx.assertTrue(!com.mimod.rpg.BanditDeals.canDeal(player) && bandit.canTarget(player), "Con buena fama no debería poder tratar");
        com.mimod.rpg.Reputation.add(player, -500);
        ctx.assertTrue(com.mimod.rpg.BanditDeals.canDeal(player) && !bandit.canTarget(player), "Con mala fama el bandido sigue atacando");
        // reparto de la tirada: 40 justo, 20 nada, 20 peor, 15 tirar, 5 robar
        int[] counts = new int[5];
        for (int roll = 0; roll < 100; roll++) counts[com.mimod.rpg.BanditDeals.outcome(roll).ordinal()]++;
        ctx.assertTrue(java.util.Arrays.equals(counts, new int[]{40, 20, 20, 15, 5}), "Probabilidades mal: " + java.util.Arrays.toString(counts));
        var deal = com.mimod.rpg.BanditDeals.dealOf(bandit);
        var inv = player.getInventory();
        inv.clear();
        inv.setStack(5, new ItemStack(Items.BREAD, 3));
        com.mimod.rpg.BanditDeals.resolve(bandit, player, deal, com.mimod.rpg.BanditDeals.Outcome.FAIR);
        ctx.assertTrue(inv.count(deal.item()) == deal.count(), "El trato justo no dio el objeto");
        com.mimod.rpg.BanditDeals.resolve(bandit, player, deal, com.mimod.rpg.BanditDeals.Outcome.NOTHING);
        ctx.assertTrue(inv.count(deal.item()) == deal.count(), "La estafa dio algo");
        inv.clear();
        inv.setStack(5, new ItemStack(Items.BREAD, 3));
        com.mimod.rpg.BanditDeals.resolve(bandit, player, deal, com.mimod.rpg.BanditDeals.Outcome.STEAL);
        ctx.assertTrue(inv.count(Items.BREAD) == 0 && bandit.getOffHandStack().isOf(Items.BREAD), "No robó el pan");
        inv.setStack(6, new ItemStack(Items.APPLE, 2));
        com.mimod.rpg.BanditDeals.resolve(bandit, player, deal, com.mimod.rpg.BanditDeals.Outcome.DROP);
        ctx.assertTrue(inv.count(Items.APPLE) == 0, "No tiró la manzana");
        com.mimod.rpg.BanditDeals.resolve(bandit, player, deal, com.mimod.rpg.BanditDeals.Outcome.WORSE);
        ctx.assertTrue(inv.count(deal.item()) == 0 && !inv.isEmpty(), "No dio la basura");
        // con las esmeraldas en la mano se cierra el trato y se cobran
        inv.clear();
        player.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, new ItemStack(Items.EMERALD, 64));
        ctx.assertTrue(com.mimod.rpg.BanditDeals.interact(bandit, player, player.getMainHandStack())
                && player.getMainHandStack().getCount() == 64 - deal.price(), "No cobró el trato");
        com.mimod.rpg.Reputation.add(player, 500);
        inv.clear();
        removePlayer(ctx, player);
        bandit.discard();
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void sdfShapesMakeBouldersAndStalactites(TestContext ctx) {
        var shape = com.mimod.world.Shapes.sphere(0, 0, 0, 2).union(com.mimod.world.Shapes.sphere(5, 0, 0, 1));
        ctx.assertTrue(shape.distance(0, 0, 0) < 0 && shape.distance(5, 0, 0) < 0 && shape.distance(3, 0, 0) > 0, "La unión de esferas está mal");
        var cone = com.mimod.world.Shapes.cone(0, 10, 0, 2, -5);
        ctx.assertTrue(cone.distance(0, 9, 0) < 0 && cone.distance(1.9, 9.9, 0) < 0 && cone.distance(1.5, 6, 0) > 0, "El cono está mal");
        var world = ctx.getWorld();
        for (int x = 0; x < 9; x++) for (int z = 0; z < 9; z++) {
            ctx.setBlockState(new BlockPos(x, 0, z), Blocks.STONE);
            ctx.setBlockState(new BlockPos(x, 9, z), Blocks.DEEPSLATE);
        }
        int rock = com.mimod.world.Shapes.boulder(world, ctx.getAbsolutePos(new BlockPos(4, 1, 4)), world.getRandom());
        ctx.assertTrue(rock > 8 && world.getBlockState(ctx.getAbsolutePos(new BlockPos(4, 1, 4))).isOf(Blocks.STONE), "No salió la roca: " + rock);
        for (int x = 0; x < 9; x++) for (int z = 0; z < 9; z++) for (int y = 1; y < 9; y++) ctx.setBlockState(new BlockPos(x, y, z), Blocks.AIR);
        int spike = com.mimod.world.Shapes.stalactite(world, ctx.getAbsolutePos(new BlockPos(4, 4, 4)), world.getRandom());
        ctx.assertTrue(spike > 2 && world.getBlockState(ctx.getAbsolutePos(new BlockPos(4, 8, 4))).isOf(Blocks.DEEPSLATE), "No salió la estalactita: " + spike);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void ecologyCoconutsSyrupThinIceAndCrabs(TestContext ctx) {
        BlockPos leaves = new BlockPos(1, 3, 1), ice = new BlockPos(3, 1, 3), log = new BlockPos(5, 1, 1);
        ctx.setBlockState(leaves, Blocks.JUNGLE_LEAVES.getDefaultState().with(net.minecraft.block.LeavesBlock.PERSISTENT, true));
        ctx.assertTrue(com.mimod.farm.Ecology.COCONUT.getDefaultState().canPlaceAt(ctx.getWorld(), ctx.getAbsolutePos(leaves.down())), "El coco no cuelga de las hojas");
        ctx.assertTrue(!com.mimod.farm.Ecology.COCONUT.getDefaultState().canPlaceAt(ctx.getWorld(), ctx.getAbsolutePos(new BlockPos(1, 1, 4))), "El coco flota");
        ctx.setBlockState(ice, com.mimod.farm.Ecology.THIN_ICE);
        com.mimod.farm.Ecology.ThinIceBlock.crack(ctx.getWorld(), ctx.getAbsolutePos(ice));
        ctx.expectBlock(Blocks.WATER, ice);
        ctx.setBlockState(log, com.mimod.farm.Farming.MAPLE_LOG);
        var player = survivalPlayer(ctx, 2);
        boolean filled = false;
        for (int i = 0; i < 60 && !filled; i++) {
            ItemStack bottle = new ItemStack(Items.GLASS_BOTTLE);
            filled = com.mimod.farm.Ecology.tap(ctx.getWorld(), ctx.getAbsolutePos(log), player, bottle);
        }
        ctx.assertTrue(filled && player.getInventory().count(com.mimod.farm.Ecology.MAPLE_SYRUP) == 1, "El arce no dio jarabe");
        removePlayer(ctx, player);
        var registry = ctx.getWorld().getRegistryManager().get(net.minecraft.registry.RegistryKeys.PLACED_FEATURE);
        for (String f : List.of("palm_tree", "seashells", "thin_ice"))
            ctx.assertTrue(registry.containsId(Identifier.of("mimod", f)), "Falta la generación " + f);
        ctx.assertTrue(com.mimod.farm.Ecology.COCONUT_CRAB.create(ctx.getWorld()) != null, "Falta el cangrejo");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void netherFormationsAndBiomePalette(TestContext ctx) {
        var manager = ctx.getWorld().getStructureTemplateManager();
        for (String name : List.of("basalt_hut", "blackstone_ruin", "nether_camp", "wart_farm", "giant_ribcage", "quartz_spires", "anchor_altar", "lava_shrine"))
            ctx.assertTrue(manager.getTemplate(Identifier.of("mimod", name)).isPresent(), "Falta la plantilla " + name);
        var stairs = Blocks.OAK_STAIRS.getDefaultState().with(net.minecraft.state.property.Properties.HORIZONTAL_FACING, Direction.EAST);
        var swapped = com.mimod.world.BiomePalette.swapWood(stairs, "spruce");
        ctx.assertTrue(swapped.isOf(Blocks.SPRUCE_STAIRS) && swapped.get(net.minecraft.state.property.Properties.HORIZONTAL_FACING) == Direction.EAST,
                "No cambió la madera conservando la forma");
        ctx.assertTrue(com.mimod.world.BiomePalette.swapWood(Blocks.STRIPPED_OAK_LOG.getDefaultState(), "dark_oak").isOf(Blocks.STRIPPED_DARK_OAK_LOG)
                && com.mimod.world.BiomePalette.swapWood(Blocks.STONE.getDefaultState(), "jungle").isOf(Blocks.STONE), "Madera mal");
        ctx.assertTrue(com.mimod.world.BiomePalette.biomeAt(ctx.getWorld(), ctx.getAbsolutePos(BlockPos.ORIGIN)) != null, "Sin bioma");
        BlockPos head = new BlockPos(10, 64, 10);
        var headState = Blocks.RED_BED.getDefaultState().with(net.minecraft.state.property.Properties.HORIZONTAL_FACING, Direction.NORTH)
                .with(net.minecraft.state.property.Properties.BED_PART, net.minecraft.block.enums.BedPart.HEAD);
        var footState = headState.with(net.minecraft.state.property.Properties.BED_PART, net.minecraft.block.enums.BedPart.FOOT);
        ctx.assertTrue(com.mimod.world.BiomePalette.recolorBed(headState, head).getBlock()
                == com.mimod.world.BiomePalette.recolorBed(footState, head.offset(Direction.SOUTH)).getBlock(), "Las dos mitades de la cama no coinciden");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void trinketsGrantPowersAndMimicDropsThem(TestContext ctx) {
        var player = survivalPlayer(ctx, 1);
        var inv = com.mimod.artifact.Artifacts.inventory(player);
        ctx.assertTrue(com.mimod.artifact.Trinkets.ITEMS.size() == 27, "Faltan baratijas");
        Item gauntlet = net.minecraft.registry.Registries.ITEM.get(Identifier.of("mimod", "power_gauntlet"));
        Item monocle = net.minecraft.registry.Registries.ITEM.get(Identifier.of("mimod", "owl_monocle"));
        Item leech = net.minecraft.registry.Registries.ITEM.get(Identifier.of("mimod", "leech_ring"));
        double base = player.getAttributeValue(net.minecraft.entity.attribute.EntityAttributes.GENERIC_ATTACK_DAMAGE);
        inv.setStack(0, new ItemStack(gauntlet));
        inv.setStack(1, new ItemStack(leech));
        inv.setStack(4, new ItemStack(monocle));
        com.mimod.artifact.Trinkets.apply(player);
        ctx.assertTrue(player.getAttributeValue(net.minecraft.entity.attribute.EntityAttributes.GENERIC_ATTACK_DAMAGE) == base + 3, "El guantelete no da fuerza");
        ctx.assertTrue(player.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.NIGHT_VISION), "El monóculo no da visión nocturna");
        player.setHealth(10);
        var zombie = ctx.spawnEntity(EntityType.ZOMBIE, 2, 1, 2);
        com.mimod.artifact.Trinkets.onHit(player, zombie, 10);
        ctx.assertTrue(player.getHealth() == 12, "La sanguijuela no cura: " + player.getHealth());
        inv.setStack(0, ItemStack.EMPTY);
        com.mimod.artifact.Trinkets.apply(player);
        ctx.assertTrue(player.getAttributeValue(net.minecraft.entity.attribute.EntityAttributes.GENERIC_ATTACK_DAMAGE) == base, "No se quitó la fuerza");
        inv.clear();
        removePlayer(ctx, player);
        var table = ctx.getWorld().getServer().getReloadableRegistries().getLootTable(net.minecraft.registry.RegistryKey.of(
                net.minecraft.registry.RegistryKeys.LOOT_TABLE, Identifier.of("mimod", "entities/mimic")));
        ctx.assertTrue(table != net.minecraft.loot.LootTable.EMPTY, "El mímico no tiene botín");
        var mimic = com.mimod.artifact.Mimic.MIMIC.create(ctx.getWorld());
        ctx.assertTrue(mimic != null && mimic.disguised(), "El mímico no está disfrazado");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void serverOptionsAreClampedAndChangeTheGame(TestContext ctx) {
        var stacks = com.mimod.config.ServerConfig.Option.DRAWER_STACKS;
        BlockPos pos = new BlockPos(1, 1, 1);
        ctx.setBlockState(pos, com.mimod.storage.Drawers.DRAWER);
        var drawer = (com.mimod.storage.Drawers.DrawerEntity) ctx.getBlockEntity(pos);
        int before = drawer.capacity();
        com.mimod.config.ServerConfig.set(ctx.getWorld().getServer(), stacks, 64);
        int doubled = drawer.capacity();
        com.mimod.config.ServerConfig.set(ctx.getWorld().getServer(), stacks, 100000);
        int clamped = com.mimod.config.ServerConfig.get(stacks);
        com.mimod.config.ServerConfig.set(ctx.getWorld().getServer(), stacks, stacks.def);
        ctx.assertTrue(doubled == before * 2 && clamped == stacks.max, "La opción de cajones no cambia la capacidad o no se acota");
        ctx.assertTrue(com.mimod.config.ServerConfig.Option.GOBLINS.toggle() && com.mimod.config.ServerConfig.Option.GOBLINS.next(1) == 0
                && stacks.next(stacks.max) == stacks.min, "Los botones no dan la vuelta");
        var copy = com.mimod.config.ServerConfig.values();
        com.mimod.config.ServerConfig.apply(copy);
        ctx.assertTrue(com.mimod.config.ServerConfig.values().equals(copy) && copy.size() == com.mimod.config.ServerConfig.Option.values().length,
                "La sincronización pierde valores");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void explorifyStyleStructuresAndGuidepost(TestContext ctx) {
        var manager = ctx.getWorld().getStructureTemplateManager();
        for (String name : List.of("inn", "campsite", "farmstead", "watchtower", "mausoleum", "supply_cache", "guidepost", "badlands_pyramid", "end_shipwreck")) {
            ctx.assertTrue(manager.getTemplate(Identifier.of("mimod", name)).isPresent(), "Falta la plantilla " + name);
            ctx.assertTrue(ctx.getWorld().getRegistryManager().get(net.minecraft.registry.RegistryKeys.STRUCTURE).containsId(Identifier.of("mimod", name)),
                    "Falta la estructura " + name);
        }
        BlockPos o = BlockPos.ORIGIN;
        ctx.assertTrue(com.mimod.world.Guideposts.direction(o, new BlockPos(0, 0, -50)).equals("north")
                && com.mimod.world.Guideposts.direction(o, new BlockPos(50, 0, 0)).equals("east")
                && com.mimod.world.Guideposts.direction(o, new BlockPos(-40, 0, 40)).equals("southwest"), "El poste señala mal");
        BlockPos post = new BlockPos(1, 1, 1);
        ctx.setBlockState(post, com.mimod.world.Guideposts.GUIDEPOST);
        ctx.assertTrue(com.mimod.world.Guideposts.describe(ctx.getWorld(), ctx.getAbsolutePos(post)) != null, "El poste no dice nada");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void goblinTradersSellRareGoodsAndLeave(TestContext ctx) {
        var world = ctx.getWorld();
        for (int x = 0; x < 17; x++) for (int z = 0; z < 17; z++) ctx.setBlockState(new BlockPos(x, 0, z), Blocks.STONE);
        var goblin = com.mimod.entity.Goblins.GOBLIN_TRADER.create(world);
        var nether = com.mimod.entity.Goblins.NETHER_GOBLIN_TRADER.create(world);
        ctx.assertTrue(goblin.getOffers().size() >= 5 && goblin.getDespawnDelay() == com.mimod.entity.Goblins.STAY, "El goblin no tiene ofertas o no se va");
        ctx.assertTrue(goblin.getOffers().stream().anyMatch(o -> o.getOriginalFirstBuyItem().isOf(net.minecraft.item.Items.EMERALD)), "El goblin no cobra en esmeraldas");
        ctx.assertTrue(nether.getOffers().stream().anyMatch(o -> o.getOriginalFirstBuyItem().isOf(net.minecraft.item.Items.GOLD_INGOT))
                && nether.isFireImmune(), "El goblin del Nether no cobra en oro");
        BlockPos spot = com.mimod.entity.Goblins.spot(world, ctx.getAbsolutePos(new BlockPos(8, 1, 8)), world.getRandom());
        ctx.assertTrue(spot != null && world.getBlockState(spot.down()).isOf(Blocks.STONE), "No encontró sitio para el goblin");
        ctx.assertTrue(com.mimod.entity.Goblins.kindFor(world, ctx.getAbsolutePos(new BlockPos(2, 1, 2))) != com.mimod.entity.Goblins.NETHER_GOBLIN_TRADER,
                "En el mundo normal salió el del Nether");
        goblin.discard();
        nether.discard();
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void drawersCompactUpgradeAndWorkWithTheNetwork(TestContext ctx) {
        BlockPos terminal = new BlockPos(0, 1, 0), drawerPos = new BlockPos(1, 1, 0), chestPos = new BlockPos(2, 1, 0), ctrlPos = new BlockPos(1, 1, 1);
        ctx.setBlockState(terminal, com.mimod.storage.Storage.TERMINAL);
        ctx.setBlockState(drawerPos, com.mimod.storage.Drawers.DRAWER);
        ctx.setBlockState(chestPos, Blocks.CHEST);
        ctx.setBlockState(ctrlPos, com.mimod.storage.Drawers.CONTROLLER);
        var drawer = (com.mimod.storage.Drawers.DrawerEntity) ctx.getBlockEntity(drawerPos);
        var cobble = net.minecraft.item.Items.COBBLESTONE;
        ctx.assertTrue(drawer.insert(new ItemStack(cobble, 100)).isEmpty() && drawer.count == 100, "El cajón no guardó 100");
        ctx.assertTrue(drawer.insert(new ItemStack(net.minecraft.item.Items.DIRT, 5)).getCount() == 5, "Aceptó otro tipo");
        var world = ctx.getWorld();
        var network = com.mimod.storage.StorageNetwork.scan(world, ctx.getAbsolutePos(terminal));
        ctx.assertTrue(network.containers() == 2 && network.contents().getFirst().count() == 100, "La red no ve el cajón");
        ctx.assertTrue(network.insert(new ItemStack(cobble, 10)).isEmpty() && drawer.count == 110
                && ((net.minecraft.inventory.Inventory) ctx.getBlockEntity(chestPos)).isEmpty(), "La red no llenó primero el cajón");
        ctx.assertTrue(network.extract(new ItemStack(cobble), 64).getCount() == 64 && drawer.count == 46, "La red no sacó del cajón");
        // controlador: una tolva (o la mano) mete en los cajones de la red
        var ctrl = (com.mimod.storage.Drawers.ControllerEntity) ctx.getBlockEntity(ctrlPos);
        ctx.assertTrue(ctrl.canInsert(0, new ItemStack(cobble), Direction.UP), "El controlador no acepta");
        ctrl.setStack(0, new ItemStack(cobble, 4));
        ctx.assertTrue(drawer.count == 50, "El controlador no metió en el cajón: " + drawer.count);
        // ranuras para tolvas: la última mete, las de nivel sacan
        ctx.assertTrue(drawer.canInsert(3, new ItemStack(cobble), Direction.UP) && !drawer.canInsert(0, new ItemStack(cobble), Direction.UP)
                && drawer.removeStack(0, 1).getCount() == 1 && drawer.count == 49, "Ranuras de tolva mal");
        // mejoras: capacidad y vacío
        int cap = drawer.capacity();
        ctx.assertTrue(drawer.addUpgrade(com.mimod.storage.Drawers.Upgrade.CAPACITY_1) && drawer.capacity() == cap * 2, "La mejora de capacidad no duplica");
        drawer.addUpgrade(com.mimod.storage.Drawers.Upgrade.VOID);
        ctx.assertTrue(drawer.insert(new ItemStack(cobble, 64)).isEmpty(), "El vacío no se tragó lo que sobra");
        // llaves: bloquear conserva el tipo vacío; personal
        var player = survivalPlayer(ctx, 3);
        drawer.toggle(com.mimod.storage.Drawers.Key.LOCK, player);
        drawer.take(0, 100000);
        while (drawer.count > 0) drawer.take(0, 64);
        ctx.assertTrue(!drawer.empty() && drawer.locked, "La llave no conservó el tipo");
        drawer.toggle(com.mimod.storage.Drawers.Key.PERSONAL, player);
        ctx.assertTrue(drawer.owner != null && drawer.mayUse(player), "La llave personal no es del jugador");
        removePlayer(ctx, player);
        // compactador de 3 niveles: bloque ↔ lingote ↔ pepita
        BlockPos compPos = new BlockPos(4, 1, 4);
        ctx.setBlockState(compPos, com.mimod.storage.Drawers.COMPACTING_3);
        var comp = (com.mimod.storage.Drawers.DrawerEntity) ctx.getBlockEntity(compPos);
        comp.insert(new ItemStack(net.minecraft.item.Items.IRON_INGOT, 2));
        ctx.assertTrue(comp.tiers.size() == 3 && comp.tiers.get(0).item().isOf(net.minecraft.item.Items.IRON_BLOCK)
                && comp.tiers.get(2).item().isOf(net.minecraft.item.Items.IRON_NUGGET) && comp.count == 18, "Cadena mal: " + comp.tiers + " " + comp.count);
        ctx.assertTrue(comp.take(2, 5).getCount() == 5 && comp.available(1) == 1 && comp.count == 13, "No partió el lingote en pepitas");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void storageTerminalSeesAndMovesItemsInConnectedContainers(TestContext ctx) {
        BlockPos terminal = new BlockPos(0, 1, 0), chest = new BlockPos(1, 1, 0), barrel = new BlockPos(2, 1, 0);
        ctx.setBlockState(terminal, com.mimod.storage.Storage.TERMINAL);
        ctx.setBlockState(chest, Blocks.CHEST);
        ctx.setBlockState(barrel, Blocks.BARREL);
        ctx.setBlockState(new BlockPos(0, 1, 2), Blocks.CHEST); // no toca a nadie: no cuenta
        ((net.minecraft.inventory.Inventory) ctx.getBlockEntity(chest)).setStack(0, new ItemStack(net.minecraft.item.Items.COBBLESTONE, 40));
        ((net.minecraft.inventory.Inventory) ctx.getBlockEntity(barrel)).setStack(3, new ItemStack(net.minecraft.item.Items.COBBLESTONE, 30));
        ((net.minecraft.inventory.Inventory) ctx.getBlockEntity(new BlockPos(0, 1, 2))).setStack(0, new ItemStack(net.minecraft.item.Items.DIAMOND, 9));
        var network = com.mimod.storage.StorageNetwork.scan(ctx.getWorld(), ctx.getAbsolutePos(terminal));
        ctx.assertTrue(network.containers() == 2, "La red tiene " + network.containers() + " contenedores");
        var contents = network.contents();
        ctx.assertTrue(contents.size() == 1 && contents.getFirst().count() == 70, "Debía ver 70 de roca");
        ItemStack taken = network.extract(new ItemStack(net.minecraft.item.Items.COBBLESTONE), 64);
        ctx.assertTrue(taken.getCount() == 64 && network.contents().getFirst().count() == 6, "No sacó un stack");
        ctx.assertTrue(network.insert(new ItemStack(net.minecraft.item.Items.TORCH, 10)).isEmpty(), "No guardó las antorchas");

        // Mando inalámbrico: enlazar y abrir desde lejos.
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        ItemStack remote = new ItemStack(com.mimod.storage.Storage.WIRELESS_TERMINAL);
        remote.set(com.mimod.storage.Storage.LINKED_TERMINAL, net.minecraft.util.math.GlobalPos.create(ctx.getWorld().getRegistryKey(), ctx.getAbsolutePos(terminal)));
        player.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, remote);
        player.teleport(ctx.getWorld(), player.getX() + 200, player.getY(), player.getZ(), 0, 0);
        remote.use(ctx.getWorld(), player, net.minecraft.util.Hand.MAIN_HAND);
        ctx.assertTrue(player.currentScreenHandler instanceof com.mimod.storage.StorageScreenHandler handler && handler.canUse(player),
                "El mando no abrió el terminal a 200 bloques");
        var handler = (com.mimod.storage.StorageScreenHandler) player.currentScreenHandler;
        handler.clickGrid(player, new ItemStack(net.minecraft.item.Items.TORCH), 0, true);
        ctx.assertTrue(player.getInventory().count(net.minecraft.item.Items.TORCH) == 10, "Mayúsculas+clic debía dar las antorchas");
        player.closeHandledScreen();
        removePlayer(ctx, player);
        ctx.complete();
    }

    // ------------------------------------------------------------------ mochilas

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void backpacksHoldItemsAndExcellentOnePicksUp(TestContext ctx) {
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        var inv = player.getInventory();
        ItemStack basic = new ItemStack(com.mimod.backpack.Backpacks.BACKPACK);
        inv.setStack(0, basic);
        var handler = new com.mimod.backpack.BackpackScreenHandler(1, inv, 3, 0, basic);
        ctx.assertTrue(!handler.slots.get(0).canInsert(new ItemStack(com.mimod.backpack.Backpacks.BACKPACK)), "Mochila dentro de mochila");
        handler.slots.get(5).setStack(new ItemStack(net.minecraft.item.Items.APPLE, 12));
        ctx.assertTrue(basic.get(net.minecraft.component.DataComponentTypes.CONTAINER).iterateNonEmpty().iterator().next().getCount() == 12, "La mochila no guardó las manzanas");
        int lockedSlot = 27 + 27; // hotbar 0 dentro del menú: 27 ranuras de mochila + 27 del inventario
        handler.onSlotClick(lockedSlot, 0, net.minecraft.screen.slot.SlotActionType.PICKUP, player);
        ctx.assertTrue(handler.getCursorStack().isEmpty() && inv.getStack(0) == basic, "Se pudo coger la mochila abierta");

        ItemStack excellent = new ItemStack(com.mimod.backpack.Backpacks.EXCELLENT_BACKPACK);
        inv.setStack(1, excellent);
        for (int i = 2; i < 36; i++) inv.setStack(i, new ItemStack(net.minecraft.item.Items.STONE, 64));
        ItemStack diamonds = new ItemStack(net.minecraft.item.Items.DIAMOND, 5);
        ctx.assertTrue(inv.insertStack(diamonds) && diamonds.isEmpty(), "Con el inventario lleno los diamantes debían ir a la mochila excelente");
        ctx.assertTrue(excellent.get(net.minecraft.component.DataComponentTypes.CONTAINER).iterateNonEmpty().iterator().next().isOf(net.minecraft.item.Items.DIAMOND),
                "La mochila excelente no tiene los diamantes");
        ctx.assertTrue(ctx.getWorld().getRecipeManager().get(Identifier.of(DragonRealmMod.MOD_ID, "excellent_backpack")).isPresent(), "Falta la mejora");
        removePlayer(ctx, player);
        ctx.complete();
    }

    // ------------------------------------------------------------------ illagers y monstruos que se hacen fuertes

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void illagersDropNoLoot(TestContext ctx) {
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        for (EntityType<? extends net.minecraft.entity.mob.MobEntity> type : List.<EntityType<? extends net.minecraft.entity.mob.MobEntity>>of(EntityType.EVOKER, EntityType.VINDICATOR, EntityType.PILLAGER, EntityType.WITCH)) {
            var mob = ctx.spawnMob(type, new BlockPos(1, 2, 1));
            mob.equipStack(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            mob.damage(ctx.getWorld().getDamageSources().playerAttack(player), 1000);
        }
        removePlayer(ctx, player);
        ctx.runAtTick(3, () -> {
            ctx.assertTrue(ctx.getWorld().getEntitiesByClass(net.minecraft.entity.ItemEntity.class, new net.minecraft.util.math.Box(ctx.getAbsolutePos(BlockPos.ORIGIN)).expand(8),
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
            strongArmor |= chest.isOf(net.minecraft.item.Items.DIAMOND_CHESTPLATE) || chest.isOf(net.minecraft.item.Items.NETHERITE_CHESTPLATE);
        }
        ctx.assertTrue(strongArmor, "En el nivel 5 algún zombi debía llevar pechera de diamante o netherita");
        CreeperEntity creeper = EntityType.CREEPER.create(ctx.getWorld());
        MobProgression.apply(creeper, 0, ctx.getWorld());
        int lv = MobProgression.level(creeper);
        ctx.assertTrue(lv >= 1 && lv <= 4 && creeper.getEquippedStack(EquipmentSlot.HEAD).isEmpty(), "Al principio nivel 1..4 y sin armadura: " + lv);
        ctx.assertTrue(MobProgression.minLevel(1) == 3 && MobProgression.maxLevel(1) == 7 && MobProgression.maxLevel(0) == 4, "Rangos 1..4 y 3..7");
        var rnd = net.minecraft.util.math.random.Random.create(3);
        for (int i = 0; i < 50; i++) {
            int r = MobProgression.rollLevel(1, rnd);
            ctx.assertTrue(r >= 3 && r <= 7, "Etapa 1 fuera de rango: " + r);
        }
        MobProgression.setLevel(creeper, 1);
        ctx.assertTrue(MobProgression.level(creeper) == 1 && creeper.getMaxHealth() == 20.0F, "Nivel 1 = vida normal");
        ctx.assertTrue(com.mimod.rpg.HealthBars.level(creeper, 0) == 1, "La barra muestra el nivel");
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
            ctx.assertTrue(ctx.getWorld().getServer().getReloadableRegistries().getLootTable(type.getLootTableId()) != net.minecraft.loot.LootTable.EMPTY,
                    "Falta el botín de " + Registries.ENTITY_TYPE.getId(type));
            mini.discard();
        }
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void cyclopsStompsAndLooksLikeItsDimension(TestContext ctx) {
        var cyclops = ModEntities.CYCLOPS.spawn(ctx.getWorld(), ctx.getAbsolutePos(new BlockPos(1, 2, 1)), net.minecraft.entity.SpawnReason.NATURAL);
        ctx.assertTrue(cyclops != null && cyclops.getVariant() == com.mimod.entity.DimensionVariant.OVERWORLD, "Variante del cíclope");
        ctx.assertTrue(cyclops.texture().getPath().equals("textures/entity/cyclops_overworld.png"), "Textura " + cyclops.texture());
        cyclops.setAiDisabled(true);
        PigEntity pig = ctx.spawnMob(EntityType.PIG, new BlockPos(3, 2, 1));
        cyclops.stomp();
        ctx.assertTrue(pig.getHealth() < pig.getMaxHealth() && pig.getVelocity().y > 0.3, "El pisotón no dañó ni lanzó al cerdo");
        ctx.assertTrue(ctx.getWorld().getServer().getReloadableRegistries().getLootTable(ModEntities.CYCLOPS.getLootTableId()) != net.minecraft.loot.LootTable.EMPTY,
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
            player.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, new ItemStack(Totems.FLAME));
            player.damage(ctx.getWorld().getDamageSources().generic(), 1000); // en pacífico el daño de criaturas es 0
            ctx.assertTrue(player.isAlive() && player.getMainHandStack().isEmpty(), "El tótem de llamas debía salvarte y gastarse");
            ctx.assertTrue(player.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.FIRE_RESISTANCE) && zombie.isOnFire(), "Efecto de llamas");

            player.setHealth(player.getMaxHealth());
            player.timeUntilRegen = 0; // sin la inmunidad de medio segundo tras el golpe anterior
            player.setStackInHand(net.minecraft.util.Hand.OFF_HAND, new ItemStack(Totems.VOID));
            player.damage(ctx.getWorld().getDamageSources().outOfWorld(), 1000);
            ctx.assertTrue(player.isAlive() && player.getOffHandStack().isEmpty(), "El tótem del vacío debía salvar del vacío");

            player.getInventory().setStack(20, new ItemStack(Totems.NIGHT));
            Totems.applyPassive(player);
            ctx.assertTrue(player.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.NIGHT_VISION), "El tótem nocturno no da visión nocturna");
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
        var global = net.minecraft.util.math.GlobalPos.create(ctx.getWorld().getRegistryKey(), abs);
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
        ctx.assertTrue(ctx.getWorld().getServer().getWorld(com.mimod.DragonRealmMod.SKY_REALM) != null, "No existe la dimensión del cielo");
        ctx.assertTrue(com.mimod.adventure.Adventures.CLOUD.getDefaultState().isSolidBlock(ctx.getWorld(), BlockPos.ORIGIN), "La nube no es sólida");
        ctx.assertTrue(com.mimod.adventure.Adventures.GLOW_CRYSTAL.getDefaultState().getLuminance() >= 10, "El cristal no da luz");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void skyRealmHasThreeBiomes(TestContext ctx) {
        var sky = ctx.getWorld().getServer().getWorld(com.mimod.DragonRealmMod.SKY_REALM);
        var biomes = sky.getChunkManager().getChunkGenerator().getBiomeSource().getBiomes();
        for (String id : List.of("sky_islands", "sky_gardens", "frost_spires")) {
            ctx.assertTrue(biomes.stream().anyMatch(b -> b.matchesId(Identifier.of("mimod", id))), "Falta el bioma del cielo " + id);
        }
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void netherMobsApplyTheirEffects(TestContext ctx) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) ctx.setBlockState(new BlockPos(x, 1, z), Blocks.STONE);
        for (var type : List.of(com.mimod.nether.NetherMobs.MAGMA_HOUND, com.mimod.nether.NetherMobs.SOUL_WISP, com.mimod.nether.NetherMobs.CRIMSON_SPIDER)) {
            var mob = ctx.spawnMob(type, new BlockPos(1, 2, 1));
            mob.setAiDisabled(true);
            PigEntity pig = ctx.spawnMob(EntityType.PIG, new BlockPos(2, 2, 1));
            mob.tryAttack(pig);
            boolean ok = type == com.mimod.nether.NetherMobs.MAGMA_HOUND ? pig.isOnFire()
                    : type == com.mimod.nether.NetherMobs.SOUL_WISP ? pig.hasStatusEffect(StatusEffects.WITHER) : pig.hasStatusEffect(StatusEffects.POISON);
            ctx.assertTrue(ok, "El golpe de " + type.getUntranslatedName() + " no aplicó su efecto");
            mob.discard();
            pig.discard();
        }
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 100)
    public void piglinKingCallsBrutesAndThrowsFireballs(TestContext ctx) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) ctx.setBlockState(new BlockPos(x, 1, z), Blocks.STONE);
        var king = ctx.spawnMob(com.mimod.nether.NetherMobs.PIGLIN_KING, new BlockPos(2, 2, 2));
        PigEntity pig = ctx.spawnMob(EntityType.PIG, new BlockPos(2, 2, 4));
        pig.setAiDisabled(true);
        ctx.assertTrue(king.fireballs(ctx.getWorld(), pig) == 3, "No lanzó 3 bolas de fuego");
        ctx.assertTrue(ctx.getWorld().getEntitiesByType(EntityType.SMALL_FIREBALL, king.getBoundingBox().expand(4), e -> true).size() == 3,
                "No aparecieron las bolas de fuego");
        king.setHealth(king.getMaxHealth() / 3);
        ctx.runAtEveryTick(() -> {
            var brutes = ctx.getWorld().getEntitiesByType(EntityType.PIGLIN_BRUTE, king.getBoundingBox().expand(8), e -> true);
            if (brutes.size() >= 2 && king.hasStatusEffect(StatusEffects.STRENGTH)) {
                brutes.forEach(net.minecraft.entity.Entity::discard);
                ctx.getWorld().getEntitiesByType(EntityType.SMALL_FIREBALL, king.getBoundingBox().expand(16), e -> true).forEach(net.minecraft.entity.Entity::discard);
                ctx.complete();
            }
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void crystalGolemShatterHurtsNearby(TestContext ctx) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) ctx.setBlockState(new BlockPos(x, 1, z), Blocks.STONE);
        var golem = ctx.spawnMob(com.mimod.adventure.AdventureMobs.CRYSTAL_GOLEM, new BlockPos(1, 2, 1));
        golem.setAiDisabled(true);
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        player.setPosition(ctx.getAbsolute(new net.minecraft.util.math.Vec3d(4, 2, 4)));
        ctx.assertTrue(golem.shatter(ctx.getWorld()) == 1, "El estallido no alcanzó al jugador");
        // (el servidor de pruebas está en pacífico: el daño de monstruos a jugadores es 0, así que se mira la Lentitud)
        ctx.assertTrue(player.hasStatusEffect(StatusEffects.SLOWNESS), "El estallido de cristal no ralentizó al jugador");
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void dwarfSmithUpgradesWithOres(TestContext ctx) {
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        var dwarf = ctx.spawnMob(com.mimod.adventure.AdventureMobs.DWARF_SMITH, new BlockPos(1, 2, 1));
        dwarf.setAiDisabled(true);
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        player.getInventory().insertStack(new ItemStack(Items.IRON_INGOT, 8));
        ctx.assertTrue(dwarf.smith(player, sword, 0F) == com.mimod.rpg.WeaponUpgrade.Result.SUCCESS && com.mimod.rpg.WeaponUpgrade.level(sword) == 1,
                "El enano no mejoró la espada");
        ctx.assertTrue(player.getInventory().count(Items.IRON_INGOT) == 0, "No cobró los 8 lingotes de hierro");
        ctx.assertTrue(dwarf.smith(player, sword, 0F) == com.mimod.rpg.WeaponUpgrade.Result.NO_CRYSTALS, "Mejoró sin pagar");
        com.mimod.rpg.WeaponUpgrade.setLevel(sword, 5);
        player.getInventory().insertStack(new ItemStack(Items.GOLD_INGOT, 6));
        ctx.assertTrue(dwarf.smith(player, sword, 0.999F) == com.mimod.rpg.WeaponUpgrade.Result.FAIL && com.mimod.rpg.WeaponUpgrade.level(sword) == 5
                && player.getInventory().count(Items.GOLD_INGOT) == 0, "Con el enano el arma no debe bajar de nivel (y cobra oro)");
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void wishingWellGrantsEveryKindOfWish(TestContext ctx) {
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        var seen = java.util.EnumSet.noneOf(com.mimod.adventure.Adventures.Wish.class);
        var random = net.minecraft.util.math.random.Random.create(42);
        for (int i = 0; i < 200; i++) seen.add(com.mimod.adventure.Adventures.wish(player, random));
        ctx.assertTrue(seen.size() == 4, "Faltan resultados del pozo: " + seen);
        ctx.assertTrue(!player.getStatusEffects().isEmpty(), "El pozo no dio ningún efecto");
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 200)
    public void treasureMapBuriesAChestWithLootOfItsDimension(TestContext ctx) {
        // el mundo de pruebas es plano y vacío: se prueba en el Nether (cuevas con techo)
        ServerWorld nether = ctx.getWorld().getServer().getWorld(net.minecraft.world.World.NETHER);
        BlockPos origin = new BlockPos(2000, 64, 2000);
        var pos = com.mimod.adventure.Adventures.bury(nether, origin, net.minecraft.util.math.random.Random.create(7));
        ctx.assertTrue(pos.isPresent(), "No se enterró el cofre");
        BlockPos chest = pos.get();
        ctx.assertTrue(nether.getBlockEntity(chest) instanceof net.minecraft.block.entity.ChestBlockEntity box
                && box.getLootTable() != null && box.getLootTable().getValue().getPath().equals("chests/treasure_nether"), "El cofre no tiene el botín del Nether");
        double distance = Math.sqrt(chest.getSquaredDistance(origin.getX(), chest.getY(), origin.getZ()));
        ctx.assertTrue(distance >= 110 && distance <= 310, "Cofre a " + distance + " bloques");
        nether.setBlockState(chest, Blocks.AIR.getDefaultState());
        ctx.assertTrue(com.mimod.adventure.Adventures.treasureLoot(net.minecraft.world.World.OVERWORLD).getValue().getPath().equals("chests/treasure_overworld"),
                "Botín del mundo normal");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 400)
    public void throneAndHeartSummonTheirBosses(TestContext ctx) {
        BlockPos throne = new BlockPos(1, 1, 1), heart = new BlockPos(3, 1, 3);
        ctx.setBlockState(throne, com.mimod.world.Dungeons.PIGLIN_THRONE);
        ctx.setBlockState(heart, com.mimod.world.Dungeons.CRYSTAL_HEART);
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        var seen = new java.util.HashSet<EntityType<?>>();
        ctx.runAtEveryTick(() -> {
            boolean active = false;
            for (BlockPos rel : List.of(throne, heart)) {
                if (ctx.getBlockEntity(rel) instanceof com.mimod.world.Dungeons.CoreEntity core) {
                    active = true;
                    var alive = core.alive(ctx.getWorld());
                    alive.forEach(e -> seen.add(e.getType()));
                    alive.forEach(LivingEntity::kill);
                }
            }
            if (active) return;
            ctx.assertTrue(seen.contains(com.mimod.nether.NetherMobs.PIGLIN_KING) && seen.contains(com.mimod.adventure.AdventureMobs.CRYSTAL_GOLEM),
                    "Los núcleos no invocaron a sus jefes: " + seen);
            for (BlockPos rel : List.of(throne, heart)) {
                ctx.assertTrue(ctx.getBlockEntity(rel) instanceof net.minecraft.block.entity.ChestBlockEntity chest && chest.getLootTable() != null,
                        "El núcleo no se convirtió en cofre");
            }
            for (String name : List.of("wind_temple", "dwarf_city", "wishing_well", "crystal_geode", "piglin_fortress")) {
                ctx.assertTrue(ctx.getWorld().getStructureTemplateManager().getTemplate(Identifier.of("mimod", name)).isPresent(), "Falta la plantilla " + name);
            }
            ctx.assertTrue(ctx.getWorld().getStructureTemplateManager().getTemplate(Identifier.of("mimod", "dwarf_city")).get().getSize().getX() == 27,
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
        var boss = com.mimod.world.BiomeTowers.BiomeBoss.DESERT;
        com.mimod.rpg.Champions.promote(low, 1, 200, 10, 1.6, boss.title(), boss.loot());
        com.mimod.rpg.Champions.promote(high, 20, 200, 10, 1.6, boss.title(), boss.loot());
        ctx.assertTrue(com.mimod.rpg.Champions.isChampion(high) && com.mimod.rpg.Champions.level(high) == 20, "Nivel del campeón");
        ctx.assertTrue(low.getMaxHealth() >= 200 && high.getMaxHealth() > low.getMaxHealth() * 1.5, "La vida no escala con el nivel: " + high.getMaxHealth());
        ctx.assertTrue(high.getScale() > 1.5F && high.getCustomName() != null, "Tamaño o nombre del campeón");
        ctx.assertTrue(com.mimod.rpg.Champions.lootRolls(20, net.minecraft.world.Difficulty.HARD) > com.mimod.rpg.Champions.lootRolls(1, net.minecraft.world.Difficulty.EASY)
                && com.mimod.rpg.Champions.experience(20) > com.mimod.rpg.Champions.experience(1), "El botín no escala");
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        high.damage(ctx.getWorld().getDamageSources().playerAttack(player), 100000F);
        var drops = ctx.getWorld().getEntitiesByClass(net.minecraft.entity.ItemEntity.class, high.getBoundingBox().expand(4), e -> true);
        ctx.assertTrue(!drops.isEmpty(), "El campeón no soltó su botín");
        ctx.assertTrue(!ctx.getWorld().getEntitiesByClass(net.minecraft.entity.ExperienceOrbEntity.class, high.getBoundingBox().expand(4), e -> true).isEmpty(),
                "El campeón no soltó experiencia");
        drops.forEach(net.minecraft.entity.Entity::discard);
        low.discard();
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void eachBiomeHasItsBoss(TestContext ctx) {
        var biomes = ctx.getWorld().getRegistryManager().get(net.minecraft.registry.RegistryKeys.BIOME);
        java.util.function.Function<net.minecraft.registry.RegistryKey<net.minecraft.world.biome.Biome>, com.mimod.world.BiomeTowers.BiomeBoss> of =
                key -> com.mimod.world.BiomeTowers.BiomeBoss.of(biomes.entryOf(key));
        ctx.assertTrue(of.apply(net.minecraft.world.biome.BiomeKeys.DESERT) == com.mimod.world.BiomeTowers.BiomeBoss.DESERT, "desierto");
        ctx.assertTrue(of.apply(net.minecraft.world.biome.BiomeKeys.SNOWY_PLAINS) == com.mimod.world.BiomeTowers.BiomeBoss.SNOW, "nieve");
        ctx.assertTrue(of.apply(net.minecraft.world.biome.BiomeKeys.JUNGLE) == com.mimod.world.BiomeTowers.BiomeBoss.JUNGLE, "jungla");
        ctx.assertTrue(of.apply(net.minecraft.world.biome.BiomeKeys.SWAMP) == com.mimod.world.BiomeTowers.BiomeBoss.SWAMP, "pantano");
        ctx.assertTrue(of.apply(net.minecraft.world.biome.BiomeKeys.JAGGED_PEAKS) == com.mimod.world.BiomeTowers.BiomeBoss.MOUNTAIN, "montaña");
        ctx.assertTrue(of.apply(net.minecraft.world.biome.BiomeKeys.DEEP_OCEAN) == com.mimod.world.BiomeTowers.BiomeBoss.OCEAN, "océano");
        ctx.assertTrue(of.apply(net.minecraft.world.biome.BiomeKeys.SAVANNA) == com.mimod.world.BiomeTowers.BiomeBoss.SAVANNA, "sabana");
        ctx.assertTrue(of.apply(net.minecraft.world.biome.BiomeKeys.FOREST) == com.mimod.world.BiomeTowers.BiomeBoss.FOREST, "bosque");
        for (var boss : com.mimod.world.BiomeTowers.BiomeBoss.values()) {
            ctx.assertTrue(ctx.getWorld().getServer().getReloadableRegistries().getLootTable(boss.loot()) != net.minecraft.loot.LootTable.EMPTY,
                    "Falta el botín de " + boss);
            ctx.assertTrue(ctx.getWorld().getStructureTemplateManager().getTemplate(Identifier.of("mimod", "biome_tower_" + boss.key())).isPresent(),
                    "Falta la torre " + boss);
        }
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void skyBiomesHaveTheirBossesAndTheyBlast(TestContext ctx) {
        var biomes = ctx.getWorld().getRegistryManager().get(RegistryKeys.BIOME);
        java.util.function.Function<String, com.mimod.world.BiomeTowers.BiomeBoss> of = id -> com.mimod.world.BiomeTowers.BiomeBoss.of(
                biomes.entryOf(RegistryKey.of(RegistryKeys.BIOME, Identifier.of("mimod", id))));
        ctx.assertTrue(of.apply("sky_gardens").boss() == com.mimod.adventure.SkyBosses.CHERRY_GUARDIAN, "jardines del cielo");
        ctx.assertTrue(of.apply("frost_spires").boss() == com.mimod.adventure.SkyBosses.FROST_QUEEN, "agujas heladas");
        for (int x = 0; x < 7; x++) for (int z = 0; z < 7; z++) ctx.setBlockState(new BlockPos(x, 1, z), Blocks.STONE);
        for (var type : com.mimod.adventure.SkyBosses.ALL) {
            ServerPlayerEntity player = survivalPlayer(ctx, 2);
            var boss = ctx.spawnMob(type, new BlockPos(3, 2, 3));
            ctx.assertTrue(boss.blast(ctx.getWorld()) == 1, type.getUntranslatedName() + " no alcanzó al jugador");
            ctx.assertTrue(type == com.mimod.adventure.SkyBosses.CHERRY_GUARDIAN ? player.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.LEVITATION)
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
        var trader = com.mimod.world.Caravans.spawn(ctx.getWorld(), ctx.getAbsolutePos(new BlockPos(4, 2, 4)));
        ctx.assertTrue(trader != null && trader.getCommandTags().contains(com.mimod.world.Caravans.TAG), "No salió la caravana");
        var llamas = ctx.getWorld().getEntitiesByClass(net.minecraft.entity.passive.TraderLlamaEntity.class, trader.getBoundingBox().expand(4),
                l -> l.getLeashHolder() == trader);
        ctx.assertTrue(llamas.size() == 2, "La caravana debía llevar 2 llamas y lleva " + llamas.size());
        var bandits = com.mimod.world.Caravans.ambush(ctx.getWorld(), trader);
        ctx.assertTrue(!bandits.isEmpty() && bandits.stream().allMatch(b -> b.getTarget() == trader), "Los bandidos no van a por el comerciante");
        int emeralds = player.getInventory().count(net.minecraft.item.Items.EMERALD);
        int paid = com.mimod.world.Caravans.arrive(ctx.getWorld(), trader);
        int now = player.getInventory().count(net.minecraft.item.Items.EMERALD);
        ctx.assertTrue(paid >= 1 && now > emeralds, "La escolta no cobró: pagados " + paid + ", esmeraldas " + emeralds + " -> " + now
                + ", distancia " + player.distanceTo(trader));
        var raid = com.mimod.world.Caravans.raid(ctx.getWorld(), ctx.getAbsolutePos(new BlockPos(4, 2, 4)));
        ctx.assertTrue(raid.stream().anyMatch(m -> m.getType() == com.mimod.entity.OverworldMonsters.BANDIT_CHIEF), "El asalto no trae a su jefe");
        var chief = (com.mimod.entity.OverworldMonsters.Monster) raid.stream().filter(m -> m.getType() == com.mimod.entity.OverworldMonsters.BANDIT_CHIEF)
                .findFirst().orElseThrow();
        var called = chief.callBandits(ctx.getWorld());
        ctx.assertTrue(called.size() == 2, "El jefe no llamó a sus bandidos");
        ctx.assertTrue(ctx.getWorld().getStructureTemplateManager().getTemplate(Identifier.of("mimod", "bandit_camp")).isPresent(), "Falta el campamento");
        bandits.forEach(net.minecraft.entity.Entity::discard);
        raid.forEach(net.minecraft.entity.Entity::discard);
        called.forEach(net.minecraft.entity.Entity::discard);
        llamas.forEach(net.minecraft.entity.Entity::discard);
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
        var king = com.mimod.entity.ModEntities.CYCLOPS_KING.create(ctx.getWorld());
        king.refreshPositionAndAngles(core.getX() + 0.5, core.getY(), core.getZ() + 0.5, 0, 0);
        king.addCommandTag("mimod_dungeon_test");
        ctx.getWorld().spawnEntity(king);
        ctx.assertTrue(!ctx.getWorld().isSpaceEmpty(king), "El rey debía empezar atascado bajo el techo");
        com.mimod.world.Dungeons.fit(ctx.getWorld(), core, king);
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
        ctx.setBlockState(rel, com.mimod.world.BiomeTowers.ALTAR);
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        boolean[] sawChampion = {false};
        ctx.runAtEveryTick(() -> {
            if (ctx.getBlockEntity(rel) instanceof com.mimod.world.Dungeons.CoreEntity core) {
                var alive = core.alive(ctx.getWorld());
                if (alive.stream().anyMatch(com.mimod.rpg.Champions::isChampion)) sawChampion[0] = true;
                alive.forEach(LivingEntity::kill);
                return;
            }
            ctx.assertTrue(sawChampion[0], "El altar no invocó a un campeón");
            ctx.assertTrue(ctx.getBlockEntity(rel) instanceof net.minecraft.block.entity.ChestBlockEntity chest && chest.getLootTable() != null
                    && chest.getLootTable().getValue().getPath().startsWith("chests/biome_tower_"), "El altar no dejó el cofre del bioma");
            removePlayer(ctx, player);
            ctx.complete();
        });
    }

    // ------------------------------------------------------------------ fase 6: agricultura, hierbas y árboles

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void cropsGrowWildAndDropProduce(TestContext ctx) {
        for (var crop : com.mimod.farm.Farming.Crop.values()) {
            var mature = crop.block.withAge(7);
            BlockPos grass = ctx.getAbsolutePos(new BlockPos(1, 1, 1));
            ctx.getWorld().setBlockState(grass, Blocks.GRASS_BLOCK.getDefaultState());
            ctx.assertTrue(mature.canPlaceAt(ctx.getWorld(), grass.up()), "Silvestre maduro no vive en la hierba: " + crop);
            ctx.assertTrue(!crop.block.withAge(0).canPlaceAt(ctx.getWorld(), grass.up()), "El brote no debía crecer en hierba: " + crop);
            var drops = net.minecraft.block.Block.getDroppedStacks(mature, ctx.getWorld(), grass.up(), null);
            ctx.assertTrue(drops.stream().anyMatch(s -> s.isOf(crop.produce)), "La planta madura no soltó " + crop);
            ctx.assertTrue(crop.produce.getComponents().contains(net.minecraft.component.DataComponentTypes.FOOD), "No se come: " + crop);
            ctx.assertTrue(ctx.getWorld().getRegistryManager().get(net.minecraft.registry.RegistryKeys.PLACED_FEATURE)
                    .containsId(Identifier.of("mimod", "wild_" + crop.key())), "No crece silvestre: " + crop);
        }
        BlockPos farm = ctx.getAbsolutePos(new BlockPos(3, 1, 3));
        ctx.getWorld().setBlockState(farm, Blocks.FARMLAND.getDefaultState());
        ctx.getWorld().setBlockState(farm.up(), com.mimod.farm.Farming.Crop.CORN.block.getDefaultState());
        com.mimod.farm.Farming.Crop.CORN.block.applyGrowth(ctx.getWorld(), farm.up(), ctx.getWorld().getBlockState(farm.up()));
        ctx.assertTrue(com.mimod.farm.Farming.Crop.CORN.block.getAge(ctx.getWorld().getBlockState(farm.up())) > 0, "El maíz no creció");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void herbsAndRemediesHeal(TestContext ctx) {
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        player.setHealth(6F);
        player.addStatusEffect(new net.minecraft.entity.effect.StatusEffectInstance(net.minecraft.entity.effect.StatusEffects.POISON, 400));
        player.addStatusEffect(new net.minecraft.entity.effect.StatusEffectInstance(net.minecraft.entity.effect.StatusEffects.WEAKNESS, 400));
        ItemStack rest = com.mimod.farm.Farming.HERBAL_REMEDY.finishUsing(new ItemStack(com.mimod.farm.Farming.HERBAL_REMEDY), ctx.getWorld(), player);
        ctx.assertTrue(player.getHealth() >= 14F, "El remedio no curó: " + player.getHealth());
        ctx.assertTrue(!player.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.POISON)
                && !player.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.WEAKNESS), "El remedio no quitó los efectos malos");
        ctx.assertTrue(rest.isOf(net.minecraft.item.Items.GLASS_BOTTLE), "El remedio no devolvió la botella");
        player.addStatusEffect(new net.minecraft.entity.effect.StatusEffectInstance(net.minecraft.entity.effect.StatusEffects.POISON, 400));
        com.mimod.farm.Farming.CHAMOMILE_ITEM.finishUsing(new ItemStack(com.mimod.farm.Farming.CHAMOMILE_ITEM), ctx.getWorld(), player);
        ctx.assertTrue(!player.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.POISON), "La manzanilla no quitó el veneno");
        var recipes = ctx.getWorld().getRecipeManager();
        for (String id : List.of("herbal_remedy", "salad", "salsa", "vegetable_soup", "garlic_bread", "roasted_corn_from_smelting", "maple_planks")) {
            ctx.assertTrue(recipes.get(Identifier.of("mimod", id)).isPresent(), "Falta la receta " + id);
        }
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void mapleSaplingGrowsATree(TestContext ctx) {
        BlockPos dirt = ctx.getAbsolutePos(new BlockPos(2, 1, 2));
        ctx.getWorld().setBlockState(dirt, Blocks.DIRT.getDefaultState());
        ctx.getWorld().setBlockState(dirt.up(), com.mimod.farm.Farming.MAPLE_SAPLING.getDefaultState());
        boolean grew = com.mimod.farm.Farming.MAPLE_GENERATOR.generate(ctx.getWorld(), ctx.getWorld().getChunkManager().getChunkGenerator(),
                dirt.up(), ctx.getWorld().getBlockState(dirt.up()), ctx.getWorld().getRandom());
        ctx.assertTrue(grew && ctx.getWorld().getBlockState(dirt.up()).isOf(com.mimod.farm.Farming.MAPLE_LOG), "El arce no creció");
        for (String id : List.of("maple_trees", "giant_oak_trees", "healing_herb_patch", "chamomile_patch", "aloe_patch")) {
            ctx.assertTrue(ctx.getWorld().getRegistryManager().get(net.minecraft.registry.RegistryKeys.PLACED_FEATURE)
                    .containsId(Identifier.of("mimod", id)), "Falta " + id);
        }
        for (BlockPos p : BlockPos.iterate(dirt.add(-6, 0, -6), dirt.add(6, 16, 6))) ctx.getWorld().setBlockState(p, Blocks.AIR.getDefaultState(), 2 | 16);
        ctx.complete();
    }

    // ------------------------------------------------------------------ fase 5: fauna realista

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void wildAnimalsLiveInTheirHabitats(TestContext ctx) {
        var biomes = ctx.getWorld().getRegistryManager().get(net.minecraft.registry.RegistryKeys.BIOME);
        java.util.function.BiPredicate<net.minecraft.registry.RegistryKey<net.minecraft.world.biome.Biome>, EntityType<?>> lives = (biome, type) ->
                biomes.get(biome).getSpawnSettings().getSpawnEntries(net.minecraft.entity.SpawnGroup.CREATURE).getEntries().stream().anyMatch(e -> e.type == type);
        ctx.assertTrue(lives.test(net.minecraft.world.biome.BiomeKeys.FOREST, com.mimod.entity.Wildlife.DEER), "ciervo en el bosque");
        ctx.assertTrue(lives.test(net.minecraft.world.biome.BiomeKeys.TAIGA, com.mimod.entity.Wildlife.BROWN_BEAR), "oso en la taiga");
        ctx.assertTrue(lives.test(net.minecraft.world.biome.BiomeKeys.SNOWY_BEACH, com.mimod.entity.Wildlife.SEAL), "foca en la playa nevada");
        ctx.assertTrue(lives.test(net.minecraft.world.biome.BiomeKeys.JUNGLE, com.mimod.entity.Wildlife.MONKEY), "mono en la jungla");
        ctx.assertTrue(lives.test(net.minecraft.world.biome.BiomeKeys.SWAMP, com.mimod.entity.Wildlife.CROCODILE), "cocodrilo en el pantano");
        ctx.assertTrue(lives.test(net.minecraft.world.biome.BiomeKeys.DESERT, EntityType.CAMEL), "camello en el desierto");
        ctx.assertTrue(com.mimod.entity.Wildlife.isPrey(com.mimod.entity.Wildlife.BROWN_BEAR, com.mimod.entity.Wildlife.DEER)
                && !com.mimod.entity.Wildlife.isPrey(com.mimod.entity.Wildlife.DEER, com.mimod.entity.Wildlife.BROWN_BEAR), "Cadena depredador-presa");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void newOverworldAnimalsAndMonstersSpawnAndStrike(TestContext ctx) {
        var biomes = ctx.getWorld().getRegistryManager().get(RegistryKeys.BIOME);
        java.util.function.BiPredicate<net.minecraft.registry.RegistryKey<net.minecraft.world.biome.Biome>, EntityType<?>> lives = (biome, type) ->
                java.util.Arrays.stream(net.minecraft.entity.SpawnGroup.values()).anyMatch(g ->
                        biomes.get(biome).getSpawnSettings().getSpawnEntries(g).getEntries().stream().anyMatch(e -> e.type == type));
        ctx.assertTrue(lives.test(net.minecraft.world.biome.BiomeKeys.FOREST, com.mimod.entity.Wildlife.BOAR), "jabalí en el bosque");
        ctx.assertTrue(lives.test(net.minecraft.world.biome.BiomeKeys.SAVANNA, com.mimod.entity.Wildlife.OSTRICH), "avestruz en la sabana");
        ctx.assertTrue(lives.test(net.minecraft.world.biome.BiomeKeys.TAIGA, com.mimod.entity.Wildlife.MOOSE), "alce en la taiga");
        ctx.assertTrue(lives.test(net.minecraft.world.biome.BiomeKeys.SWAMP, com.mimod.entity.Wildlife.CAPYBARA), "capibara en el pantano");
        ctx.assertTrue(lives.test(net.minecraft.world.biome.BiomeKeys.PLAINS, com.mimod.entity.OverworldMonsters.BANDIT), "bandido en las llanuras");
        ctx.assertTrue(lives.test(net.minecraft.world.biome.BiomeKeys.DESERT, com.mimod.entity.OverworldMonsters.SCORPION), "escorpión en el desierto");
        ctx.assertTrue(lives.test(net.minecraft.world.biome.BiomeKeys.SWAMP, com.mimod.entity.OverworldMonsters.BOG_LURKER), "acechador en el pantano");
        ctx.assertTrue(lives.test(net.minecraft.world.biome.BiomeKeys.SNOWY_PLAINS, com.mimod.entity.OverworldMonsters.FROST_WRAITH), "espectro en la nieve");
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) ctx.setBlockState(new BlockPos(x, 1, z), Blocks.STONE);
        var checks = java.util.Map.of(com.mimod.entity.OverworldMonsters.SCORPION, net.minecraft.entity.effect.StatusEffects.POISON,
                com.mimod.entity.OverworldMonsters.BOG_LURKER, net.minecraft.entity.effect.StatusEffects.SLOWNESS,
                com.mimod.entity.OverworldMonsters.FROST_WRAITH, net.minecraft.entity.effect.StatusEffects.MINING_FATIGUE);
        checks.forEach((type, effect) -> {
            var mob = ctx.spawnMob(type, new BlockPos(1, 2, 1));
            var victim = ctx.spawnMob(EntityType.PIG, new BlockPos(2, 2, 1));
            mob.tryAttack(victim);
            ctx.assertTrue(victim.hasStatusEffect(effect), type.getUntranslatedName() + " no aplica su efecto");
            mob.discard();
            victim.discard();
        });
        ctx.assertTrue(com.mimod.entity.Wildlife.isPrey(EntityType.WOLF, com.mimod.entity.Wildlife.CAPYBARA), "el lobo no caza capibaras");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void storyChainsStepsThroughVillagerDialogue(TestContext ctx) {
        var world = ctx.getWorld();
        var structures = world.getRegistryManager().get(RegistryKeys.STRUCTURE);
        for (var step : com.mimod.quest.Story.all()) {
            boolean exists = switch (step.type()) {
                case KILL -> net.minecraft.registry.Registries.ENTITY_TYPE.containsId(step.target());
                case EXPLORE -> structures.containsId(step.target());
                case VISIT -> world.getServer().getWorld(net.minecraft.registry.RegistryKey.of(RegistryKeys.WORLD, step.target())) != null
                        || world.getRegistryManager().get(RegistryKeys.BIOME).containsId(step.target()); // dimensión o bioma
                case OBTAIN -> net.minecraft.registry.Registries.ITEM.containsId(step.target());
            };
            ctx.assertTrue(exists && net.minecraft.registry.Registries.ITEM.containsId(step.reward()), "paso roto: " + step.id());
        }
        ctx.assertTrue(com.mimod.quest.Story.ARCS.size() == 9, "faltan arcos por dimensión");
        var player = survivalPlayer(ctx, 2);
        var first = com.mimod.quest.Story.current(com.mimod.quest.QuestManager.progress(player));
        ctx.assertTrue(first.id().equals("story_overworld_0"), "la historia no empieza con los bandidos");
        ctx.assertTrue(com.mimod.quest.Story.tracked(com.mimod.quest.QuestManager.progress(player)).isEmpty(), "cuenta sin hablar");
        var bandit = ctx.spawnMob(com.mimod.entity.OverworldMonsters.BANDIT, new BlockPos(1, 2, 1));
        com.mimod.quest.QuestManager.onKill(player, bandit);
        ctx.assertTrue(com.mimod.quest.QuestManager.progress(player).get(first) == 0, "contó antes de aceptar");
        var said = com.mimod.quest.Story.talk(player);
        ctx.assertTrue(said.getContent() instanceof net.minecraft.text.TranslatableTextContent t && t.getKey().equals("story.mimod.overworld_0"),
                "el aldeano no cuenta el primer paso");
        for (int i = 0; i < 3; i++) com.mimod.quest.QuestManager.onKill(player, bandit);
        var progress = com.mimod.quest.QuestManager.progress(player);
        ctx.assertTrue(progress.isDone(first), "el paso no se completó");
        ctx.assertTrue(com.mimod.quest.Story.current(progress).id().equals("story_overworld_1"), "no avanza al siguiente paso");
        ctx.assertTrue(player.getInventory().count(Items.EMERALD) >= 8, "sin recompensa del paso");
        bandit.discard();
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void snowstormsFreezeAndDroughtsBringScorpions(TestContext ctx) {
        var world = ctx.getWorld();
        var biomes = world.getRegistryManager().get(RegistryKeys.BIOME);
        ctx.assertTrue(com.mimod.world.Weather.isCold(biomes.get(net.minecraft.world.biome.BiomeKeys.SNOWY_PLAINS)), "la nieve no es fría");
        ctx.assertTrue(com.mimod.world.Weather.isArid(biomes.get(net.minecraft.world.biome.BiomeKeys.DESERT)), "el desierto no es árido");
        ctx.assertFalse(com.mimod.world.Weather.isArid(biomes.get(net.minecraft.world.biome.BiomeKeys.PLAINS)), "la llanura es árida");
        var player = survivalPlayer(ctx, 2);
        com.mimod.world.Weather.affect(player, com.mimod.world.Weather.Kind.SNOWSTORM);
        ctx.assertTrue(player.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.SLOWNESS) && player.getFrozenTicks() > 0, "la ventisca no congela");
        com.mimod.world.Weather.affect(player, com.mimod.world.Weather.Kind.DROUGHT);
        ctx.assertTrue(player.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.HUNGER), "la sequía no da hambre");
        var fed = survivalPlayer(ctx, 2);
        fed.addStatusEffect(new net.minecraft.entity.effect.StatusEffectInstance(net.minecraft.entity.effect.StatusEffects.FIRE_RESISTANCE, 200));
        fed.addStatusEffect(new net.minecraft.entity.effect.StatusEffectInstance(net.minecraft.entity.effect.StatusEffects.WATER_BREATHING, 200));
        com.mimod.world.Weather.affect(fed, com.mimod.world.Weather.Kind.SNOWSTORM);
        com.mimod.world.Weather.affect(fed, com.mimod.world.Weather.Kind.DROUGHT);
        ctx.assertTrue(fed.getFrozenTicks() == 0 && !fed.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.HUNGER), "chile y ensalada no protegen del clima");
        BlockPos center = ctx.getAbsolutePos(new BlockPos(1, 2, 1));
        var storm = com.mimod.world.Weather.spawnFor(world, center, com.mimod.world.Weather.Kind.SNOWSTORM);
        ctx.assertTrue(storm.size() == 1 && (storm.get(0).getType() == com.mimod.entity.OverworldMonsters.FROST_WRAITH
                || storm.get(0).getType() == EntityType.STRAY), "la ventisca no trae espectros");
        var dry = com.mimod.world.Weather.spawnFor(world, center, com.mimod.world.Weather.Kind.DROUGHT);
        ctx.assertTrue(dry.size() == 1 && (dry.get(0).getType() == com.mimod.entity.OverworldMonsters.SCORPION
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
        var ostrich = (com.mimod.entity.Wildlife.WildAnimal) ctx.spawnEntity(com.mimod.entity.Wildlife.OSTRICH, new BlockPos(1, 2, 1));
        player.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, new ItemStack(Items.SADDLE));
        ostrich.interactMob(player, net.minecraft.util.Hand.MAIN_HAND);
        ctx.assertTrue(ostrich.isSaddled() && player.getMainHandStack().isEmpty(), "El avestruz no aceptó la silla");
        ostrich.interactMob(player, net.minecraft.util.Hand.MAIN_HAND);
        ctx.assertTrue(player.getVehicle() == ostrich && ostrich.getControllingPassenger() == player, "No se monta el avestruz");
        player.stopRiding();
        var moose = (com.mimod.entity.Wildlife.WildAnimal) ctx.spawnEntity(com.mimod.entity.Wildlife.MOOSE, new BlockPos(4, 2, 4));
        ctx.assertTrue(moose.canBeSaddled() && moose.getAttributeValue(net.minecraft.entity.attribute.EntityAttributes.GENERIC_STEP_HEIGHT) >= 1,
                "El alce no es montura");
        var capybara = (com.mimod.entity.Wildlife.WildAnimal) ctx.spawnEntity(com.mimod.entity.Wildlife.CAPYBARA, new BlockPos(3, 2, 1));
        ctx.assertFalse(capybara.canBeSaddled(), "El capibara no se ensilla");
        capybara.tame(player, true);
        ctx.assertTrue(player.getUuid().equals(capybara.friend) && capybara.isTamedByPlayer(), "El capibara no se domó");
        ctx.assertTrue(new ItemStack(com.mimod.farm.Farming.COOKED_BOAR).isIn(net.minecraft.registry.tag.ItemTags.MEAT), "carne fuera del tag");
        var stew = new ItemStack(com.mimod.farm.Farming.BOAR_STEW).get(net.minecraft.component.DataComponentTypes.FOOD);
        ctx.assertTrue(stew != null && stew.effects().get(0).effect().getEffectType() == net.minecraft.entity.effect.StatusEffects.STRENGTH,
                "El estofado no da Fuerza");
        var recipes = ctx.getWorld().getRecipeManager();
        for (String r : List.of("cooked_boar_from_smelting", "cooked_moose_from_smoking", "boar_stew", "hunter_skewer", "moose_roast", "spicy_chili")) {
            ctx.assertTrue(recipes.get(Identifier.of("mimod", r)).isPresent(), "falta receta " + r);
        }
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 200)
    public void hungryPredatorsHuntAndHerbivoresEat(TestContext ctx) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) ctx.setBlockState(new BlockPos(x, 1, z), Blocks.GRASS_BLOCK);
        var bear = (com.mimod.entity.Wildlife.WildAnimal) ctx.spawnEntity(com.mimod.entity.Wildlife.BROWN_BEAR, new BlockPos(1, 2, 1));
        var deer = (com.mimod.entity.Wildlife.WildAnimal) ctx.spawnEntity(com.mimod.entity.Wildlife.DEER, new BlockPos(3, 2, 3));
        var other = (com.mimod.entity.Wildlife.WildAnimal) ctx.spawnEntity(com.mimod.entity.Wildlife.DEER, new BlockPos(4, 2, 4));
        deer.hunger = com.mimod.entity.Wildlife.HUNGRY;
        deer.onEatingGrass();
        ctx.assertTrue(deer.hunger == 0 && !deer.isHungry(), "El ciervo no comió");
        ctx.assertTrue(com.mimod.entity.Wildlife.HerdGoal.herdCenter(deer) != null, "El ciervo no ve a su manada");
        bear.hunger = com.mimod.entity.Wildlife.HUNGRY * 2;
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
        var deer = (com.mimod.entity.Wildlife.WildAnimal) ctx.spawnEntity(com.mimod.entity.Wildlife.DEER, new BlockPos(3, 2, 3));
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
        for (var lair : com.mimod.world.Underground.Lair.values()) {
            if (lair == com.mimod.world.Underground.Lair.NONE) continue;
            ctx.assertTrue(lair.boss() != null && !lair.minions().isEmpty(), "Guarida sin jefe: " + lair);
            ctx.assertTrue(ctx.getWorld().getServer().getReloadableRegistries().getLootTable(lair.loot()) != net.minecraft.loot.LootTable.EMPTY,
                    "Falta el botín de " + lair);
        }
        for (String name : List.of("underground_ruins", "buried_temple", "crypt", "lost_city")) {
            ctx.assertTrue(ctx.getWorld().getStructureTemplateManager().getTemplate(Identifier.of("mimod", name)).isPresent(), "Falta la plantilla " + name);
            ctx.assertTrue(ctx.getWorld().getRegistryManager().get(net.minecraft.registry.RegistryKeys.STRUCTURE)
                    .containsId(Identifier.of("mimod", name)), "Falta la estructura " + name);
        }
        ctx.assertTrue(ctx.getWorld().getServer().getReloadableRegistries().getLootTable(com.mimod.world.Underground.CAVE_LOOT)
                != net.minecraft.loot.LootTable.EMPTY, "Falta el botín de las ruinas de cueva");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 400)
    public void cryptAltarSummonsItsLord(TestContext ctx) {
        BlockPos rel = new BlockPos(2, 1, 2);
        ctx.setBlockState(rel, com.mimod.world.BiomeTowers.ALTAR.getDefaultState()
                .with(com.mimod.world.BiomeTowers.AltarBlock.LAIR, com.mimod.world.Underground.Lair.CRYPT));
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        boolean[] sawLord = {false};
        ctx.runAtEveryTick(() -> {
            if (ctx.getBlockEntity(rel) instanceof com.mimod.world.Dungeons.CoreEntity core) {
                var alive = core.alive(ctx.getWorld());
                if (alive.stream().anyMatch(m -> com.mimod.rpg.Champions.isChampion(m) && m.getType() == EntityType.WITHER_SKELETON)) sawLord[0] = true;
                alive.forEach(LivingEntity::kill);
                return;
            }
            ctx.assertTrue(sawLord[0], "La cripta no invocó a su señor");
            ctx.assertTrue(ctx.getBlockEntity(rel) instanceof net.minecraft.block.entity.ChestBlockEntity chest && chest.getLootTable() != null
                    && chest.getLootTable().getValue().getPath().equals("chests/crypt"), "El altar no dejó el cofre de la cripta");
            removePlayer(ctx, player);
            ctx.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void caveRuinsDecorateTheFloor(TestContext ctx) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) ctx.setBlockState(new BlockPos(x, 1, z), Blocks.STONE);
        ctx.assertTrue(ctx.getWorld().getRegistryManager().get(net.minecraft.registry.RegistryKeys.PLACED_FEATURE)
                .containsId(Identifier.of("mimod", "cave_ruin")), "Falta la decoración de cuevas");
        BlockPos floor = ctx.getAbsolutePos(new BlockPos(2, 2, 2));
        int placed = 0;
        for (long seed = 0; seed < 5; seed++) {
            com.mimod.world.Underground.CaveRuinFeature.decorate(ctx.getWorld(), floor, net.minecraft.util.math.random.Random.create(seed));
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
        var smith = ctx.spawnMob(com.mimod.village.Townsfolk.BLACKSMITH, new BlockPos(1, 2, 1));
        smith.setAiDisabled(true);
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        sword.setDamage(sword.getMaxDamage() - 1);
        ctx.assertTrue(com.mimod.village.Townsfolk.repairMaterial(sword) == Items.IRON_INGOT && com.mimod.village.Townsfolk.repairCost(sword) == 4, "Coste de la espada");
        ctx.assertTrue(smith.repair(player, sword) == com.mimod.village.Townsfolk.Repair.NO_PAYMENT, "Reparó sin cobrar");
        player.getInventory().insertStack(new ItemStack(Items.IRON_INGOT, 5));
        ctx.assertTrue(smith.repair(player, sword) == com.mimod.village.Townsfolk.Repair.DONE && sword.getDamage() == 0
                && player.getInventory().count(Items.IRON_INGOT) == 1, "No reparó la espada o cobró mal");
        ItemStack chest = new ItemStack(Items.DIAMOND_CHESTPLATE);
        chest.setDamage(10);
        ctx.assertTrue(com.mimod.village.Townsfolk.repairMaterial(chest) == Items.DIAMOND && com.mimod.village.Townsfolk.repairCost(chest) == 1, "Coste del peto");
        ctx.assertTrue(smith.repair(player, new ItemStack(Items.BREAD)) == com.mimod.village.Townsfolk.Repair.NOT_DAMAGED, "Reparó pan");
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 300)
    public void hiredFarmerHarvestsIntoTheChest(TestContext ctx) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) ctx.setBlockState(new BlockPos(x, 1, z), Blocks.STONE);
        ctx.setBlockState(new BlockPos(3, 1, 3), Blocks.FARMLAND);
        ctx.setBlockState(new BlockPos(3, 2, 3), ((net.minecraft.block.CropBlock) Blocks.WHEAT).withAge(7));
        ctx.setBlockState(new BlockPos(1, 2, 3), Blocks.CHEST);
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        var farmer = (com.mimod.village.Townsfolk.HirelingEntity) ctx.spawnMob(com.mimod.village.Townsfolk.Job.FARMER.type(), new BlockPos(2, 2, 2));
        ctx.assertTrue(!farmer.hire(player), "Se dejó contratar sin esmeraldas");
        player.getInventory().insertStack(new ItemStack(Items.EMERALD, 4));
        ctx.assertTrue(farmer.hire(player) && farmer.isHired() && farmer.daysLeft() == 3 && player.getInventory().count(Items.EMERALD) == 0, "Contrato");
        ctx.runAtEveryTick(() -> {
            if (ctx.getBlockEntity(new BlockPos(1, 2, 3)) instanceof net.minecraft.block.entity.ChestBlockEntity box
                    && box.count(Items.WHEAT) > 0 && ctx.getBlockState(new BlockPos(3, 2, 3)).isOf(Blocks.WHEAT)
                    && !((net.minecraft.block.CropBlock) Blocks.WHEAT).isMature(ctx.getBlockState(new BlockPos(3, 2, 3)))) {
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
        var lumberjack = (com.mimod.village.Townsfolk.HirelingEntity) ctx.spawnMob(com.mimod.village.Townsfolk.Job.LUMBERJACK.type(), new BlockPos(3, 2, 2));
        lumberjack.setAiDisabled(true);
        lumberjack.hire(player);
        ctx.assertTrue(lumberjack.work(world), "El leñador no taló");
        ctx.assertTrue(ctx.getBlockState(new BlockPos(3, 2, 3)).isOf(Blocks.OAK_SAPLING) && ctx.getBlockState(new BlockPos(3, 5, 3)).isAir(), "No taló el árbol entero ni replantó");
        var box = (net.minecraft.block.entity.ChestBlockEntity) ctx.getBlockEntity(new BlockPos(1, 2, 1));
        ctx.assertTrue(box.count(Items.OAK_LOG) == 4, "Troncos en el cofre: " + box.count(Items.OAK_LOG));
        var miner = (com.mimod.village.Townsfolk.HirelingEntity) ctx.spawnMob(com.mimod.village.Townsfolk.Job.MINER.type(), new BlockPos(2, 2, 2));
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
        var merchant = (com.mimod.village.Townsfolk.HirelingEntity) ctx.spawnMob(com.mimod.village.Townsfolk.Job.MERCHANT.type(), new BlockPos(2, 2, 1));
        merchant.setAiDisabled(true);
        merchant.hire(player);
        for (int i = 0; i < 60; i++) merchant.work(world);
        ctx.assertTrue(box.count(Items.EMERALD) == 2 && box.count(Items.WHEAT) == 0, "El comerciante no vendió el trigo");
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void medievalShopsHaveTradesAndTheVillageExists(TestContext ctx) {
        for (var profession : List.of(com.mimod.village.ModVillagers.SHOPKEEPER, com.mimod.village.ModVillagers.COBBLER,
                com.mimod.village.ModVillagers.TAILOR, com.mimod.village.ModVillagers.TAVERN_KEEPER)) {
            var trades = net.minecraft.village.TradeOffers.PROFESSION_TO_LEVELED_TRADE.get(profession);
            ctx.assertTrue(trades != null && trades.size() == 5 && trades.get(1).length >= 2, "Faltan tratos de " + profession.id());
            ctx.assertTrue(ctx.getWorld().getRegistryManager().get(net.minecraft.registry.RegistryKeys.POINT_OF_INTEREST_TYPE)
                    .getEntry(Identifier.of("mimod", profession.id())).orElseThrow().isIn(net.minecraft.registry.tag.PointOfInterestTypeTags.ACQUIRABLE_JOB_SITE),
                    "Puesto de trabajo no adquirible: " + profession.id());
        }
        var village = ctx.getWorld().getStructureTemplateManager().getTemplate(Identifier.of("mimod", "medieval_village"));
        ctx.assertTrue(village.isPresent() && village.get().getSize().getX() == 47, "Falta la aldea medieval");
        ctx.complete();
    }

    // ------------------------------------------------------------------ fase 3: aldeanos con vida propia

    private static net.minecraft.entity.passive.VillagerEntity villagerOnFloor(TestContext ctx) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) ctx.setBlockState(new BlockPos(x, 1, z), Blocks.STONE);
        var villager = ctx.spawnMob(EntityType.VILLAGER, new BlockPos(2, 2, 2));
        villager.setAiDisabled(true);
        return villager;
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void villagersHaveALifeAndRelationsChange(TestContext ctx) {
        var villager = villagerOnFloor(ctx);
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        var life = com.mimod.village.VillagerLife.life(villager);
        ctx.assertTrue(!life.name().isEmpty() && life.likes().size() == 3 && life.dislikes().size() == 2 && villager.getCustomName() != null,
                "El aldeano no tiene nombre o gustos");
        ctx.assertTrue(com.mimod.village.VillagerLife.life(villager).name().equals(life.name()), "El nombre cambia");
        com.mimod.village.VillagerLife.act(player, villager, com.mimod.village.VillagerLife.Action.TALK, 100);
        int afterTalk = com.mimod.village.VillagerLife.life(villager).relation(player);
        ctx.assertTrue(afterTalk >= 1, "Hablar no subió la relación");
        com.mimod.village.VillagerLife.act(player, villager, com.mimod.village.VillagerLife.Action.TALK, 100);
        ctx.assertTrue(com.mimod.village.VillagerLife.life(villager).relation(player) == afterTalk, "Hablar dos veces el mismo día sube");
        var liked = net.minecraft.registry.Registries.ITEM.get(Identifier.of(life.likes().get(0)));
        player.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, new ItemStack(liked));
        com.mimod.village.VillagerLife.act(player, villager, com.mimod.village.VillagerLife.Action.GIFT, 100);
        ctx.assertTrue(com.mimod.village.VillagerLife.life(villager).relation(player) >= afterTalk + 8 && player.getMainHandStack().isEmpty(), "Regalo que le gusta");
        int before = com.mimod.village.VillagerLife.life(villager).relation(player);
        player.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, new ItemStack(net.minecraft.registry.Registries.ITEM.get(Identifier.of(life.dislikes().get(0)))));
        com.mimod.village.VillagerLife.act(player, villager, com.mimod.village.VillagerLife.Action.GIFT, 101);
        ctx.assertTrue(com.mimod.village.VillagerLife.life(villager).relation(player) == before - 6, "Regalo que odia");
        ctx.assertTrue((com.mimod.village.VillagerLife.flags(player, villager) & com.mimod.village.VillagerLife.MenuPayload.CAN_PROPOSE) == 0, "Boda sin relación");
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void villagerMarriageAndChildren(TestContext ctx) {
        var villager = villagerOnFloor(ctx);
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        com.mimod.village.VillagerLife.setRelation(villager, player, 85);
        com.mimod.village.VillagerLife.act(player, villager, com.mimod.village.VillagerLife.Action.PROPOSE, 10);
        ctx.assertTrue(!com.mimod.village.VillagerLife.life(villager).marriedTo(player), "Se casó sin anillo");
        player.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, new ItemStack(com.mimod.village.VillagerLife.RING));
        var said = com.mimod.village.VillagerLife.act(player, villager, com.mimod.village.VillagerLife.Action.PROPOSE, 10);
        ctx.assertTrue(com.mimod.village.VillagerLife.life(villager).marriedTo(player) && !player.getMainHandStack().isOf(com.mimod.village.VillagerLife.RING)
                && player.getAttached(com.mimod.village.VillagerLife.SPOUSE).equals(villager.getUuidAsString()), "No se casaron: " + said.getString()
                + " / " + com.mimod.village.VillagerLife.life(villager).spouse() + " / " + player.getMainHandStack());
        com.mimod.village.VillagerLife.setRelation(villager, player, 95);
        com.mimod.village.VillagerLife.act(player, villager, com.mimod.village.VillagerLife.Action.CHILD, 10);
        var babies = ctx.getWorld().getEntitiesByClass(net.minecraft.entity.passive.VillagerEntity.class, villager.getBoundingBox().expand(3),
                v -> v.isBaby() && com.mimod.village.VillagerLife.life(v).parent().equals(player.getUuidAsString()));
        ctx.assertTrue(babies.size() == 1, "No nació el hijo");
        com.mimod.village.VillagerLife.act(player, villager, com.mimod.village.VillagerLife.Action.CHILD, 11);
        ctx.assertTrue(ctx.getWorld().getEntitiesByClass(net.minecraft.entity.passive.VillagerEntity.class, villager.getBoundingBox().expand(3),
                net.minecraft.entity.passive.VillagerEntity::isBaby).size() == 1, "Tuvo otro hijo antes de 3 días");
        babies.forEach(net.minecraft.entity.Entity::discard);
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void villagerMenuTradesAndHires(TestContext ctx) {
        var villager = villagerOnFloor(ctx);
        villager.setVillagerData(villager.getVillagerData().withProfession(net.minecraft.village.VillagerProfession.FARMER).withLevel(2));
        villager.setExperience(1);
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        player.setPosition(villager.getPos().add(1, 0, 0));
        // el clic normal abre el menú, no el comercio
        villager.interact(player, net.minecraft.util.Hand.MAIN_HAND);
        ctx.assertTrue(villager.getCustomer() == null, "El clic abrió el comercio en vez del menú");
        com.mimod.village.VillagerLife.act(player, villager, com.mimod.village.VillagerLife.Action.TRADE, 5);
        ctx.assertTrue(villager.getCustomer() == player, "Comerciar no abrió el comercio");
        player.closeHandledScreen();
        com.mimod.village.VillagerLife.act(player, villager, com.mimod.village.VillagerLife.Action.HIRE, 5);
        ctx.assertTrue(villager.isAlive(), "Se dejó contratar siendo desconocido");
        com.mimod.village.VillagerLife.setRelation(villager, player, 30);
        player.getInventory().insertStack(new ItemStack(Items.EMERALD, 4));
        String name = com.mimod.village.VillagerLife.life(villager).name();
        com.mimod.village.VillagerLife.act(player, villager, com.mimod.village.VillagerLife.Action.HIRE, 5);
        var workers = ctx.getWorld().getEntitiesByClass(com.mimod.village.Townsfolk.HirelingEntity.class, villager.getBoundingBox().expand(2), e -> true);
        ctx.assertTrue(villager.isRemoved() && workers.size() == 1 && workers.get(0).job() == com.mimod.village.Townsfolk.Job.FARMER
                && workers.get(0).isHired() && workers.get(0).getName().getString().equals(name), "El aldeano granjero no pasó a jornalero");
        workers.forEach(net.minecraft.entity.Entity::discard);
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void storyArcsEndWithAnArtifactAndFaunaHasQuests(TestContext ctx) {
        for (var arc : com.mimod.quest.Story.ARCS) {
            var last = arc.steps().get(arc.steps().size() - 1);
            ctx.assertTrue(Registries.ITEM.get(last.reward()) instanceof com.mimod.artifact.ArtifactItem, "La historia " + arc.key() + " no da artefacto");
        }
        for (String mob : List.of("void_wyvern", "void_bison", "ash_fowl", "crystal_hare")) {
            ctx.assertTrue(com.mimod.quest.Quests.ALL.stream().anyMatch(q -> q.type() == com.mimod.quest.Quest.Type.KILL
                    && q.target().equals(Identifier.of(DragonRealmMod.MOD_ID, mob))), "Falta misión de " + mob);
        }
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void realmBossesHavePhasesAndThrones(TestContext ctx) {
        ServerWorld world = ctx.getWorld();
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        for (var type : com.mimod.adventure.RealmBosses.ALL) {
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
        ctx.assertTrue(com.mimod.world.Dungeons.REALM_THRONES.size() == 5
                && com.mimod.world.Dungeons.REALM_THRONES.stream().allMatch(t -> t.totalWaves() == 4), "Tronos sin 3 oleadas + jefe");
        ctx.assertTrue(world.getRegistryManager().get(net.minecraft.registry.RegistryKeys.STRUCTURE)
                .containsId(Identifier.of(DragonRealmMod.MOD_ID, "kraken_grotto")), "Falta la gruta del kraken");
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void bossFragmentsAreBoundAndForgeUltimateArmor(TestContext ctx) {
        ServerWorld world = ctx.getWorld();
        ServerPlayerEntity player = survivalPlayer(ctx, 2), other = survivalPlayer(ctx, 2);
        var boss = com.mimod.adventure.RealmBosses.ECHO_GUARDIAN.create(world);
        boss.refreshPositionAndAngles(ctx.getAbsolute(new Vec3d(3, 2, 2)).x, ctx.getAbsolute(new Vec3d(3, 2, 2)).y, ctx.getAbsolute(new Vec3d(3, 2, 2)).z, 0, 0);
        ctx.assertTrue(com.mimod.item.BossFragments.FRAGMENTS.size() == 24, "No hay 24 fragmentos");
        var item = com.mimod.item.BossFragments.drop(world, boss, player, 0.1F);
        ctx.assertTrue(item != null && player.getUuid().equals(com.mimod.item.BossFragments.owner(item.getStack())), "El fragmento no queda ligado");
        ctx.assertTrue(com.mimod.item.BossFragments.drop(world, boss, player, 0.5F) == null, "Más del 20 %");
        ctx.assertTrue(com.mimod.item.BossFragments.drop(world, boss, boss, 0.1F) == null, "Sin jugador no hay fragmento");
        com.mimod.entity.BossBarSupport.weaken(boss);
        ctx.assertTrue(com.mimod.item.BossFragments.drop(world, boss, player, 0.1F) == null, "Un jefe debilitado no suelta fragmento");
        ItemStack stack = item.getStack().copy();
        item.discard();
        other.getInventory().setStack(0, stack);
        stack.getItem().inventoryTick(stack, world, other, 0, false);
        ctx.assertTrue(stack.isEmpty(), "Otro jugador puede guardar el fragmento");
        ctx.assertTrue(world.getRecipeManager().get(Identifier.of(DragonRealmMod.MOD_ID, "ultimate_chestplate")).isPresent(), "Falta la receta");
        for (Item piece : com.mimod.item.BossFragments.ULTIMATE_ARMOR) player.equipStack(((net.minecraft.item.ArmorItem) piece).getSlotType(), new ItemStack(piece));
        ctx.assertTrue(com.mimod.item.BossFragments.wearsFullSet(player), "No detecta la armadura definitiva");
        boss.discard();
        world.getEntitiesByClass(net.minecraft.entity.ItemEntity.class, boss.getBoundingBox().expand(8), e -> true).forEach(net.minecraft.entity.Entity::discard);
        removePlayer(ctx, player);
        removePlayer(ctx, other);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void finalBossHasFivePhasesAndShield(TestContext ctx) {
        ServerWorld world = ctx.getWorld();
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        player.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, new ItemStack(com.mimod.adventure.FinalBoss.REALM_SIGIL));
        com.mimod.adventure.FinalBoss.REALM_SIGIL.use(world, player, net.minecraft.util.Hand.MAIN_HAND);
        ctx.assertTrue(player.getMainHandStack().isOf(com.mimod.adventure.FinalBoss.REALM_SIGIL), "El sello funciona sin la armadura definitiva");
        for (Item piece : com.mimod.item.BossFragments.ULTIMATE_ARMOR) player.equipStack(((net.minecraft.item.ArmorItem) piece).getSlotType(), new ItemStack(piece));
        com.mimod.adventure.FinalBoss.REALM_SIGIL.use(world, player, net.minecraft.util.Hand.MAIN_HAND);
        ctx.assertTrue(player.getMainHandStack().isEmpty(), "El sello no se gasta con la armadura puesta");
        var boss = world.getEntitiesByType(com.mimod.adventure.FinalBoss.REALM_DEVOURER, player.getBoundingBox().expand(12), e -> true);
        ctx.assertTrue(boss.size() == 1, "El sello no invoca al Devorador");
        var devourer = boss.get(0);
        ctx.assertTrue(devourer.phase() == 0 && com.mimod.adventure.FinalBoss.summonCount(0) == 4 && com.mimod.adventure.FinalBoss.summonCount(4) == 12,
                "Fases: 4 + 2 jefes por fase");
        int spawned = devourer.startPhase(world, 0);
        ctx.assertTrue(spawned == 4 && devourer.shielded(), "No invocó 4 jefes o no tiene escudo");
        float health = devourer.getHealth();
        devourer.damage(world.getDamageSources().playerAttack(player), 50F);
        ctx.assertTrue(devourer.getHealth() == health, "El escudo no protege");
        for (var id : List.copyOf(devourer.minions())) {
            var minion = world.getEntity(id);
            ctx.assertTrue(minion != null && minion.getCommandTags().contains(com.mimod.entity.BossBarSupport.WEAKENED), "Jefe invocado sin debilitar");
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
        var boss = com.mimod.adventure.FinalBoss.REALM_DEVOURER.create(world);
        Vec3d at = ctx.getAbsolute(new Vec3d(4, 2, 4));
        boss.refreshPositionAndAngles(at.x, at.y, at.z, 0, 0);
        var attacks = com.mimod.adventure.FinalBoss.Attack.values();
        ctx.assertTrue(attacks.length == 15, "No hay 15 ataques");
        for (int phase = 0; phase < 5; phase++) {
            ctx.assertTrue(com.mimod.adventure.FinalBoss.Attack.unlocked(phase).size() == 3 * (phase + 1), "Cada fase debe sumar 3 ataques");
        }
        for (var attack : attacks) {
            if (attack == com.mimod.adventure.FinalBoss.Attack.DEVOUR) {
                player.addStatusEffect(new net.minecraft.entity.effect.StatusEffectInstance(StatusEffects.SPEED, 200, 1));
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
        boss.begin(world, com.mimod.adventure.FinalBoss.Attack.SINGULARITY);
        ctx.assertTrue(boss.pending() == com.mimod.adventure.FinalBoss.Attack.SINGULARITY, "El ataque no se carga antes de lanzarse");
        boss.discard();
        world.getEntitiesByClass(net.minecraft.entity.Entity.class, player.getBoundingBox().expand(24), e -> e instanceof net.minecraft.entity.LightningEntity
                || e instanceof net.minecraft.entity.projectile.DragonFireballEntity).forEach(net.minecraft.entity.Entity::discard);
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void artifactsLevelUpAndScaleWithRarity(TestContext ctx) {
        ServerWorld world = ctx.getWorld();
        ServerPlayerEntity player = survivalPlayer(ctx, 2);
        var gauntlet = com.mimod.artifact.Trinkets.ITEMS.stream().filter(t -> t.spec.power() == com.mimod.artifact.Trinkets.Power.STRENGTH).findFirst().orElseThrow();
        ItemStack stack = new ItemStack(gauntlet);
        int base = com.mimod.artifact.ArtifactItem.health(stack);
        // nivel por frascos de experiencia
        ItemStack bottles = new ItemStack(Items.EXPERIENCE_BOTTLE, 2);
        ctx.assertTrue(gauntlet.onClicked(stack, bottles, null, net.minecraft.util.ClickType.RIGHT, player, net.minecraft.inventory.StackReference.EMPTY)
                && bottles.getCount() == 1 && com.mimod.artifact.ArtifactItem.xp(stack) == com.mimod.artifact.ArtifactItem.BOTTLE_XP, "El frasco no da experiencia");
        // nivel por matar con él puesto
        int slot = java.util.stream.IntStream.range(0, com.mimod.artifact.ArtifactSlot.LAYOUT.length)
                .filter(i -> com.mimod.artifact.ArtifactInventory.fits(i, stack)).findFirst().orElseThrow();
        com.mimod.artifact.Artifacts.inventory(player).setStack(slot, stack);
        var boss = com.mimod.adventure.RealmBosses.ECHO_GUARDIAN.create(world);
        ctx.assertTrue(com.mimod.artifact.Artifacts.onKill(player, boss) == 1 && com.mimod.artifact.ArtifactItem.level(stack) == 1, "Matar no sube el nivel");
        com.mimod.artifact.ArtifactItem.addXp(stack, 100000);
        ctx.assertTrue(com.mimod.artifact.ArtifactItem.level(stack) == com.mimod.artifact.ArtifactItem.MAX_LEVEL, "No llega al nivel máximo");
        ctx.assertTrue(com.mimod.artifact.ArtifactItem.health(stack) > base, "El nivel no sube la vida");
        // el poder de la baratija crece con nivel y rareza
        stack.set(com.mimod.item.CraftRarity.COMPONENT, com.mimod.item.CraftRarity.MYTHIC.ordinal());
        com.mimod.artifact.Trinkets.apply(player);
        var mod = player.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_ATTACK_DAMAGE)
                .getModifier(Identifier.of(DragonRealmMod.MOD_ID, "trinket_strength"));
        ctx.assertTrue(mod != null && Math.abs(mod.value() - 3 * com.mimod.artifact.ArtifactItem.power(stack)) < 1e-4 && mod.value() > 3, "La baratija no escala");
        ctx.assertTrue(com.mimod.artifact.RelicItem.bonusAmplifier(stack) == 2, "La reliquia no sube su efecto");
        // los artefactos del botín salen con rareza
        ItemStack loot = new ItemStack(gauntlet);
        com.mimod.item.CraftRarity.rollLoot(loot, world.random);
        ctx.assertTrue(loot.contains(com.mimod.item.CraftRarity.COMPONENT), "El artefacto del botín no tiene rareza");
        com.mimod.artifact.Artifacts.inventory(player).clear();
        com.mimod.artifact.Trinkets.apply(player);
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
        ctx.assertTrue(!QuestManager.insideStructure(player, Identifier.of(DragonRealmMod.MOD_ID, "stone_ruin")), "Fuera de cualquier estructura");
        removePlayer(ctx, player);
        ctx.complete();
    }

    // ------------------------------------------------------------------ recursos (lo visual sin abrir el juego)

    private static java.nio.file.Path res(String path) {
        return net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer(DragonRealmMod.MOD_ID).orElseThrow()
                .findPath(path).orElse(null);
    }

    private static void uniqueParts(String rig, com.google.gson.JsonArray parts, List<String> errors) {
        if (parts == null) return;
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (var e : parts) {
            var part = e.getAsJsonObject();
            if (!seen.add(part.get("name").getAsString())) errors.add("rig " + rig + " con partes repetidas: " + part.get("name").getAsString());
            uniqueParts(rig, part.getAsJsonArray("children"), errors);
        }
    }

    private static boolean exists(String path) {
        return res(path) != null;
    }

    private static List<java.nio.file.Path> files(String dir, String ext) {
        java.nio.file.Path root = res(dir);
        if (root == null) return List.of();
        try (var walk = java.nio.file.Files.walk(root)) {
            return walk.filter(p -> p.toString().endsWith(ext)).toList();
        } catch (java.io.IOException e) {
            throw new RuntimeException(e);
        }
    }

    private static com.google.gson.JsonObject json(java.nio.file.Path path) {
        try {
            return com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(path)).getAsJsonObject();
        } catch (java.io.IOException e) {
            throw new RuntimeException(e);
        }
    }

    /** Recoge cada texto "mimod:..." bajo la clave dada (texturas, padres, modelos), a cualquier profundidad. */
    private static void collect(com.google.gson.JsonElement e, String key, String parentKey, java.util.Set<String> out) {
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
        List<String> errors = new java.util.ArrayList<>();
        String a = "assets/mimod/";
        com.google.gson.JsonObject lang = json(res(a + "lang/es_es.json"));
        java.util.function.Consumer<String> translated = key -> {
            if (!lang.has(key)) errors.add("falta traducción: " + key);
        };

        for (Item item : Registries.ITEM) {
            Identifier id = Registries.ITEM.getId(item);
            if (!id.getNamespace().equals(DragonRealmMod.MOD_ID)) continue;
            if (!exists(a + "models/item/" + id.getPath() + ".json")) errors.add("objeto sin modelo: " + id);
            translated.accept(item.getTranslationKey());
        }
        for (Block block : Registries.BLOCK) {
            Identifier id = Registries.BLOCK.getId(block);
            if (id.getNamespace().equals(DragonRealmMod.MOD_ID) && !exists(a + "blockstates/" + id.getPath() + ".json")) {
                errors.add("bloque sin blockstate: " + id);
            }
        }
        for (EntityType<?> type : Registries.ENTITY_TYPE) {
            Identifier id = Registries.ENTITY_TYPE.getId(type);
            if (!id.getNamespace().equals(DragonRealmMod.MOD_ID)) continue;
            translated.accept(type.getTranslationKey());
            String name = id.getPath();
            if (name.startsWith("mini_") || name.equals("abyssal_dragon") || name.equals("dragon_pet") || name.equals("void_guardian") || name.equals("seat") || name.equals("creature_part") || name.equals("village_guard")) continue; // renderizadores propios o vanilla
            java.nio.file.Path rig = res(a + "rigs/" + name + ".json");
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
            for (var variant : com.mimod.entity.DimensionVariant.values()) {
                String tex = "textures/entity/" + Registries.ENTITY_TYPE.getId(type).getPath() + "_" + variant.id() + ".png";
                if (!exists(a + tex)) errors.add("falta variante: " + tex);
            }
        }
        for (var ore : com.mimod.ore.CorruptedGolemEntity.ORES) {
            if (!exists(a + "textures/entity/corrupted_golem_" + ore.id + ".png")) errors.add("falta variante del gólem corrupto: " + ore.id);
        }
        for (var material : Registries.ARMOR_MATERIAL) {
            for (var layer : material.layers()) {
                Identifier tex = layer.getTexture(false);
                if (tex.getNamespace().equals(DragonRealmMod.MOD_ID) && !exists("assets/mimod/" + tex.getPath())) {
                    errors.add("armadura sin textura: " + tex);
                }
            }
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
                    && enchantment.description().getContent() instanceof net.minecraft.text.TranslatableTextContent t) translated.accept(t.getKey());
        }

        // Modelos y blockstates: cada textura, padre o modelo "mimod:..." existe.
        for (var model : files(a + "models", ".json")) {
            java.util.Set<String> textures = new java.util.TreeSet<>(), parents = new java.util.TreeSet<>();
            var root = json(model);
            if (root.has("textures")) root.getAsJsonObject("textures").entrySet().forEach(t -> collect(t.getValue(), t.getKey(), t.getKey(), textures));
            collect(root, "parent", "", parents);
            textures.forEach(t -> { if (!exists(a + "textures/" + t + ".png")) errors.add(model.getFileName() + ": falta textura " + t); });
            parents.forEach(p -> { if (!exists(a + "models/" + p + ".json")) errors.add(model.getFileName() + ": falta modelo padre " + p); });
        }
        for (var state : files(a + "blockstates", ".json")) {
            java.util.Set<String> models = new java.util.TreeSet<>();
            collect(json(state), "model", "", models);
            models.forEach(m -> { if (!exists(a + "models/" + m + ".json")) errors.add(state.getFileName() + ": falta modelo " + m); });
        }

        // Recetas y botines: un archivo que no carga (objeto mal escrito, formato viejo) no rompe la compilación.
        var server = ctx.getWorld().getServer();
        java.util.Set<Identifier> recipes = new java.util.HashSet<>();
        server.getRecipeManager().keys().forEach(recipes::add);
        for (var file : files("data/mimod/recipe", ".json")) {
            Identifier id = Identifier.of(DragonRealmMod.MOD_ID, file.getFileName().toString().replace(".json", ""));
            if (!recipes.contains(id)) errors.add("receta que no carga: " + id);
        }
        for (String ns : List.of(DragonRealmMod.MOD_ID, "minecraft")) {
            java.nio.file.Path root = res("data/" + ns + "/loot_table");
            for (var file : files("data/" + ns + "/loot_table", ".json")) {
                String path = root.relativize(file).toString().replace('\\', '/').replace(".json", "");
                var key = RegistryKey.of(RegistryKeys.LOOT_TABLE, Identifier.of(ns, path));
                if (server.getReloadableRegistries().getLootTable(key) == net.minecraft.loot.LootTable.EMPTY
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
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) ctx.setBlockState(x, 1, z, net.minecraft.block.Blocks.STONE);
        var player = survivalPlayer(ctx, 2.0);
        ctx.assertTrue(com.mimod.rpg.Classes.choose(player, com.mimod.rpg.Classes.PlayerClass.WARRIOR), "la primera clase es gratis");
        ctx.assertTrue(player.getMaxHealth() == 26F, "el guerrero tiene +3 corazones: " + player.getMaxHealth());
        ctx.assertFalse(com.mimod.rpg.Classes.use(player, 1), "la 2.ª habilidad está bloqueada a nivel 0");
        player.setExperienceLevel(30);
        ctx.assertTrue(com.mimod.rpg.Classes.use(player, 1), "grito de guerra");
        ctx.assertTrue(player.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.STRENGTH), "el grito da fuerza");
        ctx.assertFalse(com.mimod.rpg.Classes.use(player, 1), "en espera no se repite");
        ctx.assertTrue(com.mimod.rpg.Classes.remaining(player, 1) > 0, "queda tiempo de espera");
        var pig = ctx.spawnEntity(EntityType.PIG, 2, 2, 2);
        ctx.assertTrue(com.mimod.rpg.Classes.whirlwind(player) >= 1 && pig.getHealth() < pig.getMaxHealth(), "el torbellino golpea al cerdo");

        ctx.assertTrue(com.mimod.rpg.Classes.choose(player, com.mimod.rpg.Classes.PlayerClass.MAGE), "cambia a mago");
        ctx.assertTrue(player.experienceLevel == 30 - com.mimod.rpg.Classes.CHANGE_COST, "cambiar cuesta niveles");
        ctx.assertTrue(player.getMaxHealth() == 20F, "pierde la pasiva del guerrero");
        ctx.assertTrue(com.mimod.rpg.Classes.cooldown(com.mimod.rpg.Classes.PlayerClass.MAGE, 0) < com.mimod.rpg.Classes.COOLDOWN[0], "el mago espera menos");
        ctx.assertTrue(com.mimod.rpg.Classes.use(player, 1) && player.getAbsorptionAmount() > 0, "escudo arcano");

        ctx.assertTrue(com.mimod.rpg.Classes.choose(player, com.mimod.rpg.Classes.PlayerClass.ROGUE), "cambia a pícaro");
        ctx.assertTrue(com.mimod.rpg.Classes.use(player, 0) && player.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.INVISIBILITY), "sigilo vuelve invisible");
        ctx.assertTrue(com.mimod.rpg.Classes.smokeBomb(player) >= 1
                && pig.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.BLINDNESS), "la bomba de humo ciega");
        player.setExperienceLevel(2);
        ctx.assertFalse(com.mimod.rpg.Classes.choose(player, com.mimod.rpg.Classes.PlayerClass.ARCHER), "sin niveles no se cambia");
        ctx.assertTrue(com.mimod.rpg.Classes.get(player) == com.mimod.rpg.Classes.PlayerClass.ROGUE, "sigue siendo pícaro");
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void magicHasManaStaffsAndSpellBooks(TestContext ctx) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) ctx.setBlockState(x, 1, z, net.minecraft.block.Blocks.STONE);
        var player = survivalPlayer(ctx, 2.0);
        ItemStack staff = new ItemStack(com.mimod.magic.Magic.WOODEN_STAFF);
        player.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, staff);
        ctx.assertFalse(com.mimod.magic.Magic.cast(player, staff), "sin hechizos no se lanza nada");
        ItemStack book = new ItemStack(com.mimod.magic.Magic.BOOKS.get(com.mimod.magic.Magic.Spell.FROST_NOVA));
        book.use(ctx.getWorld(), player, net.minecraft.util.Hand.OFF_HAND);
        player.setStackInHand(net.minecraft.util.Hand.OFF_HAND, book);
        ctx.assertTrue(com.mimod.magic.Magic.learn(player, com.mimod.magic.Magic.Spell.HEAL), "aprende curar");
        ctx.assertFalse(com.mimod.magic.Magic.learn(player, com.mimod.magic.Magic.Spell.HEAL), "no aprende dos veces");
        ctx.assertTrue(com.mimod.magic.Magic.known(player).contains(com.mimod.magic.Magic.Spell.FROST_NOVA), "el libro enseña la nova");
        ctx.assertTrue(com.mimod.magic.Magic.selected(player) == com.mimod.magic.Magic.Spell.FROST_NOVA, "el primero queda elegido");
        ctx.assertTrue(com.mimod.magic.Magic.cycle(player) == com.mimod.magic.Magic.Spell.HEAL
                && com.mimod.magic.Magic.cycle(player) == com.mimod.magic.Magic.Spell.FROST_NOVA, "B pasa al siguiente");
        int max = com.mimod.magic.Magic.maxMana(player);
        ctx.assertTrue(com.mimod.magic.Magic.mana(player) == max && max >= 50, "empieza con el maná lleno: " + max);
        var pig = ctx.spawnEntity(EntityType.PIG, 2, 2, 2);
        ctx.assertTrue(com.mimod.magic.Magic.cast(player, staff), "lanza la nova");
        ctx.assertTrue(com.mimod.magic.Magic.mana(player) == max - com.mimod.magic.Magic.Spell.FROST_NOVA.cost, "gasta maná");
        ctx.assertTrue(pig.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.SLOWNESS) && pig.getHealth() < pig.getMaxHealth(), "la nova congela al cerdo");
        ctx.assertFalse(com.mimod.magic.Magic.cast(player, staff), "el báculo está en espera");
        com.mimod.magic.Magic.setMana(player, 0);
        player.getItemCooldownManager().remove(com.mimod.magic.Magic.WOODEN_STAFF);
        ctx.assertFalse(com.mimod.magic.Magic.cast(player, staff), "sin maná no se lanza");
        // más poder con mejor báculo y con el mago
        com.mimod.rpg.Classes.choose(player, com.mimod.rpg.Classes.PlayerClass.MAGE);
        ctx.assertTrue(com.mimod.magic.Magic.maxMana(player) == max + 50, "el mago tiene más maná");
        ctx.assertTrue(com.mimod.magic.Magic.DRAGON_STAFF.power > com.mimod.magic.Magic.WOODEN_STAFF.power
                && com.mimod.rpg.WeaponUpgrade.upgradable(new ItemStack(com.mimod.magic.Magic.DRAGON_STAFF)), "el báculo de dragón es mejor y se forja");
        player.setHealth(10F);
        com.mimod.magic.Magic.perform(player, com.mimod.magic.Magic.Spell.HEAL, 1F);
        ctx.assertTrue(player.getHealth() >= 16F, "curar devuelve vida");
        com.mimod.magic.Magic.perform(player, com.mimod.magic.Magic.Spell.STONE_WALL, 1F);
        ctx.assertTrue(com.mimod.magic.Magic.perform(player, com.mimod.magic.Magic.Spell.SHADOW_WOLVES, 1F) == 2, "invoca dos lobos");
        // grimorio: 5 rangos × 6 escuelas, un divino y con él solo un alto de otros elementos
        ctx.assertTrue(com.mimod.magic.Magic.Spell.values().length == 234, "234 hechizos");
        java.util.function.Function<com.mimod.magic.Magic.Spell[], String> check = list -> com.mimod.magic.Magic.problem(java.util.List.of(list));
        ctx.assertTrue(check.apply(new com.mimod.magic.Magic.Spell[]{com.mimod.magic.Magic.Spell.INFERNO, com.mimod.magic.Magic.Spell.METEOR,
                com.mimod.magic.Magic.Spell.BLIZZARD, com.mimod.magic.Magic.Spell.HEAL, com.mimod.magic.Magic.Spell.PUSH}) == null, "divino + 1 alto + bajos vale");
        ctx.assertTrue(check.apply(new com.mimod.magic.Magic.Spell[]{com.mimod.magic.Magic.Spell.INFERNO, com.mimod.magic.Magic.Spell.BLIZZARD,
                com.mimod.magic.Magic.Spell.CURSE}) != null, "dos altos de otros elementos no");
        ctx.assertTrue(check.apply(new com.mimod.magic.Magic.Spell[]{com.mimod.magic.Magic.Spell.INFERNO, com.mimod.magic.Magic.Spell.STORM}) != null, "rey de otro elemento no");
        ctx.assertTrue(check.apply(new com.mimod.magic.Magic.Spell[]{com.mimod.magic.Magic.Spell.INFERNO, com.mimod.magic.Magic.Spell.ECLIPSE}) != null, "dos divinos no");
        ctx.assertTrue(check.apply(new com.mimod.magic.Magic.Spell[]{com.mimod.magic.Magic.Spell.STORM, com.mimod.magic.Magic.Spell.ICE_PRISON,
                com.mimod.magic.Magic.Spell.BLIZZARD}) != null, "con reyes no entra un alto");
        ctx.assertTrue(check.apply(new com.mimod.magic.Magic.Spell[]{com.mimod.magic.Magic.Spell.STORM, com.mimod.magic.Magic.Spell.ICE_PRISON,
                com.mimod.magic.Magic.Spell.METEOR, com.mimod.magic.Magic.Spell.FROST_NOVA, com.mimod.magic.Magic.Spell.HEAL}) == null, "3 reyes + medio/bajo vale");
        ctx.assertTrue(check.apply(new com.mimod.magic.Magic.Spell[]{com.mimod.magic.Magic.Spell.STORM, com.mimod.magic.Magic.Spell.ICE_PRISON,
                com.mimod.magic.Magic.Spell.METEOR, com.mimod.magic.Magic.Spell.SANCTUARY}) != null, "4 reyes no");
        com.mimod.magic.Magic.learn(player, com.mimod.magic.Magic.Spell.ECLIPSE);
        com.mimod.magic.Magic.learn(player, com.mimod.magic.Magic.Spell.ICE_PRISON);
        ctx.assertTrue(com.mimod.magic.Magic.equipped(player).contains(com.mimod.magic.Magic.Spell.ECLIPSE)
                && !com.mimod.magic.Magic.equipped(player).contains(com.mimod.magic.Magic.Spell.ICE_PRISON), "con el eclipse no entra un rey de hielo");
        ctx.assertTrue(com.mimod.magic.Magic.equip(player, com.mimod.magic.Magic.Spell.ECLIPSE, false)
                && com.mimod.magic.Magic.equip(player, com.mimod.magic.Magic.Spell.ICE_PRISON, true), "quitando el divino sí entra");
        int[] perTier = new int[5];
        for (var sp : com.mimod.magic.Magic.Spell.values()) if (sp.school == com.mimod.magic.Magic.School.FIRE) perTier[sp.tier.ordinal()]++;
        ctx.assertTrue(java.util.Arrays.equals(perTier, new int[]{15, 9, 7, 5, 3}), "por elemento: 15 bajos, 9 medios, 7 altos, 5 reyes, 3 divinos: " + java.util.Arrays.toString(perTier));
        var storm = com.mimod.magic.Magic.Spell.STORM;
        var judgment = com.mimod.magic.Magic.Spell.valueOf("LIGHTNING_JUDGMENT");
        var dominion = com.mimod.magic.Magic.Spell.valueOf("LIGHTNING_DOMINION");
        ctx.assertTrue(check.apply(new com.mimod.magic.Magic.Spell[]{storm, judgment, dominion}) != null, "3 reyes del mismo elemento no");
        ctx.assertTrue(check.apply(new com.mimod.magic.Magic.Spell[]{storm, judgment, com.mimod.magic.Magic.Spell.METEOR}) == null, "2 del mismo + 1 de otro sí");
        com.mimod.magic.Magic.perform(player, com.mimod.magic.Magic.Spell.valueOf("FIRE_AVATAR"), 1F);
        ctx.assertTrue(player.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.FIRE_RESISTANCE), "avatar de fuego da resistencia al fuego");
        com.mimod.magic.Magic.perform(player, com.mimod.magic.Magic.Spell.STONE_SKIN, 1F);
        ctx.assertTrue(player.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.RESISTANCE), "piel de piedra da resistencia");
        removePlayer(ctx, player);
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void dimensionEventsAndGreatWorm(TestContext ctx) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) ctx.setBlockState(x, 1, z, net.minecraft.block.Blocks.STONE);
        var player = survivalPlayer(ctx, 2.0);
        var world = ctx.getWorld();
        // cada dimensión del mod (y Nether/End) tiene eventos
        for (String dim : java.util.List.of("overworld", "the_nether", "the_end", "void_lands", "dragon_realm", "sculk_abyss", "sky_realm", "sea_abyss"))
            ctx.assertFalse(com.mimod.world.DimensionEvents.Event.of(dim).isEmpty(), "sin eventos en " + dim);
        ctx.assertTrue(com.mimod.world.DimensionEvents.spawnHorde(world, player, com.mimod.world.DimensionEvents.Event.SOUL_HUNT, 3, 6) == 3, "la horda saca criaturas");
        int drops = 0;
        for (int i = 0; i < 20; i++) drops += com.mimod.world.DimensionEvents.tickPlayer(world, player, com.mimod.world.DimensionEvents.Event.STARFALL);
        ctx.assertTrue(drops > 0 && player.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.SLOW_FALLING), "la lluvia de estrellas trae objetos");
        player.getInventory().clear();
        com.mimod.world.DimensionEvents.start(world, com.mimod.world.DimensionEvents.Event.CRYSTAL_RAIN);
        ctx.assertTrue(com.mimod.world.DimensionEvents.active(world) == com.mimod.world.DimensionEvents.Event.CRYSTAL_RAIN, "evento activo");
        com.mimod.world.DimensionEvents.credit(player);
        com.mimod.world.DimensionEvents.stop(world);
        ctx.assertTrue(com.mimod.world.DimensionEvents.active(world) == null && !player.getInventory().isEmpty(), "al acabar da botín a quien luchó");
        // gusano colosal
        var worm = com.mimod.world.DimensionEvents.spawnWorm(world, player);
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
    private static ItemStack runMachine(TestContext ctx, com.mimod.machine.Processing.Process process, ItemStack input, ItemStack gas, int upgrades) {
        BlockPos rel = new BlockPos(1 + process.ordinal(), 1, 1);
        ctx.setBlockState(rel, com.mimod.machine.Processing.BLOCKS.get(process).getDefaultState());
        BlockPos pos = ctx.getAbsolutePos(rel);
        var be = (com.mimod.machine.Processing.MachineEntity) ctx.getWorld().getBlockEntity(pos);
        be.setStack(com.mimod.machine.Processing.MachineEntity.INPUT, input);
        be.setStack(com.mimod.machine.Processing.MachineEntity.FUEL, new ItemStack(net.minecraft.item.Items.COAL, 8));
        be.setStack(com.mimod.machine.Processing.MachineEntity.GAS, gas);
        if (upgrades > 0) be.setStack(com.mimod.machine.Processing.MachineEntity.UPGRADE, new ItemStack(com.mimod.machine.Processing.SPEED_UPGRADE, upgrades));
        for (int i = 0; i < 1000; i++)
            com.mimod.machine.Processing.MachineEntity.tick(ctx.getWorld(), pos, ctx.getWorld().getBlockState(pos), be);
        return be.getStack(com.mimod.machine.Processing.MachineEntity.OUTPUT);
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void oreProcessingMachinesMultiplyOres(TestContext ctx) {
        var iron = com.mimod.machine.Processing.Metal.IRON;
        ItemStack two = runMachine(ctx, com.mimod.machine.Processing.Process.ENRICHMENT, new ItemStack(net.minecraft.item.Items.RAW_IRON, 1), ItemStack.EMPTY, 0);
        ctx.assertTrue(two.isOf(com.mimod.machine.Processing.DUST.get(iron)) && two.getCount() == 2, "enriquecer: 1 mena = 2 polvos, salió " + two);
        ItemStack none = runMachine(ctx, com.mimod.machine.Processing.Process.PURIFICATION, new ItemStack(net.minecraft.item.Items.RAW_IRON, 1), ItemStack.EMPTY, 0);
        ctx.assertTrue(none.isEmpty(), "sin oxígeno el purificador no funciona");
        ItemStack three = runMachine(ctx, com.mimod.machine.Processing.Process.PURIFICATION, new ItemStack(net.minecraft.item.Items.RAW_IRON, 1),
                new ItemStack(com.mimod.machine.Processing.OXYGEN_CAPSULE), 0);
        ctx.assertTrue(three.isOf(com.mimod.machine.Processing.CLUMP.get(iron)) && three.getCount() == 3, "purificar: 3 grumos, salió " + three);
        ItemStack four = runMachine(ctx, com.mimod.machine.Processing.Process.INJECTION, new ItemStack(net.minecraft.item.Items.RAW_GOLD, 1),
                new ItemStack(com.mimod.machine.Processing.ACID_VIAL), 0);
        ctx.assertTrue(four.isOf(com.mimod.machine.Processing.SHARD.get(com.mimod.machine.Processing.Metal.GOLD)) && four.getCount() == 4, "inyectar: 4 esquirlas, salió " + four);
        ItemStack dirty = runMachine(ctx, com.mimod.machine.Processing.Process.CRUSHING, new ItemStack(com.mimod.machine.Processing.CLUMP.get(iron), 3), ItemStack.EMPTY, 2);
        ctx.assertTrue(dirty.isOf(com.mimod.machine.Processing.DIRTY_DUST.get(iron)) && dirty.getCount() == 3, "triturar grumos: polvo sucio, salió " + dirty);
        ctx.assertTrue(com.mimod.machine.Processing.Process.ENRICHMENT.result(com.mimod.machine.Processing.DIRTY_DUST.get(iron).asItem())
                .isOf(com.mimod.machine.Processing.DUST.get(iron)), "el polvo sucio se enriquece");
        var be = (com.mimod.machine.Processing.MachineEntity) ctx.getWorld().getBlockEntity(ctx.getAbsolutePos(new BlockPos(1 + com.mimod.machine.Processing.Process.CRUSHING.ordinal(), 1, 1)));
        ctx.assertTrue(be.processTime() == com.mimod.machine.Processing.BASE_TIME / 3, "2 mejoras = 3 veces más rápido");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void strangeCavesHaveBiomesResourcesAndMount(TestContext ctx) {
        ServerWorld world = ctx.getWorld();
        var biomes = world.getRegistryManager().get(RegistryKeys.BIOME);
        var placed = new java.util.HashSet<net.minecraft.registry.RegistryKey<net.minecraft.world.biome.Biome>>();
        world.getRegistryManager().get(RegistryKeys.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST).get(net.minecraft.world.biome.source.MultiNoiseBiomeSourceParameterLists.OVERWORLD)
                .getEntries().getEntries().forEach(p -> placed.add(p.getSecond().getKey().orElseThrow()));
        for (var cave : com.mimod.world.StrangeCaves.ALL) {
            ctx.assertTrue(biomes.contains(cave) && placed.contains(cave), "No se genera " + cave.getValue());
            ctx.assertTrue(biomes.getEntry(cave).orElseThrow().isIn(net.minecraft.registry.tag.BiomeTags.IS_OVERWORLD), "Falta la etiqueta de " + cave.getValue());
        }
        // Un ciclo en el orden de los rasgos cerraría el juego al generar el mundo
        net.minecraft.world.gen.feature.util.PlacedFeatureIndexer.collectIndexedFeatures(List.copyOf(placed),
                key -> biomes.getEntry(key).orElseThrow().value().getGenerationSettings().getFeatures(), false);
        for (BlockPos p : BlockPos.iterate(0, 1, 0, 6, 6, 6)) ctx.setBlockState(p, p.getY() == 1 ? net.minecraft.block.Blocks.STONE : net.minecraft.block.Blocks.AIR);
        var config = new com.mimod.world.StrangeCaves.PatchConfig(com.mimod.world.StrangeCaves.TOXIC_ROCK.getDefaultState(),
                com.mimod.world.StrangeCaves.TOXIC_ORE.getDefaultState(), List.of());
        int changed = com.mimod.world.StrangeCaves.patch(world, ctx.getAbsolutePos(new BlockPos(3, 2, 3)), world.getRandom(), config, 3);
        ctx.assertTrue(changed >= 9, "La cueva no cambia la piedra: " + changed);
        var pig = ctx.spawnEntity(EntityType.PIG, 3, 2, 3);
        BlockPos floor = ctx.getAbsolutePos(new BlockPos(3, 1, 3));
        com.mimod.world.StrangeCaves.TOXIC_ROCK.onSteppedOn(world, floor, com.mimod.world.StrangeCaves.TOXIC_ROCK.getDefaultState(), pig);
        ctx.assertTrue(pig.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.POISON), "La roca tóxica no envenena");
        pig.discard();
        var player = ctx.createMockPlayer(net.minecraft.world.GameMode.SURVIVAL);
        player.refreshPositionAndAngles(ctx.getAbsolute(new net.minecraft.util.math.Vec3d(1.5, 2, 3.5)), 0, 0);
        var item = ctx.spawnItem(net.minecraft.item.Items.IRON_INGOT, 5.5F, 2, 3.5F);
        com.mimod.world.StrangeCaves.pulse(world, player, false);
        ctx.assertTrue(item.getVelocity().x < 0, "El guantelete no atrae");
        com.mimod.world.StrangeCaves.pulse(world, player, true);
        ctx.assertTrue(item.getVelocity().x > 0, "El guantelete no empuja");
        item.discard();
        var raptor = ctx.spawnEntity(com.mimod.entity.Mounts.RAPTOR, new BlockPos(3, 2, 3));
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
        var grape = com.mimod.farm.Winery.TrellisBlock.GRAPE;
        var age = com.mimod.farm.Winery.TrellisBlock.AGE;
        var player = ctx.createMockPlayer(net.minecraft.world.GameMode.SURVIVAL);
        try {
            world.setBlockState(dirt, Blocks.DIRT.getDefaultState());
            world.setBlockState(low, com.mimod.farm.Winery.TRELLIS.getDefaultState());
            world.setBlockState(high, com.mimod.farm.Winery.TRELLIS.getDefaultState());
            var grapes = new ItemStack(com.mimod.farm.Winery.RED_GRAPES, 2);
            player.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, grapes);
            for (BlockPos p : List.of(high, low)) world.getBlockState(p).onUseWithItem(grapes, world, player, net.minecraft.util.Hand.MAIN_HAND,
                    new net.minecraft.util.hit.BlockHitResult(p.toCenterPos(), Direction.NORTH, p, false));
            ctx.assertTrue(grapes.getCount() == 1 && world.getBlockState(high).get(grape) == com.mimod.farm.Winery.Grape.NONE
                    && world.getBlockState(low).get(grape) == com.mimod.farm.Winery.Grape.RED, "La vid solo se planta sobre tierra");
            ctx.assertTrue(!com.mimod.farm.Winery.TrellisBlock.advance(world.getBlockState(low), world, low, com.mimod.world.Seasons.Season.WINTER), "La vid crece en invierno");
            for (int i = 0; i < 4; i++) com.mimod.farm.Winery.TrellisBlock.advance(world.getBlockState(low), world, low, com.mimod.world.Seasons.Season.SPRING);
            ctx.assertTrue(world.getBlockState(low).get(age) == 2, "Las uvas maduran en primavera");
            ctx.assertTrue(world.getBlockState(high).get(grape) == com.mimod.farm.Winery.Grape.RED, "La vid no trepa");
            com.mimod.farm.Winery.TrellisBlock.advance(world.getBlockState(low), world, low, com.mimod.world.Seasons.Season.SUMMER);
            ctx.assertTrue(world.getBlockState(low).get(age) == 3, "Las uvas no maduran en verano");
            com.mimod.world.Seasons.skipTo(world, com.mimod.world.Seasons.Season.AUTUMN);
            ctx.assertTrue(com.mimod.farm.Winery.TrellisBlock.pick(world, low, world.getBlockState(low)) >= 4 && world.getBlockState(low).get(age) == 1, "Vendimia de otoño");

            world.setBlockState(cask, com.mimod.farm.Winery.BARREL.getDefaultState());
            world.setBlockState(cask.up(), Blocks.STONE.getDefaultState());
            var barrel = (com.mimod.farm.Winery.BarrelEntity) world.getBlockEntity(cask);
            ctx.assertTrue(!barrel.add(Items.SUGAR) && !barrel.add(Items.DIAMOND), "El barril acepta lo que no debe");
            for (int i = 0; i < 4; i++) ctx.assertTrue(barrel.add(com.mimod.farm.Winery.RED_GRAPES), "No entra la uva " + i);
            ctx.assertTrue(!barrel.add(com.mimod.farm.Winery.RED_GRAPES) && barrel.add(Items.SUGAR) && barrel.sealed()
                    && world.getBlockState(cask).get(com.mimod.farm.Winery.BarrelBlock.SEALED) && barrel.speed >= 1.25F, "El barril no se cierra: " + barrel.speed);
            ctx.assertTrue(barrel.pour().isEmpty(), "Sale vino sin fermentar");
            barrel.speed = 1F;
            world.setTimeOfDay(barrel.sealedAt + 7 * 24000L);
            var copy = new com.mimod.farm.Winery.BarrelEntity(cask, world.getBlockState(cask));
            copy.read(barrel.createNbt(world.getRegistryManager()), world.getRegistryManager());
            ctx.assertTrue(copy.brew == barrel.brew && copy.servings == 4 && copy.sealedAt == barrel.sealedAt, "El barril no se guarda");
            ItemStack wine = barrel.pour();
            ctx.assertTrue(wine.isOf(com.mimod.farm.Winery.Brew.RED_WINE.drink) && wine.getOrDefault(com.mimod.farm.Winery.VINTAGE, 0) == 2, "A los 7 días no es reserva");
            for (int i = 0; i < 3; i++) ctx.assertTrue(!barrel.pour().isEmpty(), "Faltan botellas");
            ctx.assertTrue(!barrel.sealed() && barrel.pour().isEmpty() && !world.getBlockState(cask).get(com.mimod.farm.Winery.BarrelBlock.SEALED), "El barril no se vacía");
            for (int i = 1; i <= 4; i++) {
                ItemStack rest = wine.copy().finishUsing(world, player);
                ctx.assertTrue(rest.isOf(Items.GLASS_BOTTLE), "No devuelve la botella");
                ctx.assertTrue(player.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.NAUSEA) == (i > com.mimod.farm.Winery.LIMIT), "Mareo en la copa " + i);
            }
            ctx.assertTrue(player.getStatusEffect(net.minecraft.entity.effect.StatusEffects.STRENGTH).getAmplifier() == 1, "La reserva no da fuerza II");
            for (var brew : com.mimod.farm.Winery.Brew.values()) ctx.assertTrue(com.mimod.farm.Winery.Brew.of(brew.base()) == brew, "Ingrediente repetido: " + brew);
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
        var center = ctx.getAbsolute(new net.minecraft.util.math.Vec3d(4, 4, 3));
        for (var kind : com.mimod.entity.Vessels.Kind.values()) {
            var vessel = com.mimod.entity.Vessels.TYPES.get(kind).create(world);
            ctx.assertTrue(vessel.kind() == kind && vessel.size() == kind.cols * kind.rows && vessel.hasNoGravity() == kind.flies, "Nave mal creada: " + kind);
            for (int i = 0; i < kind.seats; i++) ctx.assertTrue(EntityType.PIG.create(world).startRiding(vessel, true), "Falta sitio en " + kind);
            ctx.assertTrue(!EntityType.PIG.create(world).startRiding(vessel), "Cabe de más en " + kind);
            vessel.removeAllPassengers();
        }
        var sloop = com.mimod.entity.Vessels.ITEMS.get(com.mimod.entity.Vessels.Kind.SLOOP).place(world, center, 0);
        ctx.assertTrue(sloop != null, "La balandra no cabe");
        for (int i = 0; i < 80; i++) sloop.drive(0, 0, 0, false);
        ctx.assertTrue(Math.abs(surface - sloop.getY() - 0.5) < 0.25, "La balandra no flota: " + (surface - sloop.getY()));
        double z = sloop.getZ();
        for (int i = 0; i < 8; i++) sloop.drive(1, 0, 0, true);
        ctx.assertTrue(sloop.getZ() > z + 0.4, "La balandra no avanza: " + (sloop.getZ() - z));
        sloop.drive(0, 1, 0, true);
        ctx.assertTrue(sloop.getYaw() < 0, "A no gira a la izquierda");

        var player = ctx.createMockPlayer(net.minecraft.world.GameMode.SURVIVAL);
        player.refreshPositionAndAngles(sloop.getX(), sloop.getY() + 1, sloop.getZ(), 0, 0);
        var pig = ctx.spawnEntity(EntityType.PIG, 4, 4, 3);
        pig.attachLeash(player, true);
        sloop.interact(player, net.minecraft.util.Hand.MAIN_HAND);
        ctx.assertTrue(pig.getVehicle() == sloop && !pig.isLeashed() && sloop.getControllingPassenger() == null, "El cerdo no subió");
        sloop.interact(player, net.minecraft.util.Hand.MAIN_HAND);
        ctx.assertTrue(player.getVehicle() == sloop && sloop.getControllingPassenger() == player, "El jugador no lleva el timón");
        player.stopRiding();
        pig.discard();

        sloop.setStack(53, new ItemStack(Items.DIAMOND, 5));
        var menu = sloop.createMenu(1, player.getInventory(), player);
        ctx.assertTrue(menu.slots.size() == 54 + 36 && menu.getSlot(53).getStack().isOf(Items.DIAMOND), "La bodega no se abre bien");
        var nbt = new net.minecraft.nbt.NbtCompound();
        sloop.writeNbt(nbt);
        var copy = com.mimod.entity.Vessels.TYPES.get(com.mimod.entity.Vessels.Kind.SLOOP).create(world);
        copy.readNbt(nbt);
        ctx.assertTrue(copy.getStack(53).getCount() == 5, "La bodega no se guarda");
        for (int i = 0; i < 20 && !sloop.isRemoved(); i++) sloop.damage(world.getDamageSources().playerAttack(player), 4);
        var drops = world.getEntitiesByClass(net.minecraft.entity.ItemEntity.class, new net.minecraft.util.math.Box(BlockPos.ofFloored(center)).expand(6), e -> true);
        int diamonds = drops.stream().filter(e -> e.getStack().isOf(Items.DIAMOND)).mapToInt(e -> e.getStack().getCount()).sum();
        ctx.assertTrue(sloop.isRemoved() && diamonds == 5 && drops.stream().anyMatch(e -> e.getStack().isOf(com.mimod.entity.Vessels.ITEMS.get(com.mimod.entity.Vessels.Kind.SLOOP))),
                "Al romperla no cae todo: " + diamonds);
        drops.forEach(net.minecraft.entity.Entity::discard);

        var gyro = com.mimod.entity.Vessels.ITEMS.get(com.mimod.entity.Vessels.Kind.GYROCOPTER).place(world, center, 0);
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
}
