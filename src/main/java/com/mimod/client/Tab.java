package com.mimod.client;

import com.mimod.artifact.Artifacts;
import com.mimod.item.ModItems;
import com.mimod.quest.Guide;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.function.Consumer;
import java.util.function.Supplier;

/** Ventanas del mod: cada una es una pestaña con su tecla, y desde cualquiera se salta a las demás. Ventana nueva = una línea aquí. */
public enum Tab {
    GUIDE(ModItems.GUIDE_BOOK, "item.mimod.guide_book", null, Guide.RequestPayload::new, null),
    QUESTS(ModItems.QUEST_BOOK, "screen.mimod.quests", Keys.QUESTS, null, QuestScreen::new),
    CLASS(Items.IRON_SWORD, "class.mimod.title", Keys.CLASS, null, ClassScreen::new),
    TREE(Items.OAK_SAPLING, "skill_tree.mimod.title", null, null, SkillTreeScreen::new),
    SKILLS(Items.EXPERIENCE_BOTTLE, "screen.mimod.skills", Keys.SKILLS, null, SkillsScreen::new),
    GRIMOIRE(Items.ENCHANTED_BOOK, "spell.mimod.grimoire", Keys.GRIMOIRE, null, GrimoireScreen::new),
    ARTIFACTS(ModItems.LIFE_RING, "screen.mimod.artifacts", Keys.ARTIFACTS, Artifacts.OpenPayload::new, null),
    JOURNAL(ModItems.EXPLORER_JOURNAL, "screen.mimod.journal", null, null, JournalScreen::new),
    MAP(Items.FILLED_MAP, "screen.mimod.map", Keys.MAP, null, () -> new WorldMapScreen(MinecraftClient.getInstance().player.getBlockPos())),
    RECIPES(Items.CRAFTING_TABLE, "screen.mimod.recipes", Keys.RECIPES, null, () -> new RecipeViewerScreen(null, false)),
    OPTIONS(Items.COMPARATOR, "options.mimod.title", Keys.OPTIONS, null, ModOptionsScreen::new);

    private static final int STEP = 19;
    final ItemStack icon;
    final Text title;
    private final KeyBinding key;
    /** Las que necesitan datos del servidor se piden; el resto se abren aquí. */
    private final Supplier<CustomPayload> request;
    private final Supplier<Screen> screen;

    Tab(Item icon, String title, KeyBinding key, Supplier<CustomPayload> request, Supplier<Screen> screen) {
        this.icon = new ItemStack(icon);
        this.title = Text.translatable(title);
        this.key = key;
        this.request = request;
        this.screen = screen;
    }

    public void open() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) return;
        if (client.currentScreen instanceof HandledScreen) client.player.closeHandledScreen();
        if (request != null) ClientPlayNetworking.send(request.get());
        else client.setScreen(screen.get());
    }

    /** El diario solo se consulta llevándolo encima. */
    private boolean available() {
        return this != JOURNAL || MinecraftClient.getInstance().player.getInventory().contains(icon);
    }

    /** En el juego, la tecla de cada ventana la abre. */
    static void pollKeys(MinecraftClient client) {
        for (Tab tab : values()) while (tab.key != null && tab.key.wasPressed()) if (client.currentScreen == null) tab.open();
    }

    /** Dentro de una ventana, su tecla la cierra y la de otra salta a esa otra. */
    static boolean press(Tab current, Screen screen, int code, int scan) {
        for (Tab tab : values()) {
            if (tab.key == null || !tab.key.matchesKey(code, scan)) continue;
            if (tab == current) screen.close();
            else tab.open();
            return true;
        }
        return false;
    }

    /** Columna de pestañas a la izquierda de una ventana que empieza en {@code x}. */
    static void rail(Consumer<Ui.Button> add, Tab current, int x, int screenH) {
        int y = (screenH - values().length * STEP) / 2;
        for (Tab tab : values()) {
            Text tip = !tab.available() ? Text.translatable("ui.mimod.needs", tab.title).formatted(Formatting.GRAY)
                    : tab.key == null ? tab.title : Text.translatable("ui.mimod.tab", tab.title, tab.key.getBoundKeyLocalizedText());
            add.accept(new Ui.Button(x - UiLayout.TAB, y + tab.ordinal() * STEP, UiLayout.TAB - 2, STEP - 1, tab.title, tab::open)
                    .icon(tab.icon.getItem()).pick(tab == current).enable(tab != current && tab.available()).tip(tip));
        }
    }
}
