package com.mimod.artifact;

import com.mimod.entity.ModEntities;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;

/** Mímico (idea de Artifacts): parece un cofre quieto; muerde si te acercas o lo golpeas y suelta una baratija. */
public class Mimic extends HostileEntity {
    public static final EntityType<Mimic> MIMIC = ModEntities.register("mimic",
            EntityType.Builder.create(Mimic::new, SpawnGroup.MONSTER).dimensions(0.9F, 0.9F), 0x8A5A2A, 0x3A2A1A);

    public Mimic(EntityType<? extends HostileEntity> type, World world) {
        super(type, world);
        experiencePoints = 15;
    }

    public static DefaultAttributeContainer.Builder attributes() {
        return HostileEntity.createHostileAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, 50)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 7).add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.3)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 6).add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 0.8);
    }

    @Override
    protected void initGoals() {
        goalSelector.add(1, new MeleeAttackGoal(this, 1.2, false));
        targetSelector.add(1, new RevengeGoal(this));
        targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, 10, true, false, p -> p.squaredDistanceTo(this) < 9));
    }

    /** ¿Está disfrazado? (sin objetivo, quieto y mirando a un punto cardinal). */
    public boolean disguised() {
        return getTarget() == null;
    }

    @Override
    public void tick() {
        super.tick();
        if (disguised() && !getWorld().isClient) {
            float yaw = Math.round(getYaw() / 90F) * 90F;
            setYaw(yaw);
            setBodyYaw(yaw);
            setHeadYaw(yaw);
            getNavigation().stop();
        }
    }

    @Override
    public boolean cannotDespawn() {
        return true;
    }

    @Override
    public boolean canImmediatelyDespawn(double distance) {
        return false;
    }

    public static void init() {
        FabricDefaultAttributeRegistry.register(MIMIC, attributes());
        Trinkets.init();
    }
}
