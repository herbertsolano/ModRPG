package com.mimod.world;

import com.mimod.block.FacingBlock;
import com.mojang.datafixers.util.Pair;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.entry.RegistryEntryList;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.Structure;

import java.util.List;

import static com.mimod.DragonRealmMod.id;

/** Poste indicador (idea de Explorify): al usarlo dice qué estructura explorable queda más cerca, a qué distancia y hacia dónde. */
public final class Guideposts {
    public static final GuidepostBlock GUIDEPOST = Registry.register(Registries.BLOCK, id("guidepost"),
            new GuidepostBlock(AbstractBlock.Settings.copy(Blocks.OAK_FENCE).nonOpaque()));
    public static final Item GUIDEPOST_ITEM = Registry.register(Registries.ITEM, id("guidepost"),
            new BlockItem(GUIDEPOST, new Item.Settings()));
    static final String[] DIRECTIONS = {"south", "southwest", "west", "northwest", "north", "northeast", "east", "southeast"};

    private Guideposts() {}

    public static void init() {}

    /** Estructura explorable más cercana (sin contar otros postes), o null. */
    public static Pair<BlockPos, RegistryEntry<Structure>> nearest(ServerWorld world, BlockPos from, int radiusChunks) {
        var tag = world.getRegistryManager().get(RegistryKeys.STRUCTURE).getEntryList(Dungeons.EXPLORABLE);
        if (tag.isEmpty()) return null;
        List<RegistryEntry<Structure>> targets = tag.get().stream()
                .filter(e -> !e.matchesId(id("guidepost"))).toList();
        return world.getChunkManager().getChunkGenerator().locateStructure(world, RegistryEntryList.of(targets), from, radiusChunks, false);
    }

    /** Rumbo en 8 direcciones (clave de idioma) desde {@code from} hasta {@code to}. */
    public static String direction(BlockPos from, BlockPos to) {
        double angle = Math.toDegrees(Math.atan2(-(to.getX() - from.getX()), to.getZ() - from.getZ()));
        int index = Math.floorMod((int) Math.round(angle / 45.0), 8);
        return DIRECTIONS[index];
    }

    public static Text describe(ServerWorld world, BlockPos from) {
        var found = nearest(world, from, 40);
        if (found == null) return Text.translatable("guidepost.mimod.nothing");
        BlockPos to = found.getFirst();
        Identifier id = found.getSecond().getKey().map(k -> k.getValue()).orElse(Identifier.of("unknown"));
        int distance = (int) Math.sqrt(from.getSquaredDistance(to.getX(), from.getY(), to.getZ()));
        return Text.translatable("guidepost.mimod.points", Text.translatable("structure." + id.getNamespace() + "." + id.getPath()), distance,
                Text.translatable("guidepost.mimod.dir." + direction(from, to)));
    }

    public static class GuidepostBlock extends FacingBlock {
        public GuidepostBlock(Settings settings) {
            super(settings, createCuboidShape(6, 0, 6, 10, 16, 10));
        }

        @Override
        protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
            if (world instanceof ServerWorld server) player.sendMessage(describe(server, pos), false);
            return ActionResult.success(world.isClient);
        }
    }
}
