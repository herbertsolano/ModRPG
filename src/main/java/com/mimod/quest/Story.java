package com.mimod.quest;

import com.mimod.quest.Quest.Chapter;
import com.mimod.quest.Quest.Type;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

/**
 * Historia principal: un arco por dimensión, con pasos encadenados. Cada paso lo cuenta un aldeano (botón «Historia»):
 * al hablar se acepta y empieza a contar; al cumplirlo se vuelve con cualquier aldeano para el siguiente. Un arco se
 * abre cuando termina el anterior.
 */
public final class Story {
    private Story() {}

    public record Arc(String key, List<Quest> steps) {}

    public static final List<Arc> ARCS = new ArrayList<>();

    static {
        arc("overworld",
                step(Type.KILL, "mimod:bandit", 3, "minecraft:emerald", 8, 80),
                step(Type.EXPLORE, "mimod:bandit_camp", 1, "minecraft:iron_ingot", 12, 100),
                step(Type.KILL, "mimod:bandit_chief", 1, "mimod:bandit_ring", 1, 200));
        arc("nether",
                step(Type.VISIT, "minecraft:the_nether", 1, "minecraft:fire_charge", 8, 80),
                step(Type.EXPLORE, "mimod:piglin_fortress", 1, "minecraft:gold_block", 2, 150),
                step(Type.KILL, "mimod:piglin_king", 1, "mimod:piglin_amulet", 1, 400));
        arc("end",
                step(Type.VISIT, "minecraft:the_end", 1, "minecraft:ender_pearl", 8, 100),
                step(Type.KILL, "minecraft:ender_dragon", 1, "mimod:ender_talisman", 1, 500));
        arc("void_lands",
                step(Type.VISIT, "mimod:void_lands", 1, "mimod:void_shard", 6, 120),
                step(Type.EXPLORE, "mimod:void_fortress", 1, "mimod:refining_crystal", 2, 250),
                step(Type.KILL, "mimod:void_lord", 1, "mimod:void_lord_ring", 1, 500));
        arc("dragon_realm",
                step(Type.VISIT, "mimod:dragon_realm", 1, "minecraft:golden_apple", 3, 120),
                step(Type.EXPLORE, "mimod:dragon_citadel", 1, "mimod:refining_crystal", 2, 250),
                step(Type.KILL, "mimod:dragon_knight", 1, "mimod:dragon_knight_belt", 1, 500));
        arc("sculk_abyss",
                step(Type.VISIT, "mimod:sculk_abyss", 1, "minecraft:echo_shard", 4, 150),
                step(Type.EXPLORE, "mimod:sculk_cathedral", 1, "mimod:refining_crystal", 3, 300),
                step(Type.KILL, "mimod:sculk_queen", 1, "mimod:sculk_amulet", 1, 600));
        arc("sky_realm",
                step(Type.VISIT, "mimod:sky_realm", 1, "mimod:roc_feather", 2, 150),
                step(Type.EXPLORE, "mimod:wind_temple", 1, "mimod:refining_crystal", 2, 250),
                step(Type.KILL, "mimod:frost_queen", 1, "mimod:frost_talisman", 1, 800));
        arc("sea_abyss",
                step(Type.VISIT, "mimod:sea_abyss", 1, "minecraft:heart_of_the_sea", 1, 150),
                step(Type.VISIT, "mimod:abyssal_trench", 1, "mimod:refining_crystal", 2, 250),
                step(Type.KILL, "mimod:leviathan", 1, "mimod:tide_pendant", 1, 800));
        arc("dusk_forest",
                step(Type.VISIT, "mimod:dusk_forest", 1, "mimod:jerky", 8, 150),
                step(Type.KILL, "mimod:naga", 1, "mimod:refining_crystal", 2, 300),
                step(Type.KILL, "mimod:dusk_lich", 1, "mimod:refining_crystal", 2, 400),
                step(Type.KILL, "mimod:minotaur_king", 1, "mimod:refining_crystal", 3, 500),
                step(Type.KILL, "mimod:hydra", 1, "mimod:refining_crystal", 3, 600),
                step(Type.KILL, "mimod:snow_queen", 1, "mimod:dusk_crown_ring", 1, 1000));
    }

    private static Quest step(Type type, String target, int count, String reward, int rewardCount, int xp) {
        return new Quest("", Chapter.EXPLORATION, type, Identifier.of(target), count, Identifier.of(reward), rewardCount, xp);
    }

    private static void arc(String key, Quest... steps) {
        List<Quest> list = new ArrayList<>();
        for (int i = 0; i < steps.length; i++) {
            Quest s = steps[i];
            list.add(new Quest("story_" + key + "_" + i, s.chapter(), s.type(), s.target(), s.count(), s.reward(), s.rewardCount(), s.xp()));
        }
        ARCS.add(new Arc(key, List.copyOf(list)));
    }

    private static List<Quest> steps;

    public static List<Quest> all() {
        if (steps == null) steps = ARCS.stream().flatMap(a -> a.steps().stream()).toList();
        return steps;
    }

    private static Quest accepted(Quest step) {
        return new Quest("accepted_" + step.id(), step.chapter(), step.type(), step.target(), 1, step.reward(), 0, 0);
    }

    /** Siguiente paso sin terminar (o null si la historia acabó). */
    public static Quest current(QuestProgress progress) {
        return all().stream().filter(q -> !progress.isDone(q)).findFirst().orElse(null);
    }

    public static boolean isAccepted(QuestProgress progress, Quest step) {
        return progress.isDone(accepted(step));
    }

    /** Pasos que cuentan progreso: el actual, si ya se aceptó hablando con un aldeano. */
    public static List<Quest> tracked(QuestProgress progress) {
        Quest q = current(progress);
        return q != null && isAccepted(progress, q) ? List.of(q) : List.of();
    }

    /** Lo que dice el aldeano: el relato del paso (y lo acepta) o cuánto falta. */
    public static Text talk(ServerPlayerEntity player) {
        QuestProgress p = QuestManager.progress(player);
        Quest q = current(p);
        if (q == null) return Text.translatable("story.mimod.end");
        String key = "story.mimod." + q.id().substring("story_".length());
        if (!isAccepted(p, q)) {
            player.setAttached(QuestManager.PROGRESS, p.with(accepted(q), 1));
            player.sendMessage(Text.translatable("story.mimod.objective", q.description()).formatted(Formatting.GOLD), false);
            return Text.translatable(key);
        }
        return Text.translatable("story.mimod.waiting", q.description(), p.get(q), q.count());
    }
}
