package com.mimod.quest;

import com.mimod.DragonRealmMod;
import com.mimod.guild.Guilds;
import com.mimod.item.BossFragments;
import com.mimod.item.ModItems;
import com.mimod.rpg.Reputation;
import com.mimod.rpg.Skills;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityCombatEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.command.CommandSource;
import net.minecraft.entity.Entity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

import static com.mimod.DragonRealmMod.id;
import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

/** Lleva el progreso de las misiones (sincronizado con el cliente para la pantalla), entrega las recompensas y registra /misiones. */
public final class QuestManager {
    private QuestManager() {}

    public static final AttachmentType<QuestProgress> PROGRESS = AttachmentRegistry.<QuestProgress>builder()
            .persistent(QuestProgress.CODEC).copyOnDeath().initializer(() -> QuestProgress.EMPTY)
            .syncWith(PacketCodecs.codec(QuestProgress.CODEC), AttachmentSyncPredicate.targetOnly())
            .buildAndRegister(id("quests"));

    public static void init() {
        ServerEntityCombatEvents.AFTER_KILLED_OTHER_ENTITY.register((world, killer, killed) -> {
            if (killer instanceof ServerPlayerEntity player) onKill(player, killed);
        });
        // Conseguir objetos y visitar dimensiones se comprueba una vez por segundo.
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            // cada jugador en un tick distinto, para no juntar todo el trabajo en uno
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) if ((server.getTicks() + player.getId()) % 20 == 0) checkPlayer(player);
        });
        // Primera vez en el mundo: libro de misiones.
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayerEntity player = handler.getPlayer();
            if (!player.hasAttached(PROGRESS)) {
                player.setAttached(PROGRESS, QuestProgress.EMPTY);
                player.getInventory().offerOrDrop(new ItemStack(ModItems.QUEST_BOOK));
            }
        });
        CommandRegistrationCallback.EVENT.register((dispatcher, access, env) -> dispatcher.register(literal("misiones")
                .executes(ctx -> showSummary(ctx.getSource().getPlayerOrThrow()))
                .then(argument("capitulo", StringArgumentType.word())
                        .suggests((ctx, b) -> CommandSource.suggestMatching(
                                Arrays.stream(Quest.Chapter.values()).map(ch -> ch.name().toLowerCase(Locale.ROOT)), b))
                        .executes(ctx -> showChapter(ctx.getSource().getPlayerOrThrow(), StringArgumentType.getString(ctx, "capitulo"))))));
    }

    public static QuestProgress progress(ServerPlayerEntity player) {
        return player.getAttachedOrCreate(PROGRESS);
    }

    /** Muerte de cualquier entidad a manos del jugador (la Ender Dragon se acredita desde DragonRealmMod). */
    public static void onKill(ServerPlayerEntity player, Entity killed) {
        Identifier id = Registries.ENTITY_TYPE.getId(killed.getType());
        for (Quest quest : tracked(player)) {
            if (quest.type() == Quest.Type.KILL && quest.target().equals(id)) advance(player, quest, progress(player).get(quest) + 1);
        }
    }

    public static void checkPlayer(ServerPlayerEntity player) {
        Identifier dimension = player.getWorld().getRegistryKey().getValue();
        pruneOldDailies(player);
        // el inventario se cuenta una sola vez, no una por misión
        var counts = new HashMap<Item, Integer>();
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack stack = player.getInventory().getStack(i);
            if (!stack.isEmpty()) counts.merge(stack.getItem(), stack.getCount(), Integer::sum);
        }
        boolean structures = player.getServerWorld().getStructureAccessor().hasStructureReferences(player.getBlockPos());
        for (Quest quest : tracked(player)) {
            if (progress(player).isDone(quest)) continue;
            switch (quest.type()) {
                case OBTAIN -> {
                    int have = counts.getOrDefault(Registries.ITEM.get(quest.target()), 0);
                    if (have > progress(player).get(quest)) advance(player, quest, Math.min(have, quest.count()));
                }
                case VISIT -> { // dimensión o bioma
                    if (quest.target().equals(dimension) || player.getWorld().getBiome(player.getBlockPos()).matchesId(quest.target())) advance(player, quest, 1);
                }
                case EXPLORE -> { if (structures && insideStructure(player, quest.target())) advance(player, quest, 1); }
                case KILL -> {}
            }
        }
    }

    /** Fijas, diarias de hoy y el paso aceptado de la historia. */
    private static List<Quest> tracked(ServerPlayerEntity player) {
        var list = new ArrayList<>(Quests.active(Quests.day(player.getWorld())));
        list.addAll(Story.tracked(progress(player)));
        list.addAll(Guilds.tracked(player));
        list.addAll(Bounties.tracked(player));
        return list;
    }

    /** Borra el progreso de las diarias de otros días. */
    private static void pruneOldDailies(ServerPlayerEntity player) {
        QuestProgress p = progress(player);
        String today = "daily_" + Quests.day(player.getWorld()) + "_";
        Predicate<String> stale = id -> id.startsWith("daily_") && !id.startsWith(today);
        if (p.progress().keySet().stream().noneMatch(stale) && p.completed().stream().noneMatch(stale)) return;
        var progress = new HashMap<>(p.progress());
        var completed = new HashSet<>(p.completed());
        progress.keySet().removeIf(stale);
        completed.removeIf(stale);
        player.setAttached(PROGRESS, new QuestProgress(Map.copyOf(progress), Set.copyOf(completed)));
    }

    /** Dentro de la caja de una estructura (cualquiera de sus piezas). */
    public static boolean insideStructure(ServerPlayerEntity player, Identifier structureId) {
        var world = player.getServerWorld();
        var structure = world.getRegistryManager().get(RegistryKeys.STRUCTURE).get(structureId);
        return structure != null && world.getStructureAccessor().getStructureContaining(player.getBlockPos(), structure).hasChildren();
    }

    public static void advance(ServerPlayerEntity player, Quest quest, int value) {
        QuestProgress before = progress(player);
        if (before.isDone(quest)) return;
        player.setAttached(PROGRESS, before.with(quest, value));
        if (value < quest.count()) return;
        ItemStack prize = quest.rewardStack();
        if (prize.getItem() instanceof BossFragments.FragmentItem) prize = BossFragments.bound(prize.getItem(), player);
        player.getInventory().offerOrDrop(prize);
        player.addExperience(quest.xp());
        Skills.add(player, Skills.Line.forQuest(quest.type()), quest.xp());
        Reputation.add(player, 5);
        player.sendMessage(Text.translatable("quest.mimod.completed", quest.description().copy().formatted(Formatting.WHITE))
                .formatted(Formatting.GOLD), false);
        player.sendMessage(Text.translatable("quest.mimod.reward", quest.rewardStack().toHoverableText(), quest.xp())
                .formatted(Formatting.GRAY), false);
        if (quest.id().startsWith("guild_")) Guilds.onComplete(player, quest);
        if (quest.id().startsWith("story_")) player.sendMessage(Text.translatable("story.mimod.return").formatted(Formatting.AQUA), false);
        player.getWorld().playSound(null, player.getBlockPos(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.PLAYERS, 0.8F, 1.0F);
    }

    public static int showSummary(ServerPlayerEntity player) {
        QuestProgress p = progress(player);
        long total = Quests.ALL.stream().filter(p::isDone).count();
        player.sendMessage(Text.translatable("quest.mimod.header", total, Quests.ALL.size()).formatted(Formatting.GOLD, Formatting.BOLD), false);
        for (Quest.Chapter chapter : Quest.Chapter.values()) {
            var quests = Quests.active(Quests.day(player.getWorld())).stream().filter(q -> q.chapter() == chapter).toList();
            long done = quests.stream().filter(p::isDone).count();
            String command = "/misiones " + chapter.name().toLowerCase(Locale.ROOT);
            player.sendMessage(Text.literal(" ▶ ").formatted(Formatting.DARK_GRAY)
                    .append(chapter.title().copy().formatted(done == quests.size() ? Formatting.GREEN : Formatting.YELLOW, Formatting.UNDERLINE)
                            .styled(s -> s.withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command))))
                    .append(Text.literal(" " + done + "/" + quests.size()).formatted(Formatting.GRAY)), false);
        }
        player.sendMessage(Text.translatable("quest.mimod.hint").formatted(Formatting.DARK_GRAY, Formatting.ITALIC), false);
        return 1;
    }

    private static int showChapter(ServerPlayerEntity player, String name) {
        Quest.Chapter chapter = Arrays.stream(Quest.Chapter.values())
                .filter(c -> c.name().equalsIgnoreCase(name)).findFirst().orElse(null);
        if (chapter == null) return showSummary(player);
        QuestProgress p = progress(player);
        player.sendMessage(chapter.title().copy().formatted(Formatting.GOLD, Formatting.BOLD), false);
        for (Quest quest : Quests.active(Quests.day(player.getWorld()))) {
            if (quest.chapter() != chapter) continue;
            boolean done = p.isDone(quest);
            MutableText line = Text.literal(done ? " ✔ " : " ☐ ").formatted(done ? Formatting.GREEN : Formatting.GRAY)
                    .append(quest.description().copy().formatted(done ? Formatting.DARK_GRAY : Formatting.WHITE));
            if (!done && quest.count() > 1) line.append(Text.literal(" (" + p.get(quest) + "/" + quest.count() + ")").formatted(Formatting.YELLOW));
            line.append(Text.literal("  → ").formatted(Formatting.DARK_GRAY))
                    .append(Text.literal(quest.rewardCount() + "x ").formatted(Formatting.AQUA))
                    .append(quest.rewardStack().getName().copy().formatted(Formatting.AQUA));
            player.sendMessage(line, false);
        }
        return 1;
    }
}
