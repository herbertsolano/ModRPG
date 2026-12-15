package com.mimod.adventure;

import com.mimod.DragonRealmMod;
import com.mimod.entity.BigCreatures;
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
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleFadeS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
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
 * y no recibe daño mientras alguno siga vivo. Cada fase desbloquea 3 ataques ({@link Attack}); cada ataque se anuncia y se carga antes de lanzarse.
 */
public final class FinalBoss {
    private FinalBoss() {}

    public static final EntityType<Devourer> REALM_DEVOURER = ModEntities.register("realm_devourer",
            EntityType.Builder.create(Devourer::new, SpawnGroup.MONSTER).dimensions(2.0F, 5.0F).maxTrackingRange(12).makeFireImmune(), 0x120818, 0xFFC850);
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

    /** Ticks que se queda cargando cada ataque (con aviso en pantalla) antes de lanzarlo. */
    public static final int WINDUP = 25;

    /** 15 ataques, 3 por fase, cada fase con el poder de un reino que devoró: el hambre, el dragón, el sculk, el mar y la escarcha, el vacío. */
    public enum Attack {
        DEVOURING_QUAKE(0, ParticleTypes.LARGE_SMOKE), VOID_CHAINS(0, ParticleTypes.REVERSE_PORTAL), SOUL_CLEAVE(0, ParticleTypes.SOUL_FIRE_FLAME),
        METEOR_RAIN(1, ParticleTypes.LAVA), DRAGON_BREATH(1, ParticleTypes.FLAME), INFERNO_RING(1, ParticleTypes.SMALL_FLAME),
        SONIC_ROAR(2, ParticleTypes.SCULK_SOUL), DARK_ECHO(2, ParticleTypes.SCULK_CHARGE_POP), SCULK_SPIKES(2, ParticleTypes.SCULK_SOUL),
        ABYSSAL_TIDE(3, ParticleTypes.BUBBLE), STORM_JUDGMENT(3, ParticleTypes.ELECTRIC_SPARK), FROST_LANCES(3, ParticleTypes.SNOWFLAKE),
        VOID_STEP(4, ParticleTypes.PORTAL), SINGULARITY(4, ParticleTypes.REVERSE_PORTAL), DEVOUR(4, ParticleTypes.SOUL);

        public final int phase;
        final net.minecraft.particle.ParticleEffect particle;

        Attack(int phase, net.minecraft.particle.ParticleEffect particle) {
            this.phase = phase;
            this.particle = particle;
        }

        public String key() {
            return "final.mimod.attack." + name().toLowerCase(java.util.Locale.ROOT);
        }

        /** Los ataques que ya puede usar en la fase {@code phase}: 3 por cada fase alcanzada. */
        public static List<Attack> unlocked(int phase) {
            return java.util.Arrays.stream(values()).filter(a -> a.phase <= phase).toList();
        }
    }

    public static class Devourer extends NetherMobs.Brawler {
        private final BossBarSupport bossBar = new BossBarSupport("entity.mimod.realm_devourer", Formatting.DARK_PURPLE, BossBar.Color.PURPLE);
        private final List<UUID> minions = new ArrayList<>();
        private int startedPhase = -1;
        private int cooldown = 80;
        private Attack pending, last;
        private int windup;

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
            Text speech = Text.translatable("final.mimod.speech." + (phase + 1)).formatted(Formatting.DARK_PURPLE, Formatting.ITALIC);
            Text title = Text.translatable("final.mimod.phase_title." + (phase + 1)).formatted(Formatting.GOLD, Formatting.BOLD);
            for (PlayerEntity p : world.getEntitiesByClass(PlayerEntity.class, getBoundingBox().expand(48), p -> true)) {
                p.sendMessage(speech, false);
                p.sendMessage(message, false);
                if (p instanceof ServerPlayerEntity sp) {
                    sp.networkHandler.sendPacket(new TitleFadeS2CPacket(10, 60, 20));
                    sp.networkHandler.sendPacket(new SubtitleS2CPacket(Text.translatable("final.mimod.phase_number", phase + 1).formatted(Formatting.LIGHT_PURPLE)));
                    sp.networkHandler.sendPacket(new TitleS2CPacket(title));
                }
            }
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
            if (pending != null) {
                // aviso: se queda quieto cargando el ataque, con partículas de su reino
                getNavigation().stop();
                world.spawnParticles(pending.particle, getX(), getBodyY(0.6), getZ(), 8, 2.5, 2, 2.5, 0.05);
                if (--windup <= 0) {
                    if (target != null && target.isAlive()) perform(world, pending, target);
                    pending = null;
                }
                return;
            }
            if (target == null || !target.isAlive() || --cooldown > 0) return;
            cooldown = 90 - phase * 12;
            List<Attack> options = new ArrayList<>(Attack.unlocked(phase));
            if (options.size() > 1) options.remove(last);
            begin(world, options.get(random.nextInt(options.size())));
        }

        /** Anuncia el ataque a los jugadores cercanos y empieza a cargarlo. */
        public void begin(ServerWorld world, Attack attack) {
            pending = attack;
            last = attack;
            windup = WINDUP;
            playSound(SoundEvents.ENTITY_WARDEN_ROAR, 2.5F, 0.5F + attack.phase * 0.1F);
            Text name = Text.translatable("final.mimod.cast", Text.translatable(attack.key())).formatted(Formatting.LIGHT_PURPLE);
            for (PlayerEntity p : world.getEntitiesByClass(PlayerEntity.class, getBoundingBox().expand(48), p -> true)) p.sendMessage(name, true);
        }

        public Attack pending() {
            return pending;
        }

        private List<PlayerEntity> players(ServerWorld world, double radius) {
            return world.getEntitiesByClass(PlayerEntity.class, getBoundingBox().expand(radius), p -> p.isAlive() && !p.isCreative() && !p.isSpectator());
        }

        private void push(PlayerEntity p, Vec3d velocity) {
            p.setVelocity(velocity);
            p.velocityModified = true;
        }

        /** Lanza el ataque. Devuelve a cuántos jugadores alcanzó. */
        public int perform(ServerWorld world, Attack attack, LivingEntity target) {
            List<PlayerEntity> near = players(world, 20);
            switch (attack) {
                case DEVOURING_QUAKE -> {
                    near = players(world, 9);
                    BossAbilities.shockwave(this, world, 9, 12F, 1.8, 0.7);
                }
                case VOID_CHAINS -> near.forEach(p -> {
                    push(p, getPos().subtract(p.getPos()).normalize().multiply(1.4).add(0, 0.3, 0));
                    p.damage(getDamageSources().mobAttack(this), 6F);
                    p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 60, 2), this);
                    world.spawnParticles(ParticleTypes.REVERSE_PORTAL, p.getX(), p.getBodyY(0.5), p.getZ(), 30, 0.4, 0.8, 0.4, 0.05);
                });
                case SOUL_CLEAVE -> {
                    Vec3d dir = target.getPos().subtract(getPos()).normalize();
                    setVelocity(dir.x * 1.8, 0.2, dir.z * 1.8);
                    velocityModified = true;
                    near = players(world, 7).stream().filter(p -> p.getPos().subtract(getPos()).normalize().dotProduct(dir) > 0.3).toList();
                    near.forEach(p -> {
                        p.damage(getDamageSources().mobAttack(this), 16F);
                        p.addStatusEffect(new StatusEffectInstance(StatusEffects.WITHER, 80, 1), this);
                    });
                    world.spawnParticles(ParticleTypes.SWEEP_ATTACK, getX() + dir.x * 3, getBodyY(0.5), getZ() + dir.z * 3, 6, 1.5, 0.5, 1.5, 0);
                }
                case METEOR_RAIN -> near.forEach(p -> {
                    for (int i = 0; i < 3; i++) {
                        BossAbilities.dragonFireball(world, this, p.getPos().add(random.nextGaussian() * 3, 14, random.nextGaussian() * 3), p);
                    }
                });
                case DRAGON_BREATH -> {
                    Vec3d mouth = getEyePos();
                    return BigCreatures.breathe(world, this, mouth, target.getEyePos().subtract(mouth), 16, 10F, BigCreatures.Breath.FIRE);
                }
                case INFERNO_RING -> {
                    near = near.stream().filter(p -> p.distanceTo(this) >= 3).toList();
                    near.forEach(p -> {
                        p.setOnFireFor(8);
                        p.damage(world.getDamageSources().inFire(), 8F);
                    });
                    for (int i = 0; i < 48; i++) {
                        double a = i * Math.PI * 2 / 48;
                        world.spawnParticles(ParticleTypes.FLAME, getX() + Math.cos(a) * 8, getY() + 0.3, getZ() + Math.sin(a) * 8, 4, 0.2, 0.6, 0.2, 0.02);
                    }
                }
                case SONIC_ROAR -> {
                    near.forEach(p -> p.damage(world.getDamageSources().sonicBoom(this), 12F));
                    world.spawnParticles(ParticleTypes.SONIC_BOOM, getX(), getBodyY(0.6), getZ(), 12, 4, 1, 4, 0);
                    playSound(SoundEvents.ENTITY_WARDEN_SONIC_BOOM, 3F, 0.6F);
                }
                case DARK_ECHO -> near.forEach(p -> {
                    p.addStatusEffect(new StatusEffectInstance(StatusEffects.DARKNESS, 160, 0), this);
                    p.addStatusEffect(new StatusEffectInstance(StatusEffects.NAUSEA, 120, 0), this);
                    p.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, 200, 0), this);
                    p.damage(getDamageSources().mobAttack(this), 4F);
                });
                case SCULK_SPIKES -> near.forEach(p -> {
                    p.damage(getDamageSources().mobAttack(this), 10F);
                    push(p, new Vec3d(0, 1.2, 0));
                    world.spawnParticles(ParticleTypes.SCULK_CHARGE_POP, p.getX(), p.getY(), p.getZ(), 40, 0.5, 1.5, 0.5, 0.1);
                });
                case ABYSSAL_TIDE -> near.forEach(p -> {
                    push(p, p.getPos().subtract(getPos()).normalize().multiply(2.2).add(0, 0.4, 0));
                    p.damage(world.getDamageSources().drown(), 6F);
                    p.addStatusEffect(new StatusEffectInstance(StatusEffects.MINING_FATIGUE, 200, 2), this);
                    p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 100, 1), this);
                    world.spawnParticles(ParticleTypes.BUBBLE_COLUMN_UP, p.getX(), p.getY(), p.getZ(), 40, 0.6, 1, 0.6, 0.2);
                });
                case STORM_JUDGMENT -> near.forEach(p -> {
                    for (int i = 0; i < 3; i++) {
                        LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(world);
                        if (bolt == null) continue;
                        bolt.refreshPositionAfterTeleport(p.getPos().add(i == 0 ? 0 : random.nextGaussian() * 3, 0, i == 0 ? 0 : random.nextGaussian() * 3));
                        world.spawnEntity(bolt);
                    }
                });
                case FROST_LANCES -> near.forEach(p -> {
                    p.setFrozenTicks(p.getMinFreezeDamageTicks() + 200);
                    p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 100, 3), this);
                    p.damage(world.getDamageSources().freeze(), 8F);
                    world.spawnParticles(ParticleTypes.SNOWFLAKE, p.getX(), p.getBodyY(0.5), p.getZ(), 40, 0.5, 1, 0.5, 0.05);
                });
                case VOID_STEP -> {
                    Vec3d behind = target.getPos().subtract(target.getRotationVector().multiply(2.5));
                    world.spawnParticles(ParticleTypes.PORTAL, getX(), getBodyY(0.5), getZ(), 80, 1, 2, 1, 0.4);
                    requestTeleport(behind.x, target.getY(), behind.z);
                    target.damage(getDamageSources().mobAttack(this), 18F);
                    target.addStatusEffect(new StatusEffectInstance(StatusEffects.WITHER, 100, 1), this);
                    return 1;
                }
                case SINGULARITY -> {
                    near = players(world, 24);
                    near.forEach(p -> {
                        push(p, getPos().subtract(p.getPos()).normalize().multiply(2.0).add(0, 0.5, 0));
                        p.addStatusEffect(new StatusEffectInstance(StatusEffects.LEVITATION, 30, 0), this);
                        p.damage(getDamageSources().mobAttack(this), 10F);
                    });
                    world.spawnParticles(ParticleTypes.REVERSE_PORTAL, getX(), getBodyY(0.5), getZ(), 300, 6, 3, 6, 0.6);
                    world.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getBodyY(0.5), getZ(), 1, 0, 0, 0, 0);
                }
                case DEVOUR -> near.forEach(p -> {
                    // le roba los efectos buenos al jugador y se cura con su vida
                    var stolen = p.getStatusEffects().stream().filter(e -> e.getEffectType().value().isBeneficial()).toList();
                    stolen.forEach(e -> p.removeStatusEffect(e.getEffectType()));
                    if (!stolen.isEmpty()) addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 100 * stolen.size(), 0));
                    p.damage(getDamageSources().mobAttack(this), 6F);
                    heal(8F);
                    world.spawnParticles(ParticleTypes.SOUL, p.getX(), p.getBodyY(0.5), p.getZ(), 20, 0.4, 0.8, 0.4, 0.05);
                });
            }
            return near.size();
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

        @Override
        public void onDeath(DamageSource source) {
            super.onDeath(source);
            if (getWorld() instanceof ServerWorld world) {
                Text speech = Text.translatable("final.mimod.speech.death").formatted(Formatting.DARK_PURPLE, Formatting.ITALIC);
                world.getEntitiesByClass(PlayerEntity.class, getBoundingBox().expand(64), p -> true).forEach(p -> p.sendMessage(speech, false));
            }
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
            user.sendMessage(Text.translatable("final.mimod.speech.summon").formatted(Formatting.DARK_PURPLE, Formatting.ITALIC), false);
            stack.decrementUnlessCreative(1, user);
            return TypedActionResult.consume(stack);
        }

        @Override
        public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
            for (int i = 1; i <= 3; i++) tooltip.add(Text.translatable("item.mimod.realm_sigil.lore" + i).formatted(Formatting.GRAY, Formatting.ITALIC));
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
