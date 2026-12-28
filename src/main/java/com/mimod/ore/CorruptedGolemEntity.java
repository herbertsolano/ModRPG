package com.mimod.ore;

import com.mimod.entity.Boss;
import com.mimod.entity.BossBarSupport;
import com.mimod.entity.Brawler;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityData;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.world.LocalDifficulty;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;

import java.util.Arrays;
import java.util.List;

import static com.mimod.DragonRealmMod.id;

/**
 * Gólem de mena corrupto: minijefe de las cuevas (por debajo de y=30, a oscuras). Su mena sale al azar
 * (las raras, menos); golpea con Marchitamiento, tiene barra de vida y al morir suelta 2-4 bloques de su mena.
 */
public class CorruptedGolemEntity extends Brawler implements Boss {
    /** Menas de las cuevas, con su peso. */
    public static final List<OreKind> ORES = List.of(OreKind.COAL, OreKind.COPPER, OreKind.IRON, OreKind.GOLD, OreKind.REDSTONE,
            OreKind.LAPIS, OreKind.EMERALD, OreKind.DIAMOND);
    private static final int[] WEIGHTS = {20, 18, 16, 12, 12, 10, 4, 4};
    private static final TrackedData<Integer> ORE = DataTracker.registerData(CorruptedGolemEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private final BossBarSupport bossBar = new BossBarSupport("entity.mimod.corrupted_golem", Formatting.DARK_PURPLE, BossBar.Color.PURPLE);

    public CorruptedGolemEntity(EntityType<? extends HostileEntity> type, World world) {
        super(type, world);
        experiencePoints = 60;
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(ORE, 0);
    }

    public OreKind ore() {
        return ORES.get(Math.floorMod(dataTracker.get(ORE), ORES.size()));
    }

    public void setOre(OreKind ore) {
        dataTracker.set(ORE, Math.max(0, ORES.indexOf(ore)));
    }

    /** Textura de su mena (corrupted_golem_<mena>.png). */
    public Identifier texture() {
        return id("textures/entity/corrupted_golem" + (ore() == OreKind.COAL ? "" : "_" + ore().id) + ".png");
    }

    @Override
    public EntityData initialize(ServerWorldAccess world, LocalDifficulty difficulty, SpawnReason reason, EntityData data) {
        int roll = random.nextInt(Arrays.stream(WEIGHTS).sum());
        for (int i = 0; i < WEIGHTS.length; i++) {
            if ((roll -= WEIGHTS[i]) < 0) {
                setOre(ORES.get(i));
                break;
            }
        }
        return super.initialize(world, difficulty, reason, data);
    }

    @Override
    protected void initGoals() {
        fight(1.0, false);
        targetSelector.add(3, new ActiveTargetGoal<>(this, IronGolemEntity.class, true));
    }

    @Override
    public boolean tryAttack(Entity target) {
        boolean hit = super.tryAttack(target);
        if (hit && target instanceof LivingEntity living) {
            living.addStatusEffect(new StatusEffectInstance(StatusEffects.WITHER, 60, 0), this);
            living.setVelocity(living.getVelocity().add(0, 0.4, 0));
        }
        return hit;
    }

    @Override
    protected void mobTick() {
        super.mobTick();
        if (!isGlowing()) setGlowing(true); // contorno visible a través de las paredes para encontrarlo
        if (bossBar.tick(this)) addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, StatusEffectInstance.INFINITE, 0));
    }

    @Override
    protected void dropLoot(DamageSource source, boolean causedByPlayer) {
        super.dropLoot(source, causedByPlayer);
        dropStack(new ItemStack(ore().block, 2 + random.nextInt(3)));
    }

    @Override
    protected Text getDefaultName() {
        return Text.translatable("entity.mimod.corrupted_golem.of", Text.translatable(ore().block.getTranslationKey()));
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putString("Ore", ore().id);
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        for (OreKind ore : ORES) if (ore.id.equals(nbt.getString("Ore"))) setOre(ore);
    }

    @Override public BossBarSupport bossBar() { return bossBar; }
    @Override public boolean stays() { return false; }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.ENTITY_IRON_GOLEM_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.ENTITY_IRON_GOLEM_DEATH; }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.ENTITY_WARDEN_AMBIENT; }
}
