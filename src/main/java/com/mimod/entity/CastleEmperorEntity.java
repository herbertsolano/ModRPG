package com.mimod.entity;

import net.minecraft.entity.EntityData;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.AbstractSkeletonEntity;
import net.minecraft.entity.mob.WitherSkeletonEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.LocalDifficulty;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/**
 * Emperador del Castillo: el jefe más fuerte del mod, al final del castillo gigante.
 *  - Onda sísmica cada 8 s y llamada de 2 monstruos del castillo cada 15 s.
 *  - Bajo la mitad de vida: llama a un jefe del mod (debilitado), gana Fuerza II y Resistencia II (I desde el principio)
 *    y lanza bolas de fuego de dragón cada 3 s.
 */
public class CastleEmperorEntity extends WitherSkeletonEntity {
    private final BossBarSupport bossBar = new BossBarSupport("entity.mimod.castle_emperor", Formatting.GOLD, BossBar.Color.YELLOW);

    public CastleEmperorEntity(EntityType<? extends WitherSkeletonEntity> type, World world) {
        super(type, world);
        experiencePoints = 1500;
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return AbstractSkeletonEntity.createAbstractSkeletonAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 1024.0) // el máximo del juego
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 28.0)
                .add(EntityAttributes.GENERIC_ARMOR, 30.0)
                .add(EntityAttributes.GENERIC_ARMOR_TOUGHNESS, 12.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.3)
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 1.0)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 64.0)
                .add(EntityAttributes.GENERIC_SCALE, 2.0);
    }

    @Override
    protected void initEquipment(Random random, LocalDifficulty localDifficulty) {
        equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.NETHERITE_SWORD));
        for (EquipmentSlot slot : EquipmentSlot.values()) setEquipmentDropChance(slot, 0.0F);
    }

    @Override
    public @Nullable EntityData initialize(ServerWorldAccess world, LocalDifficulty difficulty, SpawnReason spawnReason, @Nullable EntityData entityData) {
        EntityData data = super.initialize(world, difficulty, spawnReason, entityData);
        setPersistent();
        setCustomName(Text.translatable("entity.mimod.castle_emperor"));
        return data;
    }

    @Override
    protected void mobTick() {
        super.mobTick();
        if (!(getWorld() instanceof ServerWorld world)) return;
        if (bossBar.tick(this)) {
            var bosses = ModEntities.BOSSES;
            var boss = bosses.get(random.nextInt(bosses.size())).spawn(world, getBlockPos().add(3, 0, 0), SpawnReason.MOB_SUMMONED);
            if (boss != null) BossBarSupport.weaken(boss);
            addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, StatusEffectInstance.INFINITE, 1));
            addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, StatusEffectInstance.INFINITE, 1));
        }
        // Resistencia I siempre (II en la segunda fase): equivale a más vida de la que permite el juego.
        if (!hasStatusEffect(StatusEffects.RESISTANCE)) addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, StatusEffectInstance.INFINITE, 0));
        if (getTarget() == null) return;
        if (age % 160 == 0) BossAbilities.shockwave(this, world, 8, 16F, 1.6, 0.6);
        if (age % 300 == 0) {
            var mobs = com.mimod.world.GrandCastle.mobs();
            if (!mobs.isEmpty()) BossBarSupport.summon(world, this, mobs.get(random.nextInt(mobs.size())), 2);
        }
        if (BossBarSupport.phaseTwo(this) && age % 60 == 0)
            BossAbilities.dragonFireball(world, this, getEyePos(), getTarget());
    }

    @Override
    public boolean handleFallDamage(float fallDistance, float damageMultiplier, DamageSource damageSource) {
        return false;
    }

    @Override public boolean cannotDespawn() { return true; }
    @Override public void onStartedTrackingBy(ServerPlayerEntity player) { super.onStartedTrackingBy(player); bossBar.add(player); }
    @Override public void onStoppedTrackingBy(ServerPlayerEntity player) { super.onStoppedTrackingBy(player); bossBar.remove(player); }
}
