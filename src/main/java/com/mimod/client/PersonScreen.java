package com.mimod.client;

import com.mimod.Channel;
import com.mimod.village.Order;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

import java.util.List;

/** Diálogo con una persona: su figura a la izquierda, sus datos a la derecha y debajo lo que puedes hacer con ella. */
abstract class PersonScreen extends MenuScreen {
    private static final int FIGURE = 58, INFO = 74, ROW = 18;
    protected final int id;
    private final Channel<Order> orders;
    private final int cols;
    private final List<Deed> deeds;

    /** Botón que pide {@code action} a la persona. */
    protected record Deed(String text, boolean enabled, String action, Object... args) {}

    protected PersonScreen(Channel<Order> orders, int id, Text name, Item icon, int cols, List<Deed> deeds) {
        super(null, name, new ItemStack(icon), 256, UiLayout.HEAD + INFO + 3 * UiLayout.PAD + (deeds.size() + cols - 1) / cols * ROW - 2);
        this.orders = orders;
        this.id = id;
        this.cols = cols;
        this.deeds = deeds;
    }

    protected abstract void info(DrawContext ctx, int x, int y, int w);

    @Override
    protected void build() {
        int all = right() - left() + 2;
        for (int i = 0; i < deeds.size(); i++) {
            Deed deed = deeds.get(i);
            int from = all * (i % cols) / cols, to = all * (i % cols + 1) / cols;
            button(left() + from, top() + INFO + UiLayout.PAD + i / cols * ROW, to - from - 2, ROW - 2, Text.translatable(deed.text(), deed.args()),
                    () -> orders.send(new Order(id, deed.action()))).enable(deed.enabled());
        }
    }

    @Override
    protected void draw(DrawContext ctx, int mx, int my) {
        Ui.creature(ctx, client.world.getEntityById(id) instanceof LivingEntity entity ? entity : null, left(), top(), FIGURE, INFO, mx, my);
        info(ctx, left() + FIGURE + 8, top() + 1, right() - left() - FIGURE - 8);
    }
}
