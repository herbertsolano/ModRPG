package com.mimod.dusk;

import com.mimod.entity.ModEntities;
import com.mimod.entity.Wildlife;
import com.mimod.entity.Wildlife.Traits;
import com.mimod.entity.Wildlife.WildAnimal;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.SpawnLocationTypes;
import net.minecraft.entity.SpawnRestriction;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.AmbientEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;

import java.util.Set;
import java.util.function.Predicate;

/** Fauna pacífica del Bosque del Ocaso: ardilla, pingüino, cuervo (animales salvajes de {@link Wildlife}) y luciérnagas. */
public final class DuskFauna {
    private DuskFauna() {}

    public static final Traits SQUIRREL_TRAITS = new Traits(Set.of(Items.SWEET_BERRIES, Items.WHEAT_SEEDS, Items.GLOW_BERRIES), false, true, false, false, true, 6, 0.36, 0);
    public static final Traits PENGUIN_TRAITS = new Traits(Set.of(Items.COD, Items.SALMON), true, false, false, false, false, 10, 0.2, 0);
    public static final Traits RAVEN_TRAITS = new Traits(Set.of(Items.WHEAT_SEEDS, Items.BEETROOT_SEEDS, Items.ROTTEN_FLESH), true, true, false, false, true, 6, 0.3, 0);
    public static final EntityType<WildAnimal> SQUIRREL = Wildlife.animal("squirrel", SQUIRREL_TRAITS, 0.5F, 0.5F, 0xA0582A, 0xE8C8A0);
    public static final EntityType<WildAnimal> PENGUIN = Wildlife.animal("penguin", PENGUIN_TRAITS, 0.6F, 0.9F, 0x1A1C24, 0xF0F0F0);
    public static final EntityType<WildAnimal> RAVEN = Wildlife.animal("raven", RAVEN_TRAITS, 0.5F, 0.6F, 0x16161E, 0x4A4A6A);

    public static final EntityType<FireflyEntity> FIREFLY = ModEntities.register("firefly",
            EntityType.Builder.create(FireflyEntity::new, SpawnGroup.AMBIENT).dimensions(0.3F, 0.3F).maxTrackingRange(6), 0x3A4A10, 0xF0F060);

    public static void init() {
        FabricDefaultAttributeRegistry.register(SQUIRREL, Wildlife.attributes(SQUIRREL_TRAITS));
        FabricDefaultAttributeRegistry.register(PENGUIN, Wildlife.attributes(PENGUIN_TRAITS));
        FabricDefaultAttributeRegistry.register(RAVEN, Wildlife.attributes(RAVEN_TRAITS));
        FabricDefaultAttributeRegistry.register(FIREFLY, FireflyEntity.createAttributes());
        Predicate<BlockState> ground = s -> s.isIn(BlockTags.ANIMALS_SPAWNABLE_ON) || s.isOf(Blocks.PODZOL) || s.isOf(Blocks.MOSS_BLOCK);
        Wildlife.spawn(SQUIRREL, ground);
        Wildlife.spawn(RAVEN, ground);
        Wildlife.spawn(PENGUIN, s -> ground.test(s) || s.isOf(Blocks.SNOW_BLOCK) || s.isIn(BlockTags.ICE) || s.isOf(Blocks.STONE));
        SpawnRestriction.register(FIREFLY, SpawnLocationTypes.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, (t, w, r, p, rnd) -> true);
    }

    /** Luciérnaga: revolotea cerca de donde nació y brilla. Con un frasco de cristal se atrapa y da un frasco de luciérnagas. */
    public static class FireflyEntity extends AmbientEntity {
        private Vec3d home, goal;

        public FireflyEntity(EntityType<? extends AmbientEntity> type, World world) {
            super(type, world);
            setNoGravity(true);
        }

        public static DefaultAttributeContainer.Builder createAttributes() {
            return MobEntity.createMobAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, 2);
        }

        @Override
        public void tick() {
            super.tick();
            if (getWorld().isClient) {
                if (random.nextInt(6) == 0) getWorld().addParticle(ParticleTypes.GLOW, getX(), getY() + 0.15, getZ(), 0, 0, 0);
                return;
            }
            if (home == null) home = getPos();
            if (goal == null || goal.squaredDistanceTo(getPos()) < 0.3 || random.nextInt(80) == 0) {
                goal = home.add(random.nextDouble() * 8 - 4, random.nextDouble() * 3 - 1, random.nextDouble() * 8 - 4);
            }
            Vec3d push = goal.subtract(getPos()).normalize().multiply(0.02);
            setVelocity(getVelocity().multiply(0.9).add(push));
            setYaw((float) Math.toDegrees(Math.atan2(-getVelocity().x, getVelocity().z)));
        }

        @Override
        protected ActionResult interactMob(PlayerEntity player, Hand hand) {
            ItemStack stack = player.getStackInHand(hand);
            if (!stack.isOf(Items.GLASS_BOTTLE)) return super.interactMob(player, hand);
            if (!getWorld().isClient) {
                stack.decrementUnlessCreative(1, player);
                ItemStack jar = new ItemStack(DuskFarm.FIREFLY_JAR_ITEM);
                if (!player.giveItemStack(jar)) player.dropItem(jar, false);
                playSound(SoundEvents.ITEM_BOTTLE_FILL, 1F, 1.4F);
                discard();
            }
            return ActionResult.success(getWorld().isClient);
        }

        @Override public boolean isCollidable() { return false; }
        @Override protected void pushAway(Entity entity) {}
        @Override public boolean handleFallDamage(float d, float m, DamageSource s) { return false; }
    }
}
