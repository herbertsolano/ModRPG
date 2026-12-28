package com.mimod.adventure;

import com.mimod.Register;
import com.mimod.entity.Boss;
import com.mimod.entity.BossBarSupport;
import com.mimod.entity.Brawler;
import com.mimod.entity.DimensionMobs;
import com.mimod.entity.ModEntities;
import com.mimod.item.ModItems;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.WitherSkullEntity;
import net.minecraft.item.ArmorMaterial;
import net.minecraft.item.Item;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Formatting;
import net.minecraft.util.Rarity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.List;

/** Rey liche: jefe del cementerio maldito que se levanta en noches de luna llena (world/StructureNights).
 *  Lanza calaveras de wither, congela a su alrededor y llama a esqueletos y fantasmas; en la segunda fase se teletransporta.
 *  Suelta huesos del liche para el set de armadura de hueso (bonus: fuerza y visión nocturna). */
public final class LichKing {
    private LichKing() {}

    public static final EntityType<LichKingEntity> LICH_KING = ModEntities.register("lich_king",
            EntityType.Builder.create(LichKingEntity::new, SpawnGroup.MONSTER).dimensions(0.8F, 2.6F).eyeHeight(2.3F).makeFireImmune().maxTrackingRange(10),
            0x1A2A2A, 0x70F0E0);
    public static final Item LICH_BONE = Register.item("lich_bone", new Item(new Item.Settings().rarity(Rarity.EPIC)));
    public static final RegistryEntry<ArmorMaterial> BONE_ARMOR_MATERIAL = ModItems.gemMaterial("lich_bone", LICH_BONE, 18, 3.0F, 0.1F);
    public static final List<Item> BONE_ARMOR = ModItems.gemArmor("lich_bone", BONE_ARMOR_MATERIAL, 40, Rarity.EPIC, false);

    public static void init() {
        FabricDefaultAttributeRegistry.register(LICH_KING, Brawler.attributes(320, 10, 12, 0.26, 0.9, 40));
    }

    public static class LichKingEntity extends Brawler implements Boss {
        private final BossBarSupport bossBar = new BossBarSupport("entity.mimod.lich_king", Formatting.DARK_AQUA, BossBar.Color.BLUE);
        private int skull = 40, nova = 120, raise = 200, blink = 160;

        public LichKingEntity(EntityType<? extends HostileEntity> type, World world) {
            super(type, world);
            experiencePoints = 250;
        }

        @Override
        protected void initGoals() {
            fight(1.0, true);
        }

        /** Calavera de wither hacia el objetivo. */
        public WitherSkullEntity shootSkull(ServerWorld world, LivingEntity target) {
            Vec3d dir = target.getEyePos().subtract(getEyePos()).normalize();
            WitherSkullEntity projectile = new WitherSkullEntity(world, this, dir);
            projectile.setPosition(getX() + dir.x, getEyeY() - 0.2, getZ() + dir.z);
            world.spawnEntity(projectile);
            playSound(SoundEvents.ENTITY_WITHER_SHOOT, 1F, 1.2F);
            return projectile;
        }

        /** Nova de escarcha: daño y Lentitud a los jugadores a 6 bloques. Devuelve a cuántos alcanzó. */
        public int frostNova(ServerWorld world) {
            var players = world.getEntitiesByClass(PlayerEntity.class, getBoundingBox().expand(6), p -> !p.isSpectator() && !p.isCreative());
            for (PlayerEntity p : players) {
                p.damage(world.getDamageSources().indirectMagic(this, this), 6F);
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 80, 2), this);
                p.setFrozenTicks(160);
            }
            world.spawnParticles(ParticleTypes.SNOWFLAKE, getX(), getBodyY(0.5), getZ(), 80, 3, 1, 3, 0.05);
            playSound(SoundEvents.BLOCK_GLASS_BREAK, 2F, 0.5F);
            return players.size();
        }

        /** Levanta a sus siervos: esqueletos (y fantasmas en la segunda fase). */
        public int raiseDead(ServerWorld world) {
            int count = BossBarSupport.phaseTwo(this) ? 4 : 2;
            for (int i = 0; i < count; i++) {
                EntityType<? extends MobEntity> type = i % 2 == 1 && BossBarSupport.phaseTwo(this) ? DimensionMobs.GHOST : EntityType.SKELETON;
                MobEntity minion = type.create(world);
                if (minion == null) continue;
                minion.refreshPositionAndAngles(getX() + random.nextGaussian() * 2, getY(), getZ() + random.nextGaussian() * 2, random.nextFloat() * 360, 0);
                minion.initialize(world, world.getLocalDifficulty(getBlockPos()), SpawnReason.MOB_SUMMONED, null);
                minion.setTarget(getTarget());
                world.spawnEntity(minion);
            }
            world.spawnParticles(ParticleTypes.SOUL, getX(), getY() + 0.2, getZ(), 40, 2, 0.2, 2, 0.02);
            playSound(SoundEvents.ENTITY_EVOKER_PREPARE_SUMMON, 1.5F, 0.7F);
            return count;
        }

        @Override
        protected void mobTick() {
            super.mobTick();
            if (!(getWorld() instanceof ServerWorld world)) return;
            if (bossBar.tick(this)) addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, StatusEffectInstance.INFINITE, 0));
            LivingEntity target = getTarget();
            if (target == null || !target.isAlive()) return;
            boolean angry = BossBarSupport.phaseTwo(this);
            if (--skull <= 0 && canSee(target)) {
                shootSkull(world, target);
                skull = angry ? 30 : 50;
            }
            if (--nova <= 0 && distanceTo(target) < 6) {
                frostNova(world);
                nova = angry ? 100 : 160;
            }
            if (--raise <= 0) {
                raiseDead(world);
                raise = angry ? 240 : 360;
            }
            if (angry && --blink <= 0) {
                world.spawnParticles(ParticleTypes.SOUL_FIRE_FLAME, getX(), getBodyY(0.5), getZ(), 30, 0.4, 1, 0.4, 0.05);
                Vec3d behind = target.getPos().subtract(target.getRotationVector().multiply(3));
                teleport(behind.x, target.getY(), behind.z, true);
                blink = 160;
            }
        }

        @Override public BossBarSupport bossBar() { return bossBar; }
        @Override protected SoundEvent getAmbientSound() { return SoundEvents.ENTITY_WITHER_SKELETON_AMBIENT; }
        @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.ENTITY_WITHER_SKELETON_HURT; }
        @Override protected SoundEvent getDeathSound() { return SoundEvents.ENTITY_WITHER_DEATH; }
    }
}
