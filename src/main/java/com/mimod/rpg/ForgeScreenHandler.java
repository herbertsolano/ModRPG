package com.mimod.rpg;

import com.mimod.ContainerMenu;
import com.mimod.artifact.ArtifactItem;
import com.mimod.gem.Gems;
import com.mimod.item.CraftRarity;
import com.mimod.item.ModItems;
import com.mimod.world.ModSounds;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.Property;
import net.minecraft.screen.ScreenHandlerContext;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;

/** Forja de mejora: pieza y gema en sus ranuras (los cristales se toman del inventario) y un botón por mejora: nivel, rareza y gema. */
public class ForgeScreenHandler extends ContainerMenu {
    public static final int WIDTH = 226, HEIGHT = 208, SLOT_X = 14, ITEM_Y = 27, CRYSTAL_Y = 56, GEM_Y = 80;

    /** Botones de la ventana, en orden. */
    public enum Action { LEVEL, RARITY, GEM }

    /** Lo que pasó al pulsar: su sonido y su mensaje. */
    public enum Outcome {
        NONE(null), FORGED(ModSounds.UPGRADE_SUCCESS), FAILED(ModSounds.UPGRADE_FAIL), LOWERED(ModSounds.UPGRADE_FAIL),
        REFINED(SoundEvents.BLOCK_AMETHYST_BLOCK_RESONATE), SOCKETED(SoundEvents.BLOCK_AMETHYST_BLOCK_PLACE);

        private final SoundEvent sound;

        Outcome(SoundEvent sound) {
            this.sound = sound;
        }

        public boolean good() {
            return this != FAILED && this != LOWERED;
        }

        public Text message(ItemStack stack) {
            return switch (this) {
                case NONE -> Text.empty();
                case FORGED -> Text.translatable("upgrade.mimod.success", WeaponUpgrade.level(stack));
                case FAILED -> Text.translatable("upgrade.mimod.fail");
                case LOWERED -> Text.translatable("upgrade.mimod.downgrade", WeaponUpgrade.level(stack));
                case REFINED -> Text.translatable("message.mimod.refined", CraftRarity.of(stack).label());
                case SOCKETED -> Text.translatable("message.mimod.socketed", Gems.gems(stack).isEmpty() ? "" : Gems.gems(stack).getLast().title());
            };
        }
    }

    private final ScreenHandlerContext context;
    /** Veces que se ha pulsado × 8 + resultado: así el cliente nota también dos resultados iguales seguidos. */
    private final Property news = addProperty(Property.create());
    /** Hueco de la barra del que salió la pieza, para devolverla a su sitio; -1 si se abrió sin ella. */
    private int home = -1;

    public ForgeScreenHandler(int syncId, PlayerInventory player) {
        this(syncId, player, ScreenHandlerContext.EMPTY);
    }

    public ForgeScreenHandler(int syncId, PlayerInventory player, ScreenHandlerContext context) {
        super(WeaponUpgrade.SCREEN_HANDLER, syncId, new SimpleInventory(2));
        this.context = context;
        slot(SLOT_X, ITEM_Y, ForgeScreenHandler::fits);
        slot(SLOT_X, GEM_Y, stack -> Gems.type(stack.getItem()) != null);
        player(player, 8 + (WIDTH - 176) / 2, HEIGHT - 82);
    }

    /** Coloca ya en la ranura lo que el jugador lleva en la mano. */
    public ForgeScreenHandler take(PlayerInventory player) {
        if (fits(player.getMainHandStack())) {
            home = player.selectedSlot;
            inventory.setStack(0, player.removeStack(home));
        }
        return this;
    }

    public static boolean fits(ItemStack stack) {
        return CraftRarity.canHave(stack) && (CraftRarity.isGear(stack) || WeaponUpgrade.upgradable(stack) || stack.getItem() instanceof ArtifactItem);
    }

    public ItemStack target() {
        return inventory.getStack(0);
    }

    public ItemStack gem() {
        return inventory.getStack(1);
    }

    public int news() {
        return news.get();
    }

    public static Outcome outcome(int news) {
        return Outcome.values()[news % 8];
    }

    public static int crystals(PlayerEntity player) {
        return player.getInventory().count(ModItems.REFINING_CRYSTAL);
    }

    /** Si el botón se puede pulsar ahora. */
    public boolean ready(Action action, PlayerEntity player) {
        ItemStack stack = target();
        int crystals = player.isCreative() ? Integer.MAX_VALUE : crystals(player), level = WeaponUpgrade.level(stack);
        return !stack.isEmpty() && switch (action) {
            case LEVEL -> WeaponUpgrade.upgradable(stack) && level < WeaponUpgrade.MAX && crystals >= WeaponUpgrade.cost(level);
            case RARITY -> CraftRarity.of(stack) != CraftRarity.MYTHIC && crystals >= 1;
            case GEM -> Gems.fits(stack, Gems.type(gem().getItem()));
        };
    }

    @Override
    public boolean onButtonClick(PlayerEntity player, int id) {
        if (id < 0 || id >= Action.values().length || !ready(Action.values()[id], player)) return false;
        Outcome outcome = switch (Action.values()[id]) {
            case LEVEL -> switch (WeaponUpgrade.upgrade(player, target(), player.getRandom().nextFloat())) {
                case SUCCESS -> Outcome.FORGED;
                case DOWNGRADE -> Outcome.LOWERED;
                default -> Outcome.FAILED;
            };
            case RARITY -> {
                if (!player.isCreative()) WeaponUpgrade.take(player, ModItems.REFINING_CRYSTAL, 1);
                CraftRarity.upgrade(target(), player.getRandom());
                yield Outcome.REFINED;
            }
            case GEM -> {
                Gems.socket(target(), Gems.type(gem().getItem()));
                gem().decrementUnlessCreative(1, player);
                yield Outcome.SOCKETED;
            }
        };
        news.set((news.get() / 8 + 1) % 1000 * 8 + outcome.ordinal());
        context.run((world, pos) -> world.playSound(null, pos, outcome.sound, SoundCategory.BLOCKS, 1F, 1F));
        return true;
    }

    @Override
    public void onClosed(PlayerEntity player) {
        super.onClosed(player);
        context.run((world, pos) -> {
            if (home >= 0 && player.isAlive() && !((ServerPlayerEntity) player).isDisconnected() && player.getInventory().getStack(home).isEmpty())
                player.getInventory().setStack(home, inventory.removeStack(0));
            dropInventory(player, inventory);
        });
    }

    @Override
    public boolean canUse(PlayerEntity player) {
        return canUse(context, player, WeaponUpgrade.FORGE);
    }
}
