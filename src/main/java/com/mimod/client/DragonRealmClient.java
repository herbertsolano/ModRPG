package com.mimod.client;

import com.mimod.DragonRealmMod;
import com.mimod.ModBlocks;
import com.mimod.entity.AbyssalDragonEntity;
import com.mimod.entity.ModEntities;
import com.mimod.item.CraftRarity;
import com.mimod.item.SwordAbilities;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.model.EntityModelLayer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.registry.Registries;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.Identifier;
import com.mimod.artifact.Artifacts;
import com.mimod.machine.Machines;
import com.mimod.storage.Storage;
import com.mimod.backpack.Backpacks;
import com.mimod.mixin.HandledScreenAccessor;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.screen.ingame.HandledScreens;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import com.mimod.quest.QuestBookItem;
import com.mimod.quest.QuestManager;
import com.mimod.quest.QuestProgress;
import com.mimod.quest.Quests;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.Set;

/**
 * Las criaturas usan modelos propios ({@link RigModel}, generados con tools/gen_rigs.py);
 * el Dragón Abisal tiene su propia clase de modelo ({@link AbyssalDragonModel}).
 */
public class DragonRealmClient implements ClientModInitializer {
    /** Abre la pantalla de misiones (J por defecto; se puede cambiar en Controles). */
    public static final KeyBinding QUEST_KEY = KeyBindingHelper.registerKeyBinding(
            new KeyBinding("key.mimod.quests", GLFW.GLFW_KEY_J, "key.categories.mimod"));
    /** Abre las ranuras de artefactos (K por defecto). */
    public static final KeyBinding OPTIONS_KEY = KeyBindingHelper.registerKeyBinding(
            new KeyBinding("key.mimod.options", GLFW.GLFW_KEY_X, "key.categories.mimod"));
    public static final KeyBinding MAP_KEY = KeyBindingHelper.registerKeyBinding(
            new KeyBinding("key.mimod.map", GLFW.GLFW_KEY_M, "key.categories.mimod"));

    /** Muestra u oculta el minimapa (N por defecto). */
    public static final KeyBinding MINIMAP_KEY = KeyBindingHelper.registerKeyBinding(
            new KeyBinding("key.mimod.minimap", GLFW.GLFW_KEY_N, "key.categories.mimod"));

    /** Visor de recetas: R = cómo se fabrica lo que señalas (o abre la lista), U = en qué se usa; O oculta el panel de lo que miras. */
    public static final KeyBinding RECIPE_KEY = KeyBindingHelper.registerKeyBinding(
            new KeyBinding("key.mimod.recipes", GLFW.GLFW_KEY_R, "key.categories.mimod"));
    public static final KeyBinding USES_KEY = KeyBindingHelper.registerKeyBinding(
            new KeyBinding("key.mimod.uses", GLFW.GLFW_KEY_U, "key.categories.mimod"));
    public static final KeyBinding DURABILITY_KEY = KeyBindingHelper.registerKeyBinding(
            new KeyBinding("key.mimod.durability", GLFW.GLFW_KEY_SEMICOLON, "key.categories.mimod"));
    public static final KeyBinding LOOK_KEY = KeyBindingHelper.registerKeyBinding(
            new KeyBinding("key.mimod.look_hud", GLFW.GLFW_KEY_O, "key.categories.mimod"));

    public static final KeyBinding ARTIFACT_KEY = KeyBindingHelper.registerKeyBinding(
            new KeyBinding("key.mimod.artifacts", GLFW.GLFW_KEY_K, "key.categories.mimod"));
    public static final KeyBinding TALENT_KEY = KeyBindingHelper.registerKeyBinding(
            new KeyBinding("key.mimod.talents", org.lwjgl.glfw.GLFW.GLFW_KEY_I, "key.categories.mimod"));
    public static final KeyBinding CLASS_KEY = KeyBindingHelper.registerKeyBinding(
            new KeyBinding("key.mimod.class", GLFW.GLFW_KEY_Y, "key.categories.mimod"));
    public static final KeyBinding[] ABILITY_KEYS = {
            KeyBindingHelper.registerKeyBinding(new KeyBinding("key.mimod.ability_1", GLFW.GLFW_KEY_Z, "key.categories.mimod")),
            KeyBindingHelper.registerKeyBinding(new KeyBinding("key.mimod.ability_2", GLFW.GLFW_KEY_G, "key.categories.mimod")),
            KeyBindingHelper.registerKeyBinding(new KeyBinding("key.mimod.ability_3", GLFW.GLFW_KEY_V, "key.categories.mimod"))};
    public static final KeyBinding GRIMOIRE_KEY = KeyBindingHelper.registerKeyBinding(
            new KeyBinding("key.mimod.grimoire", GLFW.GLFW_KEY_H, "key.categories.mimod"));
    public static final KeyBinding SPELL_KEY = KeyBindingHelper.registerKeyBinding(
            new KeyBinding("key.mimod.spell", GLFW.GLFW_KEY_B, "key.categories.mimod"));
    private static Set<String> lastCompleted = Set.of();
    private static int toastCooldown;

    private static final EntityModelLayer ABYSSAL_DRAGON_LAYER =
            new EntityModelLayer(Identifier.of(DragonRealmMod.MOD_ID, "abyssal_dragon"), "main");

    /** Modelo propio desde assets/mimod/rigs/<nombre>.json (ver tools/gen_rigs.py). */
    private static <T extends MobEntity> void registerRig(EntityType<T> type) {
        registerRig(type, null);
    }

    /** {@code texture}: textura según la criatura (variantes); null = la del rig. */
    private static <T extends MobEntity> void registerRig(EntityType<T> type, java.util.function.Function<T, Identifier> texture) {
        registerRig(type, Registries.ENTITY_TYPE.getId(type).getPath(), texture);
    }

    /** Varias entidades pueden compartir rig: la capa solo se registra una vez (si no, el cliente se cierra al arrancar). */
    private static final java.util.Set<String> REGISTERED_LAYERS = new java.util.HashSet<>();

    private static <T extends MobEntity> void registerRig(EntityType<T> type, String name, java.util.function.Function<T, Identifier> texture) {
        RigDefinition definition = RigDefinition.load(name);
        EntityModelLayer layer = new EntityModelLayer(Identifier.of(DragonRealmMod.MOD_ID, name), "main");
        if (REGISTERED_LAYERS.add(name)) EntityModelLayerRegistry.registerModelLayer(layer, definition::texturedModelData);
        EntityRendererRegistry.register(type, ctx -> new RigRenderer<>(ctx, definition, layer) {
            @Override
            public Identifier getTexture(T entity) {
                return texture == null ? super.getTexture(entity) : texture.apply(entity);
            }
        });
    }

    /** Oficios con ropa propia en el rig village_person (VILLAGE_PEOPLE en gen_rigs.py); el resto viste como «none». */
    static final java.util.Set<String> VILLAGE_JOBS = java.util.Set.of("none", "nitwit", "farmer", "fisherman", "shepherd", "fletcher", "librarian",
            "cartographer", "cleric", "armorer", "weaponsmith", "toolsmith", "butcher", "leatherworker", "mason", "jeweler", "totem_carver",
            "shopkeeper", "cobbler", "tailor", "tavern_keeper");

    /** Aldeano normal como persona: ropa de su oficio, hombre o mujer y tono de piel fijos según su UUID. */
    static String villagePersonTexture(String profession, int hash) {
        String job = VILLAGE_JOBS.contains(profession) ? profession : "none";
        return "village_person_" + job + "_" + Math.floorMod(hash >> 1, 2) + (Math.floorMod(hash, 2) == 0 ? "m" : "f");
    }

    /** Gente de la aldea: 4 tonos de piel en hombres y 4 en mujeres (_f0.._f3), fijos para cada aldeano según su UUID. */
    private static <T extends MobEntity> java.util.function.Function<T, Identifier> townsfolkSkin(String name) {
        Identifier[] skins = {texture(name), texture(name + "_skin1"), texture(name + "_skin2"), texture(name + "_skin3"),
                texture(name + "_f0"), texture(name + "_f1"), texture(name + "_f2"), texture(name + "_f3")};
        return entity -> skins[Math.floorMod(entity.getUuid().hashCode(), skins.length)];
    }

    private static Identifier texture(String name) {
        return Identifier.of(DragonRealmMod.MOD_ID, "textures/entity/" + name + ".png");
    }

    @Override
    public void onInitializeClient() {
        registerTooltips();
        registerQuestUi();
        registerArtifactUi();
        net.fabricmc.fabric.api.object.builder.v1.client.model.FabricModelPredicateProviderRegistry.register(com.mimod.world.Dungeons.EXPLORER_COMPASS,
                net.minecraft.util.Identifier.ofVanilla("angle"), new net.minecraft.client.item.CompassAnglePredicateProvider((world, stack, entity) -> {
                    var tracker = stack.get(net.minecraft.component.DataComponentTypes.LODESTONE_TRACKER);
                    return tracker == null ? null : tracker.target().orElse(null);
                }));
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderLayer.getTranslucent(),
                ModBlocks.DRAGON_PORTAL, ModBlocks.VOID_PORTAL, ModBlocks.SCULK_PORTAL, ModBlocks.SKY_PORTAL, ModBlocks.SEA_PORTAL, ModBlocks.DUSK_PORTAL, ModBlocks.DRAGON_CRYSTAL_BLOCK);
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderLayer.getCutout(),
                ModBlocks.VOID_SAPLING, ModBlocks.VOID_BLOOM, ModBlocks.DRAGON_CRYSTAL_CLUSTER);
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.VOID_LEAVES, RenderLayer.getCutoutMipped());
        BlockRenderLayerMap.INSTANCE.putBlock(com.mimod.farm.Farming.MAPLE_LEAVES, RenderLayer.getCutoutMipped());
        for (var chest : java.util.List.of(com.mimod.storage.BigChests.COPPER, com.mimod.storage.BigChests.IRON, com.mimod.storage.BigChests.GOLD,
                com.mimod.storage.BigChests.DIAMOND, com.mimod.storage.BigChests.NETHERITE)) {
            BlockRenderLayerMap.INSTANCE.putBlock(chest, RenderLayer.getCutout());
            net.minecraft.client.item.ModelPredicateProviderRegistry.register(chest.asItem(), Identifier.of(DragonRealmMod.MOD_ID, "wood"),
                    (stack, world, entity, seed) -> com.mimod.storage.BigChests.BigChestItem.wood(stack).ordinal() / 100F);
        }
        com.mimod.world.Woods.cutout().forEach(b -> BlockRenderLayerMap.INSTANCE.putBlock(b, RenderLayer.getCutoutMipped()));
        com.mimod.farm.Farming.cutoutBlocks().forEach(b -> BlockRenderLayerMap.INSTANCE.putBlock(b, RenderLayer.getCutout()));

        for (EntityType<? extends MobEntity> type : List.<EntityType<? extends MobEntity>>of(
                ModEntities.DRAGON_KNIGHT, ModEntities.VOID_SORCERER, ModEntities.VOID_WYVERN, ModEntities.VOID_TITAN,
                ModEntities.VOID_WATCHER, ModEntities.VOID_CROSSBOWMAN, ModEntities.CRYSTAL_STALKER,
                ModEntities.LOST_MINER, ModEntities.MINE_WEAVER, ModEntities.SHAFT_WRAITH, ModEntities.ORE_SLIME,
                ModEntities.VOID_BISON, ModEntities.ASH_FOWL, ModEntities.CRYSTAL_HARE,
                ModEntities.SCULK_STALKER, ModEntities.SCULK_BRUTE, ModEntities.SCULK_MITE,
                ModEntities.DEEP_CRAWLER, ModEntities.ECHO_WRAITH, ModEntities.ECHO_ARCHER,
                ModEntities.CYCLOPS_KING, ModEntities.SCULK_QUEEN, ModEntities.VOID_LORD, ModEntities.ARCHMAGE, ModEntities.CASTLE_EMPEROR)) {
            registerRig(type);
        }
        com.mimod.ore.OreGolems.TYPES.values().forEach(DragonRealmClient::registerRig);
        EntityRendererRegistry.register(com.mimod.decor.Decorations.SEAT, net.minecraft.client.render.entity.EmptyEntityRenderer::new);
        EntityRendererRegistry.register(com.mimod.entity.BigCreatures.PART, net.minecraft.client.render.entity.EmptyEntityRenderer::new);
        com.mimod.decor.Decorations.BLOCKS.forEach(b -> BlockRenderLayerMap.INSTANCE.putBlock(b, RenderLayer.getCutout()));
        com.mimod.guild.Guilds.BOARDS.forEach(b -> BlockRenderLayerMap.INSTANCE.putBlock(b, RenderLayer.getCutout()));
        com.mimod.entity.Wildlife.ALL.forEach(DragonRealmClient::registerRig);
        com.mimod.entity.OverworldMonsters.ALL.forEach(DragonRealmClient::registerRig);
        com.mimod.entity.CreeperVariants.ALL.forEach(DragonRealmClient::registerRig);
        com.mimod.entity.Vessels.TYPES.forEach((kind, type) -> EntityRendererRegistry.register(type, ctx -> new VesselRenderer(ctx, kind.id())));
        List.of(com.mimod.entity.Mounts.GIANT_WOLF, com.mimod.entity.Mounts.VOID_BEETLE, com.mimod.entity.Mounts.GRIFFIN,
                com.mimod.entity.Mounts.FIRE_FOX, com.mimod.entity.Mounts.OWL, com.mimod.entity.Mounts.ABYSSAL_MANTA,
                com.mimod.entity.Mounts.LEVIATHAN_HATCHLING, com.mimod.entity.Mounts.RAPTOR).forEach(DragonRealmClient::registerRig);
        com.mimod.entity.ElementalDragons.TYPES.values().forEach(DragonRealmClient::registerRig);
        com.mimod.entity.DimensionMobs.ALL.forEach(DragonRealmClient::registerRig);
        registerRig(com.mimod.adventure.LichKing.LICH_KING);
        registerRig(com.mimod.adventure.ForgeLord.FORGE_LORD);
        registerRig(com.mimod.adventure.GreatWorm.GREAT_WORM);
        com.mimod.entity.ElementalDragons.EGGS.values().forEach(b -> BlockRenderLayerMap.INSTANCE.putBlock(b, RenderLayer.getCutout()));
        registerRig(com.mimod.ore.OreGolems.CORRUPTED, com.mimod.ore.CorruptedGolemEntity::texture);
        net.minecraft.client.render.block.entity.BlockEntityRendererFactories.register(com.mimod.decor.Decorations.BASKET_ENTITY, BasketRenderer::new);
        net.minecraft.client.render.block.entity.BlockEntityRendererFactories.register(com.mimod.decor.Supplies.JAR_ENTITY, JarRenderer::new);
        BlockRenderLayerMap.INSTANCE.putBlock(com.mimod.decor.Supplies.JAR, RenderLayer.getCutout());
        List.<EntityType<? extends MobEntity>>of(com.mimod.nether.NetherMobs.MAGMA_HOUND, com.mimod.nether.NetherMobs.SOUL_WISP,
                com.mimod.nether.NetherMobs.CRIMSON_SPIDER, com.mimod.nether.NetherMobs.PIGLIN_KING, com.mimod.adventure.AdventureMobs.CRYSTAL_GOLEM,
                com.mimod.adventure.AdventureMobs.ROC, com.mimod.adventure.AdventureMobs.DWARF_SMITH).forEach(DragonRealmClient::registerRig);
        com.mimod.adventure.SkyBosses.ALL.forEach(DragonRealmClient::registerRig);
        com.mimod.adventure.RealmBosses.ALL.forEach(DragonRealmClient::registerRig);
        registerRig(com.mimod.adventure.FinalBoss.REALM_DEVOURER);
        com.mimod.nether.NetherBeasts.ALL.forEach(DragonRealmClient::registerRig);
        // Cañas mejoradas: modelo según el nivel (assets/minecraft/models/item/fishing_rod.json) y línea en la descripción.
        net.minecraft.client.item.ModelPredicateProviderRegistry.register(net.minecraft.item.Items.FISHING_ROD, Identifier.of(DragonRealmMod.MOD_ID, "rod_tier"),
                (stack, world, entity, seed) -> com.mimod.farm.Fishing.tier(stack) / 3.0F);
        net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback.EVENT.register((stack, context, type, lines) -> {
            Identifier look = stack.get(com.mimod.item.Appearance.COMPONENT);
            if (look != null) lines.add(net.minecraft.text.Text.translatable("appearance.mimod.tooltip", Registries.ITEM.get(look).getName())
                    .formatted(net.minecraft.util.Formatting.LIGHT_PURPLE));
            int need = com.mimod.rpg.ArmorRequirements.requirement(stack);
            if (need > 0) need = Math.max(1, need - com.mimod.rpg.SkillTree.BEARER_REDUCTION * SkillTreeScreen.ranks.getOrDefault("bearer", 0));
            if (need > 0) lines.add(net.minecraft.text.Text.translatable("armor_req.mimod.tooltip", need).formatted(net.minecraft.util.Formatting.RED));
        });
        net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback.EVENT.register((stack, context, type, lines) -> {
            int tier = com.mimod.farm.Fishing.tier(stack);
            if (tier > 0) lines.add(net.minecraft.text.Text.translatable("fishing.mimod.rod_tier", tier,
                    net.minecraft.text.Text.translatable(tier >= 2 ? "fishing.mimod.legendary" : "")).formatted(net.minecraft.util.Formatting.AQUA));
        });
        registerRig(net.minecraft.entity.EntityType.VILLAGER, "village_person", (net.minecraft.entity.passive.VillagerEntity v) -> texture(
                villagePersonTexture(Registries.VILLAGER_PROFESSION.getId(v.getVillagerData().getProfession()).getPath(), v.getUuid().hashCode())));
        registerRig(com.mimod.village.Townsfolk.BLACKSMITH, townsfolkSkin("village_blacksmith"));
        for (var job : com.mimod.village.Townsfolk.Job.values()) registerRig(job.type(), townsfolkSkin("hired_" + job.key()));
        registerRig(com.mimod.village.VillageGuards.GUARD, "hired_guard", townsfolkSkin("hired_guard"));
        registerRig(ModEntities.MINE_WORM, com.mimod.entity.DimensionalMonster::texture);
        registerRig(ModEntities.CYCLOPS, com.mimod.entity.DimensionalMonster::texture);
        EntityRendererRegistry.register(ModEntities.VOID_GUARDIAN, ctx -> new net.minecraft.client.render.entity.GuardianEntityRenderer(ctx) {
            @Override public Identifier getTexture(net.minecraft.entity.mob.GuardianEntity e) { return texture("void_guardian"); }
        });
        registerRig(com.mimod.dusk.DuskFauna.SQUIRREL);
        registerRig(com.mimod.dusk.DuskFauna.PENGUIN);
        registerRig(com.mimod.dusk.DuskFauna.RAVEN);
        registerRig(com.mimod.entity.Goblins.GOBLIN_TRADER);
        registerRig(com.mimod.entity.Goblins.NETHER_GOBLIN_TRADER);
        registerRig(com.mimod.artifact.Mimic.MIMIC);
        registerRig(com.mimod.farm.Ecology.COCONUT_CRAB);
        registerRig(com.mimod.entity.QuirkyFauna.RACCOON);
        registerRig(com.mimod.entity.QuirkyFauna.PANGOLIN);
        registerRig(com.mimod.entity.QuirkyFauna.MOLE);
        // botón de opciones del mod en el menú de pausa
        net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (screen instanceof net.minecraft.client.gui.screen.ingame.HandledScreen<?> handled
                    && !(screen instanceof net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen)
                    && (screen instanceof net.minecraft.client.gui.screen.ingame.InventoryScreen
                        || screen instanceof net.minecraft.client.gui.screen.ingame.GenericContainerScreen
                        || screen instanceof BigChestScreen
                        || screen instanceof net.minecraft.client.gui.screen.ingame.ShulkerBoxScreen)) {
                var acc = (com.mimod.mixin.HandledScreenAccessor) handled;
                net.fabricmc.fabric.api.client.screen.v1.Screens.getButtons(screen).add(net.minecraft.client.gui.widget.ButtonWidget.builder(
                        Text.literal("⇅"), b -> ClientPlayNetworking.send(new com.mimod.info.InventorySort.SortPayload()))
                        .dimensions(acc.mimod$getX() + acc.mimod$getBackgroundWidth() - 16, acc.mimod$getY() + 4, 12, 12)
                        .tooltip(net.minecraft.client.gui.tooltip.Tooltip.of(Text.translatable("sort.mimod.button"))).build());
            }
            if (screen instanceof net.minecraft.client.gui.screen.GameMenuScreen)
                net.fabricmc.fabric.api.client.screen.v1.Screens.getButtons(screen).add(net.minecraft.client.gui.widget.ButtonWidget.builder(
                        Text.translatable("options.mimod.button"), b -> client.setScreen(new ModOptionsScreen())).dimensions(4, 4, 100, 20).build());
        });
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderLayer.getCutout(), com.mimod.farm.Ecology.COCONUT, com.mimod.farm.Ecology.SEASHELL,
                com.mimod.farm.Winery.TRELLIS, com.mimod.farm.Winery.WILD_RED_VINE, com.mimod.farm.Winery.WILD_WHITE_VINE);
        net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry.BLOCK.register((state, view, pos, tint) -> 0x3F76E4, com.mimod.farm.Cooking.COOKING_POT);
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderLayer.getTranslucent(), com.mimod.farm.Ecology.THIN_ICE);
        registerRig(com.mimod.dusk.DuskFauna.FIREFLY);
        for (var boss : com.mimod.dusk.DuskForest.Boss.values()) registerRig(com.mimod.dusk.DuskBosses.type(boss));
        registerRig(com.mimod.dusk.DuskBosses.ICE_SHIELD);
        registerRig(com.mimod.dusk.DuskBosses.MINOTAUR);
        net.minecraft.client.render.block.entity.BlockEntityRendererFactories.register(com.mimod.dusk.DuskFarm.RACK_ENTITY, DryingRackRenderer::new);
        net.minecraft.client.render.block.entity.BlockEntityRendererFactories.register(com.mimod.storage.Drawers.DRAWER_ENTITY, DrawerRenderer::new);
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderLayer.getCutout(), com.mimod.dusk.DuskFarm.COPPER_BERRY_BUSH,
                com.mimod.dusk.DuskFarm.IRON_BERRY_BUSH, com.mimod.dusk.DuskFarm.FIREFLY_JAR);
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderLayer.getCutout(), com.mimod.dusk.DuskGear.TROPHIES.values().toArray(new net.minecraft.block.Block[0]));
        registerRig(ModEntities.LEVIATHAN); // serpiente marina con modelo propio (tools/gen_rigs.py → leviathan)
        EntityRendererRegistry.register(ModEntities.MINI_SKELETON, net.minecraft.client.render.entity.SkeletonEntityRenderer::new);
        EntityRendererRegistry.register(ModEntities.MINI_CREEPER, net.minecraft.client.render.entity.CreeperEntityRenderer::new);
        EntityRendererRegistry.register(ModEntities.MINI_SPIDER, net.minecraft.client.render.entity.SpiderEntityRenderer::new);
        EntityRendererRegistry.register(ModEntities.MINI_ENDERMAN, net.minecraft.client.render.entity.EndermanEntityRenderer::new);
        EntityModelLayerRegistry.registerModelLayer(ABYSSAL_DRAGON_LAYER, AbyssalDragonModel::getTexturedModelData);
        EntityRendererRegistry.register(ModEntities.ABYSSAL_DRAGON, DragonRealmClient::dragonRenderer);
        EntityRendererRegistry.register(ModEntities.DRAGON_PET, DragonRealmClient::dragonRenderer);
    }

    /** Dragón abisal y su cría (la cría crece con el atributo de escala). */
    private static <T extends MobEntity> MobEntityRenderer<T, AbyssalDragonModel<T>> dragonRenderer(net.minecraft.client.render.entity.EntityRendererFactory.Context ctx) {
        return new MobEntityRenderer<>(ctx, new AbyssalDragonModel<>(ctx.getPart(ABYSSAL_DRAGON_LAYER)), 1.6F) {
            { addFeature(new GlowFeature<>(this, texture("abyssal_dragon_glow"))); }
            @Override public Identifier getTexture(T e) { return texture("abyssal_dragon"); }
            @Override protected void scale(T e, MatrixStack matrices, float tickDelta) { matrices.scale(1.5F, 1.5F, 1.5F); }
        };
    }

    /** Rareza de fabricación y habilidad de clic derecho (con el enfriamiento real según la rareza). */
    private static void registerTooltips() {
        ItemTooltipCallback.EVENT.register((stack, context, type, lines) -> {
            Text durability = com.mimod.item.Durability.line(stack, ClientConfig.durability);
            if (durability != null) lines.add(durability);
            if (stack.contains(CraftRarity.COMPONENT)) {
                lines.add(1, Text.translatable("tooltip.mimod.rarity", CraftRarity.of(stack).label()));
            }
            int upgrade = com.mimod.rpg.WeaponUpgrade.level(stack);
            if (upgrade > 0) {
                lines.add(1, Text.translatable("tooltip.mimod.upgrade", upgrade).formatted(upgrade >= com.mimod.rpg.WeaponUpgrade.MAX
                        ? net.minecraft.util.Formatting.GOLD : net.minecraft.util.Formatting.YELLOW));
            }
            int sockets = com.mimod.gem.Gems.sockets(stack);
            if (sockets > 0) {
                var gems = com.mimod.gem.Gems.gems(stack);
                lines.add(Text.translatable("tooltip.mimod.gems", gems.size(), sockets).formatted(Formatting.LIGHT_PURPLE));
                for (var gem : gems) lines.add(Text.literal(" ◆ ").append(gem.title()).formatted(Formatting.DARK_PURPLE));
            }
            String perk = com.mimod.item.OreWeapons.tooltip(stack.getItem());
            if (perk == null) perk = com.mimod.item.GemTools.tooltip(stack.getItem());
            if (perk != null) lines.add(1, Text.translatable(perk).formatted(Formatting.GOLD));
            String setBonus = com.mimod.item.ArmorSets.bonusKey(stack.getItem());
            if (setBonus != null) lines.add(Text.translatable("tooltip.mimod.set_bonus", Text.translatable(setBonus)).formatted(Formatting.DARK_AQUA));
            addSharpnessDamage(stack, lines);
            SwordAbilities.Ability ability = SwordAbilities.of(stack);
            if (ability != null && !CraftRarity.hasAbility(stack)) {
                lines.add(Text.translatable("tooltip.mimod.no_ability").formatted(Formatting.DARK_GRAY));
            } else if (ability != null) {
                lines.add(Text.translatable(SwordAbilities.needsSneak(stack.getItem()) ? "tooltip.mimod.ability_sneak" : "tooltip.mimod.ability", ability.label(),
                        String.format("%.1f", SwordAbilities.cooldownTicks(stack) / 20.0F)).formatted(Formatting.GOLD));
                lines.add(Text.translatable("ability.mimod." + ability.name().toLowerCase() + ".desc").formatted(Formatting.GRAY));
            }
        });
    }

    /**
     * El juego no cuenta el Filo en «Daño por golpe» (se suma al pegar): debajo se muestra lo que añade y el total.
     * Filo: +1 a nivel I y +0,5 por nivel extra (data/minecraft/enchantment/sharpness.json).
     */
    private static void addSharpnessDamage(net.minecraft.item.ItemStack stack, java.util.List<Text> lines) {
        int level = 0;
        for (var entry : stack.getEnchantments().getEnchantmentEntries()) {
            if (entry.getKey().matchesKey(net.minecraft.enchantment.Enchantments.SHARPNESS)) level = entry.getIntValue();
        }
        if (level <= 0) return;
        float bonus = 1.0F + 0.5F * (level - 1);
        double[] base = {1.0};
        stack.getOrDefault(net.minecraft.component.DataComponentTypes.ATTRIBUTE_MODIFIERS,
                net.minecraft.component.type.AttributeModifiersComponent.DEFAULT).applyModifiers(net.minecraft.entity.EquipmentSlot.MAINHAND, (attribute, modifier) -> {
            if (attribute.matches(net.minecraft.entity.attribute.EntityAttributes.GENERIC_ATTACK_DAMAGE)
                    && modifier.operation() == net.minecraft.entity.attribute.EntityAttributeModifier.Operation.ADD_VALUE) base[0] += modifier.value();
        });
        Text line = Text.translatable("tooltip.mimod.sharpness_damage", String.format("%.1f", bonus), String.format("%.1f", base[0] + bonus))
                .formatted(Formatting.DARK_GREEN);
        String damageName = Text.translatable("attribute.name.generic.attack_damage").getString();
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).getString().contains(damageName)) {
                lines.add(i + 1, line);
                return;
            }
        }
        lines.add(line);
    }

    /** Tecla y libro → pantalla de misiones; aviso emergente al completar una (sin avisos de lo ya hecho al entrar). */
    private static void registerQuestUi() {
        QuestBookItem.openScreen = () -> MinecraftClient.getInstance().setScreen(new QuestScreen());
        com.mimod.rpg.Bestiary.JournalItem.openScreen = () -> MinecraftClient.getInstance().setScreen(new JournalScreen());
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> toastCooldown = 40);
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (QUEST_KEY.wasPressed()) {
                if (client.currentScreen == null) client.setScreen(new QuestScreen());
            }
            if (client.player == null) return;
            Set<String> completed = client.player.getAttachedOrElse(QuestManager.PROGRESS, QuestProgress.EMPTY).completed();
            if (toastCooldown > 0) {
                toastCooldown--;
            } else if (completed.size() > lastCompleted.size()) {
                Quests.ALL.stream().filter(q -> completed.contains(q.id()) && !lastCompleted.contains(q.id()))
                        .forEach(q -> client.getToastManager().add(new QuestToast(q)));
            }
            lastCompleted = completed;
        });
    }

    /** Tecla K y botón ❤ en el inventario → pantalla de artefactos (la abre el servidor). */
    private static void registerArtifactUi() {
        HandledScreens.register(Artifacts.SCREEN_HANDLER, ArtifactScreen::new);
        HandledScreens.register(Machines.FACTORY_SCREEN_HANDLER, FactoryScreen::new);
        HandledScreens.register(com.mimod.storage.BigChests.HANDLER, BigChestScreen::new);
        HandledScreens.register(com.mimod.machine.Processing.SCREEN_HANDLER, ProcessingScreen::new);
        HandledScreens.register(Storage.SCREEN_HANDLER, StorageScreen::new);
        HandledScreens.register(Backpacks.SCREEN_HANDLER, BackpackScreen::new);
        HandledScreens.register(com.mimod.gem.Gems.SCREEN_HANDLER, EnchanterScreen::new);
        // Mapa del mundo y piedras de viaje
        ClientPlayNetworking.registerGlobalReceiver(com.mimod.config.ServerConfig.SyncPayload.ID, (payload, context) -> com.mimod.config.ServerConfig.apply(payload.values()));
        FoodHud.init();
        ClientPlayNetworking.registerGlobalReceiver(com.mimod.waystone.Waystones.ListPayload.ID, (payload, context) -> MapData.waystones = payload.entries());
        ClientPlayNetworking.registerGlobalReceiver(com.mimod.waystone.Waystones.OpenMapPayload.ID,
                (payload, context) -> context.client().setScreen(new WorldMapScreen(payload.focus())));
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> MapData.load(client));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> MapData.save(client));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            MapData.tick(client);
            while (MINIMAP_KEY.wasPressed()) {
                MiniMapHud.visible = !MiniMapHud.visible;
                ClientConfig.save();
            }
            while (DURABILITY_KEY.wasPressed()) {
                ClientConfig.durability = ClientConfig.durability.next();
                ClientConfig.save();
                if (client.player != null) client.player.sendMessage(Text.translatable("tooltip.mimod.durability_mode",
                        Text.translatable("tooltip.mimod.durability_mode." + ClientConfig.durability.name().toLowerCase())), true);
            }
            while (OPTIONS_KEY.wasPressed()) client.setScreen(new ModOptionsScreen());
            while (LOOK_KEY.wasPressed()) {
                ClientConfig.lookHud = !ClientConfig.lookHud;
                ClientConfig.save();
            }
            while (RECIPE_KEY.wasPressed()) {
                if (client.currentScreen == null && client.player != null) client.setScreen(new RecipeViewerScreen(null, false));
            }
            while (MAP_KEY.wasPressed()) {
                if (client.currentScreen == null && client.player != null) client.setScreen(new WorldMapScreen(client.player.getBlockPos()));
            }
        });
        ClientConfig.load();
        net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback.EVENT.register((ctx, tickCounter) -> {
            MiniMapHud.render(ctx);
            LookHud.render(ctx);
            ClassScreen.renderHud(ctx);
        });
        // R / U sobre un objeto de cualquier inventario abre sus recetas o sus usos (como un visor de recetas).
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof net.minecraft.client.gui.screen.ingame.HandledScreen<?> handled)
                    || screen instanceof net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen) return;
            ItemPanel.attach(client, handled);
            net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents.afterKeyPress(screen).register((s, key, scancode, modifiers) -> {
                var slot = ((com.mimod.mixin.HandledScreenAccessor) handled).mimod$getFocusedSlot();
                if (slot == null || !slot.hasStack() || client.player == null) return;
                boolean recipes = RECIPE_KEY.matchesKey(key, scancode);
                if (!recipes && !USES_KEY.matchesKey(key, scancode)) return;
                var item = slot.getStack().getItem();
                client.player.closeHandledScreen();
                client.setScreen(new RecipeViewerScreen(item, !recipes));
            });
        });
        ClientPlayNetworking.registerGlobalReceiver(com.mimod.item.totem.Totems.FloatingPayload.ID,
                (payload, context) -> context.client().gameRenderer.showFloatingItem(payload.stack()));
        ClientPlayNetworking.registerGlobalReceiver(com.mimod.village.VillagerLife.MenuPayload.ID, (payload, context) -> {
            var client = context.client();
            if (client.currentScreen == null || client.currentScreen instanceof VillagerMenuScreen) client.setScreen(new VillagerMenuScreen(payload));
        });
        ClientPlayNetworking.registerGlobalReceiver(com.mimod.village.Townsfolk.HirelingMenuPayload.ID, (payload, context) -> {
            var client = context.client();
            if (client.currentScreen == null || client.currentScreen instanceof HirelingScreen) client.setScreen(new HirelingScreen(payload));
        });
        ClientPlayNetworking.registerGlobalReceiver(com.mimod.rpg.Classes.SyncPayload.ID, (payload, context) -> ClassScreen.onSync(payload));
        // Cambio de estación: vuelve a colorear la hierba y las hojas
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (com.mimod.world.Seasons.clientTick(client.world) && client.worldRenderer != null) {
                client.world.reloadColor();
                client.worldRenderer.reload();
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(com.mimod.quest.Guide.OpenPayload.ID, (payload, context) -> context.client().setScreen(new GuideScreen(payload.done())));
        ClientPlayNetworking.registerGlobalReceiver(com.mimod.rpg.SkillTree.SyncPayload.ID, (payload, context) -> SkillTreeScreen.onSync(payload));
        ClientPlayNetworking.registerGlobalReceiver(com.mimod.magic.Magic.SyncPayload.ID, (payload, context) -> {
            ClassScreen.mana = payload.mana();
            ClassScreen.maxMana = payload.max();
            ClassScreen.spell = payload.spell();
            boolean changed = !payload.known().equals(GrimoireScreen.known) || !payload.equipped().equals(GrimoireScreen.equipped);
            GrimoireScreen.known = payload.known();
            GrimoireScreen.equipped = payload.equipped();
            if (changed) GrimoireScreen.refresh();
        });
        ClientPlayNetworking.registerGlobalReceiver(Storage.ContentsPayload.ID, (payload, context) -> StorageScreen.contents = payload.entries());
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (TALENT_KEY.wasPressed()) {
                if (client.currentScreen == null && client.player != null) client.setScreen(new SkillsScreen());
            }
            while (ARTIFACT_KEY.wasPressed()) {
                if (client.currentScreen == null && client.player != null) ClientPlayNetworking.send(new Artifacts.OpenPayload());
            }
            while (CLASS_KEY.wasPressed()) {
                if (client.currentScreen == null && client.player != null) client.setScreen(new ClassScreen());
            }
            ClassScreen.tickCooldowns();
            while (GRIMOIRE_KEY.wasPressed()) {
                if (client.currentScreen == null && client.player != null) client.setScreen(new GrimoireScreen());
            }
            while (SPELL_KEY.wasPressed()) {
                if (client.currentScreen == null && client.player != null) ClientPlayNetworking.send(new com.mimod.magic.Magic.CyclePayload());
            }
            for (int i = 0; i < 3; i++) {
                while (ABILITY_KEYS[i].wasPressed()) {
                    if (client.currentScreen == null && client.player != null && ClassScreen.chosen != 0 && ClassScreen.COOLDOWN[i] == 0)
                        ClientPlayNetworking.send(new com.mimod.rpg.Classes.UsePayload(i));
                }
            }
        });
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof InventoryScreen inventory)) return;
            ButtonWidget button = ButtonWidget.builder(Text.literal("❤").formatted(Formatting.RED),
                            b -> ClientPlayNetworking.send(new Artifacts.OpenPayload()))
                    .size(18, 18).tooltip(Tooltip.of(Text.translatable("screen.mimod.artifacts"))).build();
            Screens.getButtons(screen).add(button);
            // Junto al botón del libro de recetas; el panel se desplaza al abrirlo, así que se recoloca en cada fotograma.
            ScreenEvents.beforeRender(screen).register((s, ctx, mouseX, mouseY, delta) -> {
                HandledScreenAccessor panel = (HandledScreenAccessor) inventory;
                button.setPosition(panel.mimod$getX() + 128, panel.mimod$getY() + 61);
            });
        });
    }
}
