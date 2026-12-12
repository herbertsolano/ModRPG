package com.mimod.client;

import com.mimod.storage.Storage;
import com.mimod.storage.StorageNetwork;
import com.mimod.storage.StorageScreenHandler;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Cuadrícula con todo lo que hay en la red, buscador y desplazamiento; el inventario del jugador abajo. */
public class StorageScreen extends HandledScreen<StorageScreenHandler> {
    /** Último contenido recibido del servidor. */
    public static List<StorageNetwork.Entry> contents = List.of();
    private static final int CELL = 18;
    private TextFieldWidget search;
    private int scrollRow;

    public StorageScreen(StorageScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        contents = List.of(); // el servidor manda el de este terminal justo después de abrir
        backgroundHeight = 222;
        playerInventoryTitleY = StorageScreenHandler.INVENTORY_Y - 11;
    }

    @Override
    protected void init() {
        super.init();
        addDrawableChild(net.minecraft.client.gui.widget.ButtonWidget.builder(sortLabel(), b -> {
            sortByName = !sortByName;
            b.setMessage(sortLabel());
        }).dimensions(x + 158, y + 4, 12, 12).tooltip(net.minecraft.client.gui.tooltip.Tooltip.of(
                Text.translatable("screen.mimod.storage.sort"))).build());
        search = new TextFieldWidget(textRenderer, x + 82, y + 5, 74, 10, Text.translatable("screen.mimod.storage.search"));
        search.setPlaceholder(Text.translatable("screen.mimod.storage.search").formatted(Formatting.DARK_GRAY));
        search.setMaxLength(40);
        search.setChangedListener(text -> scrollRow = 0);
        addDrawableChild(search);
    }

    /** Orden de la cuadrícula: por cantidad (como llega del servidor) o por nombre. Se recuerda mientras dura la partida. */
    private static boolean sortByName = false;

    private static Text sortLabel() {
        return Text.literal(sortByName ? "A" : "#");
    }

    /** Busca por nombre; con «@» delante, por mod (p. ej. «@mimod»). */
    private List<StorageNetwork.Entry> visible() {
        String filter = search == null ? "" : search.getText().toLowerCase(Locale.ROOT);
        List<StorageNetwork.Entry> list = new ArrayList<>();
        for (StorageNetwork.Entry e : contents) {
            boolean match = filter.isEmpty() || (filter.startsWith("@")
                    ? net.minecraft.registry.Registries.ITEM.getId(e.stack().getItem()).getNamespace().startsWith(filter.substring(1))
                    : e.stack().getName().getString().toLowerCase(Locale.ROOT).contains(filter));
            if (match) list.add(e);
        }
        if (sortByName) list.sort(java.util.Comparator.comparing(e -> e.stack().getName().getString()));
        return list;
    }

    private int maxScroll() {
        int rows = (visible().size() + StorageScreenHandler.COLUMNS - 1) / StorageScreenHandler.COLUMNS;
        return Math.max(0, rows - StorageScreenHandler.ROWS);
    }

    /** Índice en {@link #visible()} bajo el ratón, -2 si está en la cuadrícula pero vacío, -1 si fuera. */
    private int cellAt(double mouseX, double mouseY) {
        int gx = (int) Math.floor((mouseX - x - StorageScreenHandler.GRID_X) / CELL);
        int gy = (int) Math.floor((mouseY - y - StorageScreenHandler.GRID_Y) / CELL);
        if (gx < 0 || gy < 0 || gx >= StorageScreenHandler.COLUMNS || gy >= StorageScreenHandler.ROWS) return -1;
        int index = (scrollRow + gy) * StorageScreenHandler.COLUMNS + gx;
        return index < visible().size() ? index : -2;
    }

    /** Cantidad a media escala en la esquina, como en los sistemas de almacenamiento: caben "1.5k" y "128". */
    private void drawSmallCount(DrawContext ctx, String count, int cx, int cy) {
        var matrices = ctx.getMatrices();
        matrices.push();
        matrices.translate(cx + 16, cy + 16, 200);
        matrices.scale(0.5f, 0.5f, 1);
        ctx.drawText(textRenderer, count, -textRenderer.getWidth(count), -8, 0xFFFFFF, true);
        matrices.pop();
    }

    private static String shortCount(int count) {
        if (count < 1000) return String.valueOf(count);
        if (count < 1_000_000) return String.format(Locale.ROOT, count < 10_000 ? "%.1fk" : "%.0fk", count / 1000.0);
        return String.format(Locale.ROOT, "%.1fM", count / 1_000_000.0);
    }

    @Override
    protected void drawBackground(DrawContext ctx, float delta, int mouseX, int mouseY) {
        GuiDraw.container(ctx, handler, x, y, backgroundWidth, backgroundHeight);
        scrollRow = MathHelper.clamp(scrollRow, 0, maxScroll());
        List<StorageNetwork.Entry> list = visible();
        for (int row = 0; row < StorageScreenHandler.ROWS; row++) {
            for (int col = 0; col < StorageScreenHandler.COLUMNS; col++) {
                int cx = x + StorageScreenHandler.GRID_X + col * CELL, cy = y + StorageScreenHandler.GRID_Y + row * CELL;
                GuiDraw.slot(ctx, cx, cy);
                int index = (scrollRow + row) * StorageScreenHandler.COLUMNS + col;
                if (index >= list.size()) continue;
                StorageNetwork.Entry e = list.get(index);
                ctx.drawItem(e.stack(), cx, cy);
                ctx.drawItemInSlot(textRenderer, e.stack(), cx, cy, "");
                if (e.count() > 1) drawSmallCount(ctx, shortCount(e.count()), cx, cy);
            }
        }
        if (maxScroll() > 0) {
            int trackY = y + StorageScreenHandler.GRID_Y, trackH = StorageScreenHandler.ROWS * CELL;
            int thumbH = Math.max(8, trackH * StorageScreenHandler.ROWS / (StorageScreenHandler.ROWS + maxScroll()));
            int thumbY = trackY + (trackH - thumbH) * scrollRow / maxScroll();
            ctx.fill(x + backgroundWidth - 6, thumbY, x + backgroundWidth - 4, thumbY + thumbH, 0xFF555555);
        }
    }

    @Override
    protected void drawForeground(DrawContext ctx, int mouseX, int mouseY) {
        ctx.drawText(textRenderer, title, titleX, titleY, 0x404040, false);
        ctx.drawText(textRenderer, playerInventoryTitle, playerInventoryTitleX, playerInventoryTitleY, 0x404040, false);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        int index = cellAt(mouseX, mouseY);
        if (index >= 0 && handler.getCursorStack().isEmpty()) {
            StorageNetwork.Entry e = visible().get(index);
            List<Text> lines = new ArrayList<>(getTooltipFromItem(client, e.stack()));
            lines.add(Text.translatable("screen.mimod.storage.count", e.count()).formatted(Formatting.GRAY));
            ctx.drawTooltip(textRenderer, lines, mouseX, mouseY);
        } else {
            drawMouseoverTooltip(ctx, mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int index = cellAt(mouseX, mouseY);
        if (index != -1 && (button == 0 || button == 1)) {
            ItemStack prototype = index >= 0 ? visible().get(index).stack() : ItemStack.EMPTY;
            if (!prototype.isEmpty() || !handler.getCursorStack().isEmpty()) {
                ClientPlayNetworking.send(new Storage.ClickPayload(handler.getCursorStack().isEmpty() ? prototype : ItemStack.EMPTY,
                        button, Screen.hasShiftDown()));
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        scrollRow = MathHelper.clamp(scrollRow - (int) Math.signum(vertical), 0, maxScroll());
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (search.isFocused() && keyCode != GLFW.GLFW_KEY_ESCAPE) {
            search.keyPressed(keyCode, scanCode, modifiers);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
