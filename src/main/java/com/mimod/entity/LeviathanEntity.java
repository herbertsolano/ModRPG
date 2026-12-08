package com.mimod.entity;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.GuardianEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * Leviatán: jefe del Abismo Marino, serpiente marina mítica (modelo propio, escala 3). Muerde, lanza un chorro de agua
 * que empuja, crea remolinos que arrastran y dan fatiga, y en la segunda fase invoca guardianes del vacío y ahogados.
 * Nada como un guardián pero sin su rayo. Hitbox por partes: cabeza ×1,5, cuerpo ×1, cola ×0,6.
 * Aparece muy poco: peso 1 en la fosa abisal, 1 de cada 10 intentos y nunca con otro a menos de 128 bloques.
 */
public class LeviathanEntity extends GuardianEntity {
    public static final double WHIRLPOOL_RADIUS = 16;
    private final BossBarSupport bossBar = new BossBarSupport("entity.mimod.leviathan", Formatting.DARK_AQUA, BossBar.Color.BLUE);
    private int whirlpoolCooldown = 80;
    private int jetCooldown = 60;
    public static final java.util.List<BigCreatures.PartSpec> PARTS = java.util.List.of(
            new BigCreatures.PartSpec("head", 1.1, 0.3, 0, 0.8F, 1.5F),
            new BigCreatures.PartSpec("body", -0.9, 0.3, 0, 0.75F, 1.0F),
            new BigCreatures.PartSpec("body2", -1.9, 0.3, 0, 0.6F, 1.0F),
            new BigCreatures.PartSpec("tail", -3.0, 0.3, 0, 0.5F, 0.6F));
    private java.util.List<BigCreatures.Part> parts;

    /** Probabilidad extra de aparición natural (además del peso del bioma): 1 de cada 10, y nunca con otro cerca. */
    public static boolean canSpawn(net.minecraft.entity.EntityType<? extends GuardianEntity> type, net.minecraft.world.ServerWorldAccess world,
                                   net.minecraft.entity.SpawnReason reason, net.minecraft.util.math.BlockPos pos, net.minecraft.util.math.random.Random random) {
        if (reason != net.minecraft.entity.SpawnReason.NATURAL && reason != net.minecraft.entity.SpawnReason.CHUNK_GENERATION)
            return GuardianEntity.canSpawn(type, world, reason, pos, random);
        return random.nextInt(10) == 0 && GuardianEntity.canSpawn(type, world, reason, pos, random)
                && world.getEntitiesByClass(LeviathanEntity.class, new net.minecraft.util.math.Box(pos).expand(128), e -> true).isEmpty();
    }

    @Override
    protected void initGoals() {
        super.initGoals();
        // Sin el rayo del guardián (su modelo de serpiente no lo dibuja): muerde de cerca.
        goalSelector.getGoals().removeIf(g -> g.getGoal().getClass().getEnclosingClass() == GuardianEntity.class);
        goalSelector.add(2, new net.minecraft.entity.ai.goal.MeleeAttackGoal(this, 1.3, true));
    }

    public boolean usesGuardianBeam() {
        return goalSelector.getGoals().stream().anyMatch(g -> g.getGoal().getClass().getEnclosingClass() == GuardianEntity.class);
    }

    @Override
    public void remove(RemovalReason reason) {
        BigCreatures.discardParts(parts);
        super.remove(reason);
    }

    public LeviathanEntity(EntityType<? extends GuardianEntity> type, World world) {
        super(type, world);
        experiencePoints = 300;
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return GuardianEntity.createGuardianAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, 900)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 14).add(EntityAttributes.GENERIC_ARMOR, 12)
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 1.0).add(EntityAttributes.GENERIC_SCALE, 3.0)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 40);
    }

    @Override
    protected void mobTick() {
        super.mobTick();
        if (!(getWorld() instanceof ServerWorld world)) return;
        parts = BigCreatures.tickParts(this, parts, PARTS);
        LivingEntity target = getTarget();
        if (--jetCooldown <= 0 && target != null && squaredDistanceTo(target) < 16 * 16 && canSee(target)) {
            Vec3d mouth = getPos().add(getRotationVector().multiply(getWidth())).add(0, getHeight() * 0.5, 0);
            BigCreatures.breathe(world, this, mouth, target.getEyePos().subtract(mouth), 16, 8F, BigCreatures.Breath.WATER);
            world.playSound(null, getBlockPos(), SoundEvents.ENTITY_ELDER_GUARDIAN_AMBIENT, SoundCategory.HOSTILE, 2F, 0.5F);
            jetCooldown = BossBarSupport.phaseTwo(this) ? 50 : 90;
        }
        if (bossBar.tick(this)) {
            BossBarSupport.summon(world, this, ModEntities.VOID_GUARDIAN, 2);
            BossBarSupport.summon(world, this, net.minecraft.entity.EntityType.DROWNED, 3);
        }
        if (--whirlpoolCooldown <= 0 && getTarget() != null) {
            whirlpool(world);
            whirlpoolCooldown = BossBarSupport.phaseTwo(this) ? 80 : 140;
        }
    }

    /** Remolino: arrastra hacia el leviatán a los jugadores cercanos y les da fatiga de minería. Devuelve cuántos atrapó. */
    public int whirlpool(ServerWorld world) {
        int caught = 0;
        for (PlayerEntity player : world.getEntitiesByClass(PlayerEntity.class, getBoundingBox().expand(WHIRLPOOL_RADIUS),
                p -> p.isAlive() && !p.isSpectator() && !p.isCreative())) {
            Vec3d pull = getPos().subtract(player.getPos()).normalize().multiply(0.9);
            player.addVelocity(pull.x, pull.y * 0.5, pull.z);
            player.velocityModified = true;
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.MINING_FATIGUE, 200, 1), this);
            caught++;
        }
        world.spawnParticles(ParticleTypes.BUBBLE_COLUMN_UP, getX(), getY() + 1, getZ(), 80, 4, 2, 4, 0.2);
        world.playSound(null, getBlockPos(), SoundEvents.ENTITY_ELDER_GUARDIAN_CURSE, SoundCategory.HOSTILE, 2F, 0.6F);
        return caught;
    }

    @Override
    public boolean tryAttack(net.minecraft.entity.Entity target) {
        boolean hit = super.tryAttack(target);
        if (hit && target instanceof LivingEntity living) living.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 80, 1), this);
        return hit;
    }

    @Override public void onStartedTrackingBy(ServerPlayerEntity player) { super.onStartedTrackingBy(player); bossBar.add(player); }
    @Override public void onStoppedTrackingBy(ServerPlayerEntity player) { super.onStoppedTrackingBy(player); bossBar.remove(player); }
}
