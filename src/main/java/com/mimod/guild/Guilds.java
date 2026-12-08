package com.mimod.guild;

import com.mimod.DragonRealmMod;
import com.mimod.quest.Quest;
import com.mimod.quest.QuestManager;
import com.mimod.quest.QuestProgress;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Gremios de la aldea medieval: cazadores, mineros y magos. Te unes en su tablón; cada uno da una tarea a la vez
 * (se repiten y crecen con el rango). Cada tarea da puntos del gremio; los puntos suben el rango (5) y el rango da una ventaja.
 */
public final class Guilds {
    private Guilds() {}

    public record Task(Quest.Type type, String target, int count, String reward, int rewardCount) {}

    public enum Guild {
        HUNTERS(EntityAttributes.GENERIC_ATTACK_DAMAGE, 0.5, EntityAttributeModifier.Operation.ADD_VALUE, List.of(
                new Task(Quest.Type.KILL, "minecraft:zombie", 12, "minecraft:arrow", 32),
                new Task(Quest.Type.KILL, "minecraft:skeleton", 12, "minecraft:bone_block", 4),
                new Task(Quest.Type.KILL, "minecraft:spider", 8, "minecraft:cooked_beef", 12),
                new Task(Quest.Type.KILL, "mimod:bandit", 4, "minecraft:emerald", 6),
                new Task(Quest.Type.KILL, "minecraft:creeper", 6, "minecraft:tnt", 3),
                new Task(Quest.Type.KILL, "mimod:scorpion", 4, "minecraft:leather", 12),
                new Task(Quest.Type.KILL, "minecraft:enderman", 4, "minecraft:ender_pearl", 4),
                new Task(Quest.Type.KILL, "mimod:frost_creeper", 3, "minecraft:diamond", 2))),
        MINERS(EntityAttributes.PLAYER_BLOCK_BREAK_SPEED, 0.10, EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE, List.of(
                new Task(Quest.Type.OBTAIN, "minecraft:coal", 32, "minecraft:torch", 32),
                new Task(Quest.Type.OBTAIN, "minecraft:iron_ingot", 16, "minecraft:iron_pickaxe", 1),
                new Task(Quest.Type.OBTAIN, "minecraft:redstone", 32, "minecraft:rail", 32),
                new Task(Quest.Type.OBTAIN, "minecraft:gold_ingot", 12, "minecraft:golden_carrot", 8),
                new Task(Quest.Type.OBTAIN, "minecraft:lapis_lazuli", 24, "minecraft:experience_bottle", 8),
                new Task(Quest.Type.OBTAIN, "minecraft:amethyst_shard", 16, "minecraft:spyglass", 1),
                new Task(Quest.Type.OBTAIN, "minecraft:obsidian", 8, "minecraft:diamond", 1),
                new Task(Quest.Type.OBTAIN, "minecraft:diamond", 4, "mimod:refining_crystal", 1))),
        MAGES(EntityAttributes.GENERIC_MAX_HEALTH, 2.0, EntityAttributeModifier.Operation.ADD_VALUE, List.of(
                new Task(Quest.Type.OBTAIN, "minecraft:glowstone_dust", 16, "minecraft:experience_bottle", 6),
                new Task(Quest.Type.KILL, "minecraft:witch", 3, "minecraft:glass_bottle", 16),
                new Task(Quest.Type.OBTAIN, "minecraft:ender_pearl", 4, "minecraft:lapis_lazuli", 16),
                new Task(Quest.Type.OBTAIN, "minecraft:blaze_rod", 4, "minecraft:brewing_stand", 1),
                new Task(Quest.Type.OBTAIN, "minecraft:enchanted_book", 1, "minecraft:experience_bottle", 12),
                new Task(Quest.Type.KILL, "mimod:void_sorcerer", 1, "minecraft:ender_eye", 4),
                new Task(Quest.Type.OBTAIN, "minecraft:ghast_tear", 2, "minecraft:golden_apple", 2),
                new Task(Quest.Type.KILL, "minecraft:evoker", 1, "minecraft:totem_of_undying", 1)));

        public final RegistryEntry<EntityAttribute> perk;
        public final double perPerk;
        public final EntityAttributeModifier.Operation operation;
        public final List<Task> tasks;

        Guild(RegistryEntry<EntityAttribute> perk, double perPerk, EntityAttributeModifier.Operation operation, List<Task> tasks) {
            this.perk = perk;
            this.perPerk = perPerk;
            this.operation = operation;
            this.tasks = tasks;
        }

        public String key() {
            return name().toLowerCase();
        }
    }

    /** Puntos para cada rango: Aprendiz, Oficial, Veterano, Maestro, Gran Maestro. */
    public static final int[] RANKS = {0, 100, 250, 500, 1000};
    public static final int POINTS_PER_TASK = 40;

    /** Puntos por gremio (estar en el mapa = ser miembro) y tareas hechas por gremio ("<gremio>_done"). */
    public static final AttachmentType<Map<String, Integer>> DATA = AttachmentRegistry.<Map<String, Integer>>builder()
            .persistent(Codec.unboundedMap(Codec.STRING, Codec.INT)).copyOnDeath().initializer(Map::of)
            .buildAndRegister(Identifier.of(DragonRealmMod.MOD_ID, "guilds"));

    public static boolean isMember(PlayerEntity player, Guild guild) {
        return player.getAttachedOrElse(DATA, Map.of()).containsKey(guild.key());
    }

    public static int points(PlayerEntity player, Guild guild) {
        return player.getAttachedOrElse(DATA, Map.of()).getOrDefault(guild.key(), 0);
    }

    private static int done(PlayerEntity player, Guild guild) {
        return player.getAttachedOrElse(DATA, Map.of()).getOrDefault(guild.key() + "_done", 0);
    }

    /** Rango 0..4 según los puntos. */
    public static int rank(int points) {
        int r = 0;
        for (int i = 0; i < RANKS.length; i++) if (points >= RANKS[i]) r = i;
        return r;
    }

    public static int rank(PlayerEntity player, Guild guild) {
        return rank(points(player, guild));
    }

    private static void put(PlayerEntity player, String key, int value) {
        Map<String, Integer> map = new HashMap<>(player.getAttachedOrElse(DATA, Map.of()));
        map.put(key, value);
        player.setAttached(DATA, Map.copyOf(map));
    }

    public static void join(ServerPlayerEntity player, Guild guild) {
        if (isMember(player, guild)) return;
        put(player, guild.key(), 0);
        applyPerks(player);
    }

    /** Tarea actual: la siguiente de la lista (vuelve a empezar), con más cantidad en cada rango. */
    public static Quest current(PlayerEntity player, Guild guild) {
        int n = done(player, guild);
        Task t = guild.tasks.get(n % guild.tasks.size());
        int count = (int) Math.ceil(t.count() * (1 + 0.5 * rank(player, guild)));
        return new Quest("guild_" + guild.key() + "_" + n, Quest.Chapter.EXPLORATION, t.type(), Identifier.of(t.target()), count,
                Identifier.of(t.reward()), t.rewardCount(), 30 + 10 * rank(player, guild));
    }

    /** Tareas que sigue el gestor de misiones: la actual de cada gremio al que perteneces. */
    public static List<Quest> tracked(PlayerEntity player) {
        return java.util.Arrays.stream(Guild.values()).filter(g -> isMember(player, g)).map(g -> current(player, g)).toList();
    }

    /** Lo llama el gestor de misiones al completar una tarea de gremio: puntos, rango y la siguiente tarea. */
    public static void onComplete(ServerPlayerEntity player, Quest quest) {
        for (Guild guild : Guild.values()) {
            if (!quest.id().startsWith("guild_" + guild.key() + "_")) continue;
            int before = rank(player, guild);
            put(player, guild.key(), points(player, guild) + POINTS_PER_TASK);
            put(player, guild.key() + "_done", done(player, guild) + 1);
            int after = rank(player, guild);
            if (after > before) {
                applyPerks(player);
                player.sendMessage(Text.translatable("guild.mimod.rank_up", Text.translatable("guild.mimod." + guild.key()),
                        Text.translatable("guild.mimod.rank." + after)).formatted(Formatting.GOLD), false);
                player.getWorld().playSound(null, player.getBlockPos(), SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 1F, 1.2F);
            }
            player.sendMessage(Text.translatable("guild.mimod.next", current(player, guild).description()).formatted(Formatting.YELLOW), false);
        }
    }

    /** Ventaja por rango: cazadores +0,5 de daño, mineros +10 % de velocidad de minado, magos +1 corazón (por rango). */
    public static void applyPerks(ServerPlayerEntity player) {
        for (Guild guild : Guild.values()) {
            var instance = player.getAttributeInstance(guild.perk);
            if (instance == null) continue;
            Identifier id = Identifier.of(DragonRealmMod.MOD_ID, "guild_" + guild.key());
            instance.removeModifier(id);
            int rank = isMember(player, guild) ? rank(player, guild) : 0;
            if (rank > 0) instance.addPersistentModifier(new EntityAttributeModifier(id, guild.perPerk * rank, guild.operation));
        }
    }

    public static Text status(PlayerEntity player, Guild guild) {
        int pts = points(player, guild), r = rank(pts);
        Text next = r + 1 < RANKS.length ? Text.translatable("guild.mimod.to_next", RANKS[r + 1] - pts) : Text.translatable("guild.mimod.max");
        return Text.translatable("guild.mimod.status", Text.translatable("guild.mimod." + guild.key()), Text.translatable("guild.mimod.rank." + r), pts, next);
    }

    // ------------------------------------------------------------------ tablones

    public static final BoardBlock HUNTERS_BOARD = board("hunters_board", Guild.HUNTERS);
    public static final BoardBlock MINERS_BOARD = board("miners_board", Guild.MINERS);
    public static final BoardBlock MAGES_BOARD = board("mages_board", Guild.MAGES);
    public static final List<BoardBlock> BOARDS = List.of(HUNTERS_BOARD, MINERS_BOARD, MAGES_BOARD);

    private static BoardBlock board(String name, Guild guild) {
        Identifier id = Identifier.of(DragonRealmMod.MOD_ID, name);
        BoardBlock block = Registry.register(Registries.BLOCK, id, new BoardBlock(guild, AbstractBlock.Settings.copy(Blocks.OAK_PLANKS).nonOpaque()));
        Registry.register(Registries.ITEM, id, new BlockItem(block, new Item.Settings()));
        return block;
    }

    public static void init() {
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> applyPerks(newPlayer));
    }

    /** Tablón del gremio: clic derecho para unirte; luego muestra rango, puntos y la tarea actual con su progreso. */
    public static class BoardBlock extends HorizontalFacingBlock {
        private static final VoxelShape SHAPE = Block.createCuboidShape(1, 0, 6, 15, 16, 10);
        public final Guild guild;

        public BoardBlock(Guild guild, Settings settings) {
            super(settings);
            this.guild = guild;
            setDefaultState(getDefaultState().with(FACING, Direction.NORTH));
        }

        @Override
        protected MapCodec<? extends HorizontalFacingBlock> getCodec() {
            return createCodec(s -> new BoardBlock(guild, s));
        }

        @Override
        protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
            builder.add(FACING);
        }

        @Override
        public BlockState getPlacementState(ItemPlacementContext ctx) {
            return getDefaultState().with(FACING, ctx.getHorizontalPlayerFacing().getOpposite());
        }

        @Override
        protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
            return SHAPE;
        }

        @Override
        protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
            if (world.isClient) return ActionResult.SUCCESS;
            ServerPlayerEntity sp = (ServerPlayerEntity) player;
            if (!isMember(sp, guild)) {
                join(sp, guild);
                sp.sendMessage(Text.translatable("guild.mimod.joined", Text.translatable("guild.mimod." + guild.key())).formatted(Formatting.GREEN), false);
                world.playSound(null, pos, SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundCategory.BLOCKS, 1F, 1F);
            } else {
                sp.sendMessage(status(sp, guild).copy().formatted(Formatting.GOLD), false);
            }
            Quest task = current(sp, guild);
            QuestProgress progress = QuestManager.progress(sp);
            sp.sendMessage(Text.translatable("guild.mimod.task", task.description(), progress.get(task), task.count()).formatted(Formatting.YELLOW), false);
            return ActionResult.CONSUME;
        }
    }
}
