package com.mimod.entity;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;

import java.util.List;

/** Huevo de mascota: al usarlo en el suelo nace la criatura ya domada por quien lo pone. */
public class PetEggItem extends Item {
    private final EntityType<? extends TameableEntity> type;

    public PetEggItem(EntityType<? extends TameableEntity> type, Settings settings) {
        super(settings);
        this.type = type;
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        if (!(context.getWorld() instanceof ServerWorld world) || context.getPlayer() == null) return ActionResult.SUCCESS;
        TameableEntity pet = type.spawn(world, context.getBlockPos().up(), SpawnReason.SPAWN_EGG);
        if (pet == null) return ActionResult.FAIL;
        pet.setOwner(context.getPlayer());
        context.getStack().decrementUnlessCreative(1, context.getPlayer());
        world.playSound(null, context.getBlockPos(), SoundEvents.ENTITY_TURTLE_EGG_HATCH, SoundCategory.NEUTRAL, 1.0F, 0.8F);
        return ActionResult.CONSUME;
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(Text.translatable(getTranslationKey() + ".desc").formatted(Formatting.GRAY));
    }
}
