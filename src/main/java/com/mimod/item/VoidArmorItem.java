package com.mimod.item;

import com.mimod.DragonRealmMod;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ArmorMaterial;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.List;

import static com.mimod.DragonRealmMod.id;

/**
 * Armadura del Vacío: cada pieza reduce un 10 % el daño de los enemigos del mod
 * (tag {@code mimod:realm_enemies}, más la Ender Dragon dentro del Dragon Realm). Set completo: 40 %.
 */
public class VoidArmorItem extends ArmorItem {
    public static final TagKey<EntityType<?>> REALM_ENEMIES =
            TagKey.of(RegistryKeys.ENTITY_TYPE, id("realm_enemies"));
    public static final float REDUCTION_PER_PIECE = 0.10F;

    public VoidArmorItem(RegistryEntry<ArmorMaterial> material, Type type, Settings settings) {
        super(material, type, settings);
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(Text.translatable("tooltip.mimod.void_armor").formatted(Formatting.DARK_PURPLE));
        super.appendTooltip(stack, context, tooltip, type);
    }

    /** Llamado desde LivingEntityMixin después de aplicar armadura y encantamientos. */
    public static float reduceDamage(LivingEntity target, DamageSource source, float amount) {
        if (amount <= 0) return amount;
        Entity attacker = source.getAttacker();
        if (attacker == null) return amount;
        boolean realmEnemy = attacker.getType().isIn(REALM_ENEMIES)
                || (attacker instanceof EnderDragonEntity
                    && attacker.getWorld().getRegistryKey().equals(DragonRealmMod.DRAGON_REALM));
        if (!realmEnemy) return amount;

        return amount * (1.0F - REDUCTION_PER_PIECE * ArmorSets.count(target, VoidArmorItem.class));
    }
}
