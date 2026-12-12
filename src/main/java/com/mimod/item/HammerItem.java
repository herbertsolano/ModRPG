package com.mimod.item;

import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.block.BlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.item.MiningToolItem;
import net.minecraft.item.ToolMaterial;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

import java.util.List;

/**
 * Mazo: mina como un pico, pero rompe un área en el plano de la cara golpeada (agachado: solo 1 bloque).
 * {@code radius} = ancho (1 → 3x3, 2 → 5x5) y {@code depth} = capas hacia dentro (reforzado, de impacto, destructor).
 */
public class HammerItem extends MiningToolItem {
    private static boolean breakingArea = false;
    private static Direction hitFace = Direction.UP;
    public final int radius, depth;

    public HammerItem(ToolMaterial material, Settings settings) {
        this(material, settings, 1, 1);
    }

    public HammerItem(ToolMaterial material, Settings settings, int radius, int depth) {
        super(material, BlockTags.PICKAXE_MINEABLE, settings.attributeModifiers(
                createAttributeModifiers(material, 5.0F + radius + depth - 2, -3.2F - 0.1F * (radius + depth - 2))));
        this.radius = radius;
        this.depth = depth;
    }

    /** Tamaño del área: ancho x alto x fondo. */
    public int width() { return radius * 2 + 1; }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(Text.translatable("tooltip.mimod.hammer_area", width(), width(), depth).formatted(Formatting.GRAY));
        tooltip.add(Text.translatable("tooltip.mimod.hammer").formatted(Formatting.DARK_GRAY));
        if (Durability.low(stack)) tooltip.add(Text.translatable("tooltip.mimod.hammer_low").formatted(Formatting.RED));
        super.appendTooltip(stack, context, tooltip, type);
    }

    public static void registerAreaMining() {
        // La cara golpeada se mira antes de romper (después el rayo atravesaría el hueco).
        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) -> {
            if (!breakingArea && areaTool(player.getMainHandStack())) {
                HitResult hit = player.raycast(player.getBlockInteractionRange() + 1, 0, false);
                hitFace = hit instanceof BlockHitResult blockHit && hit.getType() == HitResult.Type.BLOCK
                        ? blockHit.getSide() : Direction.getEntityFacingOrder(player)[0];
            }
            return true;
        });
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            if (breakingArea || player.isSneaking() || !(player instanceof ServerPlayerEntity serverPlayer)) return;
            if (!areaTool(player.getMainHandStack())) return;
            ItemStack tool = player.getMainHandStack();
            int radius = tool.getItem() instanceof HammerItem h ? h.radius : 1;
            int depth = tool.getItem() instanceof HammerItem h ? h.depth : 1;
            breakingArea = true;
            try {
                for (BlockPos target : area(pos, hitFace, radius, depth)) {
                    if (!target.equals(pos) && canAreaBreak(world, serverPlayer, target, state)) {
                        serverPlayer.interactionManager.tryBreakBlock(target.toImmutable());
                    }
                }
            } finally {
                breakingArea = false;
            }
        });
    }

    /** Mazos y herramientas de gema que rompen 3x3 (pico de resonita y palas). */
    private static boolean areaTool(ItemStack stack) {
        return stack.getItem() instanceof HammerItem || GemTools.isAreaTool(stack);
    }

    /** Plano de (2r+1)² perpendicular a la cara golpeada, repetido {@code depth} capas hacia dentro del bloque. */
    public static Iterable<BlockPos> area(BlockPos center, Direction face, int r, int depth) {
        BlockPos far = center.offset(face.getOpposite(), depth - 1);
        BlockPos spread = switch (face.getAxis()) {
            case X -> new BlockPos(0, r, r);
            case Y -> new BlockPos(r, 0, r);
            case Z -> new BlockPos(r, r, 0);
        };
        return BlockPos.iterate(BlockPos.min(center, far).subtract(spread), BlockPos.max(center, far).add(spread));
    }

    /** Solo bloques que el mazo mina bien y que no sean mucho más duros que el del centro (evita romper obsidiana con piedra). */
    private static boolean canAreaBreak(World world, ServerPlayerEntity player, BlockPos pos, BlockState center) {
        ItemStack stack = player.getMainHandStack();
        if (!areaTool(stack)) return false; // se rompió a mitad
        BlockState state = world.getBlockState(pos);
        float hardness = state.getHardness(world, pos);
        return !state.isAir() && hardness >= 0 && stack.isSuitableFor(state)
                && hardness <= center.getHardness(world, pos) * 2 + 1;
    }
}
