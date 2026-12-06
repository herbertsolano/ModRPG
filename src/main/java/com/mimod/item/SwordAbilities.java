package com.mimod.item;

import net.fabricmc.fabric.api.event.player.UseItemCallback;
import com.mimod.DragonRealmMod;
import com.mojang.serialization.Codec;
import net.minecraft.component.ComponentType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.random.Random;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.SmallFireballEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.AxeItem;
import net.minecraft.item.RangedWeaponItem;
import net.minecraft.item.SwordItem;
import net.minecraft.item.ToolItem;
import net.minecraft.item.TridentItem;
import net.minecraft.item.ToolMaterial;
import net.minecraft.item.ToolMaterials;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

import java.util.List;
import java.util.Map;

/**
 * Habilidad de clic derecho de las espadas y hachas (Mayúsculas + clic derecho en tridentes, arcos y ballestas), con categoría de E a SS. Al fabricar se tira una al azar (mejor material y más
 * rareza = categorías más altas); sin tirada vale la del material. El enfriamiento baja con la rareza.
 */
public final class SwordAbilities {
    private SwordAbilities() {}

    /** Categoría de una habilidad, de la más floja (E) a la más fuerte (SS). */
    public enum Grade {
        E(Formatting.GRAY, 40), D(Formatting.WHITE, 25), C(Formatting.GREEN, 17), B(Formatting.AQUA, 10),
        A(Formatting.LIGHT_PURPLE, 5), S(Formatting.GOLD, 2), SS(Formatting.RED, 1);

        public final Formatting color;
        /** Peso base al tirar la categoría (espada de madera común). */
        public final int weight;

        Grade(Formatting color, int weight) {
            this.color = color;
            this.weight = weight;
        }

        public Text label() {
            return Text.literal("[" + name() + "]").formatted(color, Formatting.BOLD);
        }
    }

    public enum Ability {
        DASH(Grade.E, 100), LEAP(Grade.E, 120), GUARD(Grade.E, 300),
        WHIRL(Grade.D, 160), MEND(Grade.D, 400), VENOM(Grade.D, 200),
        FRENZY(Grade.C, 400), CROSS_CUT(Grade.C, 200), FROST(Grade.C, 220),
        INFERNO(Grade.B, 240), VOID_STEP(Grade.B, 160), THUNDER(Grade.B, 300),
        WITHER_WAVE(Grade.A, 240), VAMPIRE(Grade.A, 300), GRAVITY(Grade.A, 260),
        DRAGON_BREATH(Grade.S, 300), METEOR(Grade.S, 360), BLADE_STORM(Grade.S, 400),
        SONIC_BOOM(Grade.SS, 320), JUDGMENT(Grade.SS, 500), TIME_STOP(Grade.SS, 600);

        public final Grade grade;
        public final int baseCooldown;

        Ability(Grade grade, int baseCooldown) {
            this.grade = grade;
            this.baseCooldown = baseCooldown;
        }

        public Text title() {
            return Text.translatable("ability.mimod." + name().toLowerCase());
        }

        /** «[A] Torbellino». */
        public Text label() {
            return Text.empty().append(grade.label()).append(" ").append(title().copy().formatted(Formatting.GOLD));
        }
    }

    /** Habilidad tirada al fabricar. Sin él (botín, creativo, espadas antiguas) vale la del material. */
    public static final ComponentType<String> COMPONENT = Registry.register(Registries.DATA_COMPONENT_TYPE,
            Identifier.of(DragonRealmMod.MOD_ID, "sword_ability"),
            ComponentType.<String>builder().codec(Codec.STRING).packetCodec(PacketCodecs.STRING).build());

    private static final Map<ToolMaterial, Ability> BY_MATERIAL = Map.of(
            ToolMaterials.WOOD, Ability.DASH, ToolMaterials.STONE, Ability.DASH, ToolMaterials.IRON, Ability.WHIRL,
            ToolMaterials.GOLD, Ability.FRENZY, ToolMaterials.DIAMOND, Ability.CROSS_CUT, ToolMaterials.NETHERITE, Ability.INFERNO,
            ModToolMaterials.VOID, Ability.VOID_STEP, ModToolMaterials.WITHER, Ability.WITHER_WAVE,
            ModToolMaterials.DRAGON, Ability.DRAGON_BREATH, ModToolMaterials.WARDEN, Ability.SONIC_BOOM);

    /** Habilidad por defecto del arma; null si no admite habilidad (espadas, hachas, tridentes, arcos y ballestas). */
    public static Ability of(Item item) {
        if (item instanceof SwordItem || item instanceof AxeItem) {
            return BY_MATERIAL.getOrDefault(((ToolItem) item).getMaterial(), Ability.DASH);
        }
        if (item instanceof TridentItem) return Ability.THUNDER;
        if (item instanceof RangedWeaponItem) return Ability.FROST;
        return null;
    }

    /** Tridentes, arcos y ballestas ya usan el clic derecho: su habilidad va con Mayúsculas + clic derecho. */
    public static boolean needsSneak(Item item) {
        return item instanceof TridentItem || item instanceof RangedWeaponItem;
    }

    /** La habilidad tirada al fabricar o, si no hay, la del material. */
    public static Ability of(ItemStack stack) {
        Ability fallback = of(stack.getItem());
        String name = stack.get(COMPONENT);
        if (fallback == null || name == null) return fallback;
        try {
            return Ability.valueOf(name);
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }

    public static void set(ItemStack stack, Ability ability) {
        stack.set(COMPONENT, ability.name());
    }

    public static int cooldownTicks(ItemStack stack) {
        Ability ability = of(stack);
        return ability == null ? 0 : Math.round(ability.baseCooldown * CraftRarity.of(stack).cooldownMultiplier);
    }

    /** 0 madera/piedra, 1 hierro/oro, 2 diamante, 3 netherita, 4 materiales del mod. */
    private static int materialTier(Item item) {
        if (item instanceof TridentItem) return 3;
        if (!(item instanceof ToolItem tool)) return 1;
        ToolMaterial m = tool.getMaterial();
        if (m == ToolMaterials.WOOD || m == ToolMaterials.STONE) return 0;
        if (m == ToolMaterials.IRON || m == ToolMaterials.GOLD) return 1;
        if (m == ToolMaterials.DIAMOND) return 2;
        if (m == ToolMaterials.NETHERITE) return 3;
        return 4;
    }

    /** Peso de cada categoría: mejor material y más rareza hacen más probables las altas. */
    public static double gradeWeight(Grade grade, int materialTier, CraftRarity rarity) {
        double score = materialTier + rarity.ordinal();
        return grade.weight * Math.pow(1 + 0.5 * score, grade.ordinal() / 2.0);
    }

    public static Grade rollGrade(int materialTier, CraftRarity rarity, Random random) {
        double total = 0;
        for (Grade g : Grade.values()) total += gradeWeight(g, materialTier, rarity);
        double r = random.nextDouble() * total;
        for (Grade g : Grade.values()) {
            if ((r -= gradeWeight(g, materialTier, rarity)) < 0) return g;
        }
        return Grade.E;
    }

    /** Tira una habilidad al azar; con {@code keepBetter} no baja de la categoría que ya tenga (refinado). */
    public static void roll(ItemStack stack, Random random, boolean keepBetter) {
        Ability current = of(stack);
        if (current == null) return;
        Grade grade = rollGrade(materialTier(stack.getItem()), CraftRarity.of(stack), random);
        List<Ability> options = java.util.Arrays.stream(Ability.values()).filter(a -> a.grade == grade).toList();
        Ability rolled = options.get(random.nextInt(options.size()));
        if (!keepBetter || rolled.grade.ordinal() >= current.grade.ordinal()) set(stack, rolled);
    }

    static void register() {
        UseItemCallback.EVENT.register((player, world, hand) -> {
            ItemStack stack = player.getStackInHand(hand);
            if (hand != Hand.MAIN_HAND || player.isSpectator() || of(stack) == null || !CraftRarity.hasAbility(stack)
                    || needsSneak(stack.getItem()) && !player.isSneaking()) {
                return TypedActionResult.pass(stack);
            }
            if (player.getItemCooldownManager().isCoolingDown(stack.getItem())) return TypedActionResult.fail(stack);
            if (world instanceof ServerWorld server) activate(server, player, stack);
            return TypedActionResult.success(stack, world.isClient);
        });
    }

    /** Lanza la habilidad y pone el enfriamiento. Público para los tests. */
    public static void activate(ServerWorld world, PlayerEntity player, ItemStack stack) {
        Ability ability = of(stack);
        if (ability == null) return;
        float damage = (float) player.getAttributeValue(EntityAttributes.GENERIC_ATTACK_DAMAGE);
        Vec3d look = player.getRotationVec(1.0F);
        switch (ability) {
            case DASH -> {
                player.setVelocity(look.x * 1.6, 0.3, look.z * 1.6);
                player.velocityModified = true;
                effects(world, player, ParticleTypes.CLOUD, SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP);
            }
            case WHIRL -> {
                for (LivingEntity e : targets(world, player, 3.5)) e.damage(world.getDamageSources().playerAttack(player), damage * 0.75F);
                effects(world, player, ParticleTypes.SWEEP_ATTACK, SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP);
            }
            case FRENZY -> {
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 160, 1));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.HASTE, 160, 1));
                effects(world, player, ParticleTypes.WAX_ON, SoundEvents.ENTITY_PLAYER_LEVELUP);
            }
            case CROSS_CUT -> {
                for (LivingEntity e : targets(world, player, 5)) {
                    Vec3d to = e.getPos().subtract(player.getPos()).normalize();
                    if (to.dotProduct(look) < 0.5) continue;
                    e.damage(world.getDamageSources().playerAttack(player), damage);
                    e.takeKnockback(1.2, -look.x, -look.z);
                }
                effects(world, player, ParticleTypes.CRIT, SoundEvents.ENTITY_PLAYER_ATTACK_STRONG);
            }
            case INFERNO -> {
                for (LivingEntity e : targets(world, player, 4)) {
                    e.setOnFireFor(5);
                    e.damage(world.getDamageSources().playerAttack(player), damage * 0.5F);
                }
                effects(world, player, ParticleTypes.FLAME, SoundEvents.ITEM_FIRECHARGE_USE);
            }
            case VOID_STEP -> {
                Vec3d eye = player.getEyePos();
                var hit = world.raycast(new RaycastContext(eye, eye.add(look.multiply(8)), RaycastContext.ShapeType.COLLIDER,
                        RaycastContext.FluidHandling.NONE, player));
                Vec3d dest = hit.getType() == HitResult.Type.MISS ? hit.getPos() : hit.getPos().subtract(look.multiply(0.8));
                effects(world, player, ParticleTypes.PORTAL, SoundEvents.ENTITY_ENDERMAN_TELEPORT);
                player.requestTeleport(dest.x, dest.y - player.getStandingEyeHeight() + 0.2, dest.z);
                player.fallDistance = 0;
                effects(world, player, ParticleTypes.REVERSE_PORTAL, SoundEvents.ENTITY_ENDERMAN_TELEPORT);
            }
            case WITHER_WAVE -> {
                for (LivingEntity e : targets(world, player, 6)) {
                    e.addStatusEffect(new StatusEffectInstance(StatusEffects.WITHER, 100, 1), player);
                    e.damage(world.getDamageSources().playerAttack(player), damage * 0.5F);
                }
                effects(world, player, ParticleTypes.SMOKE, SoundEvents.ENTITY_WITHER_SHOOT);
            }
            case DRAGON_BREATH -> {
                for (int i = -2; i <= 2; i++) {
                    Vec3d dir = look.rotateY(i * 0.15F);
                    SmallFireballEntity ball = new SmallFireballEntity(world, player, dir);
                    ball.setPosition(player.getEyePos().add(dir));
                    world.spawnEntity(ball);
                }
                effects(world, player, ParticleTypes.DRAGON_BREATH, SoundEvents.ENTITY_ENDER_DRAGON_SHOOT);
            }
            case LEAP -> {
                player.setVelocity(look.x * 0.6, 1.1, look.z * 0.6);
                player.velocityModified = true;
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 60, 0));
                effects(world, player, ParticleTypes.CLOUD, SoundEvents.ENTITY_GOAT_LONG_JUMP);
            }
            case GUARD -> {
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 100, 0));
                effects(world, player, ParticleTypes.ENCHANTED_HIT, SoundEvents.ITEM_SHIELD_BLOCK);
            }
            case MEND -> {
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 100, 1));
                effects(world, player, ParticleTypes.HEART, SoundEvents.ENTITY_PLAYER_LEVELUP);
            }
            case VENOM -> {
                for (LivingEntity e : targets(world, player, 4)) {
                    e.addStatusEffect(new StatusEffectInstance(StatusEffects.POISON, 100, 1), player);
                    e.damage(world.getDamageSources().playerAttack(player), damage * 0.4F);
                }
                effects(world, player, ParticleTypes.ITEM_SLIME, SoundEvents.ENTITY_SPIDER_AMBIENT);
            }
            case FROST -> {
                for (LivingEntity e : targets(world, player, 5)) {
                    e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 100, 2), player);
                    e.setFrozenTicks(e.getMinFreezeDamageTicks() + 100);
                    e.damage(world.getDamageSources().playerAttack(player), damage * 0.5F);
                }
                effects(world, player, ParticleTypes.SNOWFLAKE, SoundEvents.BLOCK_POWDER_SNOW_PLACE);
            }
            case THUNDER -> {
                targets(world, player, 12).stream().min(java.util.Comparator.comparingDouble(e -> e.squaredDistanceTo(player)))
                        .ifPresent(e -> strike(world, player, e, damage * 1.5F));
                world.playSound(null, player.getBlockPos(), SoundEvents.ITEM_TRIDENT_THUNDER.value(), SoundCategory.PLAYERS, 0.8F, 1.0F);
            }
            case VAMPIRE -> {
                float dealt = 0;
                for (LivingEntity e : targets(world, player, 5)) {
                    if (e.damage(world.getDamageSources().playerAttack(player), damage * 0.75F)) dealt += damage * 0.75F;
                }
                player.heal(Math.min(10, dealt * 0.5F));
                effects(world, player, ParticleTypes.DAMAGE_INDICATOR, SoundEvents.ENTITY_PHANTOM_BITE);
            }
            case GRAVITY -> {
                for (LivingEntity e : targets(world, player, 10)) {
                    Vec3d pull = player.getPos().subtract(e.getPos()).normalize().multiply(1.4);
                    e.setVelocity(pull.x, 0.4, pull.z);
                    e.velocityModified = true;
                    e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 60, 1), player);
                    e.damage(world.getDamageSources().playerAttack(player), damage * 0.5F);
                }
                effects(world, player, ParticleTypes.REVERSE_PORTAL, SoundEvents.BLOCK_RESPAWN_ANCHOR_DEPLETE.value());
            }
            case METEOR -> {
                Vec3d eye = player.getEyePos();
                Vec3d at = world.raycast(new RaycastContext(eye, eye.add(look.multiply(24)), RaycastContext.ShapeType.COLLIDER,
                        RaycastContext.FluidHandling.NONE, player)).getPos();
                for (LivingEntity e : targets(world, player, 30)) {
                    if (e.squaredDistanceTo(at) > 16) continue;
                    e.damage(world.getDamageSources().playerAttack(player), damage * 2);
                    e.setOnFireFor(3);
                    e.addVelocity(0, 0.6, 0);
                    e.velocityModified = true;
                }
                world.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y, at.z, 1, 0, 0, 0, 0);
                world.spawnParticles(ParticleTypes.LAVA, at.x, at.y, at.z, 20, 1.5, 0.5, 1.5, 0.1);
                world.playSound(null, at.x, at.y, at.z, SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.PLAYERS, 1.0F, 0.8F);
            }
            case BLADE_STORM -> {
                for (LivingEntity e : targets(world, player, 6)) e.damage(world.getDamageSources().playerAttack(player), damage * 1.25F);
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 200, 1));
                effects(world, player, ParticleTypes.SWEEP_ATTACK, SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP);
            }
            case JUDGMENT -> {
                targets(world, player, 14).stream().limit(5).forEach(e -> strike(world, player, e, damage * 2));
                world.playSound(null, player.getBlockPos(), SoundEvents.ITEM_TRIDENT_THUNDER.value(), SoundCategory.PLAYERS, 1.0F, 0.8F);
            }
            case TIME_STOP -> {
                for (LivingEntity e : targets(world, player, 12)) {
                    e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 100, 6), player);
                    e.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 100, 1), player);
                    e.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, 100, 0), player);
                }
                effects(world, player, ParticleTypes.END_ROD, SoundEvents.BLOCK_BELL_RESONATE);
            }
            case SONIC_BOOM -> {
                Vec3d start = player.getEyePos();
                for (int i = 1; i <= 15; i++) {
                    Vec3d p = start.add(look.multiply(i));
                    world.spawnParticles(ParticleTypes.SONIC_BOOM, p.x, p.y, p.z, 1, 0, 0, 0, 0);
                }
                Box line = new Box(start, start.add(look.multiply(15))).expand(1.0);
                for (LivingEntity e : targets(world, player, 16)) {
                    if (!line.intersects(e.getBoundingBox())) continue;
                    Vec3d to = e.getBoundingBox().getCenter().subtract(start);
                    if (to.dotProduct(look) <= 0 || to.subtract(look.multiply(to.dotProduct(look))).length() > 1.5) continue;
                    e.damage(world.getDamageSources().sonicBoom(player), damage);
                }
                world.playSound(null, player.getBlockPos(), SoundEvents.ENTITY_WARDEN_SONIC_BOOM, SoundCategory.PLAYERS, 1.0F, 1.0F);
            }
        }
        player.getItemCooldownManager().set(stack.getItem(), Math.round(cooldownTicks(stack) * com.mimod.rpg.Skills.cooldownMultiplier(player)));
        if (player instanceof net.minecraft.server.network.ServerPlayerEntity server) com.mimod.rpg.Skills.add(server, com.mimod.rpg.Skills.Line.MAGIC, 5);
        player.sendMessage(ability.label(), true);
    }

    private static List<LivingEntity> targets(ServerWorld world, PlayerEntity player, double radius) {
        return world.getEntitiesByClass(LivingEntity.class, player.getBoundingBox().expand(radius),
                e -> e != player && e.isAlive() && !(e instanceof PlayerEntity) && !e.isTeammate(player)
                        && !(e instanceof TameableEntity pet && pet.isOwner(player)) && e.squaredDistanceTo(player) <= radius * radius);
    }

    /** Rayo solo visual (no quema al jugador ni el suelo) con el daño aplicado aparte. */
    private static void strike(ServerWorld world, PlayerEntity player, LivingEntity target, float damage) {
        LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(world);
        if (bolt != null) {
            bolt.refreshPositionAfterTeleport(target.getPos());
            bolt.setCosmetic(true);
            world.spawnEntity(bolt);
        }
        target.damage(world.getDamageSources().playerAttack(player), damage);
        target.setOnFireFor(4);
    }

    private static void effects(ServerWorld world, Entity player, ParticleEffect particle, SoundEvent sound) {
        world.spawnParticles(particle, player.getX(), player.getBodyY(0.5), player.getZ(), 20, 1.0, 0.5, 1.0, 0.05);
        world.playSound(null, player.getBlockPos(), sound, SoundCategory.PLAYERS, 1.0F, 1.0F);
    }
}
