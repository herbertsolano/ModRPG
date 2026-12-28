package com.mimod.client;

import com.mimod.mixin.HandledScreenAccessor;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;

import java.util.List;

/**
 * Buscador con todos los objetos del juego debajo (idea de JEI): en el visor de recetas y a la derecha de cualquier inventario.
 * La búsqueda y la posición se recuerdan de una pantalla a otra.
 */
final class ItemPanel {
    private static final Scroll SCROLL = new Scroll(UiLayout.CELL);
    private static String search = "";
    private static List<ItemStack> all;
    final ItemGrid grid;
    final Ui.Field field;

    ItemPanel(ItemGrid.Click click) {
        grid = new ItemGrid(0, 0, 1, 1, SCROLL, click);
        field = new Ui.Field(0, 0, 10, 14, Text.translatable("screen.mimod.recipes.search"), search, text -> {
            search = text;
            SCROLL.pos = 0;
            filter();
        });
        filter();
    }

    private void filter() {
        if (all == null) all = Registries.ITEM.stream().filter(i -> i != Items.AIR).map(ItemStack::new).toList();
        grid.show(all.stream().filter(stack -> ItemGrid.matches(stack, search)).toList());
    }

    /** El buscador en (x, y) y la lista debajo; con 0 columnas se oculta. */
    void place(int x, int y, int cols, int rows) {
        field.visible = grid.visible = cols > 0;
        if (cols == 0) return;
        field.setDimensionsAndPosition(cols * UiLayout.CELL, 14, x, y);
        grid.resize(x, y + 18, cols, rows);
    }

    /** Lo añade a la derecha de un inventario; se recoloca en cada fotograma porque el libro de recetas lo desplaza. */
    static void attach(HandledScreen<?> screen) {
        ItemPanel panel = new ItemPanel((i, stack, button) -> {
            if (!stack.isEmpty()) RecipeViewerScreen.open(stack.getItem(), button == 1);
        });
        HandledScreenAccessor at = (HandledScreenAccessor) screen;
        ScreenEvents.beforeRender(screen).register((s, ctx, mx, my, delta) -> {
            int[] area = UiLayout.itemPanel(s.width, s.height, at.mimod$getX() + at.mimod$getBackgroundWidth());
            panel.place(area[0], area[1], area[2], area[3]);
        });
        panel.place(0, 0, 0, 0);
        Screens.getButtons(screen).addAll(List.of(panel.field, panel.grid));
        ScreenEvents.afterRender(screen).register((s, ctx, mx, my, delta) -> Ui.showTip(ctx, mx, my));
        ScreenMouseEvents.allowMouseClick(screen).register((s, mx, my, button) -> {
            Ui.Field.release(s, mx, my);
            return true;
        });
        // soltar el botón sobre la lista no tira al suelo lo que lleva el cursor
        ScreenMouseEvents.allowMouseRelease(screen).register((s, mx, my, button) -> !panel.grid.isMouseOver(mx, my));
    }
}
