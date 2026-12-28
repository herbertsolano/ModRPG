package com.mimod.gem;

import com.mimod.Register;
import com.mimod.item.CraftRarity;
import com.mimod.item.SwordAbilities;
import com.mimod.item.UseItem;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.MapColor;
import net.minecraft.component.ComponentType;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.AttributeModifierSlot;
import net.minecraft.component.type.AttributeModifiersComponent;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static com.mimod.DragonRealmMod.id;

/**
 * Gemas que se encajan en armas y armaduras (huecos según la rareza: 1, 1, 2, 2, 3) y el Encantador rúnico,
 * que deja elegir el encantamiento pagando niveles y gemas.
 */
public final class Gems {
    private Gems() {}

    public enum Type {
        RUBY("ruby", true), SAPPHIRE("sapphire", false), TOPAZ("topaz", false), BLOODSTONE("bloodstone", true), EMBER("ember_gem", true);

        public final String id;
        /** true = armas; false = armaduras. */
        public final boolean weapon;

        Type(String id, boolean weapon) {
            this.id = id;
            this.weapon = weapon;
        }

        public Text title() {
            return Text.translatable("item.mimod." + id);
        }
    }

    public static final ComponentType<List<String>> COMPONENT = Register.component("gems", Codec.STRING.listOf(), PacketCodecs.STRING.collect(PacketCodecs.toList()));

    public static final Map<Type, Item> ITEMS = new EnumMap<>(Type.class);

    static {
        for (Type type : Type.values()) {
            ITEMS.put(type, Register.item(type.id, new UseItem(new Item.Settings().maxCount(16).rarity(Rarity.RARE), true, (player, gem) -> insert(player, gem, type))));
        }
    }

    public static final Block RUNIC_ENCHANTER = Register.block("runic_enchanter",
            new RunicEnchanterBlock(AbstractBlock.Settings.create().mapColor(MapColor.PURPLE).requiresTool().strength(5.0F, 1200.0F)
                    .luminance(state -> 7).sounds(BlockSoundGroup.STONE)), new Item.Settings().rarity(Rarity.EPIC));
    public static final ScreenHandlerType<EnchanterScreenHandler> SCREEN_HANDLER = Register.window("runic_enchanter", EnchanterScreenHandler::new);

    public static Type type(Item item) {
        return ITEMS.entrySet().stream().filter(entry -> entry.getValue() == item).map(Map.Entry::getKey).findFirst().orElse(null);
    }

    /** Huecos: 1 común/poco común, 2 rara/épica, 3 mítica; 0 si no es arma ni armadura. */
    public static int sockets(ItemStack stack) {
        if (!(stack.getItem() instanceof ArmorItem) && SwordAbilities.of(stack.getItem()) == null) return 0;
        return 1 + CraftRarity.of(stack).ordinal() / 2;
    }

    public static List<Type> gems(ItemStack stack) {
        List<Type> out = new ArrayList<>();
        for (String name : stack.getOrDefault(COMPONENT, List.<String>of())) {
            for (Type t : Type.values()) if (t.name().equals(name)) out.add(t);
        }
        return out;
    }

    public static int count(ItemStack stack, Type type) {
        return (int) gems(stack).stream().filter(t -> t == type).count();
    }

    /** Clic derecho con la gema: la encaja en lo que lleves en la otra mano. */
    private static boolean insert(ServerPlayerEntity player, ItemStack gem, Type type) {
        if (!socket(UseItem.other(player, gem), type)) return UseItem.refuse(player, "message.mimod.socket_fail");
        player.getWorld().playSound(null, player.getBlockPos(), SoundEvents.BLOCK_AMETHYST_BLOCK_PLACE, SoundCategory.PLAYERS, 1.0F, 1.4F);
        player.sendMessage(Text.translatable("message.mimod.socketed", type.title()), true);
        return true;
    }

    /** Encaja la gema si cabe y es del tipo correcto (arma o armadura). */
    public static boolean socket(ItemStack stack, Type type) {
        boolean armor = stack.getItem() instanceof ArmorItem;
        List<Type> current = gems(stack);
        if (current.size() >= sockets(stack) || type.weapon == armor) return false;
        AttributeModifierSlot slot = armor ? AttributeModifierSlot.forEquipmentSlot(((ArmorItem) stack.getItem()).getSlotType())
                : AttributeModifierSlot.MAINHAND;
        Identifier id = id("gem_" + current.size());
        switch (type) {
            case RUBY -> addModifier(stack, EntityAttributes.GENERIC_ATTACK_DAMAGE, new EntityAttributeModifier(id, 2.0, EntityAttributeModifier.Operation.ADD_VALUE), slot);
            case SAPPHIRE -> addModifier(stack, EntityAttributes.GENERIC_MAX_HEALTH, new EntityAttributeModifier(id, 2.0, EntityAttributeModifier.Operation.ADD_VALUE), slot);
            case TOPAZ -> addModifier(stack, EntityAttributes.GENERIC_MOVEMENT_SPEED, new EntityAttributeModifier(id, 0.05, EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE), slot);
            default -> {}
        }
        List<String> names = new ArrayList<>(stack.getOrDefault(COMPONENT, List.<String>of()));
        names.add(type.name());
        stack.set(COMPONENT, names);
        return true;
    }

    private static void addModifier(ItemStack stack, RegistryEntry<EntityAttribute> attribute, EntityAttributeModifier modifier, AttributeModifierSlot slot) {
        AttributeModifiersComponent base = stack.getOrDefault(DataComponentTypes.ATTRIBUTE_MODIFIERS, AttributeModifiersComponent.DEFAULT);
        stack.set(DataComponentTypes.ATTRIBUTE_MODIFIERS, base.with(attribute, modifier, slot));
    }

    public static void init() {
        // Piedra de sangre: te cura el 15 % del daño; gema ígnea: prende fuego 3 s (por gema).
        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
            if (!(source.getAttacker() instanceof PlayerEntity player) || source.getSource() != player || taken <= 0) return;
            ItemStack weapon = player.getMainHandStack();
            int blood = count(weapon, Type.BLOODSTONE), ember = count(weapon, Type.EMBER);
            if (blood > 0) player.heal(taken * 0.15F * blood);
            if (ember > 0) entity.setOnFireFor(3 * ember);
        });
    }
}
