package com.mimod.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.world.World;

/** Monstruo cuerpo a cuerpo con las metas de siempre: persigue al jugador, devuelve los golpes y, si no, pasea. */
public abstract class Brawler extends HostileEntity {
    protected Brawler(EntityType<? extends HostileEntity> type, World world) {
        super(type, world);
    }

    @Override
    protected void initGoals() {
        fight(1.1, false);
    }

    /** {@code relentless} = no suelta a su presa aunque se quede sin camino, y pasea más despacio. */
    protected final void fight(double speed, boolean relentless) {
        goalSelector.add(1, new SwimGoal(this));
        goalSelector.add(2, new MeleeAttackGoal(this, speed, relentless));
        goalSelector.add(7, new WanderAroundFarGoal(this, relentless ? 0.6 : 0.8));
        goalSelector.add(8, new LookAtEntityGoal(this, PlayerEntity.class, 12.0F));
        goalSelector.add(9, new LookAroundGoal(this));
        targetSelector.add(1, new RevengeGoal(this));
        targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true));
    }

    /** Vida, daño, armadura, velocidad, firmeza ante los empujones (0-1) y a cuántos bloques ve a su presa. */
    public static DefaultAttributeContainer.Builder attributes(double health, double damage, double armor, double speed, double steady, double sight) {
        return createHostileAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, health).add(EntityAttributes.GENERIC_ATTACK_DAMAGE, damage)
                .add(EntityAttributes.GENERIC_ARMOR, armor).add(EntityAttributes.GENERIC_MOVEMENT_SPEED, speed)
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, steady).add(EntityAttributes.GENERIC_FOLLOW_RANGE, sight);
    }

    /** Golpe que, si acierta, deja un efecto. Devuelve si acertó. */
    public static boolean curse(boolean hit, LivingEntity from, Entity target, RegistryEntry<StatusEffect> effect, int ticks, int level) {
        if (hit && target instanceof LivingEntity living) living.addStatusEffect(new StatusEffectInstance(effect, ticks, level), from);
        return hit;
    }
}
