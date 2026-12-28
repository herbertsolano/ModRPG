package com.mimod.entity;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.EvokerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Formatting;
import net.minecraft.world.World;

/**
 * Hechicero jefe: bajo la mitad de vida llama a sus sirvientes y gana un efecto.
 * Archimago (Torre del mago): 2 vigías del vacío y Velocidad II. Señor del Vacío: 3 ballesteros y Resistencia II.
 */
public class SorcererBossEntity extends VoidSorcererEntity {
    private final BossBarSupport bossBar;

    public SorcererBossEntity(EntityType<? extends EvokerEntity> type, World world) {
        super(type, world);
        experiencePoints = lord() ? 400 : 300;
        bossBar = lord() ? new BossBarSupport("entity.mimod.void_lord", Formatting.DARK_PURPLE, BossBar.Color.PURPLE)
                : new BossBarSupport("entity.mimod.archmage", Formatting.BLUE, BossBar.Color.BLUE);
    }

    private boolean lord() {
        return getType() == ModEntities.VOID_LORD;
    }

    public static DefaultAttributeContainer.Builder createAttributes(double health, double armor) {
        return VoidSorcererEntity.createAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, health)
                .add(EntityAttributes.GENERIC_ARMOR, armor).add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 0.8);
    }

    @Override
    protected void mobTick() {
        super.mobTick();
        if (!bossBar.tick(this) || !(getWorld() instanceof ServerWorld world)) return;
        BossBarSupport.summon(world, this, lord() ? ModEntities.VOID_CROSSBOWMAN : ModEntities.VOID_WATCHER, lord() ? 3 : 2);
        addStatusEffect(new StatusEffectInstance(lord() ? StatusEffects.RESISTANCE : StatusEffects.SPEED, StatusEffectInstance.INFINITE, 1));
    }

    @Override
    public BossBarSupport bossBar() {
        return bossBar;
    }
}
