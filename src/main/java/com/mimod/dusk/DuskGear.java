package com.mimod.dusk;

import com.mimod.DragonRealmMod;
import com.mojang.serialization.MapCodec;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SwordItem;
import net.minecraft.item.ToolMaterials;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Altares de invocación (con el candado de la cadena), trofeos de jefe y objetos de jefe del Bosque del Ocaso. */
public final class DuskGear {
    private DuskGear() {}

    private static Identifier id(String name) {
        return Identifier.of(DragonRealmMod.MOD_ID, name);
    }

    private static <T extends Item> T item(String name, T item) {
        return Registry.register(Registries.ITEM, id(name), item);
    }

    private static <T extends Block> T block(String name, T block, Item.Settings settings) {
        Registry.register(Registries.BLOCK, id(name), block);
        Registry.register(Registries.ITEM, id(name), new BlockItem(block, settings));
        return block;
    }

    /** Altar por jefe con zona (el rey minotauro sale del laberinto). */
    public static final Map<DuskForest.Boss, AltarBlock> ALTARS = new EnumMap<>(DuskForest.Boss.class);
    public static final Map<DuskForest.Boss, TrophyBlock> TROPHIES = new EnumMap<>(DuskForest.Boss.class);

    static {
        for (DuskForest.Boss boss : DuskForest.Boss.values()) {
            if (boss.biome != null) ALTARS.put(boss, block(boss.id + "_altar", new AltarBlock(boss, AbstractBlock.Settings.copy(Blocks.MOSSY_STONE_BRICKS)
                    .strength(-1.0F, 3600000.0F).dropsNothing().luminance(s -> s.get(AltarBlock.USED) ? 0 : 10)), new Item.Settings().rarity(Rarity.EPIC)));
            TROPHIES.put(boss, block(boss.id + "_trophy", new TrophyBlock(AbstractBlock.Settings.copy(Blocks.SKELETON_SKULL).strength(1.0F)),
                    new Item.Settings().rarity(Rarity.EPIC)));
        }
    }

    public static final Item NAGA_SCALE = item("naga_scale", new Item(new Item.Settings().rarity(Rarity.UNCOMMON)));
    public static final Item LABYRINTH_KEY = item("labyrinth_key", new LabyrinthKeyItem(new Item.Settings().rarity(Rarity.RARE).maxCount(16)));
    public static final ChargedItem LICH_SCEPTER = item("lich_scepter", new ChargedItem(ChargedItem.Kind.LICH, 32));
    public static final ChargedItem DEATH_TOME = item("death_tome", new ChargedItem(ChargedItem.Kind.DEATH, 24));
    public static final ChargedItem FROST_SCEPTER = item("frost_scepter", new ChargedItem(ChargedItem.Kind.FROST, 32));
    public static final ChainBallItem CHAIN_BALL = item("chain_ball", new ChainBallItem(new Item.Settings().rarity(Rarity.RARE).maxDamage(600)
            .attributeModifiers(SwordItem.createAttributeModifiers(ToolMaterials.IRON, 7, -3.3F))));

    public static void init() {}

    public static List<Item> items() {
        List<Item> list = new java.util.ArrayList<>(List.of(NAGA_SCALE, LABYRINTH_KEY, LICH_SCEPTER, DEATH_TOME, FROST_SCEPTER, CHAIN_BALL));
        ALTARS.values().forEach(a -> list.add(a.asItem()));
        TROPHIES.values().forEach(t -> list.add(t.asItem()));
        return list;
    }

    // ------------------------------------------------------------------ altares
    /** Altar de invocación: lo despierta quien ya venció al jefe anterior; saca al jefe y queda apagado. */
    public static class AltarBlock extends Block {
        public static final BooleanProperty USED = BooleanProperty.of("used");
        public final DuskForest.Boss boss;

        public AltarBlock(DuskForest.Boss boss, Settings settings) {
            super(settings);
            this.boss = boss;
            setDefaultState(getStateManager().getDefaultState().with(USED, false));
        }

        @Override
        protected MapCodec<? extends Block> getCodec() {
            return createCodec(s -> new AltarBlock(boss, s));
        }

        @Override
        protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
            builder.add(USED);
        }

        /** Intenta invocar al jefe; devuelve el jefe o null (altar apagado o cadena sin completar, con aviso). */
        public MobEntity summon(ServerWorld world, BlockPos pos, PlayerEntity player) {
            BlockState state = world.getBlockState(pos);
            if (state.get(USED)) {
                player.sendMessage(Text.translatable("dusk.mimod.altar_used").formatted(Formatting.GRAY), true);
                return null;
            }
            if (!player.isCreative() && DuskForest.progress(player) < boss.ordinal()) {
                player.sendMessage(Text.translatable("dusk.mimod.locked", DuskForest.Boss.values()[DuskForest.progress(player)].title())
                        .formatted(Formatting.DARK_RED), true);
                return null;
            }
            MobEntity mob = DuskBosses.type(boss).create(world);
            if (mob == null) return null;
            mob.refreshPositionAndAngles(pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 3.5, 180, 0);
            mob.initialize(world, world.getLocalDifficulty(pos), SpawnReason.EVENT, null);
            mob.setPersistent();
            mob.setTarget(player);
            world.spawnEntity(mob);
            world.setBlockState(pos, state.with(USED, true));
            world.spawnParticles(ParticleTypes.SOUL_FIRE_FLAME, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 40, 0.5, 0.5, 0.5, 0.05);
            world.playSound(null, pos, SoundEvents.ENTITY_WITHER_SPAWN, net.minecraft.sound.SoundCategory.HOSTILE, 1F, 1.2F);
            return mob;
        }

        @Override
        protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
            if (world instanceof ServerWorld sw) summon(sw, pos, player);
            return ActionResult.success(world.isClient);
        }
    }

    // ------------------------------------------------------------------ trofeos
    /** Trofeo de jefe: busto decorativo que mira al jugador. */
    public static class TrophyBlock extends HorizontalFacingBlock {
        private static final VoxelShape SHAPE = Block.createCuboidShape(3, 0, 3, 13, 12, 13);

        public TrophyBlock(Settings settings) {
            super(settings);
            setDefaultState(getStateManager().getDefaultState().with(FACING, net.minecraft.util.math.Direction.NORTH));
        }

        @Override
        protected MapCodec<? extends HorizontalFacingBlock> getCodec() {
            return createCodec(TrophyBlock::new);
        }

        @Override
        protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
            builder.add(FACING);
        }

        @Override
        public BlockState getPlacementState(ItemPlacementContext ctx) {
            return getDefaultState().with(FACING, ctx.getHorizontalPlayerFacing().getOpposite());
        }

        @Override
        protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
            return SHAPE;
        }
    }

    // ------------------------------------------------------------------ objetos de jefe
    /** Llave del laberinto: dentro del Bosque del Ocaso, tras vencer al liche, abre un laberinto nuevo. */
    public static class LabyrinthKeyItem extends Item {
        public LabyrinthKeyItem(Settings settings) {
            super(settings);
        }

        @Override
        public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
            ItemStack stack = user.getStackInHand(hand);
            if (!(user instanceof ServerPlayerEntity player)) return TypedActionResult.success(stack);
            if (world.getRegistryKey() != DuskForest.DIMENSION) {
                player.sendMessage(Text.translatable("dusk.mimod.key_wrong_place").formatted(Formatting.RED), true);
                return TypedActionResult.fail(stack);
            }
            if (!player.isCreative() && DuskForest.progress(player) < DuskForest.Boss.MINOTAUR_KING.ordinal()) {
                player.sendMessage(Text.translatable("dusk.mimod.locked", DuskForest.Boss.values()[DuskForest.progress(player)].title())
                        .formatted(Formatting.DARK_RED), true);
                return TypedActionResult.fail(stack);
            }
            if (DuskLabyrinth.enter(player) != null) stack.decrementUnlessCreative(1, player);
            return TypedActionResult.success(stack);
        }
    }

    /** Objeto con cargas (la durabilidad): cetro del liche (rayo), tomo de muerte (roba vida) y cetro de escarcha (congela). Se recarga en el yunque con escamas de naga. */
    public static class ChargedItem extends Item {
        public enum Kind { LICH, DEATH, FROST }

        public final Kind kind;

        public ChargedItem(Kind kind, int charges) {
            super(new Item.Settings().maxDamage(charges).rarity(Rarity.EPIC));
            this.kind = kind;
        }

        public int charges(ItemStack stack) {
            return stack.getMaxDamage() - stack.getDamage();
        }

        /** Dispara si quedan cargas; devuelve a quién dio (o null). */
        public LivingEntity fire(PlayerEntity user, ItemStack stack) {
            if (charges(stack) <= 1 && !user.isCreative()) {
                user.sendMessage(Text.translatable("dusk.mimod.no_charges").formatted(Formatting.GRAY), true);
                return null;
            }
            LivingEntity hit = switch (kind) {
                case LICH -> DuskBosses.beam(user, user.getRotationVector(), 24, 9F, ParticleTypes.WITCH);
                case DEATH -> DuskBosses.beam(user, user.getRotationVector(), 16, 6F, ParticleTypes.DAMAGE_INDICATOR);
                case FROST -> DuskBosses.beam(user, user.getRotationVector(), 20, 6F, ParticleTypes.SNOWFLAKE);
            };
            if (hit != null && kind == Kind.DEATH) user.heal(3F);
            if (hit != null && kind == Kind.FROST) {
                hit.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 80, 2));
                hit.setFrozenTicks(hit.getMinFreezeDamageTicks() + 100);
            }
            if (!user.isCreative()) stack.setDamage(stack.getDamage() + 1);
            user.getItemCooldownManager().set(this, 12);
            user.playSound(kind == Kind.FROST ? SoundEvents.BLOCK_GLASS_BREAK : SoundEvents.ENTITY_EVOKER_CAST_SPELL, 1F, 1.2F);
            return hit;
        }

        @Override
        public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
            ItemStack stack = user.getStackInHand(hand);
            if (!world.isClient) fire(user, stack);
            return TypedActionResult.success(stack, world.isClient);
        }

        @Override
        public boolean canRepair(ItemStack stack, ItemStack ingredient) {
            return ingredient.isOf(NAGA_SCALE);
        }

        @Override
        public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
            tooltip.add(Text.translatable("tooltip.mimod." + kind.name().toLowerCase() + "_charged").formatted(Formatting.GRAY));
            tooltip.add(Text.translatable("tooltip.mimod.charges", charges(stack) - 1, stack.getMaxDamage() - 1).formatted(Formatting.AQUA));
        }
    }

    /** Bola de cadena: arma pesada; con clic derecho la hace girar y golpea a todo lo que tiene delante. */
    public static class ChainBallItem extends Item {
        public ChainBallItem(Settings settings) {
            super(settings);
        }

        /** Barrido delante del jugador (3,5 bloques): daño y empujón. Devuelve a cuántos dio. */
        public int swing(PlayerEntity user, ItemStack stack) {
            if (!(user.getWorld() instanceof ServerWorld world)) return 0;
            Vec3d look = user.getRotationVector().multiply(1, 0, 1).normalize();
            Vec3d center = user.getPos().add(look.multiply(2));
            List<LivingEntity> hit = world.getEntitiesByClass(LivingEntity.class, new Box(center, center).expand(1.8, 1.2, 1.8).offset(0, 1, 0),
                    e -> e != user && e.isAlive());
            for (LivingEntity e : hit) {
                e.damage(world.getDamageSources().playerAttack(user), 9F);
                e.takeKnockback(1.5, -look.x, -look.z);
            }
            world.spawnParticles(ParticleTypes.SWEEP_ATTACK, center.x, user.getY() + 1, center.z, 3, 0.8, 0.2, 0.8, 0);
            user.playSound(SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, 1F, 0.6F);
            stack.damage(1, user, EquipmentSlot.MAINHAND);
            user.getItemCooldownManager().set(this, 50);
            return hit.size();
        }

        @Override
        public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
            ItemStack stack = user.getStackInHand(hand);
            if (!world.isClient) swing(user, stack);
            return TypedActionResult.success(stack, world.isClient);
        }

        @Override
        public boolean postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
            return true;
        }

        @Override
        public void postDamageEntity(ItemStack stack, LivingEntity target, LivingEntity attacker) {
            stack.damage(1, attacker, EquipmentSlot.MAINHAND);
        }

        @Override
        public boolean canRepair(ItemStack stack, ItemStack ingredient) {
            return ingredient.isOf(NAGA_SCALE) || ingredient.isOf(net.minecraft.item.Items.IRON_BLOCK);
        }

        @Override
        public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
            tooltip.add(Text.translatable("tooltip.mimod.chain_ball").formatted(Formatting.GRAY));
        }
    }

}
