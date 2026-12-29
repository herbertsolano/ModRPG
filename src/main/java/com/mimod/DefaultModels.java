package com.mimod;

import com.mimod.magic.Magic;
import com.mimod.world.Woods;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.LeavesBlock;
import net.minecraft.block.PillarBlock;
import net.minecraft.block.PlantBlock;
import net.minecraft.item.Item;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.item.ToolItem;
import net.minecraft.registry.Registries;
import net.minecraft.state.property.Properties;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static com.mimod.DragonRealmMod.id;

/**
 * Modelos que no necesitan archivo: salen del tipo de objeto o bloque y de la textura con su mismo nombre.
 * Solo se escribe el JSON de los que son distintos. {@code exists} dice si un archivo está en {@code assets/mimod/}.
 */
public final class DefaultModels {
    private DefaultModels() {}

    private static final Pattern STAGE = Pattern.compile("_stage\\d$"), WOOD = Pattern.compile("^(stripped_)?(maple|void"
            + Arrays.stream(Woods.Wood.values()).map(w -> "|" + w.id).collect(Collectors.joining()) + ")_");

    /** JSON del modelo {@code path} ({@code item/…} o {@code block/…}), o null si no se puede deducir. */
    public static String model(String path, Predicate<String> exists) {
        String name = path.substring(path.indexOf('/') + 1);
        return path.startsWith("item/") ? item(name, exists) : path.startsWith("block/") ? block(name, exists) : null;
    }

    private static String item(String name, Predicate<String> exists) {
        Item item = Registries.ITEM.get(id(name));
        if (item instanceof SpawnEggItem) return parent("minecraft:item/template_spawn_egg");
        if (item instanceof Magic.SpellBookItem book) return textured("minecraft:item/generated", "layer0", "item/spell_book/" + book.spell.look());
        if (exists.test("textures/item/" + name + ".png")) {
            String held = name.endsWith("_spear") || name.endsWith("_scythe") ? "mimod:item/long_weapon"
                    : "minecraft:item/" + (item instanceof ToolItem || item instanceof Magic.StaffItem ? "handheld" : "generated");
            return textured(held, "layer0", "item/" + name);
        }
        if (Block.getBlockFromItem(item) instanceof PlantBlock && exists.test("textures/block/" + name + ".png")) return textured("minecraft:item/generated", "layer0", "block/" + name);
        for (String part : List.of("", "_inventory", "_bottom", "_head"))
            if (exists.test("models/block/" + name + part + ".json")) return parent("mimod:block/" + name + part);
        for (String part : List.of("_inventory", "_bottom", ""))
            if (wooden(name + part) != null || part.isEmpty() && block(name, exists) != null) return parent("mimod:block/" + name + part);
        return null;
    }

    private static String block(String name, Predicate<String> exists) {
        String wooden = wooden(name);
        if (wooden != null) return wooden;
        if (!exists.test("textures/block/" + name + ".png")) return null;
        if (STAGE.matcher(name).find()) return textured("minecraft:block/crop", "crop", "block/" + name);
        return switch (owner(name)) {
            case PlantBlock b -> textured("minecraft:block/cross", "cross", "block/" + name);
            case LeavesBlock b -> textured("minecraft:block/leaves", "all", "block/" + name);
            default -> textured("minecraft:block/cube_all", "all", "block/" + name);
        };
    }

    /** Las piezas de una madera nueva usan los modelos del abeto con sus propias texturas. */
    private static String wooden(String name) {
        var wood = WOOD.matcher(name);
        if (!wood.find()) return null;
        try (var in = DefaultModels.class.getResourceAsStream("/assets/minecraft/models/block/" + wood.replaceFirst("$1spruce_") + ".json")) {
            return in == null ? null : new String(in.readAllBytes(), StandardCharsets.UTF_8).replaceAll("minecraft:block/(stripped_)?spruce_", "mimod:block/$1" + wood.group(2) + "_");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Bloque al que pertenece una textura: {@code tomato_stage3} → {@code tomato}. */
    private static Block owner(String name) {
        for (String n = name; ; n = n.substring(0, n.lastIndexOf('_'))) {
            if (Registries.BLOCK.containsId(id(n)) || n.indexOf('_') < 0) return Registries.BLOCK.get(id(n));
        }
    }

    /** Modelo de un estado de bloque y cuánto se gira. */
    public record Variant(BlockState state, String model, int x, int y) {}

    /** Estados de un bloque sin archivo: un solo modelo, tumbado si es un tronco y girado si mira a un lado. */
    public static List<Variant> variants(Block block) {
        String model = "block/" + Registries.BLOCK.getId(block).getPath();
        return block.getStateManager().getStates().stream().map(state -> {
            if (block instanceof PillarBlock) return switch (state.get(PillarBlock.AXIS)) {
                case X -> new Variant(state, model + "_horizontal", 90, 90);
                case Y -> new Variant(state, model, 0, 0);
                case Z -> new Variant(state, model + "_horizontal", 90, 0);
            };
            int y = state.contains(Properties.HORIZONTAL_FACING) ? ((int) state.get(Properties.HORIZONTAL_FACING).asRotation() + 180) % 360 : 0;
            return new Variant(state, model, 0, y);
        }).toList();
    }

    private static String parent(String parent) {
        return "{\"parent\": \"" + parent + "\"}";
    }

    private static String textured(String parent, String key, String texture) {
        return "{\"parent\": \"" + parent + "\", \"textures\": {\"" + key + "\": \"mimod:" + texture + "\"}}";
    }
}
