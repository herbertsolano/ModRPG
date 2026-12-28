package com.mimod.entity;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * Reina Sculk (jefe): sus golpes dan Oscuridad y lanzan por los aires; cada 8 s llama a ácaros de sculk.
 * Bajo la mitad de vida lanza una onda sónica a su objetivo cada 5 s.
 */
public class SculkQueenEntity extends SculkMonsterEntity implements Boss {
    private final BossBarSupport bossBar = new BossBarSupport("entity.mimod.sculk_queen", Formatting.DARK_AQUA, BossBar.Color.BLUE);
    private int summonCooldown = 100, boomCooldown = 100;

    public SculkQueenEntity(EntityType<? extends HostileEntity> type, World world) {
        super(type, world, StatusEffects.DARKNESS, 100, 0.6F, 0.4);
        experiencePoints = 350;
    }

    @Override
    protected void mobTick() {
        super.mobTick();
        if (!(getWorld() instanceof ServerWorld world)) return;
        bossBar.tick(this);
        LivingEntity target = getTarget();
        if (target == null) return;
        if (--summonCooldown <= 0) {
            summonCooldown = 160;
            if (world.getEntitiesByType(ModEntities.SCULK_MITE, getBoundingBox().expand(16), e -> true).size() < 6) {
                BossBarSupport.summon(world, this, ModEntities.SCULK_MITE, 2);
            }
        }
        if (BossBarSupport.phaseTwo(this) && --boomCooldown <= 0 && squaredDistanceTo(target) < 15 * 15 && canSee(target)) {
            boomCooldown = 100;
            Vec3d from = getEyePos(), dir = target.getEyePos().subtract(from);
            for (int i = 1; i < dir.length(); i++) {
                Vec3d p = from.add(dir.normalize().multiply(i));
                world.spawnParticles(ParticleTypes.SONIC_BOOM, p.x, p.y, p.z, 1, 0, 0, 0, 0);
            }
            target.damage(world.getDamageSources().sonicBoom(this), 10.0F);
            world.playSound(null, getBlockPos(), SoundEvents.ENTITY_WARDEN_SONIC_BOOM, SoundCategory.HOSTILE, 2.0F, 0.8F);
        }
    }

    @Override public BossBarSupport bossBar() { return bossBar; }
}
