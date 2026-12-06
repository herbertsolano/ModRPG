package com.mimod.entity;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Formatting;
import net.minecraft.world.World;

/** Rey Cíclope (jefe): cíclope gigante con corona. Bajo la mitad de vida llama a 2 cíclopes, corre más y pisotea el doble. */
public class CyclopsKingEntity extends CyclopsEntity {
    private final BossBarSupport bossBar = new BossBarSupport("entity.mimod.cyclops_king", Formatting.GOLD, BossBar.Color.YELLOW);

    public CyclopsKingEntity(EntityType<? extends HostileEntity> type, World world) {
        super(type, world);
        experiencePoints = 300;
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return CyclopsEntity.createAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 600.0)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 16.0)
                .add(EntityAttributes.GENERIC_ARMOR, 12.0)
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 1.0)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 48.0)
                .add(EntityAttributes.GENERIC_STEP_HEIGHT, 1.5);
    }

    @Override
    protected void mobTick() {
        super.mobTick();
        if (bossBar.tick(this) && getWorld() instanceof ServerWorld world) {
            BossBarSupport.summon(world, this, ModEntities.CYCLOPS, 2);
            addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, StatusEffectInstance.INFINITE, 0));
        }
        if (BossBarSupport.phaseTwo(this) && stompCooldown > STOMP_COOLDOWN / 2) stompCooldown = STOMP_COOLDOWN / 2;
    }

    @Override public boolean cannotDespawn() { return true; }
    @Override public void onStartedTrackingBy(ServerPlayerEntity player) { super.onStartedTrackingBy(player); bossBar.add(player); }
    @Override public void onStoppedTrackingBy(ServerPlayerEntity player) { super.onStoppedTrackingBy(player); bossBar.remove(player); }
}
