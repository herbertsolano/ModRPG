package com.mimod.client;

import com.mimod.quest.Quest;
import com.mimod.quest.QuestManager;
import com.mimod.quest.QuestProgress;
import com.mimod.quest.Quests;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Language;
import net.minecraft.util.math.MathHelper;

import java.util.List;

/** Pantalla de misiones: capítulos a la izquierda, misiones con barra de progreso y recompensa a la derecha. */
public class QuestScreen extends Screen {
    private static final int BG = 0xE0141019, BORDER = 0xFF6A4CA0, SELECTED = 0x50A070FF, HOVER = 0x28FFFFFF;
    private static final int BAR_BG = 0xFF2A2833, BAR = 0xFFE0B040, BAR_DONE = 0xFF55D060, DONE_ROW = 0x2055D060;
    private static final int SIDEBAR = 132, ROW = 26, CHAPTER_ROW = 22;

    private static Quest.Chapter selected = Quest.Chapter.SURVIVAL;
    private int left, top, panelW, panelH, scroll;

    public QuestScreen() {
        super(Text.translatable("screen.mimod.quests"));
    }

    @Override
    protected void init() {
        panelW = Math.min(width - 16, 410);
        panelH = Math.min(height - 16, 240);
        left = (width - panelW) / 2;
        top = (height - panelH) / 2;
        // A la derecha del título: abre la guía
        addDrawableChild(net.minecraft.client.gui.widget.ButtonWidget.builder(Text.translatable("guide.mimod.button"),
                b -> net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new com.mimod.quest.Guide.RequestPayload()))
                .dimensions(left + 8 + textRenderer.getWidth(title.copy().formatted(Formatting.BOLD)) + 8, top + 3, 44, 14).build());
    }

    private QuestProgress progress() {
        return client.player == null ? QuestProgress.EMPTY : client.player.getAttachedOrElse(QuestManager.PROGRESS, QuestProgress.EMPTY);
    }

    private List<Quest> chapterQuests(Quest.Chapter chapter) {
        return Quests.active(Quests.day(client.world)).stream().filter(q -> q.chapter() == chapter).toList();
    }

    private int listX() { return left + SIDEBAR + 6; }
    private int listY() { return top + 34; }
    private int listW() { return panelW - SIDEBAR - 12; }
    private int listH() { return panelH - 40; }
    private int maxScroll() { return Math.max(0, chapterQuests(selected).size() * ROW - listH()); }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        QuestProgress progress = progress();

        ctx.fill(left, top, left + panelW, top + panelH, BG);
        ctx.drawBorder(left, top, panelW, panelH, BORDER);

        // Cabecera: título y progreso total.
        long done = Quests.ALL.stream().filter(progress::isDone).count();
        ctx.drawText(textRenderer, title.copy().formatted(Formatting.GOLD, Formatting.BOLD), left + 8, top + 7, 0xFFFFFF, true);
        Text total = Text.translatable("screen.mimod.quests.total", done, Quests.ALL.size());
        ctx.drawText(textRenderer, total, left + panelW - 8 - textRenderer.getWidth(total), top + 7, 0xC0C0C0, true);
        bar(ctx, left + 8, top + 19, panelW - 16, 5, done, Quests.ALL.size());
        ctx.fill(left + SIDEBAR, top + 30, left + SIDEBAR + 1, top + panelH - 6, BORDER);

        // Capítulos.
        Quest.Chapter[] chapters = Quest.Chapter.values();
        for (int i = 0; i < chapters.length; i++) {
            Quest.Chapter chapter = chapters[i];
            int x = left + 4, y = top + 32 + i * CHAPTER_ROW, w = SIDEBAR - 8;
            List<Quest> quests = chapterQuests(chapter);
            long chapterDone = quests.stream().filter(progress::isDone).count();
            if (chapter == selected) ctx.fill(x, y, x + w, y + CHAPTER_ROW - 2, SELECTED);
            else if (inside(mouseX, mouseY, x, y, w, CHAPTER_ROW - 2)) ctx.fill(x, y, x + w, y + CHAPTER_ROW - 2, HOVER);
            ctx.drawItem(chapter.icon(), x + 2, y + 4);
            ctx.drawText(textRenderer, trim(chapter.title(), w - 24), x + 21, y + 3,
                    chapterDone == quests.size() ? 0x7CFF7C : 0xFFFFFF, true);
            bar(ctx, x + 21, y + 14, w - 46, 4, chapterDone, quests.size());
            ctx.drawText(textRenderer, chapterDone + "/" + quests.size(), x + w - 22, y + 12, 0xA0A0A0, false);
        }

        // Misiones del capítulo (con desplazamiento).
        scroll = MathHelper.clamp(scroll, 0, maxScroll());
        ItemStack hoveredReward = null;
        Quest hoveredQuest = null;
        int x = listX(), w = listW();
        ctx.enableScissor(x, listY(), x + w, listY() + listH());
        List<Quest> quests = chapterQuests(selected);
        for (int i = 0; i < quests.size(); i++) {
            Quest quest = quests.get(i);
            int y = listY() + i * ROW - scroll;
            if (y + ROW < listY() || y > listY() + listH()) continue;
            boolean isDone = progress.isDone(quest);
            int value = progress.get(quest);
            if (isDone) ctx.fill(x, y, x + w, y + ROW - 2, DONE_ROW);
            else if (inside(mouseX, mouseY, x, Math.max(y, listY()), w, ROW - 2)) ctx.fill(x, y, x + w, y + ROW - 2, HOVER);

            ctx.drawItem(quest.icon(), x + 3, y + 4);
            Text description = isDone ? Text.literal("✔ ").formatted(Formatting.GREEN).append(quest.description().copy().formatted(Formatting.GRAY))
                    : quest.description();
            ctx.drawText(textRenderer, trim(description, w - 50), x + 23, y + 3, 0xFFFFFF, true);
            bar(ctx, x + 23, y + 15, w - 86, 5, value, quest.count());
            ctx.drawText(textRenderer, value + "/" + quest.count(), x + w - 60, y + 14, isDone ? 0x7CFF7C : 0xE0E0E0, false);

            ItemStack reward = quest.rewardStack();
            int rx = x + w - 21, ry = y + 4;
            ctx.drawItem(reward, rx, ry);
            ctx.drawItemInSlot(textRenderer, reward, rx, ry);
            if (inside(mouseX, mouseY, rx, ry, 16, 16) && mouseY >= listY() && mouseY < listY() + listH()) {
                hoveredReward = reward;
                hoveredQuest = quest;
            }
        }
        ctx.disableScissor();
        if (quests.size() * ROW > listH()) {
            int trackH = listH(), thumbH = Math.max(12, trackH * trackH / (quests.size() * ROW));
            int thumbY = listY() + (trackH - thumbH) * scroll / Math.max(1, maxScroll());
            ctx.fill(left + panelW - 5, thumbY, left + panelW - 3, thumbY + thumbH, BORDER);
        }

        if (hoveredReward != null) {
            List<Text> lines = new java.util.ArrayList<>(getTooltipFromItem(client, hoveredReward));
            lines.add(0, Text.translatable("screen.mimod.quests.reward").formatted(Formatting.GOLD));
            lines.add(Text.translatable("screen.mimod.quests.xp", hoveredQuest.xp()).formatted(Formatting.GREEN));
            ctx.drawTooltip(textRenderer, lines, mouseX, mouseY);
        }
    }

    private void bar(DrawContext ctx, int x, int y, int w, int h, long value, long max) {
        ctx.fill(x, y, x + w, y + h, BAR_BG);
        int filled = (int) (w * Math.min(value, max) / Math.max(1, max));
        if (filled > 0) ctx.fill(x, y, x + filled, y + h, value >= max ? BAR_DONE : BAR);
    }

    private net.minecraft.text.OrderedText trim(Text text, int width) {
        return Language.getInstance().reorder(textRenderer.trimToWidth(text, width));
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        Quest.Chapter[] chapters = Quest.Chapter.values();
        for (int i = 0; i < chapters.length; i++) {
            if (inside(mouseX, mouseY, left + 4, top + 32 + i * CHAPTER_ROW, SIDEBAR - 8, CHAPTER_ROW - 2)) {
                selected = chapters[i];
                scroll = 0;
                client.getSoundManager().play(net.minecraft.client.sound.PositionedSoundInstance.master(
                        net.minecraft.sound.SoundEvents.UI_BUTTON_CLICK, 1.0F));
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        scroll = MathHelper.clamp(scroll - (int) (vertical * ROW), 0, maxScroll());
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (DragonRealmClient.QUEST_KEY.matchesKey(keyCode, scanCode)) {
            close();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
