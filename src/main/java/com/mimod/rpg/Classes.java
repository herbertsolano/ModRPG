package com.mimod.rpg;

import com.mimod.DragonRealmMod;
import com.mojang.serialization.Codec;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.entity.projectile.SmallFireballEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** Clases de personaje: guerrero, mago, arquero y pícaro. Se eligen cuando quieras en su pantalla (tecla Y; la primera vez gratis,
 *  después cuesta {@link #CHANGE_COST} niveles). Cada una tiene una pasiva y 3 habilidades en teclas (Z, G, V) con tiempo de espera;
 *  la 2.ª se desbloquea en el nivel 10 y la 3.ª en el 20. */
public final class Classes {
    private Classes() {}

    public enum PlayerClass {
        NONE, WARRIOR, MAGE, ARCHER, ROGUE;

        public String key() {
            return name().toLowerCase();
        }
    }

    public static final int CHANGE_COST = 5;
    public static final int[] UNLOCK_LEVEL = {0, 10, 20};
    /** Tiempo de espera base de cada habilidad (ticks); el mago espera un 30 % menos. */
    public static final int[] COOLDOWN = {120, 400, 300};
    /** Maná que gastan las habilidades del mago. */
    public static final int[] MAGE_MANA = {10, 25, 15};

    public static final AttachmentType<String> CLASS = AttachmentRegistry.<String>builder().persistent(Codec.STRING).copyOnDeath()
            .buildAndRegister(Identifier.of(DragonRealmMod.MOD_ID, "player_class"));

    private static final Map<UUID, long[]> READY_AT = new HashMap<>();
    private static final Identifier PASSIVE = Identifier.of(DragonRealmMod.MOD_ID, "class_passive");

    public static PlayerClass get(PlayerEntity player) {
        String value = player.getAttached(CLASS);
        if (value == null) return PlayerClass.NONE;
        try {
            return PlayerClass.valueOf(value);
        } catch (IllegalArgumentException e) {
            return PlayerClass.NONE;
        }
    }

    /** Elige o cambia de clase; false si no le llegan los niveles para cambiar. */
    public static boolean choose(ServerPlayerEntity player, PlayerClass chosen) {
        PlayerClass current = get(player);
        if (chosen == PlayerClass.NONE || chosen == current) return false;
        if (current != PlayerClass.NONE && !player.isCreative()) {
            if (player.experienceLevel < CHANGE_COST) {
                player.sendMessage(Text.translatable("class.mimod.too_poor", CHANGE_COST).formatted(Formatting.RED), true);
                return false;
            }
            player.addExperienceLevels(-CHANGE_COST);
        }
        player.setAttached(CLASS, chosen.name());
        READY_AT.remove(player.getUuid());
        applyPassive(player);
        player.sendMessage(Text.translatable("class.mimod.chosen", Text.translatable("class.mimod." + chosen.key())).formatted(Formatting.GOLD), false);
        sync(player);
        return true;
    }

    // ---- pasivas ----
    private record Passive(RegistryEntry<EntityAttribute> attribute, double amount, EntityAttributeModifier.Operation operation) {}

    private static List<Passive> passives(PlayerClass c) {
        return switch (c) {
            case WARRIOR -> List.of(new Passive(EntityAttributes.GENERIC_MAX_HEALTH, 6, EntityAttributeModifier.Operation.ADD_VALUE),
                    new Passive(EntityAttributes.GENERIC_ARMOR, 2, EntityAttributeModifier.Operation.ADD_VALUE));
            case MAGE -> List.of(new Passive(EntityAttributes.GENERIC_LUCK, 2, EntityAttributeModifier.Operation.ADD_VALUE));
            case ARCHER -> List.of(new Passive(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.1, EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE));
            case ROGUE -> List.of(new Passive(EntityAttributes.GENERIC_ATTACK_SPEED, 0.15, EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE),
                    new Passive(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.05, EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE));
            case NONE -> List.of();
        };
    }

    public static void applyPassive(PlayerEntity player) {
        for (var attribute : List.of(EntityAttributes.GENERIC_MAX_HEALTH, EntityAttributes.GENERIC_ARMOR, EntityAttributes.GENERIC_LUCK,
                EntityAttributes.GENERIC_MOVEMENT_SPEED, EntityAttributes.GENERIC_ATTACK_SPEED)) {
            EntityAttributeInstance instance = player.getAttributeInstance(attribute);
            if (instance != null) instance.removeModifier(PASSIVE);
        }
        for (Passive p : passives(get(player))) {
            EntityAttributeInstance instance = player.getAttributeInstance(p.attribute());
            if (instance != null) instance.addTemporaryModifier(new EntityAttributeModifier(PASSIVE, p.amount(), p.operation()));
        }
        if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
    }

    // ---- habilidades ----
    public static int cooldown(PlayerClass c, int slot) {
        return c == PlayerClass.MAGE ? COOLDOWN[slot] * 7 / 10 : COOLDOWN[slot];
    }

    /** Ticks que le quedan a la habilidad. */
    public static int remaining(PlayerEntity player, int slot) {
        long[] ready = READY_AT.get(player.getUuid());
        return ready == null ? 0 : (int) Math.max(0, ready[slot] - player.getWorld().getTime());
    }

    /** Usa la habilidad {@code slot} (0..2): true si salió (y empieza su tiempo de espera). */
    public static boolean use(ServerPlayerEntity player, int slot) {
        PlayerClass c = get(player);
        if (c == PlayerClass.NONE || slot < 0 || slot > 2 || player.isSpectator()) return false;
        if (player.experienceLevel < UNLOCK_LEVEL[slot] && !player.isCreative()) {
            player.sendMessage(Text.translatable("class.mimod.locked", UNLOCK_LEVEL[slot]).formatted(Formatting.RED), true);
            return false;
        }
        if (remaining(player, slot) > 0) return false;
        if (c == PlayerClass.MAGE && !com.mimod.magic.Magic.spend(player, MAGE_MANA[slot])) return false;
        boolean done = switch (c) {
            case WARRIOR -> slot == 0 ? charge(player) : slot == 1 ? battleCry(player) : whirlwind(player) > 0 || true;
            case MAGE -> slot == 0 ? fireball(player) : slot == 1 ? arcaneShield(player) : blink(player);
            case ARCHER -> slot == 0 ? tripleShot(player) : slot == 1 ? explosiveArrow(player) != null : leapBack(player);
            case ROGUE -> slot == 0 ? stealth(player) : slot == 1 ? backstab(player) : smokeBomb(player) >= 0;
            case NONE -> false;
        };
        if (!done) return false;
        READY_AT.computeIfAbsent(player.getUuid(), u -> new long[3])[slot] = player.getWorld().getTime() + cooldown(c, slot);
        sync(player);
        return true;
    }

    private static boolean foe(PlayerEntity player, Entity e) {
        return e instanceof LivingEntity living && living != player && living.isAlive() && !(e instanceof PlayerEntity)
                && !(e instanceof TameableEntity tame && tame.isTamed());
    }

    private static Vec3d flatLook(PlayerEntity player) {
        Vec3d look = player.getRotationVector();
        return new Vec3d(look.x, 0, look.z).normalize();
    }

    /** Guerrero Z: carga hacia delante y golpea lo que haya delante. */
    public static boolean charge(ServerPlayerEntity player) {
        Vec3d dir = flatLook(player);
        player.setVelocity(dir.x * 1.8, 0.25, dir.z * 1.8);
        player.velocityModified = true;
        Box ahead = player.getBoundingBox().stretch(dir.multiply(4)).expand(0.8);
        for (Entity e : player.getWorld().getOtherEntities(player, ahead, e -> foe(player, e))) {
            e.damage(player.getDamageSources().playerAttack(player), 6F);
            ((LivingEntity) e).takeKnockback(1.2, -dir.x, -dir.z);
        }
        player.getServerWorld().spawnParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.2, player.getZ(), 15, 0.4, 0.1, 0.4, 0.05);
        sound(player, SoundEvents.ENTITY_RAVAGER_ATTACK);
        return true;
    }

    /** Guerrero X: grito de guerra, Fuerza y Resistencia a ti y a los jugadores cercanos. */
    public static boolean battleCry(ServerPlayerEntity player) {
        for (PlayerEntity p : player.getWorld().getEntitiesByClass(PlayerEntity.class, player.getBoundingBox().expand(8), p -> true)) {
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 200, 0));
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 200, 0));
        }
        sound(player, SoundEvents.EVENT_RAID_HORN.value());
        return true;
    }

    /** Guerrero C: torbellino, 8 de daño y empujón a todo lo que esté a 3,5 bloques. Devuelve a cuántos golpeó. */
    public static int whirlwind(ServerPlayerEntity player) {
        int hit = 0;
        for (Entity e : player.getWorld().getOtherEntities(player, player.getBoundingBox().expand(3.5), e -> foe(player, e))) {
            e.damage(player.getDamageSources().playerAttack(player), 8F);
            ((LivingEntity) e).takeKnockback(0.8, player.getX() - e.getX(), player.getZ() - e.getZ());
            hit++;
        }
        player.getServerWorld().spawnParticles(ParticleTypes.SWEEP_ATTACK, player.getX(), player.getBodyY(0.5), player.getZ(), 12, 2, 0.3, 2, 0);
        sound(player, SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP);
        return hit;
    }

    /** Mago Z: bola de fuego hacia donde miras. */
    public static boolean fireball(ServerPlayerEntity player) {
        Vec3d look = player.getRotationVector();
        SmallFireballEntity ball = new SmallFireballEntity(player.getWorld(), player, look.multiply(1.5));
        ball.setPosition(player.getX() + look.x, player.getEyeY() - 0.1, player.getZ() + look.z);
        player.getWorld().spawnEntity(ball);
        sound(player, SoundEvents.ENTITY_BLAZE_SHOOT);
        return true;
    }

    /** Mago X: escudo arcano (Absorción II y Resistencia). */
    public static boolean arcaneShield(ServerPlayerEntity player) {
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 200, 1));
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 100, 0));
        player.getServerWorld().spawnParticles(ParticleTypes.ENCHANT, player.getX(), player.getBodyY(0.5), player.getZ(), 40, 0.6, 1, 0.6, 0.5);
        sound(player, SoundEvents.BLOCK_ENCHANTMENT_TABLE_USE);
        return true;
    }

    /** Mago C: teletransporte corto (hasta 10 bloques, sin atravesar paredes). */
    public static boolean blink(ServerPlayerEntity player) {
        HitResult hit = player.raycast(10, 0, false);
        Vec3d to = hit.getType() == HitResult.Type.MISS ? hit.getPos() : hit.getPos().subtract(player.getRotationVector().multiply(1.0));
        player.getServerWorld().spawnParticles(ParticleTypes.PORTAL, player.getX(), player.getBodyY(0.5), player.getZ(), 30, 0.3, 0.8, 0.3, 0.3);
        player.requestTeleport(to.x, to.y, to.z);
        player.fallDistance = 0;
        sound(player, SoundEvents.ENTITY_ENDERMAN_TELEPORT);
        return true;
    }

    /** Arquero Z: tres flechas en abanico. */
    public static boolean tripleShot(ServerPlayerEntity player) {
        for (int i = -1; i <= 1; i++) {
            ArrowEntity arrow = new ArrowEntity(player.getWorld(), player, new ItemStack(Items.ARROW), null);
            arrow.setVelocity(player, player.getPitch(), player.getYaw() + i * 10, 0F, 3.0F, 1.0F);
            arrow.pickupType = PersistentProjectileEntity.PickupPermission.CREATIVE_ONLY;
            player.getWorld().spawnEntity(arrow);
        }
        sound(player, SoundEvents.ENTITY_ARROW_SHOOT);
        return true;
    }

    /** Arquero X: flecha explosiva instantánea hasta 32 bloques (explota sin romper bloques). Devuelve dónde explotó. */
    public static Vec3d explosiveArrow(ServerPlayerEntity player) {
        Vec3d from = player.getEyePos(), look = player.getRotationVector(), end = from.add(look.multiply(32));
        HitResult block = player.raycast(32, 0, false);
        if (block.getType() != HitResult.Type.MISS) end = block.getPos();
        EntityHitResult entity = ProjectileUtil.raycast(player, from, end, player.getBoundingBox().stretch(look.multiply(32)).expand(1),
                e -> foe(player, e), from.squaredDistanceTo(end));
        Vec3d at = entity != null ? entity.getPos() : end;
        ServerWorld world = player.getServerWorld();
        for (int i = 0; i <= 16; i++) {
            Vec3d p = from.add(at.subtract(from).multiply(i / 16.0));
            world.spawnParticles(ParticleTypes.CRIT, p.x, p.y, p.z, 1, 0, 0, 0, 0);
        }
        world.createExplosion(player, at.x, at.y, at.z, 2.5F, false, World.ExplosionSourceType.NONE);
        return at;
    }

    /** Arquero C: salto hacia atrás con caída lenta. */
    public static boolean leapBack(ServerPlayerEntity player) {
        Vec3d dir = flatLook(player);
        player.setVelocity(-dir.x * 1.5, 0.7, -dir.z * 1.5);
        player.velocityModified = true;
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 40, 0));
        sound(player, SoundEvents.ENTITY_GOAT_LONG_JUMP);
        return true;
    }

    /** Pícaro Z: sigilo (invisible y rápido) y los monstruos cercanos te pierden. */
    public static boolean stealth(ServerPlayerEntity player) {
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.INVISIBILITY, 120, 0));
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 120, 1));
        loseTrack(player, 16);
        sound(player, SoundEvents.ENTITY_ILLUSIONER_MIRROR_MOVE);
        return true;
    }

    /** Pícaro X: aparece a la espalda de lo que miras (hasta 6 bloques) y le da una puñalada de triple daño. false si no hay nadie. */
    public static boolean backstab(ServerPlayerEntity player) {
        Vec3d from = player.getEyePos(), look = player.getRotationVector(), end = from.add(look.multiply(6));
        EntityHitResult hit = ProjectileUtil.raycast(player, from, end, player.getBoundingBox().stretch(look.multiply(6)).expand(1), e -> foe(player, e), 36);
        if (hit == null || !(hit.getEntity() instanceof LivingEntity target)) return false;
        Vec3d behind = target.getPos().subtract(target.getRotationVector().multiply(1.2));
        player.requestTeleport(behind.x, target.getY(), behind.z);
        float damage = (float) player.getAttributeValue(EntityAttributes.GENERIC_ATTACK_DAMAGE) * 3F;
        target.damage(player.getDamageSources().playerAttack(player), damage);
        player.getServerWorld().spawnParticles(ParticleTypes.DAMAGE_INDICATOR, target.getX(), target.getBodyY(0.5), target.getZ(), 8, 0.3, 0.3, 0.3, 0.1);
        sound(player, SoundEvents.ENTITY_PLAYER_ATTACK_CRIT);
        return true;
    }

    /** Pícaro C: bomba de humo, ciega y frena a los monstruos a 6 bloques y te vuelves invisible un momento. Devuelve a cuántos alcanzó. */
    public static int smokeBomb(ServerPlayerEntity player) {
        int hit = 0;
        for (Entity e : player.getWorld().getOtherEntities(player, player.getBoundingBox().expand(6), e -> foe(player, e))) {
            ((LivingEntity) e).addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, 100, 0), player);
            ((LivingEntity) e).addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 100, 1), player);
            hit++;
        }
        loseTrack(player, 6);
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.INVISIBILITY, 60, 0));
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 60, 1));
        player.getServerWorld().spawnParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, player.getX(), player.getY() + 0.5, player.getZ(), 40, 1.5, 0.6, 1.5, 0.02);
        sound(player, SoundEvents.ENTITY_GENERIC_EXTINGUISH_FIRE);
        return hit;
    }

    private static void loseTrack(ServerPlayerEntity player, double radius) {
        for (MobEntity mob : player.getWorld().getEntitiesByClass(MobEntity.class, player.getBoundingBox().expand(radius), m -> m.getTarget() == player))
            mob.setTarget(null);
    }

    private static void sound(ServerPlayerEntity player, net.minecraft.sound.SoundEvent sound) {
        player.getWorld().playSound(null, player.getBlockPos(), sound, SoundCategory.PLAYERS, 1F, 1F);
    }

    // ---- red ----
    public record ChoosePayload(int chosen) implements CustomPayload {
        public static final Id<ChoosePayload> ID = new Id<>(Identifier.of(DragonRealmMod.MOD_ID, "choose_class"));
        public static final PacketCodec<RegistryByteBuf, ChoosePayload> CODEC = PacketCodecs.VAR_INT.<RegistryByteBuf>cast().xmap(ChoosePayload::new, ChoosePayload::chosen);
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record UsePayload(int slot) implements CustomPayload {
        public static final Id<UsePayload> ID = new Id<>(Identifier.of(DragonRealmMod.MOD_ID, "use_ability"));
        public static final PacketCodec<RegistryByteBuf, UsePayload> CODEC = PacketCodecs.VAR_INT.<RegistryByteBuf>cast().xmap(UsePayload::new, UsePayload::slot);
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    /** Servidor → cliente: clase y ticks que le quedan a cada habilidad. */
    public record SyncPayload(int chosen, int cd0, int cd1, int cd2) implements CustomPayload {
        public static final Id<SyncPayload> ID = new Id<>(Identifier.of(DragonRealmMod.MOD_ID, "class_sync"));
        public static final PacketCodec<RegistryByteBuf, SyncPayload> CODEC = PacketCodec.tuple(PacketCodecs.VAR_INT, SyncPayload::chosen,
                PacketCodecs.VAR_INT, SyncPayload::cd0, PacketCodecs.VAR_INT, SyncPayload::cd1, PacketCodecs.VAR_INT, SyncPayload::cd2, SyncPayload::new);
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public static void sync(ServerPlayerEntity player) {
        if (player.networkHandler == null || !ServerPlayNetworking.canSend(player, SyncPayload.ID)) return;
        ServerPlayNetworking.send(player, new SyncPayload(get(player).ordinal(), remaining(player, 0), remaining(player, 1), remaining(player, 2)));
    }

    public static void init() {
        PayloadTypeRegistry.playC2S().register(ChoosePayload.ID, ChoosePayload.CODEC);
        PayloadTypeRegistry.playC2S().register(UsePayload.ID, UsePayload.CODEC);
        PayloadTypeRegistry.playS2C().register(SyncPayload.ID, SyncPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ChoosePayload.ID, (payload, context) -> {
            PlayerClass[] all = PlayerClass.values();
            if (payload.chosen() > 0 && payload.chosen() < all.length) choose(context.player(), all[payload.chosen()]);
        });
        ServerPlayNetworking.registerGlobalReceiver(UsePayload.ID, (payload, context) -> use(context.player(), payload.slot()));
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> server.execute(() -> sync(handler.player)));
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTicks() % 20 == 0) server.getPlayerManager().getPlayerList().forEach(Classes::applyPassive);
        });
    }
}
