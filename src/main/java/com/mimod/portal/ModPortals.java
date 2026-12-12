package com.mimod.portal;

import com.mimod.DragonRealmMod;
import com.mimod.ModBlocks;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;

import java.util.List;

public final class ModPortals {
    private ModPortals() {}

    /** Marco de piedra del End + ojo de ender. */
    public static final PortalLink DRAGON_REALM = new PortalLink(DragonRealmMod.DRAGON_REALM,
            frameTag("dragon_portal_frame"), Items.ENDER_EYE,
            () -> ModBlocks.DRAGON_PORTAL, () -> Blocks.OBSIDIAN, () -> Blocks.END_STONE_BRICKS);

    /** Marco de obsidiana dracónica + fragmento de amatista. */
    public static final PortalLink VOID_LANDS = new PortalLink(DragonRealmMod.VOID_LANDS,
            frameTag("void_portal_frame"), Items.AMETHYST_SHARD,
            () -> ModBlocks.VOID_PORTAL, () -> ModBlocks.VOID_STONE_BRICKS, () -> ModBlocks.DRACONIC_OBSIDIAN);

    /** Marco de obsidiana de sculk + fragmento de eco. */
    public static final PortalLink SCULK_ABYSS = new PortalLink(DragonRealmMod.SCULK_ABYSS,
            frameTag("sculk_portal_frame"), Items.ECHO_SHARD,
            () -> ModBlocks.SCULK_PORTAL, () -> Blocks.DEEPSLATE_TILES, () -> ModBlocks.SCULK_OBSIDIAN);

    /** Marco de cuarzo + pluma: la Isla del Cielo. */
    public static final PortalLink SKY_REALM = new PortalLink(DragonRealmMod.SKY_REALM,
            frameTag("sky_portal_frame"), Items.FEATHER,
            () -> ModBlocks.SKY_PORTAL, () -> com.mimod.adventure.Adventures.CLOUD, () -> Blocks.QUARTZ_BLOCK);

    /** Marco de prismarina + concha de nautilo: el Abismo Marino. */
    public static final PortalLink SEA_ABYSS = new PortalLink(DragonRealmMod.SEA_ABYSS,
            frameTag("sea_portal_frame"), Items.NAUTILUS_SHELL,
            () -> ModBlocks.SEA_PORTAL, () -> Blocks.PRISMARINE_BRICKS, () -> Blocks.DARK_PRISMARINE);

    /** Marco de bloques de musgo + bayas luminosas: el Bosque del Ocaso. */
    public static final PortalLink DUSK_FOREST = new PortalLink(DragonRealmMod.DUSK_FOREST,
            frameTag("dusk_portal_frame"), Items.GLOW_BERRIES,
            () -> ModBlocks.DUSK_PORTAL, () -> Blocks.MOSS_BLOCK, () -> Blocks.MOSSY_STONE_BRICKS);

    public static final List<PortalLink> ALL = List.of(DRAGON_REALM, VOID_LANDS, SCULK_ABYSS, SKY_REALM, SEA_ABYSS, DUSK_FOREST);

    private static TagKey<Block> frameTag(String name) {
        return TagKey.of(RegistryKeys.BLOCK, Identifier.of(DragonRealmMod.MOD_ID, name));
    }
}
