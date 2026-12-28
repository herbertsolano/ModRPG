package com.mimod.client;

import com.mimod.ModBlocks;
import com.mimod.adventure.AdventureMobs;
import com.mimod.adventure.FinalBoss;
import com.mimod.adventure.ForgeLord;
import com.mimod.adventure.GreatWorm;
import com.mimod.adventure.LichKing;
import com.mimod.adventure.RealmBosses;
import com.mimod.adventure.SkyBosses;
import com.mimod.artifact.Mimic;
import com.mimod.decor.Decorations;
import com.mimod.decor.Supplies;
import com.mimod.dusk.DuskBosses;
import com.mimod.dusk.DuskFarm;
import com.mimod.dusk.DuskFauna;
import com.mimod.dusk.DuskForest;
import com.mimod.dusk.DuskGear;
import com.mimod.entity.BigCreatures;
import com.mimod.entity.CreeperVariants;
import com.mimod.entity.DimensionMobs;
import com.mimod.entity.DimensionalMonster;
import com.mimod.entity.ElementalDragons;
import com.mimod.entity.Goblins;
import com.mimod.entity.ModEntities;
import com.mimod.entity.Mounts;
import com.mimod.entity.OverworldMonsters;
import com.mimod.entity.QuirkyFauna;
import com.mimod.entity.Vessels;
import com.mimod.entity.Wildlife;
import com.mimod.farm.Cooking;
import com.mimod.farm.Ecology;
import com.mimod.farm.Farming;
import com.mimod.farm.Fishing;
import com.mimod.farm.Winery;
import com.mimod.guild.Guilds;
import com.mimod.nether.NetherBeasts;
import com.mimod.nether.NetherMobs;
import com.mimod.ore.CorruptedGolemEntity;
import com.mimod.ore.OreGolems;
import com.mimod.storage.BigChests;
import com.mimod.storage.Drawers;
import com.mimod.village.Townsfolk;
import com.mimod.village.VillageGuards;
import com.mimod.world.Dungeons;
import com.mimod.world.Woods;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.block.Block;
import net.minecraft.client.item.CompassAnglePredicateProvider;
import net.minecraft.client.item.ModelPredicateProviderRegistry;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactories;
import net.minecraft.client.render.entity.CreeperEntityRenderer;
import net.minecraft.client.render.entity.EmptyEntityRenderer;
import net.minecraft.client.render.entity.EndermanEntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.GuardianEntityRenderer;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.SkeletonEntityRenderer;
import net.minecraft.client.render.entity.SpiderEntityRenderer;
import net.minecraft.client.render.entity.model.EntityModelLayer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.GuardianEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static com.mimod.DragonRealmMod.id;

/**
 * Cómo se ve cada cosa. Las criaturas usan modelos propios ({@link RigModel}, assets/mimod/rigs/<nombre>.json, de tools/gen_rigs.py);
 * el Dragón Abisal tiene su propia clase de modelo ({@link AbyssalDragonModel}).
 */
final class Renderers {
    private Renderers() {}

    /** Capas de modelo ya registradas: varias entidades comparten rig y registrar una dos veces cierra el juego al arrancar. */
    private static final Set<String> LAYERS = new HashSet<>();
    private static final EntityModelLayer ABYSSAL_DRAGON = new EntityModelLayer(id("abyssal_dragon"), "main");
    /** Oficios con ropa propia en el rig village_person (VILLAGE_PEOPLE en gen_rigs.py); el resto viste como «none». */
    private static final Set<String> VILLAGE_JOBS = Set.of("none", "nitwit", "farmer", "fisherman", "shepherd", "fletcher", "librarian",
            "cartographer", "cleric", "armorer", "weaponsmith", "toolsmith", "butcher", "leatherworker", "mason", "jeweler", "totem_carver",
            "shopkeeper", "cobbler", "tailor", "tavern_keeper");

    static void init() {
        blocks();
        items();
        creatures();
    }

    // ---------------------------------------------------------------- bloques y objetos

    private static void blocks() {
        layer(RenderLayer.getTranslucent(), ModBlocks.DRAGON_PORTAL, ModBlocks.VOID_PORTAL, ModBlocks.SCULK_PORTAL, ModBlocks.SKY_PORTAL, ModBlocks.SEA_PORTAL,
                ModBlocks.DUSK_PORTAL, ModBlocks.DRAGON_CRYSTAL_BLOCK, Ecology.THIN_ICE);
        layer(RenderLayer.getCutoutMipped(), ModBlocks.VOID_LEAVES, Farming.MAPLE_LEAVES);
        layer(RenderLayer.getCutoutMipped(), Woods.cutout());
        layer(RenderLayer.getCutout(), ModBlocks.VOID_SAPLING, ModBlocks.VOID_BLOOM, ModBlocks.DRAGON_CRYSTAL_CLUSTER, Supplies.JAR,
                Ecology.COCONUT, Ecology.SEASHELL, Winery.TRELLIS, Winery.WILD_RED_VINE, Winery.WILD_WHITE_VINE,
                DuskFarm.COPPER_BERRY_BUSH, DuskFarm.IRON_BERRY_BUSH, DuskFarm.FIREFLY_JAR);
        Stream.<Collection<? extends Block>>of(Farming.cutoutBlocks(), Decorations.BLOCKS, Guilds.BOARDS, ElementalDragons.EGGS.values(), DuskGear.TROPHIES.values(), BigChests.ALL)
                .forEach(blocks -> layer(RenderLayer.getCutout(), blocks));
        ColorProviderRegistry.BLOCK.register((state, view, pos, tint) -> 0x3F76E4, Cooking.COOKING_POT);
        BlockEntityRendererFactories.register(Decorations.BASKET_ENTITY, BasketRenderer::new);
        BlockEntityRendererFactories.register(Supplies.JAR_ENTITY, JarRenderer::new);
        BlockEntityRendererFactories.register(DuskFarm.RACK_ENTITY, DryingRackRenderer::new);
        BlockEntityRendererFactories.register(Drawers.DRAWER_ENTITY, DrawerRenderer::new);
    }

    private static void layer(RenderLayer layer, Block... blocks) {
        BlockRenderLayerMap.INSTANCE.putBlocks(layer, blocks);
    }

    private static void layer(RenderLayer layer, Collection<? extends Block> blocks) {
        layer(layer, blocks.toArray(Block[]::new));
    }

    /** Modelos de objeto que cambian según el objeto: madera del cofre, nivel de la caña y rumbo de la brújula. */
    private static void items() {
        for (Block chest : BigChests.ALL) ModelPredicateProviderRegistry.register(chest.asItem(), id("wood"),
                (stack, world, entity, seed) -> BigChests.BigChestItem.wood(stack).ordinal() / 100F);
        ModelPredicateProviderRegistry.register(Items.FISHING_ROD, id("rod_tier"), (stack, world, entity, seed) -> Fishing.tier(stack) / 3F);
        ModelPredicateProviderRegistry.register(Dungeons.EXPLORER_COMPASS, Identifier.ofVanilla("angle"), new CompassAnglePredicateProvider((world, stack, entity) -> {
            var tracker = stack.get(DataComponentTypes.LODESTONE_TRACKER);
            return tracker == null ? null : tracker.target().orElse(null);
        }));
    }

    // ---------------------------------------------------------------- criaturas

    private static void creatures() {
        rigs(List.of(ModEntities.DRAGON_KNIGHT, ModEntities.VOID_SORCERER, ModEntities.VOID_WYVERN, ModEntities.VOID_TITAN,
                ModEntities.VOID_WATCHER, ModEntities.VOID_CROSSBOWMAN, ModEntities.CRYSTAL_STALKER, ModEntities.LOST_MINER, ModEntities.MINE_WEAVER,
                ModEntities.SHAFT_WRAITH, ModEntities.ORE_SLIME, ModEntities.VOID_BISON, ModEntities.ASH_FOWL, ModEntities.CRYSTAL_HARE,
                ModEntities.SCULK_STALKER, ModEntities.SCULK_BRUTE, ModEntities.SCULK_MITE, ModEntities.DEEP_CRAWLER, ModEntities.ECHO_WRAITH,
                ModEntities.ECHO_ARCHER, ModEntities.CYCLOPS_KING, ModEntities.SCULK_QUEEN, ModEntities.VOID_LORD, ModEntities.ARCHMAGE,
                ModEntities.CASTLE_EMPEROR, ModEntities.LEVIATHAN));
        rigs(List.of(Mounts.GIANT_WOLF, Mounts.VOID_BEETLE, Mounts.GRIFFIN, Mounts.FIRE_FOX, Mounts.OWL, Mounts.ABYSSAL_MANTA, Mounts.LEVIATHAN_HATCHLING,
                Mounts.RAPTOR, NetherMobs.MAGMA_HOUND, NetherMobs.SOUL_WISP, NetherMobs.CRIMSON_SPIDER, NetherMobs.PIGLIN_KING, AdventureMobs.CRYSTAL_GOLEM,
                AdventureMobs.ROC, AdventureMobs.DWARF_SMITH, LichKing.LICH_KING, ForgeLord.FORGE_LORD, GreatWorm.GREAT_WORM, FinalBoss.REALM_DEVOURER,
                DuskFauna.SQUIRREL, DuskFauna.PENGUIN, DuskFauna.RAVEN, DuskFauna.FIREFLY, DuskBosses.ICE_SHIELD, DuskBosses.MINOTAUR,
                Goblins.GOBLIN_TRADER, Goblins.NETHER_GOBLIN_TRADER, Mimic.MIMIC, Ecology.COCONUT_CRAB,
                QuirkyFauna.RACCOON, QuirkyFauna.PANGOLIN, QuirkyFauna.MOLE));
        Stream.<Collection<? extends EntityType<? extends MobEntity>>>of(Wildlife.ALL, OverworldMonsters.ALL, CreeperVariants.ALL, DimensionMobs.ALL, SkyBosses.ALL, RealmBosses.ALL, NetherBeasts.ALL,
                OreGolems.TYPES.values(), ElementalDragons.TYPES.values(), Arrays.stream(DuskForest.Boss.values()).map(DuskBosses::type).toList())
                .forEach(Renderers::rigs);
        rig(OreGolems.CORRUPTED, CorruptedGolemEntity::texture);
        rig(ModEntities.MINE_WORM, DimensionalMonster::texture);
        rig(ModEntities.CYCLOPS, DimensionalMonster::texture);

        rig(EntityType.VILLAGER, "village_person", villager -> texture(
                villagePerson(Registries.VILLAGER_PROFESSION.getId(villager.getVillagerData().getProfession()).getPath(), villager.getUuid().hashCode())));
        rig(Townsfolk.BLACKSMITH, townsfolk("village_blacksmith"));
        for (Townsfolk.Job job : Townsfolk.Job.values()) rig(job.type(), townsfolk("hired_" + job.key()));
        rig(VillageGuards.GUARD, "hired_guard", townsfolk("hired_guard"));

        EntityModelLayerRegistry.registerModelLayer(ABYSSAL_DRAGON, AbyssalDragonModel::getTexturedModelData);
        EntityRendererRegistry.register(ModEntities.ABYSSAL_DRAGON, Renderers::dragon);
        EntityRendererRegistry.register(ModEntities.DRAGON_PET, Renderers::dragon);
        EntityRendererRegistry.register(ModEntities.VOID_GUARDIAN, ctx -> new GuardianEntityRenderer(ctx) {
            @Override public Identifier getTexture(GuardianEntity e) { return texture("void_guardian"); }
        });
        EntityRendererRegistry.register(ModEntities.MINI_SKELETON, SkeletonEntityRenderer::new);
        EntityRendererRegistry.register(ModEntities.MINI_CREEPER, CreeperEntityRenderer::new);
        EntityRendererRegistry.register(ModEntities.MINI_SPIDER, SpiderEntityRenderer::new);
        EntityRendererRegistry.register(ModEntities.MINI_ENDERMAN, EndermanEntityRenderer::new);
        EntityRendererRegistry.register(Decorations.SEAT, EmptyEntityRenderer::new);
        EntityRendererRegistry.register(BigCreatures.PART, EmptyEntityRenderer::new);
        Vessels.TYPES.forEach((kind, type) -> EntityRendererRegistry.register(type, ctx -> new VesselRenderer(ctx, kind.id())));
    }

    private static void rigs(Collection<? extends EntityType<? extends MobEntity>> types) {
        types.forEach(type -> rig(type, null));
    }

    private static <T extends MobEntity> void rig(EntityType<T> type, Function<T, Identifier> texture) {
        rig(type, Registries.ENTITY_TYPE.getId(type).getPath(), texture);
    }

    /** {@code texture}: textura según la criatura (variantes); null = la del rig. */
    private static <T extends MobEntity> void rig(EntityType<T> type, String name, Function<T, Identifier> texture) {
        RigDefinition definition = RigDefinition.load(name);
        EntityModelLayer layer = new EntityModelLayer(id(name), "main");
        if (LAYERS.add(name)) EntityModelLayerRegistry.registerModelLayer(layer, definition::texturedModelData);
        EntityRendererRegistry.register(type, ctx -> new RigRenderer<>(ctx, definition, layer) {
            @Override
            public Identifier getTexture(T entity) {
                return texture == null ? super.getTexture(entity) : texture.apply(entity);
            }
        });
    }

    private static Identifier texture(String name) {
        return id("textures/entity/" + name + ".png");
    }

    /** Aldeano normal como persona: ropa de su oficio, hombre o mujer y tono de piel fijos según su UUID. */
    private static String villagePerson(String profession, int hash) {
        String look = (VILLAGE_JOBS.contains(profession) ? profession : "none") + "_" + Math.floorMod(hash >> 1, 2) + (Math.floorMod(hash, 2) == 0 ? "m" : "f");
        return look.equals("none_0m") ? "village_person" : "village_person_" + look; // el primero es la textura de base
    }

    /** Gente de la aldea: 4 tonos de piel en hombres y 4 en mujeres (_f0.._f3), fijos para cada uno según su UUID. */
    private static <T extends MobEntity> Function<T, Identifier> townsfolk(String name) {
        Identifier[] skins = IntStream.range(0, 8).mapToObj(i -> texture(name + (i == 0 ? "" : i < 4 ? "_skin" + i : "_f" + (i - 4)))).toArray(Identifier[]::new);
        return entity -> skins[Math.floorMod(entity.getUuid().hashCode(), skins.length)];
    }

    /** Dragón abisal y su cría (la cría crece con el atributo de escala). */
    private static <T extends MobEntity> MobEntityRenderer<T, AbyssalDragonModel<T>> dragon(EntityRendererFactory.Context ctx) {
        return new MobEntityRenderer<>(ctx, new AbyssalDragonModel<>(ctx.getPart(ABYSSAL_DRAGON)), 1.6F) {
            { addFeature(new GlowFeature<>(this, texture("abyssal_dragon_glow"))); }
            @Override public Identifier getTexture(T e) { return texture("abyssal_dragon"); }
            @Override protected void scale(T e, MatrixStack matrices, float tickDelta) { matrices.scale(1.5F, 1.5F, 1.5F); }
        };
    }
}
