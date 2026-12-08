package com.mimod.client;

import com.mimod.mixin.HandledScreenAccessor;
import java.util.List;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/**
 * Lista de todos los objetos a la derecha de cualquier inventario (idea de JEI): buscador, páginas y rueda;
 * clic izquierdo o R = cómo se fabrica, clic derecho o U = para qué sirve (abre {@link RecipeViewerScreen}).
 */
public final class ItemPanel {
    private static int page;
    private final MinecraftClient client;
    private final HandledScreen<?> screen;
    private final TextFieldWidget search;
    private final ButtonWidget prev, next;
    private List<ItemStack> shown;
    private int x, cols, rows;

    private ItemPanel(MinecraftClient client, HandledScreen<?> screen) {
        this.client = client;
        this.screen = screen;
        search = new TextFieldWidget(client.textRenderer, 0, 6, 10, 14, Text.translatable("screen.mimod.recipes.search"));
        search.setPlaceholder(Text.translatable("screen.mimod.recipes.search"));
        search.setText(RecipeViewerScreen.lastSearch);
        search.setChangedListener(text -> {
            RecipeViewerScreen.lastSearch = text;
            shown = RecipeViewerScreen.matching(text);
            page = 0;
        });
        shown = RecipeViewerScreen.matching(search.getText());
        prev = ButtonWidget.builder(Text.literal("<"), b -> turn(-1)).size(20, 16).build();
        next = ButtonWidget.builder(Text.literal(">"), b -> turn(1)).size(20, 16).build();
        Screens.getButtons(screen).addAll(List.of(search, prev, next));
        layout();
    }

    /** Añade el panel a {@code screen} (inventarios y contenedores, no el creativo). */
    public static void attach(MinecraftClient client, HandledScreen<?> screen) {
        if (!ClientConfig.itemPanel) return;
        ItemPanel panel = new ItemPanel(client, screen);
        ScreenEvents.beforeRender(screen).register((s, ctx, mx, my, delta) -> panel.layout());
        ScreenEvents.afterRender(screen).register((s, ctx, mx, my, delta) -> panel.render(ctx, mx, my));
        ScreenMouseEvents.allowMouseClick(screen).register((s, mx, my, button) -> panel.click(mx, my, button));
        ScreenMouseEvents.allowMouseScroll(screen).register((s, mx, my, h, v) -> {
            if (!panel.inside(mx, my)) return true;
            panel.turn(v > 0 ? -1 : 1);
            return false;
        });
        ScreenKeyboardEvents.allowKeyPress(screen).register((s, key, scancode, modifiers) -> panel.key(key, scancode, modifiers));
    }

    private int pages() {
        int perPage = Math.max(1, cols * rows);
        return Math.max(1, (shown.size() + perPage - 1) / perPage);
    }

    private void turn(int by) {
        page = Math.floorMod(page + by, pages());
    }

    /** Se recoloca en cada fotograma: el libro de recetas desplaza el inventario. */
    private void layout() {
        HandledScreenAccessor acc = (HandledScreenAccessor) screen;
        int[] grid = ItemPanelLayout.grid(screen.width, screen.height, acc.mimod$getX() + acc.mimod$getBackgroundWidth());
        x = grid[0];
        cols = grid[1];
        rows = grid[2];
        boolean visible = cols > 0;
        search.visible = prev.visible = next.visible = visible;
        if (!visible) return;
        int w = cols * ItemPanelLayout.CELL;
        search.setX(x);
        search.setWidth(w);
        int by = ItemPanelLayout.TOP + rows * ItemPanelLayout.CELL + 4;
        prev.setPosition(x, by);
        next.setPosition(x + w - 20, by);
        if (page >= pages()) page = 0;
    }

    private boolean inside(double mx, double my) {
        return cols > 0 && mx >= x && mx < x + cols * ItemPanelLayout.CELL
                && my >= ItemPanelLayout.TOP && my < ItemPanelLayout.TOP + rows * ItemPanelLayout.CELL;
    }

    private ItemStack at(double mx, double my) {
        if (!inside(mx, my)) return ItemStack.EMPTY;
        int i = page * cols * rows + (int) ((my - ItemPanelLayout.TOP) / ItemPanelLayout.CELL) * cols + (int) ((mx - x) / ItemPanelLayout.CELL);
        return i < shown.size() ? shown.get(i) : ItemStack.EMPTY;
    }

    private void render(DrawContext ctx, int mx, int my) {
        if (cols == 0) return;
        int start = page * cols * rows;
        for (int i = 0; i < cols * rows && start + i < shown.size(); i++) {
            ctx.drawItem(shown.get(start + i), x + (i % cols) * ItemPanelLayout.CELL + 1, ItemPanelLayout.TOP + (i / cols) * ItemPanelLayout.CELL + 1);
        }
        String pageText = (page + 1) + "/" + pages();
        int w = cols * ItemPanelLayout.CELL;
        ctx.drawText(client.textRenderer, pageText, x + (w - client.textRenderer.getWidth(pageText)) / 2,
                ItemPanelLayout.TOP + rows * ItemPanelLayout.CELL + 8, 0xFFFFFFFF, true);
        ItemStack hovered = at(mx, my);
        if (!hovered.isEmpty()) {
            int hx = x + (int) ((mx - x) / ItemPanelLayout.CELL) * ItemPanelLayout.CELL + 1;
            int hy = ItemPanelLayout.TOP + (int) ((my - ItemPanelLayout.TOP) / ItemPanelLayout.CELL) * ItemPanelLayout.CELL + 1;
            ctx.fill(hx, hy, hx + 16, hy + 16, 0x80FFFFFF);
            ctx.drawItemTooltip(client.textRenderer, hovered, mx, my);
        }
    }

    private void open(ItemStack stack, boolean uses) {
        if (client.player == null) return;
        client.player.closeHandledScreen();
        client.setScreen(new RecipeViewerScreen(stack.getItem(), uses));
    }

    private boolean click(double mx, double my, int button) {
        if (!search.isMouseOver(mx, my)) search.setFocused(false);
        if (!inside(mx, my)) return true;
        ItemStack stack = at(mx, my);
        if (!stack.isEmpty() && button <= 1) open(stack, button == 1);
        return false; // dentro de la lista no se tiran objetos del cursor
    }

    private boolean key(int key, int scancode, int modifiers) {
        if (search.isFocused()) {
            // Al escribir, ni la E cierra el inventario ni los números mueven objetos.
            if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_ENTER) search.setFocused(false);
            else search.keyPressed(key, scancode, modifiers);
            return false;
        }
        double mx = client.mouse.getX() * screen.width / client.getWindow().getWidth();
        double my = client.mouse.getY() * screen.height / client.getWindow().getHeight();
        ItemStack stack = at(mx, my);
        if (stack.isEmpty()) return true;
        boolean recipes = DragonRealmClient.RECIPE_KEY.matchesKey(key, scancode);
        if (!recipes && !DragonRealmClient.USES_KEY.matchesKey(key, scancode)) return true;
        open(stack, !recipes);
        return false;
    }
}
