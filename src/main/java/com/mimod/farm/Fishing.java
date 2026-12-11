package com.mimod.farm;

import com.mimod.DragonRealmMod;
import com.mimod.mixin.FishingBobberAccessor;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.component.ComponentType;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.FishingBobberEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.loot.LootTables;
import net.minecraft.loot.condition.LootCondition;
import net.minecraft.loot.context.LootContext;
import net.minecraft.loot.context.LootContextParameters;
import net.minecraft.loot.function.ConditionalLootFunction;
import net.minecraft.loot.function.LootFunctionType;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.BiomeTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeKeys;

/** Pesca de verdad: peces propios de cada bioma y dimensión, peces legendarios y cañas mejorables
 *  (caña vanilla con el componente {@code mimod:rod_tier}: 1 hierro, 2 diamante, 3 netherita; recetas de herrería). */
public final class Fishing {
    private Fishing() {}

    /** Sitios de pesca: una dimensión (o el mundo normal con un tipo de agua). */
    public enum Water { RIVER, SWAMP, JUNGLE, OCEAN, FROZEN, WARM, LAKE, CAVE, SEA_ABYSS, SKY_REALM, DRAGON_REALM, VOID_LANDS, SCULK_ABYSS, THE_END, OTHER }

    public static final Map<Water, List<Item>> FISH = new LinkedHashMap<>();
    public static final Map<Water, Item> LEGENDARY = new LinkedHashMap<>();
    public static final List<Item> ALL = new ArrayList<>();

    public static final ComponentType<Integer> ROD_TIER = Registry.register(Registries.DATA_COMPONENT_TYPE, id("rod_tier"),
            ComponentType.<Integer>builder().codec(Codec.intRange(0, 3)).packetCodec(PacketCodecs.VAR_INT).build());

    static {
        fish(Water.RIVER, "trout", 3);
        fish(Water.SWAMP, "catfish", 4);
        fish(Water.JUNGLE, "piranha", 3);
        fish(Water.OCEAN, "tuna", 5);
        fish(Water.FROZEN, "ice_fish", 3);
        fish(Water.WARM, "sunfish", 3);
        fish(Water.LAKE, "carp", 3);
        fish(Water.CAVE, "cave_fish", 3);
        fish(Water.SEA_ABYSS, "abyss_eel", 5);
        fish(Water.SEA_ABYSS, "lantern_fish", 3);
        fish(Water.SKY_REALM, "cloud_koi", 4);
        fish(Water.DRAGON_REALM, "ember_carp", 4);
        fish(Water.VOID_LANDS, "void_fish", 4);
        fish(Water.SCULK_ABYSS, "echo_fish", 4);
        fish(Water.THE_END, "ender_fish", 4);
        Item koi = legendary("golden_koi", new StatusEffectInstance(StatusEffects.REGENERATION, 600, 1), new StatusEffectInstance(StatusEffects.ABSORPTION, 2400, 2));
        Item king = legendary("abyss_king_eel", new StatusEffectInstance(StatusEffects.WATER_BREATHING, 6000), new StatusEffectInstance(StatusEffects.CONDUIT_POWER, 6000));
        Item star = legendary("star_fish", new StatusEffectInstance(StatusEffects.SLOW_FALLING, 3600), new StatusEffectInstance(StatusEffects.JUMP_BOOST, 3600, 1));
        Item flame = legendary("flame_salmon", new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 6000), new StatusEffectInstance(StatusEffects.STRENGTH, 2400, 1));
        for (Water w : List.of(Water.RIVER, Water.SWAMP, Water.JUNGLE, Water.OCEAN, Water.FROZEN, Water.WARM, Water.LAKE, Water.CAVE)) LEGENDARY.put(w, koi);
        LEGENDARY.put(Water.SEA_ABYSS, king);
        LEGENDARY.put(Water.SCULK_ABYSS, king);
        LEGENDARY.put(Water.SKY_REALM, star);
        LEGENDARY.put(Water.THE_END, star);
        LEGENDARY.put(Water.VOID_LANDS, star);
        LEGENDARY.put(Water.DRAGON_REALM, flame);
    }

    private static Identifier id(String name) {
        return Identifier.of(DragonRealmMod.MOD_ID, name);
    }

    private static void fish(Water water, String name, int nutrition) {
        Item item = Registry.register(Registries.ITEM, id(name), new Item(new Item.Settings()
                .food(new FoodComponent.Builder().nutrition(nutrition).saturationModifier(0.4F).build())));
        FISH.computeIfAbsent(water, w -> new ArrayList<>()).add(item);
        ALL.add(item);
    }

    private static Item legendary(String name, StatusEffectInstance... effects) {
        FoodComponent.Builder food = new FoodComponent.Builder().nutrition(8).saturationModifier(1.0F).alwaysEdible();
        for (StatusEffectInstance effect : effects) food.statusEffect(effect, 1.0F);
        Item item = Registry.register(Registries.ITEM, id(name), new Item(new Item.Settings().rarity(Rarity.EPIC).maxCount(16).food(food.build())));
        ALL.add(item);
        return item;
    }

    /** Qué agua es esta: por dimensión y, en el mundo normal, por bioma y profundidad. */
    public static Water water(World world, BlockPos pos) {
        String dim = world.getRegistryKey().getValue().getPath();
        switch (dim) {
            case "sea_abyss": return Water.SEA_ABYSS;
            case "sky_realm": return Water.SKY_REALM;
            case "dragon_realm": return Water.DRAGON_REALM;
            case "void_lands": return Water.VOID_LANDS;
            case "sculk_abyss": return Water.SCULK_ABYSS;
            case "the_end": return Water.THE_END;
            case "overworld": break;
            default: return Water.OTHER;
        }
        if (pos.getY() < 30) return Water.CAVE;
        RegistryEntry<Biome> biome = world.getBiome(pos);
        if (biome.value().getTemperature() < 0.15F) return Water.FROZEN;
        if (biome.isIn(BiomeTags.IS_RIVER)) return Water.RIVER;
        if (biome.matchesKey(BiomeKeys.SWAMP) || biome.matchesKey(BiomeKeys.MANGROVE_SWAMP)) return Water.SWAMP;
        if (biome.isIn(BiomeTags.IS_JUNGLE)) return Water.JUNGLE;
        if (biome.matchesKey(BiomeKeys.WARM_OCEAN) || biome.matchesKey(BiomeKeys.LUKEWARM_OCEAN) || biome.isIn(BiomeTags.IS_BEACH)) return Water.WARM;
        if (biome.isIn(BiomeTags.IS_OCEAN)) return Water.OCEAN;
        return Water.LAKE;
    }

    public static int tier(ItemStack rod) {
        return rod == null ? 0 : rod.getOrDefault(ROD_TIER, 0);
    }

    /** Probabilidad de pez legendario por captura de pez: 0 sin caña mejorada a diamante (nivel 2). */
    public static float legendaryChance(int tier) {
        return tier < 2 ? 0F : 0.02F * tier;
    }

    /** Pez local (o legendario) para una captura; vacío = se queda el pez vanilla. */
    public static ItemStack catchFish(World world, BlockPos pos, int tier, Random random) {
        Water water = water(world, pos);
        Item legendary = LEGENDARY.get(water);
        if (legendary != null && random.nextFloat() < legendaryChance(tier)) return new ItemStack(legendary);
        List<Item> local = FISH.get(water);
        if (local == null || random.nextFloat() > 0.5F + 0.1F * tier) return ItemStack.EMPTY;
        return new ItemStack(local.get(random.nextInt(local.size())), tier >= 3 && random.nextFloat() < 0.3F ? 2 : 1);
    }

    /** Función de botín que cambia el pez vanilla por el de este sitio (se añade a minecraft:gameplay/fishing/fish). */
    public static class LocalFish extends ConditionalLootFunction {
        public static final MapCodec<LocalFish> CODEC = RecordCodecBuilder.mapCodec(i -> addConditionsField(i).apply(i, LocalFish::new));

        protected LocalFish(List<LootCondition> conditions) {
            super(conditions);
        }

        @Override
        public LootFunctionType<LocalFish> getType() {
            return LOCAL_FISH;
        }

        @Override
        protected ItemStack process(ItemStack stack, LootContext context) {
            Vec3d origin = context.get(LootContextParameters.ORIGIN);
            if (origin == null) return stack;
            ItemStack fish = catchFish(context.getWorld(), BlockPos.ofFloored(origin), tier(context.get(LootContextParameters.TOOL)), context.getRandom());
            return fish.isEmpty() ? stack : fish;
        }
    }

    public static final LootFunctionType<LocalFish> LOCAL_FISH = Registry.register(Registries.LOOT_FUNCTION_TYPE, id("local_fish"),
            new LootFunctionType<>(LocalFish.CODEC));

    /** Cada nivel de caña acorta la espera como un nivel de Atracción (5 s), hasta 20 s en total. */
    public static int waitReduction(int vanillaTicks, int tier) {
        return Math.min(400, vanillaTicks + tier * 100);
    }

    public static void init() {
        LootTableEvents.MODIFY.register((key, builder, source, registries) -> {
            if (key.equals(LootTables.FISHING_FISH_GAMEPLAY)) builder.apply(new LocalFish(List.of()));
        });
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (!(entity instanceof FishingBobberEntity bobber) || !(bobber.getOwner() instanceof PlayerEntity player)) return;
            ItemStack rod = player.getMainHandStack().isOf(Items.FISHING_ROD) ? player.getMainHandStack() : player.getOffHandStack();
            int tier = tier(rod);
            if (tier > 0) {
                FishingBobberAccessor accessor = (FishingBobberAccessor) bobber;
                accessor.mimod$setWaitTimeReductionTicks(waitReduction(accessor.mimod$getWaitTimeReductionTicks(), tier));
            }
        });
    }

    /** Peces que se pueden sacar aquí (para el test y el bestiario). */
    public static List<Item> catchable(ServerWorld world, BlockPos pos) {
        return FISH.getOrDefault(water(world, pos), List.of());
    }
}
