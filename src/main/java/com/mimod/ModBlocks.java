package com.mimod;

import com.mimod.portal.ModPortals;
import com.mimod.portal.RealmPortalBlock;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.AmethystClusterBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.ExperienceDroppingBlock;
import net.minecraft.block.FlowerBlock;
import net.minecraft.block.LeavesBlock;
import net.minecraft.block.MapColor;
import net.minecraft.block.PillarBlock;
import net.minecraft.block.SaplingBlock;
import net.minecraft.block.SaplingGenerator;
import net.minecraft.block.enums.NoteBlockInstrument;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.math.intprovider.UniformIntProvider;

import java.util.Optional;

import static com.mimod.DragonRealmMod.id;

public final class ModBlocks {
    private ModBlocks() {}


    /** Bloques de portal: se crean dentro de un marco válido al usar su objeto de encendido (ver ModPortals). */
    public static final RealmPortalBlock DRAGON_PORTAL = Register.bare("dragon_portal",
            new RealmPortalBlock(() -> ModPortals.DRAGON_REALM, portalSettings()));
    public static final RealmPortalBlock VOID_PORTAL = Register.bare("void_portal",
            new RealmPortalBlock(() -> ModPortals.VOID_LANDS, portalSettings()));
    public static final RealmPortalBlock SCULK_PORTAL = Register.bare("sculk_portal",
            new RealmPortalBlock(() -> ModPortals.SCULK_ABYSS, portalSettings()));
    public static final RealmPortalBlock SKY_PORTAL = Register.bare("sky_portal",
            new RealmPortalBlock(() -> ModPortals.SKY_REALM, portalSettings()));
    public static final RealmPortalBlock SEA_PORTAL = Register.bare("sea_portal",
            new RealmPortalBlock(() -> ModPortals.SEA_ABYSS, portalSettings()));
    public static final RealmPortalBlock DUSK_PORTAL = Register.bare("dusk_portal",
            new RealmPortalBlock(() -> ModPortals.DUSK_FOREST, portalSettings()));

    private static AbstractBlock.Settings portalSettings() {
        return AbstractBlock.Settings.create().noCollision().strength(-1.0F).sounds(BlockSoundGroup.GLASS)
                .luminance(state -> 11).pistonBehavior(PistonBehavior.BLOCK).dropsNothing();
    }

    // ---------------------------------------------------------------- terreno del Dragon Realm
    public static final Block VOID_STONE = Register.block("void_stone", new Block(AbstractBlock.Settings.create()
            .mapColor(MapColor.PURPLE).instrument(NoteBlockInstrument.BASEDRUM)
            .requiresTool().strength(1.8F, 6.0F)));

    public static final Block VOID_STONE_BRICKS = Register.block("void_stone_bricks", new Block(AbstractBlock.Settings.copy(VOID_STONE)));

    public static final Block VOID_SOIL = Register.block("void_soil", new Block(AbstractBlock.Settings.create()
            .mapColor(MapColor.TERRACOTTA_PURPLE).strength(0.5F).sounds(BlockSoundGroup.ROOTED_DIRT)));

    public static final Block VOID_GRASS = Register.block("void_grass", new Block(AbstractBlock.Settings.create()
            .mapColor(MapColor.PURPLE).strength(0.6F).sounds(BlockSoundGroup.MOSS_BLOCK)));

    public static final Block DRAGON_ASH = Register.block("dragon_ash", new Block(AbstractBlock.Settings.create()
            .mapColor(MapColor.GRAY).strength(0.5F).sounds(BlockSoundGroup.SAND)));

    public static final Block VOID_LOG = Register.block("void_log", new PillarBlock(AbstractBlock.Settings.create()
            .mapColor(MapColor.PURPLE).instrument(NoteBlockInstrument.BASS)
            .strength(2.0F).sounds(BlockSoundGroup.WOOD).burnable()));

    public static final Block VOID_PLANKS = Register.block("void_planks", new Block(AbstractBlock.Settings.create()
            .mapColor(MapColor.PURPLE).instrument(NoteBlockInstrument.BASS)
            .strength(2.0F, 3.0F).sounds(BlockSoundGroup.WOOD).burnable()));

    public static final Block VOID_LEAVES = Register.block("void_leaves", new LeavesBlock(AbstractBlock.Settings.create()
            .mapColor(MapColor.PURPLE).strength(0.2F).ticksRandomly().sounds(BlockSoundGroup.GRASS)
            .nonOpaque().allowsSpawning((s, w, p, t) -> false).suffocates((s, w, p) -> false)
            .blockVision((s, w, p) -> false).burnable().pistonBehavior(PistonBehavior.DESTROY)
            .solidBlock((s, w, p) -> false)));

    public static final SaplingGenerator VOID_TREE_GENERATOR = new SaplingGenerator("mimod_void", Optional.empty(),
            Optional.of(RegistryKey.of(RegistryKeys.CONFIGURED_FEATURE, id("void_tree"))),
            Optional.empty());

    public static final Block VOID_SAPLING = Register.block("void_sapling", new SaplingBlock(VOID_TREE_GENERATOR,
            AbstractBlock.Settings.create().mapColor(MapColor.PURPLE).noCollision().ticksRandomly().breakInstantly()
                    .sounds(BlockSoundGroup.GRASS).pistonBehavior(PistonBehavior.DESTROY)));

    public static final Block VOID_BLOOM = Register.block("void_bloom", new FlowerBlock(StatusEffects.NIGHT_VISION, 8.0F,
            AbstractBlock.Settings.create().mapColor(MapColor.CYAN).noCollision().breakInstantly()
                    .sounds(BlockSoundGroup.GRASS).luminance(s -> 7).offset(AbstractBlock.OffsetType.XZ)
                    .pistonBehavior(PistonBehavior.DESTROY)));

    /** Marco del portal a las Tierras del Vacío: 4 obsidianas + 1 corazón del dragón = 5. */
    public static final Block DRACONIC_OBSIDIAN = Register.block("draconic_obsidian", new Block(AbstractBlock.Settings.copy(Blocks.OBSIDIAN)
            .mapColor(MapColor.PURPLE).luminance(s -> 7)));

    /** Marco del portal al Abismo de Sculk: 8 obsidianas + 1 fragmento de eco = 8. */
    public static final Block SCULK_OBSIDIAN = Register.block("sculk_obsidian", new Block(AbstractBlock.Settings.copy(Blocks.OBSIDIAN)
            .mapColor(MapColor.CYAN).luminance(s -> 5)));

    public static final Block DRAGON_CRYSTAL_BLOCK = Register.block("dragon_crystal_block", new Block(AbstractBlock.Settings.create()
            .mapColor(MapColor.CYAN).strength(1.5F).sounds(BlockSoundGroup.AMETHYST_BLOCK)
            .luminance(s -> 14).requiresTool().nonOpaque()));

    public static final Block DRAGON_CRYSTAL_CLUSTER = Register.block("dragon_crystal_cluster", new AmethystClusterBlock(7.0F, 3.0F,
            AbstractBlock.Settings.create().mapColor(MapColor.CYAN).solid().nonOpaque().ticksRandomly()
                    .sounds(BlockSoundGroup.AMETHYST_CLUSTER).strength(1.5F).luminance(s -> 10)
                    .pistonBehavior(PistonBehavior.DESTROY)));

    // Menas: un solo bloque por chunk, y no en todos (ver SingleOreFeature). Sueltan su gema; experiencia como el diamante.
    public static final Block UMBRITE_ORE = Register.block("umbrite_ore", new ExperienceDroppingBlock(UniformIntProvider.create(3, 7),
            AbstractBlock.Settings.copy(VOID_STONE).strength(4.0F, 4.0F).requiresTool().luminance(s -> 3)));
    public static final Block DRACONITE_ORE = Register.block("draconite_ore", new ExperienceDroppingBlock(UniformIntProvider.create(4, 8),
            AbstractBlock.Settings.copy(Blocks.END_STONE).strength(4.5F, 9.0F).requiresTool().luminance(s -> 5)));
    public static final Block RESONITE_ORE = Register.block("resonite_ore", new ExperienceDroppingBlock(UniformIntProvider.create(5, 9),
            AbstractBlock.Settings.copy(Blocks.DEEPSLATE).strength(5.0F, 6.0F).requiresTool().luminance(s -> 4)));

    // Bloques de gema (9 gemas): sirven para las manzanas encantadas y los gólems.
    public static final Block UMBRITE_BLOCK = Register.block("umbrite_block", new Block(AbstractBlock.Settings.copy(Blocks.IRON_BLOCK)
            .mapColor(MapColor.PURPLE).luminance(s -> 4)));
    public static final Block DRACONITE_BLOCK = Register.block("draconite_block", new Block(AbstractBlock.Settings.copy(Blocks.DIAMOND_BLOCK)
            .mapColor(MapColor.RED).luminance(s -> 6)));
    public static final Block RESONITE_BLOCK = Register.block("resonite_block", new Block(AbstractBlock.Settings.copy(Blocks.DIAMOND_BLOCK)
            .mapColor(MapColor.CYAN).luminance(s -> 5)));

    /** Fuerza la carga de la clase (y por lo tanto el registro). */
    public static void init() {}
}
