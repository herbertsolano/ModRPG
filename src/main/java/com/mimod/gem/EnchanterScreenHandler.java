package com.mimod.gem;

import com.mimod.ContainerMenu;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.EnchantmentTags;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.screen.ScreenHandlerContext;
import net.minecraft.screen.slot.Slot;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static com.mimod.DragonRealmMod.id;

/** Ranura del objeto, ranura de pago (gemas) e inventario. Cada botón aplica el siguiente nivel de un encantamiento. */
public class EnchanterScreenHandler extends ContainerMenu {
    public static final TagKey<Item> PAYMENT = TagKey.of(RegistryKeys.ITEM, id("enchanter_payment"));
    public static final int ITEM_X = 15, ITEM_Y = 22, PAY_X = 15, PAY_Y = 56;

    /** Siguiente nivel de un encantamiento y lo que cuesta. */
    public record Option(RegistryEntry<Enchantment> enchantment, int level, int levels, int gems) {}

    private final ScreenHandlerContext context;

    public EnchanterScreenHandler(int syncId, PlayerInventory playerInventory) {
        this(syncId, playerInventory, ScreenHandlerContext.EMPTY);
    }

    public EnchanterScreenHandler(int syncId, PlayerInventory playerInventory, ScreenHandlerContext context) {
        super(Gems.SCREEN_HANDLER, syncId, new SimpleInventory(2));
        this.context = context;
        addSlot(new Slot(inventory, 0, ITEM_X, ITEM_Y) {
            @Override
            public int getMaxItemCount() {
                return 1;
            }
        });
        slot(PAY_X, PAY_Y, stack -> stack.isIn(PAYMENT));
        player(playerInventory, 8, 94);
    }

    public ItemStack target() {
        return inventory.getStack(0);
    }

    public ItemStack payment() {
        return inventory.getStack(1);
    }

    /** Encantamientos posibles para el objeto (sin maldiciones), en orden alfabético de id. */
    public static List<Option> options(ItemStack stack, DynamicRegistryManager registries) {
        List<Option> out = new ArrayList<>();
        if (stack.isEmpty() || stack.isOf(Items.BOOK) || stack.isOf(Items.ENCHANTED_BOOK)) return out;
        ItemEnchantmentsComponent current = EnchantmentHelper.getEnchantments(stack);
        registries.get(RegistryKeys.ENCHANTMENT).streamEntries()
                .sorted(Comparator.comparing(e -> e.registryKey().getValue().toString()))
                .forEach(entry -> {
                    if (entry.isIn(EnchantmentTags.CURSE) || !entry.value().isAcceptableItem(stack)) return;
                    int level = current.getLevel(entry);
                    if (level >= entry.value().getMaxLevel()) return;
                    if (level == 0 && !EnchantmentHelper.isCompatible(current.getEnchantments(), entry)) return;
                    int next = level + 1;
                    out.add(new Option(entry, next, 4 * next, next));
                });
        return out;
    }

    public static boolean affordable(Option option, PlayerEntity player, ItemStack payment) {
        return player.getAbilities().creativeMode || player.experienceLevel >= option.levels() && payment.getCount() >= option.gems();
    }

    @Override
    public boolean onButtonClick(PlayerEntity player, int id) {
        List<Option> options = options(target(), player.getRegistryManager());
        if (id < 0 || id >= options.size() || !affordable(options.get(id), player, payment())) return false;
        Option option = options.get(id);
        EnchantmentHelper.apply(target(), builder -> builder.set(option.enchantment(), option.level()));
        if (!player.getAbilities().creativeMode) {
            player.addExperienceLevels(-option.levels());
            payment().decrement(option.gems());
        }
        inventory.markDirty();
        context.run((world, pos) -> world.playSound(null, pos, SoundEvents.BLOCK_ENCHANTMENT_TABLE_USE, SoundCategory.BLOCKS, 1.0F, 1.0F));
        return true;
    }

    @Override
    protected boolean store(ItemStack stack) {
        int slot = stack.isIn(PAYMENT) ? 1 : 0;
        return insertItem(stack, slot, slot + 1, false);
    }

    @Override
    public void onClosed(PlayerEntity player) {
        super.onClosed(player);
        context.run((world, pos) -> dropInventory(player, inventory));
    }

    @Override
    public boolean canUse(PlayerEntity player) {
        return canUse(context, player, Gems.RUNIC_ENCHANTER);
    }
}
