package com.mimod.test;

import com.mimod.DragonRealmMod;
import com.mimod.artifact.Artifacts;
import com.mimod.backpack.BackpackItem;
import com.mimod.client.*;
import com.mimod.client.GuideScreen;
import com.mimod.client.MapPoints;
import com.mimod.gem.Gems;
import com.mimod.gem.RunicEnchanterBlock;
import com.mimod.item.CraftRarity;
import com.mimod.item.ModItems;
import com.mimod.machine.FactoryFurnaceBlock;
import com.mimod.machine.Processing;
import com.mimod.magic.Magic;
import com.mimod.quest.Guide;
import com.mimod.quest.Quest;
import com.mimod.quest.QuestManager;
import com.mimod.quest.QuestProgress;
import com.mimod.quest.Quests;
import com.mimod.rpg.Bestiary;
import com.mimod.rpg.Reputation;
import com.mimod.rpg.SkillTree;
import com.mimod.rpg.Skills;
import com.mimod.rpg.WeaponUpgrade;
import com.mimod.storage.BigChests;
import com.mimod.village.Townsfolk;
import com.mimod.village.VillagerLife;
import com.mimod.world.ModParticles;
import com.mimod.world.ModSounds;
import com.mimod.world.Seasons;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.sound.OggAudioStream;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.screen.world.BackupPromptScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.GlobalPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Difficulty;
import net.minecraft.world.GameMode;
import net.minecraft.world.GameRules;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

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
                if (c.currentScreen instanceof BackupPromptScreen) c.currentScreen.children().stream()
                        .filter(w -> w instanceof ButtonWidget b
                                && b.getMessage().equals(Text.translatable("selectWorld.backupJoinSkipButton")))
                        .findFirst().ifPresent(w -> ((ButtonWidget) w).onPress());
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
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    // ---------------------------------------------------------------- pasos

    private void step(String name, int ticks, Runnable run) {
        step(name, ticks, run, null);
    }

    private void step(String name, int ticks, Runnable run, Supplier<String> check) {
        steps.add(new Step(name, ticks, run, check));
    }

    /** La pantalla se abrió y está bien colocada en todos los tamaños. */
    private String screenOpen() {
        return client.currentScreen == null ? "no se abrió la pantalla" : LayoutAudit.screen(client, client.currentScreen);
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

    /** Además de abrirla, pulsa por toda ella. */
    private void pokedScreen(String name, Supplier<Screen> screen) {
        screen(name, screen);
        step("pulsar en " + name, 4, () -> {}, () -> LayoutAudit.poke(client, screen));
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
            world.getServer().getGameRules().get(GameRules.DO_MOB_SPAWNING).set(false, world.getServer());
            player.changeGameMode(GameMode.CREATIVE);
            player.teleport(world, 0.5, -60, 0.5, 0, 10);
        });
        server("datos del jugador", 10, (world, player) -> fill(player));
        screens();
        server("volver al sitio", 5, (world, player) -> player.teleport(world.getServer().getOverworld(), 0.5, -60, 0.5, 0, 10));
        List<String> unseen = new ArrayList<>();
        ModParticles.ALL.forEach((name, type) -> step("partícula " + name, 4, () -> {
            for (int i = 0; i < 20; i++)
                if (client.particleManager.addParticle(type, i % 5 - 2, -58.5, 3, i % 3, i % 2 * 0xFF8040, 0) == null) unseen.add(name);
        }, () -> unseen.contains(name) ? "no se crea" : null));
        step("sonidos", 2, () -> {}, this::sounds);
        blocks();
        items();
        entities();
        dimensions();
    }

    /** El juego conoce cada sonido y su descodificador abre todos los archivos. Devuelve el fallo o null. */
    private String sounds() {
        for (String name : ModSounds.ALL.keySet()) if (client.getSoundManager().get(DragonRealmMod.id(name)) == null) return "el juego no conoce " + name;
        for (var file : client.getResourceManager().findResources("sounds", id -> id.getNamespace().equals("mimod")).entrySet()) {
            int[] samples = {0};
            try (OggAudioStream ogg = new OggAudioStream(file.getValue().getInputStream())) {
                while (ogg.read(sample -> samples[0]++)) {}
            } catch (IOException e) {
                return file.getKey() + ": " + e.getMessage();
            }
            if (samples[0] < 4000) return file.getKey() + " está vacío";
        }
        return null;
    }

    /** Un jugador que lo ha visto todo: las listas largas y los nombres largos son los que descolocan una pantalla. */
    private static void fill(ServerPlayerEntity player) {
        List<String> spells = Arrays.stream(Magic.Spell.values()).map(Magic.Spell::key).toList();
        player.setAttached(Magic.KNOWN, spells);
        player.setAttached(Magic.EQUIPPED, spells.subList(0, 6));
        List<String> drops = ours(Registries.ITEM).stream().limit(Bestiary.MAX_DROPS).map(i -> Registries.ITEM.getId(i).toString()).toList();
        List<String> biomes = player.getServerWorld().getRegistryManager().get(RegistryKeys.BIOME).getIds().stream()
                .filter(id -> id.getNamespace().equals(DragonRealmMod.MOD_ID)).limit(Bestiary.MAX_BIOMES).map(Object::toString).toList();
        player.setAttached(Bestiary.DATA, ours(Registries.ENTITY_TYPE).stream().filter(t -> t.create(player.getWorld()) instanceof MobEntity)
                .collect(Collectors.toMap(t -> Registries.ENTITY_TYPE.getId(t).toString(), t -> new Bestiary.Entry(1234, 1024.5F, drops, biomes))));
        player.setAttached(Skills.PROGRESS, new Skills.Progress(Arrays.stream(Skills.Line.values())
                .collect(Collectors.toMap(Skills.Line::name, l -> 9000 + 700 * l.ordinal())), List.of(), List.of()));
        player.setAttached(Reputation.POINTS, 420);
        List<String> quests = Quests.ALL.stream().map(Quest::id).toList();
        player.setAttached(QuestManager.PROGRESS, new QuestProgress(Map.of(), Set.copyOf(quests.subList(0, quests.size() / 2))));
        player.addExperienceLevels(200);
        Magic.sync(player);
        SkillTree.sync(player);
    }

    private void screens() {
        screen("inventario", () -> new InventoryScreen(client.player));
        pokedScreen("clases", ClassScreen::new);
        pokedScreen("árbol", SkillTreeScreen::new);
        pokedScreen("habilidades", SkillsScreen::new);
        pokedScreen("grimorio", GrimoireScreen::new);
        pokedScreen("misiones", QuestScreen::new);
        for (int i = 0; i < Guide.CHAPTERS.size(); i++) {
            int chapter = i;
            step("guía: " + Guide.CHAPTERS.get(i).id(), 2, () -> {
                GuideScreen.selected = chapter;
                client.setScreen(new GuideScreen(5));
            }, () -> client.textRenderer.getWidth(Text.translatable(Guide.CHAPTERS.get(chapter).key())) > GuideScreen.NAME_WIDTH
                    ? "el nombre del capítulo no cabe" : screenOpen());
        }
        closeScreen();
        server("abrir la guía desde el libro", 6, (world, player) -> Guide.open(player), this::screenOpen);
        pokedScreen("diario", JournalScreen::new);
        step("diario: cada criatura", 2, () -> client.setScreen(new JournalScreen()), () -> {
            Set<String> problems = new LinkedHashSet<>();
            int count = client.player.getAttachedOrElse(Bestiary.DATA, Map.of()).size();
            for (JournalScreen.selected = 0; JournalScreen.selected < count; JournalScreen.selected++) {
                client.currentScreen.resize(client, 320, 240);
                LayoutAudit.frame(client, client.currentScreen, -1, -1, problems);
            }
            JournalScreen.selected = 0;
            return count < 100 ? "solo " + count + " criaturas" : LayoutAudit.result(problems);
        });
        screen("opciones", ModOptionsScreen::new);
        step("sitios del mapa", 1, () -> {
            MapPoints.ALL.clear();
            String here = client.world.getRegistryKey().getValue().toString();
            for (int i = 0; i < 7; i++) MapPoints.add("Casa de la montaña " + i, i == 3 ? "minecraft:the_nether" : here, i * 40 - 90, i == 2 ? null : 70, i * 300 - 60);
            client.player.setLastDeathPos(Optional.of(GlobalPos.create(client.world.getRegistryKey(), new BlockPos(30, 60, -25))));
        });
        step("HUD con sitios", 3, () -> {}, () -> LayoutAudit.hud(client));
        pokedScreen("mapa", () -> new WorldMapScreen(client.player.getBlockPos()));
        step("puntos del mapa", 1, () -> {}, () -> {
            int made = MapPoints.ALL.size();
            MapPoints.ALL.clear();
            MapPoints.save();
            return made == 7 ? "el clic derecho no guarda puntos" : null;
        });
        pokedScreen("recetas", () -> new RecipeViewerScreen(Items.DIAMOND, false));
        screen("usos", () -> new RecipeViewerScreen(Items.DIAMOND, true));
        closeScreen();
        step("HUD", 5, () -> {}, () -> LayoutAudit.hud(client));
        server("menú del aldeano", 6, (world, player) -> {
            VillagerEntity villager = EntityType.VILLAGER.create(world);
            spawn(world, villager);
            VillagerLife.openMenu(player, villager, Text.literal("Hola"));
        }, this::screenOpen);
        closeScreen();
        server("panel del jornalero", 6, (world, player) -> ours(Registries.ENTITY_TYPE).stream().map(t -> t.create(world))
                .filter(e -> e instanceof Townsfolk.HirelingEntity).findFirst().ifPresent(e -> {
                    spawn(world, e);
                    player.setStackInHand(Hand.MAIN_HAND, new ItemStack(Items.EMERALD, 64));
                    ((Townsfolk.HirelingEntity) e).hire(player);   // sin contrato el panel se cierra solo
                    Townsfolk.openMenu(player, (Townsfolk.HirelingEntity) e);
                }), this::screenOpen);
        closeScreen();
        for (Item item : List.of(Items.AIR, Items.DIAMOND_SWORD, Items.NETHERITE_PICKAXE, Items.BOW, Magic.DRAGON_STAFF, Items.DIAMOND_CHESTPLATE, Items.SHIELD))
            for (int level = 0; level <= (item == Items.AIR ? 0 : 10); level += 5) {
                int n = level;
                server("forja: " + item + " +" + n, 6, (world, player) -> {
                    ItemStack piece = new ItemStack(item);
                    if (!piece.isEmpty()) CraftRarity.set(piece, CraftRarity.values()[n * 2 / 5], player.getRandom());
                    if (WeaponUpgrade.upgradable(piece)) WeaponUpgrade.setLevel(piece, n);
                    Gems.socket(piece, item == Items.DIAMOND_CHESTPLATE ? Gems.Type.TOPAZ : Gems.Type.RUBY);
                    player.setStackInHand(Hand.MAIN_HAND, piece);
                    player.getInventory().setStack(20, new ItemStack(ModItems.REFINING_CRYSTAL, 64));
                    world.setBlockState(SPOT, WeaponUpgrade.FORGE.getDefaultState());
                    world.getBlockState(SPOT).onUse(world, player, new BlockHitResult(Vec3d.ofCenter(SPOT), Direction.NORTH, SPOT, false));
                    player.currentScreenHandler.getSlot(1).setStack(new ItemStack(Gems.ITEMS.get(Gems.Type.BLOODSTONE), 3));
                    for (int i = 0; i < 3; i++) player.currentScreenHandler.onButtonClick(player, i);
                }, this::screenOpen);
                closeScreen();
            }
        step("artefactos", 6, () -> Artifacts.OPEN.send(), this::screenOpen);
        closeScreen();
        for (Item item : ours(Registries.ITEM)) {
            if (!(item instanceof BackpackItem)) continue;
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
                if (state.getRenderType() == BlockRenderType.MODEL && client.getBlockRenderManager().getModel(state) == missing) {
                    problem("bloque sin modelo: " + state);
                    break;
                }
        });
        List<Block> plain = new ArrayList<>();
        for (Block block : ours(Registries.BLOCK)) {
            BlockState state = block.getDefaultState();
            if (!(block instanceof BlockWithEntity) && state.getRenderType() == BlockRenderType.MODEL) continue;
            String id = Registries.BLOCK.getId(block).getPath();
            if (block instanceof BigChests.BigChestBlock || block instanceof FactoryFurnaceBlock
                    || block instanceof Processing.MachineBlock || block instanceof RunicEnchanterBlock || id.contains("terminal") || id.contains("basket")) {
                server("bloque " + id, 6, (world, player) -> {
                    player.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);
                    world.setBlockState(SPOT, state, Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
                    state.onUse(world, player, new BlockHitResult(Vec3d.ofCenter(SPOT), Direction.NORTH, SPOT, false));
                }, this::screenOpen);
                closeScreen();
            } else plain.add(block);
        }
        // Los demás, en paredes de 4 x 3 delante del jugador
        batches("bloques", plain, 12, 5, (world, block, i) -> world.setBlockState(SPOT.add(i % 4 - 2, i / 4, 0), block.getDefaultState(), Block.NOTIFY_LISTENERS | Block.FORCE_STATE), null);
        server("quitar bloques", 2, (world, player) -> BlockPos.iterate(SPOT.add(-2, 0, 0), SPOT.add(1, 2, 0)).forEach(pos -> world.setBlockState(pos, Blocks.AIR.getDefaultState())));
    }

    private interface Placer<T> {
        void place(ServerWorld world, T thing, int index);
    }

    /** Un paso por cada grupo de cosas, que se ponen a la vez; las criaturas del grupo anterior se quitan. */
    private <T> void batches(String name, List<T> all, int size, int ticks, Placer<T> placer, Function<List<T>, String> check) {
        for (int from = 0; from < all.size(); from += size) {
            List<T> group = all.subList(from, Math.min(all.size(), from + size));
            server(name + " " + group, ticks, (world, player) -> {
                clear(world);
                for (int i = 0; i < group.size(); i++) placer.place(world, group.get(i), i);
            }, check == null ? null : () -> check.apply(group));
        }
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
        batches("armaduras", all.stream().filter(ArmorItem.class::isInstance).map(ArmorItem.class::cast).toList(), 6, 4, (world, armor, i) -> {
            ArmorStandEntity stand = EntityType.ARMOR_STAND.create(world);
            ItemStack stack = new ItemStack(armor);
            stack.set(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
            stand.equipStack(armor.getSlotType(), stack);
            place(world, stand, i);
        }, null);
    }

    /** Entidades auxiliares que desaparecen sin su dueño. */
    private static final Set<String> NEED_OWNER = Set.of("creature_part", "seat", "ice_shield");

    private void entities() {
        batches("criaturas", ours(Registries.ENTITY_TYPE), 6, 6, (world, type, i) -> {
            Entity entity = type.create(world);
            if (entity != null) place(world, entity, i);
        }, group -> {
            var seen = StreamSupport.stream(client.world.getEntities().spliterator(), false).map(Entity::getType).toList();
            List<String> missing = group.stream().filter(t -> !seen.contains(t)).map(t -> Registries.ENTITY_TYPE.getId(t).getPath()).filter(id -> !NEED_OWNER.contains(id)).toList();
            return missing.isEmpty() ? null : "no llegaron al cliente: " + missing;
        });
    }

    private void dimensions() {
        for (var season : Seasons.Season.values())
            server("estación " + season, 30, (world, player) -> Seasons.skipTo(player.getServer().getOverworld(), season),
                    () -> Seasons.clientSeason() == season ? null : "el cliente ve " + Seasons.clientSeason());
        for (var key : client.getServer().getWorldRegistryKeys()) {
            if (!key.getValue().getNamespace().equals(DragonRealmMod.MOD_ID)) continue;
            server("dimensión " + key.getValue(), 100, (world, player) ->
                    player.teleport(world.getServer().getWorld(key), 0.5, 120, 0.5, 0, 45));
            screen("mapa en " + key.getValue(), () -> new WorldMapScreen(client.player.getBlockPos()));
            closeScreen();
        }
    }

    private static void clear(ServerWorld world) {
        List<Entity> old = new ArrayList<>();
        world.iterateEntities().forEach(e -> {
            if (!(e instanceof ServerPlayerEntity)) old.add(e);
        });
        old.forEach(Entity::discard);
    }

    /** Pone una sola criatura (sin inteligencia) delante del jugador. */
    private static void spawn(ServerWorld world, Entity entity) {
        clear(world);
        place(world, entity, 3);
    }

    /** Sin inteligencia y en fila, a 1 bloque una de otra. */
    private static void place(ServerWorld world, Entity entity, int index) {
        entity.refreshPositionAndAngles(SPOT.getX() + index - 2.5, SPOT.getY(), SPOT.getZ() + 0.5, 180, 0);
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
