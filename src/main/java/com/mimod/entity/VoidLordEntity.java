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

/** Señor del Vacío (jefe): hechicero gigante. Bajo la mitad de vida llama a 3 ballesteros y gana Resistencia II. */
public class VoidLordEntity extends VoidSorcererEntity {
    private final BossBarSupport bossBar = new BossBarSupport("entity.mimod.void_lord", Formatting.DARK_PURPLE, BossBar.Color.PURPLE);

    public VoidLordEntity(EntityType<? extends EvokerEntity> type, World world) {
        super(type, world);
        experiencePoints = 400;
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return VoidSorcererEntity.createAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 750.0)
                .add(EntityAttributes.GENERIC_ARMOR, 10.0)
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 0.8);
    }

    @Override
    protected void mobTick() {
        super.mobTick();
        if (bossBar.tick(this) && getWorld() instanceof ServerWorld world) {
            BossBarSupport.summon(world, this, ModEntities.VOID_CROSSBOWMAN, 3);
            addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, StatusEffectInstance.INFINITE, 1));
        }
    }

    @Override public boolean cannotDespawn() { return true; }
    @Override public void onStartedTrackingBy(ServerPlayerEntity player) { super.onStartedTrackingBy(player); bossBar.add(player); }
    @Override public void onStoppedTrackingBy(ServerPlayerEntity player) { super.onStoppedTrackingBy(player); bossBar.remove(player); }
}
