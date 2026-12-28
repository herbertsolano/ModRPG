package com.mimod.item;

import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.Map;

/** Objeto que hace algo con clic derecho: la acción corre en el servidor y dice si funcionó. */
public class UseItem extends Item {
    public interface Action {
        boolean use(ServerPlayerEntity player, ItemStack stack);
    }

    /** Objetos que solo abren una ventana; la pone el cliente. */
    public static final Map<Item, Runnable> SCREENS = new HashMap<>();
    private final Action action;
    private final boolean spent;

    /** Solo abre su ventana. */
    public UseItem(Settings settings) {
        this(settings, false, (player, stack) -> true);
    }

    /** @param spent si se gasta al funcionar (en creativo no) */
    public UseItem(Settings settings, boolean spent, Action action) {
        super(settings);
        this.spent = spent;
        this.action = action;
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (!(user instanceof ServerPlayerEntity player)) {
            SCREENS.getOrDefault(this, () -> {}).run();
            return TypedActionResult.success(stack);
        }
        if (!action.use(player, stack)) return TypedActionResult.fail(stack);
        if (spent) stack.decrementUnlessCreative(1, player);
        return TypedActionResult.success(stack);
    }

    /** Lo que lleva en la otra mano. */
    public static ItemStack other(PlayerEntity player, ItemStack stack) {
        return player.getMainHandStack() == stack ? player.getOffHandStack() : player.getMainHandStack();
    }

    public static EquipmentSlot slot(PlayerEntity player, ItemStack stack) {
        return player.getMainHandStack() == stack ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
    }

    /** Aviso sobre la barra de objetos; devuelve false para usarlo como «no funcionó». */
    public static boolean refuse(PlayerEntity player, String key, Object... args) {
        player.sendMessage(Text.translatable(key, args).formatted(Formatting.RED), true);
        return false;
    }
}
