package com.mimod.entity;

import com.mimod.entity.ElementalDragons.Element;
import net.minecraft.entity.EntityData;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.world.Difficulty;
import net.minecraft.world.LocalDifficulty;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;

/**
 * Dragón elemental: una cría de dragón ({@link DragonPetEntity}: hambre, guarida, tesoro, sueño, vuelo montado) con elemento,
 * 5 etapas (nivel 1-10), aliento de su elemento y mucha más vida. Los salvajes de etapa 3+ atacan a los jugadores;
 * al morir sueltan escamas según su nivel y, si eran adultos (etapa 4+), a veces un huevo.
 */
public class ElementalDragonEntity extends DragonPetEntity {
    public static final int RIDE_LEVEL = 7, HOSTILE_LEVEL = 5;

    public ElementalDragonEntity(EntityType<? extends TameableEntity> type, World world) {
        super(type, world);
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return DragonPetEntity.createAttributes().add(EntityAttributes.GENERIC_ARMOR, 2).add(EntityAttributes.GENERIC_FOLLOW_RANGE, 32);
    }

    public Element element() {
        return ElementalDragons.elementOf(getType());
    }

    /** Etapa de crecimiento 1-5 (cada una son 2 niveles). */
    public int stage() {
        return (getLevel() + 1) / 2;
    }

    @Override
    protected void initGoals() {
        super.initGoals();
        targetSelector.add(3, new ActiveTargetGoal<>(this, PlayerEntity.class, 10, true, false, this::huntable));
    }

    private boolean huntable(LivingEntity target) {
        return !isTamed() && getLevel() >= HOSTILE_LEVEL && target.getWorld().getDifficulty() != Difficulty.PEACEFUL;
    }

    /** Vida 30 + 17/nivel (adulto: 200), daño 4 + 1,5/nivel, armadura 2/nivel; tamaño 0,25 → 1 (la cría cabe en una mano). */
    @Override
    public void setLevel(int level) {
        super.setLevel(level);
        int l = getLevel();
        getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH).setBaseValue(30 + 17 * l);
        getAttributeInstance(EntityAttributes.GENERIC_ATTACK_DAMAGE).setBaseValue(4 + 1.5 * l);
        getAttributeInstance(EntityAttributes.GENERIC_ARMOR).setBaseValue(2 * l);
        getAttributeInstance(EntityAttributes.GENERIC_SCALE).setBaseValue(0.25 + 0.75 * (l - 1) / (MAX_LEVEL - 1));
    }

    @Override
    public EntityData initialize(ServerWorldAccess world, LocalDifficulty difficulty, SpawnReason reason, EntityData data) {
        EntityData result = super.initialize(world, difficulty, reason, data);
        if (!isTamed() && reason != SpawnReason.BREEDING) {
            // Salvajes: de etapa 2 a 5, con su guarida donde aparecen (vuelven a dormir allí de noche).
            setLevel(3 + random.nextInt(8));
            setHealth(getMaxHealth());
            setHome(getBlockPos());
        }
        return result;
    }

    @Override
    protected int rideLevel() {
        return RIDE_LEVEL;
    }

    @Override
    protected BigCreatures.Breath breath() {
        return element().breath;
    }

    @Override
    protected void mobTick() {
        super.mobTick();
        // El dragón del rayo adulto llama rayos sobre su objetivo de vez en cuando.
        if (element() == Element.LIGHTNING && getLevel() >= RIDE_LEVEL && age % 80 == 0 && getTarget() != null && getTarget().isAlive()
                && getWorld() instanceof ServerWorld world && squaredDistanceTo(getTarget()) < 16 * 16) {
            LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(world);
            if (bolt != null) {
                bolt.refreshPositionAfterTeleport(getTarget().getPos());
                bolt.setCosmetic(false);
                world.spawnEntity(bolt);
            }
        }
    }

    @Override
    public boolean isFireImmune() {
        return element() == Element.FIRE;
    }

    @Override
    public boolean canFreeze() {
        return element() != Element.ICE;
    }

    @Override
    public void onStruckByLightning(ServerWorld world, LightningEntity lightning) {
        if (element() != Element.LIGHTNING) super.onStruckByLightning(world, lightning);
    }

    @Override
    public boolean damage(DamageSource source, float amount) {
        // Inmune a su propio elemento.
        if (element() == Element.LIGHTNING && source.isOf(net.minecraft.entity.damage.DamageTypes.LIGHTNING_BOLT)) return false;
        if (element() == Element.ICE && source.isOf(net.minecraft.entity.damage.DamageTypes.FREEZE)) return false;
        return super.damage(source, amount);
    }

    @Override
    protected void dropLoot(DamageSource source, boolean causedByPlayer) {
        super.dropLoot(source, causedByPlayer);
        Element element = element();
        dropStack(new ItemStack(element.scale(), getLevel() + random.nextInt(getLevel() + 1)));
        if (!isTamed() && stage() >= 4 && random.nextFloat() < 0.3F) dropStack(new ItemStack(element.egg()));
    }

    @Override
    public Text getName() {
        if (hasCustomName()) return super.getName();
        return Text.translatable("entity.mimod.dragon_stage", super.getName(), stage());
    }

    @Override
    public boolean canImmediatelyDespawn(double distanceSquared) {
        return false;
    }
}
