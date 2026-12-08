package com.mimod.entity;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.ai.control.AquaticMoveControl;
import net.minecraft.entity.ai.control.YawAdjustingLookControl;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.goal.SitGoal;
import net.minecraft.entity.ai.goal.SwimAroundGoal;
import net.minecraft.entity.ai.goal.TemptGoal;
import net.minecraft.entity.ai.goal.TrackOwnerAttackerGoal;
import net.minecraft.entity.ai.pathing.EntityNavigation;
import net.minecraft.entity.ai.pathing.SwimNavigation;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * Manta abisal: montura submarina del Abismo Marino. Se doma con pescado; montada nada hacia donde miras
 * (arriba y abajo incluidos) y da al jinete respiración acuática, visión nocturna y gracia del delfín.
 */
public class AbyssalMantaEntity extends MountEntity {
    public AbyssalMantaEntity(EntityType<? extends TameableEntity> type, World world) {
        super(type, world);
        moveControl = new AquaticMoveControl(this, 85, 10, 0.1F, 0.5F, false);
        lookControl = new YawAdjustingLookControl(this, 10);
    }

    @Override
    protected void initGoals() {
        goalSelector.add(2, new SitGoal(this));
        goalSelector.add(3, new MeleeAttackGoal(this, 1.2, true));
        goalSelector.add(4, new TemptGoal(this, 1.1, stack -> Kind.ABYSSAL_MANTA.food.test(stack), false));
        goalSelector.add(7, new SwimAroundGoal(this, 1.0, 10));
        goalSelector.add(9, new LookAroundGoal(this));
        targetSelector.add(1, new TrackOwnerAttackerGoal(this));
        targetSelector.add(3, new RevengeGoal(this));
    }

    @Override
    protected EntityNavigation createNavigation(World world) {
        return new SwimNavigation(this, world);
    }

    @Override
    public boolean isPushedByFluids() {
        return false;
    }

    @Override
    public void travel(Vec3d input) {
        if (isTouchingWater() && DragonPetEntity.flyRidden(this, input)) return;
        if (isTouchingWater() && canMoveVoluntarily()) {
            updateVelocity(getMovementSpeed() * 0.1F, input);
            move(MovementType.SELF, getVelocity());
            setVelocity(getVelocity().multiply(0.9));
            return;
        }
        super.travel(input);
    }

    @Override
    protected void mobTick() {
        super.mobTick();
        if (age % 20 == 0 && getControllingPassenger() instanceof PlayerEntity rider) {
            rider.addStatusEffect(new StatusEffectInstance(StatusEffects.WATER_BREATHING, 60, 0, true, false));
            rider.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 260, 0, true, false));
            rider.addStatusEffect(new StatusEffectInstance(StatusEffects.DOLPHINS_GRACE, 60, 0, true, false));
        }
    }
}
