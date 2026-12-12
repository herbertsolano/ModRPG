package com.mimod.farm;

import com.mimod.DragonRealmMod;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ContainerComponent;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.StackReference;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.screen.slot.Slot;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ClickType;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.UseAction;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

/**
 * Bolsa de comida: guarda varias comidas distintas (3 o 6 tipos) y se come directamente de ella, empezando por la que
 * menos has repetido. Con dos tipos o más no cuenta la comida repetida; con uno solo cuenta, pero menos ({@link Diet}).
 * Clic derecho con comida sobre la bolsa (en el inventario) para meterla; con la mano vacía, para sacarla.
 */
public class FoodBagItem extends Item {
    public final int kinds;

    public FoodBagItem(int kinds) {
        super(new Item.Settings().maxCount(1));
        this.kinds = kinds;
    }

    public static final FoodBagItem SMALL = Registry.register(Registries.ITEM, Identifier.of(DragonRealmMod.MOD_ID, "food_bag"), new FoodBagItem(3));
    public static final FoodBagItem LARGE = Registry.register(Registries.ITEM, Identifier.of(DragonRealmMod.MOD_ID, "large_food_bag"), new FoodBagItem(6));

    public static List<ItemStack> contents(ItemStack bag) {
        List<ItemStack> list = new ArrayList<>();
        bag.getOrDefault(DataComponentTypes.CONTAINER, ContainerComponent.DEFAULT).iterateNonEmptyCopy().forEach(list::add);
        return list;
    }

    private static void save(ItemStack bag, List<ItemStack> list) {
        bag.set(DataComponentTypes.CONTAINER, ContainerComponent.fromStacks(list.stream().filter(s -> !s.isEmpty()).toList()));
    }

    public static boolean isFood(ItemStack stack) {
        return stack.contains(DataComponentTypes.FOOD) && !(stack.getItem() instanceof FoodBagItem);
    }

    /** Mete la comida (se junta con la del mismo tipo, hasta 64). Devuelve cuántas metió. */
    public int insert(ItemStack bag, ItemStack food) {
        if (!isFood(food)) return 0;
        List<ItemStack> list = contents(bag);
        int moved = 0;
        for (ItemStack s : list) {
            if (!ItemStack.areItemsAndComponentsEqual(s, food)) continue;
            moved = Math.min(food.getCount(), s.getMaxCount() - s.getCount());
            s.increment(moved);
            food.decrement(moved);
            save(bag, list);
            return moved;
        }
        if (list.size() >= kinds) return 0;
        moved = food.getCount();
        list.add(food.split(moved));
        save(bag, list);
        return moved;
    }

    /** Saca el último tipo de comida guardado. */
    public static ItemStack takeLast(ItemStack bag) {
        List<ItemStack> list = contents(bag);
        if (list.isEmpty()) return ItemStack.EMPTY;
        ItemStack out = list.remove(list.size() - 1);
        save(bag, list);
        return out;
    }

    /** La siguiente comida: la que menos has repetido últimamente. */
    public static ItemStack next(ItemStack bag, List<String> recent) {
        ItemStack best = ItemStack.EMPTY;
        float score = -1;
        for (ItemStack s : contents(bag)) {
            float f = Diet.factor(recent, s.getItem());
            if (f > score) {
                score = f;
                best = s;
            }
        }
        return best;
    }

    private static List<String> recent(PlayerEntity player) {
        return player.getWorld().isClient ? Diet.clientRecent : player.getAttachedOrCreate(Diet.RECENT);
    }

    /** Come una comida de la bolsa. Devuelve lo que comió (vacío si no había). */
    public static ItemStack eatFrom(PlayerEntity player, ItemStack bag) {
        ItemStack next = next(bag, recent(player));
        FoodComponent food = next.get(DataComponentTypes.FOOD);
        if (food == null) return ItemStack.EMPTY;
        List<ItemStack> list = contents(bag);
        Diet.bagKinds = list.size();
        try {
            player.eatFood(player.getWorld(), next.copyWithCount(1), food);
        } finally {
            Diet.bagKinds = 0;
        }
        for (ItemStack s : list)
            if (ItemStack.areItemsAndComponentsEqual(s, next)) {
                s.decrement(1);
                break;
            }
        save(bag, list);
        food.usingConvertsTo().ifPresent(leftover -> player.getInventory().offerOrDrop(leftover.copy()));
        return next.copyWithCount(1);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack bag = user.getStackInHand(hand);
        FoodComponent food = next(bag, recent(user)).get(DataComponentTypes.FOOD);
        if (food == null || !user.canConsume(food.canAlwaysEat())) return TypedActionResult.fail(bag);
        user.setCurrentHand(hand);
        return TypedActionResult.consume(bag);
    }

    @Override
    public UseAction getUseAction(ItemStack stack) {
        return UseAction.EAT;
    }

    @Override
    public int getMaxUseTime(ItemStack stack, LivingEntity user) {
        if (!(user instanceof PlayerEntity player)) return 32;
        FoodComponent food = next(stack, recent(player)).get(DataComponentTypes.FOOD);
        return food == null ? 32 : food.getEatTicks();
    }

    @Override
    public ItemStack finishUsing(ItemStack stack, World world, LivingEntity user) {
        if (!world.isClient && user instanceof PlayerEntity player) eatFrom(player, stack);
        return stack;
    }

    /** Bolsa en el cursor, clic derecho sobre una comida: la mete; sobre un hueco vacío: saca la última. */
    @Override
    public boolean onStackClicked(ItemStack bag, Slot slot, ClickType click, PlayerEntity player) {
        if (click != ClickType.RIGHT) return false;
        ItemStack target = slot.getStack();
        if (target.isEmpty()) {
            ItemStack out = takeLast(bag);
            if (!out.isEmpty()) slot.insertStack(out);
        } else if (insert(bag, target) > 0) player.playSound(SoundEvents.ITEM_BUNDLE_INSERT, 0.8F, 1.0F);
        return true;
    }

    /** Comida en el cursor, clic derecho sobre la bolsa: la mete; con el cursor vacío: saca la última. */
    @Override
    public boolean onClicked(ItemStack bag, ItemStack cursor, Slot slot, ClickType click, PlayerEntity player, StackReference cursorRef) {
        if (click != ClickType.RIGHT || !slot.canTakePartial(player)) return false;
        if (cursor.isEmpty()) {
            ItemStack out = takeLast(bag);
            if (out.isEmpty()) return false;
            cursorRef.set(out);
            player.playSound(SoundEvents.ITEM_BUNDLE_REMOVE_ONE, 0.8F, 1.0F);
            return true;
        }
        if (!isFood(cursor)) return false;
        if (insert(bag, cursor) > 0) player.playSound(SoundEvents.ITEM_BUNDLE_INSERT, 0.8F, 1.0F);
        return true;
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        List<ItemStack> list = contents(stack);
        tooltip.add(Text.translatable("food_bag.mimod.kinds", list.size(), kinds).formatted(Formatting.GRAY));
        for (ItemStack s : list) tooltip.add(Text.literal(" • ").append(s.getName()).append(" ×" + s.getCount()).formatted(Formatting.GOLD));
        if (list.size() >= 2) tooltip.add(Text.translatable("food_bag.mimod.varied").formatted(Formatting.GREEN));
        else if (list.size() == 1) tooltip.add(Text.translatable("food_bag.mimod.single").formatted(Formatting.YELLOW));
    }

    public static void init() {}
}
