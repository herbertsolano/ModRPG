package com.mimod.item;

import com.mimod.DragonRealmMod;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.WardenEntity;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;

import static com.mimod.DragonRealmMod.id;

/** Lo que hace el equipo del vacío, del Wither, del dragón y del Warden además de sus números. */
public final class SpecialGear {
    private SpecialGear() {}

    private static final TagKey<EntityType<?>> REALM_ENEMIES = TagKey.of(RegistryKeys.ENTITY_TYPE, id("realm_enemies"));

    private static boolean realmEnemy(Entity entity) {
        return entity.getType().isIn(REALM_ENEMIES)
                || entity instanceof EnderDragonEntity && entity.getWorld().getRegistryKey() == DragonRealmMod.DRAGON_REALM;
    }

    /**
     * Daño final, ya con armadura y encantamientos. En el golpe directo: espada del dragón +30 % a los enemigos del mod y la del Warden +15 % al Warden.
     * Por pieza puesta: la del vacío −10 % de los enemigos del mod y la del Warden −15 % del Warden.
     */
    public static float damage(LivingEntity target, DamageSource source, float amount) {
        if (amount <= 0 || !(source.getAttacker() instanceof LivingEntity attacker)) return amount;
        if (source.isDirect() && attacker.getMainHandStack().isOf(ModItems.DRAGON_SWORD) && target.getType().isIn(REALM_ENEMIES)) amount *= 1.3F;
        if (source.isDirect() && attacker.getMainHandStack().isOf(ModItems.WARDEN_SWORD) && target instanceof WardenEntity) amount *= 1.15F;
        if (realmEnemy(attacker)) amount *= 1 - 0.10F * ArmorSets.count(target, ModItems.VOID_ARMOR_MATERIAL);
        if (attacker instanceof WardenEntity) amount *= 1 - 0.15F * ArmorSets.count(target, ModItems.WARDEN_ARMOR_MATERIAL);
        return amount;
    }

    /** Las botas del Warden: ni vibraciones ni sonido de pasos. */
    public static boolean silentSteps(Entity entity) {
        return entity instanceof LivingEntity living && living.getEquippedStack(EquipmentSlot.FEET).isOf(ModItems.WARDEN_ARMOR.get(3));
    }

    static void init() {
        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseTaken, taken, blocked) -> {
            if (blocked || !(source.getAttacker() instanceof LivingEntity attacker) || attacker == entity) return;
            if (source.isDirect() && attacker.getMainHandStack().isOf(ModItems.WITHER_SWORD))
                entity.addStatusEffect(new StatusEffectInstance(StatusEffects.WITHER, 100, 1), attacker);
            int pieces = ArmorSets.count(entity, ModItems.WITHER_ARMOR_MATERIAL);
            if (pieces > 0) attacker.addStatusEffect(new StatusEffectInstance(StatusEffects.WITHER, 40, pieces == 4 ? 1 : 0), entity);
        });
    }
}
