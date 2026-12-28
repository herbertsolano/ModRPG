package com.mimod.item;

import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.item.AxeItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.PickaxeItem;
import net.minecraft.item.ShovelItem;
import net.minecraft.item.ToolMaterial;
import net.minecraft.recipe.RecipeType;
import net.minecraft.recipe.input.SingleStackRecipeInput;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

import static com.mimod.DragonRealmMod.id;

/**
 * Herramientas de umbrita, draconita y resonita, con habilidad (agachado se desactiva):
 * picos — umbrita: mina la veta entera; draconita: funde lo que mina; resonita: 3x3.
 * Hachas: talan el árbol entero. Palas: cavan 3x3.
 */
public final class GemTools {
    private GemTools() {}

    public static final Item UMBRITE_PICKAXE = pickaxe("umbrite", ModToolMaterials.UMBRITE);
    public static final Item DRACONITE_PICKAXE = pickaxe("draconite", ModToolMaterials.DRACONITE);
    public static final Item RESONITE_PICKAXE = pickaxe("resonite", ModToolMaterials.RESONITE);
    public static final List<Item> AXES = List.of(axe("umbrite", ModToolMaterials.UMBRITE), axe("draconite", ModToolMaterials.DRACONITE),
            axe("resonite", ModToolMaterials.RESONITE));
    public static final List<Item> SHOVELS = List.of(shovel("umbrite", ModToolMaterials.UMBRITE), shovel("draconite", ModToolMaterials.DRACONITE),
            shovel("resonite", ModToolMaterials.RESONITE));
    public static final int VEIN_LIMIT = 32, TREE_LIMIT = 96;
    private static boolean chaining;

    private static Item.Settings settings(String name) {
        return name.equals("umbrite") ? new Item.Settings() : new Item.Settings().fireproof();
    }

    private static Item pickaxe(String name, ToolMaterial material) {
        return register(name + "_pickaxe", new PickaxeItem(material, settings(name).attributeModifiers(PickaxeItem.createAttributeModifiers(material, 1.0F, -2.8F))));
    }

    private static Item axe(String name, ToolMaterial material) {
        return register(name + "_axe", new AxeItem(material, settings(name).attributeModifiers(AxeItem.createAttributeModifiers(material, 5.0F, -3.0F))));
    }

    private static Item shovel(String name, ToolMaterial material) {
        return register(name + "_shovel", new ShovelItem(material, settings(name).attributeModifiers(ShovelItem.createAttributeModifiers(material, 1.5F, -3.0F))));
    }

    private static Item register(String name, Item item) {
        return Registry.register(Registries.ITEM, id(name), item);
    }

    public static List<Item> all() {
        List<Item> all = new ArrayList<>(List.of(UMBRITE_PICKAXE, DRACONITE_PICKAXE, RESONITE_PICKAXE));
        all.addAll(AXES);
        all.addAll(SHOVELS);
        return all;
    }

    /** Herramientas que rompen 3x3 (como el mazo). */
    public static boolean isAreaTool(ItemStack stack) {
        return stack.isOf(RESONITE_PICKAXE) || SHOVELS.contains(stack.getItem());
    }

    private static final Map<String, String> TOOLTIPS = Map.of("umbrite_pickaxe", "vein", "draconite_pickaxe", "smelt",
            "resonite_pickaxe", "area", "axe", "fell", "shovel", "area");

    /** Clave de la descripción de la habilidad, o null. */
    public static String tooltip(Item item) {
        if (!all().contains(item)) return null;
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
