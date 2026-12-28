package com.mimod.item.totem;

import net.minecraft.entity.EntityStatuses;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.Heightmap;

import java.util.List;

/** Tótem que, en la mano, te salva de morir como el de inmortalidad y además tiene su propio efecto. */
public class DeathTotemItem extends Item {
    public enum Kind { FLAME, VOID, STORM, LIFE, ECHO }

    private final Kind kind;

    public DeathTotemItem(Kind kind, Settings settings) {
        super(settings);
        this.kind = kind;
    }

    public Kind kind() {
        return kind;
    }

    /** Llamado antes del tótem vanilla. true = se usó y la criatura sobrevive. */
    public static boolean tryUse(LivingEntity entity, DamageSource source) {
        if (!(entity.getWorld() instanceof ServerWorld world)) return false;
        for (Hand hand : Hand.values()) {
            ItemStack stack = entity.getStackInHand(hand);
            if (!(stack.getItem() instanceof DeathTotemItem totem)) continue;
            // Como el vanilla, no salva de /kill ni del vacío... salvo el del vacío, que justo sirve para eso.
            boolean outOfWorld = source.isOf(DamageTypes.OUT_OF_WORLD);
            if (source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY) && !(outOfWorld && totem.kind == Kind.VOID)) return false;
            ItemStack used = stack.copyWithCount(1);
            stack.decrement(1);
            entity.setHealth(1.0F);
            entity.clearStatusEffects();
            entity.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 900, 1));
            entity.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 100, 1));
            totem.apply(entity, world, outOfWorld);
            world.sendEntityStatus(entity, EntityStatuses.USE_TOTEM_OF_UNDYING);
            if (entity instanceof ServerPlayerEntity player) Totems.showFloating(player, used);
            return true;
        }
        return false;
    }

    private void apply(LivingEntity entity, ServerWorld world, boolean outOfWorld) {
        switch (kind) {
            case FLAME -> {
                entity.addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 800, 0));
                for (LivingEntity e : enemies(entity, world, 6)) {
                    e.setOnFireFor(8);
                    e.damage(world.getDamageSources().inFire(), 4.0F);
                }
            }
            case VOID -> {
                entity.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 200, 0));
                if (outOfWorld || entity.getY() < world.getBottomY()) {
                    BlockPos spawn = world.getSpawnPos();
                    BlockPos top = world.getTopPosition(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, spawn);
                    entity.fallDistance = 0;
                    entity.requestTeleport(top.getX() + 0.5, Math.max(top.getY(), world.getBottomY() + 1), top.getZ() + 0.5);
                } else {
                    // Escapa como con una fruta coral: hasta 16 bloques.
                    for (int i = 0; i < 16; i++) {
                        double x = entity.getX() + (entity.getRandom().nextDouble() - 0.5) * 32;
                        double z = entity.getZ() + (entity.getRandom().nextDouble() - 0.5) * 32;
                        double y = entity.getY() + entity.getRandom().nextInt(16) - 8;
                        if (entity.teleport(x, y, z, true)) break;
                    }
                }
            }
            case STORM -> {
                entity.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 200, 1));
                for (LivingEntity e : enemies(entity, world, 10).stream().limit(5).toList()) {
                    LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(world);
                    if (bolt == null) continue;
                    bolt.setCosmetic(true);
                    bolt.refreshPositionAfterTeleport(e.getPos());
                    world.spawnEntity(bolt);
                    e.damage(world.getDamageSources().lightningBolt(), 10.0F);
                    e.setOnFireFor(4);
                }
            }
            case LIFE -> {
                entity.setHealth(Math.min(entity.getMaxHealth(), 10.0F));
                entity.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 400, 2));
                entity.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 600, 3));
            }
            case ECHO -> {
                entity.addStatusEffect(new StatusEffectInstance(StatusEffects.INVISIBILITY, 300, 0));
                for (LivingEntity e : enemies(entity, world, 12)) {
                    e.addStatusEffect(new StatusEffectInstance(StatusEffects.DARKNESS, 200, 0));
                    e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 200, 1));
                    e.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 200, 0));
                }
            }
        }
    }

    private static List<LivingEntity> enemies(LivingEntity owner, ServerWorld world, double radius) {
        return world.getEntitiesByClass(LivingEntity.class, new Box(owner.getBlockPos()).expand(radius),
                e -> e != owner && e.isAlive() && (e instanceof Monster || (owner instanceof PlayerEntity && e.getAttacker() == owner)));
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(Text.translatable("tooltip.mimod.death_totem").formatted(Formatting.GRAY));
        tooltip.add(Text.translatable("tooltip.mimod.totem." + kind.name().toLowerCase()).formatted(Formatting.BLUE));
    }
}
