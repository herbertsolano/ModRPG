package com.mimod.item;

import com.mojang.serialization.Codec;
import net.minecraft.component.ComponentType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

import java.util.List;

import static com.mimod.DragonRealmMod.id;

/** Guarda experiencia: clic derecho mete toda la tuya; Mayúsculas + clic derecho te la devuelve. */
public class ExperienceFlaskItem extends Item {
    public static final ComponentType<Integer> STORED = Registry.register(Registries.DATA_COMPONENT_TYPE,
            id("stored_experience"),
            ComponentType.<Integer>builder().codec(Codec.intRange(0, Integer.MAX_VALUE)).packetCodec(PacketCodecs.VAR_INT).build());

    public ExperienceFlaskItem(Settings settings) {
        super(settings.maxCount(1));
    }

    /** Puntos necesarios para llegar desde 0 hasta el inicio de {@code level} (fórmula vanilla). */
    public static int pointsForLevel(int level) {
        if (level <= 16) return level * level + 6 * level;
        if (level <= 31) return (int) (2.5 * level * level - 40.5 * level + 360);
        return (int) (4.5 * level * level - 162.5 * level + 2220);
    }

    public static int levelForPoints(int points) {
        int level = 0;
        while (pointsForLevel(level + 1) <= points) level++;
        return level;
    }

    public static int playerPoints(PlayerEntity player) {
        return pointsForLevel(player.experienceLevel) + Math.round(player.experienceProgress * player.getNextLevelExperience());
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
        ItemStack flask = player.getStackInHand(hand);
        int stored = flask.getOrDefault(STORED, 0);
        if (player.isSneaking() ? stored == 0 : playerPoints(player) == 0) return TypedActionResult.fail(flask);
        if (player instanceof ServerPlayerEntity server) {
            if (player.isSneaking()) {
                flask.remove(STORED);
                server.addExperience(stored);
            } else {
                flask.set(STORED, (int) Math.min(Integer.MAX_VALUE, (long) stored + playerPoints(player)));
                server.setExperienceLevel(0);
                server.setExperiencePoints(0);
            }
            world.playSound(null, player.getBlockPos(), player.isSneaking() ? SoundEvents.ENTITY_PLAYER_LEVELUP : SoundEvents.ITEM_BOTTLE_FILL,
                    SoundCategory.PLAYERS, 0.8F, 1.2F);
        }
        return TypedActionResult.success(flask, world.isClient);
    }

    @Override
    public boolean hasGlint(ItemStack stack) {
        return stack.getOrDefault(STORED, 0) > 0;
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        int stored = stack.getOrDefault(STORED, 0);
        tooltip.add(Text.translatable("tooltip.mimod.xp_flask.stored", stored, levelForPoints(stored)).formatted(Formatting.GREEN));
        tooltip.add(Text.translatable("tooltip.mimod.xp_flask.use").formatted(Formatting.GRAY));
    }
}
