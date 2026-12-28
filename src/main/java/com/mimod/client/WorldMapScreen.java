package com.mimod.client;

import com.mimod.waystone.Waystones;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

/** Mapa del mundo (M o al usar una piedra de viaje): terreno explorado, tu posición y las piedras descubiertas; clic en una = viajar. */
public class WorldMapScreen extends MenuScreen {
    private static final double[] ZOOMS = {0.25, 0.5, 1, 2, 4};
    private static final ItemStack STONE = new ItemStack(Waystones.WAYSTONE_ITEM);
    private final MapView view = new MapView("world_map");
    private double centerX, centerZ;
    private int zoom = 2, mapX, mapY, mapW, mapH;
    private boolean panning;

    public WorldMapScreen(BlockPos focus) {
        super(Tab.MAP, 1000, 1000);
        centerX = focus.getX() + 0.5;
        centerZ = focus.getZ() + 0.5;
    }

    private static Text dimension(Identifier id) {
        return Text.translatableWithFallback("screen.mimod.map.dim." + id.getPath(), id.getPath());
    }

    @Override
    protected Text summary() {
        Text here = dimension(client.world.getRegistryKey().getValue());
        return MapData.underground(client) ? here.copy().append(Text.translatable("screen.mimod.map.caves")) : here;
    }

    @Override
    protected void build() {
        int side = MathHelper.clamp(w / 4, 92, 150);
        mapX = left() + side + UiLayout.PAD;
        mapY = top();
        mapW = right() - mapX;
        mapH = bottom() - mapY - 12;
        rows(new Rows(left(), top() + 13, side, bottom() - top() - 13, 23, MapData.waystones::size, (ctx, i, x, y, w, mx) -> {
            Waystones.Entry stone = MapData.waystones.get(i);
            Ui.fit(ctx, Text.literal(stone.name()), x + 5, y + 2, w - 8, Ui.TEXT);
            Ui.fit(ctx, dimension(stone.pos().dimension().getValue()), x + 5, y + 12, w - 8, Ui.MUTED);
            if (mx >= 0) describe(stone);
        }).choose(i -> false, i -> travel(MapData.waystones.get(i))));
    }

    private void describe(Waystones.Entry stone) {
        int cost = client.player.isCreative() ? 0 : here(stone) ? Waystones.COST_SAME_DIMENSION : Waystones.COST_OTHER_DIMENSION;
        Ui.tip(Text.literal(stone.name()).formatted(Formatting.GOLD), dimension(stone.pos().dimension().getValue()).copy().formatted(Formatting.GRAY),
                cost == 0 ? Text.translatable("screen.mimod.map.travel_free").formatted(Formatting.GREEN)
                        : Text.translatable("screen.mimod.map.travel", cost).formatted(client.player.experienceLevel >= cost ? Formatting.GREEN : Formatting.RED));
    }

    private void travel(Waystones.Entry stone) {
        ClientPlayNetworking.send(new Waystones.TravelPayload(stone.pos()));
        close();
    }

    private boolean here(Waystones.Entry stone) {
        return stone.pos().dimension().equals(client.world.getRegistryKey());
    }

    private int screenX(double worldX) {
        return mapX + (int) Math.round(mapW / 2.0 + (worldX - centerX) * ZOOMS[zoom]);
    }

    private int screenY(double worldZ) {
        return mapY + (int) Math.round(mapH / 2.0 + (worldZ - centerZ) * ZOOMS[zoom]);
    }

    private boolean inMap(double x, double y) {
        return x >= mapX && x < mapX + mapW && y >= mapY && y < mapY + mapH;
    }

    /** Piedra dibujada en el mapa bajo el ratón, o null. */
    private Waystones.Entry marker(double mx, double my) {
        for (Waystones.Entry stone : MapData.waystones) {
            int sx = screenX(stone.pos().pos().getX() + 0.5), sy = screenY(stone.pos().pos().getZ() + 0.5);
            if (here(stone) && inMap(mx, my) && Math.abs(mx - sx) <= 8 && Math.abs(my - sy) <= 8) return stone;
        }
        return null;
    }

    @Override
    protected void draw(DrawContext ctx, int mx, int my) {
        Ui.text(ctx, Text.translatable("screen.mimod.map.waystones"), left(), top() + 1, Ui.BRASS);
        if (MapData.waystones.isEmpty()) Ui.wrap(ctx, Text.translatable("screen.mimod.map.none"), left(), top() + 15, mapX - left() - UiLayout.PAD, Ui.MUTED);
        view.draw(ctx, client, mapX, mapY, mapW, mapH, centerX, centerZ, ZOOMS[zoom]);
        ctx.enableScissor(mapX, mapY, mapX + mapW, mapY + mapH);
        for (Waystones.Entry stone : MapData.waystones)
            if (here(stone)) ctx.drawItem(STONE, screenX(stone.pos().pos().getX() + 0.5) - 8, screenY(stone.pos().pos().getZ() + 0.5) - 8);
        Ui.marker(ctx, screenX(client.player.getX()), screenY(client.player.getZ()), client.player.getYaw(), 8);
        ctx.disableScissor();
        ctx.drawBorder(mapX, mapY, mapW, mapH, Ui.LINE);
        boolean inside = inMap(mx, my);
        Text at = Text.literal("X " + MathHelper.floor(inside ? centerX + (mx - mapX - mapW / 2.0) / ZOOMS[zoom] : client.player.getX())
                + "  Z " + MathHelper.floor(inside ? centerZ + (my - mapY - mapH / 2.0) / ZOOMS[zoom] : client.player.getZ()));
        ctx.fill(mapX + 1, mapY + mapH - 12, mapX + 7 + textRenderer.getWidth(at), mapY + mapH - 1, Ui.PANEL);
        Ui.text(ctx, at, mapX + 4, mapY + mapH - 10, Ui.TEXT);
        Ui.fit(ctx, Text.translatable("screen.mimod.map.help"), mapX, bottom() - 8, mapW, Ui.MUTED);
        if (marker(mx, my) instanceof Waystones.Entry stone) describe(stone);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        panning = button == 0 && inMap(mx, my);
        if (panning && marker(mx, my) instanceof Waystones.Entry stone) {
            travel(stone);
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (!panning) return super.mouseDragged(mx, my, button, dx, dy);
        centerX -= dx / ZOOMS[zoom];
        centerZ -= dy / ZOOMS[zoom];
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        if (!inMap(mx, my)) return super.mouseScrolled(mx, my, horizontal, vertical);
        zoom = MathHelper.clamp(zoom + (int) Math.signum(vertical), 0, ZOOMS.length - 1);
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key != GLFW.GLFW_KEY_SPACE) return super.keyPressed(key, scan, modifiers);
        centerX = client.player.getX();
        centerZ = client.player.getZ();
        return true;
    }

    @Override
    public void removed() {
        view.close(client);
    }
}
