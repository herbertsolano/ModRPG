package com.mimod.rpg;

import com.mimod.DragonRealmMod;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.loot.LootTable;
import net.minecraft.loot.context.LootContextParameterSet;
import net.minecraft.loot.context.LootContextParameters;
import net.minecraft.loot.context.LootContextTypes;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Difficulty;

/**
 * Campeones: cualquier criatura (del mod o vanilla) puede volverse jefe con nivel. El nivel sale del jugador más cercano y
 * de la dificultad; sube vida, daño y tamaño, pone barra de jefe y, al morir, da experiencia y botín escalados.
 * Se guarda en etiquetas de la entidad ({@code mimod_champion}, {@code mimod_lvl_N}, {@code mimod_loot_<tabla>}).
 */
public final class Champions {
    private Champions() {}

    public static final String TAG = "mimod_champion";
    private static final String LEVEL = "mimod_lvl_", LOOT = "mimod_loot_";
    private static final Identifier MODIFIER = Identifier.of(DragonRealmMod.MOD_ID, "champion");
    private static final Map<UUID, ServerBossBar> BARS = new HashMap<>();

    /** Nivel del jugador para escalar jefes: su línea de combate. */
    public static int playerLevel(PlayerEntity player) {
        return Skills.level(player, Skills.Line.COMBAT);
    }

    /** Extra por dificultad: fácil 0, normal 3, difícil 6. */
    public static int difficultyBonus(ServerWorld world) {
        Difficulty d = world.getDifficulty();
        return d == Difficulty.HARD ? 6 : d == Difficulty.NORMAL ? 3 : 0;
    }

    /** Nivel para un campeón que aparece en {@code pos}: jugador más cercano + dificultad. */
    public static int levelAt(ServerWorld world, BlockPos pos) {
        PlayerEntity player = world.getClosestPlayer(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 64, false);
        return Math.max(1, (player == null ? 1 : playerLevel(player)) + difficultyBonus(world));
    }

    /**
     * Vuelve campeón a {@code mob}: vida base mínima {@code health}, daño mínimo {@code damage}, tamaño {@code scale};
     * cada nivel +6 % de vida y +4 % de daño. {@code loot}: tabla que se tira 1 + nivel/8 veces al morir (o null).
     */
    public static void promote(MobEntity mob, int level, double health, double damage, double scale, Text name, RegistryKey<LootTable> loot) {
        if (!mob.addCommandTag(TAG)) return;
        mob.addCommandTag(LEVEL + level);
        if (loot != null) mob.addCommandTag(LOOT + loot.getValue().toString());
        set(mob, EntityAttributes.GENERIC_MAX_HEALTH, Math.max(health, base(mob, EntityAttributes.GENERIC_MAX_HEALTH)), 0.06 * level);
        if (mob.getAttributeInstance(EntityAttributes.GENERIC_ATTACK_DAMAGE) != null) {
            set(mob, EntityAttributes.GENERIC_ATTACK_DAMAGE, Math.max(damage, base(mob, EntityAttributes.GENERIC_ATTACK_DAMAGE)), 0.04 * level);
        }
        if (scale != 1.0) set(mob, EntityAttributes.GENERIC_SCALE, scale, 0);
        set(mob, EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 0.8, 0);
        mob.setHealth(mob.getMaxHealth());
        mob.setCustomName(Text.empty().append(name).append(Text.literal(" · ").formatted(Formatting.GRAY))
                .append(Text.translatable("champion.mimod.level", level).formatted(Formatting.GOLD)));
        mob.setCustomNameVisible(true);
        mob.setPersistent();
    }

    private static double base(MobEntity mob, RegistryEntry<EntityAttribute> attribute) {
        EntityAttributeInstance instance = mob.getAttributeInstance(attribute);
        return instance == null ? 0 : instance.getBaseValue();
    }

    private static void set(MobEntity mob, RegistryEntry<EntityAttribute> attribute, double base, double bonus) {
        EntityAttributeInstance instance = mob.getAttributeInstance(attribute);
        if (instance == null) return;
        instance.setBaseValue(base);
        instance.removeModifier(MODIFIER);
        if (bonus > 0) instance.addPersistentModifier(new EntityAttributeModifier(MODIFIER, bonus, EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE));
    }

    public static boolean isChampion(LivingEntity entity) {
        return entity.getCommandTags().contains(TAG);
    }

    public static int level(LivingEntity entity) {
        for (String tag : entity.getCommandTags()) if (tag.startsWith(LEVEL)) return Integer.parseInt(tag.substring(LEVEL.length()));
        return 0;
    }

    /** Veces que se tira el botín: 1 + nivel/8 + 1 en difícil. */
    public static int lootRolls(int level, Difficulty difficulty) {
        return 1 + level / 8 + (difficulty == Difficulty.HARD ? 1 : 0);
    }

    /** Experiencia que suelta: 30 + 6 por nivel. */
    public static int experience(int level) {
        return 30 + 6 * level;
    }

    private static void onDeath(LivingEntity entity, net.minecraft.entity.damage.DamageSource source) {
        if (!(entity.getWorld() instanceof ServerWorld world) || !isChampion(entity)) return;
        ServerBossBar bar = BARS.remove(entity.getUuid());
        if (bar != null) bar.clearPlayers();
        if (!(source.getAttacker() instanceof ServerPlayerEntity)) return;
        int level = level(entity);
        ExperienceOrbEntity.spawn(world, entity.getPos(), experience(level));
        for (String tag : entity.getCommandTags()) {
            if (!tag.startsWith(LOOT)) continue;
            LootTable table = world.getServer().getReloadableRegistries()
                    .getLootTable(RegistryKey.of(RegistryKeys.LOOT_TABLE, Identifier.of(tag.substring(LOOT.length()))));
            LootContextParameterSet params = new LootContextParameterSet.Builder(world).add(LootContextParameters.ORIGIN, entity.getPos())
                    .build(LootContextTypes.CHEST);
            for (int i = 0, n = lootRolls(level, world.getDifficulty()); i < n; i++) {
                for (ItemStack stack : table.generateLoot(params)) entity.dropStack(stack);
            }
        }
    }

    /** Barra de jefe de los campeones que no tienen una propia. */
    private static void tickBars(ServerWorld world) {
        if (world.getTime() % 10 != 0) return;
        BARS.entrySet().removeIf(e -> {
            for (ServerWorld w : world.getServer().getWorlds()) {
                if (w.getEntity(e.getKey()) instanceof LivingEntity living && living.isAlive()) return false;
            }
            e.getValue().clearPlayers();
            return true;
        });
        for (var entity : world.iterateEntities()) {
            if (!(entity instanceof MobEntity mob) || !mob.isAlive() || !isChampion(mob) || mob.getCommandTags().contains("mimod_own_bar")) continue;
            ServerBossBar bar = BARS.computeIfAbsent(mob.getUuid(), id -> new ServerBossBar(mob.getDisplayName(), BossBar.Color.RED, BossBar.Style.NOTCHED_10));
            bar.setPercent(mob.getHealth() / mob.getMaxHealth());
            for (ServerPlayerEntity player : world.getPlayers()) {
                if (player.squaredDistanceTo(mob) < 48 * 48) bar.addPlayer(player);
                else bar.removePlayer(player);
            }
        }
    }

    public static void init() {
        ServerLivingEntityEvents.AFTER_DEATH.register(Champions::onDeath);
        ServerTickEvents.END_WORLD_TICK.register(Champions::tickBars);
    }
}
