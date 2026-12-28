package com.mimod.client;

import com.mimod.rpg.Reputation;
import com.mimod.rpg.Skills;
import com.mimod.rpg.Titles;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;

/** Progresión (I): tu personaje con su clase, título y reputación, y las siete líneas con su nivel, barra y ventaja. */
public class SkillsScreen extends MenuScreen {
    private static final Skills.Line[] LINES = Skills.Line.values();
    private static final int SIDE = 86;

    public SkillsScreen() {
        super(Tab.SKILLS);
    }

    @Override
    protected void build() {
        int listX = left() + SIDE + UiLayout.PAD;
        rows(new Rows(listX, top(), right() - listX, bottom() - top(), 28, () -> LINES.length, this::line));
        button(left(), bottom() - 16, SIDE, 16, Text.translatable("screen.mimod.title_button"), () -> ClientPlayNetworking.send(new Skills.TitlePayload()));
    }

    private void line(DrawContext ctx, int i, int x, int y, int w, int mx) {
        Skills.Progress progress = Skills.progress(client.player);
        int level = progress.level(LINES[i]), xp = progress.progress(LINES[i]), next = Skills.xpToNext(level);
        ctx.fill(x, y, x + 2, y + 24, 0xFF000000 | LINES[i].color.getColorValue());
        Ui.text(ctx, Text.translatable(LINES[i].key()), x + 7, y + 3, Ui.TEXT);
        Ui.right(ctx, Text.translatable("ui.mimod.level", level), x + w - 5, y + 3, Ui.TEXT);
        Text perk = Text.translatable(LINES[i].key() + ".desc");
        boolean fits = Ui.fit(ctx, perk, x + 7, y + 13, w - 12, Ui.MUTED);
        Ui.bar(ctx, x, y + 24, w, 2, xp / (double) next, Ui.GOOD);
        if (mx >= 0) {
            Text left = Text.translatable("ui.mimod.xp", xp, next);
            if (fits) Ui.tip(left);
            else Ui.tip(perk, left);
        }
    }

    @Override
    protected void draw(DrawContext ctx, int mx, int my) {
        int modelH = bottom() - top() - 88, y = top() + modelH + 5;
        Ui.creature(ctx, client.player, left(), top(), SIDE, modelH, mx, my);
        Titles.Title title = Titles.current(client.player);
        int points = Reputation.get(client.player), toNext = Reputation.toNext(client.player);
        Ui.fit(ctx, client.player.getName(), left(), y, SIDE, Ui.BRASS);
        Ui.fit(ctx, ClassScreen.name(ClassHud.chosen), left(), y + 10, SIDE, Ui.TEXT);
        Ui.fit(ctx, Text.translatable(title == null ? "ui.mimod.no_title" : title.key()), left(), y + 20, SIDE, Ui.MUTED);
        Ui.text(ctx, Text.translatable("ui.mimod.reputation"), left(), y + 34, Ui.MUTED);
        Ui.fit(ctx, Reputation.standing(client.player).label().copyContentOnly().append(" (" + points + ")"), left(), y + 44, SIDE,
                points < Reputation.Standing.NEUTRAL.min ? Ui.BAD : points < Reputation.Standing.FRIEND.min ? Ui.TEXT : Ui.GOOD);
        if (toNext > 0) Ui.fit(ctx, Text.translatable("ui.mimod.to_next", toNext), left(), y + 54, SIDE, Ui.MUTED);
    }
}
