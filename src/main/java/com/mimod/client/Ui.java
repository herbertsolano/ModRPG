package com.mimod.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.text.OrderedText;
import net.minecraft.text.StringVisitable;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.Language;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;

/** Sistema visual del mod (pizarra con herrajes de latón): paleta, marcos, barras, textos y botones. Ninguna pantalla define colores propios. */
public final class Ui {
    private Ui() {}

    /** Superficies: ventana, cabecera, fila, fila señalada, fila elegida, hueco (ranuras, barras) y líneas. */
    public static final int PANEL = 0xF41E2531, HEAD = 0xFF2A3342, CARD = 0xFF283040, HOVER = 0xFF364157, PICK = 0xFF453E30, WELL = 0xFF141922, LINE = 0xFF465168;
    /** Tintas: texto, texto secundario, desactivado, latón (títulos y lo elegido), hecho, falta o peligro y maná. */
    public static final int TEXT = 0xFFECE7DB, MUTED = 0xFFA3AEC0, OFF = 0xFF748094, BRASS = 0xFFE0B45C, GOOD = 0xFF7BD494, BAD = 0xFFF29A85, MANA = 0xFF7DB0F5;
    private static final int SHINE = 0xFFFFE9B4;
    private static final Identifier FLAME = Identifier.ofVanilla("container/furnace/lit_progress");

    static TextRenderer font() {
        return MinecraftClient.getInstance().textRenderer;
    }

    // ---------------------------------------------------------------- marcos

    public static void frame(DrawContext ctx, int x, int y, int w, int h, int fill, int border) {
        ctx.fill(x, y, x + w, y + h, fill);
        ctx.drawBorder(x, y, w, h, border);
    }

    /** Ventana con cabecera de {@code head} px y cantoneras de latón. */
    public static void window(DrawContext ctx, int x, int y, int w, int h, int head) {
        frame(ctx, x, y, w, h, PANEL, LINE);
        ctx.fill(x + 1, y + 1, x + w - 1, y + head, HEAD);
        ctx.fill(x + 1, y + head, x + w - 1, y + head + 1, LINE);
        for (int i = 0; i < 4; i++) {
            int dx = i % 2 == 0 ? 1 : -1, dy = i < 2 ? 1 : -1, cx = dx > 0 ? x - 1 : x + w + 1, cy = dy > 0 ? y - 1 : y + h + 1;
            ctx.fill(cx, cy, cx + 8 * dx, cy + 2 * dy, BRASS);
            ctx.fill(cx, cy, cx + 2 * dx, cy + 8 * dy, BRASS);
            ctx.fill(cx, cy, cx + dx, cy + dy, SHINE);
        }
    }

    /** Cabecera: icono y título a la izquierda y un dato a la derecha. */
    public static void header(DrawContext ctx, int x, int y, int w, int head, ItemStack icon, Text title, Text side) {
        int left = x + 8, ty = y + (head - 7) / 2, right = x + w - 8;
        if (!icon.isEmpty()) {
            ctx.drawItem(icon, x + 5, y + 1);
            left += 17;
        }
        if (side != null) {
            right(ctx, side, right, ty, MUTED);
            right -= font().getWidth(side) + 8;
        }
        fit(ctx, title, left, ty, right - left, BRASS);
    }

    /** Fila o tarjeta: señalada con el ratón o elegida (filo de latón a la izquierda). */
    public static void card(DrawContext ctx, int x, int y, int w, int h, boolean hover, boolean picked) {
        ctx.fill(x, y, x + w, y + h, picked ? PICK : hover ? HOVER : CARD);
        if (picked) ctx.fill(x, y, x + 2, y + h, BRASS);
    }

    /** Ranura cuya esquina interior es (x, y), la posición del objeto. */
    public static void slot(DrawContext ctx, int x, int y) {
        frame(ctx, x - 1, y - 1, 18, 18, WELL, LINE);
    }

    public static void bar(DrawContext ctx, int x, int y, int w, int h, double part, int color) {
        ctx.fill(x, y, x + w, y + h, WELL);
        int filled = (int) Math.round(w * MathHelper.clamp(part, 0, 1));
        if (filled > 0) ctx.fill(x, y, x + filled, y + h, color);
    }

    /** Barra vertical que se llena de abajo arriba. */
    public static void tank(DrawContext ctx, int x, int y, int w, int h, double part, int color) {
        ctx.fill(x, y, x + w, y + h, WELL);
        ctx.fill(x, y + h - (int) Math.round(h * MathHelper.clamp(part, 0, 1)), x + w, y + h, color);
    }

    /** Flecha de 22x9 hacia el resultado, encendida en la parte ya hecha. */
    public static void arrow(DrawContext ctx, int x, int y, double part) {
        for (int i = 0; i < 22; i++) {
            int half = i < 17 ? 1 : 21 - i;
            ctx.fill(x + i, y + 4 - half, x + i + 1, y + 5 + half, i < part * 22 ? BRASS : LINE);
        }
    }

    /** Llama de combustible de 14x14 que se consume de arriba abajo. */
    public static void flame(DrawContext ctx, int x, int y, float burn) {
        int h = burn <= 0 ? 0 : MathHelper.ceil(burn * 13) + 1;
        if (h > 0) ctx.drawGuiTexture(FLAME, 14, 14, 0, 14 - h, x, y + 14 - h, 14, h);
    }

    /** Interruptor de sí/no. */
    public static void toggle(DrawContext ctx, int x, int y, boolean on) {
        frame(ctx, x, y, 18, 10, WELL, on ? GOOD : LINE);
        ctx.fill(x + (on ? 10 : 2), y + 2, x + (on ? 16 : 8), y + 8, on ? GOOD : OFF);
    }

    /** Colores de los puntos guardados en el mapa. */
    public static final int[] PINS = {BRASS, GOOD, BAD, MANA, 0xFFC99BF2, TEXT};

    /** Flecha de {@code size} px que apunta hacia donde mira el jugador (mapa y minimapa), con contorno para verse sobre cualquier terreno. */
    public static void marker(DrawContext ctx, double x, double y, float yaw, int size) {
        ctx.getMatrices().push();
        ctx.getMatrices().translate(x, y, 200);
        ctx.getMatrices().multiply(RotationAxis.POSITIVE_Z.rotationDegrees(yaw + 180));
        ctx.getMatrices().scale(size / 20F, size / 20F, 1);
        arrowHead(ctx, 2, WELL, WELL);
        arrowHead(ctx, 0, TEXT, BRASS);
        ctx.getMatrices().pop();
    }

    /** Punta hacia arriba de 20 filas con una muesca abajo; {@code grow} la engorda para el contorno. */
    private static void arrowHead(DrawContext ctx, int grow, int left, int right) {
        for (int row = -grow; row < 20 + grow; row++) {
            int half = Math.max(1, row * 8 / 20 + 1) + grow, notch = Math.max(0, row - 14 - grow);
            if (notch >= half) continue;
            ctx.fill(-half, row - 11, -notch, row - 10, left);
            ctx.fill(notch, row - 11, half, row - 10, right);
        }
    }

    /** Onda que sale de (x, y) una vez por segundo y medio, para encontrar un sitio de un vistazo. */
    public static void pulse(DrawContext ctx, int x, int y, int radius, int color) {
        float part = Util.getMeasuringTimeMs() % 1500 / 1500F, r = 4 + (radius - 4) * part;
        int faded = color & 0xFFFFFF | (int) (230 * (1 - part)) + 16 << 24;
        for (int i = 0; i < 40; i++) {
            float angle = i * MathHelper.TAU / 40;
            int px = x + Math.round(MathHelper.cos(angle) * r), py = y + Math.round(MathHelper.sin(angle) * r);
            ctx.fill(px, py, px + 1, py + 1, faded);
        }
    }

    /** Rombo de un punto guardado, de {@code 2·half + 1} px más el contorno. */
    public static void pin(DrawContext ctx, int x, int y, int half, int color) {
        for (int grow = 1; grow >= 0; grow--) for (int row = -half - grow; row <= half + grow; row++) {
            int side = half + grow - Math.abs(row);
            ctx.fill(x - side, y + row, x + side + 1, y + row + 1, grow == 1 ? WELL : color);
        }
    }

    /** Objeto de {@code size} px con el centro en (x, y). */
    public static void icon(DrawContext ctx, ItemStack stack, int x, int y, int size) {
        ctx.getMatrices().push();
        ctx.getMatrices().translate(x - size / 2F, y - size / 2F, 0);
        ctx.getMatrices().scale(size / 16F, size / 16F, 1);
        ctx.drawItem(stack, 0, 0);
        ctx.getMatrices().pop();
    }

    /** La criatura en 3D, a la escala que quepa en el hueco y mirando al ratón. */
    public static void creature(DrawContext ctx, LivingEntity entity, int x, int y, int w, int h, int mx, int my) {
        frame(ctx, x, y, w, h, WELL, LINE);
        if (entity == null) return;
        boolean named = entity.isCustomNameVisible();
        entity.setCustomNameVisible(false);
        int size = Math.max(1, (int) Math.min((h - 10) / entity.getHeight(), (w - 8) / (entity.getWidth() * 1.4F)));
        InventoryScreen.drawEntity(ctx, x + 1, y + 1, x + w - 1, y + h - 1, size, 0.0625F, mx, my, entity);
        entity.setCustomNameVisible(named);
    }

    // ---------------------------------------------------------------- textos

    public static void text(DrawContext ctx, Text text, int x, int y, int color) {
        ctx.drawText(font(), text, x, y, color, false);
    }

    public static void right(DrawContext ctx, Text text, int right, int y, int color) {
        text(ctx, text, right - font().getWidth(text), y, color);
    }

    public static void center(DrawContext ctx, Text text, int middle, int y, int color) {
        text(ctx, text, middle - font().getWidth(text) / 2, y, color);
    }

    /** Una línea recortada con «…»; devuelve si cabía entera. */
    public static boolean fit(DrawContext ctx, Text text, int x, int y, int w, int color) {
        boolean fits = font().getWidth(text) <= w;
        OrderedText line = fits ? text.asOrderedText() : Language.getInstance().reorder(
                StringVisitable.concat(font().trimToWidth(text, Math.max(0, w - font().getWidth("…"))), StringVisitable.plain("…")));
        ctx.drawText(font(), line, x, y, color, false);
        return fits;
    }

    /** Párrafo ajustado al ancho; devuelve la y de la línea siguiente. */
    public static int wrap(DrawContext ctx, Text text, int x, int y, int w, int color) {
        for (OrderedText line : font().wrapLines(text, w)) {
            ctx.drawText(font(), line, x, y, color, false);
            y += 9;
        }
        return y;
    }

    // ---------------------------------------------------------------- descripciones

    private interface Tip {
        void draw(DrawContext ctx, int mx, int my);
    }

    private static Tip tip;

    /** Pide una descripción para este fotograma; la dibuja {@link #showTip} por encima de todo. */
    public static void tip(Text... lines) {
        tip = (ctx, mx, my) -> ctx.drawOrderedTooltip(font(), Stream.of(lines).flatMap(l -> font().wrapLines(l, 200).stream()).toList(), mx, my);
    }

    /** Descripción de un objeto con una línea opcional delante y otras detrás. */
    public static void tip(ItemStack stack, Text above, Text... below) {
        List<Text> lines = new ArrayList<>(Screen.getTooltipFromItem(MinecraftClient.getInstance(), stack));
        if (above != null) lines.addFirst(above);
        lines.addAll(List.of(below));
        tip = (ctx, mx, my) -> ctx.drawTooltip(font(), lines, stack.getTooltipData(), mx, my);
    }

    static boolean showTip(DrawContext ctx, int mx, int my) {
        if (tip == null) return false;
        Tip shown = tip;
        tip = null;
        shown.draw(ctx, mx, my);
        return true;
    }

    // ---------------------------------------------------------------- controles

    /** Botón plano con texto o icono: el borde se enciende con el ratón o el teclado y, elegido, se queda en latón. */
    public static class Button extends ButtonWidget {
        private ItemStack icon = ItemStack.EMPTY;
        private boolean picked;

        public Button(int x, int y, int w, int h, Text text, Runnable press) {
            super(x, y, w, h, text, b -> press.run(), DEFAULT_NARRATION_SUPPLIER);
        }

        public Button icon(Item item) {
            icon = new ItemStack(item);
            return this;
        }

        public Button pick(boolean on) {
            picked = on;
            return this;
        }

        public Button enable(boolean on) {
            active = on;
            return this;
        }

        public Button tip(Text text) {
            setTooltip(Tooltip.of(text));
            return this;
        }

        @Override
        protected void renderWidget(DrawContext ctx, int mx, int my, float delta) {
            boolean lit = active && isSelected();
            frame(ctx, getX(), getY(), width, height, picked ? PICK : lit ? HOVER : active ? HEAD : WELL, picked || lit ? BRASS : LINE);
            if (!icon.isEmpty()) ctx.drawItem(icon, getX() + (width - 16) / 2, getY() + (height - 16) / 2);
            else drawScrollableText(ctx, font(), getMessage(), getX() + 3, getY(), getRight() - 3, getBottom(), picked ? BRASS : active ? TEXT : OFF);
        }
    }

    /** Buscador. */
    public static final class Field extends TextFieldWidget {
        public Field(int x, int y, int w, int h, Text hint, String text, Consumer<String> changed) {
            super(font(), x, y, w, h, hint);
            setMaxLength(40);
            setPlaceholder(hint.copy().formatted(Formatting.GRAY));
            setText(text);
            setChangedListener(changed);
        }

        @Override
        public void renderWidget(DrawContext ctx, int mx, int my, float delta) {
            super.renderWidget(ctx, mx, my, delta);
            if (visible) ctx.drawBorder(getX(), getY(), getWidth(), getHeight(), isFocused() ? BRASS : LINE);
        }

        /** Escribiendo en un buscador, las letras no son atajos ni cierran la ventana (Intro lo suelta): true si la tecla era para él. */
        static boolean typing(Screen screen, int key, int scan, int modifiers) {
            if (!(screen.getFocused() instanceof Field field) || !field.isActive() || key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_TAB) return false;
            if (key == GLFW.GLFW_KEY_ENTER) screen.setFocused(null);
            else field.keyPressed(key, scan, modifiers);
            return true;
        }

        /** Pulsar en otro sitio también lo suelta. */
        static void release(Screen screen, double mx, double my) {
            if (screen.getFocused() instanceof Field field && !field.isMouseOver(mx, my)) screen.setFocused(null);
        }
    }
}
