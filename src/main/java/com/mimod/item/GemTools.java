package com.mimod.item;

import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.RecipeType;
import net.minecraft.recipe.input.SingleStackRecipeInput;
import net.minecraft.registry.Registries;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Rarity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Herramientas de umbrita, draconita y resonita, con habilidad (agachado se desactiva):
 * picos — umbrita: mina la veta entera; draconita: funde lo que mina; resonita: 3x3.
 * Hachas: talan el árbol entero. Palas: cavan 3x3.
 */
public final class GemTools {
    private GemTools() {}

    public static final List<Item> PICKAXES = gemTools(Gear.Tool.PICKAXE), AXES = gemTools(Gear.Tool.AXE), SHOVELS = gemTools(Gear.Tool.SHOVEL);
    public static final Item UMBRITE_PICKAXE = PICKAXES.get(0), DRACONITE_PICKAXE = PICKAXES.get(1), RESONITE_PICKAXE = PICKAXES.get(2);
    public static final int VEIN_LIMIT = 32, TREE_LIMIT = 96;
    private static boolean chaining;

    private static List<Item> gemTools(Gear.Tool tool) {
        return List.of(Gear.tool("umbrite", ModToolMaterials.UMBRITE, tool, Rarity.COMMON, false),
                Gear.tool("draconite", ModToolMaterials.DRACONITE, tool, Rarity.COMMON, true),
                Gear.tool("resonite", ModToolMaterials.RESONITE, tool, Rarity.COMMON, true));
    }

    /** Herramientas que rompen 3x3 (como el mazo). */
    public static boolean isAreaTool(ItemStack stack) {
        return stack.isOf(RESONITE_PICKAXE) || SHOVELS.contains(stack.getItem());
    }

    private static final Map<String, String> TOOLTIPS = Map.of("umbrite_pickaxe", "vein", "draconite_pickaxe", "smelt",
            "resonite_pickaxe", "area", "axe", "fell", "shovel", "area");

    /** Clave de la descripción de la habilidad, o null. */
    public static String tooltip(Item item) {
        if (!PICKAXES.contains(item) && !AXES.contains(item) && !SHOVELS.contains(item)) return null;
        String path = Registries.ITEM.getId(item).getPath();
        String key = TOOLTIPS.getOrDefault(path, TOOLTIPS.get(path.substring(path.indexOf('_') + 1)));
        return "tooltip.mimod.gem_tool." + key;
    }

    public static void init() {
        // Draconita: lo minado sale ya fundido (con Fortuna incluida).
        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) -> {
            ItemStack tool = player.getMainHandStack();
            if (!tool.isOf(DRACONITE_PICKAXE) || player.isSneaking() || !(world instanceof ServerWorld server) || !tool.isSuitableFor(state)) return true;
            List<ItemStack> drops = Block.getDroppedStacks(state, server, pos, blockEntity, player, tool);
            List<ItemStack> smelted = drops.stream().map(stack -> smelt(server, stack)).toList();
            if (smelted.equals(drops)) return true;
            world.breakBlock(pos, false, player);
            smelted.forEach(stack -> Block.dropStack(world, pos, stack));
            state.onStacksDropped(server, pos, tool, true);
            tool.postMine(world, state, pos, player);
            return false;
        });
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            if (chaining || player.isSneaking() || !(player instanceof ServerPlayerEntity serverPlayer)) return;
            ItemStack tool = player.getMainHandStack();
            if (tool.isOf(UMBRITE_PICKAXE) && state.isIn(ConventionalBlockTags.ORES)) {
                chain(world, serverPlayer, pos, s -> s.isOf(state.getBlock()), VEIN_LIMIT, false);
            } else if (AXES.contains(tool.getItem()) && state.isIn(BlockTags.LOGS)) {
                chain(world, serverPlayer, pos, s -> s.isIn(BlockTags.LOGS), TREE_LIMIT, true);
            }
        });
    }

    /** El resultado de fundir {@code stack} en un horno (o el mismo si no se funde). */
    public static ItemStack smelt(ServerWorld world, ItemStack stack) {
        return world.getRecipeManager().getFirstMatch(RecipeType.SMELTING, new SingleStackRecipeInput(stack), world)
                .map(recipe -> recipe.value().getResult(world.getRegistryManager()).copyWithCount(stack.getCount()))
                .orElse(stack);
    }

    /** Rompe los bloques conectados que cumplen {@code matches} (como si los minara el jugador). Devuelve cuántos. */
    public static int chain(World world, ServerPlayerEntity player, BlockPos start, Predicate<BlockState> matches, int limit, boolean upwardOnly) {
        Set<BlockPos> seen = new HashSet<>(Set.of(start));
        ArrayDeque<BlockPos> queue = new ArrayDeque<>(List.of(start));
        int broken = 0;
        chaining = true;
        try {
            while (!queue.isEmpty() && broken < limit) {
                BlockPos current = queue.poll();
                for (BlockPos next : BlockPos.iterate(current.add(-1, -1, -1), current.add(1, 1, 1))) {
                    if (upwardOnly && next.getY() < start.getY() || seen.contains(next) || !matches.test(world.getBlockState(next))) continue;
                    BlockPos immutable = next.toImmutable();
                    seen.add(immutable);
                    if (player.getMainHandStack().isEmpty() || !player.interactionManager.tryBreakBlock(immutable)) continue;
                    broken++;
                    queue.add(immutable);
                    if (broken >= limit) break;
                }
            }
        } finally {
            chaining = false;
        }
        return broken;
    }
}
