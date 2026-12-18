package com.mimod.world;

import static net.minecraft.server.command.CommandManager.literal;

import com.mimod.DragonRealmMod;
import com.mimod.entity.DimensionMobs;
import com.mimod.item.BossFragments;
import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;

/**
 * Torre infinita: con el sello entras en una sala de la dimensión de mazmorras. Cada piso es una oleada más dura
 * (más monstruos y de más nivel); cada 5 pisos sale un jefe. Al limpiar un piso subes al siguiente; al morir o salir
 * se acaba la subida y se guarda tu récord.
 */
public final class EndlessTower {
    private EndlessTower() {
    }

    public static final int SIZE = 15, WALL = 6, BOSS_EVERY = 5;
    public static final String TAG = "mimod_tower";

    public static final AttachmentType<Integer> BEST = AttachmentRegistry.<Integer>builder().persistent(Codec.INT).copyOnDeath()
            .buildAndRegister(Identifier.of(DragonRealmMod.MOD_ID, "tower_best"));

    public static final Item SIGIL = Registry.register(Registries.ITEM, Identifier.of(DragonRealmMod.MOD_ID, "tower_sigil"),
            new SigilItem(new Item.Settings().maxCount(1).rarity(Rarity.EPIC)));

    /** Subida en curso de un jugador. */
    public static final class Run {
        public final BlockPos origin;
        public int floor;
        public final List<UUID> mobs = new ArrayList<>();

        Run(BlockPos origin) {
            this.origin = origin;
        }
    }

    public static final Map<UUID, Run> RUNS = new HashMap<>();

    public static boolean isBossFloor(int floor) {
        return floor % BOSS_EVERY == 0;
    }

    /** Monstruos del piso (sin contar el jefe): 3 al principio, uno más cada 2 pisos, hasta 12. */
    public static int mobCount(int floor) {
        return Math.min(12, 3 + (floor - 1) / 2);
    }

    /** Nivel de los monstruos del piso (ver {@link MobProgression#setLevel}). */
    public static int mobLevel(int floor) {
        return 1 + floor / 3;
    }

    private static final List<BlockState[]> PALETTES = List.of(
            new BlockState[]{Blocks.STONE_BRICKS.getDefaultState(), Blocks.CHISELED_STONE_BRICKS.getDefaultState()},
            new BlockState[]{Blocks.DEEPSLATE_TILES.getDefaultState(), Blocks.POLISHED_DEEPSLATE.getDefaultState()},
            new BlockState[]{Blocks.NETHER_BRICKS.getDefaultState(), Blocks.RED_NETHER_BRICKS.getDefaultState()},
            new BlockState[]{Blocks.PURPUR_BLOCK.getDefaultState(), Blocks.END_STONE_BRICKS.getDefaultState()},
            new BlockState[]{Blocks.PRISMARINE_BRICKS.getDefaultState(), Blocks.DARK_PRISMARINE.getDefaultState()},
            new BlockState[]{Blocks.POLISHED_BLACKSTONE_BRICKS.getDefaultState(), Blocks.GILDED_BLACKSTONE.getDefaultState()});

    /** Construye (o limpia) la sala del piso: suelo a cuadros, paredes, techo de cristal y luces. */
    public static void buildFloor(ServerWorld world, BlockPos origin, int floor) {
        BlockState[] palette = PALETTES.get((floor - 1) / BOSS_EVERY % PALETTES.size());
        for (int x = -1; x <= SIZE; x++) {
            for (int z = -1; z <= SIZE; z++) {
                boolean edge = x < 0 || z < 0 || x == SIZE || z == SIZE;
                world.setBlockState(origin.add(x, -1, z), (x + z) % 2 == 0 ? palette[0] : palette[1], Block.NOTIFY_LISTENERS);
                for (int y = 0; y < WALL; y++)
                    world.setBlockState(origin.add(x, y, z), edge ? (y == 2 && (x + z) % 4 == 0 ? Blocks.SEA_LANTERN.getDefaultState() : palette[0])
                            : Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
                world.setBlockState(origin.add(x, WALL, z), edge ? palette[0] : Blocks.GLASS.getDefaultState(), Block.NOTIFY_LISTENERS);
            }
        }
    }

    public static BlockPos center(BlockPos origin) {
        return origin.add(SIZE / 2, 0, SIZE / 2);
    }

    private static List<EntityType<?>> mobPool() {
        List<EntityType<?>> pool = new ArrayList<>(List.of(EntityType.ZOMBIE, EntityType.SKELETON, EntityType.SPIDER, EntityType.WITCH,
                EntityType.VINDICATOR, EntityType.PILLAGER, EntityType.BLAZE, EntityType.WITHER_SKELETON));
        DimensionMobs.BY_DIMENSION.values().forEach(pool::addAll);
        return pool;
    }

    private static List<EntityType<?>> bossPool() {
        List<EntityType<?>> pool = new ArrayList<>();
        for (String id : BossFragments.BOSSES) {
            if (id.equals("leviathan") || id.equals("abyssal_kraken")) continue; // necesitan agua
            Registries.ENTITY_TYPE.getOrEmpty(Identifier.of(DragonRealmMod.MOD_ID, id)).ifPresent(pool::add);
        }
        return pool;
    }

    /** Saca los monstruos del piso (y el jefe si toca) y devuelve los que aparecieron. */
    public static List<MobEntity> spawnFloor(ServerWorld world, BlockPos origin, int floor, Random random) {
        List<MobEntity> spawned = new ArrayList<>();
        List<EntityType<?>> pool = mobPool();
        int level = mobLevel(floor);
        for (int i = 0; i < mobCount(floor); i++) {
            BlockPos pos = origin.add(2 + random.nextInt(SIZE - 4), 0, 2 + random.nextInt(SIZE - 4));
            MobEntity mob = spawn(world, pool.get(random.nextInt(pool.size())), pos);
            if (mob == null) continue;
            MobProgression.setLevel(mob, level);
            spawned.add(mob);
        }
        if (isBossFloor(floor)) {
            List<EntityType<?>> bosses = bossPool();
            MobEntity boss = bosses.isEmpty() ? null : spawn(world, bosses.get(random.nextInt(bosses.size())), center(origin));
            if (boss != null) {
                MobProgression.setLevel(boss, 1 + floor / 10);
                spawned.add(boss);
            }
        }
        return spawned;
    }

    private static MobEntity spawn(ServerWorld world, EntityType<?> type, BlockPos pos) {
        Entity entity = type.create(world);
        if (!(entity instanceof MobEntity mob)) return null;
        mob.refreshPositionAndAngles(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, world.random.nextFloat() * 360F, 0);
        mob.initialize(world, world.getLocalDifficulty(pos), SpawnReason.EVENT, null);
        mob.setPersistent();
        mob.addCommandTag(TAG);
        world.spawnEntity(mob);
        return mob;
    }

    /** Empieza una subida: lleva al jugador a una sala nueva en la dimensión de mazmorras. */
    public static Run enter(ServerPlayerEntity player) {
        ServerWorld world = RandomDungeons.dungeonWorld(player.getServer());
        if (world == null || player.getWorld() == world) return null;
        player.setAttached(RandomDungeons.RETURN, new RandomDungeons.ReturnPoint(player.getWorld().getRegistryKey().getValue(), player.getBlockPos()));
        Random random = player.getRandom();
        BlockPos origin = new BlockPos((1 + random.nextInt(20000)) * 256 + 128, RandomDungeons.BASE_Y, (1 + random.nextInt(20000)) * 256 + 128);
        Run run = new Run(origin);
        RUNS.put(player.getUuid(), run);
        player.sendMessage(Text.translatable("tower.mimod.enter").formatted(Formatting.DARK_PURPLE, Formatting.BOLD), false);
        nextFloor(world, player, run);
        return run;
    }

    /** Sube al siguiente piso: rehace la sala, coloca al jugador en el centro y saca la oleada. */
    public static void nextFloor(ServerWorld world, ServerPlayerEntity player, Run run) {
        run.floor++;
        run.mobs.clear();
        buildFloor(world, run.origin, run.floor);
        BlockPos c = center(run.origin);
        if (player.getWorld() != world) player.teleport(world, c.getX() + 0.5, c.getY(), c.getZ() + 0.5, player.getYaw(), player.getPitch());
        else player.requestTeleport(c.getX() + 0.5, c.getY(), c.getZ() + 0.5);
        spawnFloor(world, run.origin, run.floor, world.random).forEach(m -> run.mobs.add(m.getUuid()));
        player.sendMessage(Text.translatable(isBossFloor(run.floor) ? "tower.mimod.boss_floor" : "tower.mimod.floor", run.floor)
                .formatted(isBossFloor(run.floor) ? Formatting.RED : Formatting.GOLD), true);
        world.playSound(null, c, SoundEvents.BLOCK_BELL_USE, SoundCategory.PLAYERS, 1F, 0.8F);
    }

    /** Premio por limpiar un piso: experiencia y esmeraldas; cada 5 pisos, también diamantes y un tesoro. */
    public static List<ItemStack> reward(int floor) {
        List<ItemStack> items = new ArrayList<>(List.of(new ItemStack(Items.EMERALD, Math.min(64, 2 + floor))));
        if (isBossFloor(floor)) {
            items.add(new ItemStack(Items.DIAMOND, Math.min(16, floor / BOSS_EVERY)));
            if (floor % 20 == 0) items.add(new ItemStack(Items.NETHERITE_SCRAP, floor / 20));
        }
        return items;
    }

    /** Apunta el récord si lo supera. Devuelve si fue récord. */
    public static boolean record(PlayerEntity player, int floor) {
        int best = player.getAttachedOrElse(BEST, 0);
        if (floor <= best) return false;
        player.setAttached(BEST, floor);
        return true;
    }

    /** Acaba la subida: el récord cuenta los pisos completados. */
    public static void finish(ServerPlayerEntity player, Run run, boolean leaveTower) {
        RUNS.remove(player.getUuid());
        int cleared = run.floor - 1;
        if (player.getWorld() instanceof ServerWorld world)
            for (UUID id : run.mobs) {
                Entity e = world.getEntity(id);
                if (e != null) e.discard();
            }
        boolean best = record(player, cleared);
        player.sendMessage(Text.translatable(best ? "tower.mimod.new_best" : "tower.mimod.end", cleared, player.getAttachedOrElse(BEST, 0))
                .formatted(best ? Formatting.GOLD : Formatting.GRAY), false);
        if (leaveTower) RandomDungeons.leave(player);
    }

    private static void tick(net.minecraft.server.MinecraftServer server) {
        if (server.getTicks() % 20 != 0 || RUNS.isEmpty()) return;
        ServerWorld world = RandomDungeons.dungeonWorld(server);
        for (var entry : List.copyOf(RUNS.entrySet())) {
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(entry.getKey());
            Run run = entry.getValue();
            if (player == null) {
                RUNS.remove(entry.getKey());
                continue;
            }
            if (player.isDead() || player.getWorld() != world) {
                finish(player, run, false);
                continue;
            }
            run.mobs.removeIf(id -> {
                Entity e = world.getEntity(id);
                return e == null || !e.isAlive();
            });
            if (!run.mobs.isEmpty()) continue;
            for (ItemStack stack : reward(run.floor)) player.getInventory().offerOrDrop(stack);
            player.addExperience(10 * run.floor);
            record(player, run.floor);
            nextFloor(world, player, run);
        }
    }

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(EndlessTower::tick);
        CommandRegistrationCallback.EVENT.register((dispatcher, access, env) -> dispatcher.register(literal("torre").executes(c -> {
            var source = c.getSource();
            source.sendFeedback(() -> Text.translatable("tower.mimod.records").formatted(Formatting.GOLD), false);
            source.getServer().getPlayerManager().getPlayerList().stream()
                    .sorted((a, b) -> b.getAttachedOrElse(BEST, 0) - a.getAttachedOrElse(BEST, 0))
                    .forEach(p -> source.sendFeedback(() -> Text.literal(" " + p.getName().getString() + ": " + p.getAttachedOrElse(BEST, 0)), false));
            return 1;
        })));
    }

    /** Sello de la torre: clic derecho entra (no se gasta); dentro, agachado, abandona la subida. */
    public static class SigilItem extends Item {
        public SigilItem(Settings settings) {
            super(settings);
        }

        @Override
        public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
            ItemStack stack = user.getStackInHand(hand);
            if (!(user instanceof ServerPlayerEntity player)) return TypedActionResult.success(stack);
            Run run = RUNS.get(player.getUuid());
            if (run != null) {
                if (player.isSneaking()) finish(player, run, true);
                else player.sendMessage(Text.translatable("tower.mimod.leave_hint").formatted(Formatting.GRAY), true);
            } else if (world.getRegistryKey() == RandomDungeons.DUNGEON) {
                player.sendMessage(Text.translatable("tower.mimod.busy").formatted(Formatting.RED), true);
            } else {
                enter(player);
            }
            return TypedActionResult.success(stack);
        }

        @Override
        public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, net.minecraft.item.tooltip.TooltipType type) {
            tooltip.add(Text.translatable("item.mimod.tower_sigil.desc").formatted(Formatting.GRAY));
        }
    }
}
