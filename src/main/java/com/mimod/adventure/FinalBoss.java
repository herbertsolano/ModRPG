package com.mimod.adventure;

import com.mimod.DragonRealmMod;
import com.mimod.entity.BossAbilities;
import com.mimod.entity.BossBarSupport;
import com.mimod.entity.ModEntities;
import com.mimod.item.BossFragments;
import com.mimod.item.ModItems;
import com.mimod.nether.NetherMobs;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtHelper;
import net.minecraft.nbt.NbtList;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * Jefe final, el Devorador de Reinos: se invoca con el Sello de los Reinos y solo vistiendo la armadura definitiva.
 * Cinco fases (100, 80, 60, 40 y 20 % de vida): al empezar cada una invoca jefes debilitados al azar entre los 24 (4, 6, 8, 10 y 12)
 * y no recibe daño mientras alguno siga vivo. Cada fase añade un ataque.
 */
public final class FinalBoss {
    private FinalBoss() {}

    public static final EntityType<Devourer> REALM_DEVOURER = ModEntities.register("realm_devourer",
            EntityType.Builder.create(Devourer::new, SpawnGroup.MONSTER).dimensions(1.6F, 4.0F).maxTrackingRange(12).makeFireImmune(), 0x120818, 0xFFC850);
    public static final Item REALM_SIGIL = ModItems.register("realm_sigil", new SigilItem(new Item.Settings().rarity(Rarity.EPIC).fireproof().maxCount(1)));

    public static final int PHASES = 5;
    /** Jefes que se aparecen al empezar la fase {@code phase} (0..4): 4 + 2 por fase. */
    public static int summonCount(int phase) {
        return 4 + 2 * phase;
    }

    /** Los jefes que puede invocar: los 24 menos el leviatán (solo vive en el agua). */
    public static List<EntityType<?>> summonPool() {
        return BossFragments.BOSSES.stream().filter(id -> !id.equals("leviathan"))
                .<EntityType<?>>map(id -> Registries.ENTITY_TYPE.get(Identifier.of(DragonRealmMod.MOD_ID, id))).toList();
    }

    public static class Devourer extends NetherMobs.Brawler {
        private final BossBarSupport bossBar = new BossBarSupport("entity.mimod.realm_devourer", Formatting.DARK_PURPLE, BossBar.Color.PURPLE);
        private final List<UUID> minions = new ArrayList<>();
        private int startedPhase = -1;
        private int cooldown = 80;

        public Devourer(EntityType<? extends HostileEntity> type, World world) {
            super(type, world);
            experiencePoints = 1000;
        }

        /** 0..4 según la vida: cada 20 % que pierde, una fase más. */
        public int phase() {
            return Math.min(PHASES - 1, (int) ((1F - getHealth() / getMaxHealth()) * PHASES));
        }

        public int startedPhase() {
            return startedPhase;
        }

        /** Escudo: no recibe daño mientras viva alguno de los jefes que invocó. */
        public boolean shielded() {
            if (!(getWorld() instanceof ServerWorld world)) return false;
            minions.removeIf(id -> {
                Entity e = world.getEntity(id);
                return e == null || !e.isAlive();
            });
            return !minions.isEmpty();
        }

        public List<UUID> minions() {
            return minions;
        }

        /** Empieza la fase: invoca a sus jefes debilitados en círculo. Devuelve cuántos aparecieron. */
        public int startPhase(ServerWorld world, int phase) {
            startedPhase = phase;
            List<EntityType<?>> pool = summonPool();
            int count = summonCount(phase), spawned = 0;
            for (int i = 0; i < count; i++) {
                Entity e = pool.get(random.nextInt(pool.size())).create(world);
                if (!(e instanceof MobEntity mob)) continue;
                double angle = i * Math.PI * 2 / count;
                mob.refreshPositionAndAngles(getX() + Math.cos(angle) * 8, getY(), getZ() + Math.sin(angle) * 8, random.nextFloat() * 360, 0);
                BossBarSupport.weaken(mob);
                if (getTarget() != null) mob.setTarget(getTarget());
                if (world.spawnEntity(mob)) {
                    minions.add(mob.getUuid());
                    spawned++;
                }
            }
            world.spawnParticles(ParticleTypes.REVERSE_PORTAL, getX(), getBodyY(0.5), getZ(), 200, 6, 2, 6, 0.1);
            playSound(SoundEvents.ENTITY_WITHER_SPAWN, 3F, 0.6F);
            Text message = Text.translatable("final.mimod.phase", phase + 1, count).formatted(Formatting.LIGHT_PURPLE);
            for (PlayerEntity p : world.getEntitiesByClass(PlayerEntity.class, getBoundingBox().expand(48), p -> true)) p.sendMessage(message, false);
            return spawned;
        }

        @Override
        protected void mobTick() {
            super.mobTick();
            if (!(getWorld() instanceof ServerWorld world)) return;
            bossBar.tick(this);
            int phase = phase();
            if (phase > startedPhase) startPhase(world, phase);
            if (age % 20 == 0 && shielded()) {
                world.spawnParticles(ParticleTypes.END_ROD, getX(), getBodyY(0.5), getZ(), 20, 1.2, 2, 1.2, 0.02);
            }
            LivingEntity target = getTarget();
            if (target == null || !target.isAlive() || --cooldown > 0) return;
            cooldown = 100 - phase * 15;
            attack(world, random.nextInt(phase + 1), target);
        }

        /** Ataque {@code index} (0..4; cada fase desbloquea uno). */
        public void attack(ServerWorld world, int index, LivingEntity target) {
            switch (index) {
                case 0 -> BossAbilities.shockwave(this, world, 8, 12F, 1.8, 0.7);
                case 1 -> {
                    for (int i = 0; i < 4; i++) {
                        BossAbilities.dragonFireball(world, this, getEyePos().add(random.nextGaussian(), 1, random.nextGaussian()), target);
                    }
                }
                case 2 -> {
                    for (PlayerEntity p : world.getEntitiesByClass(PlayerEntity.class, getBoundingBox().expand(20), p -> !p.isCreative() && !p.isSpectator())) {
                        p.damage(world.getDamageSources().sonicBoom(this), 12F);
                        p.addStatusEffect(new StatusEffectInstance(StatusEffects.DARKNESS, 100, 0), this);
                    }
                    playSound(SoundEvents.ENTITY_WARDEN_SONIC_BOOM, 3F, 0.7F);
                }
                case 3 -> {
                    for (PlayerEntity p : world.getEntitiesByClass(PlayerEntity.class, getBoundingBox().expand(24), p -> !p.isCreative() && !p.isSpectator())) {
                        LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(world);
                        if (bolt == null) continue;
                        bolt.refreshPositionAfterTeleport(p.getPos());
                        world.spawnEntity(bolt);
                    }
                }
                default -> {
                    Vec3d behind = target.getPos().subtract(target.getRotationVector().multiply(2));
                    world.spawnParticles(ParticleTypes.PORTAL, getX(), getBodyY(0.5), getZ(), 60, 1, 2, 1, 0.3);
                    requestTeleport(behind.x, target.getY(), behind.z);
                    target.damage(getDamageSources().mobAttack(this), 16F);
                    target.addStatusEffect(new StatusEffectInstance(StatusEffects.WITHER, 100, 1), this);
                }
            }
        }

        @Override
        public boolean damage(DamageSource source, float amount) {
            if (!source.isOf(DamageTypes.GENERIC_KILL) && !source.isOf(DamageTypes.OUT_OF_WORLD) && shielded()) {
                if (source.getAttacker() instanceof PlayerEntity p) p.sendMessage(Text.translatable("final.mimod.shielded").formatted(Formatting.GRAY), true);
                return false;
            }
            return super.damage(source, amount);
        }

        @Override
        public void writeCustomDataToNbt(NbtCompound nbt) {
            super.writeCustomDataToNbt(nbt);
            nbt.putInt("Phase", startedPhase);
            NbtList list = new NbtList();
            minions.forEach(id -> list.add(NbtHelper.fromUuid(id)));
            nbt.put("Minions", list);
        }

        @Override
        public void readCustomDataFromNbt(NbtCompound nbt) {
            super.readCustomDataFromNbt(nbt);
            startedPhase = nbt.contains("Phase") ? nbt.getInt("Phase") : -1;
            minions.clear();
            nbt.getList("Minions", NbtElement.INT_ARRAY_TYPE).forEach(e -> minions.add(NbtHelper.toUuid(e)));
        }

        @Override public boolean cannotDespawn() { return true; }
        @Override public void onStartedTrackingBy(ServerPlayerEntity player) { super.onStartedTrackingBy(player); bossBar.add(player); }
        @Override public void onStoppedTrackingBy(ServerPlayerEntity player) { super.onStoppedTrackingBy(player); bossBar.remove(player); }
    }

    /** Sello de los Reinos: invoca al Devorador delante del jugador, solo con las 4 piezas de la armadura definitiva puestas. */
    public static class SigilItem extends Item {
        public SigilItem(Settings settings) {
            super(settings);
        }

        @Override
        public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
            ItemStack stack = user.getStackInHand(hand);
            if (world.isClient) return TypedActionResult.success(stack);
            if (!BossFragments.wearsFullSet(user)) {
                user.sendMessage(Text.translatable("final.mimod.need_armor").formatted(Formatting.RED), true);
                return TypedActionResult.fail(stack);
            }
            Vec3d ahead = user.getPos().add(user.getRotationVector().multiply(6, 0, 6));
            Devourer boss = REALM_DEVOURER.create(world);
            if (boss == null) return TypedActionResult.fail(stack);
            boss.refreshPositionAndAngles(BlockPos.ofFloored(ahead), user.getYaw() + 180, 0);
            boss.setTarget(user);
            world.spawnEntity(boss);
            ((ServerWorld) world).spawnParticles(ParticleTypes.EXPLOSION_EMITTER, ahead.x, ahead.y + 1, ahead.z, 2, 1, 1, 1, 0);
            stack.decrementUnlessCreative(1, user);
            return TypedActionResult.consume(stack);
        }

        @Override
        public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
            tooltip.add(Text.translatable("item.mimod.realm_sigil.desc").formatted(Formatting.DARK_PURPLE));
        }
    }

    public static void init() {
        FabricDefaultAttributeRegistry.register(REALM_DEVOURER, HostileEntity.createHostileAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 1024).add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 22)
                .add(EntityAttributes.GENERIC_ARMOR, 24).add(EntityAttributes.GENERIC_ARMOR_TOUGHNESS, 12)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.3).add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 1.0)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 48));
    }
}
