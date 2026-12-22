package com.mimod.test;

import com.mimod.DragonRealmMod;
import com.mimod.client.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Difficulty;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Supplier;

/**
 * Prueba de arranque del cliente (tools/smoke.sh): entra en un mundo, abre todas las pantallas, dibuja todas las criaturas,
 * bloques, objetos y armaduras y visita las dimensiones. No hace capturas: solo comprueba que nada cierra el juego y que no
 * faltan modelos. El resultado queda en smoke-result.txt; si el juego se cierra, el último paso está en smoke-step.txt.
 */
public class ClientSmokeTest implements ClientModInitializer {
    /** check: al terminar el paso, qué ha ido mal (o null). */
    private record Step(String name, int ticks, Runnable run, Supplier<String> check) {}

    private static final BlockPos SPOT = new BlockPos(0, -60, 5);
    private final Deque<Step> steps = new ArrayDeque<>();
    private final List<String> problems = new ArrayList<>();
    private final MinecraftClient client = MinecraftClient.getInstance();
    private int ticks, frames, done;
    private Step current;
    private boolean started;

    @Override
    public void onInitializeClient() {
        if (!Boolean.getBoolean("mimod.smoke")) return;
        WorldRenderEvents.LAST.register(context -> frames++);
        ClientTickEvents.END_CLIENT_TICK.register(c -> {
            ticks++;
            if (c.player == null || c.world == null || c.getServer() == null) {
                // Aviso de mundo experimental: se acepta sin copia de seguridad
                if (c.currentScreen instanceof net.minecraft.client.gui.screen.world.BackupPromptScreen) c.currentScreen.children().stream()
                        .filter(w -> w instanceof net.minecraft.client.gui.widget.ButtonWidget b
                                && b.getMessage().equals(Text.translatable("selectWorld.backupJoinSkipButton")))
                        .findFirst().ifPresent(w -> ((net.minecraft.client.gui.widget.ButtonWidget) w).onPress());
                else if (!started && ticks % 40 == 0 && c.currentScreen != null) write("smoke-step.txt", "entrando al mundo, en la pantalla «" + c.currentScreen.getTitle().getString() + "» " + c.currentScreen.getClass().getName());
                if (started && ticks > 1200) throw new IllegalStateException("El mundo se cerró en el paso " + (current == null ? "?" : current.name()));
                return;
            }
            if (!started) {
                if (ticks < 60) return;
                started = true;
                plan();
            } else if (current != null && (ticks < current.ticks() || frames < 3)) {
                return;
            }
            String wrong = current == null || current.check() == null ? null : current.check().get();
            if (wrong != null) problem(current.name() + ": " + wrong);
            next();
        });
    }

    private void next() {
        current = steps.poll();
        if (current == null) {
            write("smoke-result.txt", (problems.isEmpty() ? "OK" : "PROBLEMAS\n" + String.join("\n", problems)) + "\npasos: " + done + "\n");
            client.scheduleStop();
            return;
        }
        ticks = frames = 0;
        done++;
        write("smoke-step.txt", current.name());
        try {
            current.run().run();
        } catch (Throwable t) {
            problem(current.name() + ": " + t);
            DragonRealmMod.LOGGER.error("Paso con error: " + current.name(), t);
        }
    }

    private synchronized void problem(String text) {
        problems.add(text);
    }

    private static void write(String file, String text) {
        try {
            Files.writeString(Path.of(file), text);
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    // ---------------------------------------------------------------- pasos

    private void step(String name, int ticks, Runnable run) {
        step(name, ticks, run, null);
    }

    private void step(String name, int ticks, Runnable run, Supplier<String> check) {
        steps.add(new Step(name, ticks, run, check));
    }

    private String screenOpen() {
        return client.currentScreen == null ? "no se abrió la pantalla" : null;
    }

    /** Paso que corre en el servidor integrado; sus errores se apuntan como problemas. */
    private void server(String name, int ticks, BiConsumer<ServerWorld, ServerPlayerEntity> run) {
        server(name, ticks, run, null);
    }

    private void server(String name, int ticks, BiConsumer<ServerWorld, ServerPlayerEntity> run, Supplier<String> check) {
        step(name, ticks, () -> client.getServer().execute(() -> {
            ServerPlayerEntity player = client.getServer().getPlayerManager().getPlayerList().getFirst();
            try {
                run.accept(player.getServerWorld(), player);
            } catch (Throwable t) {
                problem(name + ": " + t);
                DragonRealmMod.LOGGER.error("Paso con error: " + name, t);
            }
        }), check);
    }

    private void screen(String name, Supplier<Screen> screen) {
        step("pantalla " + name, 4, () -> client.setScreen(screen.get()), this::screenOpen);
    }

    private void closeScreen() {
        step("cerrar pantalla", 2, () -> {
            if (client.player != null) client.player.closeHandledScreen();
            client.setScreen(null);
        });
    }

    private static <T> List<T> ours(Registry<T> registry) {
        return registry.stream().filter(v -> registry.getId(v).getNamespace().equals(DragonRealmMod.MOD_ID)).toList();
    }

    private void plan() {
        server("preparar", 10, (world, player) -> {
            world.getServer().setDifficulty(Difficulty.EASY, true);
            world.getServer().getGameRules().get(net.minecraft.world.GameRules.DO_MOB_SPAWNING).set(false, world.getServer());
            player.changeGameMode(net.minecraft.world.GameMode.CREATIVE);
            player.teleport(world, 0.5, -60, 0.5, 0, 10);
        });
        screens();
        blocks();
        items();
        entities();
        dimensions();
    }

    private void screens() {
        screen("inventario", () -> new InventoryScreen(client.player));
        screen("clases", ClassScreen::new);
        screen("árbol", SkillTreeScreen::new);
        screen("habilidades", SkillsScreen::new);
        screen("grimorio", GrimoireScreen::new);
        screen("misiones", QuestScreen::new);
        for (int i = 0; i < com.mimod.quest.Guide.CHAPTERS.size(); i++) {
            int chapter = i;
            step("guía: " + com.mimod.quest.Guide.CHAPTERS.get(i).id(), 2, () -> {
                com.mimod.client.GuideScreen.selected = chapter;
                client.setScreen(new com.mimod.client.GuideScreen(5));
            }, () -> client.textRenderer.getWidth(Text.translatable(com.mimod.quest.Guide.CHAPTERS.get(chapter).key())) > com.mimod.client.GuideScreen.NAME_WIDTH
                    ? "el nombre del capítulo no cabe" : screenOpen());
        }
        closeScreen();
        server("abrir la guía desde el libro", 6, (world, player) -> com.mimod.quest.Guide.open(player), this::screenOpen);
        screen("diario", JournalScreen::new);
        screen("opciones", ModOptionsScreen::new);
        screen("mapa", () -> new WorldMapScreen(client.player.getBlockPos()));
        screen("recetas", () -> new RecipeViewerScreen(Items.DIAMOND, false));
        screen("usos", () -> new RecipeViewerScreen(Items.DIAMOND, true));
        closeScreen();
        server("menú del aldeano", 6, (world, player) -> {
            VillagerEntity villager = EntityType.VILLAGER.create(world);
            spawn(world, villager);
            com.mimod.village.VillagerLife.openMenu(player, villager, Text.literal("Hola"));
        }, this::screenOpen);
        closeScreen();
        server("panel del jornalero", 6, (world, player) -> ours(Registries.ENTITY_TYPE).stream().map(t -> t.create(world))
                .filter(e -> e instanceof com.mimod.village.Townsfolk.HirelingEntity).findFirst().ifPresent(e -> {
                    spawn(world, e);
                    player.setStackInHand(Hand.MAIN_HAND, new ItemStack(Items.EMERALD, 64));
                    ((com.mimod.village.Townsfolk.HirelingEntity) e).hire(player);   // sin contrato el panel se cierra solo
                    com.mimod.village.Townsfolk.openMenu(player, (com.mimod.village.Townsfolk.HirelingEntity) e);
                }), this::screenOpen);
        closeScreen();
        step("artefactos", 6, () -> net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new com.mimod.artifact.Artifacts.OpenPayload()), this::screenOpen);
        closeScreen();
        for (Item item : ours(Registries.ITEM)) {
            if (!(item instanceof com.mimod.backpack.BackpackItem)) continue;
            server("mochila " + item, 6, (world, player) -> {
                player.setStackInHand(Hand.MAIN_HAND, new ItemStack(item));
                item.use(world, player, Hand.MAIN_HAND);
            }, this::screenOpen);
            closeScreen();
        }
    }

    private void blocks() {
        var missing = client.getBakedModelManager().getMissingModel();
        step("modelos de bloque", 1, () -> {
            for (Block block : ours(Registries.BLOCK)) for (BlockState state : block.getStateManager().getStates())
                if (state.getRenderType() == net.minecraft.block.BlockRenderType.MODEL && client.getBlockRenderManager().getModel(state) == missing) {
                    problem("bloque sin modelo: " + state);
                    break;
                }
        });
        for (Block block : ours(Registries.BLOCK)) {
            BlockState state = block.getDefaultState();
            if (!(block instanceof net.minecraft.block.BlockWithEntity) && state.getRenderType() == net.minecraft.block.BlockRenderType.MODEL) continue;
            String id = Registries.BLOCK.getId(block).getPath();
            boolean menu = block instanceof com.mimod.storage.BigChests.BigChestBlock || block instanceof com.mimod.machine.FactoryFurnaceBlock
                    || block instanceof com.mimod.gem.RunicEnchanterBlock || id.contains("terminal") || id.contains("basket");
            server("bloque " + id, menu ? 6 : 4, (world, player) -> {
                player.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);
                world.setBlockState(SPOT, state, Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
                if (menu) state.onUse(world, player, new BlockHitResult(Vec3d.ofCenter(SPOT), Direction.NORTH, SPOT, false));
            }, menu ? this::screenOpen : null);
            closeScreen();
        }
        server("quitar bloque", 2, (world, player) -> world.setBlockState(SPOT, net.minecraft.block.Blocks.AIR.getDefaultState()));
    }

    private void items() {
        List<Item> all = ours(Registries.ITEM);
        for (int i = 0; i < all.size(); i += 180) {
            List<Item> page = all.subList(i, Math.min(all.size(), i + 180));
            step("objetos " + i, 4, () -> {
                var missing = client.getBakedModelManager().getMissingModel();
                for (Item item : page) {
                    if (client.getItemRenderer().getModels().getModel(new ItemStack(item)) == missing) problem("objeto sin modelo: " + item);
                    try {
                        Screen.getTooltipFromItem(client, new ItemStack(item));
                    } catch (Throwable t) {
                        problem("descripción de " + item + ": " + t);
                    }
                }
                client.setScreen(new ItemPage(page));
            });
        }
        closeScreen();
        for (Item item : all) {
            if (item instanceof ArmorItem armor) server("armadura " + item, 3, (world, player) -> {
                ArmorStandEntity stand = EntityType.ARMOR_STAND.create(world);
                stand.equipStack(armor.getSlotType(), new ItemStack(item));
                spawn(world, stand);
            });
        }
    }

    /** Entidades auxiliares que desaparecen sin su dueño. */
    private static final java.util.Set<String> NEED_OWNER = java.util.Set.of("creature_part", "seat", "ice_shield");

    private void entities() {
        for (EntityType<?> type : ours(Registries.ENTITY_TYPE)) {
            server("criatura " + Registries.ENTITY_TYPE.getId(type), 5, (world, player) -> {
                Entity entity = type.create(world);
                if (entity != null) spawn(world, entity);
            }, NEED_OWNER.contains(Registries.ENTITY_TYPE.getId(type).getPath()) ? null : () -> java.util.stream.StreamSupport.stream(client.world.getEntities().spliterator(), false).anyMatch(e -> e.getType() == type)
                    ? null : "no llegó al cliente");
        }
    }

    private void dimensions() {
        for (var season : com.mimod.world.Seasons.Season.values())
            server("estación " + season, 30, (world, player) -> com.mimod.world.Seasons.skipTo(player.getServer().getOverworld(), season),
                    () -> com.mimod.world.Seasons.clientSeason() == season ? null : "el cliente ve " + com.mimod.world.Seasons.clientSeason());
        for (var key : client.getServer().getWorldRegistryKeys()) {
            if (!key.getValue().getNamespace().equals(DragonRealmMod.MOD_ID)) continue;
            server("dimensión " + key.getValue(), 100, (world, player) ->
                    player.teleport(world.getServer().getWorld(key), 0.5, 120, 0.5, 0, 45));
            screen("mapa en " + key.getValue(), () -> new WorldMapScreen(client.player.getBlockPos()));
            closeScreen();
        }
    }

    /** Pone una sola criatura (sin inteligencia) delante del jugador. */
    private static void spawn(ServerWorld world, Entity entity) {
        List<Entity> old = new ArrayList<>();
        world.iterateEntities().forEach(e -> {
            if (!(e instanceof ServerPlayerEntity)) old.add(e);
        });
        old.forEach(Entity::discard);
        entity.refreshPositionAndAngles(SPOT.getX() + 0.5, SPOT.getY(), SPOT.getZ() + 0.5, 180, 0);
        if (entity instanceof MobEntity mob) mob.setAiDisabled(true);
        world.spawnEntity(entity);
    }

    private static final class ItemPage extends Screen {
        private final List<Item> items;

        private ItemPage(List<Item> items) {
            super(Text.literal("objetos"));
            this.items = items;
        }

        @Override
        public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
            for (int i = 0; i < items.size(); i++) ctx.drawItem(new ItemStack(items.get(i)), 4 + i % 20 * 18, 4 + i / 20 * 18);
        }
    }
}
