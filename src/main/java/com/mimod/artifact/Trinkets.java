package com.mimod.artifact;

import com.mimod.DragonRealmMod;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** Baratijas (idea de Artifacts): artefactos con un poder propio, además de su vida. */
public final class Trinkets {
    /** Poder: atributo, efecto o reacción a un golpe. */
    public enum Power {
        STRENGTH, SWIFT, STEP, DIGGING, STEADFAST, LUCK, SHRINK, REACH,
        NIGHT_VISION, WATER_BREATHING, DOLPHIN, HERO, SEA_LUCK, FEATHER, SHADOW,
        NO_WITHER, ANTIDOTE, LEECH, EMBER, THORNS, SPARK, PANIC, HOLY, MAGMA, MAGNET, RATION, RETURN
    }

    public record Spec(String id, ArtifactSlot slot, Power power, int health, Rarity rarity) {}

    public static final List<Spec> SPECS = List.of(
            new Spec("power_gauntlet", ArtifactSlot.RING, Power.STRENGTH, 1, Rarity.RARE),
            new Spec("swift_anklet", ArtifactSlot.BELT, Power.SWIFT, 1, Rarity.UNCOMMON),
            new Spec("climber_belt", ArtifactSlot.BELT, Power.STEP, 1, Rarity.UNCOMMON),
            new Spec("miner_claws", ArtifactSlot.RING, Power.DIGGING, 1, Rarity.UNCOMMON),
            new Spec("anchor_belt", ArtifactSlot.BELT, Power.STEADFAST, 2, Rarity.UNCOMMON),
            new Spec("clover_scarf", ArtifactSlot.NECKLACE, Power.LUCK, 1, Rarity.RARE),
            new Spec("pebble_charm", ArtifactSlot.CHARM, Power.SHRINK, 1, Rarity.RARE),
            new Spec("long_arm_ring", ArtifactSlot.RING, Power.REACH, 1, Rarity.RARE),
            new Spec("owl_monocle", ArtifactSlot.CHARM, Power.NIGHT_VISION, 1, Rarity.UNCOMMON),
            new Spec("diving_mask", ArtifactSlot.CHARM, Power.WATER_BREATHING, 1, Rarity.UNCOMMON),
            new Spec("fin_belt", ArtifactSlot.BELT, Power.DOLPHIN, 1, Rarity.UNCOMMON),
            new Spec("hero_badge", ArtifactSlot.NECKLACE, Power.HERO, 1, Rarity.RARE),
            new Spec("angler_charm", ArtifactSlot.CHARM, Power.SEA_LUCK, 1, Rarity.UNCOMMON),
            new Spec("feather_charm", ArtifactSlot.CHARM, Power.FEATHER, 1, Rarity.UNCOMMON),
            new Spec("shadow_scarf", ArtifactSlot.NECKLACE, Power.SHADOW, 1, Rarity.RARE),
            new Spec("bone_bracelet", ArtifactSlot.RING, Power.NO_WITHER, 2, Rarity.RARE),
            new Spec("antidote_amulet", ArtifactSlot.NECKLACE, Power.ANTIDOTE, 2, Rarity.UNCOMMON),
            new Spec("leech_ring", ArtifactSlot.RING, Power.LEECH, 1, Rarity.RARE),
            new Spec("ember_gauntlet", ArtifactSlot.RING, Power.EMBER, 1, Rarity.UNCOMMON),
            new Spec("thorn_amulet", ArtifactSlot.NECKLACE, Power.THORNS, 2, Rarity.UNCOMMON),
            new Spec("spark_amulet", ArtifactSlot.NECKLACE, Power.SPARK, 1, Rarity.RARE),
            new Spec("panic_locket", ArtifactSlot.NECKLACE, Power.PANIC, 1, Rarity.UNCOMMON),
            new Spec("holy_cross", ArtifactSlot.NECKLACE, Power.HOLY, 2, Rarity.RARE),
            new Spec("magma_skull", ArtifactSlot.CHARM, Power.MAGMA, 2, Rarity.RARE),
            new Spec("magnet_charm", ArtifactSlot.CHARM, Power.MAGNET, 1, Rarity.UNCOMMON),
            new Spec("endless_ration", ArtifactSlot.BELT, Power.RATION, 1, Rarity.RARE),
            new Spec("return_totem", ArtifactSlot.CHARM, Power.RETURN, 2, Rarity.EPIC));

    public static final List<TrinketItem> ITEMS = new ArrayList<>();

    static {
        for (Spec spec : SPECS)
            ITEMS.add(Registry.register(Registries.ITEM, Identifier.of(DragonRealmMod.MOD_ID, spec.id()),
                    new TrinketItem(spec, new Item.Settings().rarity(spec.rarity()))));
    }

    private Trinkets() {}

    public static class TrinketItem extends ArtifactItem {
        public final Spec spec;

        public TrinketItem(Spec spec, Settings settings) {
            super(spec.slot(), spec.health(), settings);
            this.spec = spec;
        }

        @Override
        public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
            super.appendTooltip(stack, context, tooltip, type);
            tooltip.add(Text.translatable("trinket.mimod." + spec.power().name().toLowerCase()).formatted(Formatting.AQUA));
        }
    }

    /** Poder de cada baratija puesta (el multiplicador de rareza y nivel, {@link ArtifactItem#power}; la más fuerte si se repite). */
    public static java.util.Map<Power, Float> strengths(PlayerEntity player) {
        java.util.Map<Power, Float> map = new java.util.EnumMap<>(Power.class);
        if (!player.hasAttached(Artifacts.INVENTORY)) return map;
        ArtifactInventory inventory = Artifacts.inventory(player);
        for (int i = 0; i < inventory.size(); i++) {
            ItemStack stack = inventory.getStack(i);
            if (stack.getItem() instanceof TrinketItem t) map.merge(t.spec.power(), ArtifactItem.power(stack), Math::max);
        }
        return map;
    }

    /** Poderes de las baratijas que lleva puestas. */
    public static Set<Power> powers(PlayerEntity player) {
        Set<Power> set = EnumSet.noneOf(Power.class);
        set.addAll(strengths(player).keySet());
        return set;
    }

    public static boolean has(PlayerEntity player, Power power) {
        return powers(player).contains(power);
    }

    /** scales = el valor crece con la rareza y el nivel de la baratija. */
    record Attr(Power power, RegistryEntry<EntityAttribute> attribute, double value, EntityAttributeModifier.Operation op, boolean scales) {
        Attr(Power power, RegistryEntry<EntityAttribute> attribute, double value, EntityAttributeModifier.Operation op) {
            this(power, attribute, value, op, true);
        }
    }

    static final List<Attr> ATTRIBUTES = List.of(
            new Attr(Power.STRENGTH, EntityAttributes.GENERIC_ATTACK_DAMAGE, 3, EntityAttributeModifier.Operation.ADD_VALUE),
            new Attr(Power.SWIFT, EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.2, EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE),
            new Attr(Power.STEP, EntityAttributes.GENERIC_STEP_HEIGHT, 0.5, EntityAttributeModifier.Operation.ADD_VALUE),
            new Attr(Power.DIGGING, EntityAttributes.PLAYER_BLOCK_BREAK_SPEED, 0.4, EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE),
            new Attr(Power.STEADFAST, EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 1, EntityAttributeModifier.Operation.ADD_VALUE, false),
            new Attr(Power.LUCK, EntityAttributes.GENERIC_LUCK, 2, EntityAttributeModifier.Operation.ADD_VALUE),
            new Attr(Power.SHRINK, EntityAttributes.GENERIC_SCALE, -0.5, EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, false),
            new Attr(Power.REACH, EntityAttributes.PLAYER_ENTITY_INTERACTION_RANGE, 1.5, EntityAttributeModifier.Operation.ADD_VALUE),
            new Attr(Power.REACH, EntityAttributes.PLAYER_BLOCK_INTERACTION_RANGE, 1.5, EntityAttributeModifier.Operation.ADD_VALUE));

    static Identifier modifierId(Attr a) {
        return Identifier.of(DragonRealmMod.MOD_ID, "trinket_" + a.power().name().toLowerCase());
    }

    static void effect(PlayerEntity player, RegistryEntry<StatusEffect> effect, int amplifier) {
        player.addStatusEffect(new StatusEffectInstance(effect, 260, amplifier, true, false, true));
    }

    /** Aplica atributos y efectos (cada 10 ticks). */
    public static void apply(PlayerEntity player) {
        java.util.Map<Power, Float> strengths = strengths(player);
        Set<Power> powers = strengths.keySet();
        for (Attr a : ATTRIBUTES) {
            EntityAttributeInstance instance = player.getAttributeInstance(a.attribute());
            if (instance == null) continue;
            Float strength = strengths.get(a.power());
            if (strength == null) {
                instance.removeModifier(modifierId(a));
                continue;
            }
            double value = a.scales() ? a.value() * strength : a.value();
            EntityAttributeModifier current = instance.getModifier(modifierId(a));
            if (current != null && current.value() == value) continue;
            instance.removeModifier(modifierId(a));
            instance.addTemporaryModifier(new EntityAttributeModifier(modifierId(a), value, a.op()));
        }
        if (powers.isEmpty()) return;
        if (powers.contains(Power.NIGHT_VISION)) effect(player, StatusEffects.NIGHT_VISION, 0);
        if (powers.contains(Power.WATER_BREATHING) && player.isSubmergedInWater()) effect(player, StatusEffects.WATER_BREATHING, 0);
        if (powers.contains(Power.DOLPHIN) && player.isTouchingWater()) effect(player, StatusEffects.DOLPHINS_GRACE, 0);
        if (powers.contains(Power.HERO)) effect(player, StatusEffects.HERO_OF_THE_VILLAGE, 0);
        if (powers.contains(Power.SEA_LUCK)) effect(player, StatusEffects.LUCK, 0);
        if (powers.contains(Power.FEATHER) && player.fallDistance > 3 && !player.isSneaking())
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 40, 0, true, false, true));
        if (powers.contains(Power.SHADOW) && player.isSneaking())
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.INVISIBILITY, 30, 0, true, false, true));
        if (powers.contains(Power.NO_WITHER)) player.removeStatusEffect(StatusEffects.WITHER);
        if (powers.contains(Power.ANTIDOTE)) {
            player.removeStatusEffect(StatusEffects.POISON);
            player.removeStatusEffect(StatusEffects.HUNGER);
        }
        if (powers.contains(Power.RATION) && player.getHungerManager().getFoodLevel() < 14 && player.age % 200 < 10)
            player.getHungerManager().add(4, 0.6F);
        if (powers.contains(Power.MAGNET) && player.getWorld() instanceof ServerWorld world && !player.isSneaking())
            for (ItemEntity item : world.getEntitiesByClass(ItemEntity.class, player.getBoundingBox().expand(7), e -> !e.cannotPickup())) {
                Vec3d pull = player.getPos().subtract(item.getPos()).normalize().multiply(0.45);
                item.setVelocity(pull);
            }
        if (powers.contains(Power.RETURN) && player instanceof ServerPlayerEntity sp && sp.getY() < sp.getWorld().getBottomY() - 8) returnHome(sp);
    }

    /** Tótem de regreso: al caer al vacío vuelve a su cama (o al inicio del mundo) y se gasta. */
    public static boolean returnHome(ServerPlayerEntity player) {
        ArtifactInventory inventory = Artifacts.inventory(player);
        for (int i = 0; i < inventory.size(); i++) {
            if (inventory.getStack(i).getItem() instanceof TrinketItem t && t.spec.power() == Power.RETURN) {
                inventory.setStack(i, ItemStack.EMPTY);
                ServerWorld world = player.getServer().getWorld(player.getSpawnPointDimension());
                if (world == null) world = player.getServer().getOverworld();
                BlockPos spawn = player.getSpawnPointPosition() != null ? player.getSpawnPointPosition() : world.getSpawnPos();
                player.fallDistance = 0;
                player.setVelocity(Vec3d.ZERO);
                player.teleport(world, spawn.getX() + 0.5, spawn.getY() + 1, spawn.getZ() + 0.5, player.getYaw(), player.getPitch());
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 100, 4));
                return true;
            }
        }
        return false;
    }

    /** Reacciones cuando el que lleva baratijas golpea ({@code attacker}) o recibe un golpe ({@code victim}). */
    public static void onHit(PlayerEntity attacker, LivingEntity target, float damage) {
        java.util.Map<Power, Float> powers = strengths(attacker);
        if (powers.containsKey(Power.LEECH)) attacker.heal(damage * 0.2F * powers.get(Power.LEECH));
        if (powers.containsKey(Power.EMBER)) target.setOnFireFor(4 * powers.get(Power.EMBER));
    }

    public static void onHurt(PlayerEntity victim, DamageSource source, float damage) {
        java.util.Map<Power, Float> strengths = strengths(victim);
        Set<Power> powers = strengths.keySet();
        if (powers.isEmpty()) return;
        if (source.getAttacker() instanceof LivingEntity attacker && attacker != victim) {
            if (powers.contains(Power.THORNS)) attacker.damage(victim.getDamageSources().thorns(victim), Math.max(1, damage * 0.3F * strengths.get(Power.THORNS)));
            if (powers.contains(Power.SPARK) && victim.getWorld() instanceof ServerWorld world && victim.getRandom().nextFloat() < 0.2F * strengths.get(Power.SPARK)) {
                LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(world);
                if (bolt != null) {
                    bolt.refreshPositionAfterTeleport(attacker.getPos());
                    bolt.setCosmetic(true);
                    world.spawnEntity(bolt);
                    attacker.damage(world.getDamageSources().lightningBolt(), 5);
                }
            }
        }
        if (powers.contains(Power.PANIC)) victim.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 100, strengths.get(Power.PANIC) >= 2 ? 2 : 1, true, false, true));
        if (powers.contains(Power.HOLY)) victim.timeUntilRegen = 40;
        if (powers.contains(Power.MAGMA) && source.isIn(DamageTypeTags.IS_FIRE))
            victim.addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 200, 0, true, false, true));
    }

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTicks() % 10 == 5) server.getPlayerManager().getPlayerList().forEach(Trinkets::apply);
        });
        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
            if (taken <= 0) return;
            if (source.getAttacker() instanceof PlayerEntity player && source.getSource() == player && entity != player) onHit(player, entity, taken);
            if (entity instanceof PlayerEntity player) onHurt(player, source, taken);
        });
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) ->
                !(entity instanceof ServerPlayerEntity player && source.isOf(net.minecraft.entity.damage.DamageTypes.OUT_OF_WORLD)
                        && has(player, Power.RETURN) && returnHome(player)));
    }
}
