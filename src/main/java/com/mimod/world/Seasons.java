package com.mimod.world;

import com.mimod.DragonRealmMod;
import com.mimod.config.ServerConfig;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.BiomeTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.LightType;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

import static net.minecraft.server.command.CommandManager.literal;

/**
 * Estaciones del mundo normal, según los días y la opción «Días por estación» (0 = apagadas). Primavera: los cultivos crecen un 50 % más.
 * Verano: un 20 %. Otoño: la mitad de las cosechas dan un producto extra. Invierno: nieva en los biomas templados, los cultivos al aire libre
 * crecen a la mitad y los monstruos nacen con un nivel más. Hierba y hojas cambian de color (mixin de bioma en el cliente).
 */
public final class Seasons {
    private Seasons() {}

    public enum Season {
        SPRING("primavera", Formatting.GREEN, 0.5F), SUMMER("verano", Formatting.YELLOW, 0.2F), AUTUMN("otono", Formatting.GOLD, 0F),
        WINTER("invierno", Formatting.AQUA, 0F);

        /** Nombre en /estacion. */
        public final String command;
        public final Formatting color;
        /** Probabilidad de un crecimiento extra en cada tick al azar del cultivo. */
        public final float growth;

        Season(String command, Formatting color, float growth) {
            this.command = command;
            this.color = color;
            this.growth = growth;
        }

        public String key() {
            return "season.mimod." + name().toLowerCase(java.util.Locale.ROOT);
        }

        public MutableText text() {
            return Text.translatable(key()).formatted(color);
        }
    }

    /** Estación que toca con esa hora del mundo; null si están apagadas ({@code days} = 0). El mundo empieza en primavera. */
    public static Season at(long timeOfDay, int days) {
        return days <= 0 ? null : Season.values()[(int) (timeOfDay / 24000L / days % 4)];
    }

    /** Días que faltan para la siguiente, contando hoy. */
    public static long daysLeft(long timeOfDay, int days) {
        return days - timeOfDay / 24000L % days;
    }

    private static int length() {
        return ServerConfig.get(ServerConfig.Option.SEASON_DAYS);
    }

    /** Estación de ese mundo: solo hay en el mundo normal. */
    public static Season current(World world) {
        return world.getRegistryKey() == World.OVERWORLD ? at(world.getTimeOfDay(), length()) : null;
    }

    // ---------------------------------------------------------------- biomas templados

    /** Del servidor y del cliente por separado: en un jugador conviven los dos y sus biomas son objetos distintos. */
    private static volatile Set<Biome> serverBiomes = Set.of(), clientBiomes = Set.of();
    private static volatile Season serverSeason, clientSeason;

    /** Con estaciones marcadas: del mundo normal, con lluvia, ni fríos ni tropicales. */
    private static Set<Biome> temperate(DynamicRegistryManager registries) {
        Set<Biome> set = Collections.newSetFromMap(new IdentityHashMap<>());
        for (var entry : registries.get(RegistryKeys.BIOME).iterateEntries(BiomeTags.IS_OVERWORLD)) {
            Biome biome = entry.value();
            if (biome.hasPrecipitation() && biome.getTemperature() >= 0.15F && biome.getTemperature() < 0.95F) set.add(biome);
        }
        return set;
    }

    public static boolean isTemperate(Biome biome) {
        return serverBiomes.contains(biome) || clientBiomes.contains(biome);
    }

    /** ¿Nieva ahora en ese bioma por ser invierno? */
    public static boolean snows(Biome biome) {
        return serverSeason == Season.WINTER && serverBiomes.contains(biome) || clientSeason == Season.WINTER && clientBiomes.contains(biome);
    }

    /** El cliente avisa de su mundo cada tick; true si ha cambiado la estación y hay que volver a colorear el terreno. */
    public static boolean clientTick(World world) {
        if (world == null) {
            clientBiomes = Set.of();
            clientSeason = null;
            return false;
        }
        if (clientBiomes.isEmpty()) clientBiomes = temperate(world.getRegistryManager());
        Season now = current(world);
        if (now == clientSeason) return false;
        clientSeason = now;
        return true;
    }

    public static Season clientSeason() {
        return clientSeason;
    }

    /** Color de la hierba o las hojas de un bioma templado en la estación del cliente. */
    public static int tint(Biome biome, int color, boolean foliage) {
        Season season = clientSeason;
        return season == null || !clientBiomes.contains(biome) ? color : tint(season, color, foliage);
    }

    public static int tint(Season season, int color, boolean foliage) {
        return switch (season) {
            case SPRING -> blend(color, 0x7BE04A, 0.2F);
            case SUMMER -> color;
            case AUTUMN -> foliage ? blend(color, 0xD07A28, 0.7F) : blend(color, 0xC8A03C, 0.45F);
            case WINTER -> foliage ? blend(color, 0xA89880, 0.45F) : blend(color, 0xA8B0A0, 0.5F);
        };
    }

    private static int blend(int a, int b, float t) {
        int out = 0;
        for (int shift = 0; shift <= 16; shift += 8) out |= Math.round((a >> shift & 255) * (1 - t) + (b >> shift & 255) * t) << shift;
        return out;
    }

    // ---------------------------------------------------------------- nieve

    /** Cuaja la nieve de invierno: mismas reglas que la vanilla, sin mirar la temperatura. */
    public static boolean settles(ServerWorld world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        return pos.getY() >= world.getBottomY() && pos.getY() < world.getTopY() && world.getLightLevel(LightType.BLOCK, pos) < 10
                && (state.isAir() || state.isOf(Blocks.SNOW)) && Blocks.SNOW.getDefaultState().canPlaceAt(world, pos);
    }

    /** Pasado el invierno, la nieve en capas al aire libre se derrite en los biomas templados. */
    public static boolean melts(ServerWorld world, BlockPos pos) {
        Season season = current(world);
        return season != null && season != Season.WINTER && serverBiomes.contains(world.getBiome(pos).value()) && world.isSkyVisible(pos);
    }

    // ---------------------------------------------------------------- cultivos

    /** Invierno: la mitad de los ticks de un cultivo al aire libre se pierden (bajo techo crece normal). */
    public static boolean stunted(ServerWorld world, BlockPos pos) {
        return current(world) == Season.WINTER && world.isSkyVisible(pos) && world.random.nextBoolean();
    }

    public static boolean growsExtra(ServerWorld world) {
        Season season = current(world);
        return season != null && season.growth > 0 && world.random.nextFloat() < season.growth;
    }

    /** Otoño: la mitad de las cosechas maduras dan uno más (el producto; si no tiene, la semilla). Devuelve el extra o vacío. */
    public static ItemStack autumnCrop(ServerWorld world, BlockPos pos, BlockState state) {
        if (current(world) != Season.AUTUMN || !QualityOfLife.mature(state) || world.random.nextBoolean()) return ItemStack.EMPTY;
        List<ItemStack> drops = Block.getDroppedStacks(state, world, pos, null);
        Item seed = state.getBlock().asItem();
        ItemStack best = drops.stream().filter(s -> !s.isOf(seed)).findFirst().orElse(drops.isEmpty() ? ItemStack.EMPTY : drops.getFirst());
        ItemStack extra = best.isEmpty() ? ItemStack.EMPTY : best.copyWithCount(1);
        if (!extra.isEmpty()) Block.dropStack(world, pos, extra);
        return extra;
    }

    // ---------------------------------------------------------------- calendario

    /** «Otoño, quedan 3 días» o el aviso de que están apagadas. */
    public static Text describe(World world) {
        ServerWorld overworld = world.getServer().getOverworld();
        Season season = current(overworld);
        return season == null ? Text.translatable("season.mimod.off")
                : Text.translatable("season.mimod.now", season.text(), daysLeft(overworld.getTimeOfDay(), length()));
    }

    public static class CalendarItem extends Item {
        public CalendarItem(Settings settings) {
            super(settings);
        }

        @Override
        public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
            if (!world.isClient) {
                player.sendMessage(describe(world), false);
                Season season = current(world.getServer().getOverworld());
                if (season != null) player.sendMessage(Text.translatable(season.key() + ".desc").formatted(Formatting.GRAY), false);
            }
            return TypedActionResult.success(player.getStackInHand(hand), world.isClient);
        }
    }

    public static final Item CALENDAR = Registry.register(Registries.ITEM, Identifier.of(DragonRealmMod.MOD_ID, "calendar"), new CalendarItem(new Item.Settings().maxCount(1)));

    private static boolean started;

    public static void init() {
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            serverBiomes = temperate(server.getRegistryManager());
            started = false;
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            serverBiomes = Set.of();
            serverSeason = null;
        });
        ServerTickEvents.END_WORLD_TICK.register(world -> {
            if (world.getRegistryKey() != World.OVERWORLD || world.getTime() % 20 != 0) return;
            Season now = current(world);
            if (now == serverSeason && started) return;
            serverSeason = now;
            if (started && now != null) world.getServer().getPlayerManager().broadcast(Text.translatable("season.mimod.starts", now.text())
                    .append(" ").append(Text.translatable(now.key() + ".desc").formatted(Formatting.GRAY)), false);
            started = true;
        });
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, be) -> {
            if (world instanceof ServerWorld sw && !player.isCreative()) autumnCrop(sw, pos, state);
        });
        CommandRegistrationCallback.EVENT.register((dispatcher, access, env) -> {
            var root = literal("estacion").executes(c -> {
                c.getSource().sendFeedback(() -> describe(c.getSource().getWorld()), false);
                return 1;
            });
            for (Season season : Season.values()) root.then(literal(season.command).requires(s -> s.hasPermissionLevel(2)).executes(c -> skipTo(c.getSource().getServer().getOverworld(), season)));
            dispatcher.register(root);
        });
    }

    /** Adelanta los días hasta el primero de esa estación. */
    public static int skipTo(ServerWorld world, Season season) {
        int days = length();
        if (days <= 0) return 0;
        long day = world.getTimeOfDay() / 24000L;
        do day++; while (at(day * 24000L, days) != season || day % days != 0);
        world.setTimeOfDay(day * 24000L + 1000L);
        return 1;
    }
}
