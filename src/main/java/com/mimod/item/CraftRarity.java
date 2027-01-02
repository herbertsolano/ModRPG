package com.mimod.item;

import com.mimod.DragonRealmMod;
import com.mimod.Register;
import com.mimod.artifact.ArtifactItem;
import com.mimod.config.ServerConfig;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.component.ComponentType;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.AttributeModifierSlot;
import net.minecraft.component.type.AttributeModifiersComponent;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.AxeItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SwordItem;
import net.minecraft.loot.context.LootContext;
import net.minecraft.loot.function.LootFunction;
import net.minecraft.loot.function.LootFunctionType;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.random.Random;

import java.util.ArrayList;
import java.util.List;

import static com.mimod.DragonRealmMod.id;

/**
 * Rareza de fabricación: todo objeto no apilable fabricado (mesa de trabajo o herrería) recibe una al azar.
 * Más rareza = menos enfriamiento de las habilidades y más probabilidad de que una espada fabricada tenga habilidad.
 * Se sube con el Cristal de refinamiento (si la espada no tenía habilidad, se vuelve a tirar con la nueva rareza).
 */
public enum CraftRarity {
    COMMON(Formatting.WHITE, 50, 1.0F, 0.25F),
    UNCOMMON(Formatting.GREEN, 28, 0.85F, 0.45F),
    RARE(Formatting.AQUA, 14, 0.7F, 0.7F),
    EPIC(Formatting.LIGHT_PURPLE, 6, 0.55F, 1.0F),
    MYTHIC(Formatting.GOLD, 2, 0.4F, 1.0F);

    public static final ComponentType<Integer> COMPONENT = Register.component("craft_rarity", Codec.intRange(0, 4), PacketCodecs.VAR_INT);
    /** Si la espada tiene habilidad de clic derecho. Sin el componente (botín, creativo, espadas antiguas) sí la tiene. */
    public static final ComponentType<Boolean> ABILITY = Register.component("has_ability", Codec.BOOL, PacketCodecs.BOOL);
    private static final int TOTAL_WEIGHT = 100;

    public final Formatting color;
    public final int weight;
    public final float cooldownMultiplier;
    public final float abilityChance;

    CraftRarity(Formatting color, int weight, float cooldownMultiplier, float abilityChance) {
        this.color = color;
        this.weight = weight;
        this.cooldownMultiplier = cooldownMultiplier;
        this.abilityChance = abilityChance;
    }

    public static boolean hasAbility(ItemStack stack) {
        return stack.getOrDefault(ABILITY, true);
    }

    /** Tira la habilidad de una espada según su rareza actual. */
    private static void rollAbility(ItemStack stack, Random random) {
        if (SwordAbilities.of(stack.getItem()) == null) return;
        stack.set(ABILITY, random.nextFloat() < of(stack).abilityChance);
        if (hasAbility(stack)) SwordAbilities.roll(stack, random, false);
    }

    public Text label() {
        return Text.translatable("rarity.mimod." + name().toLowerCase()).formatted(color, Formatting.BOLD);
    }

    public static CraftRarity of(ItemStack stack) {
        return values()[stack.getOrDefault(COMPONENT, 0)];
    }

    public static boolean canHave(ItemStack stack) {
        return !stack.isEmpty() && stack.getMaxCount() == 1;
    }

    public static CraftRarity roll(Random random) {
        int r = random.nextInt(TOTAL_WEIGHT);
        for (CraftRarity rarity : values()) {
            if ((r -= rarity.weight) < 0) return rarity;
        }
        return COMMON;
    }

    /** Llamado al fabricar: no cambia la rareza que ya tenga (p. ej. diamante → netherita en la herrería). */
    public static void assignOnCraft(ItemStack stack, Random random) {
        if (canHave(stack) && !stack.contains(COMPONENT)) set(stack, roll(random), random);
    }

    /** Pone la rareza, tira la habilidad (espadas) y los atributos al azar (equipo). */
    public static void set(ItemStack stack, CraftRarity rarity, Random random) {
        stack.set(COMPONENT, rarity.ordinal());
        rollAbility(stack, random);
        rollAffixes(stack, random);
    }

    // ------------------------------------------------------------------ atributos al azar
    /** Atributo posible: valor base por cada objeto, que crece un 25 % por nivel de rareza. */
    public record Affix(RegistryEntry<EntityAttribute> attribute, double base, EntityAttributeModifier.Operation op) {}

    private static Affix add(RegistryEntry<EntityAttribute> a, double base) {
        return new Affix(a, base, EntityAttributeModifier.Operation.ADD_VALUE);
    }

    private static Affix pct(RegistryEntry<EntityAttribute> a, double base) {
        return new Affix(a, base, EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE);
    }

    public static final List<Affix> WEAPON = List.of(add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 1.0), pct(EntityAttributes.GENERIC_ATTACK_SPEED, 0.06),
            pct(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.04), add(EntityAttributes.GENERIC_MAX_HEALTH, 2), add(EntityAttributes.GENERIC_LUCK, 1),
            add(EntityAttributes.GENERIC_ATTACK_KNOCKBACK, 0.4));
    public static final List<Affix> ARMOR = List.of(add(EntityAttributes.GENERIC_ARMOR, 1.0), add(EntityAttributes.GENERIC_ARMOR_TOUGHNESS, 0.5),
            add(EntityAttributes.GENERIC_MAX_HEALTH, 2), pct(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.03),
            add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 0.05), add(EntityAttributes.GENERIC_LUCK, 0.5));
    public static final List<Affix> TOOL = List.of(add(EntityAttributes.PLAYER_MINING_EFFICIENCY, 2), pct(EntityAttributes.PLAYER_BLOCK_BREAK_SPEED, 0.08),
            add(EntityAttributes.PLAYER_BLOCK_INTERACTION_RANGE, 0.5), add(EntityAttributes.GENERIC_LUCK, 1), pct(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.03));
    public static final List<Affix> RANGED = List.of(add(EntityAttributes.GENERIC_LUCK, 1), pct(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.04),
            add(EntityAttributes.GENERIC_MAX_HEALTH, 2), add(EntityAttributes.GENERIC_ARMOR, 1));

    /** Equipo que recibe atributos: armas, herramientas, armaduras, arcos y escudos. */
    public static boolean isGear(ItemStack stack) {
        Item item = stack.getItem();
        return item instanceof ToolItem || item instanceof ArmorItem || item instanceof RangedWeaponItem || item instanceof TridentItem
                || item instanceof MaceItem || item instanceof ShieldItem;
    }

    private static List<Affix> poolFor(Item item) {
        if (item instanceof ArmorItem || item instanceof ShieldItem) return ARMOR;
        if (item instanceof SwordItem || item instanceof AxeItem || item instanceof TridentItem || item instanceof MaceItem) return WEAPON;
        if (item instanceof RangedWeaponItem) return RANGED;
        return TOOL;
    }

    private static AttributeModifierSlot slotFor(Item item) {
        if (item instanceof ArmorItem armor) return AttributeModifierSlot.forEquipmentSlot(armor.getSlotType());
        if (item instanceof ShieldItem) return AttributeModifierSlot.OFFHAND;
        return AttributeModifierSlot.MAINHAND;
    }

    public static boolean isAffix(EntityAttributeModifier modifier) {
        return modifier.id().getNamespace().equals(DragonRealmMod.MOD_ID) && modifier.id().getPath().startsWith("affix_");
    }

    /** Cuenta los atributos al azar que lleva el objeto. */
    public static int affixCount(ItemStack stack) {
        AttributeModifiersComponent comp = stack.get(DataComponentTypes.ATTRIBUTE_MODIFIERS);
        return comp == null ? 0 : (int) comp.modifiers().stream().filter(e -> isAffix(e.modifier())).count();
    }

    /** Quita los atributos al azar anteriores y tira tantos como el nivel de rareza (común 0 … mítico 4). */
    public static void rollAffixes(ItemStack stack, Random random) {
        if (!isGear(stack)) return;
        AttributeModifiersComponent old = Gear.attributes(stack);
        AttributeModifiersComponent.Builder builder = AttributeModifiersComponent.builder();
        for (var entry : old.modifiers()) if (!isAffix(entry.modifier())) builder.add(entry.attribute(), entry.modifier(), entry.slot());
        CraftRarity rarity = of(stack);
        List<Affix> pool = new ArrayList<>(poolFor(stack.getItem()));
        AttributeModifierSlot slot = slotFor(stack.getItem());
        for (int i = 0; i < rarity.ordinal() && !pool.isEmpty(); i++) {
            Affix affix = pool.remove(random.nextInt(pool.size()));
            double value = affix.base() * (1 + 0.25 * rarity.ordinal()) * (0.75 + 0.5 * random.nextDouble());
            value = affix.op() == EntityAttributeModifier.Operation.ADD_VALUE ? Math.round(value * 10) / 10.0 : Math.round(value * 100) / 100.0;
            builder.add(affix.attribute(), new EntityAttributeModifier(id("affix_" + i + "_" + slot.asString()), value, affix.op()), slot);
        }
        stack.set(DataComponentTypes.ATTRIBUTE_MODIFIERS, builder.build().withShowInTooltip(old.showInTooltip()));
    }

    // ------------------------------------------------------------------ rareza en el botín
    /** Función de botín: el equipo de cofres y monstruos sale con rareza y atributos al azar. */
    public static final LootFunction LOOT_RARITY = new LootFunction() {
        @Override
        public LootFunctionType<? extends LootFunction> getType() {
            return LOOT_RARITY_TYPE;
        }

        @Override
        public ItemStack apply(ItemStack stack, LootContext context) {
            rollLoot(stack, context.getRandom());
            return stack;
        }
    };
    public static final LootFunctionType<LootFunction> LOOT_RARITY_TYPE = Registry.register(Registries.LOOT_FUNCTION_TYPE,
            id("random_rarity"), new LootFunctionType<>(MapCodec.unit(() -> LOOT_RARITY)));

    /** Da rareza al equipo de botín que aún no la tenga. */
    public static void rollLoot(ItemStack stack, Random random) {
        if ((isGear(stack) || stack.getItem() instanceof ArtifactItem) && !stack.contains(COMPONENT)) set(stack, roll(random), random);
    }

    /** Sube un nivel; devuelve false si ya es mítica o no admite rareza. Una espada sin habilidad vuelve a tirarla; con habilidad
     * tira otra y se queda con ella si no es de categoría más baja. */
    public static boolean upgrade(ItemStack stack, Random random) {
        if (!canHave(stack) || of(stack) == MYTHIC) return false;
        stack.set(COMPONENT, of(stack).ordinal() + 1);
        if (!hasAbility(stack)) rollAbility(stack, random);
        else SwordAbilities.roll(stack, random, true);
        rollAffixes(stack, random);
        return true;
    }

    static void init() {
        LootTableEvents.MODIFY.register((key, builder, source, registries) -> builder.apply(() -> LOOT_RARITY));
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTicks() % 20 == 0) for (var player : server.getPlayerManager().getPlayerList()) {
                for (int i = 0; i < player.getInventory().size(); i++) Gear.repairAttributes(player.getInventory().getStack(i));
                applyCarriedHealth(player);
            }
        });
    }

    public static final Identifier CARRIED_HEALTH = id("carried_health");

    /** Vida extra de armas y herramientas que llevas en el inventario (la de la mano ya cuenta sola). */
    public static double carriedHealth(PlayerEntity player) {
        double total = 0;
        var inv = player.getInventory();
        for (int i = 0; i < inv.main.size(); i++) {
            if (i == inv.selectedSlot) continue;
            ItemStack stack = inv.main.get(i);
            if (stack.isEmpty() || stack.getItem() instanceof ArmorItem) continue;
            for (var entry : stack.getOrDefault(DataComponentTypes.ATTRIBUTE_MODIFIERS, AttributeModifiersComponent.DEFAULT).modifiers())
                if (entry.attribute().equals(EntityAttributes.GENERIC_MAX_HEALTH) && entry.slot().matches(EquipmentSlot.MAINHAND)
                        && entry.modifier().operation() == EntityAttributeModifier.Operation.ADD_VALUE)
                    total += entry.modifier().value();
        }
        return total;
    }

    public static void applyCarriedHealth(PlayerEntity player) {
        var attr = player.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
        if (attr == null) return;
        double amount = Math.min(carriedHealth(player),
                2 * ServerConfig.get(ServerConfig.Option.CARRIED_HEARTS));
        var current = attr.getModifier(CARRIED_HEALTH);
        if (current != null && current.value() == amount) return;
        attr.removeModifier(CARRIED_HEALTH);
        if (amount > 0) attr.addTemporaryModifier(new EntityAttributeModifier(CARRIED_HEALTH, amount, EntityAttributeModifier.Operation.ADD_VALUE));
        if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
    }

    /** Cristal de refinamiento: sube la rareza de lo que lleves en la otra mano. */
    static boolean refine(ServerPlayerEntity player, ItemStack crystal) {
        ItemStack target = UseItem.other(player, crystal);
        if (!canHave(target) || of(target) == MYTHIC) return UseItem.refuse(player, "message.mimod.refine_fail");
        upgrade(target, player.getRandom());
        player.getWorld().playSound(null, player.getBlockPos(), SoundEvents.BLOCK_AMETHYST_BLOCK_RESONATE, SoundCategory.PLAYERS, 1.0F, 1.2F);
        player.sendMessage(Text.translatable("message.mimod.refined", of(target).label()), true);
        return true;
    }
}
