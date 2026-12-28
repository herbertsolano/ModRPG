package com.mimod.client;

import com.mimod.village.VillagerLife.Action;
import com.mimod.village.VillagerLife.ActionPayload;
import com.mimod.village.VillagerLife.MenuPayload;
import com.mimod.village.VillagerLife.Personality;
import com.mimod.village.VillagerLife.Tier;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.Items;
import net.minecraft.text.Text;

import java.util.List;

/** Menú del aldeano: quién es, cómo te quiere, lo último que dijo y lo que puedes hacer con él. */
public class VillagerMenuScreen extends PersonScreen {
    private final MenuPayload data;

    public VillagerMenuScreen(MenuPayload data) {
        super(data.entity(), data.name(), Items.POPPY, 3, List.of(deed(data, Action.TALK, 0), deed(data, Action.GREET, 0), deed(data, Action.JOKE, 0),
                deed(data, Action.GIFT, 0), deed(data, Action.TRADE, -1), deed(data, Action.STORY, -1),
                deed(data, Action.HIRE, MenuPayload.CAN_HIRE), deed(data, Action.FLIRT, MenuPayload.CAN_FLIRT), deed(data, Action.PROPOSE, MenuPayload.CAN_PROPOSE),
                deed(data, Action.CHILD, MenuPayload.CAN_CHILD), deed(data, Action.DIVORCE, MenuPayload.MARRIED)));
        this.data = data;
    }

    /** {@code need} = marca que la permite; 0 = siempre, -1 = solo con adultos. */
    private static Deed deed(MenuPayload data, Action action, int need) {
        boolean enabled = need == 0 || (need < 0 ? (data.flags() & MenuPayload.BABY) == 0 : (data.flags() & need) != 0);
        return new Deed("villager.mimod.action." + action.name().toLowerCase(), enabled, new ActionPayload(data.entity(), action.name()));
    }

    public int entity() {
        return id;
    }

    @Override
    protected void info(DrawContext ctx, int x, int y, int w) {
        Text tier = (data.flags() & MenuPayload.MARRIED) != 0 ? Text.translatable("villager.mimod.married") : Tier.of(data.relation()).label();
        Ui.fit(ctx, Text.translatable("villager.mimod.info", Personality.valueOf(data.personality()).label(), tier), x, y, w, Ui.MUTED);
        // relación de -100 a 100: la barra sale del centro hacia el lado bueno o el malo
        int barW = w - 34, middle = x + barW / 2, end = middle + data.relation() * barW / 200;
        Ui.bar(ctx, x, y + 13, barW, 4, 0, Ui.GOOD);
        ctx.fill(middle, y + 13, end, y + 17, data.relation() < 0 ? Ui.BAD : Ui.GOOD);
        ctx.fill(middle, y + 12, middle + 1, y + 18, Ui.LINE);
        Ui.right(ctx, Text.literal(data.relation() + " ❤"), x + w, y + 11, Ui.TEXT);
        Ui.wrap(ctx, data.line(), x, y + 25, w, Ui.TEXT);
    }
}
