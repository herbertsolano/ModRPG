package com.mimod.item;

import com.mimod.DragonRealmMod;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.component.type.AttributeModifierSlot;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SwordItem;
import net.minecraft.item.ToolMaterial;
import net.minecraft.item.ToolMaterials;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

/**
 * Armas nuevas de cada material (hierro, oro, diamante, netherita, umbrita, draconita, resonita, leviatán, jade, ópalo y granate):
 * daga (rápida, doble daño por la espalda), lanza (+1,5 de alcance) y guadaña (golpea también a los de alrededor).
 */
public final class OreWeapons {
    private OreWeapons() {}

    public enum Kind { DAGGER, SPEAR, SCYTHE }

    /** Material del objeto → (id, material de fabricación). */
    public static final Map<String, ToolMaterial> MATERIALS = new LinkedHashMap<>();
    public static final Map<Kind, List<Item>> ITEMS = new LinkedHashMap<>();

    static {
        MATERIALS.put("iron", ToolMaterials.IRON);
        MATERIALS.put("golden", ToolMaterials.GOLD);
        MATERIALS.put("diamond", ToolMaterials.DIAMOND);
        MATERIALS.put("netherite", ToolMaterials.NETHERITE);
        MATERIALS.put("umbrite", ModToolMaterials.UMBRITE);
        MATERIALS.put("draconite", ModToolMaterials.DRACONITE);
        MATERIALS.put("resonite", ModToolMaterials.RESONITE);
        MATERIALS.put("leviathan", ModToolMaterials.LEVIATHAN);
        MATERIALS.put("jade", ModToolMaterials.JADE);
        MATERIALS.put("opal", ModToolMaterials.OPAL);
        MATERIALS.put("garnet", ModToolMaterials.GARNET);
        for (Kind kind : Kind.values()) {
            List<Item> list = new ArrayList<>();
            MATERIALS.forEach((name, material) -> {
                Item.Settings settings = new Item.Settings();
                if (name.equals("netherite") || name.equals("draconite") || name.equals("resonite")) settings.fireproof();
                Item item = switch (kind) {
                    case DAGGER -> new Dagger(material, settings.attributeModifiers(SwordItem.createAttributeModifiers(material, 1, -1.6F)));
                    case SPEAR -> new SwordItem(material, settings.attributeModifiers(SwordItem.createAttributeModifiers(material, 2, -2.8F)
                            .with(EntityAttributes.PLAYER_ENTITY_INTERACTION_RANGE, new EntityAttributeModifier(
                                    Identifier.of(DragonRealmMod.MOD_ID, "spear_reach"), 1.5, EntityAttributeModifier.Operation.ADD_VALUE),
                                    AttributeModifierSlot.MAINHAND)));
                    case SCYTHE -> new Scythe(material, settings.attributeModifiers(SwordItem.createAttributeModifiers(material, 4, -3.0F)));
                };
                list.add(Registry.register(Registries.ITEM, Identifier.of(DragonRealmMod.MOD_ID, name + "_" + kind.name().toLowerCase()), item));
            });
            ITEMS.put(kind, list);
        }
    }

    public static void init() {}

    /** Clave de la descripción del arma, o null. */
    public static String tooltip(Item item) {
        for (var entry : ITEMS.entrySet()) {
            if (entry.getValue().contains(item)) return "tooltip.mimod." + entry.getKey().name().toLowerCase();
        }
        return null;
    }

    /** True si {@code attacker} está detrás de {@code target} (a su espalda). */
    public static boolean behind(Entity attacker, LivingEntity target) {
        Vec3d facing = Vec3d.fromPolar(0, target.bodyYaw);
        Vec3d toAttacker = attacker.getPos().subtract(target.getPos()).multiply(1, 0, 1).normalize();
        return facing.dotProduct(toAttacker) < -0.3;
    }

    public static class Dagger extends SwordItem {
        public Dagger(ToolMaterial material, Settings settings) {
            super(material, settings);
        }

        @Override
        public float getBonusAttackDamage(Entity target, float baseAttackDamage, DamageSource source) {
            if (target instanceof LivingEntity living && source.getAttacker() != null && behind(source.getAttacker(), living)) {
                if (target.getWorld() instanceof ServerWorld world) {
                    world.spawnParticles(ParticleTypes.CRIT, target.getX(), target.getBodyY(0.5), target.getZ(), 12, 0.3, 0.3, 0.3, 0.2);
                }
                return baseAttackDamage;
            }
            return 0;
        }
    }

    public static class Scythe extends SwordItem {
        public Scythe(ToolMaterial material, Settings settings) {
            super(material, settings);
        }

        @Override
        public boolean postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
            if (attacker.getWorld() instanceof ServerWorld world) reap(world, target, attacker);
            return super.postHit(stack, target, attacker);
        }

        /** La mitad del daño a los enemigos a 2,5 bloques del golpeado (no a jugadores ni mascotas). Devuelve cuántos. */
        public static int reap(ServerWorld world, LivingEntity target, LivingEntity attacker) {
            float damage = (float) attacker.getAttributeValue(EntityAttributes.GENERIC_ATTACK_DAMAGE) * 0.5F;
            DamageSource source = attacker instanceof PlayerEntity player ? world.getDamageSources().playerAttack(player) : world.getDamageSources().mobAttack(attacker);
            List<LivingEntity> hit = world.getEntitiesByClass(LivingEntity.class, target.getBoundingBox().expand(2.5), e -> e != target && e != attacker
                    && e.isAlive() && !(e instanceof PlayerEntity) && !(e instanceof ArmorStandEntity) && !(e instanceof TameableEntity t && t.isTamed()));
            hit.forEach(e -> e.damage(source, damage));
            world.spawnParticles(ParticleTypes.SWEEP_ATTACK, target.getX(), target.getBodyY(0.5), target.getZ(), 3, 1.0, 0.2, 1.0, 0);
            world.playSound(null, target.getBlockPos(), SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, attacker.getSoundCategory(), 1F, 0.8F);
            return hit.size();
        }
    }
}
