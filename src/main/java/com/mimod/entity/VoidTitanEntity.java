package com.mimod.entity;

import net.minecraft.entity.EntityData;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.RavagerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.LocalDifficulty;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/**
 * Titán del Vacío — el jefe más grande de las Tierras del Vacío (devastador gigante, escala 2.5).
 *
 * Habilidades:
 *  - Pisotón sísmico: daña, empuja y lanza por los aires a los jugadores cercanos.
 *  - Lluvia de meteoros: bolas de fuego de dragón que caen alrededor de su objetivo.
 *  - Fase 2 (por debajo del 50 %): resistencia y llama a 3 dragones del vacío.
 *  - Rugido y embestida del devastador.
 */
public class VoidTitanEntity extends RavagerEntity {
    private final BossBarSupport bossBar = new BossBarSupport("entity.mimod.void_titan", Formatting.DARK_RED, BossBar.Color.RED);
    private int stompCooldown = 100;
    private int meteorCooldown = 200;
    private boolean secondPhase = false;

    public VoidTitanEntity(EntityType<? extends RavagerEntity> type, World world) {
        super(type, world);
        this.experiencePoints = 300;
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return RavagerEntity.createRavagerAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 900.0)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 20.0)
                .add(EntityAttributes.GENERIC_ARMOR, 15.0)
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 1.0)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 48.0)
                .add(EntityAttributes.GENERIC_SCALE, 2.5);
    }

    @Override
    public @Nullable EntityData initialize(ServerWorldAccess world, LocalDifficulty difficulty,
                                           SpawnReason spawnReason, @Nullable EntityData entityData) {
        EntityData data = super.initialize(world, difficulty, spawnReason, entityData);
        setPersistent();
        setCustomName(Text.translatable("entity.mimod.void_titan"));
        return data;
    }

    @Override
    protected void mobTick() {
        super.mobTick();
        bossBar.update(this);
        if (!(getWorld() instanceof ServerWorld world)) return;

        if (!secondPhase && getHealth() < getMaxHealth() / 2) {
            secondPhase = true;
            addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, StatusEffectInstance.INFINITE, 0));
            BossAbilities.summonWyverns(this, world, 3);
            for (ServerPlayerEntity player : bossBar.players()) {
                player.sendMessage(Text.translatable("message.mimod.void_titan.enraged").formatted(Formatting.RED), true);
            }
        }

        if (stompCooldown > 0) stompCooldown--;
        if (meteorCooldown > 0) meteorCooldown--;
        LivingEntity target = getTarget();
        if (target == null || !target.isAlive()) return;

        if (stompCooldown == 0 && squaredDistanceTo(target) < 100.0) {
            BossAbilities.shockwave(this, world, 9.0, 12.0F, 2.0, 0.7);
            stompCooldown = secondPhase ? 80 : 140;
        }
        if (meteorCooldown == 0) {
            int count = secondPhase ? 8 : 5;
            for (int i = 0; i < count; i++) {
                Vec3d sky = target.getPos().add(random.nextGaussian() * 6, 24 + random.nextInt(6), random.nextGaussian() * 6);
                BossAbilities.dragonFireball(world, this, sky, target);
            }
            meteorCooldown = secondPhase ? 200 : 300;
        }
    }

    @Override
    public boolean isFireImmune() {
        return true;
    }

    @Override
    public boolean damage(DamageSource source, float amount) {
        if (source.isOf(DamageTypes.FALL) || source.getAttacker() == this) return false; // incluye sus propios meteoros
        return super.damage(source, amount);
    }

    @Override
    public void onStartedTrackingBy(ServerPlayerEntity player) {
        super.onStartedTrackingBy(player);
        bossBar.add(player);
    }

    @Override
    public void onStoppedTrackingBy(ServerPlayerEntity player) {
        super.onStoppedTrackingBy(player);
        bossBar.remove(player);
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putBoolean("SecondPhase", secondPhase);
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        secondPhase = nbt.getBoolean("SecondPhase");
    }
}
