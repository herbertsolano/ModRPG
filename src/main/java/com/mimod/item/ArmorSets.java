package com.mimod.item;

import com.mimod.adventure.LichKing;
import com.mimod.entity.ElementalDragons;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ArmorMaterial;
import net.minecraft.item.Item;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Cuenta piezas de armadura y da el bonus de set completo (las 4 piezas del mismo material del mod). */
public final class ArmorSets {
    private ArmorSets() {}

    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private record Bonus(RegistryEntry<StatusEffect> effect, int amplifier) {}

    public static final Map<RegistryEntry<ArmorMaterial>, List<Bonus>> BONUSES = new HashMap<>(Map.of(
            ModItems.VOID_ARMOR_MATERIAL, List.of(new Bonus(StatusEffects.SPEED, 0), new Bonus(StatusEffects.JUMP_BOOST, 0)),
            ModItems.WARDEN_ARMOR_MATERIAL, List.of(new Bonus(StatusEffects.NIGHT_VISION, 0)),
            ModItems.WITHER_ARMOR_MATERIAL, List.of(new Bonus(StatusEffects.STRENGTH, 0)),
            ModItems.UMBRITE_ARMOR_MATERIAL, List.of(new Bonus(StatusEffects.HASTE, 1)),
            ModItems.DRACONITE_ARMOR_MATERIAL, List.of(new Bonus(StatusEffects.FIRE_RESISTANCE, 0)),
            ModItems.RESONITE_ARMOR_MATERIAL, List.of(new Bonus(StatusEffects.RESISTANCE, 0)),
            ModItems.LEVIATHAN_ARMOR_MATERIAL, List.of(new Bonus(StatusEffects.WATER_BREATHING, 0), new Bonus(StatusEffects.CONDUIT_POWER, 0)),
            OverworldGems.Gem.JADE.armorMaterial, List.of(new Bonus(StatusEffects.REGENERATION, 0)),
            OverworldGems.Gem.OPAL.armorMaterial, List.of(new Bonus(StatusEffects.WATER_BREATHING, 0), new Bonus(StatusEffects.DOLPHINS_GRACE, 0)),
            OverworldGems.Gem.GARNET.armorMaterial, List.of(new Bonus(StatusEffects.STRENGTH, 0))));

    static {
        // Huesos del rey liche: fuerza y visión nocturna.
        BONUSES.put(LichKing.BONE_ARMOR_MATERIAL, List.of(new Bonus(StatusEffects.STRENGTH, 0), new Bonus(StatusEffects.NIGHT_VISION, 0)));
        // Armadura definitiva (fragmentos de los 24 jefes): fuerza II, resistencia II, regeneración y resistencia al fuego.
        BONUSES.put(BossFragments.ULTIMATE_MATERIAL, List.of(new Bonus(StatusEffects.STRENGTH, 1), new Bonus(StatusEffects.RESISTANCE, 1),
                new Bonus(StatusEffects.REGENERATION, 0), new Bonus(StatusEffects.FIRE_RESISTANCE, 0)));
        // Escamas de dragón elemental: el bonus de cada elemento.
        ElementalDragons.SET_BONUS.forEach((element, effects) ->
                BONUSES.put(element.armorMaterial(), effects.stream().map(effect -> new Bonus(effect, 0)).toList()));
    }

    /** Piezas puestas de ese material. */
    public static int count(LivingEntity entity, RegistryEntry<ArmorMaterial> material) {
        int pieces = 0;
        for (EquipmentSlot slot : SLOTS) {
            if (entity.getEquippedStack(slot).getItem() instanceof ArmorItem armor && armor.getMaterial().equals(material)) pieces++;
        }
        return pieces;
    }

    /** Material de las 4 piezas puestas si son iguales y tienen bonus; si no, null. */
    public static RegistryEntry<ArmorMaterial> fullSet(LivingEntity entity) {
        RegistryEntry<ArmorMaterial> material = null;
        for (EquipmentSlot slot : SLOTS) {
            if (!(entity.getEquippedStack(slot).getItem() instanceof ArmorItem armor)) return null;
            if (material != null && !armor.getMaterial().equals(material)) return null;
            material = armor.getMaterial();
        }
        return BONUSES.containsKey(material) ? material : null;
    }

    /** Clave de traducción del bonus de set de una pieza, o null. */
    public static String bonusKey(Item item) {
        if (!(item instanceof ArmorItem armor) || !BONUSES.containsKey(armor.getMaterial())) return null;
        return "set.mimod." + armor.getMaterial().getKey().orElseThrow().getValue().getPath();
    }

    /** Efectos del set (cada segundo) y planeo con draconita (Mayúsculas al caer). Público para los tests. */
    public static void tick(PlayerEntity player, boolean refreshEffects) {
        if (player.getEquippedStack(EquipmentSlot.HEAD).isOf(ModItems.WARDEN_ARMOR.get(0))) player.removeStatusEffect(StatusEffects.DARKNESS);
        RegistryEntry<ArmorMaterial> set = fullSet(player);
        if (set == null) return;
        if (refreshEffects) {
            for (Bonus bonus : BONUSES.get(set)) {
                player.addStatusEffect(new StatusEffectInstance(bonus.effect(), 260, bonus.amplifier(), true, false, true));
            }
        }
        if (set.equals(ModItems.DRACONITE_ARMOR_MATERIAL) && player.isSneaking() && !player.isOnGround() && player.getVelocity().y < -0.1) {
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 10, 0, true, false, true));
        }
    }

    static void init() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            boolean refresh = server.getTicks() % 20 == 0;
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                if (!player.isSpectator()) tick(player, refresh);
            }
        });
    }
}
