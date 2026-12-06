package com.mimod.entity;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.EvokerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Formatting;
import net.minecraft.world.World;

/** Archimago (jefe de la Torre del mago): hechicero que en su segunda fase llama a 2 vigías del vacío y gana Velocidad II. */
public class ArchmageEntity extends VoidSorcererEntity {
    private final BossBarSupport bossBar = new BossBarSupport("entity.mimod.archmage", Formatting.BLUE, BossBar.Color.BLUE);

    public ArchmageEntity(EntityType<? extends EvokerEntity> type, World world) {
        super(type, world);
        experiencePoints = 300;
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return VoidSorcererEntity.createAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 450.0)
                .add(EntityAttributes.GENERIC_ARMOR, 6.0)
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 0.8);
    }

    @Override
    protected void mobTick() {
        super.mobTick();
        if (bossBar.tick(this) && getWorld() instanceof ServerWorld world) {
            BossBarSupport.summon(world, this, ModEntities.VOID_WATCHER, 2);
            addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, StatusEffectInstance.INFINITE, 1));
        }
    }

    @Override public boolean cannotDespawn() { return true; }
    @Override public void onStartedTrackingBy(ServerPlayerEntity player) { super.onStartedTrackingBy(player); bossBar.add(player); }
    @Override public void onStoppedTrackingBy(ServerPlayerEntity player) { super.onStoppedTrackingBy(player); bossBar.remove(player); }
}
