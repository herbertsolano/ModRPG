package com.mimod.world;

import com.mimod.DragonRealmMod;
import com.mimod.adventure.AdventureMobs;
import com.mimod.adventure.LichKing;
import com.mimod.entity.DimensionMobs;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.DispenserBlock;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.block.entity.DispenserBlockEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.loot.LootTable;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.ItemActionResult;
import net.minecraft.util.Rarity;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;

/** Mazmorras al azar: la llave de mazmorra lleva a una mazmorra nueva (dimensión vacía mimod:dungeon) que cambia cada vez:
 *  rejilla de salas unidas por pasillos (árbol al azar), salas de combate, trampas de flechas y de lava, tesoro, la sala de la llave
 *  del jefe y la sala del jefe tras una reja cerrada. Al vencer al jefe aparecen la salida y el cofre de premio. */
public final class RandomDungeons {
    private RandomDungeons() {}

    public static final RegistryKey<World> DUNGEON = RegistryKey.of(RegistryKeys.WORLD, Identifier.of(DragonRealmMod.MOD_ID, "dungeon"));
    public static final int GRID = 4, CELL = 16, HEIGHT = 9, BASE_Y = 40;
    public static final String BOSS_TAG = "mimod_dungeon_boss";

    public enum Room { START, COMBAT, ARROWS, LAVA, TREASURE, KEY, BOSS }

    /** Por dónde volver al salir. */
    public record ReturnPoint(Identifier world, BlockPos pos) {
        public static final Codec<ReturnPoint> CODEC = RecordCodecBuilder.create(i -> i.group(
                Identifier.CODEC.fieldOf("world").forGetter(ReturnPoint::world), BlockPos.CODEC.fieldOf("pos").forGetter(ReturnPoint::pos)).apply(i, ReturnPoint::new));
    }

    public static final AttachmentType<ReturnPoint> RETURN = AttachmentRegistry.<ReturnPoint>builder().persistent(ReturnPoint.CODEC).copyOnDeath()
            .buildAndRegister(Identifier.of(DragonRealmMod.MOD_ID, "dungeon_return"));

    // ---- bloques y objetos ----
    public static final Block LOCK = Registry.register(Registries.BLOCK, id("dungeon_lock"), new LockBlock(AbstractBlock.Settings.create()
            .strength(-1.0F, 3600000.0F).dropsNothing().sounds(BlockSoundGroup.METAL).nonOpaque()));
    public static final Block EXIT = Registry.register(Registries.BLOCK, id("dungeon_exit"), new ExitBlock(AbstractBlock.Settings.create()
            .strength(-1.0F, 3600000.0F).dropsNothing().luminance(s -> 15).sounds(BlockSoundGroup.AMETHYST_BLOCK)));
    public static final Item LOCK_ITEM = Registry.register(Registries.ITEM, id("dungeon_lock"), new BlockItem(LOCK, new Item.Settings()));
    public static final Item EXIT_ITEM = Registry.register(Registries.ITEM, id("dungeon_exit"), new BlockItem(EXIT, new Item.Settings()));
    public static final Item DUNGEON_KEY = Registry.register(Registries.ITEM, id("dungeon_key"), new KeyItem(new Item.Settings().rarity(Rarity.RARE).maxCount(16)));
    public static final Item BOSS_KEY = Registry.register(Registries.ITEM, id("boss_key"), new Item(new Item.Settings().rarity(Rarity.EPIC).maxCount(1)));

    private static Identifier id(String name) {
        return Identifier.of(DragonRealmMod.MOD_ID, name);
    }

    private static RegistryKey<LootTable> loot(String name) {
        return RegistryKey.of(RegistryKeys.LOOT_TABLE, id("chests/" + name));
    }

    // ---- plano ----
    /** Plano de una mazmorra: tipo de cada celda, pasillos (pares de celdas), la reja del jefe (celda vecina) y sus distancias. */
    public record Layout(Room[] rooms, List<int[]> links, int start, int boss, int key, int gate) {}

    public static Layout plan(Random random) {
        int n = GRID * GRID;
        List<int[]> links = new ArrayList<>();
        int[] parent = new int[n], dist = new int[n];
        java.util.Arrays.fill(parent, -1);
        boolean[] seen = new boolean[n];
        // árbol al azar (búsqueda en profundidad desde la entrada)
        ArrayDeque<Integer> stack = new ArrayDeque<>();
        stack.push(0);
        seen[0] = true;
        while (!stack.isEmpty()) {
            int c = stack.peek();
            List<Integer> next = new ArrayList<>();
            for (int nb : neighbours(c)) if (!seen[nb]) next.add(nb);
            if (next.isEmpty()) {
                stack.pop();
                continue;
            }
            int nb = next.get(random.nextInt(next.size()));
            seen[nb] = true;
            parent[nb] = c;
            dist[nb] = dist[c] + 1;
            links.add(new int[] {c, nb});
            stack.push(nb);
        }
        int boss = 0;
        for (int i = 0; i < n; i++) if (dist[i] > dist[boss]) boss = i;
        Set<Integer> bossPath = new HashSet<>();
        for (int c = boss; c != -1; c = parent[c]) bossPath.add(c);
        // la llave: la sala más lejana que no esté en el camino al jefe (así hay que desviarse)
        int key = -1;
        for (int i = 1; i < n; i++) if (!bossPath.contains(i) && (key == -1 || dist[i] > dist[key])) key = i;
        if (key == -1) key = parent[boss] == 0 ? 1 : parent[boss];
        // una pasada extra entre salas vecinas para que haya algún círculo (nunca hacia la sala del jefe)
        for (int tries = 0; tries < 2; tries++) {
            int a = 1 + random.nextInt(n - 1);
            for (int b : neighbours(a)) {
                if (b == boss || a == boss || parent[a] == b || parent[b] == a) continue;
                links.add(new int[] {a, b});
                break;
            }
        }
        Room[] rooms = new Room[n];
        Room[] fill = {Room.COMBAT, Room.COMBAT, Room.ARROWS, Room.LAVA, Room.TREASURE};
        for (int i = 0; i < n; i++) rooms[i] = fill[random.nextInt(fill.length)];
        rooms[0] = Room.START;
        rooms[boss] = Room.BOSS;
        rooms[key] = Room.KEY;
        return new Layout(rooms, links, 0, boss, key, parent[boss]);
    }

    private static List<Integer> neighbours(int c) {
        int x = c % GRID, z = c / GRID;
        List<Integer> out = new ArrayList<>();
        if (x > 0) out.add(c - 1);
        if (x < GRID - 1) out.add(c + 1);
        if (z > 0) out.add(c - GRID);
        if (z < GRID - 1) out.add(c + GRID);
        return out;
    }

    // ---- construcción ----
    private record Palette(BlockState wall, BlockState wall2, BlockState floor, BlockState light) {}

    private static final List<Palette> PALETTES = List.of(
            new Palette(Blocks.STONE_BRICKS.getDefaultState(), Blocks.MOSSY_STONE_BRICKS.getDefaultState(), Blocks.POLISHED_ANDESITE.getDefaultState(),
                    Blocks.LANTERN.getDefaultState().with(net.minecraft.block.LanternBlock.HANGING, true)),
            new Palette(Blocks.DEEPSLATE_BRICKS.getDefaultState(), Blocks.CRACKED_DEEPSLATE_BRICKS.getDefaultState(), Blocks.DEEPSLATE_TILES.getDefaultState(),
                    Blocks.SOUL_LANTERN.getDefaultState().with(net.minecraft.block.LanternBlock.HANGING, true)),
            new Palette(Blocks.POLISHED_BLACKSTONE_BRICKS.getDefaultState(), Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS.getDefaultState(),
                    Blocks.POLISHED_BLACKSTONE.getDefaultState(), Blocks.SHROOMLIGHT.getDefaultState()));

    /** Lo que se construyó (para entrar y para los tests). */
    public record Built(BlockPos start, BlockPos bossRoom, BlockPos gate, BlockPos keyChest, MobEntity boss, Layout layout) {}

    private static BlockPos cellOrigin(BlockPos origin, int cell) {
        return origin.add((cell % GRID) * CELL, 0, (cell / GRID) * CELL);
    }

    private static void fill(ServerWorld world, BlockPos a, BlockPos b, BlockState state) {
        for (BlockPos p : BlockPos.iterate(a, b)) world.setBlockState(p, state, Block.NOTIFY_LISTENERS);
    }

    public static Built build(ServerWorld world, BlockPos origin, Random random) {
        Layout layout = plan(random);
        Palette pal = PALETTES.get(random.nextInt(PALETTES.size()));
        int span = GRID * CELL;
        // roca maciza, luego se excavan salas y pasillos
        for (BlockPos p : BlockPos.iterate(origin, origin.add(span, HEIGHT, span)))
            world.setBlockState(p, random.nextInt(6) == 0 ? pal.wall2() : pal.wall(), Block.NOTIFY_LISTENERS);
        for (int c = 0; c < layout.rooms().length; c++) {
            BlockPos o = cellOrigin(origin, c);
            fill(world, o.add(2, 1, 2), o.add(CELL - 2, HEIGHT - 2, CELL - 2), Blocks.AIR.getDefaultState());
            fill(world, o.add(2, 0, 2), o.add(CELL - 2, 0, CELL - 2), pal.floor());
            world.setBlockState(o.add(CELL / 2, HEIGHT - 2, CELL / 2), pal.light(), Block.NOTIFY_LISTENERS);
        }
        BlockPos gate = null;
        for (int[] link : layout.links()) {
            BlockPos a = cellOrigin(origin, link[0]).add(CELL / 2, 0, CELL / 2), b = cellOrigin(origin, link[1]).add(CELL / 2, 0, CELL / 2);
            boolean alongX = a.getZ() == b.getZ();
            BlockPos lo = new BlockPos(Math.min(a.getX(), b.getX()), a.getY(), Math.min(a.getZ(), b.getZ()));
            BlockPos hi = new BlockPos(Math.max(a.getX(), b.getX()), a.getY(), Math.max(a.getZ(), b.getZ()));
            fill(world, lo.add(alongX ? 0 : -1, 1, alongX ? -1 : 0), hi.add(alongX ? 0 : 1, 4, alongX ? 1 : 0), Blocks.AIR.getDefaultState());
            fill(world, lo.add(alongX ? 0 : -1, 0, alongX ? -1 : 0), hi.add(alongX ? 0 : 1, 0, alongX ? 1 : 0), pal.floor());
            boolean bossLink = (link[0] == layout.boss() && link[1] == layout.gate()) || (link[1] == layout.boss() && link[0] == layout.gate());
            if (bossLink) { // reja cerrada en la pared de la sala del jefe
                BlockPos bossCenter = cellOrigin(origin, layout.boss()).add(CELL / 2, 0, CELL / 2);
                BlockPos other = cellOrigin(origin, layout.gate()).add(CELL / 2, 0, CELL / 2);
                Direction toGate = Direction.getFacing(other.getX() - bossCenter.getX(), 0, other.getZ() - bossCenter.getZ());
                gate = bossCenter.offset(toGate, CELL / 2 - 1);
                Direction side = toGate.rotateYClockwise();
                for (int s = -1; s <= 1; s++) for (int y = 1; y <= 4; y++) world.setBlockState(gate.offset(side, s).up(y), LOCK.getDefaultState(), Block.NOTIFY_LISTENERS);
            }
        }
        BlockPos keyChest = null;
        MobEntity boss = null;
        int tier = MobProgression.tier(world.getServer().getOverworld());
        for (int c = 0; c < layout.rooms().length; c++) {
            BlockPos center = cellOrigin(origin, c).add(CELL / 2, 1, CELL / 2);
            switch (layout.rooms()[c]) {
                case START -> chest(world, center.add(2, 0, 2), loot("dungeon_run_supplies"));
                case COMBAT -> spawnGuards(world, center, 3 + tier, random);
                case ARROWS -> arrowTrap(world, cellOrigin(origin, c));
                case LAVA -> lavaRoom(world, cellOrigin(origin, c), random);
                case TREASURE -> {
                    chest(world, center, loot("dungeon_run_treasure"));
                    for (int i = 0; i < 6; i++) world.setBlockState(center.add(random.nextInt(9) - 4, 3 + random.nextInt(3), random.nextInt(9) - 4),
                            Blocks.COBWEB.getDefaultState(), Block.NOTIFY_LISTENERS);
                    spawnGuards(world, center, 2, random);
                }
                case KEY -> {
                    world.setBlockState(center.down(), Blocks.GOLD_BLOCK.getDefaultState(), Block.NOTIFY_LISTENERS);
                    keyChest = center;
                    world.setBlockState(center, Blocks.CHEST.getDefaultState(), Block.NOTIFY_LISTENERS);
                    if (world.getBlockEntity(center) instanceof ChestBlockEntity chest) chest.setStack(13, new ItemStack(BOSS_KEY));
                    spawnGuards(world, center, 2 + tier, random);
                }
                case BOSS -> boss = spawnBoss(world, center, random);
            }
        }
        BlockPos start = cellOrigin(origin, 0).add(CELL / 2, 1, CELL / 2);
        return new Built(start, cellOrigin(origin, layout.boss()).add(CELL / 2, 1, CELL / 2), gate, keyChest, boss, layout);
    }

    private static void chest(ServerWorld world, BlockPos pos, RegistryKey<LootTable> table) {
        world.setBlockState(pos, Blocks.CHEST.getDefaultState().with(ChestBlock.FACING, Direction.NORTH), Block.NOTIFY_LISTENERS);
        if (world.getBlockEntity(pos) instanceof ChestBlockEntity chest) chest.setLootTable(table, world.random.nextLong());
    }

    private static final List<EntityType<? extends MobEntity>> GUARDS = new ArrayList<>(List.of(EntityType.ZOMBIE, EntityType.SKELETON,
            EntityType.SPIDER, EntityType.CAVE_SPIDER, EntityType.HUSK, EntityType.STRAY));

    private static void spawnGuards(ServerWorld world, BlockPos center, int count, Random random) {
        List<EntityType<? extends MobEntity>> pool = new ArrayList<>(GUARDS);
        pool.addAll(DimensionMobs.BY_DIMENSION.get("overworld"));
        for (int i = 0; i < count; i++) spawn(world, pool.get(random.nextInt(pool.size())), center.add(random.nextInt(7) - 3, 0, random.nextInt(7) - 3));
    }

    private static MobEntity spawn(ServerWorld world, EntityType<? extends MobEntity> type, BlockPos pos) {
        MobEntity mob = type.create(world);
        if (mob == null) return null;
        mob.refreshPositionAndAngles(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, world.random.nextFloat() * 360, 0);
        mob.initialize(world, world.getLocalDifficulty(pos), SpawnReason.STRUCTURE, null);
        mob.setPersistent();
        world.spawnEntity(mob);
        return mob;
    }

    /** Jefes posibles: rey liche, golem de cristal, trol de las montañas y horror de sculk. */
    public static List<EntityType<? extends MobEntity>> bosses() {
        return List.of(LichKing.LICH_KING, AdventureMobs.CRYSTAL_GOLEM, DimensionMobs.BY_DIMENSION.get("overworld").get(1),
                DimensionMobs.BY_DIMENSION.get("sculk_abyss").get(1));
    }

    private static MobEntity spawnBoss(ServerWorld world, BlockPos center, Random random) {
        List<EntityType<? extends MobEntity>> list = bosses();
        MobEntity boss = spawn(world, list.get(random.nextInt(list.size())), center);
        if (boss != null) boss.addCommandTag(BOSS_TAG);
        return boss;
    }

    /** Trampa de flechas: placas de presión junto a las paredes este y oeste, y dispensadores con flechas en la pared. */
    private static void arrowTrap(ServerWorld world, BlockPos o) {
        for (int z = 3; z <= CELL - 3; z += 2) {
            for (int side = 0; side < 2; side++) {
                int x = side == 0 ? 2 : CELL - 2;
                Direction facing = side == 0 ? Direction.EAST : Direction.WEST;
                BlockPos plate = o.add(x, 1, z), dispenser = o.add(side == 0 ? 1 : CELL - 1, 1, z);
                if (!world.getBlockState(dispenser).isOpaque()) continue; // ahí hay un pasillo
                world.setBlockState(plate, Blocks.STONE_PRESSURE_PLATE.getDefaultState(), Block.NOTIFY_LISTENERS);
                world.setBlockState(dispenser, Blocks.DISPENSER.getDefaultState().with(DispenserBlock.FACING, facing), Block.NOTIFY_LISTENERS);
                if (world.getBlockEntity(dispenser) instanceof DispenserBlockEntity d) d.setStack(0, new ItemStack(Items.ARROW, 16));
            }
        }
    }

    /** Sala de lava: el suelo es lava salvo una cruz de piedra que une las cuatro puertas, con algún bloque de magma. */
    private static void lavaRoom(ServerWorld world, BlockPos o, Random random) {
        int mid = CELL / 2;
        for (int x = 2; x <= CELL - 2; x++) {
            for (int z = 2; z <= CELL - 2; z++) {
                if (x == mid || z == mid) {
                    if (random.nextInt(8) == 0) world.setBlockState(o.add(x, 0, z), Blocks.MAGMA_BLOCK.getDefaultState(), Block.NOTIFY_LISTENERS);
                    continue;
                }
                world.setBlockState(o.add(x, 0, z), Blocks.LAVA.getDefaultState(), Block.NOTIFY_LISTENERS);
            }
        }
    }

    // ---- entrar, salir, reja y jefe ----
    public static ServerWorld dungeonWorld(net.minecraft.server.MinecraftServer server) {
        return server.getWorld(DUNGEON);
    }

    /** Crea una mazmorra nueva en un sitio al azar de la dimensión y lleva allí al jugador. */
    public static Built enter(ServerPlayerEntity player) {
        ServerWorld world = dungeonWorld(player.getServer());
        if (world == null || player.getWorld() == world) return null;
        player.setAttached(RETURN, new ReturnPoint(player.getWorld().getRegistryKey().getValue(), player.getBlockPos()));
        Random random = Random.create(player.getRandom().nextLong());
        BlockPos origin = new BlockPos((1 + random.nextInt(20000)) * 256, BASE_Y, (1 + random.nextInt(20000)) * 256);
        Built built = build(world, origin, random);
        player.teleport(world, built.start().getX() + 0.5, built.start().getY(), built.start().getZ() + 0.5, player.getYaw(), player.getPitch());
        player.sendMessage(Text.translatable("dungeon.mimod.enter").formatted(Formatting.GOLD), false);
        return built;
    }

    /** Vuelve a donde entró el jugador (o al punto de aparición del mundo normal). */
    public static void leave(ServerPlayerEntity player) {
        ReturnPoint back = player.getAttached(RETURN);
        ServerWorld target = back == null ? null : player.getServer().getWorld(RegistryKey.of(RegistryKeys.WORLD, back.world()));
        if (target == null) target = player.getServer().getOverworld();
        BlockPos pos = back != null ? back.pos() : target.getSpawnPos();
        player.removeAttached(RETURN);
        player.teleport(target, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, player.getYaw(), player.getPitch());
    }

    /** Abre la reja: quita todos los bloques de cerrojo unidos al tocado. Devuelve cuántos quitó. */
    public static int unlock(World world, BlockPos pos) {
        ArrayDeque<BlockPos> todo = new ArrayDeque<>(List.of(pos));
        Set<BlockPos> seen = new HashSet<>();
        int removed = 0;
        while (!todo.isEmpty() && removed < 64) {
            BlockPos p = todo.poll();
            if (!seen.add(p) || !world.getBlockState(p).isOf(LOCK)) continue;
            world.setBlockState(p, Blocks.AIR.getDefaultState());
            removed++;
            for (Direction d : Direction.values()) todo.add(p.offset(d));
        }
        world.playSound(null, pos, SoundEvents.BLOCK_IRON_DOOR_OPEN, SoundCategory.BLOCKS, 1F, 0.6F);
        return removed;
    }

    /** Al morir el jefe: salida y cofre de premio donde cayó. */
    public static BlockPos onBossDeath(ServerWorld world, MobEntity boss) {
        BlockPos pos = boss.getBlockPos();
        world.setBlockState(pos, EXIT.getDefaultState());
        chest(world, pos.east(2), loot("dungeon_run_reward"));
        for (PlayerEntity p : world.getPlayers(p -> p.squaredDistanceTo(boss) < 48 * 48))
            p.sendMessage(Text.translatable("dungeon.mimod.cleared").formatted(Formatting.GREEN), false);
        return pos;
    }

    public static void init() {
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof MobEntity mob && mob.getCommandTags().contains(BOSS_TAG) && mob.getWorld() instanceof ServerWorld world
                    && world.getRegistryKey() == DUNGEON) onBossDeath(world, mob);
        });
    }

    /** Llave de mazmorra: con clic derecho abre una mazmorra nueva y la gasta. */
    public static class KeyItem extends Item {
        public KeyItem(Settings settings) {
            super(settings);
        }

        @Override
        public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
            ItemStack stack = user.getStackInHand(hand);
            if (!(user instanceof ServerPlayerEntity player)) return TypedActionResult.success(stack);
            if (world.getRegistryKey() == DUNGEON) {
                player.sendMessage(Text.translatable("dungeon.mimod.already_inside").formatted(Formatting.RED), true);
                return TypedActionResult.fail(stack);
            }
            if (enter(player) != null && !player.isCreative()) stack.decrement(1);
            return TypedActionResult.success(stack);
        }
    }

    /** Reja de la sala del jefe: se abre con la llave del jefe (que se gasta). */
    public static class LockBlock extends Block {
        public LockBlock(Settings settings) {
            super(settings);
        }

        @Override
        protected ItemActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
            if (!stack.isOf(BOSS_KEY)) {
                if (!world.isClient) player.sendMessage(Text.translatable("dungeon.mimod.locked").formatted(Formatting.RED), true);
                return ItemActionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }
            if (!world.isClient) {
                unlock(world, pos);
                if (!player.isCreative()) stack.decrement(1);
            }
            return ItemActionResult.success(world.isClient);
        }
    }

    /** Salida de la mazmorra: devuelve al jugador a donde entró. */
    public static class ExitBlock extends Block {
        public ExitBlock(Settings settings) {
            super(settings);
        }

        @Override
        protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
            if (!world.isClient && player instanceof ServerPlayerEntity server) leave(server);
            return ActionResult.success(world.isClient);
        }
    }

    /** Para el creativo. */
    public static List<Item> items() {
        return List.of(DUNGEON_KEY, BOSS_KEY, LOCK_ITEM, EXIT_ITEM);
    }
}
