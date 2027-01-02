package com.mimod.rpg;

import com.mimod.Register;
import com.mimod.item.Gear;
import com.mimod.item.ModItems;
import com.mimod.magic.Magic;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.MapColor;
import net.minecraft.component.ComponentType;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.AttributeModifierSlot;
import net.minecraft.component.type.AttributeModifiersComponent;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.item.AxeItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.MaceItem;
import net.minecraft.item.MiningToolItem;
import net.minecraft.item.RangedWeaponItem;
import net.minecraft.item.ShearsItem;
import net.minecraft.item.SwordItem;
import net.minecraft.item.TridentItem;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.screen.ScreenHandlerContext;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import static com.mimod.DragonRealmMod.id;

/**
 * Mejora de armas de +1 a +10 en la forja de mejora, gastando cristales de refinamiento. Cada nivel da +0,6 de daño
 * (cuerpo a cuerpo) o +6 % de daño de flecha (arcos y ballestas). Cuanto más alto, más fácil fallar; al fallar desde +3
 * el arma baja un nivel.
 */
public final class WeaponUpgrade {
    private WeaponUpgrade() {}

    public static final int MAX = 10;
    /** Probabilidad de pasar de +n a +n+1. */
    public static final float[] CHANCE = {1.0F, 1.0F, 0.9F, 0.8F, 0.7F, 0.6F, 0.5F, 0.4F, 0.3F, 0.2F};
    /** Desde este nivel, fallar baja uno. */
    public static final int SAFE = 3;
    public static final double DAMAGE_PER_LEVEL = 0.6;
    /** Velocidad de picado por nivel en picos, hachas, palas, azadas y tijeras (como Eficiencia: se suma a la herramienta). */
    public static final double MINING_PER_LEVEL = 1.5;
    private static final Identifier MODIFIER = id("weapon_upgrade");
    private static final Identifier MINING_MODIFIER = id("tool_upgrade");

    public static final ComponentType<Integer> LEVEL = Register.component("upgrade_level", Codec.intRange(0, MAX), PacketCodecs.VAR_INT);

    public enum Result { SUCCESS, FAIL, DOWNGRADE, MAXED, NOT_A_WEAPON, NO_CRYSTALS }

    public static final Block FORGE = Register.block("upgrade_forge",
            new ForgeBlock(AbstractBlock.Settings.create().mapColor(MapColor.IRON_GRAY).strength(5F, 1200F).requiresTool().sounds(BlockSoundGroup.ANVIL)));

    public static final ScreenHandlerType<ForgeScreenHandler> SCREEN_HANDLER = Register.window("upgrade_forge", ForgeScreenHandler::new);

    public static int level(ItemStack stack) {
        return stack.getOrDefault(LEVEL, 0);
    }

    public static boolean upgradable(ItemStack stack) {
        Item item = stack.getItem();
        return item instanceof SwordItem || item instanceof AxeItem || item instanceof TridentItem || item instanceof MaceItem
                || item instanceof RangedWeaponItem || item instanceof MiningToolItem || item instanceof ShearsItem
                || item instanceof Magic.StaffItem;
    }

    /** Cristales que cuesta pasar de +n al siguiente. */
    public static int cost(int level) {
        return 1 + level / 3;
    }

    /** Lo que da el nivel {@code from} y, si es distinto, lo que dará {@code to}. */
    public static Text bonus(ItemStack stack, int from, int to) {
        Item item = stack.getItem();
        String key = item instanceof RangedWeaponItem ? "arrows" : item instanceof Magic.StaffItem ? "spells"
                : (item instanceof MiningToolItem && !(item instanceof AxeItem)) || item instanceof ShearsItem ? "mining" : "damage";
        double step = switch (key) {
            case "arrows" -> 6;
            case "spells" -> 5;
            case "mining" -> MINING_PER_LEVEL;
            default -> DAMAGE_PER_LEVEL;
        };
        var number = AttributeModifiersComponent.DECIMAL_FORMAT;
        return Text.translatable("upgrade.mimod.bonus." + key, "+" + number.format(step * from) + (to > from ? " → +" + number.format(step * to) : ""));
    }

    /** Pone el nivel y su bonus de daño (cuerpo a cuerpo). */
    public static void setLevel(ItemStack stack, int level) {
        if (level <= 0) stack.remove(LEVEL);
        else stack.set(LEVEL, level);
        if (stack.getItem() instanceof RangedWeaponItem) return;
        AttributeModifiersComponent current = Gear.attributes(stack);
        AttributeModifiersComponent.Builder builder = AttributeModifiersComponent.builder();
        for (var entry : current.modifiers()) {
            if (!entry.modifier().id().equals(MODIFIER) && !entry.modifier().id().equals(MINING_MODIFIER)) builder.add(entry.attribute(), entry.modifier(), entry.slot());
        }
        boolean tool = stack.getItem() instanceof MiningToolItem || stack.getItem() instanceof ShearsItem;
        boolean weapon = !tool || stack.getItem() instanceof AxeItem;
        if (level > 0 && weapon) builder.add(EntityAttributes.GENERIC_ATTACK_DAMAGE,
                new EntityAttributeModifier(MODIFIER, DAMAGE_PER_LEVEL * level, EntityAttributeModifier.Operation.ADD_VALUE), AttributeModifierSlot.MAINHAND);
        if (level > 0 && tool) builder.add(EntityAttributes.PLAYER_MINING_EFFICIENCY,
                new EntityAttributeModifier(MINING_MODIFIER, MINING_PER_LEVEL * level, EntityAttributeModifier.Operation.ADD_VALUE), AttributeModifierSlot.MAINHAND);
        stack.set(DataComponentTypes.ATTRIBUTE_MODIFIERS, builder.build().withShowInTooltip(current.showInTooltip()));
    }

    /** Intenta mejorar el arma en la forja: {@code roll} es un número al azar de 0 a 1. */
    public static Result upgrade(PlayerEntity player, ItemStack stack, float roll) {
        return upgrade(player, stack, roll, ModItems.REFINING_CRYSTAL, cost(level(stack)), 0F, true);
    }

    /**
     * Mejora pagando {@code amount} de {@code payment}, con {@code bonus} de probabilidad extra; si {@code downgrade},
     * fallar desde +3 baja un nivel.
     */
    public static Result upgrade(PlayerEntity player, ItemStack stack, float roll, Item payment, int amount, float bonus, boolean downgrade) {
        if (!upgradable(stack)) return Result.NOT_A_WEAPON;
        int level = level(stack);
        if (level >= MAX) return Result.MAXED;
        if (!player.isCreative() && player.getInventory().count(payment) < amount) return Result.NO_CRYSTALS;
        if (!player.isCreative()) take(player, payment, amount);
        if (roll < CHANCE[level] + bonus) {
            setLevel(stack, level + 1);
            if (level + 1 == MAX && player instanceof ServerPlayerEntity sp) Titles.unlock(sp, Titles.Title.MASTER_SMITH);
            return Result.SUCCESS;
        }
        if (downgrade && level >= SAFE) {
            setLevel(stack, level - 1);
            return Result.DOWNGRADE;
        }
        return Result.FAIL;
    }

    /** Quita {@code amount} de {@code item} del inventario del jugador. */
    public static void take(PlayerEntity player, Item item, int amount) {
        for (int i = 0, left = amount; i < player.getInventory().size() && left > 0; i++) {
            ItemStack s = player.getInventory().getStack(i);
            if (!s.isOf(item)) continue;
            int n = Math.min(left, s.getCount());
            s.decrement(n);
            left -= n;
        }
    }

    public static class ForgeBlock extends Block {
        public ForgeBlock(Settings settings) {
            super(settings);
        }

        @Override
        protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
            if (!world.isClient) player.openHandledScreen(new SimpleNamedScreenHandlerFactory((syncId, inventory, p) ->
                    new ForgeScreenHandler(syncId, inventory, ScreenHandlerContext.create(world, pos)).take(inventory), getName()));
            return ActionResult.success(world.isClient);
        }
    }

    public static void init() {
        // Arcos y ballestas mejorados: +6 % de daño de flecha por nivel.
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (entity instanceof PersistentProjectileEntity arrow && arrow.getWeaponStack() != null && arrow.addCommandTag("mimod_upgrade_arrow")) {
                int level = level(arrow.getWeaponStack());
                if (level > 0) arrow.setDamage(arrow.getDamage() * (1 + 0.06 * level));
            }
        });
    }
}
