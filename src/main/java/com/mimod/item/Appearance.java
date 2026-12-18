package com.mimod.item;

import com.mimod.DragonRealmMod;
import java.util.List;
import net.minecraft.component.ComponentType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

/**
 * Apariencia de armadura: la pieza guarda el id de otra armadura del mismo hueco y se dibuja con su aspecto
 * (protección y atributos siguen siendo los suyos). Se pone con el espejo de apariencia.
 */
public final class Appearance {
    private Appearance() {
    }

    public static final ComponentType<Identifier> COMPONENT = Registry.register(Registries.DATA_COMPONENT_TYPE,
            Identifier.of(DragonRealmMod.MOD_ID, "appearance"),
            ComponentType.<Identifier>builder().codec(Identifier.CODEC).packetCodec(Identifier.PACKET_CODEC).build());

    public static final Item MIRROR = Registry.register(Registries.ITEM, Identifier.of(DragonRealmMod.MOD_ID, "appearance_mirror"),
            new MirrorItem(new Item.Settings().maxCount(1).rarity(Rarity.RARE)));

    /** Lo que se dibuja: la armadura de la apariencia si la hay, o la propia pieza. */
    public static ItemStack visible(ItemStack stack) {
        Identifier id = stack.isEmpty() ? null : stack.get(COMPONENT);
        if (id == null) return stack;
        Item item = Registries.ITEM.get(id);
        return item instanceof ArmorItem ? new ItemStack(item) : stack;
    }

    /** Pone a {@code armor} el aspecto de {@code look} si son del mismo hueco. Devuelve si se pudo. */
    public static boolean set(ItemStack armor, ItemStack look) {
        if (!(armor.getItem() instanceof ArmorItem a) || !(look.getItem() instanceof ArmorItem b) || a.getSlotType() != b.getSlotType()) return false;
        if (armor.getItem() == look.getItem()) armor.remove(COMPONENT);
        else armor.set(COMPONENT, Registries.ITEM.getId(look.getItem()));
        return true;
    }

    /** Espejo: con una armadura en la otra mano, la puesta en ese hueco toma su aspecto; agachado, quita todos los aspectos. */
    public static int use(PlayerEntity player, ItemStack look) {
        int changed = 0;
        for (EquipmentSlot slot : List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET)) {
            ItemStack worn = player.getEquippedStack(slot);
            if (worn.isEmpty()) continue;
            if (player.isSneaking()) {
                if (worn.contains(COMPONENT)) {
                    worn.remove(COMPONENT);
                    changed++;
                }
            } else if (look.getItem() instanceof ArmorItem a && a.getSlotType() == slot && set(worn, look)) changed++;
        }
        return changed;
    }

    public static class MirrorItem extends Item {
        public MirrorItem(Settings settings) {
            super(settings);
        }

        @Override
        public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
            ItemStack mirror = user.getStackInHand(hand);
            if (world.isClient) return TypedActionResult.success(mirror);
            ItemStack look = user.getStackInHand(hand == Hand.MAIN_HAND ? Hand.OFF_HAND : Hand.MAIN_HAND);
            int changed = Appearance.use(user, look);
            String key = changed > 0 ? (user.isSneaking() ? "appearance.mimod.cleared" : "appearance.mimod.applied")
                    : (user.isSneaking() ? "appearance.mimod.none" : "appearance.mimod.hint");
            user.sendMessage(Text.translatable(key).formatted(changed > 0 ? Formatting.LIGHT_PURPLE : Formatting.GRAY), true);
            if (changed > 0) world.playSound(null, user.getBlockPos(), SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 1F, 1.2F);
            return TypedActionResult.success(mirror);
        }

        @Override
        public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, net.minecraft.item.tooltip.TooltipType type) {
            tooltip.add(Text.translatable("item.mimod.appearance_mirror.desc").formatted(Formatting.GRAY));
        }
    }

    /** Carga la clase (registra el componente y el espejo). */
    public static void init() {
    }
}
