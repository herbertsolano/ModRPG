package com.mimod.info;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.Registries;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.state.property.IntProperty;
import net.minecraft.state.property.Property;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Qué es lo que mira el jugador (bloque o criatura): nombre, herramienta, crecimiento, vida y mod de origen. */
public final class LookInfo {
    private LookInfo() {}

    public static String modName(Identifier id) {
        return FabricLoader.getInstance().getModContainer(id.getNamespace()).map(c -> c.getMetadata().getName()).orElse(id.getNamespace());
    }

    /** Herramienta que pide el bloque ("pickaxe", "axe", "shovel", "hoe") o null. */
    public static String tool(BlockState state) {
        if (state.isIn(BlockTags.PICKAXE_MINEABLE)) return "pickaxe";
        if (state.isIn(BlockTags.AXE_MINEABLE)) return "axe";
        if (state.isIn(BlockTags.SHOVEL_MINEABLE)) return "shovel";
        if (state.isIn(BlockTags.HOE_MINEABLE)) return "hoe";
        return null;
    }

    /** Crecimiento 0..100 de un bloque con edad (cultivos, brotes...), o -1. */
    public static int growth(BlockState state) {
        for (Property<?> property : state.getProperties()) {
            if (property instanceof IntProperty age && property.getName().equals("age")) {
                int max = Collections.max(age.getValues());
                return max == 0 ? 100 : state.get(age) * 100 / max;
            }
        }
        return -1;
    }

    public static List<Text> block(World world, BlockPos pos, PlayerEntity player) {
        BlockState state = world.getBlockState(pos);
        List<Text> lines = new ArrayList<>();
        lines.add(state.getBlock().getName().copy().formatted(Formatting.WHITE));
        if (state.getHardness(world, pos) < 0) {
            lines.add(Text.translatable("look.mimod.unbreakable").formatted(Formatting.DARK_RED));
        } else {
            String tool = tool(state);
            boolean harvest = player.canHarvest(state);
            if (tool != null) lines.add(Text.translatable("look.mimod.tool", Text.translatable("look.mimod.tool." + tool))
                    .formatted(harvest ? Formatting.GREEN : Formatting.RED));
            else if (!harvest) lines.add(Text.translatable("look.mimod.no_drop").formatted(Formatting.RED));
        }
        int growth = growth(state);
        if (growth >= 0) lines.add(growth >= 100 ? Text.translatable("look.mimod.grown").formatted(Formatting.GREEN)
                : Text.translatable("look.mimod.growth", growth).formatted(Formatting.YELLOW));
        lines.add(Text.literal(modName(Registries.BLOCK.getId(state.getBlock()))).formatted(Formatting.BLUE, Formatting.ITALIC));
        return lines;
    }

    public static List<Text> entity(Entity entity) {
        List<Text> lines = new ArrayList<>();
        lines.add(entity.getDisplayName().copy().formatted(Formatting.WHITE));
        if (entity instanceof LivingEntity living) {
            lines.add(Text.translatable("look.mimod.health", String.format("%.1f", living.getHealth()), String.format("%.0f", living.getMaxHealth()))
                    .formatted(Formatting.RED));
            if (living.getArmor() > 0) lines.add(Text.translatable("look.mimod.armor", living.getArmor()).formatted(Formatting.GRAY));
        }
        if (entity instanceof TameableEntity tame && tame.isTamed()) {
            Text owner = tame.getOwner() != null ? tame.getOwner().getName() : Text.translatable("look.mimod.someone");
            lines.add(Text.translatable("look.mimod.owner", owner).formatted(Formatting.AQUA));
        }
        if (entity instanceof PassiveEntity passive && passive.isBaby()) lines.add(Text.translatable("look.mimod.baby").formatted(Formatting.YELLOW));
        lines.add(Text.literal(modName(Registries.ENTITY_TYPE.getId(entity.getType()))).formatted(Formatting.BLUE, Formatting.ITALIC));
        return lines;
    }
}
