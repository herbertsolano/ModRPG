package com.mimod.rpg;

import com.mimod.DragonRealmMod;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.scoreboard.Team;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

/**
 * Títulos: se ganan con logros, líneas de progresión, reputación y mejoras; el elegido sale delante del nombre (sobre la cabeza, en la
 * lista de jugadores y en el chat) mediante un equipo del marcador. Se cambian en la pantalla de progresión (L).
 */
public final class Titles {
    private Titles() {}

    public enum Title {
        ADVENTURER(Formatting.GREEN, p -> Skills.progress(p).total() >= 25),
        VETERAN(Formatting.AQUA, p -> Skills.progress(p).total() >= 70),
        LEGEND(Formatting.GOLD, p -> java.util.Arrays.stream(Skills.Line.values()).anyMatch(l -> Skills.level(p, l) >= Skills.PERK_CAP)),
        BOSS_HUNTER(Formatting.DARK_RED, p -> done(p, "boss_hunter")),
        VOID_SLAYER(Formatting.DARK_PURPLE, p -> done(p, "void_lord")),
        MAGE_BANE(Formatting.BLUE, p -> done(p, "archmage")),
        BEAST_MASTER(Formatting.YELLOW, p -> done(p, "all_pets")),
        EXPLORER(Formatting.DARK_GREEN, p -> done(p, "dungeon") && done(p, "wizard_tower") && done(p, "sunken_temple")),
        VILLAGE_HERO(Formatting.GOLD, p -> false),
        MASTER_SMITH(Formatting.LIGHT_PURPLE, p -> false);

        public final Formatting color;
        final Predicate<ServerPlayerEntity> condition;

        Title(Formatting color, Predicate<ServerPlayerEntity> condition) {
            this.color = color;
            this.condition = condition;
        }

        public String key() {
            return "title.mimod." + name().toLowerCase();
        }

        public Text label() {
            return Text.translatable(key()).formatted(color);
        }

        public static Title of(String name) {
            for (Title t : values()) if (t.name().equals(name)) return t;
            return null;
        }
    }

    /** current: título elegido ("" = ninguno); unlocked: los que no dependen de un logro (héroe, maestro herrero). */
    public record Data(String current, List<String> unlocked) {
        public static final Data EMPTY = new Data("", List.of());
        public static final Codec<Data> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.optionalFieldOf("current", "").forGetter(Data::current),
                Codec.STRING.listOf().optionalFieldOf("unlocked", List.of()).forGetter(Data::unlocked)
        ).apply(i, Data::new));
    }

    public static final AttachmentType<Data> DATA = AttachmentRegistry.<Data>builder()
            .persistent(Data.CODEC).copyOnDeath().initializer(() -> Data.EMPTY)
            .syncWith(PacketCodecs.codec(Data.CODEC), AttachmentSyncPredicate.targetOnly())
            .buildAndRegister(Identifier.of(DragonRealmMod.MOD_ID, "titles"));
    private static final String TEAM_PREFIX = "mimod_title_";

    private static boolean done(ServerPlayerEntity player, String advancement) {
        var entry = player.server.getAdvancementLoader().get(Identifier.of(DragonRealmMod.MOD_ID, advancement));
        return entry != null && player.getAdvancementTracker().getProgress(entry).isDone();
    }

    public static Data data(PlayerEntity player) {
        return player.getAttachedOrElse(DATA, Data.EMPTY);
    }

    public static Title current(PlayerEntity player) {
        return Title.of(data(player).current());
    }

    public static boolean has(ServerPlayerEntity player, Title title) {
        return data(player).unlocked().contains(title.name()) || title.condition.test(player);
    }

    public static List<Title> available(ServerPlayerEntity player) {
        List<Title> list = new ArrayList<>();
        for (Title t : Title.values()) if (has(player, t)) list.add(t);
        return list;
    }

    /** Desbloquea un título que no viene de un logro. */
    public static void unlock(ServerPlayerEntity player, Title title) {
        Data d = data(player);
        if (d.unlocked().contains(title.name())) return;
        List<String> unlocked = new ArrayList<>(d.unlocked());
        unlocked.add(title.name());
        player.setAttached(DATA, new Data(d.current(), List.copyOf(unlocked)));
        player.sendMessage(Text.translatable("message.mimod.title_unlocked", title.label()).formatted(Formatting.GOLD), false);
    }

    public static boolean select(ServerPlayerEntity player, Title title) {
        if (title != null && !has(player, title)) return false;
        player.setAttached(DATA, new Data(title == null ? "" : title.name(), data(player).unlocked()));
        apply(player);
        return true;
    }

    /** Pasa al siguiente título disponible (tras el último, ninguno). */
    public static Title cycle(ServerPlayerEntity player) {
        List<Title> list = available(player);
        Title now = current(player);
        int i = now == null ? -1 : list.indexOf(now);
        Title next = i + 1 < list.size() ? list.get(i + 1) : null;
        select(player, next);
        player.sendMessage(next == null ? Text.translatable("message.mimod.title_none") : Text.translatable("message.mimod.title_set", next.label()), true);
        return next;
    }

    /** Pone al jugador en el equipo de su título (sin tocar equipos ajenos al mod). */
    public static void apply(ServerPlayerEntity player) {
        var scoreboard = player.server.getScoreboard();
        String holder = player.getNameForScoreboard();
        Team team = scoreboard.getScoreHolderTeam(holder);
        if (team != null && !team.getName().startsWith(TEAM_PREFIX)) return;
        Title title = current(player);
        if (title != null && !has(player, title)) title = null;
        if (title == null) {
            if (team != null) scoreboard.removeScoreHolderFromTeam(holder, team);
            return;
        }
        String name = TEAM_PREFIX + title.name().toLowerCase();
        Team target = scoreboard.getTeam(name);
        if (target == null) {
            target = scoreboard.addTeam(name);
            target.setPrefix(Text.literal("[").append(Text.translatable(title.key())).append("] ").formatted(title.color));
        }
        if (team != target) scoreboard.addScoreHolderToTeam(holder, target);
    }

    public static void init() {
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> apply(handler.getPlayer()));
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> apply(newPlayer));
    }
}
