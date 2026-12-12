package com.mimod.entity;

import com.mimod.nether.NetherMobs;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.SpawnLocationTypes;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.SpawnRestriction;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.passive.MerchantEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.BiomeTags;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Heightmap;
import net.minecraft.world.LocalDifficulty;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeKeys;

/**
 * Enemigos nuevos del mundo normal, cada uno en sus biomas y con su golpe especial:
 * bandido (llanuras, bosques y sabanas: armado, roba velocidad), escorpión (desiertos y badlands: veneno),
 * acechador del pantano (pantanos: lentitud y te hunde) y espectro helado (nieve: te congela).
 */
public final class OverworldMonsters {
    private OverworldMonsters() {}

    public static final EntityType<Monster> BANDIT = monster("bandit", 0.6F, 1.95F, 0x5A3A22, 0x8A1A1A);
    public static final EntityType<Monster> SCORPION = monster("scorpion", 1.2F, 0.7F, 0x8A5A20, 0x2A1A0A);
    public static final EntityType<Monster> BOG_LURKER = monster("bog_lurker", 0.8F, 2.0F, 0x3A4A2A, 0x6A8A3A);
    public static final EntityType<Monster> FROST_WRAITH = monster("frost_wraith", 0.6F, 2.0F, 0xC8E0F0, 0x4A80C0);
    /** Jefe de los bandidos: manda en los campamentos y en los asaltos; bajo la mitad de vida llama a 2 bandidos. */
    public static final EntityType<Monster> BANDIT_CHIEF = monster("bandit_chief", 0.7F, 2.2F, 0x3A2416, 0xD4A020);
    public static final List<EntityType<Monster>> ALL = List.of(BANDIT, SCORPION, BOG_LURKER, FROST_WRAITH, BANDIT_CHIEF);
    public static final String CALLED_TAG = "mimod_chief_called";

    /** Efecto de cada golpe (atacante, víctima). */
    private static final Map<EntityType<?>, BiConsumer<Monster, LivingEntity>> ON_HIT = Map.of(
            BANDIT, (self, target) -> target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 40, 0), self),
            BANDIT_CHIEF, (self, target) -> target.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 80, 0), self),
            SCORPION, (self, target) -> target.addStatusEffect(new StatusEffectInstance(StatusEffects.POISON, 100, 0), self),
            BOG_LURKER, (self, target) -> {
                target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 80, 1), self);
                target.setVelocity(target.getVelocity().add(0, -0.4, 0));
            },
            FROST_WRAITH, (self, target) -> {
                target.setFrozenTicks(Math.max(target.getFrozenTicks(), target.getMinFreezeDamageTicks() + 100));
                target.addStatusEffect(new StatusEffectInstance(StatusEffects.MINING_FATIGUE, 100, 0), self);
            });

    private static EntityType<Monster> monster(String name, float width, float height, int egg1, int egg2) {
        return ModEntities.register(name, EntityType.Builder.create(Monster::new, SpawnGroup.MONSTER).dimensions(width, height).maxTrackingRange(8), egg1, egg2);
    }

    public static class Monster extends NetherMobs.Brawler {
        public Monster(EntityType<? extends HostileEntity> type, World world) {
            super(type, world);
            experiencePoints = 8;
        }

        public boolean isBandit() {
            return getType() == BANDIT || getType() == BANDIT_CHIEF;
        }

        /** Con mala reputación los bandidos no te atacan (salvo que les pegues) y puedes tratar con ellos. */
        @Override
        public boolean canTarget(net.minecraft.entity.LivingEntity target) {
            if (isBandit() && target instanceof net.minecraft.entity.player.PlayerEntity player && com.mimod.rpg.BanditDeals.canDeal(player)
                    && getAttacker() != player) return false;
            return super.canTarget(target);
        }

        @Override
        protected net.minecraft.util.ActionResult interactMob(net.minecraft.entity.player.PlayerEntity player, net.minecraft.util.Hand hand) {
            if (isBandit() && hand == net.minecraft.util.Hand.MAIN_HAND) {
                if (getWorld().isClient) return net.minecraft.util.ActionResult.SUCCESS;
                if (com.mimod.rpg.BanditDeals.interact(this, player, player.getStackInHand(hand))) return net.minecraft.util.ActionResult.CONSUME;
            }
            return super.interactMob(player, hand);
        }

        @Override
        protected void initGoals() {
            super.initGoals();
            // los bandidos también asaltan a aldeanos y comerciantes
            if (isBandit()) targetSelector.add(3, new ActiveTargetGoal<>(this, MerchantEntity.class, true));
        }

        @Override
        public boolean tryAttack(Entity target) {
            boolean hit = super.tryAttack(target);
            if (hit && target instanceof LivingEntity living) ON_HIT.get(getType()).accept(this, living);
            return hit;
        }

        @Override
        protected void mobTick() {
            super.mobTick();
            if (getType() == BANDIT_CHIEF && getHealth() < getMaxHealth() / 2 && getWorld() instanceof ServerWorld world && addCommandTag(CALLED_TAG)) {
                callBandits(world);
            }
        }

        /** El jefe llama a 2 bandidos a su lado. */
        public List<Monster> callBandits(ServerWorld world) {
            List<Monster> called = new java.util.ArrayList<>();
            for (int i = 0; i < 2; i++) {
                Monster bandit = BANDIT.create(world);
                if (bandit == null) continue;
                bandit.refreshPositionAndAngles(getX() + random.nextBetween(-2, 2), getY(), getZ() + random.nextBetween(-2, 2), getYaw(), 0);
                bandit.initialize(world, world.getLocalDifficulty(getBlockPos()), SpawnReason.REINFORCEMENT, null);
                bandit.setTarget(getTarget());
                world.spawnEntity(bandit);
                called.add(bandit);
            }
            playSound(net.minecraft.sound.SoundEvents.EVENT_RAID_HORN.value(), 2F, 1.4F);
            return called;
        }

        @Override
        protected void initEquipment(Random random, LocalDifficulty difficulty) {
            if (getType() == BANDIT) {
                equipStack(EquipmentSlot.MAINHAND, new ItemStack(random.nextBoolean() ? Items.IRON_SWORD : Items.IRON_AXE));
                setEquipmentDropChance(EquipmentSlot.MAINHAND, 0.05F);
            } else if (getType() == BANDIT_CHIEF) {
                equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.DIAMOND_AXE));
                equipStack(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
                setEquipmentDropChance(EquipmentSlot.MAINHAND, 0.1F);
                setEquipmentDropChance(EquipmentSlot.HEAD, 0F);
            }
        }

        /** El espectro helado no se congela en la nieve polvo. */
        @Override
        public boolean canFreeze() {
            return getType() != FROST_WRAITH && super.canFreeze();
        }
    }

    public static void init() {
        FabricDefaultAttributeRegistry.register(BANDIT, attributes(24, 5, 0.3));
        FabricDefaultAttributeRegistry.register(SCORPION, attributes(20, 4, 0.32));
        FabricDefaultAttributeRegistry.register(BOG_LURKER, attributes(30, 5, 0.23));
        FabricDefaultAttributeRegistry.register(FROST_WRAITH, attributes(26, 5, 0.27));
        FabricDefaultAttributeRegistry.register(BANDIT_CHIEF, attributes(90, 8, 0.3).add(net.minecraft.entity.attribute.EntityAttributes.GENERIC_ARMOR, 6)
                .add(net.minecraft.entity.attribute.EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 0.5));
        for (var type : ALL) {
            SpawnRestriction.register(type, SpawnLocationTypes.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, HostileEntity::canSpawnInDark);
        }
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(BiomeKeys.PLAINS, BiomeKeys.SUNFLOWER_PLAINS, BiomeKeys.MEADOW)
                .or(BiomeSelectors.tag(BiomeTags.IS_FOREST)).or(BiomeSelectors.tag(BiomeTags.IS_SAVANNA)), SpawnGroup.MONSTER, BANDIT, 15, 1, 3);
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(BiomeKeys.DESERT).or(BiomeSelectors.tag(BiomeTags.IS_BADLANDS)),
                SpawnGroup.MONSTER, SCORPION, 40, 1, 2);
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(BiomeKeys.SWAMP, BiomeKeys.MANGROVE_SWAMP), SpawnGroup.MONSTER, BOG_LURKER, 40, 1, 2);
        BiomeModifications.addSpawn(BiomeSelectors.tag(BiomeTags.IS_OVERWORLD).and(c -> c.getBiome().getTemperature() < 0.15F),
                SpawnGroup.MONSTER, FROST_WRAITH, 30, 1, 2);
    }

    private static net.minecraft.entity.attribute.DefaultAttributeContainer.Builder attributes(double health, double damage, double speed) {
        return HostileEntity.createHostileAttributes().add(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MAX_HEALTH, health)
                .add(net.minecraft.entity.attribute.EntityAttributes.GENERIC_ATTACK_DAMAGE, damage)
                .add(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MOVEMENT_SPEED, speed)
                .add(net.minecraft.entity.attribute.EntityAttributes.GENERIC_FOLLOW_RANGE, 32);
    }
}
