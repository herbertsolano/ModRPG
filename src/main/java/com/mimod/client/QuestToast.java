package com.mimod.client;

import com.mimod.quest.Quest;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.toast.Toast;
import net.minecraft.client.toast.ToastManager;
import net.minecraft.text.Text;

/** Aviso emergente al completar una misión. */
public record QuestToast(Quest quest) implements Toast {
    @Override
    public Visibility draw(DrawContext ctx, ToastManager manager, long startTime) {
        Ui.frame(ctx, 0, 0, getWidth(), getHeight(), Ui.PANEL | 0xFF000000, Ui.LINE);
        ctx.fill(0, 0, 2, getHeight(), Ui.BRASS);
        ctx.drawItem(quest.icon(), 8, 8);
        Ui.text(ctx, Text.translatable("quest.mimod.toast"), 30, 7, Ui.BRASS);
        Ui.fit(ctx, quest.description(), 30, 18, getWidth() - 36, Ui.TEXT);
        return startTime >= 5000L * manager.getNotificationDisplayTimeMultiplier() ? Visibility.HIDE : Visibility.SHOW;
    }
}
