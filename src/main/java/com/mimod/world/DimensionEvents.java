package com.mimod.world;

import com.mimod.adventure.Adventures;
import com.mimod.adventure.GreatWorm;
import com.mimod.entity.BossBarSupport;
import com.mimod.entity.DimensionMobs;
import com.mimod.entity.LeviathanEntity;
import com.mimod.entity.ModEntities;
import com.mimod.item.ModItems;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.SmallFireballEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.loot.context.LootContextParameterSet;
import net.minecraft.loot.context.LootContextParameters;
import net.minecraft.loot.context.LootContextTypes;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static net.minecraft.server.command.CommandManager.literal;

/** Eventos propios de cada dimensión (además de los del mundo normal en {@link WorldEvents}).
 *  Cada minuto, en una dimensión con jugadores y sin evento, hay 1 de 15 de que empiece uno suyo (3 minutos).
 *  Hordas: oleadas de las criaturas de la dimensión. Peligros: clima que daña o molesta. Bendiciones: caen objetos y dan mejoras.
 *  Al acabar, quien haya matado criaturas del evento (o aguantado un peligro) recibe un botín del tesoro de esa dimensión.
 *  En el mundo normal, «Temblores» saca al gusano colosal. Comando: /eventodim <nombre> y /eventodim fin. */
public final class DimensionEvents {
    private DimensionEvents() {}

    public enum Kind { HORDE, HAZARD, BLESSING, BOSS }

    public enum Event {
        TREMORS("overworld", Kind.BOSS, Formatting.GOLD, ParticleTypes.ASH),
        ASH_STORM("the_nether", Kind.HAZARD, Formatting.DARK_GRAY, ParticleTypes.ASH),
        SOUL_HUNT("the_nether", Kind.HORDE, Formatting.AQUA, ModParticles.SOUL_FLAME),
        VOID_WINDS("the_end", Kind.HAZARD, Formatting.DARK_PURPLE, ModParticles.VOID_MOTE),
        STARFALL("the_end", Kind.BLESSING, Formatting.LIGHT_PURPLE, ModParticles.GLINT),
        VOID_RIFT("void_lands", Kind.HORDE, Formatting.DARK_PURPLE, ModParticles.RUNE),
        CRYSTAL_RAIN("void_lands", Kind.BLESSING, Formatting.AQUA, ModParticles.GLINT),
        DRAGON_FLIGHT("dragon_realm", Kind.HORDE, Formatting.RED, ModParticles.DRAGON_FLAME),
        FIRE_RAIN("dragon_realm", Kind.HAZARD, Formatting.GOLD, ModParticles.EMBER),
        SILENCE("sculk_abyss", Kind.HAZARD, Formatting.DARK_AQUA, ModParticles.ECHO),
        ECHO_SWARM("sculk_abyss", Kind.HORDE, Formatting.DARK_AQUA, ModParticles.ECHO),
        THUNDERSTORM("sky_realm", Kind.HAZARD, Formatting.YELLOW, ModParticles.SPARK),
        GOLDEN_WINDS("sky_realm", Kind.BLESSING, Formatting.GOLD, ParticleTypes.CLOUD),
        TIDE_SURGE("sea_abyss", Kind.HORDE, Formatting.BLUE, ParticleTypes.BUBBLE),
        LEVIATHAN_HUNT("sea_abyss", Kind.BOSS, Formatting.DARK_AQUA, ParticleTypes.BUBBLE),
        BIOLUMINESCENCE("sea_abyss", Kind.BLESSING, Formatting.GREEN, ModParticles.JELLYFISH);

        public final String dimension;
        public final Kind kind;
        public final Formatting color;
        public final ParticleEffect particle;

        Event(String dimension, Kind kind, Formatting color, ParticleEffect particle) {
            this.dimension = dimension;
            this.kind = kind;
            this.color = color;
            this.particle = particle;
        }

        public String key() {
            return name().toLowerCase();
        }

        public static List<Event> of(String dimension) {
            List<Event> out = new ArrayList<>();
            for (Event e : values()) if (e.dimension.equals(dimension)) out.add(e);
            return out;
        }
    }

    public static final String TAG = "mimod_dim_event";
    public static final int DURATION = 3600, COOLDOWN = 6000;

    private record Active(Event event, long until) {}
    private static final Map<RegistryKey<World>, Active> ACTIVE = new HashMap<>();
    private static final Map<RegistryKey<World>, Long> NEXT = new HashMap<>();
    private static final Map<UUID, Integer> KILLS = new HashMap<>();

    public static Event active(World world) {
        Active a = ACTIVE.get(world.getRegistryKey());
        return a == null ? null : a.event();
    }

    private static String dimension(World world) {
        return world.getRegistryKey().getValue().getPath();
    }

    /** 1 entre N cada minuto; con los días (nivel de {@link MobProgression}) llegan más a menudo. */
    public static int odds(String dimension, int tier) {
        return Math.max(4, Math.round((dimension.equals("overworld") ? 40 : 15) / WorldEvents.mobEventFactor(tier)));
    }

    /** Eventos que pueden empezar solos: el gusano colosal espera a la primera etapa de dificultad (día 5). */
    public static List<Event> choices(String dimension, int tier) {
        return Event.of(dimension).stream().filter(e -> e != Event.TREMORS || tier > 0).toList();
    }

    public static void start(ServerWorld world, Event event) {
        if (event == Event.LEVIATHAN_HUNT && !hunt(world)) event = Event.TIDE_SURGE;    // sin agua honda cerca, solo sube la marea
        ACTIVE.put(world.getRegistryKey(), new Active(event, world.getTime() + DURATION));
        broadcast(world, Text.translatable("dimevent.mimod." + event.key() + ".start").formatted(event.color, Formatting.BOLD));
        if (event == Event.TREMORS) {
            var players = world.getPlayers(p -> !p.isSpectator());
            if (!players.isEmpty()) spawnWorm(world, players.get(world.random.nextInt(players.size())));
        }
    }

    /** Termina el evento: botín para quien mató criaturas del evento o aguantó un peligro. */
    public static void stop(ServerWorld world) {
        Active a = ACTIVE.remove(world.getRegistryKey());
        if (a == null) return;
        NEXT.put(world.getRegistryKey(), world.getTime() + COOLDOWN);
        for (ServerPlayerEntity player : world.getPlayers(p -> !p.isSpectator())) {
            int kills = KILLS.getOrDefault(player.getUuid(), 0);
            if (kills > 0 || a.event().kind == Kind.HAZARD) reward(world, player);
            KILLS.remove(player.getUuid());
        }
        broadcast(world, Text.translatable("dimevent.mimod.end").formatted(Formatting.GRAY));
    }

    /** Cuenta una muerte de criatura del evento para el premio final. */
    public static void credit(PlayerEntity player) {
        KILLS.merge(player.getUuid(), 1, Integer::sum);
    }

    public static void reward(ServerWorld world, ServerPlayerEntity player) {
        var table = world.getServer().getReloadableRegistries().getLootTable(Adventures.treasureLoot(world.getRegistryKey()));
        var items = table.generateLoot(new LootContextParameterSet.Builder(world).add(LootContextParameters.ORIGIN, player.getPos()).build(LootContextTypes.CHEST));
        for (ItemStack stack : items) player.getInventory().offerOrDrop(stack);
        player.sendMessage(Text.translatable("dimevent.mimod.reward").formatted(Formatting.GOLD), false);
    }

    private static void broadcast(ServerWorld world, Text text) {
        for (ServerPlayerEntity p : world.getPlayers()) p.sendMessage(text, false);
    }

    /** Sitio donde aparecer cerca de {@code center}: suelo con dos bloques libres encima; si no hay, junto al jugador. */
    public static BlockPos groundNear(ServerWorld world, BlockPos center, int min, int max) {
        for (int tries = 0; tries < 12; tries++) {
            double angle = world.random.nextDouble() * Math.PI * 2, dist = min + world.random.nextDouble() * (max - min);
            int x = center.getX() + (int) (Math.cos(angle) * dist), z = center.getZ() + (int) (Math.sin(angle) * dist);
            for (int y = center.getY() + 6; y > center.getY() - 10; y--) {
                BlockPos pos = new BlockPos(x, y, z);
                if (world.getBlockState(pos.down()).isSolidBlock(world, pos.down()) && !world.getBlockState(pos).isSolidBlock(world, pos)
                        && !world.getBlockState(pos.up()).isSolidBlock(world, pos.up())) return pos;
            }
        }
        return center.add(world.random.nextBetween(-2, 2), 0, world.random.nextBetween(-2, 2));
    }

    private static List<EntityType<? extends MobEntity>> mobs(Event event) {
        List<EntityType<? extends MobEntity>> out = new ArrayList<>(DimensionMobs.BY_DIMENSION.getOrDefault(event.dimension, List.of()));
        switch (event.dimension) {
            case "the_nether" -> out.addAll(List.of(EntityType.WITHER_SKELETON, EntityType.BLAZE));
            case "the_end", "void_lands" -> out.add(EntityType.ENDERMAN);
            case "sea_abyss" -> out.add(EntityType.DROWNED);
            case "dragon_realm" -> out.add(EntityType.PHANTOM);
            default -> {}
        }
        return out;
    }

    /** Saca hasta {@code count} criaturas del evento junto al jugador (con tope cerca). Devuelve cuántas salieron. */
    public static int spawnHorde(ServerWorld world, ServerPlayerEntity player, Event event, int count, int cap) {
        var types = mobs(event);
        if (types.isEmpty()) return 0;
        long near = world.getEntitiesByClass(MobEntity.class, player.getBoundingBox().expand(32), m -> m.getCommandTags().contains(TAG)).size();
        int spawned = 0;
        for (int i = 0; i < count && near + spawned < cap; i++) {
            MobEntity mob = Waves.place(world, types.get(world.random.nextInt(types.size())), groundNear(world, player.getBlockPos(), 8, 18), m -> {
                m.addCommandTag(TAG);
                m.setTarget(player);
            });
            if (mob == null) continue;
            spawned++;
            world.spawnParticles(event.particle, mob.getX(), mob.getY() + 1, mob.getZ(), 20, 0.4, 0.6, 0.4, 0.02);
        }
        return spawned;
    }

    public static GreatWorm.GreatWormEntity spawnWorm(ServerWorld world, PlayerEntity player) {
        return spawnWorm(world, player, MobProgression.tier(world));
    }

    /** Antes de la etapa 3 (día 30) sale debilitado y con un solo gusano de mina. */
    public static GreatWorm.GreatWormEntity spawnWorm(ServerWorld world, PlayerEntity player, int tier) {
        boolean early = tier < 3;
        GreatWorm.GreatWormEntity worm = Waves.place(world, GreatWorm.GREAT_WORM, groundNear(world, player.getBlockPos(), 10, 16), w -> {
            w.addCommandTag(TAG);
            w.setTarget(player);
        });
        if (worm == null) return null;
        if (early) BossBarSupport.weaken(worm);
        BossBarSupport.summon(world, worm, ModEntities.MINE_WORM, early ? 1 : 3);
        return worm;
    }

    /** Un leviatán sale de lo hondo a por un jugador; false si no encuentra dónde. */
    private static boolean hunt(ServerWorld world) {
        for (ServerPlayerEntity player : world.getPlayers(p -> !p.isSpectator())) {
            LeviathanEntity leviathan = LeviathanEntity.appear(world, player);
            if (leviathan != null) return leviathan.addCommandTag(TAG);
        }
        return false;
    }

    /** Objetos que caen en las bendiciones. */
    private static List<Item> drops(Event event) {
        return switch (event) {
            case STARFALL -> List.of(Items.ENDER_PEARL, Items.CHORUS_FRUIT, Items.POPPED_CHORUS_FRUIT, Items.SHULKER_SHELL, Items.EXPERIENCE_BOTTLE);
            case CRYSTAL_RAIN -> List.of(Items.AMETHYST_SHARD, ModItems.REFINING_CRYSTAL, ModItems.VOID_SHARD, Items.QUARTZ, Items.DIAMOND);
            case GOLDEN_WINDS -> List.of(Items.FEATHER, Items.GOLD_NUGGET, Items.GOLD_INGOT, Items.EMERALD, Items.PHANTOM_MEMBRANE);
            case BIOLUMINESCENCE -> List.of(Items.GLOW_INK_SAC, Items.PRISMARINE_CRYSTALS, Items.TROPICAL_FISH, Items.NAUTILUS_SHELL, Items.HEART_OF_THE_SEA);
            default -> List.of();
        };
    }

    /** Lo que hace el evento a un jugador cada segundo. Devuelve cuántas cosas creó (criaturas, objetos, rayos…) para los tests. */
    public static int tickPlayer(ServerWorld world, ServerPlayerEntity player, Event event) {
        int made = 0;
        world.spawnParticles(event.particle, player.getX(), player.getY() + 3, player.getZ(), 15, 6, 2, 6, 0.01);
        switch (event.kind) {
            case HORDE -> {
                if (world.random.nextInt(3) == 0) made += spawnHorde(world, player, event, 2, 6);
            }
            case HAZARD -> {
                if (world.random.nextInt(6) == 0) made += spawnHorde(world, player, event, 1, 3);
                made += hazard(world, player, event);
            }
            case BLESSING -> {
                blessing(player, event);
                if (world.random.nextInt(2) == 0) {
                    var list = drops(event);
                    Item item = list.get(Math.min(list.size() - 1, (int) (Math.pow(world.random.nextDouble(), 2.5) * list.size())));
                    Vec3d at = player.getPos().add(world.random.nextGaussian() * 4, 6, world.random.nextGaussian() * 4);
                    ItemEntity drop = new ItemEntity(world, at.x, at.y, at.z, new ItemStack(item));
                    if (world.spawnEntity(drop)) made++;
                    world.spawnParticles(event.particle, at.x, at.y, at.z, 10, 0.2, 0.2, 0.2, 0.02);
                }
            }
            case BOSS -> {
                if (event != Event.TREMORS) break;
                if (world.random.nextInt(8) == 0) {
                    BlockPos pos = groundNear(world, player.getBlockPos(), 6, 12);
                    if (ModEntities.MINE_WORM.spawn(world, pos, SpawnReason.EVENT) != null) made++;
                }
                if (world.random.nextInt(4) == 0) player.addVelocity(world.random.nextGaussian() * 0.05, 0, world.random.nextGaussian() * 0.05);
            }
        }
        return made;
    }

    private static int hazard(ServerWorld world, ServerPlayerEntity player, Event event) {
        if (player.isCreative()) return 0;
        switch (event) {
            case ASH_STORM -> {
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 40, 0));
                if (!player.hasStatusEffect(StatusEffects.FIRE_RESISTANCE) && world.random.nextInt(5) == 0) player.setOnFireFor(2);
            }
            case VOID_WINDS -> {
                if (world.random.nextInt(4) == 0) {
                    player.addStatusEffect(new StatusEffectInstance(StatusEffects.LEVITATION, 30, 0));
                    player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 100, 0));
                }
            }
            case FIRE_RAIN -> {
                Vec3d at = player.getPos().add(world.random.nextGaussian() * 6, 14, world.random.nextGaussian() * 6);
                SmallFireballEntity ball = new SmallFireballEntity(world, at.x, at.y, at.z, new Vec3d(0, -1, 0));
                if (world.spawnEntity(ball)) return 1;
            }
            case SILENCE -> player.addStatusEffect(new StatusEffectInstance(StatusEffects.DARKNESS, 60, 0));
            case THUNDERSTORM -> {
                if (world.random.nextInt(3) != 0) return 0;
                Vec3d at = player.getPos().add(world.random.nextGaussian() * 8, 0, world.random.nextGaussian() * 8);
                Waves.lightning(world, at, true);
                if (at.distanceTo(player.getPos()) < 3) player.damage(world.getDamageSources().lightningBolt(), 4F);
                return 1;
            }
            default -> {}
        }
        return 0;
    }

    private static void blessing(ServerPlayerEntity player, Event event) {
        switch (event) {
            case STARFALL -> player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 60, 0));
            case CRYSTAL_RAIN -> player.addStatusEffect(new StatusEffectInstance(StatusEffects.HASTE, 60, 1));
            case GOLDEN_WINDS -> {
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 60, 1));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.JUMP_BOOST, 60, 1));
            }
            case BIOLUMINESCENCE -> {
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 300, 0));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.DOLPHINS_GRACE, 60, 0));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.WATER_BREATHING, 60, 0));
            }
            default -> {}
        }
    }

    public static void init() {
        ServerTickEvents.END_WORLD_TICK.register(world -> {
            Active a = ACTIVE.get(world.getRegistryKey());
            if (a == null) {
                if (world.getTime() % 1200 != 0 || world.getTime() < NEXT.getOrDefault(world.getRegistryKey(), 0L)) return;
                int tier = MobProgression.tier(world);
                var events = choices(dimension(world), tier);
                if (events.isEmpty() || world.getPlayers(p -> !p.isSpectator()).isEmpty()) return;
                int odds = odds(dimension(world), tier);
                if (world.random.nextInt(odds) == 0) start(world, events.get(world.random.nextInt(events.size())));
                return;
            }
            if (world.getTime() >= a.until()) {
                stop(world);
                return;
            }
            if (world.getTime() % 20 != 0) return;
            for (ServerPlayerEntity player : world.getPlayers(p -> !p.isSpectator())) tickPlayer(world, player, a.event());
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity.getCommandTags().contains(TAG) && source.getAttacker() instanceof PlayerEntity player) credit(player);
        });
        CommandRegistrationCallback.EVENT.register((dispatcher, access, env) -> {
            var root = literal("eventodim").requires(source -> source.hasPermissionLevel(2));
            for (Event event : Event.values()) root.then(literal(event.key()).executes(c -> {
                start(c.getSource().getWorld(), event);
                return 1;
            }));
            dispatcher.register(root.then(literal("fin").executes(c -> {
                stop(c.getSource().getWorld());
                return 1;
            })));
        });
    }
}
