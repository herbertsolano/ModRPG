package com.mimod.world;

import com.mimod.DragonRealmMod;
import com.mimod.entity.ModEntities;
import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.Optional;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.Blocks;
import net.minecraft.block.MapColor;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LodestoneTrackerComponent;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.LootableInventory;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.loot.LootTable;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.predicate.entity.EntityPredicates;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.GlobalPos;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.Structure;

/**
 * Mazmorras: el núcleo del centro lanza 3 oleadas al acercarse un jugador; al vencer la última se vuelve
 * un cofre con botín. Si todos se alejan, se reinicia. También registra la brújula del explorador.
 */
public final class Dungeons {
    private Dungeons() {}

    public static final TagKey<Structure> EXPLORABLE = TagKey.of(RegistryKeys.STRUCTURE, id("explorable"));
    public static final RegistryKey<LootTable> LOOT = RegistryKey.of(RegistryKeys.LOOT_TABLE, id("chests/dungeon"));

    /** Oleadas: cada lista son los monstruos que aparecen a la vez. */
    public static final List<List<EntityType<? extends MobEntity>>> WAVES = List.of(
            List.of(EntityType.ZOMBIE, EntityType.ZOMBIE, EntityType.ZOMBIE, EntityType.SKELETON, EntityType.SKELETON),
            List.of(EntityType.SPIDER, EntityType.SPIDER, ModEntities.MINI_SKELETON, ModEntities.MINI_SKELETON, ModEntities.MINI_CREEPER),
            List.of(ModEntities.CYCLOPS, EntityType.ZOMBIE, EntityType.ZOMBIE, EntityType.WITCH),
            List.of(EntityType.VINDICATOR, EntityType.VINDICATOR, EntityType.SKELETON, EntityType.SKELETON, ModEntities.MINI_ENDERMAN),
            List.of(ModEntities.CYCLOPS, EntityType.WITHER_SKELETON, EntityType.WITHER_SKELETON, EntityType.BLAZE, EntityType.EVOKER));
    /** Oleadas de la mazmorra: las 5 de arriba y la sexta, un jefe al azar debilitado. */
    public static final int TOTAL_WAVES = WAVES.size() + 1;
    private static final int[][] SPOTS = {{5, 5}, {-5, 5}, {5, -5}, {-5, -5}, {0, 5}, {0, -5}, {5, 0}, {-5, 0}};

    public static final CoreBlock CORE = Registry.register(Registries.BLOCK, id("dungeon_core"), new CoreBlock(coreSettings(),
            WAVES, ModEntities.BOSSES, true, LOOT));
    public static final Item CORE_ITEM = Registry.register(Registries.ITEM, id("dungeon_core"), new BlockItem(CORE, new Item.Settings()));
    /** Altar del Archimago (lo alto de la Torre del mago): al acercarte aparece el jefe; vencido, se vuelve un cofre. */
    public static final CoreBlock MAGE_ALTAR = Registry.register(Registries.BLOCK, id("mage_altar"), new CoreBlock(coreSettings(),
            List.of(), List.of(ModEntities.ARCHMAGE), false, RegistryKey.of(RegistryKeys.LOOT_TABLE, id("chests/mage_altar"))));
    public static final Item MAGE_ALTAR_ITEM = Registry.register(Registries.ITEM, id("mage_altar"), new BlockItem(MAGE_ALTAR, new Item.Settings()));
    /** Trono del Rey Piglin (lo alto del bastión real). */
    public static final CoreBlock PIGLIN_THRONE = Registry.register(Registries.BLOCK, id("piglin_throne"), new CoreBlock(coreSettings(),
            List.of(), List.of(com.mimod.nether.NetherMobs.PIGLIN_KING), false, RegistryKey.of(RegistryKeys.LOOT_TABLE, id("chests/piglin_throne"))));
    public static final Item PIGLIN_THRONE_ITEM = Registry.register(Registries.ITEM, id("piglin_throne"), new BlockItem(PIGLIN_THRONE, new Item.Settings()));
    /** Corazón de la geoda gigante: despierta al gólem de cristal. */
    public static final CoreBlock CRYSTAL_HEART = Registry.register(Registries.BLOCK, id("crystal_heart"), new CoreBlock(coreSettings(),
            List.of(), List.of(com.mimod.adventure.AdventureMobs.CRYSTAL_GOLEM), false, RegistryKey.of(RegistryKeys.LOOT_TABLE, id("chests/crystal_geode"))));
    public static final Item CRYSTAL_HEART_ITEM = Registry.register(Registries.ITEM, id("crystal_heart"), new BlockItem(CRYSTAL_HEART, new Item.Settings()));
    /** Núcleo de la arena de gladiadores: 5 oleadas cada vez más duras (sin jefe); al vencerlas, cofre de premio. */
    public static final List<List<EntityType<? extends MobEntity>>> ARENA_WAVES = List.of(
            List.of(EntityType.ZOMBIE, EntityType.ZOMBIE, EntityType.ZOMBIE, EntityType.HUSK, EntityType.HUSK),
            List.of(EntityType.SKELETON, EntityType.SKELETON, EntityType.STRAY, EntityType.STRAY, EntityType.SPIDER),
            List.of(EntityType.VINDICATOR, EntityType.VINDICATOR, EntityType.PILLAGER, EntityType.PILLAGER, EntityType.WITCH),
            List.of(ModEntities.CYCLOPS, EntityType.ZOMBIE, EntityType.ZOMBIE, EntityType.SKELETON, EntityType.SKELETON),
            List.of(EntityType.RAVAGER, EntityType.VINDICATOR, EntityType.VINDICATOR, EntityType.EVOKER));
    public static final CoreBlock ARENA_CORE = Registry.register(Registries.BLOCK, id("arena_core"), new CoreBlock(coreSettings(),
            ARENA_WAVES, List.of(), false, RegistryKey.of(RegistryKeys.LOOT_TABLE, id("chests/gladiator_arena"))));
    public static final Item ARENA_CORE_ITEM = Registry.register(Registries.ITEM, id("arena_core"), new BlockItem(ARENA_CORE, new Item.Settings()));
    /** Trono del templo del Abismo Marino: 3 oleadas de criaturas del abismo y el leviatán como jefe. */
    public static final List<List<EntityType<? extends MobEntity>>> ABYSS_TEMPLE_WAVES = abyssWaves();
    public static final CoreBlock ABYSS_THRONE = Registry.register(Registries.BLOCK, id("abyss_throne"), new CoreBlock(coreSettings(),
            ABYSS_TEMPLE_WAVES, List.of(ModEntities.LEVIATHAN), false, RegistryKey.of(RegistryKeys.LOOT_TABLE, id("chests/abyss_temple"))));
    public static final Item ABYSS_THRONE_ITEM = Registry.register(Registries.ITEM, id("abyss_throne"), new BlockItem(ABYSS_THRONE, new Item.Settings()));

    /** Tronos de los jefes nuevos de las dimensiones (adventure/RealmBosses): 3 oleadas de criaturas de su dimensión y el jefe. */
    public static final List<CoreBlock> REALM_THRONES = List.of(
            realmThrone("dragon_matriarch", "dragon_realm", com.mimod.adventure.RealmBosses.DRAGON_MATRIARCH, "matriarch_nest"),
            realmThrone("scale_herald", "dragon_realm", com.mimod.adventure.RealmBosses.SCALE_HERALD, "herald_bastion"),
            realmThrone("echo_guardian", "sculk_abyss", com.mimod.adventure.RealmBosses.ECHO_GUARDIAN, "echo_sanctum"),
            realmThrone("sculk_weaver", "sculk_abyss", com.mimod.adventure.RealmBosses.SCULK_WEAVER, "weaver_lair"),
            realmThrone("abyssal_kraken", "sea_abyss", com.mimod.adventure.RealmBosses.ABYSSAL_KRAKEN, "kraken_grotto"));

    private static CoreBlock realmThrone(String boss, String dimension, EntityType<? extends MobEntity> type, String structure) {
        List<? extends EntityType<? extends MobEntity>> m = com.mimod.entity.DimensionMobs.BY_DIMENSION.get(dimension);
        List<List<EntityType<? extends MobEntity>>> waves = List.of(List.of(m.get(0), m.get(0), m.get(1)),
                List.of(m.get(1), m.get(1), m.get(0), m.get(2)), List.of(m.get(2), m.get(2), m.get(0), m.get(0), m.get(1)));
        CoreBlock block = Registry.register(Registries.BLOCK, id(boss + "_throne"), new CoreBlock(coreSettings(), waves, List.of(type), false,
                RegistryKey.of(RegistryKeys.LOOT_TABLE, id("chests/" + structure))));
        Registry.register(Registries.ITEM, id(boss + "_throne"), new BlockItem(block, new Item.Settings()));
        return block;
    }

    private static List<List<EntityType<? extends MobEntity>>> abyssWaves() {
        List<? extends EntityType<? extends MobEntity>> m = com.mimod.entity.DimensionMobs.BY_DIMENSION.get("sea_abyss");
        return List.of(List.of(m.get(2), m.get(2), m.get(0), EntityType.DROWNED), List.of(m.get(0), m.get(0), m.get(1), m.get(2)),
                List.of(m.get(1), m.get(1), m.get(0), m.get(0), EntityType.GUARDIAN));
    }
    public static final CoreBlock CASTLE_THRONE = Registry.register(Registries.BLOCK, id("castle_throne"), new GrandCastle.Throne(coreSettings()));
    public static final Item CASTLE_THRONE_ITEM = Registry.register(Registries.ITEM, id("castle_throne"), new BlockItem(CASTLE_THRONE, new Item.Settings()));
    public static final BlockEntityType<CoreEntity> CORE_ENTITY = Registry.register(Registries.BLOCK_ENTITY_TYPE, id("dungeon_core"),
            BlockEntityType.Builder.create(CoreEntity::new, CORE, MAGE_ALTAR, PIGLIN_THRONE, CRYSTAL_HEART, CASTLE_THRONE, BiomeTowers.ALTAR, ARENA_CORE, ABYSS_THRONE,
                    REALM_THRONES.get(0), REALM_THRONES.get(1), REALM_THRONES.get(2), REALM_THRONES.get(3), REALM_THRONES.get(4)).build());

    private static AbstractBlock.Settings coreSettings() {
        return AbstractBlock.Settings.create().mapColor(MapColor.BLACK).strength(-1F, 3600000F).sounds(BlockSoundGroup.STONE).luminance(s -> 7).dropsNothing();
    }
    public static final Item EXPLORER_COMPASS = Registry.register(Registries.ITEM, id("explorer_compass"),
            new ExplorerCompass(new Item.Settings().maxCount(1)));

    private static Identifier id(String path) {
        return Identifier.of(DragonRealmMod.MOD_ID, path);
    }

    /** Los monstruos de mazmorras y altares no se asfixian dentro de los bloques. */
    public static void init() {
        Guideposts.init();
        BiomePalette.init();
        Shapes.init();
        StrangeCaves.init();
        net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) ->
                !source.isOf(net.minecraft.entity.damage.DamageTypes.IN_WALL)
                        || entity.getCommandTags().stream().noneMatch(t -> t.startsWith("mimod_dungeon_")));
    }

    /**
     * Pone al jefe (ya con su tamaño final) en un hueco donde quepa, buscando en anillos alrededor del núcleo; si no hay
     * ninguno, rompe los bloques que lo aprisionan (nunca los irrompibles ni los que guardan cosas).
     */
    public static void fit(ServerWorld world, BlockPos core, MobEntity mob) {
        if (world.isSpaceEmpty(mob)) return;
        for (int r = 0; r <= 7; r++) {
            for (int dy = 0; dy <= 2; dy++) {
                for (int dx = -r; dx <= r; dx++) {
                    for (int dz = -r; dz <= r; dz++) {
                        if (Math.max(Math.abs(dx), Math.abs(dz)) != r || r == 0 && dy == 0) continue;
                        BlockPos at = core.add(dx, dy, dz);
                        if (world.getBlockState(at.down()).isAir()) continue;
                        mob.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, mob.getYaw(), 0F);
                        if (world.isSpaceEmpty(mob)) return;
                    }
                }
            }
        }
        mob.refreshPositionAndAngles(core.getX() + 0.5, core.getY() + 1, core.getZ() + 0.5, mob.getYaw(), 0F);
        for (BlockPos p : BlockPos.iterate(BlockPos.ofFloored(mob.getBoundingBox().minX, mob.getBoundingBox().minY, mob.getBoundingBox().minZ),
                BlockPos.ofFloored(mob.getBoundingBox().maxX, mob.getBoundingBox().maxY, mob.getBoundingBox().maxZ))) {
            BlockState state = world.getBlockState(p);
            if (!state.isAir() && state.getHardness(world, p) >= 0 && world.getBlockEntity(p) == null) world.breakBlock(p, false);
        }
    }

    public static class CoreBlock extends BlockWithEntity {
        final List<List<EntityType<? extends MobEntity>>> waves;
        final List<EntityType<? extends MobEntity>> bosses;
        final boolean weakenBoss;
        final RegistryKey<LootTable> loot;

        public CoreBlock(Settings settings, List<List<EntityType<? extends MobEntity>>> waves, List<EntityType<? extends MobEntity>> bosses,
                         boolean weakenBoss, RegistryKey<LootTable> loot) {
            super(settings);
            this.waves = waves;
            this.bosses = bosses;
            this.weakenBoss = weakenBoss;
            this.loot = loot;
        }

        /** Oleadas en total (las normales y la del jefe). */
        public int totalWaves() {
            return waveCount() + (bosses.isEmpty() ? 0 : 1);
        }

        /** Oleadas normales (sin la del jefe). */
        protected int waveCount() {
            return waves.size();
        }

        /** Monstruos de la oleada {@code number} (1..waves). */
        protected List<EntityType<? extends MobEntity>> wave(ServerWorld world, BlockPos pos, int number) {
            return waves.get(number - 1);
        }

        protected EntityType<? extends MobEntity> boss(ServerWorld world, BlockPos pos) {
            return bosses.get(world.random.nextInt(bosses.size()));
        }

        /** Ajusta al jefe recién aparecido (debilitarlo, subirlo de nivel…). */
        protected void prepareBoss(ServerWorld world, BlockPos pos, MobEntity boss) {
            if (weakenBoss) com.mimod.entity.BossBarSupport.weaken(boss);
        }

        protected RegistryKey<LootTable> loot(ServerWorld world, BlockPos pos) {
            return loot;
        }

        @Override
        protected MapCodec<? extends BlockWithEntity> getCodec() {
            return createCodec(settings -> new CoreBlock(settings, waves, bosses, weakenBoss, loot));
        }

        @Override
        protected BlockRenderType getRenderType(BlockState state) {
            return BlockRenderType.MODEL;
        }

        @Override
        public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
            return new CoreEntity(pos, state);
        }

        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
            return world.isClient ? null : validateTicker(type, CORE_ENTITY, CoreEntity::tick);
        }
    }

    public static class CoreEntity extends BlockEntity {
        /** 0: esperando; 1..n: oleada en curso. */
        private int wave;

        public CoreEntity(BlockPos pos, BlockState state) {
            super(CORE_ENTITY, pos, state);
        }

        public int wave() {
            return wave;
        }

        private String tag() {
            return "mimod_dungeon_" + pos.asLong();
        }

        /** Monstruos vivos de la oleada actual. */
        public List<MobEntity> alive(World world) {
            return Waves.alive(world, pos, 48, tag());
        }

        static void tick(World world, BlockPos pos, BlockState state, CoreEntity core) {
            if (world.getTime() % 10 != 0 || !(world instanceof ServerWorld server)) return;
            double x = pos.getX() + 0.5, y = pos.getY(), z = pos.getZ() + 0.5;
            if (core.wave == 0) {
                if (world.getClosestPlayer(x, y, z, 8, EntityPredicates.EXCEPT_CREATIVE_OR_SPECTATOR) != null) core.startWave(server, 1);
                return;
            }
            if (world.getClosestPlayer(x, y, z, 32, EntityPredicates.EXCEPT_CREATIVE_OR_SPECTATOR) == null) {
                core.alive(world).forEach(MobEntity::discard);
                core.wave = 0;
                core.markDirty();
            } else if (core.leash(world) >= 0 && core.alive(world).isEmpty()) {
                if (core.wave < core.block().totalWaves()) core.startWave(server, core.wave + 1);
                else core.finish(server);
            }
        }

        /** Los monstruos de la oleada no se alejan: quedan atados al núcleo y, si pasan de {@link #LEASH} bloques, vuelven. */
        public static final int LEASH = 14;

        public int leash(World world) {
            int pulled = 0;
            List<MobEntity> mobs = alive(world);
            for (int i = 0; i < mobs.size(); i++) {
                MobEntity mob = mobs.get(i);
                mob.setPositionTarget(pos, LEASH - 2);
                if (mob.squaredDistanceTo(pos.toCenterPos()) > LEASH * LEASH) {
                    int[] spot = SPOTS[i % SPOTS.length];
                    mob.requestTeleport(pos.getX() + spot[0] + 0.5, pos.getY(), pos.getZ() + spot[1] + 0.5);
                    mob.getNavigation().stop();
                    pulled++;
                }
            }
            return pulled;
        }

        private void startWave(ServerWorld world, int number) {
            wave = number;
            markDirty();
            CoreBlock block = block();
            boolean boss = number > block.waveCount();
            var types = boss ? List.<EntityType<? extends MobEntity>>of(block.boss(world, pos)) : scaled(block.wave(world, pos, number), MobProgression.tier(world));
            var spawned = Waves.spawn(world, types, i -> pos.add(SPOTS[i % SPOTS.length][0], 0, SPOTS[i % SPOTS.length][1]), tag());
            if (boss) spawned.forEach(mob -> {
                block.prepareBoss(world, pos, mob);
                fit(world, pos, mob);
            });
            world.playSound(null, pos, SoundEvents.EVENT_RAID_HORN.value(), SoundCategory.HOSTILE, 1.5F, 1F);
            tell(world, boss ? Text.translatable("dungeon.mimod.boss", spawned.isEmpty() ? types.get(0).getName() : spawned.get(0).getDisplayName()).formatted(Formatting.DARK_RED, Formatting.BOLD)
                    : Text.translatable("dungeon.mimod.wave", number, block.totalWaves()).formatted(Formatting.RED));
        }

        /** Por cada 2 niveles de dificultad del mundo, la oleada trae un monstruo más (repite los primeros). */
        public static List<EntityType<? extends MobEntity>> scaled(List<EntityType<? extends MobEntity>> wave, int tier) {
            if (wave.isEmpty() || tier < 2) return wave;
            var list = new java.util.ArrayList<>(wave);
            for (int i = 0; i < tier / 2; i++) list.add(wave.get(i % wave.size()));
            return list;
        }

        CoreBlock block() {
            return (CoreBlock) getCachedState().getBlock();
        }

        private void finish(ServerWorld world) {
            BlockPos at = pos;
            RegistryKey<LootTable> loot = block().loot(world, at);
            tell(world, Text.translatable("dungeon.mimod.cleared").formatted(Formatting.GOLD));
            world.setBlockState(at, Blocks.CHEST.getDefaultState());
            LootableInventory.setLootTable(world, world.random, at, loot);
            // Más premio con la dificultad del mundo: experiencia extra y cristales de refinado desde el nivel 2.
            int tier = MobProgression.tier(world);
            ExperienceOrbEntity.spawn(world, at.up().toCenterPos(), 60 + 30 * tier);
            if (tier >= 2) net.minecraft.util.ItemScatterer.spawn(world, at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5,
                    new ItemStack(com.mimod.item.ModItems.REFINING_CRYSTAL, tier / 2));
            world.playSound(null, at, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.PLAYERS, 1F, 1F);
        }

        private void tell(ServerWorld world, Text text) {
            for (PlayerEntity player : world.getPlayers(p -> p.squaredDistanceTo(pos.toCenterPos()) < 32 * 32)) player.sendMessage(text, false);
        }

        @Override
        protected void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
            super.writeNbt(nbt, registries);
            nbt.putInt("Wave", wave);
        }

        @Override
        protected void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
            super.readNbt(nbt, registries);
            wave = nbt.getInt("Wave");
        }
    }

    /** Apunta a la estructura del mod más cercana que aún no se haya buscado (cada uso busca una nueva). */
    /** Brújula del explorador: agachado elige el objetivo (cualquiera o una estructura de esta dimensión); en la mano muestra distancia y rumbo. */
    public static class ExplorerCompass extends Item {
        public ExplorerCompass(Settings settings) {
            super(settings);
        }

        @Override
        public boolean hasGlint(ItemStack stack) {
            return true;
        }

        private static NbtCompound data(ItemStack stack) {
            return stack.getOrDefault(DataComponentTypes.CUSTOM_DATA, net.minecraft.component.type.NbtComponent.DEFAULT).copyNbt();
        }

        public static String target(ItemStack stack) {
            return data(stack).getString("Target");
        }

        private static void put(ItemStack stack, String key, String value) {
            NbtCompound nbt = data(stack);
            nbt.putString(key, value);
            stack.set(DataComponentTypes.CUSTOM_DATA, net.minecraft.component.type.NbtComponent.of(nbt));
        }

        public static Text name(String id) {
            if (id.isEmpty()) return Text.translatable("item.mimod.explorer_compass.any");
            Identifier key = Identifier.of(id);
            return Text.translatableWithFallback("structure." + key.getNamespace() + "." + key.getPath(), key.getPath().replace('_', ' '));
        }

        /** Estructuras explorables que pueden aparecer en esta dimensión. */
        public static java.util.List<String> targets(ServerWorld world) {
            var biomes = world.getChunkManager().getChunkGenerator().getBiomeSource().getBiomes();
            var list = new java.util.ArrayList<String>();
            world.getRegistryManager().get(RegistryKeys.STRUCTURE).iterateEntries(EXPLORABLE).forEach(entry -> {
                if (entry.value().getValidBiomes().stream().anyMatch(biomes::contains))
                    entry.getKey().ifPresent(k -> list.add(k.getValue().toString()));
            });
            list.sort(null);
            return list;
        }

        /** Siguiente objetivo de la lista («cualquiera» primero). */
        public static String cycle(ServerWorld world, ItemStack stack) {
            var list = new java.util.ArrayList<String>();
            list.add("");
            list.addAll(targets(world));
            String next = list.get((list.indexOf(target(stack)) + 1) % list.size());
            put(stack, "Target", next);
            stack.remove(DataComponentTypes.LODESTONE_TRACKER);
            return next;
        }

        /** Busca el objetivo, apunta la brújula y devuelve la posición (o null). */
        public static BlockPos locate(ServerWorld world, ItemStack stack, BlockPos from) {
            var registry = world.getRegistryManager().get(RegistryKeys.STRUCTURE);
            String id = target(stack);
            net.minecraft.registry.entry.RegistryEntryList<Structure> wanted = id.isEmpty()
                ? registry.getEntryList(EXPLORABLE).map(l -> (net.minecraft.registry.entry.RegistryEntryList<Structure>) l).orElse(null)
                : registry.getEntry(Identifier.of(id)).map(e -> (net.minecraft.registry.entry.RegistryEntryList<Structure>) net.minecraft.registry.entry.RegistryEntryList.of(e)).orElse(null);
            if (wanted == null) return null;
            var found = world.getChunkManager().getChunkGenerator().locateStructure(world, wanted, from, 64, true);
            if (found == null) return null;
            stack.set(DataComponentTypes.LODESTONE_TRACKER, new LodestoneTrackerComponent(Optional.of(GlobalPos.create(world.getRegistryKey(), found.getFirst())), false));
            put(stack, "Found", found.getSecond().getKey().map(k -> k.getValue().toString()).orElse(""));
            return found.getFirst();
        }

        @Override
        public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
            ItemStack stack = user.getStackInHand(hand);
            if (world instanceof ServerWorld server) {
                if (user.isSneaking()) {
                    user.sendMessage(Text.translatable("item.mimod.explorer_compass.target", name(cycle(server, stack))).formatted(Formatting.GOLD), true);
                    return TypedActionResult.success(stack);
                }
                user.getItemCooldownManager().set(this, 60);
                BlockPos found = locate(server, stack, user.getBlockPos());
                if (found == null) {
                    user.sendMessage(Text.translatable("item.mimod.explorer_compass.none").formatted(Formatting.GRAY), true);
                } else {
                    int distance = (int) Math.sqrt(found.getSquaredDistance(user.getBlockPos().withY(found.getY())));
                    user.sendMessage(Text.translatable("item.mimod.explorer_compass.found", distance).formatted(Formatting.AQUA), true);
                }
            }
            return TypedActionResult.success(stack, world.isClient);
        }

        @Override
        public void inventoryTick(ItemStack stack, World world, net.minecraft.entity.Entity entity, int slot, boolean selected) {
            if (!(world instanceof ServerWorld) || !(entity instanceof PlayerEntity player) || world.getTime() % 20 != 0) return;
            if (!selected && player.getOffHandStack() != stack) return;
            var tracker = stack.get(DataComponentTypes.LODESTONE_TRACKER);
            if (tracker == null || tracker.target().isEmpty() || tracker.target().get().dimension() != world.getRegistryKey()) return;
            BlockPos to = tracker.target().get().pos();
            BlockPos from = player.getBlockPos();
            int distance = (int) Math.sqrt(to.getSquaredDistance(from.withY(to.getY())));
            Text what = name(data(stack).getString("Found"));
            player.sendMessage(distance <= 16
                ? Text.translatable("item.mimod.explorer_compass.arrived", what).formatted(Formatting.GREEN)
                : Text.translatable("item.mimod.explorer_compass.heading", what, distance,
                    Text.translatable("guidepost.mimod.dir." + Guideposts.direction(from, to))).formatted(Formatting.AQUA), true);
        }
    }
}
