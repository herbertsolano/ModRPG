package com.mimod;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.minecraft.block.Block;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.component.ComponentType;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.resource.featuretoggle.FeatureFlags;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.world.gen.feature.Feature;

import static com.mimod.DragonRealmMod.id;

/** Registra bloques, objetos y demás con el prefijo del mod. */
public final class Register {
    private Register() {}

    public static <T extends Item> T item(String name, T item) {
        return Registry.register(Registries.ITEM, id(name), item);
    }

    /** Bloque con su objeto para llevarlo encima ({@code block.asItem()}). */
    public static <T extends Block> T block(String name, T block) {
        return block(name, block, new Item.Settings());
    }

    public static <T extends Block> T block(String name, T block, Item.Settings settings) {
        bare(name, block);
        item(name, new BlockItem(block, settings));
        return block;
    }

    /** Bloque sin objeto, o con uno propio que se registra aparte. */
    public static <T extends Block> T bare(String name, T block) {
        return Registry.register(Registries.BLOCK, id(name), block);
    }

    public static <T extends BlockEntity> BlockEntityType<T> entity(String name, BlockEntityType.BlockEntityFactory<T> factory, Block... blocks) {
        return Registry.register(Registries.BLOCK_ENTITY_TYPE, id(name), BlockEntityType.Builder.create(factory, blocks).build());
    }

    /** Dato que un objeto lleva consigo y que el cliente también ve. */
    public static <T> ComponentType<T> component(String name, Codec<T> codec, PacketCodec<? super RegistryByteBuf, T> packet) {
        return Registry.register(Registries.DATA_COMPONENT_TYPE, id(name), ComponentType.<T>builder().codec(codec).packetCodec(packet).build());
    }

    /** Ventana con ranuras. */
    public static <T extends ScreenHandler> ScreenHandlerType<T> window(String name, ScreenHandlerType.Factory<T> factory) {
        return Registry.register(Registries.SCREEN_HANDLER, id(name), new ScreenHandlerType<>(factory, FeatureFlags.VANILLA_FEATURES));
    }

    /** Ventana que recibe un número al abrirse: su tamaño, su nivel… */
    public static <T extends ScreenHandler> ScreenHandlerType<T> sizedWindow(String name, ExtendedScreenHandlerType.ExtendedFactory<T, Integer> factory) {
        return Registry.register(Registries.SCREEN_HANDLER, id(name), new ExtendedScreenHandlerType<>(factory, PacketCodecs.VAR_INT.cast()));
    }

    public static <T extends Feature<?>> T feature(String name, T feature) {
        return Registry.register(Registries.FEATURE, id(name), feature);
    }
}
