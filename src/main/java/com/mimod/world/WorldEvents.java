package com.mimod.world;

import static net.minecraft.server.command.CommandManager.literal;

import com.mimod.entity.ModEntities;
import com.mimod.item.ModItems;
import java.util.List;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;

/**
 * Eventos al azar al anochecer en el mundo normal: luna de sangre (monstruos más fuertes), lluvia de
 * meteoritos (caen con minerales) e invasión del vacío. Duran la noche. Comando de op: /evento.
 */
public final class WorldEvents {
    private WorldEvents() {}

    public enum Type {
        BLOOD_MOON("sangre", Formatting.DARK_RED), METEOR_SHOWER("meteoros", Formatting.GOLD), VOID_INVASION("invasion", Formatting.DARK_PURPLE),
        VILLAGE_SIEGE("asedio", Formatting.DARK_PURPLE), ECLIPSE("eclipse", Formatting.DARK_GRAY),
        BANDIT_RAID("bandidos", Formatting.DARK_RED), CARAVAN("caravana", Formatting.GOLD);

        public final String command;
        public final Formatting color;

        Type(String command, Formatting color) {
            this.command = command;
            this.color = color;
        }
    }

    public static final String INVADER_TAG = "mimod_invasion";
    private static final int DURATION = 10000;
    private static final List<Item> METEOR_DROPS = List.of(Items.RAW_IRON, Items.RAW_GOLD, Items.DIAMOND, Items.EMERALD, ModItems.VOID_SHARD,
            ModItems.REFINING_CRYSTAL);
    private static Type active;
    private static long until;
    private static long rolledDay = -1;

    public static Type active() {
        return active;
    }

    /** Elige el evento de esta noche (o ninguno): 10 % sangre, 10 % meteoritos, 8 % invasión, 6 % asedio, 2 % eclipse, 6 % bandidos.
     *  (Las caravanas pasan de día: {@link Caravans}.) */
    public static Type roll(Random random) {
        return roll(random, 0);
    }

    /** Los eventos con monstruos se vuelven más comunes con los días: ×(1 + 0,3·nivel), nivel = {@link MobProgression#tier} (0..5). */
    public static Type roll(Random random, int tier) {
        float m = mobEventFactor(tier), r = random.nextFloat(), c;
        if (r < (c = 0.10F * m)) return Type.BLOOD_MOON;
        if (r < (c += 0.10F)) return Type.METEOR_SHOWER;
        if (r < (c += 0.08F * m)) return Type.VOID_INVASION;
        if (r < (c += 0.06F * m)) return Type.VILLAGE_SIEGE;
        if (r < (c += 0.02F)) return Type.ECLIPSE;
        return r < c + 0.06F * m ? Type.BANDIT_RAID : null;
    }

    public static float mobEventFactor(int tier) {
        return 1 + 0.3F * Math.max(0, tier);
    }

    public static void start(MinecraftServer server, Type type) {
        if (type == Type.BANDIT_RAID || type == Type.CARAVAN) {
            // asalto: solo si alguien está en una aldea; caravana: cerca de cualquier jugador
            ServerWorld world = server.getOverworld();
            world.getPlayers(p -> !p.isSpectator() && (type == Type.CARAVAN || world.isNearOccupiedPointOfInterest(p.getBlockPos(), 2))).stream()
                    .findFirst().ifPresent(p -> {
                        if (type == Type.BANDIT_RAID) Caravans.raid(world, p.getBlockPos());
                        else Caravans.spawn(world, around(world, p.getBlockPos(), 18, 26));
                    });
            return;
        }
        if (type == Type.VILLAGE_SIEGE) {
            // Solo si alguien está en una aldea (cerca de camas o mesas de trabajo ocupadas).
            ServerWorld world = server.getOverworld();
            world.getPlayers(p -> !p.isSpectator() && world.isNearOccupiedPointOfInterest(p.getBlockPos(), 2)).stream()
                    .findFirst().ifPresent(p -> VillageSiege.start(world, p.getBlockPos()));
            return;
        }
        if (type == Type.ECLIPSE) {
            ServerWorld world = server.getOverworld();
            var players = world.getPlayers(p -> !p.isSpectator());
            if (players.isEmpty()) return;
            server.getPlayerManager().broadcast(Text.translatable("event.mimod.eclipse.start").formatted(type.color, Formatting.BOLD), false);
            eclipse(world, players.get(world.random.nextInt(players.size())).getBlockPos());
            return;
        }
        active = type;
        until = server.getOverworld().getTime() + DURATION;
        server.getPlayerManager().broadcast(Text.translatable("event.mimod." + type.command + ".start").formatted(type.color, Formatting.BOLD), false);
    }

    public static void stop(MinecraftServer server) {
        if (active == null) return;
        server.getPlayerManager().broadcast(Text.translatable("event.mimod.end").formatted(Formatting.GRAY), false);
        active = null;
    }

    public static void init() {
        VillageSiege.init();
        Caravans.init();
        Weather.init();
        ServerTickEvents.END_WORLD_TICK.register(world -> {
            if (world.getRegistryKey() != World.OVERWORLD) return;
            long time = world.getTimeOfDay() % 24000, day = world.getTimeOfDay() / 24000;
            if (time >= 13000 && time < 14000 && rolledDay != day) {
                rolledDay = day;
                Type type = active == null && com.mimod.config.ServerConfig.on(com.mimod.config.ServerConfig.Option.WORLD_EVENTS) ? roll(world.random, MobProgression.tier(world)) : null;
                if (type != null) start(world.getServer(), type);
            }
            tickMeteors(world);
            if (active == null || world.getTime() % 20 != 0) return;
            if (world.getTime() >= until) {
                stop(world.getServer());
                return;
            }
            for (ServerPlayerEntity player : world.getPlayers()) {
                if (player.isSpectator()) continue;
                if (active == Type.METEOR_SHOWER && world.random.nextInt(5) == 0) launchMeteor(world, around(world, player.getBlockPos(), 10, 28));
                if (active == Type.VOID_INVASION && world.random.nextInt(8) == 0) invade(world, player);
                if (active == Type.BLOOD_MOON && world.getDifficulty() != net.minecraft.world.Difficulty.PEACEFUL && world.random.nextInt(4) == 0
                        && world.getEntitiesByClass(HostileEntity.class, player.getBoundingBox().expand(48), e -> true).size() < BLOOD_MOON_CAP) {
                    for (int i = 1 + world.random.nextInt(2); i > 0; i--) bloodMoonSpawn(world, around(world, player.getBlockPos(), 16, 32));
                }
            }
        });
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (active == Type.BLOOD_MOON && world.getRegistryKey() == World.OVERWORLD && entity instanceof HostileEntity hostile) bloodMoon(hostile);
        });
        CommandRegistrationCallback.EVENT.register((dispatcher, access, env) -> {
            var root = literal("evento").requires(source -> source.hasPermissionLevel(2));
            for (Type type : Type.values()) root.then(literal(type.command).executes(c -> {
                if (type == Type.VILLAGE_SIEGE) VillageSiege.start(c.getSource().getWorld(), BlockPos.ofFloored(c.getSource().getPosition()));
                else if (type == Type.BANDIT_RAID) Caravans.raid(c.getSource().getWorld(), BlockPos.ofFloored(c.getSource().getPosition()));
                else if (type == Type.CARAVAN) Caravans.spawn(c.getSource().getWorld(), BlockPos.ofFloored(c.getSource().getPosition()));
                else if (type == Type.ECLIPSE) {
                    c.getSource().getServer().getPlayerManager().broadcast(Text.translatable("event.mimod.eclipse.start").formatted(type.color, Formatting.BOLD), false);
                    eclipse(c.getSource().getWorld(), BlockPos.ofFloored(c.getSource().getPosition()));
                } else start(c.getSource().getServer(), type);
                return 1;
            }));
            dispatcher.register(root.then(literal("fin").executes(c -> {
                stop(c.getSource().getServer());
                return 1;
            })));
        });
    }

    /** Luna de sangre: el monstruo sale con Fuerza y Velocidad. */
    /** Luna de sangre: tope de monstruos a 48 bloques de cada jugador para las apariciones extra. */
    public static final int BLOOD_MOON_CAP = 30;
    private static final java.util.List<net.minecraft.entity.EntityType<? extends HostileEntity>> BLOOD_MOON_MOBS = java.util.List.of(
            net.minecraft.entity.EntityType.ZOMBIE, net.minecraft.entity.EntityType.ZOMBIE, net.minecraft.entity.EntityType.SKELETON,
            net.minecraft.entity.EntityType.SPIDER, net.minecraft.entity.EntityType.CREEPER, net.minecraft.entity.EntityType.HUSK,
            net.minecraft.entity.EntityType.WITCH);

    /** Monstruo extra de la luna de sangre en {@code ground} (si hay suelo firme y hueco). Ya sale con Fuerza y Velocidad. */
    public static HostileEntity bloodMoonSpawn(ServerWorld world, BlockPos ground) {
        if (!world.getBlockState(ground.down()).isSolidBlock(world, ground.down()) || !world.getBlockState(ground).isAir()
                || !world.getBlockState(ground.up()).isAir()) return null;
        HostileEntity mob = BLOOD_MOON_MOBS.get(world.random.nextInt(BLOOD_MOON_MOBS.size())).create(world);
        if (mob == null) return null;
        mob.refreshPositionAndAngles(ground.getX() + 0.5, ground.getY(), ground.getZ() + 0.5, world.random.nextFloat() * 360F, 0F);
        mob.initialize(world, world.getLocalDifficulty(ground), net.minecraft.entity.SpawnReason.EVENT, null);
        bloodMoon(mob);
        world.spawnEntity(mob);
        return mob;
    }

    public static void bloodMoon(HostileEntity hostile) {
        hostile.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, DURATION, 0));
        hostile.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, DURATION, 0));
    }

    /** Punto de la superficie a entre {@code min} y {@code max} bloques. */
    public static BlockPos around(ServerWorld world, BlockPos center, int min, int max) {
        double angle = world.random.nextDouble() * Math.PI * 2, distance = min + world.random.nextDouble() * (max - min);
        int x = center.getX() + (int) (Math.cos(angle) * distance), z = center.getZ() + (int) (Math.sin(angle) * distance);
        return new BlockPos(x, world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z), z);
    }

    /** Meteoritos en el aire: bloque de magma que cae envuelto en llamas y explota al tocar el suelo. */
    private static final java.util.List<net.minecraft.entity.FallingBlockEntity> FALLING = new java.util.ArrayList<>();
    public static final int METEOR_HEIGHT = 40;

    public static int fallingMeteors() {
        return FALLING.size();
    }

    /** Lanza un meteorito desde {@value #METEOR_HEIGHT} bloques sobre {@code ground}. */
    public static net.minecraft.entity.FallingBlockEntity launchMeteor(ServerWorld world, BlockPos ground) {
        BlockPos sky = ground.up(METEOR_HEIGHT);
        if (!world.getBlockState(sky).isAir()) {
            meteor(world, ground);
            return null;
        }
        var rock = net.minecraft.entity.FallingBlockEntity.spawnFromBlock(world, sky, Blocks.MAGMA_BLOCK.getDefaultState());
        rock.dropItem = false;
        rock.setVelocity(0, -1.6, 0);
        rock.setFireTicks(200);
        world.playSound(null, sky, net.minecraft.sound.SoundEvents.ENTITY_FIREWORK_ROCKET_LAUNCH, net.minecraft.sound.SoundCategory.WEATHER, 4F, 0.5F);
        FALLING.add(rock);
        return rock;
    }

    private static void tickMeteors(ServerWorld world) {
        for (var it = FALLING.iterator(); it.hasNext(); ) {
            var rock = it.next();
            if (rock.getWorld() != world) continue;
            if (rock.isRemoved() || rock.isOnGround()) {
                it.remove();
                BlockPos at = rock.getBlockPos();
                if (world.getBlockState(at).isOf(Blocks.MAGMA_BLOCK)) world.setBlockState(at, Blocks.AIR.getDefaultState());
                rock.discard();
                meteor(world, at);
                continue;
            }
            // Estela de fuego y humo.
            world.spawnParticles(net.minecraft.particle.ParticleTypes.FLAME, rock.getX(), rock.getY() + 0.5, rock.getZ(), 12, 0.4, 0.4, 0.4, 0.02);
            world.spawnParticles(net.minecraft.particle.ParticleTypes.LARGE_SMOKE, rock.getX(), rock.getY() + 1.2, rock.getZ(), 6, 0.3, 0.6, 0.3, 0.01);
            world.spawnParticles(net.minecraft.particle.ParticleTypes.LAVA, rock.getX(), rock.getY() + 0.5, rock.getZ(), 2, 0.2, 0.2, 0.2, 0);
        }
    }

    /** Cae un meteorito en {@code ground}: explosión sin romper bloques, magma y un mineral de premio. */
    public static ItemEntity meteor(ServerWorld world, BlockPos ground) {
        world.createExplosion(null, ground.getX() + 0.5, ground.getY() + 0.5, ground.getZ() + 0.5, 2F, true, World.ExplosionSourceType.NONE);
        if (!world.getBlockState(ground.down()).isAir()) world.setBlockState(ground.down(), Blocks.MAGMA_BLOCK.getDefaultState());
        ItemEntity drop = new ItemEntity(world, ground.getX() + 0.5, ground.getY() + 0.5, ground.getZ() + 0.5,
                new ItemStack(METEOR_DROPS.get(world.random.nextInt(METEOR_DROPS.size()))));
        drop.setInvulnerable(true); // la explosión deja fuego: que el premio no se queme
        world.spawnEntity(drop);
        return drop;
    }

    /** Eclipse: todos los jefes aparecen debilitados (mitad de vida, menos daño) a 24-32 bloques. Devuelve los jefes. */
    public static List<MobEntity> eclipse(ServerWorld world, BlockPos center) {
        List<MobEntity> bosses = new java.util.ArrayList<>();
        for (EntityType<? extends MobEntity> type : ModEntities.BOSSES) {
            BlockPos at = around(world, center, 24, 32);
            MobEntity boss = type.spawn(world, at, SpawnReason.EVENT);
            if (boss == null) continue;
            com.mimod.entity.BossBarSupport.weaken(boss);
            boss.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, 600, 0));
            bosses.add(boss);
        }
        world.playSound(null, center, net.minecraft.sound.SoundEvents.ENTITY_WITHER_SPAWN, net.minecraft.sound.SoundCategory.HOSTILE, 1F, 0.6F);
        return bosses;
    }

    /** Invasión: aparecen 1-2 enemigos del vacío cerca del jugador (máximo 6 a la vez). Devuelve cuántos. */
    public static int invade(ServerWorld world, ServerPlayerEntity player) {
        int near = world.getEntitiesByClass(MobEntity.class, player.getBoundingBox().expand(48), e -> e.getCommandTags().contains(INVADER_TAG)).size();
        int count = Math.min(6 - near, 1 + world.random.nextInt(2));
        for (int i = 0; i < count; i++) {
            EntityType<? extends MobEntity> type = world.random.nextBoolean() ? ModEntities.VOID_CROSSBOWMAN : ModEntities.VOID_WATCHER;
            MobEntity mob = type.create(world);
            if (mob == null) continue;
            BlockPos at = around(world, player.getBlockPos(), 12, 20);
            mob.refreshPositionAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, world.random.nextFloat() * 360F, 0F);
            mob.initialize(world, world.getLocalDifficulty(at), SpawnReason.EVENT, null);
            mob.addCommandTag(INVADER_TAG);
            world.spawnEntity(mob);
        }
        return Math.max(count, 0);
    }
}
