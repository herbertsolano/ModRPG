package com.mimod.backpack;

import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ContainerComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.StackReference;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ClickType;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.world.World;

import java.util.List;

/** Mochila: clic derecho la abre. La excelente además recoge lo que no cabe en tu inventario. */
public class BackpackItem extends Item {
    public final int rows;
    public final boolean autoPickup;

    public BackpackItem(int rows, boolean autoPickup, Settings settings) {
        super(settings.maxCount(1));
        this.rows = rows;
        this.autoPickup = autoPickup;
    }

    public int size() {
        return rows * 9;
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
        ItemStack stack = player.getStackInHand(hand);
        if (!world.isClient) {
            int slot = hand == Hand.MAIN_HAND ? player.getInventory().selectedSlot : PlayerInventory.OFF_HAND_SLOT;
            player.openHandledScreen(new ExtendedScreenHandlerFactory<Integer>() {
                @Override
                public Integer getScreenOpeningData(ServerPlayerEntity p) {
                    return BackpackScreenHandler.encode(rows, slot);
                }

                @Override
                public Text getDisplayName() {
                    return stack.getName();
                }

                @Override
                public ScreenHandler createMenu(int syncId, PlayerInventory inventory, PlayerEntity p) {
                    return new BackpackScreenHandler(syncId, inventory, rows, slot, stack);
                }
            });
            world.playSound(null, player.getBlockPos(), SoundEvents.ITEM_ARMOR_EQUIP_LEATHER.value(), SoundCategory.PLAYERS, 0.8F, 1.0F);
        }
        return TypedActionResult.success(stack, world.isClient);
    }

    /** Mete lo que pueda en la mochila (sin abrirla). Devuelve true si entró algo. */
    public static boolean insertInto(ItemStack backpack, ItemStack stack) {
        if (!(backpack.getItem() instanceof BackpackItem item) || !BackpackInventory.allowed(stack)) return false;
        DefaultedList<ItemStack> items = DefaultedList.ofSize(item.size(), ItemStack.EMPTY);
        backpack.getOrDefault(DataComponentTypes.CONTAINER, ContainerComponent.DEFAULT).copyTo(items);
        int before = stack.getCount();
        for (int pass = 0; pass < 2 && !stack.isEmpty(); pass++) {
            for (int i = 0; i < items.size() && !stack.isEmpty(); i++) {
                ItemStack here = items.get(i);
                if (pass == 0 && ItemStack.areItemsAndComponentsEqual(here, stack) && here.getCount() < here.getMaxCount()) {
                    int moved = Math.min(here.getMaxCount() - here.getCount(), stack.getCount());
                    here.increment(moved);
                    stack.decrement(moved);
                } else if (pass == 1 && here.isEmpty()) {
                    items.set(i, stack.split(stack.getMaxCount()));
                }
            }
        }
        if (stack.getCount() == before) return false;
        backpack.set(DataComponentTypes.CONTAINER, ContainerComponent.fromStacks(items));
        return true;
    }

    /** Clic derecho con una mejora sobre la mochila (en el inventario): se la pone. */
    @Override
    public boolean onClicked(ItemStack stack, ItemStack otherStack, Slot slot, ClickType clickType,
                             PlayerEntity player, StackReference cursorStackReference) {
        int upgrade = BackpackUpgrades.ITEMS.indexOf(otherStack.getItem());
        if (clickType != ClickType.RIGHT || upgrade < 0) return false;
        if (BackpackUpgrades.add(stack, BackpackUpgrades.Upgrade.values()[upgrade])) {
            otherStack.decrement(1);
            player.playSound(SoundEvents.ITEM_ARMOR_EQUIP_LEATHER.value(), 0.8F, 1.3F);
        }
        return true;
    }

    @Override
    public void inventoryTick(ItemStack stack, World world, Entity entity, int slot, boolean selected) {
        if (entity instanceof PlayerEntity player) BackpackUpgrades.tick(player, stack, this);
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        for (String u : BackpackUpgrades.of(stack))
            tooltip.add(Text.translatable("item.mimod." + u.toLowerCase() + "_backpack_upgrade").formatted(Formatting.AQUA));
        long used = stack.getOrDefault(DataComponentTypes.CONTAINER, ContainerComponent.DEFAULT).streamNonEmpty().count();
        tooltip.add(Text.translatable("tooltip.mimod.backpack.slots", used, size()).formatted(Formatting.GRAY));
        if (autoPickup) tooltip.add(Text.translatable("tooltip.mimod.backpack.pickup").formatted(Formatting.GOLD));
    }
}
