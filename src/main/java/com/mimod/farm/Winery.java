package com.mimod.farm;

import com.mimod.DragonRealmMod;
import com.mimod.world.Seasons;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.Blocks;
import net.minecraft.block.Fertilizable;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.component.ComponentType;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsage;
import net.minecraft.item.Items;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.state.property.IntProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.ItemActionResult;
import net.minecraft.util.StringIdentifiable;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.UseAction;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldView;

/**
 * Viñedos y bebidas: las uvas trepan por enrejados y maduran en verano y otoño; el barril fermenta 4 frutos con azúcar
 * y la bebida mejora cuanto más se espera (más si se selló en otoño o en una bodega sin cielo).
 */
public final class Winery {
    private Winery() {}

    private static Identifier id(String name) {
        return Identifier.of(DragonRealmMod.MOD_ID, name);
    }

    private static <T extends Item> T item(String name, T item) {
        return Registry.register(Registries.ITEM, id(name), item);
    }

    // ---------------------------------------------------------------- uvas y enrejado
    public enum Grape implements StringIdentifiable {
        NONE, RED, WHITE;

        @Override
        public String asString() {
            return name().toLowerCase(Locale.ROOT);
        }

        public Item item() {
            return this == RED ? RED_GRAPES : this == WHITE ? WHITE_GRAPES : Items.AIR;
        }

        static Grape of(ItemStack stack) {
            return stack.isOf(RED_GRAPES) ? RED : stack.isOf(WHITE_GRAPES) ? WHITE : NONE;
        }
    }

    /** Enrejado: con uvas en la mano se planta una vid, que crece, trepa a los enrejados de al lado y se vendimia con clic derecho. */
    public static class TrellisBlock extends Block implements Fertilizable {
        public static final EnumProperty<Grape> GRAPE = EnumProperty.of("grape", Grape.class);
        public static final IntProperty AGE = Properties.AGE_3;
        public static final EnumProperty<Direction.Axis> AXIS = Properties.HORIZONTAL_AXIS;
        private static final VoxelShape ALONG_X = createCuboidShape(0, 0, 6, 16, 16, 10), ALONG_Z = createCuboidShape(6, 0, 0, 10, 16, 16);

        public TrellisBlock(Settings settings) {
            super(settings);
            setDefaultState(getDefaultState().with(GRAPE, Grape.NONE).with(AGE, 0).with(AXIS, Direction.Axis.X));
        }

        @Override
        protected MapCodec<? extends Block> getCodec() {
            return createCodec(TrellisBlock::new);
        }

        @Override
        protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
            builder.add(GRAPE, AGE, AXIS);
        }

        @Override
        public BlockState getPlacementState(ItemPlacementContext ctx) {
            return getDefaultState().with(AXIS, ctx.getHorizontalPlayerFacing().rotateYClockwise().getAxis());
        }

        @Override
        protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
            return state.get(AXIS) == Direction.Axis.X ? ALONG_X : ALONG_Z;
        }

        @Override
        protected boolean hasRandomTicks(BlockState state) {
            return state.get(GRAPE) != Grape.NONE;
        }

        @Override
        protected void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
            Seasons.Season season = Seasons.current(world);
            if (world.getBaseLightLevel(pos, 0) >= 9 && random.nextInt(season == Seasons.Season.SPRING ? 3 : 5) == 0) advance(state, world, pos, season);
        }

        /** Un paso de crecimiento; en invierno duerme y las uvas solo maduran en verano y otoño (o donde no hay estaciones). */
        public static boolean advance(BlockState state, ServerWorld world, BlockPos pos, Seasons.Season season) {
            if (state.get(GRAPE) == Grape.NONE || season == Seasons.Season.WINTER) return false;
            int age = state.get(AGE);
            boolean climbed = age >= 2 && climb(state, world, pos);
            if (age == 3 || age == 2 && season == Seasons.Season.SPRING) return climbed;
            return world.setBlockState(pos, state.with(AGE, age + 1), NOTIFY_LISTENERS);
        }

        /** La vid pasa a un enrejado vacío pegado: hacia arriba o a los lados del mismo emparrado. */
        private static boolean climb(BlockState state, ServerWorld world, BlockPos pos) {
            Direction.Axis axis = state.get(AXIS);
            for (Direction way : List.of(Direction.UP, Direction.from(axis, Direction.AxisDirection.POSITIVE), Direction.from(axis, Direction.AxisDirection.NEGATIVE))) {
                BlockPos to = pos.offset(way);
                BlockState next = world.getBlockState(to);
                if (next.isOf(TRELLIS) && next.get(GRAPE) == Grape.NONE)
                    return world.setBlockState(to, next.with(GRAPE, state.get(GRAPE)).with(AGE, 0), NOTIFY_LISTENERS);
            }
            return false;
        }

        @Override
        protected ItemActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
            Grape grape = Grape.of(stack);
            if (grape == Grape.NONE || state.get(GRAPE) != Grape.NONE) return ItemActionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            if (!world.getBlockState(pos.down()).isIn(BlockTags.DIRT) && !world.getBlockState(pos.down()).isOf(Blocks.FARMLAND)) {
                if (!world.isClient) player.sendMessage(Text.translatable("winery.mimod.needs_soil").formatted(Formatting.GRAY), true);
                return ItemActionResult.success(world.isClient);
            }
            if (!world.isClient) {
                world.setBlockState(pos, state.with(GRAPE, grape).with(AGE, 0), NOTIFY_LISTENERS);
                stack.decrementUnlessCreative(1, player);
                world.playSound(null, pos, SoundEvents.ITEM_CROP_PLANT, SoundCategory.BLOCKS, 1F, 1F);
            }
            return ItemActionResult.success(world.isClient);
        }

        @Override
        protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
            if (state.get(GRAPE) == Grape.NONE || state.get(AGE) < 3) return ActionResult.PASS;
            if (world instanceof ServerWorld server) pick(server, pos, state);
            return ActionResult.success(world.isClient);
        }

        /** Vendimia: 2-3 uvas, 2 más en otoño; la vid se queda y vuelve a dar. */
        public static int pick(ServerWorld world, BlockPos pos, BlockState state) {
            int count = 2 + world.random.nextInt(2) + (Seasons.current(world) == Seasons.Season.AUTUMN ? 2 : 0);
            dropStack(world, pos, new ItemStack(state.get(GRAPE).item(), count));
            world.setBlockState(pos, state.with(AGE, 1), NOTIFY_LISTENERS);
            world.playSound(null, pos, SoundEvents.BLOCK_SWEET_BERRY_BUSH_PICK_BERRIES, SoundCategory.BLOCKS, 1F, 1F);
            return count;
        }

        @Override
        public boolean isFertilizable(WorldView world, BlockPos pos, BlockState state) {
            return state.get(GRAPE) != Grape.NONE && state.get(AGE) < 3;
        }

        @Override
        public boolean canGrow(World world, Random random, BlockPos pos, BlockState state) {
            return true;
        }

        @Override
        public void grow(ServerWorld world, Random random, BlockPos pos, BlockState state) {
            advance(state, world, pos, Seasons.current(world));
        }
    }

    // ---------------------------------------------------------------- bebidas
    /** Añada: 0 joven, 1 crianza, 2 reserva, 3 gran reserva. */
    public static final ComponentType<Integer> VINTAGE = Registry.register(Registries.DATA_COMPONENT_TYPE, id("vintage"),
            ComponentType.<Integer>builder().codec(Codec.intRange(0, 3)).packetCodec(PacketCodecs.VAR_INT).build());

    /** Copas seguidas de cada jugador y hasta cuándo cuentan. */
    private record Rounds(int count, long until) {}

    private static final Map<UUID, Rounds> ROUNDS = new HashMap<>();
    public static final int LIMIT = 3;

    /** Bebida: su efecto dura +50 % por añada y sube un nivel desde reserva; más de {@link #LIMIT} seguidas marean. */
    public static class DrinkItem extends Item {
        private final RegistryEntry<StatusEffect> effect;
        private final int seconds;

        public DrinkItem(RegistryEntry<StatusEffect> effect, int seconds) {
            super(new Item.Settings().maxCount(16));
            this.effect = effect;
            this.seconds = seconds;
        }

        public StatusEffectInstance effect(ItemStack stack) {
            int vintage = stack.getOrDefault(VINTAGE, 0);
            return new StatusEffectInstance(effect, seconds * 20 * (2 + vintage) / 2, vintage >= 2 ? 1 : 0);
        }

        @Override
        public ItemStack finishUsing(ItemStack stack, World world, LivingEntity user) {
            if (!world.isClient) {
                user.addStatusEffect(effect(stack));
                if (drink(user.getUuid(), world.getServer().getTicks()) > LIMIT) {
                    user.addStatusEffect(new StatusEffectInstance(StatusEffects.NAUSEA, 300));
                    user.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 300));
                }
            }
            return user instanceof PlayerEntity player ? ItemUsage.exchangeStack(stack, player, new ItemStack(Items.GLASS_BOTTLE)) : stack;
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
        public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
            return ItemUsage.consumeHeldItem(world, user, hand);
        }

        @Override
        public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
            int vintage = stack.getOrDefault(VINTAGE, 0);
            tooltip.add(vintage(vintage));
            StatusEffectInstance given = effect(stack);
            int time = given.getDuration() / 20;
            tooltip.add(Text.translatable(given.getTranslationKey()).append((given.getAmplifier() > 0 ? " II" : "") + " (%d:%02d)".formatted(time / 60, time % 60))
                    .formatted(Formatting.BLUE));
        }
    }

    public static Text vintage(int level) {
        return Text.translatable("vintage.mimod." + level).formatted(List.of(Formatting.GRAY, Formatting.GREEN, Formatting.AQUA, Formatting.GOLD).get(level));
    }

    /** Apunta una copa y dice cuántas lleva seguidas (cada una cuenta dos minutos más). */
    public static int drink(UUID who, long now) {
        ROUNDS.values().removeIf(r -> r.until <= now);
        Rounds next = new Rounds(ROUNDS.containsKey(who) ? ROUNDS.get(who).count + 1 : 1, now + 2400);
        ROUNDS.put(who, next);
        return next.count;
    }

    private static FoodComponent fruit(int nutrition, float saturation) {
        return new FoodComponent.Builder().nutrition(nutrition).saturationModifier(saturation).build();
    }

    public static final Item RED_GRAPES = item("red_grapes", new Item(new Item.Settings().food(fruit(2, 0.3F))));
    public static final Item WHITE_GRAPES = item("white_grapes", new Item(new Item.Settings().food(fruit(2, 0.3F))));

    /** Cada bebida sale de 4 unidades de su ingrediente y 1 de azúcar. */
    public enum Brew {
        RED_WINE(() -> RED_GRAPES, StatusEffects.STRENGTH, 90), WHITE_WINE(() -> WHITE_GRAPES, StatusEffects.SPEED, 120),
        CIDER(() -> Items.APPLE, StatusEffects.HASTE, 120), BEER(() -> Items.WHEAT, StatusEffects.RESISTANCE, 60),
        MEAD(() -> Items.HONEY_BOTTLE, StatusEffects.REGENERATION, 20), BERRY_LIQUEUR(() -> Items.SWEET_BERRIES, StatusEffects.FIRE_RESISTANCE, 120),
        GLOW_WINE(() -> Items.GLOW_BERRIES, StatusEffects.NIGHT_VISION, 240), CORN_CHICHA(() -> Farming.Crop.CORN.produce, StatusEffects.ABSORPTION, 120);

        private final Supplier<Item> base;
        public final DrinkItem drink;

        Brew(Supplier<Item> base, RegistryEntry<StatusEffect> effect, int seconds) {
            this.base = base;
            this.drink = item(name().toLowerCase(Locale.ROOT), new DrinkItem(effect, seconds));
        }

        public Item base() {
            return base.get();
        }

        public static Brew of(Item item) {
            for (Brew brew : values()) if (brew.base() == item) return brew;
            return null;
        }
    }

    // ---------------------------------------------------------------- barril
    public static final int FRUITS = 4, SERVINGS = 4;
    /** Días para cada añada: joven, crianza, reserva y gran reserva. */
    public static final int[] DAYS = {1, 3, 7, 14};

    /** Añada con esos ticks de barril, o -1 si aún fermenta. */
    public static int vintageAfter(long ticks) {
        int level = -1;
        while (level < 3 && ticks >= DAYS[level + 1] * 24000L) level++;
        return level;
    }

    public static class BarrelEntity extends BlockEntity {
        public Brew brew;
        public int fruits, servings;
        public long sealedAt;
        /** 1 + 0,25 si se selló en otoño + 0,25 en una bodega (sin ver el cielo). */
        public float speed = 1F;

        public BarrelEntity(BlockPos pos, BlockState state) {
            super(BARREL_ENTITY, pos, state);
        }

        public boolean sealed() {
            return servings > 0;
        }

        /** Mete un fruto, o el azúcar que lo cierra cuando ya hay {@link #FRUITS}. */
        public boolean add(Item item) {
            if (sealed() || world == null) return false;
            if (item == Items.SUGAR) {
                if (fruits < FRUITS) return false;
                servings = SERVINGS;
                sealedAt = world.getTimeOfDay();
                speed = 1F + (Seasons.current(world) == Seasons.Season.AUTUMN ? 0.25F : 0F) + (world.isSkyVisible(pos.up()) ? 0F : 0.25F);
                changed();
                return true;
            }
            Brew wanted = Brew.of(item);
            if (wanted == null || fruits >= FRUITS || fruits > 0 && brew != wanted) return false;
            brew = wanted;
            fruits++;
            changed();
            return true;
        }

        public long aged() {
            return !sealed() || world == null ? 0 : (long) (Math.max(0, world.getTimeOfDay() - sealedAt) * speed);
        }

        /** Llena una botella; vacío si aún fermenta. */
        public ItemStack pour() {
            int vintage = vintageAfter(aged());
            if (!sealed() || vintage < 0) return ItemStack.EMPTY;
            ItemStack out = new ItemStack(brew.drink);
            out.set(VINTAGE, vintage);
            if (--servings == 0) {
                fruits = 0;
                brew = null;
            }
            changed();
            return out;
        }

        /** Devuelve los frutos si aún no está cerrado. */
        public ItemStack takeBack() {
            if (sealed() || fruits == 0) return ItemStack.EMPTY;
            // Las botellas de la miel ya se devolvieron al echarla
            ItemStack out = brew == Brew.MEAD ? new ItemStack(Items.HONEYCOMB, fruits) : new ItemStack(brew.base(), fruits);
            fruits = 0;
            brew = null;
            changed();
            return out;
        }

        private void changed() {
            markDirty();
            BlockState state = getCachedState();
            if (state.get(BarrelBlock.SEALED) != sealed()) world.setBlockState(pos, state.with(BarrelBlock.SEALED, sealed()));
        }

        public Text status() {
            if (fruits == 0) return Text.translatable("winery.mimod.empty", FRUITS);
            if (!sealed()) return Text.translatable("winery.mimod.filling", brew.base().getName(), fruits, FRUITS);
            int vintage = vintageAfter(aged());
            Text next = vintage == 3 ? Text.empty() : Text.translatable("winery.mimod.next",
                    "%.1f".formatted(Locale.ROOT, (DAYS[vintage + 1] * 24000L - aged()) / speed / 24000F), vintage(vintage + 1));
            return vintage < 0 ? Text.translatable("winery.mimod.fermenting", brew.drink.getName(), next)
                    : Text.translatable("winery.mimod.ready", brew.drink.getName(), vintage(vintage), servings, next);
        }

        @Override
        protected void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
            super.writeNbt(nbt, registries);
            if (brew != null) nbt.putString("Brew", brew.name());
            nbt.putInt("Fruits", fruits);
            nbt.putInt("Servings", servings);
            nbt.putLong("SealedAt", sealedAt);
            nbt.putFloat("Speed", speed);
        }

        @Override
        protected void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
            super.readNbt(nbt, registries);
            String name = nbt.getString("Brew");
            brew = null;
            for (Brew b : Brew.values()) if (b.name().equals(name)) brew = b;
            fruits = brew == null ? 0 : nbt.getInt("Fruits");
            servings = brew == null ? 0 : nbt.getInt("Servings");
            sealedAt = nbt.getLong("SealedAt");
            speed = nbt.contains("Speed") ? nbt.getFloat("Speed") : 1F;
        }
    }

    public static class BarrelBlock extends BlockWithEntity {
        public static final BooleanProperty SEALED = BooleanProperty.of("sealed");

        public BarrelBlock(Settings settings) {
            super(settings);
            setDefaultState(getDefaultState().with(SEALED, false));
        }

        @Override
        protected MapCodec<? extends BlockWithEntity> getCodec() {
            return createCodec(BarrelBlock::new);
        }

        @Override
        protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
            builder.add(SEALED);
        }

        @Override
        protected BlockRenderType getRenderType(BlockState state) {
            return BlockRenderType.MODEL;
        }

        @Override
        public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
            return new BarrelEntity(pos, state);
        }

        @Override
        protected ItemActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
            Item held = stack.getItem();
            boolean bottle = held == Items.GLASS_BOTTLE;
            if (!bottle && held != Items.SUGAR && Brew.of(held) == null || !(world.getBlockEntity(pos) instanceof BarrelEntity barrel))
                return ItemActionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            if (world.isClient) return ItemActionResult.SUCCESS;
            if (bottle) {
                ItemStack drink = barrel.pour();
                if (!drink.isEmpty()) {
                    stack.decrementUnlessCreative(1, player);
                    player.getInventory().offerOrDrop(drink);
                    world.playSound(null, pos, SoundEvents.ITEM_BOTTLE_FILL, SoundCategory.BLOCKS, 0.8F, 0.9F);
                    return ItemActionResult.CONSUME;
                }
            } else if (barrel.add(held)) {
                Item rest = held.getRecipeRemainder();
                stack.decrementUnlessCreative(1, player);
                if (rest != null && !player.isCreative()) player.getInventory().offerOrDrop(new ItemStack(rest));
                world.playSound(null, pos, barrel.sealed() ? SoundEvents.BLOCK_BARREL_CLOSE : SoundEvents.ENTITY_GENERIC_SPLASH, SoundCategory.BLOCKS, 0.5F, 1.2F);
            }
            player.sendMessage(barrel.status(), true);
            return ItemActionResult.CONSUME;
        }

        /** Mano vacía: cuenta cómo va; agachado, saca los frutos si aún no está cerrado. */
        @Override
        protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
            if (world.isClient || !(world.getBlockEntity(pos) instanceof BarrelEntity barrel)) return ActionResult.SUCCESS;
            if (player.isSneaking()) {
                ItemStack back = barrel.takeBack();
                if (!back.isEmpty()) player.getInventory().offerOrDrop(back);
            }
            player.sendMessage(barrel.status(), true);
            return ActionResult.CONSUME;
        }

        @Override
        protected void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
            if (!newState.isOf(this) && !world.isClient && world.getBlockEntity(pos) instanceof BarrelEntity barrel && !barrel.sealed() && barrel.fruits > 0)
                dropStack(world, pos, barrel.brew == Brew.MEAD ? new ItemStack(Items.HONEYCOMB, barrel.fruits) : new ItemStack(barrel.brew.base(), barrel.fruits));
            super.onStateReplaced(state, world, pos, newState, moved);
        }
    }

    // ---------------------------------------------------------------- registro
    private static Block wild(String name) {
        return Registry.register(Registries.BLOCK, id(name), new Farming.HerbPlant(false, AbstractBlock.Settings.copy(Blocks.DANDELION)));
    }

    /** Vides silvestres: al romperlas dan sus uvas. */
    public static final Block WILD_RED_VINE = wild("wild_red_vine"), WILD_WHITE_VINE = wild("wild_white_vine");
    public static final TrellisBlock TRELLIS = block("trellis", new TrellisBlock(AbstractBlock.Settings.copy(Blocks.OAK_FENCE).strength(0.8F).nonOpaque().ticksRandomly()
            .sounds(BlockSoundGroup.WOOD)));
    public static final BarrelBlock BARREL = block("wine_barrel", new BarrelBlock(AbstractBlock.Settings.copy(Blocks.BARREL)));
    public static final BlockEntityType<BarrelEntity> BARREL_ENTITY = Registry.register(Registries.BLOCK_ENTITY_TYPE, id("wine_barrel"),
            BlockEntityType.Builder.create(BarrelEntity::new, BARREL).build());

    static {
        item("wild_red_vine", new BlockItem(WILD_RED_VINE, new Item.Settings()));
        item("wild_white_vine", new BlockItem(WILD_WHITE_VINE, new Item.Settings()));
    }

    private static <T extends Block> T block(String name, T block) {
        Registry.register(Registries.BLOCK, id(name), block);
        item(name, new BlockItem(block, new Item.Settings()));
        return block;
    }

    public static List<Item> items() {
        List<Item> all = new java.util.ArrayList<>(List.of(TRELLIS.asItem(), BARREL.asItem(), WILD_RED_VINE.asItem(), WILD_WHITE_VINE.asItem(), RED_GRAPES, WHITE_GRAPES));
        for (Brew brew : Brew.values()) all.add(brew.drink);
        return all;
    }

    /** Carga las bebidas a tiempo: el registro se cierra al terminar de arrancar. */
    public static void init() {
        Brew.values();
    }
}
