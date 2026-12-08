package com.mimod.entity;

import com.mimod.DragonRealmMod;
import com.mimod.item.ModItems;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.block.MapColor;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.SpawnLocationTypes;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.SpawnRestriction;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ArmorMaterial;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeKeys;

/**
 * Dragones elementales (idea de Ice and Fire; código y arte propios): de fuego, de hielo y del rayo.
 * Crecen por niveles (1-10, en 5 etapas), los salvajes de etapa 3+ atacan, sueltan escamas (armadura con bonus) y,
 * si son adultos, a veces un huevo. El huevo eclosiona en su elemento (fuego/lava, agua o tormenta a cielo abierto).
 */
public final class ElementalDragons {
    private ElementalDragons() {}

    public enum Element {
        FIRE("fire", BigCreatures.Breath.FIRE, 0x8A1A0A, 0xF0A020, ParticleTypes.FLAME),
        ICE("ice", BigCreatures.Breath.ICE, 0xBFE8F8, 0x3A80C0, ParticleTypes.SNOWFLAKE),
        LIGHTNING("lightning", BigCreatures.Breath.LIGHTNING, 0x2A2A5A, 0x9A70FF, ParticleTypes.ELECTRIC_SPARK);

        public final String id;
        public final BigCreatures.Breath breath;
        final int egg1, egg2;
        public final ParticleEffect particle;

        Element(String id, BigCreatures.Breath breath, int egg1, int egg2, ParticleEffect particle) {
            this.id = id;
            this.breath = breath;
            this.egg1 = egg1;
            this.egg2 = egg2;
            this.particle = particle;
        }

        public EntityType<ElementalDragonEntity> type() { return TYPES.get(this); }
        public Item scale() { return SCALES.get(this); }
        public EggBlock egg() { return EGGS.get(this); }
        public RegistryEntry<ArmorMaterial> armorMaterial() { return MATERIALS.get(this); }
        public List<Item> armor() { return ARMOR.get(this); }

        /** ¿Puede eclosionar aquí un huevo de este elemento? */
        public boolean hatchesAt(World world, BlockPos pos) {
            if (this == LIGHTNING) return world.isRaining() && world.isSkyVisible(pos.up());
            for (Direction d : Direction.values()) {
                BlockPos p = pos.offset(d);
                BlockState s = world.getBlockState(p);
                if (this == FIRE && (s.isIn(BlockTags.FIRE) || world.getFluidState(p).isIn(FluidTags.LAVA)
                        || s.isIn(BlockTags.CAMPFIRES) && s.get(net.minecraft.block.CampfireBlock.LIT))) return true;
                if (this == ICE && world.getFluidState(p).isIn(FluidTags.WATER)) return true;
            }
            return false;
        }
    }

    /** Ticks que tarda en eclosionar un huevo en su elemento (2 minutos). */
    public static final int HATCH_TICKS = 2400;
    public static final Map<Element, EntityType<ElementalDragonEntity>> TYPES = new EnumMap<>(Element.class);
    public static final Map<Element, Item> SCALES = new EnumMap<>(Element.class);
    public static final Map<Element, EggBlock> EGGS = new EnumMap<>(Element.class);
    public static final Map<Element, RegistryEntry<ArmorMaterial>> MATERIALS = new EnumMap<>(Element.class);
    public static final Map<Element, List<Item>> ARMOR = new EnumMap<>(Element.class);
    /** Bonus del set completo de escamas de cada elemento. */
    public static final Map<Element, List<RegistryEntry<StatusEffect>>> SET_BONUS = Map.of(
            Element.FIRE, List.of(StatusEffects.FIRE_RESISTANCE, StatusEffects.STRENGTH),
            Element.ICE, List.of(StatusEffects.RESISTANCE, StatusEffects.REGENERATION),
            Element.LIGHTNING, List.of(StatusEffects.SPEED, StatusEffects.HASTE));
    public static final BlockEntityType<EggEntity> EGG_ENTITY;

    static {
        for (Element e : Element.values()) {
            TYPES.put(e, ModEntities.register(e.id + "_dragon", EntityType.Builder.create(ElementalDragonEntity::new, SpawnGroup.CREATURE)
                    .dimensions(2.4F, 1.9F).eyeHeight(1.5F).passengerAttachments(1.9F).maxTrackingRange(12), e.egg1, e.egg2));
            Item scale = Registry.register(Registries.ITEM, id(e.id + "_dragon_scale"), new Item(new Item.Settings().rarity(Rarity.RARE)
                    .component(net.minecraft.component.DataComponentTypes.FIRE_RESISTANT, net.minecraft.util.Unit.INSTANCE)));
            SCALES.put(e, scale);
            RegistryEntry<ArmorMaterial> material = ModItems.gemMaterial(e.id + "_dragon_scale", scale, 16, 3.0F, 0.1F);
            MATERIALS.put(e, material);
            ARMOR.put(e, ModItems.gemArmor(e.id + "_dragon_scale", material, 40, Rarity.RARE, e == Element.FIRE));
            EggBlock egg = Registry.register(Registries.BLOCK, id(e.id + "_dragon_egg"), new EggBlock(e, AbstractBlock.Settings.copy(Blocks.DRAGON_EGG)
                    .mapColor(MapColor.BLACK).strength(1.5F).luminance(s -> 3).nonOpaque()));
            Registry.register(Registries.ITEM, id(e.id + "_dragon_egg"), new BlockItem(egg, new Item.Settings().maxCount(1).rarity(Rarity.EPIC)) {
                @Override
                public void appendTooltip(ItemStack stack, TooltipContext context, List<net.minecraft.text.Text> tooltip, net.minecraft.item.tooltip.TooltipType type) {
                    tooltip.add(net.minecraft.text.Text.translatable(getTranslationKey() + ".desc").formatted(net.minecraft.util.Formatting.GRAY));
                }
            });
            EGGS.put(e, egg);
        }
        EGG_ENTITY = Registry.register(Registries.BLOCK_ENTITY_TYPE, id("elemental_dragon_egg"),
                BlockEntityType.Builder.create(EggEntity::new, EGGS.values().toArray(Block[]::new)).build());
    }

    private static Identifier id(String path) {
        return Identifier.of(DragonRealmMod.MOD_ID, path);
    }

    public static Element elementOf(EntityType<?> type) {
        for (var entry : TYPES.entrySet()) if (entry.getValue() == type) return entry.getKey();
        return Element.FIRE;
    }

    /** Objetos para la pestaña creativa. */
    public static List<Item> items() {
        List<Item> items = new ArrayList<>();
        for (Element e : Element.values()) {
            items.add(e.scale());
            items.addAll(e.armor());
            items.add(e.egg().asItem());
        }
        return items;
    }

    public static void init() {
        TYPES.values().forEach(type -> {
            FabricDefaultAttributeRegistry.register(type, ElementalDragonEntity.createAttributes());
            SpawnRestriction.register(type, SpawnLocationTypes.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,
                    (t, world, reason, pos, random) -> world.isSkyVisible(pos) && world.getBlockState(pos.down()).isSolidBlock(world, pos.down())
                            && (reason != SpawnReason.NATURAL || random.nextInt(3) == 0));
        });
        // Muy raros: fuego en badlands, desiertos y colinas; hielo en nieve y picos helados; rayo en junglas y sabanas.
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(BiomeKeys.BADLANDS, BiomeKeys.WOODED_BADLANDS, BiomeKeys.ERODED_BADLANDS,
                BiomeKeys.DESERT, BiomeKeys.WINDSWEPT_HILLS, BiomeKeys.STONY_PEAKS), SpawnGroup.CREATURE, Element.FIRE.type(), 1, 1, 1);
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(BiomeKeys.SNOWY_PLAINS, BiomeKeys.ICE_SPIKES, BiomeKeys.FROZEN_PEAKS,
                BiomeKeys.JAGGED_PEAKS, BiomeKeys.SNOWY_SLOPES), SpawnGroup.CREATURE, Element.ICE.type(), 1, 1, 1);
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(BiomeKeys.JUNGLE, BiomeKeys.BAMBOO_JUNGLE, BiomeKeys.SPARSE_JUNGLE,
                BiomeKeys.SAVANNA, BiomeKeys.SAVANNA_PLATEAU, BiomeKeys.WINDSWEPT_SAVANNA), SpawnGroup.CREATURE, Element.LIGHTNING.type(), 1, 1, 1);
    }

    // ------------------------------------------------------------------ huevo

    public static class EggBlock extends BlockWithEntity {
        private static final VoxelShape SHAPE = Block.createCuboidShape(4, 0, 4, 12, 13, 12);
        public final Element element;

        public EggBlock(Element element, Settings settings) {
            super(settings);
            this.element = element;
        }

        @Override
        protected com.mojang.serialization.MapCodec<? extends BlockWithEntity> getCodec() {
            return createCodec(s -> new EggBlock(element, s));
        }

        @Override
        protected BlockRenderType getRenderType(BlockState state) {
            return BlockRenderType.MODEL;
        }

        @Override
        protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
            return SHAPE;
        }

        @Override
        public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
            return new EggEntity(pos, state);
        }

        @Override
        public void onPlaced(World world, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
            if (placer != null && world.getBlockEntity(pos) instanceof EggEntity egg) egg.owner = placer.getUuid();
        }

        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
            return world.isClient ? null : validateTicker(type, EGG_ENTITY, (w, pos, s, egg) -> egg.tick((ServerWorld) w, pos));
        }
    }

    public static class EggEntity extends BlockEntity {
        public UUID owner;
        public int progress;

        public EggEntity(BlockPos pos, BlockState state) {
            super(EGG_ENTITY, pos, state);
        }

        private Element element() {
            return getCachedState().getBlock() instanceof EggBlock egg ? egg.element : Element.FIRE;
        }

        public void tick(ServerWorld world, BlockPos pos) {
            Element element = element();
            if (!element.hatchesAt(world, pos)) return;
            progress++;
            if (progress % 20 == 0) {
                world.spawnParticles(element.particle, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 4, 0.25, 0.3, 0.25, 0.02);
                markDirty();
            }
            if (progress >= HATCH_TICKS) hatch(world, pos);
        }

        /** Rompe el cascarón: nace una cría de nivel 1 domada por quien puso el huevo. */
        public ElementalDragonEntity hatch(ServerWorld world, BlockPos pos) {
            Element element = element();
            world.removeBlock(pos, false);
            ElementalDragonEntity baby = element.type().create(world);
            if (baby == null) return null;
            baby.refreshPositionAndAngles(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, world.random.nextFloat() * 360, 0);
            baby.setLevel(1);
            baby.setHealth(baby.getMaxHealth());
            if (owner != null) {
                baby.setTamed(true, true);
                baby.setOwnerUuid(owner);
            }
            world.spawnEntity(baby);
            world.playSound(null, pos, SoundEvents.ENTITY_TURTLE_EGG_HATCH, SoundCategory.BLOCKS, 1.2F, 0.7F);
            world.spawnParticles(element.particle, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 30, 0.4, 0.4, 0.4, 0.05);
            return baby;
        }

        @Override
        protected void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
            super.writeNbt(nbt, registries);
            nbt.putInt("Progress", progress);
            if (owner != null) nbt.putUuid("Owner", owner);
        }

        @Override
        protected void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
            super.readNbt(nbt, registries);
            progress = nbt.getInt("Progress");
            owner = nbt.containsUuid("Owner") ? nbt.getUuid("Owner") : null;
        }
    }

}
