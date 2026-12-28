package com.mimod.item;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.List;

/** Imán: encendido (clic derecho; brilla), atrae los objetos y la experiencia cercanos mientras está en el inventario. */
public class MagnetItem extends Item {
    private final double radius;

    public MagnetItem(double radius, Settings settings) {
        super(settings);
        this.radius = radius;
    }

    public static boolean isOn(ItemStack stack) {
        return Boolean.TRUE.equals(stack.get(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE));
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        boolean on = !isOn(stack);
        stack.set(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, on);
        user.playSound(on ? SoundEvents.BLOCK_BEACON_ACTIVATE : SoundEvents.BLOCK_BEACON_DEACTIVATE, 0.5F, 1.6F);
        user.sendMessage(Text.translatable(on ? "item.mimod.magnet.on" : "item.mimod.magnet.off"), true);
        return TypedActionResult.success(stack, world.isClient);
    }

    @Override
    public void inventoryTick(ItemStack stack, World world, Entity entity, int slot, boolean selected) {
        if (!world.isClient && world.getTime() % 2 == 0 && isOn(stack) && entity instanceof PlayerEntity player && !player.isSpectator()) {
            pull(world, player, radius);
        }
    }

    /** Empuja hacia el jugador los objetos y orbes a menos de {@code radius} bloques. Devuelve cuántos. */
    public static int pull(World world, PlayerEntity player, double radius) {
        List<Entity> targets = world.getEntitiesByClass(Entity.class, player.getBoundingBox().expand(radius),
                e -> e.isAlive() && (e instanceof ItemEntity item && !item.cannotPickup() || e instanceof ExperienceOrbEntity));
        for (Entity e : targets) {
            Vec3d toPlayer = player.getPos().add(0, 0.5, 0).subtract(e.getPos());
            e.setVelocity(toPlayer.normalize().multiply(Math.min(0.6, toPlayer.length() * 0.2)));
            e.velocityDirty = true;
        }
        return targets.size();
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(Text.translatable("tooltip.mimod.magnet", (int) radius).formatted(Formatting.GRAY));
        tooltip.add(Text.translatable(isOn(stack) ? "item.mimod.magnet.on" : "item.mimod.magnet.off").formatted(isOn(stack) ? Formatting.GREEN : Formatting.DARK_GRAY));
    }
}
