package com.mimod.client;

import com.mimod.artifact.Artifacts;
import com.mimod.backpack.BackpackScreenHandler;
import com.mimod.backpack.Backpacks;
import com.mimod.config.ServerConfig;
import com.mimod.farm.Diet;
import com.mimod.gem.Gems;
import com.mimod.info.InventorySort;
import com.mimod.item.totem.Totems;
import com.mimod.machine.Machines;
import com.mimod.machine.Processing;
import com.mimod.magic.Magic;
import com.mimod.mixin.HandledScreenAccessor;
import com.mimod.quest.Guide;
import com.mimod.quest.QuestBookItem;
import com.mimod.quest.QuestManager;
import com.mimod.quest.QuestProgress;
import com.mimod.quest.Quests;
import com.mimod.rpg.Bestiary;
import com.mimod.rpg.Classes;
import com.mimod.rpg.SkillTree;
import com.mimod.storage.BigChests;
import com.mimod.storage.Storage;
import com.mimod.village.Townsfolk;
import com.mimod.village.VillagerLife;
import com.mimod.waystone.Waystones;
import com.mimod.world.Seasons;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen;
import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreens;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.screen.ingame.ShulkerBoxScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.text.Text;

import java.util.Set;
import java.util.function.Consumer;

/** Arranque del cliente: enlaza teclas, paquetes, pantallas y HUD. Los modelos están en {@link Renderers} y las descripciones en {@link ItemTips}. */
public class DragonRealmClient implements ClientModInitializer {
    private static Set<String> completed = Set.of();
    private static int toastCooldown;

    @Override
    public void onInitializeClient() {
        Keys.init();
        ClientConfig.load();
        Renderers.init();
        screens();
        receivers();
        ItemTooltipCallback.EVENT.register((stack, context, type, lines) -> ItemTips.add(stack, lines));
        HudRenderCallback.EVENT.register((ctx, tick) -> hud(ctx, MinecraftClient.getInstance()));
        ClientTickEvents.END_CLIENT_TICK.register(DragonRealmClient::tick);
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            toastCooldown = 40;
            MapData.load(client);
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> MapData.save(client));
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> decorate(screen));
    }

    private static void screens() {
        QuestBookItem.openScreen = Tab.QUESTS::open;
        Bestiary.JournalItem.openScreen = Tab.JOURNAL::open;
        HandledScreens.register(Artifacts.SCREEN_HANDLER, ArtifactScreen::new);
        HandledScreens.register(Machines.FACTORY_SCREEN_HANDLER, FactoryScreen::new);
        HandledScreens.register(Processing.SCREEN_HANDLER, ProcessingScreen::new);
        HandledScreens.register(Storage.SCREEN_HANDLER, StorageScreen::new);
        HandledScreens.register(Gems.SCREEN_HANDLER, EnchanterScreen::new);
        HandledScreens.<BigChests.BigChestHandler, ChestScreen<BigChests.BigChestHandler>>register(BigChests.HANDLER,
                (handler, inventory, title) -> new ChestScreen<>(handler, inventory, title, handler.cols, handler.rows));
        HandledScreens.<BackpackScreenHandler, ChestScreen<BackpackScreenHandler>>register(Backpacks.SCREEN_HANDLER,
                (handler, inventory, title) -> new ChestScreen<>(handler, inventory, title, 9, handler.rows));
    }

    private static <T extends CustomPayload> void on(CustomPayload.Id<T> id, Consumer<T> action) {
        ClientPlayNetworking.registerGlobalReceiver(id, (payload, context) -> action.accept(payload));
    }

    /** Abre la pantalla (o la actualiza si ya es de ese tipo) sin tapar otra. */
    private static void show(Class<? extends Screen> kind, Screen screen) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.currentScreen == null || kind.isInstance(client.currentScreen)) client.setScreen(screen);
    }

    private static void receivers() {
        on(ServerConfig.SyncPayload.ID, p -> ServerConfig.apply(p.values()));
        on(Diet.SyncPayload.ID, p -> Diet.clientRecent = p.foods());
        on(Classes.SyncPayload.ID, ClassHud::onSync);
        on(SkillTree.SyncPayload.ID, SkillTreeScreen::onSync);
        on(Magic.SyncPayload.ID, p -> {
            ClassHud.onSync(p);
            GrimoireScreen.known = p.known();
            GrimoireScreen.equipped = p.equipped();
        });
        on(Storage.ContentsPayload.ID, p -> StorageScreen.onSync(p.entries()));
        on(Waystones.ListPayload.ID, p -> MapData.waystones = p.entries());
        on(Waystones.OpenMapPayload.ID, p -> MinecraftClient.getInstance().setScreen(new WorldMapScreen(p.focus())));
        on(Guide.OpenPayload.ID, p -> MinecraftClient.getInstance().setScreen(new GuideScreen(p.done())));
        on(VillagerLife.MenuPayload.ID, p -> show(VillagerMenuScreen.class, new VillagerMenuScreen(p)));
        on(Townsfolk.HirelingMenuPayload.ID, p -> show(HirelingScreen.class, new HirelingScreen(p)));
        on(Totems.FloatingPayload.ID, p -> MinecraftClient.getInstance().gameRenderer.showFloatingItem(p.stack()));
    }

    /** Todo lo que el mod dibuja durante la partida. */
    public static void hud(DrawContext ctx, MinecraftClient client) {
        if (client.player == null || client.world == null || client.options.hudHidden) return;
        if (ClientConfig.MINI_MAP.on()) MiniMapHud.render(ctx, client);
        if (ClientConfig.LOOK_HUD.on() && client.currentScreen == null) LookHud.render(ctx, client);
        ClassHud.render(ctx, client);
        FoodHud.render(ctx, client);
    }

    private static void onPress(KeyBinding key, Runnable action) {
        while (key.wasPressed()) action.run();
    }

    private static void tick(MinecraftClient client) {
        MapData.tick(client);
        ClassHud.tick();
        if (Seasons.clientTick(client.world) && client.worldRenderer != null) { // cambio de estación: hierba y hojas de otro color
            client.world.reloadColor();
            client.worldRenderer.reload();
        }
        if (client.player == null) return;
        Tab.pollKeys(client);
        onPress(Keys.MINIMAP, ClientConfig.MINI_MAP::toggle);
        onPress(Keys.LOOK, ClientConfig.LOOK_HUD::toggle);
        onPress(Keys.DURABILITY, () -> {
            ClientConfig.nextDurability();
            client.player.sendMessage(Text.translatable("tooltip.mimod.durability_mode",
                    Text.translatable("tooltip.mimod.durability_mode." + ClientConfig.durability.name().toLowerCase())), true);
        });
        onPress(Keys.SPELL, () -> ClientPlayNetworking.send(new Magic.CyclePayload()));
        for (int i = 0; i < Keys.ABILITIES.length; i++) {
            int slot = i;
            onPress(Keys.ABILITIES[i], () -> {
                if (ClassHud.ready(slot)) ClientPlayNetworking.send(new Classes.UsePayload(slot));
            });
        }
        questToasts(client);
    }

    /** Aviso al completar una misión (no de lo que ya estaba hecho al entrar). */
    private static void questToasts(MinecraftClient client) {
        Set<String> now = client.player.getAttachedOrElse(QuestManager.PROGRESS, QuestProgress.EMPTY).completed(), before = completed;
        if (toastCooldown > 0) toastCooldown--;
        else if (now.size() > before.size()) Quests.ALL.stream().filter(q -> now.contains(q.id()) && !before.contains(q.id()))
                .forEach(q -> client.getToastManager().add(new QuestToast(q)));
        completed = now;
    }

    /** Lo que añade el mod a las pantallas: lista de objetos y R/U en los inventarios, botón de ordenar, artefactos y opciones en la pausa. */
    private static void decorate(Screen screen) {
        if (screen instanceof GameMenuScreen)
            Screens.getButtons(screen).add(new Ui.Button(4, 4, 90, 18, Text.translatable("options.mimod.button"), Tab.OPTIONS::open));
        if (!(screen instanceof HandledScreen<?> handled) || screen instanceof CreativeInventoryScreen) return;
        if (ClientConfig.ITEM_PANEL.on()) ItemPanel.attach(handled);
        ScreenKeyboardEvents.allowKeyPress(screen).register((s, key, scan, modifiers) ->
                !Ui.Field.typing(s, key, scan, modifiers) && !ItemGrid.lookUp(s, key, scan));
        HandledScreenAccessor at = (HandledScreenAccessor) handled;
        if (screen instanceof InventoryScreen || screen instanceof GenericContainerScreen || screen instanceof ChestScreen || screen instanceof ShulkerBoxScreen)
            follow(screen, new Ui.Button(0, 0, 12, 12, Text.literal("⇅"), () -> ClientPlayNetworking.send(new InventorySort.SortPayload()))
                    .tip(Text.translatable("sort.mimod.button")), b -> b.setPosition(at.mimod$getX() + at.mimod$getBackgroundWidth() - 16, at.mimod$getY() + 2));
        if (screen instanceof InventoryScreen) // junto al libro de recetas
            follow(screen, new Ui.Button(0, 0, 18, 18, Text.literal("❤"), Tab.ARTIFACTS::open).tip(Tab.ARTIFACTS.title),
                    b -> b.setPosition(at.mimod$getX() + 128, at.mimod$getY() + 61));
    }

    /** Botón que se recoloca en cada fotograma: el libro de recetas desplaza el inventario. */
    private static void follow(Screen screen, Ui.Button button, Consumer<Ui.Button> place) {
        place.accept(button);
        Screens.getButtons(screen).add(button);
        ScreenEvents.beforeRender(screen).register((s, ctx, mx, my, delta) -> place.accept(button));
    }
}
