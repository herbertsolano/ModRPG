package com.mimod.adventure;

import com.mimod.entity.BossBarSupport;
import com.mimod.entity.ModEntities;
import com.mimod.rpg.WeaponUpgrade;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityData;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.SpawnLocationTypes;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.SpawnRestriction;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.mob.PhantomEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.world.Difficulty;
import net.minecraft.world.Heightmap;
import net.minecraft.world.LocalDifficulty;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;

/** Gólem de cristal (guardián de las geodas), roc (pájaro gigante del cielo) y enano herrero (ciudad enana). */
public final class AdventureMobs {
    private AdventureMobs() {}

    public static final EntityType<CrystalGolemEntity> CRYSTAL_GOLEM = ModEntities.register("crystal_golem",
            EntityType.Builder.create(CrystalGolemEntity::new, SpawnGroup.MONSTER).dimensions(1.4F, 2.9F).maxTrackingRange(12), 0x6E3FA8, 0xE6C8FF);
    public static final EntityType<RocEntity> ROC = ModEntities.register("roc",
            EntityType.Builder.create(RocEntity::new, SpawnGroup.MONSTER).dimensions(1.6F, 0.8F).eyeHeight(0.3F).maxTrackingRange(10), 0x8A5A30, 0xF0E6D0);
    public static final EntityType<DwarfSmithEntity> DWARF_SMITH = ModEntities.register("dwarf_smith",
            EntityType.Builder.create(DwarfSmithEntity::new, SpawnGroup.MISC).dimensions(0.7F, 1.3F).eyeHeight(1.1F).maxTrackingRange(10), 0x5A3A20, 0xC08040);

    public static void init() {
        FabricDefaultAttributeRegistry.register(CRYSTAL_GOLEM, CrystalGolemEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(ROC, HostileEntity.createHostileAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, 40)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 48).add(EntityAttributes.GENERIC_ARMOR, 2));
        FabricDefaultAttributeRegistry.register(DWARF_SMITH, MobEntity.createMobAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, 40)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.25).add(EntityAttributes.GENERIC_ARMOR, 6));
        SpawnRestriction.register(ROC, SpawnLocationTypes.UNRESTRICTED, Heightmap.Type.MOTION_BLOCKING,
                (t, world, reason, pos, random) -> world.getDifficulty() != Difficulty.PEACEFUL && world.getBlockState(pos).isAir());
    }

    /** Guardián de la geoda gigante: golpea con Lentitud; en la segunda fase gana Resistencia y estalla cada 5 s. */
    public static class CrystalGolemEntity extends HostileEntity {
        private final BossBarSupport bossBar = new BossBarSupport("entity.mimod.crystal_golem", Formatting.LIGHT_PURPLE, BossBar.Color.PINK);
        private int shatter = 100;

        public CrystalGolemEntity(EntityType<? extends HostileEntity> type, World world) {
            super(type, world);
            experiencePoints = 150;
        }

        public static DefaultAttributeContainer.Builder createAttributes() {
            return HostileEntity.createHostileAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, 330).add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 12)
                    .add(EntityAttributes.GENERIC_ARMOR, 14).add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.24)
                    .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 1.0).add(EntityAttributes.GENERIC_FOLLOW_RANGE, 32);
        }

        @Override
        protected void initGoals() {
            goalSelector.add(1, new SwimGoal(this));
            goalSelector.add(2, new MeleeAttackGoal(this, 1.0, true));
            goalSelector.add(7, new WanderAroundFarGoal(this, 0.6));
            goalSelector.add(8, new LookAtEntityGoal(this, PlayerEntity.class, 12.0F));
            goalSelector.add(9, new LookAroundGoal(this));
            targetSelector.add(1, new RevengeGoal(this));
            targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true));
        }

        @Override
        public boolean tryAttack(Entity target) {
            boolean hit = super.tryAttack(target);
            if (hit && target instanceof LivingEntity living) living.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 60, 1), this);
            return hit;
        }

        /** Estallido de cristal: 6 de daño y Lentitud a los jugadores a 6 bloques. Devuelve a cuántos alcanzó. */
        public int shatter(ServerWorld world) {
            var players = world.getEntitiesByClass(PlayerEntity.class, getBoundingBox().expand(6), p -> !p.isSpectator() && !p.isCreative());
            for (PlayerEntity p : players) {
                p.damage(getDamageSources().mobAttack(this), 6F);
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 60, 2), this);
            }
            world.spawnParticles(ParticleTypes.END_ROD, getX(), getBodyY(0.5), getZ(), 60, 3, 1, 3, 0.1);
            playSound(SoundEvents.BLOCK_AMETHYST_BLOCK_BREAK, 2F, 0.6F);
            return players.size();
        }

        @Override
        protected void mobTick() {
            super.mobTick();
            if (!(getWorld() instanceof ServerWorld world)) return;
            if (bossBar.tick(this)) addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, StatusEffectInstance.INFINITE, 1));
            if (BossBarSupport.phaseTwo(this) && --shatter <= 0) {
                shatter(world);
                shatter = 100;
            }
        }

        @Override public boolean cannotDespawn() { return true; }
        @Override public void onStartedTrackingBy(ServerPlayerEntity player) { super.onStartedTrackingBy(player); bossBar.add(player); }
        @Override public void onStoppedTrackingBy(ServerPlayerEntity player) { super.onStoppedTrackingBy(player); bossBar.remove(player); }
        @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.BLOCK_AMETHYST_BLOCK_HIT; }
        @Override protected SoundEvent getDeathSound() { return SoundEvents.BLOCK_AMETHYST_CLUSTER_BREAK; }
    }

    /** Roc: pájaro gigante de la Isla del Cielo; vuela en círculos y cae en picado. No arde con el sol. */
    public static class RocEntity extends PhantomEntity {
        public RocEntity(EntityType<? extends PhantomEntity> type, World world) {
            super(type, world);
            experiencePoints = 15;
        }

        @Override
        public EntityData initialize(ServerWorldAccess world, LocalDifficulty difficulty, SpawnReason reason, EntityData data) {
            EntityData result = super.initialize(world, difficulty, reason, data);
            setPhantomSize(3); // daño = 6 + tamaño = 9
            return result;
        }

        @Override
        protected boolean isAffectedByDaylight() {
            return false;
        }

        @Override protected SoundEvent getAmbientSound() { return SoundEvents.ENTITY_PARROT_AMBIENT; }
        @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.ENTITY_PARROT_HURT; }
        @Override protected SoundEvent getDeathSound() { return SoundEvents.ENTITY_PARROT_DEATH; }
        @Override public float getSoundPitch() { return 0.5F; }
    }

    /**
     * Enano herrero: clic derecho con un arma para mejorarla pagando menas en vez de cristales (+15 % de éxito y, si falla,
     * el arma no baja). +1 a +3: 8 lingotes de hierro; +4 a +6: 6 de oro; +7 a +9: 3 diamantes; +10: 1 lingote de netherita.
     */
    public static class DwarfSmithEntity extends PathAwareEntity {
        public static final float BONUS = 0.15F;

        public DwarfSmithEntity(EntityType<? extends PathAwareEntity> type, World world) {
            super(type, world);
            setPersistent();
        }

        public static Item payment(int level) {
            return level < 3 ? Items.IRON_INGOT : level < 6 ? Items.GOLD_INGOT : level < 9 ? Items.DIAMOND : Items.NETHERITE_INGOT;
        }

        public static int amount(int level) {
            return level < 3 ? 8 : level < 6 ? 6 : level < 9 ? 3 : 1;
        }

        @Override
        protected void initGoals() {
            goalSelector.add(1, new SwimGoal(this));
            goalSelector.add(6, new WanderAroundFarGoal(this, 0.5));
            goalSelector.add(7, new LookAtEntityGoal(this, PlayerEntity.class, 8.0F));
            goalSelector.add(8, new LookAroundGoal(this));
        }

        /** Mejora el arma del jugador; devuelve el resultado (y lo dice en la barra de acción). */
        public WeaponUpgrade.Result smith(PlayerEntity player, ItemStack stack, float roll) {
            int level = WeaponUpgrade.level(stack);
            WeaponUpgrade.Result result = WeaponUpgrade.upgrade(player, stack, roll, payment(Math.min(level, 9)), amount(Math.min(level, 9)), BONUS, false);
            Text message = switch (result) {
                case SUCCESS -> Text.translatable("dwarf.mimod.success", WeaponUpgrade.level(stack)).formatted(Formatting.GREEN);
                case FAIL -> Text.translatable("dwarf.mimod.fail").formatted(Formatting.RED);
                case MAXED -> Text.translatable("upgrade.mimod.maxed").formatted(Formatting.GOLD);
                case NO_CRYSTALS -> Text.translatable("dwarf.mimod.cost", amount(level), payment(level).getName(),
                        Math.round(Math.min(1F, WeaponUpgrade.CHANCE[level] + BONUS) * 100)).formatted(Formatting.GRAY);
                default -> Text.translatable("dwarf.mimod.hello").formatted(Formatting.GRAY);
            };
            player.sendMessage(message, true);
            playSound(result == WeaponUpgrade.Result.SUCCESS ? SoundEvents.BLOCK_ANVIL_USE : SoundEvents.ENTITY_VILLAGER_NO, 1F, 1F);
            return result;
        }

        @Override
        protected ActionResult interactMob(PlayerEntity player, Hand hand) {
            if (getWorld().isClient) return ActionResult.SUCCESS;
            smith(player, player.getStackInHand(hand), random.nextFloat());
            return ActionResult.CONSUME;
        }

        @Override public boolean cannotDespawn() { return true; }
        @Override protected SoundEvent getAmbientSound() { return SoundEvents.ENTITY_VILLAGER_AMBIENT; }
        @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.ENTITY_VILLAGER_HURT; }
        @Override protected SoundEvent getDeathSound() { return SoundEvents.ENTITY_VILLAGER_DEATH; }
        @Override public float getSoundPitch() { return 0.7F; }
    }
}
