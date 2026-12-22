package com.mimod.farm;

import com.mimod.DragonRealmMod;
import com.mojang.serialization.MapCodec;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectionContext;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.CropBlock;
import net.minecraft.block.LeavesBlock;
import net.minecraft.block.MapColor;
import net.minecraft.block.PillarBlock;
import net.minecraft.block.PlantBlock;
import net.minecraft.block.SaplingBlock;
import net.minecraft.block.SaplingGenerator;
import net.minecraft.block.enums.NoteBlockInstrument;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.AliasedBlockItem;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.BiomeTags;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.Identifier;
import net.minecraft.util.UseAction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldView;
import net.minecraft.world.biome.BiomeKeys;
import net.minecraft.world.gen.GenerationStep;

/**
 * Agricultura, plantas medicinales y árboles nuevos: seis hortalizas (también silvestres), tres hierbas que curan,
 * el remedio de hierbas, comidas con los cultivos, el arce y el roble gigante en los bosques.
 */
public final class Farming {
    private Farming() {}

    private static Identifier id(String name) {
        return Identifier.of(DragonRealmMod.MOD_ID, name);
    }

    private static <T extends Item> T item(String name, T item) {
        ITEMS.add(item);
        return Registry.register(Registries.ITEM, id(name), item);
    }

    private static <T extends Block> T block(String name, T block) {
        return Registry.register(Registries.BLOCK, id(name), block);
    }

    public static final List<Item> ITEMS = new ArrayList<>();

    // ---------------------------------------------------------------- hortalizas
    public enum Crop {
        TOMATO(3, 0.6F), ONION(2, 0.4F), LETTUCE(2, 0.3F), CORN(3, 0.6F), GARLIC(1, 0.3F), CHILI(1, 0.2F),
        STRAWBERRY(2, 0.4F), CUCUMBER(2, 0.3F), EGGPLANT(3, 0.5F), BELL_PEPPER(2, 0.4F), PEANUT(2, 0.5F);

        public final int nutrition;
        public final float saturation;
        public CropPlant block;
        public Item seeds, produce;

        Crop(int nutrition, float saturation) {
            this.nutrition = nutrition;
            this.saturation = saturation;
        }

        public String key() {
            return name().toLowerCase();
        }
    }

    /** Hortaliza: se cultiva en tierra arada; madura también puede vivir sobre tierra o hierba (las silvestres). */
    public static class CropPlant extends CropBlock {
        private final Crop crop;

        public CropPlant(Crop crop, Settings settings) {
            super(settings);
            this.crop = crop;
        }

        @Override
        public MapCodec<? extends CropBlock> getCodec() {
            return createCodec(s -> new CropPlant(crop, s));
        }

        @Override
        protected ItemConvertible getSeedsItem() {
            return crop.seeds;
        }

        @Override
        protected boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
            if (isMature(state) && world.getBlockState(pos.down()).isIn(BlockTags.DIRT)) return true;
            return super.canPlaceAt(state, world, pos);
        }
    }

    static {
        for (Crop crop : Crop.values()) {
            crop.block = block(crop.key() + "_crop", new CropPlant(crop, AbstractBlock.Settings.create().mapColor(MapColor.DARK_GREEN)
                    .noCollision().ticksRandomly().breakInstantly().sounds(BlockSoundGroup.CROP).pistonBehavior(PistonBehavior.DESTROY)));
            crop.seeds = item(crop.key() + "_seeds", new AliasedBlockItem(crop.block, new Item.Settings()));
            FoodComponent.Builder food = new FoodComponent.Builder().nutrition(crop.nutrition).saturationModifier(crop.saturation);
            if (crop == Crop.CHILI) food.statusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 200), 1F);
            if (crop == Crop.GARLIC) food.statusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 200), 1F);
            crop.produce = item(crop.key(), new Item(new Item.Settings().food(food.build())));
        }
    }

    // ---------------------------------------------------------------- plantas medicinales
    /** Planta medicinal: crece en hierba/tierra (la sábila también en arena). */
    public static class HerbPlant extends PlantBlock {
        private final boolean sand;

        public HerbPlant(boolean sand, Settings settings) {
            super(settings);
            this.sand = sand;
        }

        @Override
        protected MapCodec<? extends PlantBlock> getCodec() {
            return createCodec(s -> new HerbPlant(sand, s));
        }

        @Override
        protected boolean canPlantOnTop(BlockState floor, BlockView world, BlockPos pos) {
            return super.canPlantOnTop(floor, world, pos) || sand && floor.isIn(BlockTags.SAND);
        }
    }

    /** Hierba que se come cruda: quita los efectos que cura y da los suyos (la sábila apaga el fuego). */
    public static class HerbItem extends BlockItem {
        private final Predicate<StatusEffectInstance> cures;

        public HerbItem(Block block, Predicate<StatusEffectInstance> cures, Settings settings) {
            super(block, settings);
            this.cures = cures;
        }

        @Override
        public ItemStack finishUsing(ItemStack stack, World world, LivingEntity user) {
            if (!world.isClient) {
                cure(user, cures);
                if (getBlock() == ALOE) user.extinguish();
            }
            return super.finishUsing(stack, world, user);
        }

        @Override
        public void appendTooltip(ItemStack stack, TooltipContext context, List<net.minecraft.text.Text> tooltip, net.minecraft.item.tooltip.TooltipType type) {
            tooltip.add(net.minecraft.text.Text.translatable(getTranslationKey() + ".desc").formatted(net.minecraft.util.Formatting.GRAY));
        }
    }

    static void cure(LivingEntity user, Predicate<StatusEffectInstance> which) {
        for (StatusEffectInstance effect : List.copyOf(user.getStatusEffects())) {
            if (which.test(effect)) user.removeStatusEffect(effect.getEffectType());
        }
    }

    private static Block herb(String name, boolean sand) {
        return block(name, new HerbPlant(sand, AbstractBlock.Settings.create().mapColor(MapColor.DARK_GREEN).noCollision().breakInstantly()
                .sounds(BlockSoundGroup.GRASS).offset(AbstractBlock.OffsetType.XZ).pistonBehavior(PistonBehavior.DESTROY)));
    }

    public static final Block HEALING_HERB = herb("healing_herb", false);
    public static final Block CHAMOMILE = herb("chamomile", false);
    public static final Block ALOE = herb("aloe", true);

    public static final Item HEALING_HERB_ITEM = item("healing_herb", new HerbItem(HEALING_HERB, e -> false, new Item.Settings()
            .food(new FoodComponent.Builder().nutrition(1).saturationModifier(0.2F).alwaysEdible().snack()
                    .statusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 100), 1F).build())));
    public static final Item CHAMOMILE_ITEM = item("chamomile", new HerbItem(CHAMOMILE,
            e -> e.getEffectType() == StatusEffects.POISON || e.getEffectType() == StatusEffects.NAUSEA, new Item.Settings()
            .food(new FoodComponent.Builder().nutrition(1).saturationModifier(0.2F).alwaysEdible().snack().build())));
    public static final Item ALOE_ITEM = item("aloe", new HerbItem(ALOE, e -> false, new Item.Settings()
            .food(new FoodComponent.Builder().nutrition(1).saturationModifier(0.1F).alwaysEdible().snack()
                    .statusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 300), 1F).build())));

    // Plantas medicinales más fuertes (crecen en menos sitios).
    public static final Block GINSENG = herb("ginseng", false);
    public static final Block LAVENDER = herb("lavender", false);
    public static final Block MINT = herb("mint", false);
    public static final Block ECHINACEA = herb("echinacea", false);
    public static final Block MANDRAKE = herb("mandrake", false);
    public static final List<Block> STRONG_HERBS = List.of(GINSENG, LAVENDER, MINT, ECHINACEA, MANDRAKE);

    private static Item strongHerb(String name, Block block, Predicate<StatusEffectInstance> cures, StatusEffectInstance... effects) {
        FoodComponent.Builder food = new FoodComponent.Builder().nutrition(1).saturationModifier(0.3F).alwaysEdible().snack();
        for (StatusEffectInstance effect : effects) food.statusEffect(effect, 1F);
        return item(name, new HerbItem(block, cures, new Item.Settings().food(food.build())));
    }

    private static Predicate<StatusEffectInstance> curesAny(List<RegistryEntry<StatusEffect>> effects) {
        return e -> effects.contains(e.getEffectType());
    }

    /** Ginseng: fuerza y dos corazones extra. */
    public static final Item GINSENG_ITEM = strongHerb("ginseng", GINSENG, e -> false,
            new StatusEffectInstance(StatusEffects.STRENGTH, 600), new StatusEffectInstance(StatusEffects.HEALTH_BOOST, 1200));
    /** Lavanda: quita ceguera, oscuridad, lentitud, debilidad y fatiga; da resistencia. */
    public static final Item LAVENDER_ITEM = strongHerb("lavender", LAVENDER, curesAny(List.of(StatusEffects.BLINDNESS, StatusEffects.DARKNESS,
            StatusEffects.SLOWNESS, StatusEffects.WEAKNESS, StatusEffects.MINING_FATIGUE)), new StatusEffectInstance(StatusEffects.RESISTANCE, 600));
    /** Menta: quita hambre y náusea; da velocidad II y prisa. */
    public static final Item MINT_ITEM = strongHerb("mint", MINT, curesAny(List.of(StatusEffects.HUNGER, StatusEffects.NAUSEA)),
            new StatusEffectInstance(StatusEffects.SPEED, 900, 1), new StatusEffectInstance(StatusEffects.HASTE, 600));
    /** Equinácea: quita veneno y marchitamiento; da absorción II y regeneración. */
    public static final Item ECHINACEA_ITEM = strongHerb("echinacea", ECHINACEA, curesAny(List.of(StatusEffects.POISON, StatusEffects.WITHER)),
            new StatusEffectInstance(StatusEffects.ABSORPTION, 1200, 1), new StatusEffectInstance(StatusEffects.REGENERATION, 200));
    /** Mandrágora (rara): quita todo lo malo, regeneración II, resistencia II y visión nocturna, pero marea un poco. */
    public static final Item MANDRAKE_ITEM = strongHerb("mandrake", MANDRAKE, e -> e.getEffectType().value().getCategory() == StatusEffectCategory.HARMFUL,
            new StatusEffectInstance(StatusEffects.REGENERATION, 300, 1), new StatusEffectInstance(StatusEffects.RESISTANCE, 600, 1),
            new StatusEffectInstance(StatusEffects.NIGHT_VISION, 3600), new StatusEffectInstance(StatusEffects.NAUSEA, 100));

    /** Remedio de hierbas: se bebe; cura vida, quita todos los efectos malos y da sus efectos (por defecto 8 de vida y regeneración II). */
    public static class RemedyItem extends Item {
        private final float heal;
        private final List<StatusEffectInstance> effects;

        public RemedyItem(Settings settings) {
            this(settings, 8F, List.of(new StatusEffectInstance(StatusEffects.REGENERATION, 200, 1)));
        }

        public RemedyItem(Settings settings, float heal, List<StatusEffectInstance> effects) {
            super(settings);
            this.heal = heal;
            this.effects = effects;
        }

        @Override
        public void appendTooltip(ItemStack stack, TooltipContext context, List<net.minecraft.text.Text> tooltip, net.minecraft.item.tooltip.TooltipType type) {
            tooltip.add(net.minecraft.text.Text.translatable(getTranslationKey() + ".desc").formatted(net.minecraft.util.Formatting.GRAY));
        }

        @Override
        public ItemStack finishUsing(ItemStack stack, World world, LivingEntity user) {
            if (!world.isClient) {
                cure(user, e -> e.getEffectType().value().getCategory() == StatusEffectCategory.HARMFUL);
                user.heal(heal);
                for (StatusEffectInstance effect : effects) user.addStatusEffect(new StatusEffectInstance(effect));
            }
            if (user instanceof PlayerEntity player && player.getAbilities().creativeMode) return stack;
            stack.decrement(1);
            if (stack.isEmpty()) return new ItemStack(Items.GLASS_BOTTLE);
            if (user instanceof PlayerEntity player) player.getInventory().offerOrDrop(new ItemStack(Items.GLASS_BOTTLE));
            return stack;
        }

        @Override
        public int getMaxUseTime(ItemStack stack, LivingEntity user) {
            return 32;
        }

        @Override
        public UseAction getUseAction(ItemStack stack) {
            return UseAction.DRINK;
        }

        @Override
        public net.minecraft.util.TypedActionResult<ItemStack> use(World world, PlayerEntity user, net.minecraft.util.Hand hand) {
            return net.minecraft.item.ItemUsage.consumeHeldItem(world, user, hand);
        }
    }

    public static final Item HERBAL_REMEDY = item("herbal_remedy", new RemedyItem(new Item.Settings().maxCount(16)));
    /** Elixir de hierbas (las 5 plantas fuertes): 16 de vida, regeneración II, resistencia, absorción II y fuerza. */
    public static final Item HERBAL_ELIXIR = item("herbal_elixir", new RemedyItem(new Item.Settings().maxCount(16).rarity(net.minecraft.util.Rarity.RARE),
            16F, List.of(new StatusEffectInstance(StatusEffects.REGENERATION, 400, 1), new StatusEffectInstance(StatusEffects.RESISTANCE, 1200),
                    new StatusEffectInstance(StatusEffects.ABSORPTION, 2400, 1), new StatusEffectInstance(StatusEffects.STRENGTH, 1200))));

    // ---------------------------------------------------------------- comidas
    private static Item meal(String name, int nutrition, float saturation, boolean bowl, StatusEffectInstance effect) {
        FoodComponent.Builder food = new FoodComponent.Builder().nutrition(nutrition).saturationModifier(saturation);
        if (bowl) food.usingConvertsTo(Items.BOWL);
        if (effect != null) food.statusEffect(effect, 1F);
        return item(name, new Item(new Item.Settings().food(food.build()).maxCount(bowl ? 16 : 64)));
    }

    public static final Item ROASTED_CORN = meal("roasted_corn", 6, 0.6F, false, null);
    public static final Item SALAD = meal("salad", 7, 0.7F, true, new StatusEffectInstance(StatusEffects.WATER_BREATHING, 2400));
    public static final Item SALSA = meal("salsa", 5, 0.5F, true, new StatusEffectInstance(StatusEffects.HASTE, 600));
    public static final Item VEGETABLE_SOUP = meal("vegetable_soup", 10, 0.9F, true, new StatusEffectInstance(StatusEffects.ABSORPTION, 1200));
    public static final Item GARLIC_BREAD = meal("garlic_bread", 7, 0.8F, false, new StatusEffectInstance(StatusEffects.RESISTANCE, 400));
    // Carnes de caza (jabalí y alce) y platos con efectos cortos.
    public static final Item RAW_BOAR = meal("raw_boar", 3, 0.3F, false, null);
    public static final Item COOKED_BOAR = meal("cooked_boar", 8, 0.8F, false, null);
    public static final Item RAW_MOOSE = meal("raw_moose", 3, 0.3F, false, null);
    public static final Item COOKED_MOOSE = meal("cooked_moose", 9, 0.9F, false, null);
    public static final Item BOAR_STEW = meal("boar_stew", 12, 1.0F, true, new StatusEffectInstance(StatusEffects.STRENGTH, 600));
    public static final Item HUNTER_SKEWER = meal("hunter_skewer", 9, 0.8F, false, new StatusEffectInstance(StatusEffects.SPEED, 600));
    public static final Item MOOSE_ROAST = meal("moose_roast", 14, 1.1F, false, new StatusEffectInstance(StatusEffects.HEALTH_BOOST, 1200));
    public static final Item SPICY_CHILI = meal("spicy_chili", 10, 0.9F, true, new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 900));

    // ---------------------------------------------------------------- árboles
    public static final SaplingGenerator MAPLE_GENERATOR = new SaplingGenerator("mimod_maple", Optional.empty(),
            Optional.of(RegistryKey.of(RegistryKeys.CONFIGURED_FEATURE, id("maple_tree"))), Optional.empty());

    public static final Block MAPLE_LOG = block("maple_log", new PillarBlock(AbstractBlock.Settings.create().mapColor(MapColor.BROWN)
            .instrument(NoteBlockInstrument.BASS).strength(2.0F).sounds(BlockSoundGroup.WOOD).burnable()));
    public static final Block MAPLE_PLANKS = block("maple_planks", new Block(AbstractBlock.Settings.create().mapColor(MapColor.ORANGE)
            .instrument(NoteBlockInstrument.BASS).strength(2.0F, 3.0F).sounds(BlockSoundGroup.WOOD).burnable()));
    public static final Block MAPLE_LEAVES = block("maple_leaves", new LeavesBlock(AbstractBlock.Settings.create().mapColor(MapColor.RED)
            .strength(0.2F).ticksRandomly().sounds(BlockSoundGroup.GRASS).nonOpaque().allowsSpawning((s, w, p, t) -> false)
            .suffocates((s, w, p) -> false).blockVision((s, w, p) -> false).burnable().pistonBehavior(PistonBehavior.DESTROY)
            .solidBlock((s, w, p) -> false)));
    public static final Block MAPLE_SAPLING = block("maple_sapling", new SaplingBlock(MAPLE_GENERATOR, AbstractBlock.Settings.create()
            .mapColor(MapColor.RED).noCollision().ticksRandomly().breakInstantly().sounds(BlockSoundGroup.GRASS).pistonBehavior(PistonBehavior.DESTROY)));
    public static final List<Block> WOOD = List.of(MAPLE_LOG, MAPLE_PLANKS, MAPLE_LEAVES, MAPLE_SAPLING);

    static {
        for (Block b : WOOD) item(Registries.BLOCK.getId(b).getPath(), new BlockItem(b, new Item.Settings()));
    }

    /** Bloques con forma de planta (para la capa de recorte del cliente). */
    public static List<Block> cutoutBlocks() {
        List<Block> list = new ArrayList<>(List.of(HEALING_HERB, CHAMOMILE, ALOE, MAPLE_SAPLING));
        list.addAll(STRONG_HERBS);
        for (Crop crop : Crop.values()) list.add(crop.block);
        return list;
    }

    // ---------------------------------------------------------------- generación
    private static void vegetation(Predicate<BiomeSelectionContext> biomes, String placed) {
        BiomeModifications.addFeature(biomes, GenerationStep.Feature.VEGETAL_DECORATION, RegistryKey.of(RegistryKeys.PLACED_FEATURE, id(placed)));
    }

    /** Dónde crece silvestre cada cosa. */
    public static final Map<Crop, Predicate<BiomeSelectionContext>> WILD = new EnumMap<>(Crop.class);

    public static void init() {
        Ecology.init();
        Cooking.init();
        Winery.init();
        Predicate<BiomeSelectionContext> plains = BiomeSelectors.includeByKey(BiomeKeys.PLAINS, BiomeKeys.SUNFLOWER_PLAINS, BiomeKeys.MEADOW);
        Predicate<BiomeSelectionContext> forest = BiomeSelectors.tag(BiomeTags.IS_FOREST);
        Predicate<BiomeSelectionContext> warm = BiomeSelectors.tag(BiomeTags.IS_SAVANNA).or(BiomeSelectors.tag(BiomeTags.IS_JUNGLE));
        WILD.put(Crop.TOMATO, warm.or(plains));
        WILD.put(Crop.ONION, plains.or(forest));
        WILD.put(Crop.LETTUCE, plains.or(BiomeSelectors.tag(BiomeTags.IS_RIVER)));
        WILD.put(Crop.CORN, plains.or(BiomeSelectors.tag(BiomeTags.IS_SAVANNA)));
        WILD.put(Crop.GARLIC, forest.or(BiomeSelectors.tag(BiomeTags.IS_TAIGA)));
        WILD.put(Crop.CHILI, warm.or(BiomeSelectors.includeByKey(BiomeKeys.DESERT)));
        WILD.put(Crop.STRAWBERRY, forest.or(BiomeSelectors.includeByKey(BiomeKeys.MEADOW)));
        WILD.put(Crop.CUCUMBER, plains.or(BiomeSelectors.tag(BiomeTags.IS_RIVER)));
        WILD.put(Crop.EGGPLANT, warm.or(BiomeSelectors.tag(BiomeTags.IS_SAVANNA)));
        WILD.put(Crop.BELL_PEPPER, warm.or(plains));
        WILD.put(Crop.PEANUT, BiomeSelectors.tag(BiomeTags.IS_SAVANNA).or(BiomeSelectors.tag(BiomeTags.IS_JUNGLE)));
        WILD.forEach((crop, biomes) -> vegetation(biomes, "wild_" + crop.key()));
        vegetation(forest.or(plains), "wild_red_vine");
        vegetation(plains.or(BiomeSelectors.tag(BiomeTags.IS_RIVER)), "wild_white_vine");
        vegetation(forest.or(plains).or(BiomeSelectors.tag(BiomeTags.IS_TAIGA)), "healing_herb_patch");
        vegetation(plains.or(BiomeSelectors.includeByKey(BiomeKeys.FLOWER_FOREST)), "chamomile_patch");
        vegetation(BiomeSelectors.includeByKey(BiomeKeys.DESERT).or(BiomeSelectors.tag(BiomeTags.IS_SAVANNA)).or(BiomeSelectors.tag(BiomeTags.IS_BADLANDS)),
                "aloe_patch");
        vegetation(forest.or(BiomeSelectors.tag(BiomeTags.IS_TAIGA)), "ginseng_patch");
        vegetation(BiomeSelectors.includeByKey(BiomeKeys.MEADOW, BiomeKeys.FLOWER_FOREST, BiomeKeys.PLAINS, BiomeKeys.CHERRY_GROVE), "lavender_patch");
        vegetation(BiomeSelectors.tag(BiomeTags.IS_RIVER).or(plains), "mint_patch");
        vegetation(BiomeSelectors.tag(BiomeTags.IS_SAVANNA).or(plains), "echinacea_patch");
        vegetation(BiomeSelectors.includeByKey(BiomeKeys.SWAMP, BiomeKeys.MANGROVE_SWAMP, BiomeKeys.DARK_FOREST), "mandrake_patch");
        vegetation(BiomeSelectors.includeByKey(BiomeKeys.FOREST, BiomeKeys.BIRCH_FOREST, BiomeKeys.FLOWER_FOREST, BiomeKeys.OLD_GROWTH_BIRCH_FOREST,
                BiomeKeys.TAIGA), "maple_trees");
        vegetation(BiomeSelectors.includeByKey(BiomeKeys.FOREST, BiomeKeys.DARK_FOREST, BiomeKeys.FLOWER_FOREST), "giant_oak_trees");
    }
}
