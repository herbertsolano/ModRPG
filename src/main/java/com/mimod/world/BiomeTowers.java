package com.mimod.world;

import com.mimod.DragonRealmMod;
import com.mimod.entity.ModEntities;
import com.mimod.rpg.Champions;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.BlockState;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.MapColor;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.loot.LootTable;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.BiomeTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeKeys;

/**
 * Torres de jefe por bioma: el altar elige al jefe según el bioma donde está, lo vuelve campeón con nivel
 * (jugador más cercano + dificultad) y, vencido, se convierte en un cofre con el botín de ese bioma.
 */
public final class BiomeTowers {
    private BiomeTowers() {}

    /** Lo que define a un jefe de altar: quién es, sus esbirros, sus estadísticas, nombre y botín. */
    public interface BossSpec {
        EntityType<? extends MobEntity> boss();
        List<EntityType<? extends MobEntity>> minions();
        double health();
        double damage();
        double scale();
        Item weapon();
        Item helmet();
        Text title();
        RegistryKey<LootTable> loot();
    }

    public enum BiomeBoss implements BossSpec {
        // biomas del cielo (antes que la nieve: las Agujas Heladas también son frías)
        SKY_GARDENS(b -> b.matchesId(Identifier.of(DragonRealmMod.MOD_ID, "sky_gardens")), com.mimod.adventure.SkyBosses.CHERRY_GUARDIAN,
                List.of(EntityType.VEX, EntityType.SKELETON, EntityType.SKELETON), 300, 11, 1.2, Items.AIR, Items.AIR),
        FROST_SPIRES(b -> b.matchesId(Identifier.of(DragonRealmMod.MOD_ID, "frost_spires")), com.mimod.adventure.SkyBosses.FROST_QUEEN,
                List.of(EntityType.STRAY, EntityType.STRAY, com.mimod.entity.OverworldMonsters.FROST_WRAITH), 340, 12, 1.2, Items.AIR, Items.AIR),
        OCEAN(b -> b.isIn(BiomeTags.IS_OCEAN), EntityType.ELDER_GUARDIAN, List.of(EntityType.GUARDIAN, EntityType.DROWNED, EntityType.DROWNED),
                160, 8, 1.3, Items.AIR, Items.AIR),
        JUNGLE(b -> b.isIn(BiomeTags.IS_JUNGLE), EntityType.SPIDER, List.of(EntityType.CAVE_SPIDER, EntityType.CAVE_SPIDER, EntityType.SPIDER),
                180, 9, 2.2, Items.AIR, Items.AIR),
        SWAMP(b -> b.matchesKey(BiomeKeys.SWAMP) || b.matchesKey(BiomeKeys.MANGROVE_SWAMP), EntityType.WITCH,
                List.of(EntityType.SLIME, EntityType.BOGGED, EntityType.BOGGED), 200, 6, 1.4, Items.AIR, Items.AIR),
        DESERT(b -> b.matchesKey(BiomeKeys.DESERT) || b.isIn(BiomeTags.IS_BADLANDS), EntityType.HUSK,
                List.of(EntityType.HUSK, EntityType.HUSK, EntityType.SKELETON), 220, 10, 1.6, Items.GOLDEN_SWORD, Items.GOLDEN_HELMET),
        SNOW(b -> b.value().getTemperature() < 0.15F && !b.isIn(BiomeTags.IS_MOUNTAIN), EntityType.STRAY,
                List.of(EntityType.STRAY, EntityType.STRAY, EntityType.SKELETON), 200, 9, 1.5, Items.BOW, Items.CHAINMAIL_HELMET),
        MOUNTAIN(b -> b.isIn(BiomeTags.IS_MOUNTAIN) || b.isIn(BiomeTags.IS_HILL), ModEntities.CYCLOPS_KING,
                List.of(ModEntities.CYCLOPS, EntityType.SKELETON, EntityType.SKELETON), 400, 14, 1.0, Items.AIR, Items.AIR),
        SAVANNA(b -> b.isIn(BiomeTags.IS_SAVANNA), EntityType.RAVAGER, List.of(EntityType.PILLAGER, EntityType.PILLAGER, EntityType.VINDICATOR),
                260, 14, 1.2, Items.AIR, Items.AIR),
        FOREST(b -> true, EntityType.VINDICATOR, List.of(EntityType.PILLAGER, EntityType.PILLAGER, EntityType.ZOMBIE),
                220, 12, 1.4, Items.IRON_AXE, Items.IRON_HELMET);

        final Predicate<RegistryEntry<Biome>> biomes;
        public final EntityType<? extends MobEntity> boss;
        public final List<EntityType<? extends MobEntity>> minions;
        final double health, damage, scale;
        final Item weapon, helmet;

        BiomeBoss(Predicate<RegistryEntry<Biome>> biomes, EntityType<? extends MobEntity> boss, List<EntityType<? extends MobEntity>> minions,
                  double health, double damage, double scale, Item weapon, Item helmet) {
            this.biomes = biomes;
            this.boss = boss;
            this.minions = minions;
            this.health = health;
            this.damage = damage;
            this.scale = scale;
            this.weapon = weapon;
            this.helmet = helmet;
        }

        public String key() {
            return name().toLowerCase();
        }

        @Override public EntityType<? extends MobEntity> boss() { return boss; }
        @Override public List<EntityType<? extends MobEntity>> minions() { return minions; }
        @Override public double health() { return health; }
        @Override public double damage() { return damage; }
        @Override public double scale() { return scale; }
        @Override public Item weapon() { return weapon; }
        @Override public Item helmet() { return helmet; }

        @Override
        public Text title() {
            return Text.translatable("champion.mimod." + key());
        }

        /** Botín del cofre en que se convierte el altar (y del jefe al morir). */
        @Override
        public RegistryKey<LootTable> loot() {
            return RegistryKey.of(RegistryKeys.LOOT_TABLE, Identifier.of(DragonRealmMod.MOD_ID, "chests/biome_tower_" + key()));
        }

        public static BiomeBoss of(RegistryEntry<Biome> biome) {
            for (BiomeBoss boss : values()) if (boss.biomes.test(biome)) return boss;
            return FOREST;
        }
    }

    public static BiomeBoss at(ServerWorld world, BlockPos pos) {
        return BiomeBoss.of(world.getBiome(pos));
    }

    /** Altar del jefe: una oleada de esbirros y luego el campeón; del bioma, o fijo si tiene guarida ({@link #LAIR}). */
    public static class AltarBlock extends Dungeons.CoreBlock {
        public static final EnumProperty<Underground.Lair> LAIR = EnumProperty.of("lair", Underground.Lair.class);

        public AltarBlock(Settings settings) {
            super(settings, List.of(List.of()), List.of(EntityType.VINDICATOR), false, null);
            setDefaultState(getDefaultState().with(LAIR, Underground.Lair.NONE));
        }

        @Override
        protected void appendProperties(StateManager.Builder<net.minecraft.block.Block, BlockState> builder) {
            builder.add(LAIR);
        }

        public static BossSpec spec(ServerWorld world, BlockPos pos) {
            BlockState state = world.getBlockState(pos);
            if (state.contains(LAIR) && state.get(LAIR) != Underground.Lair.NONE) return state.get(LAIR);
            return at(world, pos);
        }

        @Override
        protected com.mojang.serialization.MapCodec<? extends BlockWithEntity> getCodec() {
            return createCodec(AltarBlock::new);
        }

        @Override
        protected List<EntityType<? extends MobEntity>> wave(ServerWorld world, BlockPos pos, int number) {
            return spec(world, pos).minions();
        }

        @Override
        protected EntityType<? extends MobEntity> boss(ServerWorld world, BlockPos pos) {
            return spec(world, pos).boss();
        }

        @Override
        protected void prepareBoss(ServerWorld world, BlockPos pos, MobEntity mob) {
            BossSpec boss = spec(world, pos);
            if (boss.weapon() != Items.AIR) mob.equipStack(EquipmentSlot.MAINHAND, new ItemStack(boss.weapon()));
            if (boss.helmet() != Items.AIR) mob.equipStack(EquipmentSlot.HEAD, new ItemStack(boss.helmet()));
            for (EquipmentSlot slot : EquipmentSlot.values()) mob.setEquipmentDropChance(slot, 0F);
            if (ModEntities.BOSSES.contains(mob.getType())) mob.addCommandTag("mimod_own_bar");
            Champions.promote(mob, Champions.levelAt(world, pos), boss.health() * 1.5, boss.damage(), boss.scale(), boss.title(), boss.loot());
        }

        @Override
        protected RegistryKey<LootTable> loot(ServerWorld world, BlockPos pos) {
            return spec(world, pos).loot();
        }
    }

    public static final AltarBlock ALTAR = Registry.register(Registries.BLOCK, Identifier.of(DragonRealmMod.MOD_ID, "boss_altar"),
            new AltarBlock(AbstractBlock.Settings.create().mapColor(MapColor.GOLD).strength(-1F, 3600000F).sounds(BlockSoundGroup.STONE)
                    .luminance(s -> 9).dropsNothing()));
    public static final Item ALTAR_ITEM = Registry.register(Registries.ITEM, Identifier.of(DragonRealmMod.MOD_ID, "boss_altar"),
            new BlockItem(ALTAR, new Item.Settings()));

    public static void init() {
        Champions.init();
        Underground.init();
    }
}
