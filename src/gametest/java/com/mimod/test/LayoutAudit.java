package com.mimod.test;

import com.mimod.client.DragonRealmClient;
import com.mimod.client.Ui;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.text.OrderedText;
import net.minecraft.util.Identifier;
import org.joml.Vector4f;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Revisa la maquetación sin hacer capturas: «dibuja» la pantalla a varios tamaños en un contexto que, en vez de pintar, apunta dónde cae
 * cada texto y cada objeto, y avisa de lo que se sale de la pantalla o de su ventana, queda cortado o pisa a otra cosa.
 */
final class LayoutAudit extends DrawContext {
    /** En píxeles de interfaz: del mínimo que admite el juego a un monitor grande. */
    private static final int[][] SIZES = {{320, 240}, {427, 240}, {480, 270}, {640, 360}};

    private record Box(String name, float x1, float y1, float x2, float y2) {
        Box clip(Box to) {
            return new Box(name, Math.max(x1, to.x1), Math.max(y1, to.y1), Math.min(x2, to.x2), Math.min(y2, to.y2));
        }

        /** Un píxel de roce no cuenta. */
        boolean empty() {
            return x2 - x1 <= 1 || y2 - y1 <= 1;
        }

        boolean inside(Box other) {
            return x1 >= other.x1 && y1 >= other.y1 && x2 <= other.x2 && y2 <= other.y2;
        }

        String at() {
            return "«" + name + "» (" + Math.round(x1) + "," + Math.round(y1) + "–" + Math.round(x2) + "," + Math.round(y2) + ")";
        }
    }

    private final Box screen;
    private final Set<String> problems;
    private final List<Box> texts = new ArrayList<>(), items = new ArrayList<>(), windows = new ArrayList<>();
    private final Deque<Box> scissors = new ArrayDeque<>();

    private LayoutAudit(MinecraftClient client, int w, int h, Set<String> problems) {
        super(client, client.getBufferBuilders().getEntityVertexConsumers());
        this.screen = new Box("pantalla", 0, 0, w, h);
        this.problems = problems;
    }

    /** Problemas de la pantalla abierta en todos los tamaños, con el ratón fuera y pasándolo por encima; null si no hay. */
    static String screen(MinecraftClient client, Screen screen) {
        Set<String> problems = new LinkedHashSet<>();
        int w = screen.width, h = screen.height;
        for (int[] size : SIZES) {
            screen.resize(client, size[0], size[1]);
            frame(client, screen, -1, -1, problems);
            if (size[0] == 427) for (int i = 0; i < 63; i++) frame(client, screen, 20 + i % 9 * 48, 12 + i / 9 * 36, problems);
        }
        screen.resize(client, w, h);
        return result(problems);
    }

    static String hud(MinecraftClient client) {
        Set<String> problems = new LinkedHashSet<>();
        for (int[] size : SIZES) {
            LayoutAudit audit = new LayoutAudit(client, size[0], size[1], problems);
            DragonRealmClient.hud(audit, client);
            audit.check(false);
        }
        return result(problems);
    }

    /** Un fotograma; también lo usa la prueba que pulsa por toda la pantalla. */
    static void frame(MinecraftClient client, Screen screen, int mx, int my, Set<String> problems) {
        LayoutAudit audit = new LayoutAudit(client, screen.width, screen.height, problems);
        screen.render(audit, mx, my, 0);
        audit.draw();
        audit.check(screen.getClass().getPackageName().startsWith("com.mimod.client"));
    }

    static String result(Set<String> problems) {
        return problems.isEmpty() ? null : String.join("\n    ", problems);
    }

    /** Abre la pantalla y pulsa, arrastra y gira la rueda por toda ella: nada debe fallar ni descolocarse. */
    static String poke(MinecraftClient client, Supplier<Screen> open) {
        Set<String> problems = new LinkedHashSet<>();
        for (int i = 0; i < 160; i++) {
            if (client.currentScreen == null || i % 11 == 0) client.setScreen(open.get());
            Screen screen = client.currentScreen;
            int x = (i * 97 + 13) % screen.width, y = (i * 61 + 7) % screen.height;
            screen.mouseScrolled(x, y, 0, i % 3 - 1);
            screen.mouseClicked(x, y, i % 7 == 6 ? 1 : 0);
            screen.mouseDragged(x + 3, y + 5, 0, 3, 5);
            screen.mouseReleased(x + 3, y + 5, 0);
            if (client.currentScreen != null) frame(client, client.currentScreen, x, y, problems);
        }
        client.setScreen(null);
        return result(problems);
    }

    private void report(String text) {
        problems.add("[" + (int) screen.x2 + "x" + (int) screen.y2 + "] " + text);
    }

    private Box box(String name, float x, float y, float w, float h) {
        Vector4f a = new Vector4f(x, y, 0, 1).mul(getMatrices().peek().getPositionMatrix()), b = new Vector4f(x + w, y + h, 0, 1).mul(getMatrices().peek().getPositionMatrix());
        return new Box(name, a.x, a.y, b.x, b.y);
    }

    private void text(String text, int x, int y, int w) {
        if (text.isBlank()) return;
        Box box = box(text, x, y, w - 1, 7), seen = scissors.isEmpty() ? box : box.clip(scissors.peek());
        if (seen.empty()) return;
        if (seen.x1 > box.x1 + 0.5F || seen.x2 < box.x2 - 0.5F) report("cortado: " + box.at());
        texts.add(seen);
    }

    private void item(ItemStack stack, int x, int y) {
        if (stack.isEmpty()) return;
        Box box = box(stack.getName().getString(), x, y, 16, 16), seen = scissors.isEmpty() ? box : box.clip(scissors.peek());
        if (!seen.empty()) items.add(seen);
    }

    private void check(boolean windowed) {
        for (Box w : windows) if (!w.inside(screen)) report("la ventana no cabe: " + w.at());
        for (Box i : items) if (!i.inside(screen)) report("objeto fuera de la pantalla: " + i.at());
        for (int n = 0; n < texts.size(); n++) {
            Box a = texts.get(n);
            if (!a.inside(screen)) report("fuera de la pantalla: " + a.at());
            else if (windowed && windows.stream().noneMatch(a::inside)) report("fuera de su ventana: " + a.at());
            for (Box b : texts.subList(n + 1, texts.size())) if (!a.clip(b).empty()) report("se pisan: " + a.at() + " y " + b.at());
            for (Box b : items) if (!a.clip(b).empty()) report("texto sobre un objeto: " + a.at() + " y " + b.at());
        }
    }

    @Override public int getScaledWindowWidth() { return (int) screen.x2; }
    @Override public int getScaledWindowHeight() { return (int) screen.y2; }

    @Override
    public int drawText(TextRenderer font, OrderedText text, int x, int y, int color, boolean shadow) {
        StringBuilder plain = new StringBuilder();
        text.accept((i, style, code) -> plain.appendCodePoint(code) != null);
        text(plain.toString(), x, y, font.getWidth(text));
        return x + font.getWidth(text);
    }

    @Override
    public int drawText(TextRenderer font, String text, int x, int y, int color, boolean shadow) {
        if (text != null) text(text, x, y, font.getWidth(text));
        return x + (text == null ? 0 : font.getWidth(text));
    }

    @Override
    public void fill(int x1, int y1, int x2, int y2, int color) {
        if (color == Ui.PANEL) windows.add(box("ventana", x1, y1, x2 - x1, y2 - y1));
    }

    @Override
    public void enableScissor(int x1, int y1, int x2, int y2) {
        Box area = new Box("recorte", x1, y1, x2, y2);
        scissors.push(scissors.isEmpty() ? area : area.clip(scissors.peek()));
    }

    @Override
    public void disableScissor() {
        scissors.pop();
    }

    @Override
    public boolean scissorContains(int x, int y) {
        return scissors.isEmpty() || new Box("", x, y, x + 1, y + 1).inside(scissors.peek());
    }

    @Override
    public void drawItem(ItemStack stack, int x, int y) {
        item(stack, x, y);
    }

    @Override
    public void drawItem(ItemStack stack, int x, int y, int seed) {
        item(stack, x, y);
    }

    @Override
    public void drawItem(LivingEntity entity, ItemStack stack, int x, int y, int seed) {
        item(stack, x, y);
    }

    /** El número de una ranura va siempre sobre su objeto. */
    @Override public void drawItemInSlot(TextRenderer font, ItemStack stack, int x, int y, String count) {}
    @Override public void drawGuiTexture(Identifier texture, int x, int y, int z, int width, int height) {}
    @Override public void drawGuiTexture(Identifier texture, int i, int j, int k, int l, int x, int y, int z, int width, int height) {}
    @Override public void drawTexture(Identifier texture, int x, int y, int width, int height, float u, float v, int regionWidth, int regionHeight, int textureWidth, int textureHeight) {}
}
