package com.mimod.entity;

import com.mimod.ModBlocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.JumpingMount;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.AttackWithOwnerGoal;
import net.minecraft.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.goal.SitGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.TemptGoal;
import net.minecraft.entity.ai.goal.TrackOwnerAttackerGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.function.Predicate;

import static com.mimod.DragonRealmMod.id;

/**
 * Montura o mascota domable: se domestica dándole su comida (1 de cada 3), sigue y defiende a su dueño y se monta con
 * clic derecho (agachado: sentarse). Lobo gigante y escarabajo del vacío saltan; el grifo vuela.
 */
public class MountEntity extends TameableEntity implements JumpingMount {
    public enum Kind {
        GIANT_WOLF(stack -> stack.isIn(ItemTags.MEAT), 40, 0.32, 6, 4, 0.9, SoundEvents.ENTITY_WOLF_AMBIENT, SoundEvents.ENTITY_WOLF_HURT),
        VOID_BEETLE(stack -> stack.isOf(ModBlocks.VOID_BLOOM.asItem()) || stack.isOf(Items.CHORUS_FRUIT), 60, 0.24, 5, 12, 0.6,
                SoundEvents.ENTITY_SILVERFISH_AMBIENT, SoundEvents.ENTITY_SPIDER_HURT),
        GRIFFIN(stack -> stack.isOf(Items.RABBIT) || stack.isOf(Items.CHICKEN) || stack.isOf(Items.COD), 36, 0.3, 5, 2, 0,
                SoundEvents.ENTITY_PARROT_AMBIENT, SoundEvents.ENTITY_PHANTOM_HURT),
        // Mascotas que pelean (no se montan): el zorro quema lo que muerde; el búho avisa de los monstruos cercanos.
        FIRE_FOX(stack -> stack.isOf(Items.SWEET_BERRIES) || stack.isOf(Items.GLOW_BERRIES), 24, 0.33, 5, 2, 0,
                SoundEvents.ENTITY_FOX_AMBIENT, SoundEvents.ENTITY_FOX_HURT),
        OWL(stack -> stack.isOf(Items.SPIDER_EYE) || stack.isOf(Items.RABBIT), 16, 0.3, 3, 0, 0,
                SoundEvents.ENTITY_PARROT_AMBIENT, SoundEvents.ENTITY_PARROT_HURT),
        // Montura submarina del Abismo Marino (ver AbyssalMantaEntity).
        ABYSSAL_MANTA(stack -> stack.isOf(Items.COD) || stack.isOf(Items.SALMON) || stack.isOf(Items.TROPICAL_FISH), 40, 1.0, 4, 4, 0,
                SoundEvents.ENTITY_DOLPHIN_AMBIENT_WATER, SoundEvents.ENTITY_DOLPHIN_HURT),
        // Cría de leviatán (sale del huevo que suelta el leviatán): pegada a su dueño le da respiración y fuerza.
        LEVIATHAN_HATCHLING(stack -> stack.isOf(Items.COD) || stack.isOf(Items.SALMON) || stack.isOf(Items.TROPICAL_FISH), 36, 0.3, 5, 4, 0,
                SoundEvents.ENTITY_GUARDIAN_AMBIENT, SoundEvents.ENTITY_GUARDIAN_HURT),
        // Raptor de las cuevas primitivas: el corredor más rápido.
        RAPTOR(stack -> stack.isIn(ItemTags.MEAT), 34, 0.38, 7, 3, 0.8, SoundEvents.ENTITY_PARROT_AMBIENT, SoundEvents.ENTITY_RAVAGER_HURT);

        public final Predicate<ItemStack> food;
        final double health, speed, damage, armor, jump;
        final SoundEvent ambient, hurt;

        Kind(Predicate<ItemStack> food, double health, double speed, double damage, double armor, double jump, SoundEvent ambient, SoundEvent hurt) {
            this.food = food;
            this.health = health;
            this.speed = speed;
            this.damage = damage;
            this.armor = armor;
            this.jump = jump;
            this.ambient = ambient;
            this.hurt = hurt;
        }

        public boolean rideable() {
            return this == GIANT_WOLF || this == VOID_BEETLE || this == GRIFFIN || this == ABYSSAL_MANTA || this == RAPTOR;
        }

        public DefaultAttributeContainer.Builder attributes() {
            return TameableEntity.createMobAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, health)
                    .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, speed).add(EntityAttributes.GENERIC_ATTACK_DAMAGE, damage)
                    .add(EntityAttributes.GENERIC_ARMOR, armor).add(EntityAttributes.GENERIC_FOLLOW_RANGE, 24);
        }
    }

    private float jumpStrength;
    /** Experiencia de la montura: se gana cabalgando (1/s) y matando (5). Nivel 0..MAX_LEVEL. */
    private int mountXp;
    public static final int MAX_LEVEL = 5;
    private static final Identifier LEVEL_BONUS = id("mount_level");

    public static int levelFor(int xp) {
        return Math.min(MAX_LEVEL, (int) Math.sqrt(xp / 30.0));
    }

    public int level() {
        return levelFor(mountXp);
    }

    /** Suma experiencia; al subir de nivel aplica las mejoras, cura y avisa al dueño. */
    public void addMountXp(int amount) {
        int before = level();
        mountXp += amount;
        if (level() == before) return;
        applyLevel();
        setHealth(getMaxHealth());
        PetAbilities.announceNew(this, before, level(), MAX_LEVEL, false);
        if (getOwner() instanceof PlayerEntity owner) owner.sendMessage(Text.translatable("message.mimod.mount_level",
                getDisplayName(), level()).formatted(Formatting.GREEN), true);
    }

    /** Por nivel: +10 % vida, +4 % velocidad, +10 % daño. */
    private void applyLevel() {
        int lvl = level();
        bonus(EntityAttributes.GENERIC_MAX_HEALTH, 0.10 * lvl);
        bonus(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.04 * lvl);
        bonus(EntityAttributes.GENERIC_ATTACK_DAMAGE, 0.10 * lvl);
    }

    private void bonus(RegistryEntry<EntityAttribute> attribute, double amount) {
        var instance = getAttributeInstance(attribute);
        if (instance == null) return;
        instance.removeModifier(LEVEL_BONUS);
        if (amount > 0) instance.addTemporaryModifier(new EntityAttributeModifier(LEVEL_BONUS, amount,
                EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE));
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putInt("MountXp", mountXp);
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        mountXp = nbt.getInt("MountXp");
        applyLevel();
    }

    public MountEntity(EntityType<? extends TameableEntity> type, World world) {
        super(type, world);
    }

    public Kind kind() {
        return Mounts.KIND_OF.get(getType());
    }

    @Override
    protected void initGoals() {
        goalSelector.add(1, new SwimGoal(this));
        goalSelector.add(2, new SitGoal(this));
        goalSelector.add(3, new MeleeAttackGoal(this, 1.2, true));
        goalSelector.add(4, new TemptGoal(this, 1.1, stack -> kind().food.test(stack), false));
        goalSelector.add(5, new FollowOwnerGoal(this, 1.1, 10.0F, 3.0F));
        goalSelector.add(7, new WanderAroundFarGoal(this, 0.8));
        goalSelector.add(8, new LookAtEntityGoal(this, PlayerEntity.class, 8.0F));
        goalSelector.add(9, new LookAroundGoal(this));
        targetSelector.add(1, new TrackOwnerAttackerGoal(this));
        targetSelector.add(2, new AttackWithOwnerGoal(this));
        targetSelector.add(3, new RevengeGoal(this));
    }

    @Override
    public ActionResult interactMob(PlayerEntity player, Hand hand) {
        ItemStack stack = player.getStackInHand(hand);
        boolean client = getWorld().isClient;
        if (kind().food.test(stack) && (!isTamed() || getHealth() < getMaxHealth())) {
            if (!client) {
                stack.decrementUnlessCreative(1, player);
                if (isTamed()) heal(8);
                else if (random.nextInt(3) == 0) {
                    setOwner(player);
                    getNavigation().stop();
                    getWorld().sendEntityStatus(this, (byte) 7);
                } else getWorld().sendEntityStatus(this, (byte) 6);
            }
            return ActionResult.success(client);
        }
        if (isTamed() && isOwner(player) && stack.isEmpty()) {
            if (!client) {
                if (player.isSneaking() || !kind().rideable()) {
                    setSitting(!isSitting());
                    setInSittingPose(isSitting());
                    getNavigation().stop();
                    setTarget(null);
                } else {
                    setSitting(false);
                    setInSittingPose(false);
                    player.startRiding(this);
                }
            }
            return ActionResult.success(client);
        }
        return super.interactMob(player, hand);
    }

    // ------------------------------------------------------------ montura

    @Override
    public LivingEntity getControllingPassenger() {
        return kind().rideable() && getFirstPassenger() instanceof PlayerEntity player && isOwner(player) ? player : null;
    }

    @Override
    protected void tickControlled(PlayerEntity rider, Vec3d input) {
        super.tickControlled(rider, input);
        setRotation(rider.getYaw(), rider.getPitch() * 0.5F);
        if (!getWorld().isClient && age % 20 == 0 && getVelocity().horizontalLengthSquared() > 0.0025) addMountXp(1);
        prevYaw = bodyYaw = headYaw = getYaw();
        if (jumpStrength > 0 && isOnGround()) {
            Vec3d v = getVelocity();
            setVelocity(v.x, kind().jump * jumpStrength, v.z);
            velocityDirty = true;
            jumpStrength = 0;
        }
    }

    @Override
    protected Vec3d getControlledMovementInput(PlayerEntity rider, Vec3d input) {
        return new Vec3d(rider.sidewaysSpeed * 0.5, 0, rider.forwardSpeed < 0 ? rider.forwardSpeed * 0.3 : rider.forwardSpeed);
    }

    @Override
    protected float getSaddledSpeed(PlayerEntity rider) {
        return (float) getAttributeValue(EntityAttributes.GENERIC_MOVEMENT_SPEED);
    }

    @Override
    public void travel(Vec3d input) {
        if (kind() == Kind.GRIFFIN && DragonPetEntity.flyRidden(this, input)) return;
        super.travel(input);
    }

    /** El escarabajo trepa paredes como una araña. */
    @Override
    public boolean isClimbing() {
        return kind() == Kind.VOID_BEETLE && horizontalCollision || super.isClimbing();
    }

    @Override
    public boolean handleFallDamage(float fallDistance, float damageMultiplier, DamageSource damageSource) {
        return (kind() == Kind.GIANT_WOLF || kind() == Kind.FIRE_FOX || kind() == Kind.RAPTOR) && super.handleFallDamage(fallDistance - 4, damageMultiplier, damageSource);
    }

    @Override
    public boolean tryAttack(Entity target) {
        boolean hit = super.tryAttack(target);
        if (hit && kind() == Kind.FIRE_FOX) target.setOnFireFor(5);
        if (hit && isTamed() && target instanceof LivingEntity living && !living.isAlive()) addMountXp(5);
        return hit;
    }

    @Override
    protected void mobTick() {
        super.mobTick();
        if (isTamed()) PetAbilities.tick(this, level(), MAX_LEVEL, false);
        if (kind() == Kind.OWL && isTamed() && age % 40 == 0 && getOwner() instanceof ServerPlayerEntity owner
                && owner.squaredDistanceTo(this) < 32 * 32) {
            int seen = warn(owner);
            if (seen > 0) playSound(SoundEvents.ENTITY_PARROT_AMBIENT, 1F, 0.6F);
        }
        if (age % 20 == 0) blessOwner();
    }

    /** Distancia (bloques) a la que la cría de leviatán bendice a su dueño. */
    public static final double BLESS_RANGE = 20;
    /** Duración de la bendición: 30 s (se renueva cada segundo mientras siga cerca). */
    public static final int BLESS_TICKS = 600;

    /** Cría de leviatán: si su dueño está a su lado le da respiración acuática y fuerza (se renuevan mientras sigan juntos). */
    public boolean blessOwner() {
        if (kind() != Kind.LEVIATHAN_HATCHLING || !isTamed() || !(getOwner() instanceof PlayerEntity owner)
                || owner.squaredDistanceTo(this) > BLESS_RANGE * BLESS_RANGE) return false;
        owner.addStatusEffect(new StatusEffectInstance(StatusEffects.WATER_BREATHING, BLESS_TICKS, 0, true, false, true));
        owner.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, BLESS_TICKS, 0, true, false, true));
        return true;
    }

    /** Búho: marca (brillo) los monstruos a 16 bloques y avisa al dueño. Devuelve cuántos. */
    public int warn(PlayerEntity owner) {
        var monsters = getWorld().getEntitiesByClass(HostileEntity.class, getBoundingBox().expand(16), LivingEntity::isAlive);
        monsters.forEach(m -> m.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, 60, 0)));
        if (!monsters.isEmpty()) {
            owner.sendMessage(Text.translatable("message.mimod.owl_warning", monsters.size()).formatted(Formatting.GOLD), true);
        }
        return monsters.size();
    }

    @Override
    public void setJumpStrength(int strength) {
        jumpStrength = strength >= 90 ? 1.0F : 0.4F + 0.6F * Math.max(0, strength) / 90.0F;
    }

    @Override
    public boolean canJump() {
        return kind().rideable() && kind() != Kind.GRIFFIN && kind() != Kind.ABYSSAL_MANTA;
    }

    @Override
    public void startJumping(int height) {}

    @Override
    public void stopJumping() {}

    // ------------------------------------------------------------ resto

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return false;
    }

    @Override
    public PassiveEntity createChild(ServerWorld world, PassiveEntity entity) {
        return null;
    }

    @Override protected SoundEvent getAmbientSound() { return kind().ambient; }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return kind().hurt; }
}
