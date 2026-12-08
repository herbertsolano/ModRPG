package com.mimod.client;

import com.mimod.DragonRealmMod;
import com.mimod.waystone.Waystones;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/** Mapa del mundo (tecla M o al usar una piedra de viaje): terreno explorado, tu posición y las piedras descubiertas. */
public class WorldMapScreen extends Screen {
    private static final Identifier TEXTURE_ID = Identifier.of(DragonRealmMod.MOD_ID, "dynamic/world_map");
    private static final double[] ZOOMS = {0.25, 0.5, 1, 2, 4};
    private static final int PANEL = 130, ROW = 20, TOP = 22, BOTTOM = 16;

    private double centerX, centerZ;
    private int zoom = 2;
    private NativeImageBackedTexture texture;
    private int builtVersion = -1, builtW, builtH;
    private double builtX, builtZ;
    private int builtZoom = -1;
    private int listScroll;

    public WorldMapScreen(BlockPos focus) {
        super(Text.translatable("screen.mimod.map"));
        centerX = focus.getX() + 0.5;
        centerZ = focus.getZ() + 0.5;
    }

    private int mapLeft() {
        return PANEL;
    }

    private double scale() {
        return ZOOMS[zoom];
    }

    private String dimension() {
        return client.world.getRegistryKey().getValue().toString();
    }

    private static Text dimensionName(Identifier id) {
        return Text.translatableWithFallback("screen.mimod.map.dim." + id.getPath(), id.getPath());
    }

    private int cost(Waystones.Entry e) {
        if (client.player.isCreative()) return 0;
        return e.pos().dimension().equals(client.world.getRegistryKey()) ? Waystones.COST_SAME_DIMENSION : Waystones.COST_OTHER_DIMENSION;
    }

    private void rebuild(int w, int h) {
        if (texture == null || builtW != w || builtH != h) {
            if (texture != null) texture.close();
            texture = new NativeImageBackedTexture(new NativeImage(w, h, false));
            client.getTextureManager().registerTexture(TEXTURE_ID, texture);
        }
        NativeImage image = texture.getImage();
        var chunks = MapData.chunks(MapData.layer(client));
        double s = scale();
        for (int py = 0; py < h; py++) {
            int z = MathHelper.floor(centerZ + (py - h / 2.0) / s);
            for (int px = 0; px < w; px++) {
                int x = MathHelper.floor(centerX + (px - w / 2.0) / s);
                int color = MapData.color(chunks, x, z);
                image.setColor(px, py, color == 0 ? 0xFF201814 : color);
            }
        }
        texture.upload();
        builtVersion = MapData.version;
        builtW = w;
        builtH = h;
        builtX = centerX;
        builtZ = centerZ;
        builtZoom = zoom;
    }

    private int screenX(double worldX) {
        int w = width - mapLeft();
        return mapLeft() + (int) Math.round(w / 2.0 + (worldX - centerX) * scale());
    }

    private int screenY(double worldZ) {
        int h = height - TOP - BOTTOM;
        return TOP + (int) Math.round(h / 2.0 + (worldZ - centerZ) * scale());
    }

    private boolean inMap(int x, int y) {
        return x >= mapLeft() && x < width && y >= TOP && y < height - BOTTOM;
    }

    /** Piedra del mapa (dimensión actual) bajo el ratón. */
    private Waystones.Entry hoveredMarker(double mx, double my) {
        for (Waystones.Entry e : MapData.waystones) {
            if (!e.pos().dimension().equals(client.world.getRegistryKey())) continue;
            int sx = screenX(e.pos().pos().getX() + 0.5), sy = screenY(e.pos().pos().getZ() + 0.5);
            if (Math.abs(mx - sx) <= 8 && Math.abs(my - sy) <= 8 && inMap(sx, sy)) return e;
        }
        return null;
    }

    private Waystones.Entry hoveredRow(double mx, double my) {
        if (mx >= PANEL - 4 || my < TOP + 14) return null;
        int index = (int) ((my - TOP - 14) / ROW) + listScroll;
        List<Waystones.Entry> list = MapData.waystones;
        return index >= 0 && index < list.size() ? list.get(index) : null;
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0xFF101010);
        int w = width - mapLeft(), h = height - TOP - BOTTOM;
        if (w > 0 && h > 0) {
            if (builtVersion != MapData.version || builtW != w || builtH != h || builtX != centerX || builtZ != centerZ || builtZoom != zoom) rebuild(w, h);
            ctx.drawTexture(TEXTURE_ID, mapLeft(), TOP, 0, 0, w, h, w, h);
        }
        ctx.enableScissor(mapLeft(), TOP, width, height - BOTTOM);
        ItemStack icon = new ItemStack(Waystones.WAYSTONE_ITEM);
        for (Waystones.Entry e : MapData.waystones) {
            if (!e.pos().dimension().equals(client.world.getRegistryKey())) continue;
            ctx.drawItem(icon, screenX(e.pos().pos().getX() + 0.5) - 8, screenY(e.pos().pos().getZ() + 0.5) - 8);
        }
        drawPlayer(ctx);
        ctx.disableScissor();

        // Panel de piedras de viaje
        ctx.fill(0, TOP, PANEL - 4, height - BOTTOM, 0xC0000000);
        ctx.drawText(textRenderer, Text.translatable("screen.mimod.map.waystones"), 6, TOP + 3, 0xFFE0A0, false);
        if (MapData.waystones.isEmpty()) {
            ctx.drawTextWrapped(textRenderer, Text.translatable("screen.mimod.map.none"), 6, TOP + 18, PANEL - 14, 0xA0A0A0);
        }
        Waystones.Entry rowHover = hoveredRow(mouseX, mouseY);
        int y = TOP + 14;
        for (int i = listScroll; i < MapData.waystones.size() && y + ROW <= height - BOTTOM; i++, y += ROW) {
            Waystones.Entry e = MapData.waystones.get(i);
            if (e == rowHover) ctx.fill(2, y, PANEL - 6, y + ROW, 0x40FFFFFF);
            ctx.drawText(textRenderer, textRenderer.trimToWidth(e.name(), PANEL - 14), 6, y + 2, 0xFFFFFF, false);
            ctx.drawText(textRenderer, dimensionName(e.pos().dimension().getValue()).copy().formatted(Formatting.GRAY), 6, y + 11, 0x909090, false);
        }

        // Cabecera y pie
        ctx.drawCenteredTextWithShadow(textRenderer, title.copy().append(" — ").append(dimensionName(client.world.getRegistryKey().getValue()))
                        .append(MapData.underground(client) ? Text.translatable("screen.mimod.map.caves") : Text.empty()),
                width / 2, 7, 0xFFFFFF);
        Text footer = Text.translatable("screen.mimod.map.help");
        if (inMap(mouseX, mouseY)) {
            int bx = MathHelper.floor(centerX + (mouseX - mapLeft() - w / 2.0) / scale());
            int bz = MathHelper.floor(centerZ + (mouseY - TOP - h / 2.0) / scale());
            footer = Text.literal("X " + bx + "  Z " + bz + "   ").append(footer);
        }
        ctx.drawCenteredTextWithShadow(textRenderer, footer, width / 2, height - 12, 0xA0A0A0);

        Waystones.Entry hover = rowHover != null ? rowHover : hoveredMarker(mouseX, mouseY);
        if (hover != null) {
            int cost = cost(hover);
            ctx.drawTooltip(textRenderer, List.of(Text.literal(hover.name()).formatted(Formatting.AQUA),
                    dimensionName(hover.pos().dimension().getValue()).copy().formatted(Formatting.GRAY),
                    cost == 0 ? Text.translatable("screen.mimod.map.travel_free").formatted(Formatting.GREEN)
                            : Text.translatable("screen.mimod.map.travel", cost).formatted(client.player.experienceLevel >= cost ? Formatting.GREEN : Formatting.RED)),
                    mouseX, mouseY);
        }
    }

    /** Punto rojo con una línea hacia donde miras. */
    private void drawPlayer(DrawContext ctx) {
        var player = client.player;
        int x = screenX(player.getX()), y = screenY(player.getZ());
        float yaw = player.getYaw() * MathHelper.RADIANS_PER_DEGREE;
        for (int i = 3; i <= 8; i++) {
            int lx = x - Math.round(MathHelper.sin(yaw) * i), ly = y + Math.round(MathHelper.cos(yaw) * i);
            ctx.fill(lx, ly, lx + 1, ly + 1, 0xFFFFFFFF);
        }
        ctx.fill(x - 3, y - 3, x + 3, y + 3, 0xFFFFFFFF);
        ctx.fill(x - 2, y - 2, x + 2, y + 2, 0xFFE02020);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        Waystones.Entry target = hoveredRow(mx, my);
        if (target == null && inMap((int) mx, (int) my)) target = hoveredMarker(mx, my);
        if (button == 0 && target != null) {
            ClientPlayNetworking.send(new Waystones.TravelPayload(target.pos()));
            close();
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (button == 0 && mx >= mapLeft()) {
            centerX -= dx / scale();
            centerZ -= dy / scale();
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        if (mx < PANEL) {
            listScroll = MathHelper.clamp(listScroll - (int) Math.signum(vertical), 0, Math.max(0, MapData.waystones.size() - 1));
        } else {
            zoom = MathHelper.clamp(zoom + (int) Math.signum(vertical), 0, ZOOMS.length - 1);
        }
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == GLFW.GLFW_KEY_SPACE) {
            centerX = client.player.getX();
            centerZ = client.player.getZ();
            return true;
        }
        if (DragonRealmClient.MAP_KEY.matchesKey(key, scan)) {
            close();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public void removed() {
        if (texture != null) {
            client.getTextureManager().destroyTexture(TEXTURE_ID);
            texture = null;
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
