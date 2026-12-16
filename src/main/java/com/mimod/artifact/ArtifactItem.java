package com.mimod.artifact;

import com.mimod.DragonRealmMod;
import com.mimod.item.CraftRarity;
import com.mojang.serialization.Codec;
import net.minecraft.component.ComponentType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.StackReference;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.screen.slot.Slot;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ClickType;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

import java.util.List;

/**
 * Artefacto: puesto en su ranura sube la vida máxima. Tiene rareza (de {@link CraftRarity}) y nivel (0..10):
 * gana experiencia al matar con él puesto o con frascos de experiencia (clic derecho con el frasco sobre el artefacto).
 * Cada rareza suma un 15 % a su poder y cada nivel un 10 % ({@link #power}); las baratijas y reliquias lo usan para sus efectos.
 */
public class ArtifactItem extends Item {
    public static final int MAX_LEVEL = 10;
    /** Experiencia que da cada frasco de experiencia. */
    public static final int BOTTLE_XP = 10;
    public static final ComponentType<Integer> LEVEL = Registry.register(Registries.DATA_COMPONENT_TYPE,
            Identifier.of(DragonRealmMod.MOD_ID, "artifact_level"),
            ComponentType.<Integer>builder().codec(Codec.intRange(0, MAX_LEVEL)).packetCodec(PacketCodecs.VAR_INT).build());
    public static final ComponentType<Integer> XP = Registry.register(Registries.DATA_COMPONENT_TYPE,
            Identifier.of(DragonRealmMod.MOD_ID, "artifact_xp"),
            ComponentType.<Integer>builder().codec(Codec.INT).packetCodec(PacketCodecs.VAR_INT).build());

    public final ArtifactSlot slot;
    private final int baseHealth;

    public ArtifactItem(ArtifactSlot slot, int baseHealth, Settings settings) {
        super(settings.maxCount(1));
        this.slot = slot;
        this.baseHealth = baseHealth;
    }

    public static int level(ItemStack stack) {
        return stack.getOrDefault(LEVEL, 0);
    }

    public static int xp(ItemStack stack) {
        return stack.getOrDefault(XP, 0);
    }

    /** Experiencia para pasar del nivel {@code level} al siguiente. */
    public static int xpForNext(int level) {
        return 20 + 15 * level;
    }

    /** Multiplicador de poder: +15 % por rareza y +10 % por nivel. */
    public static float power(ItemStack stack) {
        return 1 + 0.15F * CraftRarity.of(stack).ordinal() + 0.1F * level(stack);
    }

    /** Suma experiencia y sube los niveles que toquen. Devuelve cuántos niveles subió. */
    public static int addXp(ItemStack stack, int amount) {
        if (!(stack.getItem() instanceof ArtifactItem) || amount <= 0) return 0;
        int level = level(stack), xp = xp(stack) + amount, gained = 0;
        while (level < MAX_LEVEL && xp >= xpForNext(level)) {
            xp -= xpForNext(level);
            level++;
            gained++;
        }
        stack.set(LEVEL, level);
        stack.set(XP, level >= MAX_LEVEL ? 0 : xp);
        return gained;
    }

    /** Puntos de vida (2 = un corazón) que da este objeto concreto. */
    public static int health(ItemStack stack) {
        if (!(stack.getItem() instanceof ArtifactItem artifact)) return 0;
        return Math.round(artifact.baseHealth * power(stack));
    }

    /** "3" o "2.5" corazones. */
    public static String hearts(int health) {
        return health % 2 == 0 ? String.valueOf(health / 2) : String.valueOf(health / 2.0);
    }

    /** Clic derecho con un frasco de experiencia sobre el artefacto: se lo bebe y gana experiencia. */
    @Override
    public boolean onClicked(ItemStack stack, ItemStack otherStack, Slot slot, ClickType clickType, PlayerEntity player, StackReference cursor) {
        if (clickType != ClickType.RIGHT || !otherStack.isOf(Items.EXPERIENCE_BOTTLE) || level(stack) >= MAX_LEVEL) return false;
        otherStack.decrement(1);
        if (addXp(stack, BOTTLE_XP) > 0) player.playSound(SoundEvents.ENTITY_PLAYER_LEVELUP, 0.6F, 1.4F);
        else player.playSound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.5F, 1.0F);
        return true;
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(Text.translatable("artifact.mimod.health", hearts(health(stack))).formatted(Formatting.RED));
        tooltip.add(Text.translatable("artifact.mimod.slot", slot.label()).formatted(Formatting.GRAY));
        int level = level(stack);
        tooltip.add(level >= MAX_LEVEL ? Text.translatable("artifact.mimod.level_max", level).formatted(Formatting.GOLD)
                : Text.translatable("artifact.mimod.level", level, MAX_LEVEL, xp(stack), xpForNext(level)).formatted(Formatting.YELLOW));
        tooltip.add(Text.translatable("artifact.mimod.power", Math.round(power(stack) * 100)).formatted(Formatting.DARK_AQUA));
        if (level < MAX_LEVEL) tooltip.add(Text.translatable("artifact.mimod.level_hint").formatted(Formatting.DARK_GRAY));
    }
}
