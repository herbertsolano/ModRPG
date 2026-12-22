package com.mimod.world;

import com.mimod.DragonRealmMod;
import com.mimod.decor.Decorations;
import com.mimod.decor.Supplies;
import com.mimod.farm.Cooking;
import com.mimod.gem.Gems;
import com.mimod.storage.BigChests;
import com.mimod.storage.Drawers;
import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.block.AbstractBannerBlock;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.AbstractFurnaceBlock;
import net.minecraft.block.AnvilBlock;
import net.minecraft.block.BarrelBlock;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.Blocks;
import net.minecraft.block.CampfireBlock;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.CraftingTableBlock;
import net.minecraft.block.CropBlock;
import net.minecraft.block.EnchantingTableBlock;
import net.minecraft.block.LecternBlock;
import net.minecraft.block.PaneBlock;
import net.minecraft.block.StairsBlock;
import net.minecraft.block.TransparentBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.GlobalPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

import static net.minecraft.server.command.CommandManager.literal;

/**
 * Casa propia: la piedra del hogar marca la casa de quien la pone (una por jugador). A 24 bloques no aparecen monstruos ni rompen nada las
 * explosiones de criaturas. Su nivel (1-5) sube con la variedad de muebles que tenga cerca y da efectos en casa, corazones extra al dormir
 * en ella y menos espera para volver con /casa.
 */
public final class PlayerHome {
    public static final int RADIUS = 24, ROOM = 8, ROOM_HEIGHT = 5, MAX_LEVEL = 5;

    private PlayerHome() {}

    /** Cosas que hacen acogedora una casa: cuenta tener una de cada, no la cantidad. */
    public enum Comfort {
        BED(s -> s.getBlock() instanceof BedBlock),
        DOOR(s -> s.isIn(BlockTags.DOORS)),
        LIGHT(s -> s.getLuminance() >= 10),
        WINDOW(s -> s.getBlock() instanceof PaneBlock || s.getBlock() instanceof TransparentBlock),
        STORAGE(s -> s.getBlock() instanceof ChestBlock || s.getBlock() instanceof BarrelBlock || s.getBlock() instanceof BigChests.BigChestBlock
                || s.getBlock() instanceof Drawers.DrawerBlock),
        KITCHEN(s -> s.getBlock() instanceof AbstractFurnaceBlock || s.isOf(Cooking.COOKING_POT) || s.isOf(Cooking.CUTTING_BOARD)),
        FIREPLACE(s -> s.isOf(Decorations.FIREPLACE) || s.getBlock() instanceof CampfireBlock),
        SEAT(s -> s.isOf(Decorations.CHAIR) || s.getBlock() instanceof StairsBlock),
        CARPET(s -> s.isIn(BlockTags.WOOL_CARPETS)),
        PLANT(s -> s.isIn(BlockTags.FLOWER_POTS)),
        BOOKS(s -> s.isOf(Blocks.BOOKSHELF) || s.isOf(Blocks.CHISELED_BOOKSHELF) || s.getBlock() instanceof LecternBlock),
        WORKSHOP(s -> s.getBlock() instanceof CraftingTableBlock || s.getBlock() instanceof AnvilBlock),
        MAGIC(s -> s.getBlock() instanceof EnchantingTableBlock || s.isOf(Gems.RUNIC_ENCHANTER)),
        GARDEN(s -> s.getBlock() instanceof CropBlock),
        ORNAMENT(s -> s.getBlock() instanceof AbstractBannerBlock || s.isOf(Supplies.JAR) || s.isOf(Supplies.URN) || s.isOf(Supplies.BUNTING));

        private final Predicate<BlockState> matches;

        Comfort(Predicate<BlockState> matches) {
            this.matches = matches;
        }

        public Text text() {
            return Text.translatable("home.mimod.comfort." + name().toLowerCase(java.util.Locale.ROOT));
        }
    }

    /** Lo que hay a {@link #ROOM} bloques de la piedra. */
    public static Set<Comfort> scan(World world, BlockPos center) {
        Set<Comfort> found = EnumSet.noneOf(Comfort.class), missing = EnumSet.allOf(Comfort.class);
        for (BlockPos p : BlockPos.iterate(center.add(-ROOM, -ROOM_HEIGHT, -ROOM), center.add(ROOM, ROOM_HEIGHT, ROOM))) {
            BlockState state = world.getBlockState(p);
            if (state.isAir() || state.isOf(HOME_STONE)) continue;
            for (Comfort c : missing) if (c.matches.test(state)) found.add(c);
            missing.removeAll(found);
            if (missing.isEmpty()) break;
        }
        return found;
    }

    /** Un nivel cada 3 comodidades distintas. */
    public static int level(int comforts) {
        return Math.min(MAX_LEVEL, 1 + comforts / 3);
    }

    // ---------------------------------------------------------------- bloque

    /** Casas cargadas, por mundo. */
    private static final Map<RegistryKey<World>, Map<BlockPos, HomeEntity>> ACTIVE = new HashMap<>();

    public static class HomeBlock extends BlockWithEntity {
        public HomeBlock(Settings settings) {
            super(settings);
        }

        @Override
        protected MapCodec<? extends BlockWithEntity> getCodec() {
            return createCodec(HomeBlock::new);
        }

        @Override
        protected BlockRenderType getRenderType(BlockState state) {
            return BlockRenderType.MODEL;
        }

        @Override
        public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
            return new HomeEntity(pos, state);
        }

        @Override
        public void onPlaced(World world, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
            if (placer instanceof ServerPlayerEntity player) claim(player, pos);
        }

        @Override
        protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
            if (!world.isClient && world.getBlockEntity(pos) instanceof HomeEntity home) home.describe(player);
            return ActionResult.success(world.isClient);
        }
    }

    public static class HomeEntity extends BlockEntity {
        private UUID owner;
        private String ownerName = "";
        private int level = 1;
        private long scanned = Long.MIN_VALUE;

        public HomeEntity(BlockPos pos, BlockState state) {
            super(ENTITY, pos, state);
        }

        public UUID owner() {
            return owner;
        }

        /** Nivel de la casa; vuelve a mirar los muebles como mucho cada 30 s. */
        public int level() {
            if (world != null && (scanned == Long.MIN_VALUE || world.getTime() - scanned >= 600)) rescan();
            return level;
        }

        public Set<Comfort> rescan() {
            Set<Comfort> found = scan(world, pos);
            scanned = world.getTime();
            level = PlayerHome.level(found.size());
            return found;
        }

        private void setOwner(PlayerEntity player) {
            owner = player == null ? null : player.getUuid();
            ownerName = player == null ? "" : player.getGameProfile().getName();
            markDirty();
        }

        private void describe(PlayerEntity player) {
            if (owner == null) {
                player.sendMessage(Text.translatable("home.mimod.nobody").formatted(Formatting.GRAY), false);
                return;
            }
            Set<Comfort> found = rescan();
            player.sendMessage(Text.translatable("home.mimod.title", ownerName, level, MAX_LEVEL).formatted(Formatting.GOLD), false);
            MutableText list = Text.empty();
            for (Comfort c : Comfort.values()) {
                if (c.ordinal() > 0) list.append(Text.literal(", ").formatted(Formatting.DARK_GRAY));
                list.append(c.text().copy().formatted(found.contains(c) ? Formatting.GREEN : Formatting.GRAY));
            }
            player.sendMessage(list, false);
            if (level < MAX_LEVEL) player.sendMessage(Text.translatable("home.mimod.next", level * 3 - found.size()).formatted(Formatting.YELLOW), false);
        }

        @Override
        public void setWorld(World world) {
            super.setWorld(world);
            if (!world.isClient) ACTIVE.computeIfAbsent(world.getRegistryKey(), k -> new HashMap<>()).put(pos.toImmutable(), this);
        }

        @Override
        public void markRemoved() {
            super.markRemoved();
            if (world != null && !world.isClient && ACTIVE.get(world.getRegistryKey()) instanceof Map<BlockPos, HomeEntity> map) map.remove(pos, this);
        }

        @Override
        protected void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
            super.writeNbt(nbt, lookup);
            if (owner != null) nbt.putUuid("Owner", owner);
            nbt.putString("OwnerName", ownerName);
        }

        @Override
        protected void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
            super.readNbt(nbt, lookup);
            owner = nbt.containsUuid("Owner") ? nbt.getUuid("Owner") : null;
            ownerName = nbt.getString("OwnerName");
        }
    }

    private static Identifier id(String name) {
        return Identifier.of(DragonRealmMod.MOD_ID, name);
    }

    public static final HomeBlock HOME_STONE = Registry.register(Registries.BLOCK, id("home_stone"), new HomeBlock(AbstractBlock.Settings.create()
            .strength(3F, 1200F).luminance(s -> 7).sounds(BlockSoundGroup.STONE).pistonBehavior(PistonBehavior.BLOCK)));
    public static final Item HOME_STONE_ITEM = Registry.register(Registries.ITEM, id("home_stone"), new BlockItem(HOME_STONE, new Item.Settings().maxCount(1)));
    public static final BlockEntityType<HomeEntity> ENTITY = Registry.register(Registries.BLOCK_ENTITY_TYPE, id("home_stone"),
            BlockEntityType.Builder.create(HomeEntity::new, HOME_STONE).build());

    // ---------------------------------------------------------------- dueño

    /** Dónde está la casa del jugador. */
    public static final AttachmentType<GlobalPos> HOME = AttachmentRegistry.<GlobalPos>builder().persistent(GlobalPos.CODEC).copyOnDeath()
            .buildAndRegister(id("home"));

    /** Hace suya la piedra de {@code pos}; la anterior, si tenía, deja de ser su casa. */
    public static void claim(ServerPlayerEntity player, BlockPos pos) {
        HomeEntity old = of(player);
        if (old != null && !old.getPos().equals(pos)) {
            old.setOwner(null);
            player.sendMessage(Text.translatable("home.mimod.moved").formatted(Formatting.GRAY), false);
        }
        if (!(player.getWorld().getBlockEntity(pos) instanceof HomeEntity home)) return;
        home.setOwner(player);
        player.setAttached(HOME, GlobalPos.create(player.getWorld().getRegistryKey(), pos.toImmutable()));
        player.sendMessage(Text.translatable("home.mimod.claimed").formatted(Formatting.GREEN), false);
    }

    /** La piedra de su casa (carga el chunk si hace falta), o null si no tiene o ya no está; en ese caso se olvida. */
    public static HomeEntity of(ServerPlayerEntity player) {
        GlobalPos at = player.getAttached(HOME);
        if (at == null) return null;
        ServerWorld world = player.getServer().getWorld(at.dimension());
        if (world != null && world.getBlockEntity(at.pos()) instanceof HomeEntity home && player.getUuid().equals(home.owner)) return home;
        player.removeAttached(HOME);
        return null;
    }

    /** Dentro de su casa: la piedra, o null. No carga chunks. */
    private static HomeEntity inside(ServerPlayerEntity player) {
        GlobalPos at = player.getAttached(HOME);
        if (at == null || !at.dimension().equals(player.getWorld().getRegistryKey()) || !at.pos().isWithinDistance(player.getBlockPos(), RADIUS)) return null;
        return of(player);
    }

    /** ¿Está {@code pos} en el terreno de una casa con dueño? */
    public static boolean protects(WorldAccess world, BlockPos pos) {
        RegistryKey<World> key;
        if (world instanceof net.minecraft.world.ServerWorldAccess server) key = server.toServerWorld().getRegistryKey();
        else return false;
        Map<BlockPos, HomeEntity> homes = ACTIVE.get(key);
        if (homes == null) return false;
        for (var home : homes.entrySet()) if (home.getValue().owner != null && home.getKey().isWithinDistance(pos, RADIUS)) return true;
        return false;
    }

    // ---------------------------------------------------------------- ventajas

    /** Efectos por nivel mientras está en casa: 2 regeneración (herido y sin pelear), 3 suerte, 4 prisa, 5 resistencia. */
    public static void comfort(ServerPlayerEntity player) {
        HomeEntity home = inside(player);
        if (home == null) return;
        int level = home.level();
        if (level >= 2 && player.getHealth() < player.getMaxHealth() && !fighting(player)) give(player, StatusEffects.REGENERATION, 0, 100);
        if (level >= 3) give(player, StatusEffects.LUCK, 0, 200);
        if (level >= 4) give(player, StatusEffects.HASTE, 0, 200);
        if (level >= 5) give(player, StatusEffects.RESISTANCE, 0, 200);
    }

    private static void give(ServerPlayerEntity player, RegistryEntry<StatusEffect> effect, int amplifier, int ticks) {
        player.addStatusEffect(new StatusEffectInstance(effect, ticks, amplifier, true, false, true));
    }

    private static boolean fighting(ServerPlayerEntity player) {
        return player.getLastAttackedTime() > 0 && player.age - player.getLastAttackedTime() < 200;
    }

    /** Dormir en casa: 2, 4 o 6 corazones de absorción durante 10 minutos. */
    public static boolean rest(ServerPlayerEntity player) {
        HomeEntity home = inside(player);
        if (home == null) return false;
        give(player, StatusEffects.ABSORPTION, (home.level() - 1) / 2, 12000);
        player.sendMessage(Text.translatable("home.mimod.rested").formatted(Formatting.GREEN), true);
        return true;
    }

    /** Minutos de espera de /casa: 10 al nivel 1, 2 al nivel 5. */
    public static int cooldownMinutes(int level) {
        return 12 - 2 * level;
    }

    private static final Map<UUID, Long> READY = new HashMap<>();

    /** Vuelve a casa. Devuelve null si ha ido, o el motivo por el que no puede. */
    public static Text goHome(ServerPlayerEntity player) {
        if (player.getWorld().getRegistryKey() == RandomDungeons.DUNGEON) return Text.translatable("home.mimod.no_dungeon");
        if (fighting(player)) return Text.translatable("home.mimod.fighting");
        HomeEntity home = of(player);
        if (home == null) return Text.translatable("home.mimod.none");
        long now = player.getServer().getOverworld().getTime(), left = READY.getOrDefault(player.getUuid(), 0L) - now;
        if (left > 0 && !player.isCreative()) return Text.translatable("home.mimod.wait", (left + 1199) / 1200);
        ServerWorld world = (ServerWorld) home.getWorld();
        BlockPos to = landing(world, home.getPos());
        player.stopRiding();
        player.teleport(world, to.getX() + 0.5, to.getY(), to.getZ() + 0.5, player.getYaw(), player.getPitch());
        world.playSound(null, to, SoundEvents.ENTITY_ENDERMAN_TELEPORT, SoundCategory.PLAYERS, 1F, 1F);
        READY.put(player.getUuid(), now + cooldownMinutes(home.level()) * 1200L);
        return null;
    }

    /** Hueco de dos bloques con suelo junto a la piedra; si no hay, encima de ella. */
    private static BlockPos landing(ServerWorld world, BlockPos stone) {
        for (BlockPos p : BlockPos.iterateOutwards(stone, 2, 1, 2)) {
            if (world.getBlockState(p).getCollisionShape(world, p).isEmpty() && world.getBlockState(p.up()).getCollisionShape(world, p.up()).isEmpty()
                    && world.getFluidState(p).isEmpty() && world.getBlockState(p.down()).isSideSolidFullSquare(world, p.down(), net.minecraft.util.math.Direction.UP))
                return p.toImmutable();
        }
        return stone.up();
    }

    public static void init() {
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            ACTIVE.clear();
            READY.clear();
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) if ((server.getTicks() + player.getId()) % 80 == 0 && !player.isSpectator()) comfort(player);
        });
        EntitySleepEvents.STOP_SLEEPING.register((entity, pos) -> {
            if (entity instanceof ServerPlayerEntity player && player.getSleepTimer() >= 100) rest(player);
        });
        // Solo el dueño (o un operador) puede romper la piedra
        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, be) -> {
            if (!(be instanceof HomeEntity home) || home.owner == null || home.owner.equals(player.getUuid()) || player.hasPermissionLevel(2)) return true;
            player.sendMessage(Text.translatable("home.mimod.not_yours", home.ownerName).formatted(Formatting.RED), true);
            return false;
        });
        CommandRegistrationCallback.EVENT.register((dispatcher, access, env) -> dispatcher.register(literal("casa").executes(c -> {
            Text problem = goHome(c.getSource().getPlayerOrThrow());
            if (problem != null) c.getSource().sendError(problem);
            return problem == null ? 1 : 0;
        })));
    }
}
