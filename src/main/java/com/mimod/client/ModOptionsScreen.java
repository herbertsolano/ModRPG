package com.mimod.client;

import com.mimod.config.ServerConfig;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;

/** Opciones del mod (X): a la izquierda las tuyas, a la derecha las del servidor, que solo cambia un operador. */
public class ModOptionsScreen extends MenuScreen {
    private static final ClientConfig[] MINE = ClientConfig.values();
    private static final ServerConfig.Option[] SERVER = ServerConfig.Option.values();
    private static final int ROW = 20;
    private int columnW;

    public ModOptionsScreen() {
        super(Tab.OPTIONS);
    }

    private boolean operator() {
        return client.player.hasPermissionLevel(2);
    }

    @Override
    protected void build() {
        columnW = (right() - left() - UiLayout.PAD) / 2;
        int y = top() + 13, h = bottom() - y;
        rows(new Rows(left(), y, columnW, (MINE.length + 1) * ROW, ROW, () -> MINE.length + 1, (ctx, i, x, ry, w, mx) -> {
            if (i < MINE.length) option(ctx, MINE[i].key, x, ry, w, mx, null, MINE[i].on());
            else option(ctx, "durability", x, ry, w, mx, Text.translatable("tooltip.mimod.durability_mode." + ClientConfig.durability.name().toLowerCase()), false);
        })).choose(i -> false, i -> {
            if (i < MINE.length) MINE[i].toggle();
            else ClientConfig.nextDurability();
        });
        Rows server = rows(new Rows(right() - columnW, y, columnW, h, ROW, () -> SERVER.length, (ctx, i, x, ry, w, mx) -> {
            int value = ServerConfig.get(SERVER[i]);
            option(ctx, SERVER[i].key, x, ry, w, mx, SERVER[i].toggle() ? null : Text.literal(String.valueOf(value)), value != 0);
        }));
        if (operator()) server.choose(i -> false,
                i -> ClientPlayNetworking.send(new ServerConfig.SetPayload(i, SERVER[i].next(ServerConfig.get(SERVER[i])))));
    }

    /** Nombre a la izquierda y, a la derecha, su valor o un interruptor si {@code value} es null. */
    private void option(DrawContext ctx, String key, int x, int y, int w, int mx, Text value, boolean on) {
        Text name = Text.translatable("options.mimod." + key);
        int control = value == null ? 18 : textRenderer.getWidth(value);
        if (!Ui.fit(ctx, name, x + 5, y + 5, w - 15 - control, Ui.TEXT) && mx >= 0) Ui.tip(name);
        if (value == null) Ui.toggle(ctx, x + w - 23, y + 4, on);
        else Ui.right(ctx, value, x + w - 5, y + 5, Ui.BRASS);
    }

    @Override
    protected void draw(DrawContext ctx, int mx, int my) {
        Ui.text(ctx, Text.translatable("options.mimod.client"), left(), top() + 1, Ui.BRASS);
        Ui.text(ctx, Text.translatable("options.mimod.server"), right() - columnW, top() + 1, Ui.BRASS);
        if (!operator()) Ui.wrap(ctx, Text.translatable("options.mimod.op_only"), left(), top() + 19 + (MINE.length + 1) * ROW, columnW, Ui.MUTED);
    }
}
