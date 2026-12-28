package com.mimod.client;

import com.mimod.storage.Storage;
import com.mimod.storage.StorageNetwork;
import com.mimod.storage.StorageScreenHandler;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/** Terminal de almacenamiento: todo lo que hay en la red, con buscador y orden, y el inventario del jugador abajo. */
public class StorageScreen extends StationScreen<StorageScreenHandler> {
    /** Orden por nombre o por cantidad (como llega del servidor); se recuerda mientras dura la partida. */
    private static boolean byName;
    private List<StorageNetwork.Entry> contents = List.of(), shown = List.of();
    private ItemGrid grid;
    private Ui.Field search;

    public StorageScreen(StorageScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title, 176, 222);
        tools = 94;
    }

    static void onSync(List<StorageNetwork.Entry> contents) {
        if (!(MinecraftClient.getInstance().currentScreen instanceof StorageScreen screen)) return;
        screen.contents = contents;
        screen.filter();
    }

    @Override
    protected void init() {
        super.init();
        grid = addDrawableChild(new ItemGrid(x + StorageScreenHandler.GRID_X - 1, y + StorageScreenHandler.GRID_Y - 1,
                StorageScreenHandler.COLUMNS, StorageScreenHandler.ROWS, this::click)
                .counted(i -> shown.get(i).count() > 1 ? brief(shown.get(i).count()) : null,
                        i -> Text.translatable("screen.mimod.storage.count", shown.get(i).count()).formatted(Formatting.GRAY)));
        search = addDrawableChild(new Ui.Field(x + 80, y + 2, 76, 12, Text.translatable("screen.mimod.storage.search"), "", text -> {
            grid.scroll.pos = 0;
            filter();
        }));
        addDrawableChild(new Ui.Button(x + 159, y + 2, 12, 12, Text.literal(byName ? "A" : "#"), () -> {
            byName = !byName;
            clearAndInit();
        }).tip(Text.translatable("screen.mimod.storage.sort")));
        filter();
    }

    private void filter() {
        Stream<StorageNetwork.Entry> found = contents.stream().filter(e -> ItemGrid.matches(e.stack(), search.getText()));
        shown = (byName ? found.sorted(Comparator.comparing(e -> e.stack().getName().getString())) : found).toList();
        grid.show(shown.stream().map(StorageNetwork.Entry::stack).toList());
    }

    /** Con algo en el cursor lo guarda; si no, saca el objeto pulsado (derecho: la mitad; Mayúsculas: al inventario). */
    private void click(int index, ItemStack stack, int button) {
        boolean store = !handler.getCursorStack().isEmpty();
        if (store || !stack.isEmpty()) ClientPlayNetworking.send(new Storage.ClickPayload(store ? ItemStack.EMPTY : stack, button, hasShiftDown()));
    }

    /** 950, 1.5k, 23k, 4.0M. */
    private static String brief(int count) {
        if (count < 1000) return String.valueOf(count);
        if (count < 1_000_000) return String.format(Locale.ROOT, count < 10_000 ? "%.1fk" : "%.0fk", count / 1000.0);
        return String.format(Locale.ROOT, "%.1fM", count / 1_000_000.0);
    }
}
