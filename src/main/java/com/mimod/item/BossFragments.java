package com.mimod.item;

import com.mimod.DragonRealmMod;
import com.mimod.Register;
import com.mimod.entity.BossBarSupport;
import com.mimod.world.ModSounds;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ArmorMaterial;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.recipe.Ingredient;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.mimod.DragonRealmMod.id;

/**
 * Fragmentos de jefe: cada uno de los 24 jefes suelta el suyo con un 20 % de probabilidad, ligado al jugador que le dio el último golpe
 * (solo él puede recogerlo; en el inventario de otro se cae). Los jefes debilitados no sueltan nada.
 * Con 6 fragmentos y la pieza de netherita se fabrica cada pieza de la armadura definitiva.
 */
public final class BossFragments {
    private BossFragments() {}

    public static final float CHANCE = 0.2F;
    /** Los 24 jefes, en el orden de las recetas (6 por pieza: casco, peto, grebas, botas). */
    public static final List<String> BOSSES = List.of(
            "void_titan", "cyclops_king", "sculk_queen", "void_lord", "archmage", "piglin_king",
            "castle_emperor", "leviathan", "abyssal_dragon", "corrupted_golem", "forge_lord", "lich_king",
            "cherry_guardian", "frost_queen", "naga", "dusk_lich", "minotaur_king", "hydra",
            "snow_queen", "dragon_matriarch", "scale_herald", "echo_guardian", "sculk_weaver", "abyssal_kraken");
    public static final Map<String, Item> FRAGMENTS = new LinkedHashMap<>();

    static {
        for (String boss : BOSSES) {
            FRAGMENTS.put(boss, Register.item(boss + "_fragment", new FragmentItem(new Item.Settings().rarity(Rarity.EPIC).fireproof())));
        }
    }

    public static final RegistryEntry<ArmorMaterial> ULTIMATE_MATERIAL = Registry.registerReference(Registries.ARMOR_MATERIAL,
            id("ultimate"), new ArmorMaterial(defense(), 30, SoundEvents.ITEM_ARMOR_EQUIP_NETHERITE,
                    () -> Ingredient.ofItems(Registries.ITEM.get(Identifier.ofVanilla("netherite_ingot"))),
                    List.of(new ArmorMaterial.Layer(id("ultimate"))), 5.0F, 0.25F));
    /** Casco, peto, grebas y botas definitivos: mejores que la netherita, no arden. */
    public static final List<Item> ULTIMATE_ARMOR = Gear.armor("ultimate", ULTIMATE_MATERIAL, 60, Rarity.EPIC, true);

    private static EnumMap<ArmorItem.Type, Integer> defense() {
        EnumMap<ArmorItem.Type, Integer> map = new EnumMap<>(ArmorItem.Type.class);
        map.put(ArmorItem.Type.BOOTS, 4);
        map.put(ArmorItem.Type.LEGGINGS, 8);
        map.put(ArmorItem.Type.CHESTPLATE, 10);
        map.put(ArmorItem.Type.HELMET, 4);
        map.put(ArmorItem.Type.BODY, 13);
        return map;
    }

    /** Lleva puestas las 4 piezas definitivas. */
    public static boolean wearsFullSet(LivingEntity entity) {
        return ULTIMATE_ARMOR.stream()
                .allMatch(piece -> entity.getEquippedStack(((ArmorItem) piece).getSlotType()).isOf(piece));
    }

    public static ItemStack bound(Item fragment, PlayerEntity owner) {
        ItemStack stack = new ItemStack(fragment);
        NbtCompound nbt = new NbtCompound();
        nbt.putUuid("Owner", owner.getUuid());
        nbt.putString("OwnerName", owner.getName().getString());
        stack.set(DataComponentTypes.CUSTOM_DATA, NbtComponent.of(nbt));
        return stack;
    }

    public static UUID owner(ItemStack stack) {
        NbtComponent data = stack.get(DataComponentTypes.CUSTOM_DATA);
        if (data == null) return null;
        NbtCompound nbt = data.copyNbt();
        return nbt.containsUuid("Owner") ? nbt.getUuid("Owner") : null;
    }

    /** Uno de los 24 jefes con fragmento. */
    private static boolean isBoss(LivingEntity entity) {
        var id = Registries.ENTITY_TYPE.getId(entity.getType());
        return id.getNamespace().equals(DragonRealmMod.MOD_ID) && FRAGMENTS.containsKey(id.getPath());
    }

    /** Suelta el fragmento del jefe si la tirada ({@code roll}, 0..1) sale por debajo del 20 %. Devuelve la entidad soltada o null. */
    public static ItemEntity drop(ServerWorld world, LivingEntity boss, Entity killer, float roll) {
        Item fragment = FRAGMENTS.get(Registries.ENTITY_TYPE.getId(boss.getType()).getPath());
        if (!isBoss(boss) || boss.getCommandTags().contains(BossBarSupport.WEAKENED) || !(killer instanceof ServerPlayerEntity player) || roll >= CHANCE) {
            return null;
        }
        ItemEntity item = new ItemEntity(world, boss.getX(), boss.getY() + 0.5, boss.getZ(), bound(fragment, player));
        item.setOwner(player.getUuid());
        item.setNeverDespawn();
        world.spawnEntity(item);
        player.sendMessage(Text.translatable("item.mimod.boss_fragment.dropped", fragment.getName()).formatted(Formatting.LIGHT_PURPLE), false);
        return item;
    }

    public static void init() {
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (!(entity.getWorld() instanceof ServerWorld world)) return;
            drop(world, entity, source.getAttacker(), world.random.nextFloat());
            if (isBoss(entity)) world.playSound(null, entity.getBlockPos(), ModSounds.BOSS_DEFEATED, SoundCategory.PLAYERS, 2F, 1F);
        });
    }

    public static List<Item> all() {
        List<Item> list = new ArrayList<>(FRAGMENTS.values());
        list.addAll(ULTIMATE_ARMOR);
        return list;
    }

    /** Fragmento ligado: en el inventario de otro jugador se cae al suelo (y solo su dueño puede recogerlo). */
    public static class FragmentItem extends Item {
        public FragmentItem(Settings settings) {
            super(settings);
        }

        @Override
        public void inventoryTick(ItemStack stack, World world, Entity entity, int slot, boolean selected) {
            if (world.isClient || !(entity instanceof PlayerEntity player) || player.isCreative()) return;
            UUID owner = owner(stack);
            if (owner == null || owner.equals(player.getUuid())) return;
            ItemEntity dropped = player.dropItem(stack.copy(), false, true);
            if (dropped != null) dropped.setOwner(owner);
            stack.setCount(0);
            player.sendMessage(Text.translatable("item.mimod.boss_fragment.not_yours").formatted(Formatting.RED), true);
        }

        @Override
        public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
            NbtComponent data = stack.get(DataComponentTypes.CUSTOM_DATA);
            if (data != null && data.copyNbt().contains("OwnerName")) {
                tooltip.add(Text.translatable("item.mimod.boss_fragment.owner", data.copyNbt().getString("OwnerName")).formatted(Formatting.GRAY));
            }
            tooltip.add(Text.translatable("item.mimod.boss_fragment.desc").formatted(Formatting.DARK_PURPLE));
        }
    }
}
