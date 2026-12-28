package com.mimod.world;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.enums.BedPart;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.BiomeTags;
import net.minecraft.state.property.Properties;
import net.minecraft.state.property.Property;
import net.minecraft.structure.StructurePlacementData;
import net.minecraft.structure.StructureTemplate;
import net.minecraft.structure.processor.StructureProcessor;
import net.minecraft.structure.processor.StructureProcessorType;
import net.minecraft.util.DyeColor;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.ChunkRegion;
import net.minecraft.world.WorldView;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeKeys;

import static com.mimod.DragonRealmMod.id;

/**
 * Procesador {@code mimod:biome_palette} (idea de Formations): al colocar una estructura cambia la madera de roble por la del
 * bioma (abeto, jungla, acacia, roble oscuro, abedul, cerezo, mangle) y da a cada cama un color al azar.
 */
public final class BiomePalette extends StructureProcessor {
    public static final BiomePalette INSTANCE = new BiomePalette();
    public static final MapCodec<BiomePalette> CODEC = MapCodec.unit(INSTANCE);
    public static final StructureProcessorType<BiomePalette> TYPE = Registry.register(Registries.STRUCTURE_PROCESSOR,
            id("biome_palette"), () -> CODEC);

    private BiomePalette() {}

    public static void init() {}

    /** Madera que toca en el bioma ("oak" si no cambia). */
    public static String wood(RegistryEntry<Biome> biome) {
        if (biome.matchesKey(BiomeKeys.CHERRY_GROVE)) return "cherry";
        if (biome.matchesKey(BiomeKeys.DARK_FOREST)) return "dark_oak";
        if (biome.matchesKey(BiomeKeys.MANGROVE_SWAMP) || biome.matchesKey(BiomeKeys.SWAMP)) return "mangrove";
        if (biome.matchesKey(BiomeKeys.BIRCH_FOREST) || biome.matchesKey(BiomeKeys.OLD_GROWTH_BIRCH_FOREST)) return "birch";
        if (biome.isIn(BiomeTags.IS_JUNGLE)) return "jungle";
        if (biome.isIn(BiomeTags.IS_SAVANNA)) return "acacia";
        if (biome.isIn(BiomeTags.IS_TAIGA) || biome.value().getTemperature() < 0.15F) return "spruce";
        return "oak";
    }

    /** El mismo bloque con otra madera, copiando sus propiedades; el original si no existe. */
    public static BlockState swapWood(BlockState state, String wood) {
        Identifier id = Registries.BLOCK.getId(state.getBlock());
        String path = id.getPath();
        if (!id.getNamespace().equals("minecraft") || wood.equals("oak") || !(path.startsWith("oak_") || path.startsWith("stripped_oak_"))) return state;
        String swapped = path.replaceFirst("oak_", wood + "_");
        Block block = Registries.BLOCK.get(Identifier.ofVanilla(swapped));
        return block == Blocks.AIR ? state : copy(state, block.getDefaultState());
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    static BlockState copy(BlockState from, BlockState to) {
        for (Property property : from.getProperties()) to = to.withIfExists(property, from.get(property));
        return to;
    }

    /** Color de la cama según la posición de la cabecera (así las dos mitades coinciden). */
    public static BlockState recolorBed(BlockState state, BlockPos pos) {
        if (!(state.getBlock() instanceof BedBlock)) return state;
        BlockPos head = state.get(Properties.BED_PART) == BedPart.HEAD ? pos : pos.offset(state.get(Properties.HORIZONTAL_FACING));
        DyeColor color = DyeColor.values()[Math.floorMod((int) (head.asLong() * 31 + (head.asLong() >>> 17)), 16)];
        Block bed = Registries.BLOCK.get(Identifier.ofVanilla(color.getName() + "_bed"));
        return copy(state, bed.getDefaultState());
    }

    /** Bioma sin salir de los chunks que se están generando (una pieza grande puede pasarse; {@code getBiome} se cerraba). */
    public static RegistryEntry<Biome> biomeAt(WorldView world, BlockPos pos) {
        // En la generación solo los chunks a distancia ≤ 1 del centro tienen biomas garantizados.
        if (world instanceof ChunkRegion region && region.getCenterPos().getChebyshevDistance(pos.getX() >> 4, pos.getZ() >> 4) > 1)
            pos = region.getCenterPos().getCenterAtY(pos.getY());
        return world.getBiomeForNoiseGen(pos.getX() >> 2, pos.getY() >> 2, pos.getZ() >> 2);
    }

    @Override
    public StructureTemplate.StructureBlockInfo process(WorldView world, BlockPos pos, BlockPos pivot, StructureTemplate.StructureBlockInfo original,
                                                         StructureTemplate.StructureBlockInfo current, StructurePlacementData data) {
        BlockState state = current.state();
        BlockState result = recolorBed(state, current.pos());
        if (result == state) result = swapWood(state, wood(biomeAt(world, current.pos())));
        return result == state ? current : new StructureTemplate.StructureBlockInfo(current.pos(), result, current.nbt());
    }

    @Override
    protected StructureProcessorType<?> getType() {
        return TYPE;
    }
}
