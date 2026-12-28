package com.mimod.village;

import com.mimod.config.ServerConfig;
import com.mimod.entity.Goblins;
import com.mimod.entity.ModEntities;
import com.mimod.rpg.Reputation;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.GoToWalkTargetGoal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.passive.MerchantEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;

/** Guardias de aldea (idea de Guard Villagers): patrullan cerca de las casas, atacan a los monstruos y a quien la aldea odia. */
public final class VillageGuards {
    public static final EntityType<GuardEntity> GUARD = ModEntities.register("village_guard",
            EntityType.Builder.create(GuardEntity::new, SpawnGroup.MISC).dimensions(0.6F, 1.95F).eyeHeight(1.62F).maxTrackingRange(10), 0x8A8A9A, 0x8E2B2B);
    /** Guardias por aldea (en 64 bloques). */
    public static final int PER_VILLAGE = 2;

    private VillageGuards() {}

    public static class GuardEntity extends PathAwareEntity {
        public GuardEntity(EntityType<? extends PathAwareEntity> type, World world) {
            super(type, world);
            equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
            equipStack(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
            equipStack(EquipmentSlot.CHEST, new ItemStack(Items.CHAINMAIL_CHESTPLATE));
            for (EquipmentSlot slot : EquipmentSlot.values()) setEquipmentDropChance(slot, 0F);
        }

        public static DefaultAttributeContainer.Builder attributes() {
            return MobEntity.createMobAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, 30).add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 5)
                    .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.32).add(EntityAttributes.GENERIC_FOLLOW_RANGE, 24).add(EntityAttributes.GENERIC_ARMOR, 4);
        }

        @Override
        protected void initGoals() {
            goalSelector.add(1, new MeleeAttackGoal(this, 1.1, true));
            goalSelector.add(2, new GoToWalkTargetGoal(this, 0.8));
            goalSelector.add(5, new WanderAroundFarGoal(this, 0.6));
            goalSelector.add(6, new LookAtEntityGoal(this, PlayerEntity.class, 8));
            goalSelector.add(7, new LookAroundGoal(this));
            targetSelector.add(1, new RevengeGoal(this, GuardEntity.class, MerchantEntity.class));
            targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, 10, true, false, p -> p instanceof PlayerEntity pl && hates(pl)));
            targetSelector.add(3, new ActiveTargetGoal<>(this, HostileEntity.class, 5, true, false, e -> !(e instanceof CreeperEntity)));
        }

        /** Con «Odiado» los guardias te atacan. */
        public static boolean hates(PlayerEntity player) {
            return !player.isCreative() && !player.isSpectator() && Reputation.standing(player) == Reputation.Standing.HATED;
        }

        /** Patrulla en un radio de 24 bloques de su puesto. */
        public void post(BlockPos home) {
            setPositionTarget(home, 24);
        }

        @Override
        public void writeCustomDataToNbt(NbtCompound nbt) {
            super.writeCustomDataToNbt(nbt);
            if (hasPositionTarget()) nbt.putLong("Post", getPositionTarget().asLong());
        }

        @Override
        public void readCustomDataFromNbt(NbtCompound nbt) {
            super.readCustomDataFromNbt(nbt);
            if (nbt.contains("Post")) post(BlockPos.fromLong(nbt.getLong("Post")));
        }

        @Override
        public boolean cannotDespawn() {
            return true;
        }
    }

    /** Pone un guardia cerca de {@code near} si allí hay aldea y faltan guardias. */
    public static GuardEntity reinforce(ServerWorld world, BlockPos near) {
        if (!world.isNearOccupiedPointOfInterest(near)) return null;
        if (world.getEntitiesByClass(GuardEntity.class, new Box(near).expand(64), e -> true).size() >= PER_VILLAGE) return null;
        BlockPos pos = Goblins.spot(world, near, world.getRandom());
        if (pos == null || !world.isSkyVisible(pos)) return null;
        GuardEntity guard = GUARD.create(world);
        if (guard == null) return null;
        guard.refreshPositionAndAngles(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, world.getRandom().nextFloat() * 360, 0);
        guard.post(pos);
        world.spawnEntity(guard);
        return guard;
    }

    public static void init() {
        FabricDefaultAttributeRegistry.register(GUARD, GuardEntity.attributes());
        ServerTickEvents.END_WORLD_TICK.register(world -> {
            if (world.getRegistryKey() != World.OVERWORLD || world.getTime() % 600 != 300 || !ServerConfig.on(ServerConfig.Option.GUARDS)) return;
            for (ServerPlayerEntity player : world.getPlayers()) if (!player.isSpectator()) reinforce(world, player.getBlockPos());
        });
    }
}
