package com.mimod;

import net.minecraft.block.ExperienceDroppingBlock;
import net.minecraft.util.math.intprovider.UniformIntProvider;
import com.mimod.portal.ModPortals;
import com.mimod.portal.RealmPortalBlock;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.AmethystClusterBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.FlowerBlock;
import net.minecraft.block.LeavesBlock;
import net.minecraft.block.MapColor;
import net.minecraft.block.PillarBlock;
import net.minecraft.block.SaplingBlock;
import net.minecraft.block.SaplingGenerator;
import net.minecraft.block.enums.NoteBlockInstrument;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class ModBlocks {
    private ModBlocks() {}

    /** Bloques con objeto, en el orden en que salen en la pestaña creativa. */
    public static final List<Block> WITH_ITEMS = new ArrayList<>();

    /** Bloques de portal: se crean dentro de un marco válido al usar su objeto de encendido (ver ModPortals). */
    public static final RealmPortalBlock DRAGON_PORTAL = register("dragon_portal",
            new RealmPortalBlock(() -> ModPortals.DRAGON_REALM, portalSettings()), false);
    public static final RealmPortalBlock VOID_PORTAL = register("void_portal",
            new RealmPortalBlock(() -> ModPortals.VOID_LANDS, portalSettings()), false);
    public static final RealmPortalBlock SCULK_PORTAL = register("sculk_portal",
            new RealmPortalBlock(() -> ModPortals.SCULK_ABYSS, portalSettings()), false);
    public static final RealmPortalBlock SKY_PORTAL = register("sky_portal",
            new RealmPortalBlock(() -> ModPortals.SKY_REALM, portalSettings()), false);
    public static final RealmPortalBlock SEA_PORTAL = register("sea_portal",
            new RealmPortalBlock(() -> ModPortals.SEA_ABYSS, portalSettings()), false);
    public static final RealmPortalBlock DUSK_PORTAL = register("dusk_portal",
            new RealmPortalBlock(() -> ModPortals.DUSK_FOREST, portalSettings()), false);

    private static AbstractBlock.Settings portalSettings() {
        return AbstractBlock.Settings.create().noCollision().strength(-1.0F).sounds(BlockSoundGroup.GLASS)
                .luminance(state -> 11).pistonBehavior(PistonBehavior.BLOCK).dropsNothing();
    }

    // ---------------------------------------------------------------- terreno del Dragon Realm
    public static final Block VOID_STONE = register("void_stone", new Block(AbstractBlock.Settings.create()
            .mapColor(MapColor.PURPLE).instrument(NoteBlockInstrument.BASEDRUM)
            .requiresTool().strength(1.8F, 6.0F)), true);

    public static final Block VOID_STONE_BRICKS = register("void_stone_bricks", new Block(AbstractBlock.Settings.copy(VOID_STONE)), true);

    public static final Block VOID_SOIL = register("void_soil", new Block(AbstractBlock.Settings.create()
            .mapColor(MapColor.TERRACOTTA_PURPLE).strength(0.5F).sounds(BlockSoundGroup.ROOTED_DIRT)), true);

    public static final Block VOID_GRASS = register("void_grass", new Block(AbstractBlock.Settings.create()
            .mapColor(MapColor.PURPLE).strength(0.6F).sounds(BlockSoundGroup.MOSS_BLOCK)), true);

    public static final Block DRAGON_ASH = register("dragon_ash", new Block(AbstractBlock.Settings.create()
            .mapColor(MapColor.GRAY).strength(0.5F).sounds(BlockSoundGroup.SAND)), true);

    public static final Block VOID_LOG = register("void_log", new PillarBlock(AbstractBlock.Settings.create()
            .mapColor(MapColor.PURPLE).instrument(NoteBlockInstrument.BASS)
            .strength(2.0F).sounds(BlockSoundGroup.WOOD).burnable()), true);

    public static final Block VOID_PLANKS = register("void_planks", new Block(AbstractBlock.Settings.create()
            .mapColor(MapColor.PURPLE).instrument(NoteBlockInstrument.BASS)
            .strength(2.0F, 3.0F).sounds(BlockSoundGroup.WOOD).burnable()), true);

    public static final Block VOID_LEAVES = register("void_leaves", new LeavesBlock(AbstractBlock.Settings.create()
            .mapColor(MapColor.PURPLE).strength(0.2F).ticksRandomly().sounds(BlockSoundGroup.GRASS)
            .nonOpaque().allowsSpawning((s, w, p, t) -> false).suffocates((s, w, p) -> false)
            .blockVision((s, w, p) -> false).burnable().pistonBehavior(PistonBehavior.DESTROY)
            .solidBlock((s, w, p) -> false)), true);

    public static final SaplingGenerator VOID_TREE_GENERATOR = new SaplingGenerator("mimod_void", Optional.empty(),
            Optional.of(RegistryKey.of(RegistryKeys.CONFIGURED_FEATURE, Identifier.of(DragonRealmMod.MOD_ID, "void_tree"))),
            Optional.empty());

    public static final Block VOID_SAPLING = register("void_sapling", new SaplingBlock(VOID_TREE_GENERATOR,
            AbstractBlock.Settings.create().mapColor(MapColor.PURPLE).noCollision().ticksRandomly().breakInstantly()
                    .sounds(BlockSoundGroup.GRASS).pistonBehavior(PistonBehavior.DESTROY)), true);

    public static final Block VOID_BLOOM = register("void_bloom", new FlowerBlock(StatusEffects.NIGHT_VISION, 8.0F,
            AbstractBlock.Settings.create().mapColor(MapColor.CYAN).noCollision().breakInstantly()
                    .sounds(BlockSoundGroup.GRASS).luminance(s -> 7).offset(AbstractBlock.OffsetType.XZ)
                    .pistonBehavior(PistonBehavior.DESTROY)), true);

    /** Marco del portal a las Tierras del Vacío: 4 obsidianas + 1 corazón del dragón = 5. */
    public static final Block DRACONIC_OBSIDIAN = register("draconic_obsidian", new Block(AbstractBlock.Settings.copy(Blocks.OBSIDIAN)
            .mapColor(MapColor.PURPLE).luminance(s -> 7)), true);

    /** Marco del portal al Abismo de Sculk: 8 obsidianas + 1 fragmento de eco = 8. */
    public static final Block SCULK_OBSIDIAN = register("sculk_obsidian", new Block(AbstractBlock.Settings.copy(Blocks.OBSIDIAN)
            .mapColor(MapColor.CYAN).luminance(s -> 5)), true);

    public static final Block DRAGON_CRYSTAL_BLOCK = register("dragon_crystal_block", new Block(AbstractBlock.Settings.create()
            .mapColor(MapColor.CYAN).strength(1.5F).sounds(BlockSoundGroup.AMETHYST_BLOCK)
            .luminance(s -> 14).requiresTool().nonOpaque()), true);

    public static final Block DRAGON_CRYSTAL_CLUSTER = register("dragon_crystal_cluster", new AmethystClusterBlock(7.0F, 3.0F,
            AbstractBlock.Settings.create().mapColor(MapColor.CYAN).solid().nonOpaque().ticksRandomly()
                    .sounds(BlockSoundGroup.AMETHYST_CLUSTER).strength(1.5F).luminance(s -> 10)
                    .pistonBehavior(PistonBehavior.DESTROY)), true);

    // Menas: un solo bloque por chunk, y no en todos (ver SingleOreFeature). Sueltan su gema; experiencia como el diamante.
    public static final Block UMBRITE_ORE = register("umbrite_ore", new ExperienceDroppingBlock(UniformIntProvider.create(3, 7),
            AbstractBlock.Settings.copy(VOID_STONE).strength(4.0F, 4.0F).requiresTool().luminance(s -> 3)), true);
    public static final Block DRACONITE_ORE = register("draconite_ore", new ExperienceDroppingBlock(UniformIntProvider.create(4, 8),
            AbstractBlock.Settings.copy(Blocks.END_STONE).strength(4.5F, 9.0F).requiresTool().luminance(s -> 5)), true);
    public static final Block RESONITE_ORE = register("resonite_ore", new ExperienceDroppingBlock(UniformIntProvider.create(5, 9),
            AbstractBlock.Settings.copy(Blocks.DEEPSLATE).strength(5.0F, 6.0F).requiresTool().luminance(s -> 4)), true);

    // Bloques de gema (9 gemas): sirven para las manzanas encantadas y los gólems.
    public static final Block UMBRITE_BLOCK = register("umbrite_block", new Block(AbstractBlock.Settings.copy(Blocks.IRON_BLOCK)
            .mapColor(MapColor.PURPLE).luminance(s -> 4)), true);
    public static final Block DRACONITE_BLOCK = register("draconite_block", new Block(AbstractBlock.Settings.copy(Blocks.DIAMOND_BLOCK)
            .mapColor(MapColor.RED).luminance(s -> 6)), true);
    public static final Block RESONITE_BLOCK = register("resonite_block", new Block(AbstractBlock.Settings.copy(Blocks.DIAMOND_BLOCK)
            .mapColor(MapColor.CYAN).luminance(s -> 5)), true);

    private static <T extends Block> T register(String name, T block, boolean withItem) {
        Identifier id = Identifier.of(DragonRealmMod.MOD_ID, name);
        Registry.register(Registries.BLOCK, id, block);
        if (withItem) {
            Registry.register(Registries.ITEM, id, new BlockItem(block, new Item.Settings()));
            WITH_ITEMS.add(block);
        }
        return block;
    }

    /** Fuerza la carga de la clase (y por lo tanto el registro). */
    public static void init() {}
}
