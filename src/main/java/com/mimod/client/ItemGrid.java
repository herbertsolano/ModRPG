package com.mimod.client;

import com.mimod.mixin.HandledScreenAccessor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;

import java.util.List;
import java.util.Locale;
import java.util.function.IntFunction;

/** Cuadrícula de objetos con desplazamiento: visor de recetas, lista junto a los inventarios y terminal de almacenamiento. */
public final class ItemGrid extends ClickableWidget {
    /** Pulsación en una casilla: {@code stack} vacío si no hay objeto. */
    @FunctionalInterface
    public interface Click {
        void on(int index, ItemStack stack, int button);
    }

    private static final int CELL = UiLayout.CELL;
    public final Scroll scroll;
    private final Click click;
    private List<ItemStack> items = List.of();
    /** Cantidad que se ve en la casilla y línea que añade a la descripción (null = nada). */
    private IntFunction<String> count = i -> null;
    private IntFunction<Text> detail = i -> null;
    private boolean slots;

    public ItemGrid(int x, int y, int cols, int rows, Click click) {
        this(x, y, cols, rows, new Scroll(CELL), click);
    }

    public ItemGrid(int x, int y, int cols, int rows, Scroll scroll, Click click) {
        super(x, y, 0, 0, Text.empty());
        this.scroll = scroll;
        resize(x, y, cols, rows);
        this.click = click;
    }

    /** Por nombre o, con «@» delante, por mod (p. ej. «@mimod»). */
    static boolean matches(ItemStack stack, String query) {
        String q = query.toLowerCase(Locale.ROOT).trim();
        return q.isEmpty() || (q.startsWith("@") ? Registries.ITEM.getId(stack.getItem()).getNamespace().contains(q.substring(1))
                : stack.getName().getString().toLowerCase(Locale.ROOT).contains(q));
    }

    public ItemGrid resize(int x, int y, int cols, int rows) {
        setDimensionsAndPosition(cols * CELL + 2 + Scroll.WIDTH, rows * CELL, x, y);
        return this;
    }

    public void show(List<ItemStack> items) {
        this.items = items;
    }

    /** Con ranuras dibujadas. */
    public ItemGrid slots() {
        slots = true;
        return this;
    }

    public ItemGrid counted(IntFunction<String> count, IntFunction<Text> detail) {
        this.count = count;
        this.detail = detail;
        return slots();
    }

    private int cols() {
        return Math.max(1, width / CELL);
    }

    /** Índice de la casilla bajo el ratón (puede pasar del último objeto) o -1 si está fuera. */
    private int at(double mx, double my) {
        int col = (int) (mx - getX()) / CELL;
        return !isMouseOver(mx, my) || col >= cols() ? -1 : (scroll.pos + (int) (my - getY())) / CELL * cols() + col;
    }

    private ItemStack get(int index) {
        return index >= 0 && index < items.size() ? items.get(index) : ItemStack.EMPTY;
    }

    private ItemStack hovered(double mx, double my) {
        return get(at(mx, my));
    }

    @Override
    protected void renderWidget(DrawContext ctx, int mx, int my, float delta) {
        int cols = cols(), hover = at(mx, my);
        scroll.fit(getRight() - Scroll.WIDTH, getY(), height, (items.size() + cols - 1) / cols * CELL);
        for (int i = 0; i < cols * (height / CELL); i++) {
            int index = scroll.pos / CELL * cols + i, x = getX() + i % cols * CELL + 1, y = getY() + i / cols * CELL + 1;
            if (slots) Ui.slot(ctx, x, y);
            ItemStack stack = get(index);
            if (index == hover && (slots || !stack.isEmpty())) ctx.fill(x, y, x + 16, y + 16, Ui.HOVER);
            if (stack.isEmpty()) continue;
            ctx.drawItem(stack, x, y);
            String text = count.apply(index);
            if (slots) ctx.drawItemInSlot(Ui.font(), stack, x, y, text == null ? null : "");
            if (text != null) small(ctx, text, x + 16, y + 12);
            if (index != hover || !MinecraftClient.getInstance().player.currentScreenHandler.getCursorStack().isEmpty()) continue;
            Text more = detail.apply(index);
            if (more == null) Ui.tip(stack, null);
            else Ui.tip(stack, null, more);
        }
        scroll.draw(ctx, mx, my);
    }

    /** Texto a media escala que acaba en {@code right}: caben «1.5k» y «128». */
    private static void small(DrawContext ctx, String text, int right, int y) {
        var matrices = ctx.getMatrices();
        matrices.push();
        matrices.translate(right, y, 200);
        matrices.scale(0.5F, 0.5F, 1);
        ctx.drawText(Ui.font(), text, -Ui.font().getWidth(text), 0, Ui.TEXT, true);
        matrices.pop();
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (!isMouseOver(mx, my) || button > 1) return false;
        if (button == 0 && scroll.grab(mx, my)) return true;
        int index = at(mx, my);
        if (index >= 0) click.on(index, get(index), button);
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        return scroll.wheel(Math.signum(vertical), CELL);
    }

    @Override
    protected void appendClickableNarrations(NarrationMessageBuilder builder) {
        appendDefaultNarrations(builder);
    }

    /** R o U sobre cualquier objeto (en una lista del mod o en una ranura): su receta o sus usos. */
    static boolean lookUp(Screen screen, int key, int scan) {
        boolean uses = Keys.USES.matchesKey(key, scan);
        if (!uses && !Keys.RECIPES.matchesKey(key, scan)) return false;
        if (screen.getFocused() instanceof TextFieldWidget field && field.isActive()) return false;
        MinecraftClient client = MinecraftClient.getInstance();
        double scale = client.getWindow().getScaleFactor(), mx = client.mouse.getX() / scale, my = client.mouse.getY() / scale;
        ItemStack stack = screen.children().stream().filter(e -> e instanceof ItemGrid).map(e -> ((ItemGrid) e).hovered(mx, my))
                .filter(s -> !s.isEmpty()).findFirst().orElse(ItemStack.EMPTY);
        if (stack.isEmpty() && screen instanceof HandledScreen && ((HandledScreenAccessor) screen).mimod$getFocusedSlot() instanceof Slot slot) stack = slot.getStack();
        if (stack.isEmpty()) return false;
        RecipeViewerScreen.open(stack.getItem(), uses);
        return true;
    }
}
