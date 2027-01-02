package com.mimod.client;

import java.util.ArrayList;
import java.util.List;
import com.mimod.waystone.Waystones;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.GlobalPos;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

/**
 * Mapa del mundo (M o al usar una piedra de viaje): terreno explorado, tú, tu última muerte, tus puntos y las piedras descubiertas.
 * Clic en una piedra = viajar; clic derecho en el terreno = guardar un punto; clic en un punto = cambiarlo.
 */
public class WorldMapScreen extends MenuScreen {
    private static final double[] ZOOMS = {0.25, 0.5, 1, 2, 4};
    static final ItemStack SKULL = new ItemStack(Items.SKELETON_SKULL);
    private static final ItemStack STONE = new ItemStack(Waystones.WAYSTONE);
    private static final int EDITOR = 46;

    /** Fila de la lista y marca del mapa: {@code source} es el jugador, un punto, una piedra o null (la última muerte). */
    private record Place(Object source, Text name, GlobalPos pos) {}

    private final MapView view = new MapView("world_map");
    private double centerX, centerZ;
    private int zoom = 2, mapX, mapY, mapW, mapH;
    private boolean panning, naming;
    private List<Place> places = List.of();
    private MapPoints.Point editing;
    private Ui.Field name;
    private Ui.Button save, delete, done;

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
        refresh();
        rows(new Rows(left(), top() + 13, side, bottom() - EDITOR - top() - 15, 23, () -> places.size(), (ctx, i, x, y, w, mx) -> {
            Place place = places.get(i);
            symbol(ctx, place, x + 8, y + 10, true);
            Ui.fit(ctx, place.name, x + 17, y + 2, w - 19, Ui.TEXT);
            Ui.fit(ctx, place.source == client.player ? coordinates(place) : here(place) ? Text.translatable("screen.mimod.map.distance", distance(place))
                    : dimension(place.pos.dimension().getValue()), x + 17, y + 12, w - 19, Ui.MUTED);
            if (mx >= 0) describe(place);
        }).choose(i -> places.get(i).source == editing && editing != null, i -> choose(places.get(i), true)));
        int half = (side - 4) / 2, last = bottom() - 14;
        save = button(left(), last, side, 14, Text.translatable("screen.mimod.map.save"),
                () -> add(client.player.getBlockX(), client.player.getBlockY(), client.player.getBlockZ()));
        name = addDrawableChild(new Ui.Field(left(), bottom() - 44, side, 14, Text.translatable("screen.mimod.map.name"), editing == null ? "" : editing.name, text -> {
            if (editing != null && !text.isBlank()) editing.name = text.strip();
        }));
        delete = button(left(), last, half, 14, Text.translatable("screen.mimod.map.delete"), () -> {
            MapPoints.ALL.remove(editing);
            edit(null);
        });
        done = button(left() + side - half, last, half, 14, Text.translatable("screen.mimod.map.done"), () -> edit(null));
        show();
    }

    // ---------------------------------------------------------------- sitios

    private void refresh() {
        List<Place> now = new ArrayList<>();
        now.add(new Place(client.player, Text.translatable("screen.mimod.map.you"), GlobalPos.create(client.world.getRegistryKey(), client.player.getBlockPos())));
        client.player.getLastDeathPos().ifPresent(death -> now.add(new Place(null, Text.translatable("screen.mimod.map.death"), death)));
        for (MapPoints.Point point : MapPoints.ALL) if (Identifier.tryParse(point.dimension) instanceof Identifier id)
            now.add(new Place(point, Text.literal(point.name), GlobalPos.create(RegistryKey.of(RegistryKeys.WORLD, id), new BlockPos(point.x, point.y == null ? 0 : point.y, point.z))));
        for (Waystones.Entry stone : MapData.waystones) now.add(new Place(stone, Text.literal(stone.name()), stone.pos()));
        places = now;
    }

    @Override
    public void tick() {
        refresh();
        if (!naming) return;
        naming = false;
        setFocused(name);
        name.setCursorToEnd(false);
        name.setSelectionEnd(0);   // escribir sustituye el nombre provisional
    }

    private void add(int x, Integer y, int z) {
        edit(MapPoints.add(Text.translatable("screen.mimod.map.point", MapPoints.ALL.size() + 1).getString(), client.world.getRegistryKey().getValue().toString(), x, y, z));
        naming = true;
    }

    /** Abre los controles del punto, o los cierra con null; lo cambiado hasta ahora queda guardado. */
    private void edit(MapPoints.Point point) {
        MapPoints.save();
        editing = null;
        name.setText(point == null ? "" : point.name);
        editing = point;
        show();
        refresh();
    }

    private void show() {
        name.visible = delete.visible = done.visible = editing != null;
        save.visible = editing == null;
    }

    private void choose(Place place, boolean center) {
        if (place.source instanceof Waystones.Entry stone) {
            travel(stone);
            return;
        }
        if (center && here(place)) center(place.pos.pos().getX() + 0.5, place.pos.pos().getZ() + 0.5);
        if (place.source instanceof MapPoints.Point point) edit(point);
    }

    private void center(double x, double z) {
        centerX = x;
        centerZ = z;
    }

    private int distance(Place place) {
        return (int) Math.round(Math.hypot(place.pos.pos().getX() + 0.5 - client.player.getX(), place.pos.pos().getZ() + 0.5 - client.player.getZ()));
    }

    private static Text coordinates(Place place) {
        BlockPos at = place.pos.pos();
        return Text.literal(at.getX() + (place.source instanceof MapPoints.Point point && point.y == null ? ", " : ", " + at.getY() + ", ") + at.getZ());
    }

    private void symbol(DrawContext ctx, Place place, int x, int y, boolean small) {
        if (place.source instanceof MapPoints.Point point) {
            Ui.pin(ctx, x, y, 3, Ui.PINS[point.color]);
            if (point == editing && !small) Ui.pulse(ctx, x, y, 14, Ui.PINS[point.color]);
        } else if (place.source == client.player) Ui.marker(ctx, x + 0.5, y + 0.5, client.player.getYaw(), small ? 10 : 15);
        else Ui.icon(ctx, place.source == null ? SKULL : STONE, x, y, small ? 10 : 16);
    }

    private void describe(Place place) {
        if (place.source instanceof Waystones.Entry stone) {
            describe(stone);
            return;
        }
        Ui.tip(place.name.copy().formatted(Formatting.GOLD), dimension(place.pos.dimension().getValue()).copy().formatted(Formatting.GRAY), coordinates(place),
                place.source == client.player ? Text.translatable("screen.mimod.map.facing." + client.player.getHorizontalFacing().asString()).formatted(Formatting.GRAY)
                        : here(place) ? Text.translatable("screen.mimod.map.distance", distance(place)).formatted(Formatting.GRAY) : Text.empty());
    }

    private void describe(Waystones.Entry stone) {
        int cost = client.player.isCreative() ? 0 : stone.pos().dimension().equals(client.world.getRegistryKey()) ? Waystones.COST_SAME_DIMENSION : Waystones.COST_OTHER_DIMENSION;
        Ui.tip(Text.literal(stone.name()).formatted(Formatting.GOLD), dimension(stone.pos().dimension().getValue()).copy().formatted(Formatting.GRAY),
                cost == 0 ? Text.translatable("screen.mimod.map.travel_free").formatted(Formatting.GREEN)
                        : Text.translatable("screen.mimod.map.travel", cost).formatted(client.player.experienceLevel >= cost ? Formatting.GREEN : Formatting.RED));
    }

    private void travel(Waystones.Entry stone) {
        Waystones.TRAVEL.send(stone.pos());
        close();
    }

    private boolean here(Place place) {
        return place.pos.dimension().equals(client.world.getRegistryKey());
    }

    private int screenX(double worldX) {
        return mapX + (int) Math.round(mapW / 2.0 + (worldX - centerX) * ZOOMS[zoom]);
    }

    private int screenY(double worldZ) {
        return mapY + (int) Math.round(mapH / 2.0 + (worldZ - centerZ) * ZOOMS[zoom]);
    }

    private double worldX(double mx) {
        return centerX + (mx - mapX - mapW / 2.0) / ZOOMS[zoom];
    }

    private double worldZ(double my) {
        return centerZ + (my - mapY - mapH / 2.0) / ZOOMS[zoom];
    }

    private boolean inMap(double x, double y) {
        return x >= mapX && x < mapX + mapW && y >= mapY && y < mapY + mapH;
    }

    /** Sitio dibujado en el mapa bajo el ratón, o null. */
    private Place marker(double mx, double my) {
        if (inMap(mx, my)) for (Place place : places) {
            int reach = place.source instanceof MapPoints.Point ? 5 : 8;
            if (here(place) && Math.abs(mx - screenX(place.pos.pos().getX() + 0.5)) <= reach && Math.abs(my - screenY(place.pos.pos().getZ() + 0.5)) <= reach) return place;
        }
        return null;
    }

    private int color(double mx, double my) {
        int cell = (mapX - UiLayout.PAD - left()) / MapPoints.COLORS, i = (int) (mx - left()) / cell;
        return editing != null && mx >= left() && i < MapPoints.COLORS && my >= bottom() - 28 && my < bottom() - 16 ? i : -1;
    }

    @Override
    protected void draw(DrawContext ctx, int mx, int my) {
        Ui.text(ctx, Text.translatable("screen.mimod.map.places"), left(), top() + 1, Ui.BRASS);
        int side = mapX - left() - UiLayout.PAD, cell = side / MapPoints.COLORS;
        if (editing == null) Ui.wrap(ctx, Text.translatable("screen.mimod.map.hint"), left(), bottom() - 44, side, Ui.MUTED);
        else for (int i = 0; i < MapPoints.COLORS; i++) {
            Ui.frame(ctx, left() + i * cell, bottom() - 28, cell - 2, 12, editing.color == i || color(mx, my) == i ? Ui.PICK : Ui.WELL, editing.color == i ? Ui.BRASS : Ui.LINE);
            Ui.pin(ctx, left() + i * cell + cell / 2 - 1, bottom() - 22, 3, Ui.PINS[i]);
        }
        view.draw(ctx, client, mapX, mapY, mapW, mapH, centerX, centerZ, ZOOMS[zoom]);
        ctx.enableScissor(mapX, mapY, mapX + mapW, mapY + mapH);
        for (Place place : places.reversed())
            if (here(place) && place.source != client.player) symbol(ctx, place, screenX(place.pos.pos().getX() + 0.5), screenY(place.pos.pos().getZ() + 0.5), false);
        // tú: con una onda para encontrarte; fuera de la vista, en el borde hacia donde estás
        int[] you = UiLayout.toEdge((client.player.getX() - centerX) * ZOOMS[zoom], (client.player.getZ() - centerZ) * ZOOMS[zoom], mapW / 2.0 - 9, mapH / 2.0 - 9);
        int youX = mapX + mapW / 2 + you[0], youY = mapY + mapH / 2 + you[1];
        Ui.pulse(ctx, youX, youY, 18, Ui.TEXT);
        symbol(ctx, places.getFirst(), youX, youY, false);
        ctx.disableScissor();
        ctx.drawBorder(mapX, mapY, mapW, mapH, Ui.LINE);
        boolean inside = inMap(mx, my);
        Text at = Text.literal("X " + MathHelper.floor(inside ? worldX(mx) : client.player.getX())
                + "  Z " + MathHelper.floor(inside ? worldZ(my) : client.player.getZ()));
        ctx.fill(mapX + 1, mapY + mapH - 12, mapX + 7 + textRenderer.getWidth(at), mapY + mapH - 1, Ui.PANEL);
        Ui.text(ctx, at, mapX + 4, mapY + mapH - 10, Ui.TEXT);
        Ui.fit(ctx, Text.translatable("screen.mimod.map.help"), mapX, bottom() - 8, mapW, Ui.MUTED);
        if (marker(mx, my) instanceof Place place) describe(place);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        panning = button == 0 && inMap(mx, my);
        if (button == 0 && color(mx, my) >= 0) {
            editing.color = color(mx, my);
            return true;
        }
        if (button <= 1 && marker(mx, my) instanceof Place place && (button == 0 || place.source instanceof MapPoints.Point)) {
            Ui.Field.release(this, mx, my);
            choose(place, false);
            return true;
        }
        if (button == 1 && inMap(mx, my)) {
            add(MathHelper.floor(worldX(mx)), null, MathHelper.floor(worldZ(my)));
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
        if (key != GLFW.GLFW_KEY_SPACE || getFocused() == name && editing != null) return super.keyPressed(key, scan, modifiers);
        center(client.player.getX(), client.player.getZ());
        return true;
    }

    @Override
    public void removed() {
        MapPoints.save();
        view.close(client);
    }
}
