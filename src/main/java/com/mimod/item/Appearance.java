package com.mimod.item;

import com.mimod.Register;
import net.minecraft.component.ComponentType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;

import java.util.List;

import static com.mimod.DragonRealmMod.id;

/**
 * Apariencia de armadura: la pieza guarda el id de otra armadura del mismo hueco y se dibuja con su aspecto
 * (protección y atributos siguen siendo los suyos). Se pone con el espejo de apariencia.
 */
public final class Appearance {
    private Appearance() {
    }

    public static final ComponentType<Identifier> COMPONENT = Register.component("appearance", Identifier.CODEC, Identifier.PACKET_CODEC);

    public static final Item MIRROR = Register.item("appearance_mirror", new UseItem(new Item.Settings().maxCount(1).rarity(Rarity.RARE), false, Appearance::reflect));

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

    /** Carga la clase (registra el componente y el espejo). */
    public static void init() {
    }

    /** El espejo: copia (o, agachado, quita) el aspecto con lo que lleves en la otra mano. */
    private static boolean reflect(ServerPlayerEntity player, ItemStack mirror) {
        boolean clear = player.isSneaking();
        if (use(player, UseItem.other(player, mirror)) == 0) return UseItem.refuse(player, clear ? "appearance.mimod.none" : "appearance.mimod.hint");
        player.sendMessage(Text.translatable(clear ? "appearance.mimod.cleared" : "appearance.mimod.applied").formatted(Formatting.LIGHT_PURPLE), true);
        player.getWorld().playSound(null, player.getBlockPos(), SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 1F, 1.2F);
        return true;
    }
}
