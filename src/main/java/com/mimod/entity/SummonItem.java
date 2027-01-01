package com.mimod.entity;

import com.mimod.world.ModSounds;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

/** Se usa en el suelo y hace aparecer a su criatura: una mascota, que nace siendo de quien la usa, o un jefe. */
public class SummonItem extends Item {
    private final Supplier<? extends EntityType<?>> type;
    /** Única dimensión donde funciona, o null. */
    private final @Nullable RegistryKey<World> dimension;

    public SummonItem(Supplier<? extends EntityType<?>> type, @Nullable RegistryKey<World> dimension, Settings settings) {
        super(settings);
        this.type = type;
        this.dimension = dimension;
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        if (!(context.getWorld() instanceof ServerWorld world) || context.getPlayer() == null) return ActionResult.SUCCESS;
        if (dimension != null && world.getRegistryKey() != dimension) {
            context.getPlayer().sendMessage(Text.translatable("message.mimod.summon_wrong_dimension").formatted(Formatting.GRAY), true);
            return ActionResult.FAIL;
        }
        Entity summoned = type.get().spawn(world, context.getBlockPos().up(), SpawnReason.MOB_SUMMONED);
        if (summoned == null) return ActionResult.FAIL;
        boolean pet = summoned instanceof TameableEntity;
        if (summoned instanceof TameableEntity baby) baby.setOwner(context.getPlayer());
        context.getStack().decrementUnlessCreative(1, context.getPlayer());
        world.playSound(null, context.getBlockPos(), pet ? SoundEvents.ENTITY_TURTLE_EGG_HATCH : ModSounds.BOSS_APPEAR,
                pet ? SoundCategory.NEUTRAL : SoundCategory.HOSTILE, 1.0F, 0.8F);
        return ActionResult.CONSUME;
    }
}
