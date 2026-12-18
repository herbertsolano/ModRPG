package com.mimod.quest;

import com.mimod.DragonRealmMod;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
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

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Tablón de recompensas (idea de Bountiful): cada día ofrece 2 cacerías y 2 entregas, iguales para todos.
 * Las cacerías se aceptan en el tablón y cuentan como misiones; las entregas se cobran al usar el tablón con los objetos encima.
 */
public final class Bounties {
    public static final int HUNTS = 2, DELIVERIES = 2;

    static Quest hunt(String target, int count, String reward, int rewardCount, int xp) {
        return new Quest("hunt_" + Identifier.of(target).getPath(), Quest.Chapter.DAILY, Quest.Type.KILL, Identifier.of(target), count,
                Identifier.of(reward), rewardCount, xp);
    }

    static Quest deliver(String target, int count, String reward, int rewardCount, int xp) {
        return new Quest("deliver_" + Identifier.of(target).getPath(), Quest.Chapter.DAILY, Quest.Type.OBTAIN, Identifier.of(target), count,
                Identifier.of(reward), rewardCount, xp);
    }

    static final List<Quest> HUNT_POOL = List.of(hunt("minecraft:zombie", 20, "minecraft:emerald", 12, 100), hunt("minecraft:skeleton", 20, "minecraft:emerald", 12, 100),
            hunt("minecraft:spider", 15, "minecraft:emerald", 10, 90), hunt("minecraft:creeper", 10, "minecraft:emerald", 14, 110),
            hunt("minecraft:witch", 3, "minecraft:diamond", 2, 150), hunt("minecraft:enderman", 5, "minecraft:ender_eye", 3, 150),
            hunt("mimod:bandit", 6, "minecraft:emerald", 16, 130), hunt("mimod:scorpion", 5, "minecraft:emerald", 12, 110),
            hunt("minecraft:pillager", 8, "minecraft:emerald", 16, 140), hunt("minecraft:slime", 10, "minecraft:emerald", 10, 90));
    static final List<Quest> DELIVERY_POOL = List.of(deliver("minecraft:wheat", 64, "minecraft:emerald", 8, 60), deliver("minecraft:iron_ingot", 24, "minecraft:emerald", 12, 80),
            deliver("minecraft:oak_log", 64, "minecraft:emerald", 8, 60), deliver("minecraft:leather", 16, "minecraft:emerald", 10, 70),
            deliver("minecraft:cooked_beef", 32, "minecraft:emerald", 10, 70), deliver("minecraft:gold_ingot", 12, "minecraft:emerald", 14, 90),
            deliver("minecraft:string", 32, "minecraft:emerald", 8, 60), deliver("minecraft:bone", 32, "minecraft:emerald", 8, 60),
            deliver("minecraft:sugar_cane", 48, "minecraft:emerald", 8, 60), deliver("minecraft:redstone", 48, "minecraft:emerald", 10, 70));

    /** Ids de las cacerías aceptadas (llevan el día, así caducan solas). */
    public static final AttachmentType<List<String>> ACCEPTED = AttachmentRegistry.<List<String>>builder()
            .persistent(Codec.STRING.listOf()).initializer(List::of).buildAndRegister(Identifier.of(DragonRealmMod.MOD_ID, "bounties"));

    private Bounties() {}

    static List<Quest> pick(List<Quest> pool, int count, long seed, String prefix) {
        List<Quest> list = new ArrayList<>(pool);
        Collections.shuffle(list, new java.util.Random(seed));
        return list.subList(0, count).stream().map(q -> new Quest(prefix + q.id(), q.chapter(), q.type(), q.target(), q.count(), q.reward(),
                q.rewardCount(), q.xp())).toList();
    }

    /** Contratos de jefe: matar al jefe da su fragmento (ligado a ti), esmeraldas aparte en experiencia. */
    static final List<Quest> BOSS_POOL = com.mimod.item.BossFragments.BOSSES.stream()
            .map(id -> new Quest("contract_" + id, Quest.Chapter.DAILY, Quest.Type.KILL, Identifier.of(DragonRealmMod.MOD_ID, id), 1,
                    Identifier.of(DragonRealmMod.MOD_ID, id + "_fragment"), 1, 600)).toList();

    /** Las recompensas del día: primero el contrato de jefe y las cacerías, luego las entregas. */
    public static List<Quest> today(long day) {
        List<Quest> list = new ArrayList<>(pick(BOSS_POOL, 1, day * 977 + 3, "bounty_" + day + "_"));
        list.addAll(pick(HUNT_POOL, HUNTS, day * 131 + 11, "bounty_" + day + "_"));
        list.addAll(pick(DELIVERY_POOL, DELIVERIES, day * 17 + 5, "bounty_" + day + "_"));
        return list;
    }

    /** Cacerías aceptadas hoy (las sigue el gestor de misiones). */
    public static List<Quest> tracked(PlayerEntity player) {
        List<String> accepted = player.getAttachedOrElse(ACCEPTED, List.of());
        if (accepted.isEmpty()) return List.of();
        return today(Quests.day(player.getWorld())).stream().filter(q -> q.type() == Quest.Type.KILL && accepted.contains(q.id())).toList();
    }

    public static void accept(PlayerEntity player, Quest quest) {
        String today = "bounty_" + Quests.day(player.getWorld()) + "_";
        List<String> list = new ArrayList<>(player.getAttachedOrElse(ACCEPTED, List.<String>of()).stream().filter(id -> id.startsWith(today)).toList());
        if (!list.contains(quest.id())) list.add(quest.id());
        player.setAttached(ACCEPTED, List.copyOf(list));
    }

    /** Entrega: quita los objetos y da el premio; false si faltan o ya estaba hecha. */
    public static boolean deliver(ServerPlayerEntity player, Quest quest) {
        Item item = Registries.ITEM.get(quest.target());
        if (QuestManager.progress(player).isDone(quest) || player.getInventory().count(item) < quest.count()) return false;
        int left = quest.count();
        for (int i = 0; i < player.getInventory().size() && left > 0; i++) {
            var stack = player.getInventory().getStack(i);
            if (!stack.isOf(item)) continue;
            int take = Math.min(left, stack.getCount());
            stack.decrement(take);
            left -= take;
        }
        QuestManager.advance(player, quest, quest.count());
        return true;
    }

    /** Usar el tablón: cobra las entregas que puedas pagar, acepta las cacerías y enseña el estado de todas. */
    public static void use(ServerPlayerEntity player) {
        player.sendMessage(Text.translatable("bounty.mimod.title").formatted(Formatting.GOLD, Formatting.BOLD), false);
        for (Quest quest : today(Quests.day(player.getWorld()))) {
            if (quest.type() == Quest.Type.KILL) accept(player, quest);
            else deliver(player, quest);
            boolean done = QuestManager.progress(player).isDone(quest);
            int have = quest.type() == Quest.Type.KILL ? QuestManager.progress(player).get(quest)
                    : Math.min(quest.count(), player.getInventory().count(Registries.ITEM.get(quest.target())));
            player.sendMessage(Text.translatable(done ? "bounty.mimod.done" : "bounty.mimod.line", quest.description(), done ? quest.count() : have,
                    quest.count(), quest.rewardStack().toHoverableText()).formatted(done ? Formatting.GREEN : Formatting.YELLOW), false);
        }
        player.sendMessage(Text.translatable("bounty.mimod.hint").formatted(Formatting.GRAY), false);
    }

    public static class BountyBoardBlock extends HorizontalFacingBlock {
        private static final VoxelShape SHAPE = Block.createCuboidShape(1, 0, 6, 15, 16, 10);

        public BountyBoardBlock(Settings settings) {
            super(settings);
            setDefaultState(getDefaultState().with(FACING, Direction.NORTH));
        }

        @Override
        protected MapCodec<? extends HorizontalFacingBlock> getCodec() {
            return createCodec(BountyBoardBlock::new);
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
            use((ServerPlayerEntity) player);
            world.playSound(null, pos, SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundCategory.BLOCKS, 1F, 1F);
            return ActionResult.CONSUME;
        }
    }

    public static final BountyBoardBlock BOARD = Registry.register(Registries.BLOCK, Identifier.of(DragonRealmMod.MOD_ID, "bounty_board"),
            new BountyBoardBlock(AbstractBlock.Settings.copy(Blocks.OAK_PLANKS).nonOpaque()));
    public static final Item BOARD_ITEM = Registry.register(Registries.ITEM, Identifier.of(DragonRealmMod.MOD_ID, "bounty_board"),
            new BlockItem(BOARD, new Item.Settings()));

    public static void init() {}
}
