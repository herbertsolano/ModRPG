package com.mimod.rpg;

import com.mimod.config.ServerConfig;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ArmorMaterial;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/**
 * Las armaduras fuertes piden nivel de combate ({@link Skills.Line#COMBAT}). Sin él pesan: lentitud, fatiga
 * y, con varias piezas, debilidad. El nodo «portador» del {@link SkillTree} baja el requisito.
 */
public final class ArmorRequirements {
    private ArmorRequirements() {}

    private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    /** Nivel de combate que pide la pieza según su material: hierro 0, diamante 5, netherita 9, resonita y guardián 13, definitiva 20. */
    public static int requirement(ItemStack stack) {
        if (!(stack.getItem() instanceof ArmorItem armor) || !ServerConfig.on(ServerConfig.Option.ARMOR_REQUIREMENTS)) return 0;
        ArmorMaterial m = armor.getMaterial().value();
        double score = m.getProtection(ArmorItem.Type.CHESTPLATE) + 2 * m.toughness() + 10 * m.knockbackResistance();
        return (int) Math.max(0, Math.round((score - 9) * 1.5));
    }

    public static int requirement(PlayerEntity player, ItemStack stack) {
        int base = requirement(stack);
        return base == 0 ? 0 : Math.max(1, base - SkillTree.requirementReduction(player));
    }

    public static boolean meets(PlayerEntity player, ItemStack stack) {
        return Skills.level(player, Skills.Line.COMBAT) >= requirement(player, stack);
    }

    /** Piezas puestas cuyo requisito no cumples. */
    public static int unmet(PlayerEntity player) {
        int count = 0;
        for (EquipmentSlot slot : ARMOR) if (!meets(player, player.getEquippedStack(slot))) count++;
        return count;
    }

    /** Aplica el castigo (dura 3 s y se renueva cada segundo); devuelve las piezas que pesan. */
    public static int penalize(ServerPlayerEntity player) {
        if (player.isCreative() || player.isSpectator()) return 0;
        int unmet = unmet(player);
        if (unmet == 0) return 0;
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 60, unmet >= 3 ? 1 : 0, true, false, true));
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.MINING_FATIGUE, 60, 0, true, false, true));
        if (unmet >= 2) player.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 60, 0, true, false, true));
        int worst = 0;
        for (EquipmentSlot slot : ARMOR) worst = Math.max(worst, requirement(player, player.getEquippedStack(slot)));
        if (player.server.getTicks() % 100 == 0) player.sendMessage(Text.translatable("armor_req.mimod.heavy", worst,
                Skills.level(player, Skills.Line.COMBAT)).formatted(Formatting.RED), true);
        return unmet;
    }

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTicks() % 20 != 0) return;
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) if (player.isAlive()) penalize(player);
        });
    }
}
