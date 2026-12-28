package com.mimod.client;

import com.mimod.quest.Quest;
import com.mimod.quest.QuestManager;
import com.mimod.quest.QuestProgress;
import com.mimod.quest.Quests;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.List;

/** Misiones (J): capítulos a la izquierda y, a la derecha, cada misión con su progreso y su premio. */
public class QuestScreen extends MenuScreen {
    private static final Quest.Chapter[] CHAPTERS = Quest.Chapter.values();
    private static Quest.Chapter selected = Quest.Chapter.SURVIVAL;
    private List<List<Quest>> quests = List.of();
    private Rows list;

    public QuestScreen() {
        super(Tab.QUESTS);
    }

    private QuestProgress progress() {
        return client.player.getAttachedOrElse(QuestManager.PROGRESS, QuestProgress.EMPTY);
    }

    @Override
    protected Text summary() {
        return Text.translatable("screen.mimod.quests.total", Quests.ALL.stream().filter(progress()::isDone).count(), Quests.ALL.size());
    }

    @Override
    protected void build() {
        List<Quest> active = Quests.active(Quests.day(client.world));
        quests = List.of(CHAPTERS).stream().map(c -> active.stream().filter(q -> q.chapter() == c).toList()).toList();
        int side = Math.min(128, w * 2 / 5);
        rows(new Rows(left(), top(), side, bottom() - top(), 22, () -> CHAPTERS.length, this::chapter).choose(i -> CHAPTERS[i] == selected, i -> {
            selected = CHAPTERS[i];
            list.scroll.pos = 0;
        }));
        list = rows(new Rows(left() + side + UiLayout.PAD, top(), right() - left() - side - UiLayout.PAD, bottom() - top(), 27,
                () -> quests.get(selected.ordinal()).size(), this::quest));
    }

    private void chapter(DrawContext ctx, int i, int x, int y, int w, int mx) {
        List<Quest> all = quests.get(i);
        int done = (int) all.stream().filter(progress()::isDone).count();
        boolean complete = done == all.size();
        ctx.drawItem(CHAPTERS[i].icon(), x + 4, y + 2);
        if (!Ui.fit(ctx, CHAPTERS[i].title(), x + 23, y + 3, w - 26, complete ? Ui.GOOD : Ui.TEXT) && mx >= 0) Ui.tip(CHAPTERS[i].title());
        Text count = Text.literal(done + "/" + all.size());
        int numbers = Math.max(24, textRenderer.getWidth(count));
        Ui.bar(ctx, x + 23, y + 14, w - 31 - numbers, 3, done / (double) Math.max(1, all.size()), complete ? Ui.GOOD : Ui.BRASS);
        Ui.right(ctx, count, x + w - 4, y + 12, Ui.MUTED);
    }

    private void quest(DrawContext ctx, int i, int x, int y, int w, int mx) {
        Quest quest = quests.get(selected.ordinal()).get(i);
        boolean done = progress().isDone(quest);
        int value = progress().get(quest);
        ctx.drawItem(quest.icon(), x + 4, y + 4);
        Text name = done ? Text.literal("✔ ").append(quest.description()) : quest.description();
        boolean fits = Ui.fit(ctx, name, x + 24, y + 4, w - 48, done ? Ui.GOOD : Ui.TEXT);
        Text count = Text.literal(value + "/" + quest.count());
        int numbers = Math.max(30, textRenderer.getWidth(count));
        Ui.bar(ctx, x + 24, y + 17, w - 54 - numbers, 3, value / (double) quest.count(), done ? Ui.GOOD : Ui.BRASS);
        Ui.right(ctx, count, x + w - 25, y + 15, Ui.MUTED);
        ItemStack reward = quest.rewardStack();
        Ui.slot(ctx, x + w - 19, y + 4);
        ctx.drawItem(reward, x + w - 19, y + 4);
        ctx.drawItemInSlot(textRenderer, reward, x + w - 19, y + 4);
        if (mx >= x + w - 20) Ui.tip(reward, Text.translatable("screen.mimod.quests.reward").formatted(Formatting.GOLD),
                Text.translatable("screen.mimod.quests.xp", quest.xp()).formatted(Formatting.GREEN));
        else if (mx >= 0 && !fits) Ui.tip(quest.description());
    }
}
