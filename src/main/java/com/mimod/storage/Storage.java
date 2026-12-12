package com.mimod.storage;

import com.mimod.DragonRealmMod;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Blocks;
import net.minecraft.component.ComponentType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.resource.featuretoggle.FeatureFlags;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.GlobalPos;
import net.minecraft.world.World;

import java.util.List;

/** Sistema de almacenamiento: terminal, mando inalámbrico, pantalla y paquetes. */
public final class Storage {
    private Storage() {}

    public static final StorageTerminalBlock TERMINAL = Registry.register(Registries.BLOCK, id("storage_terminal"),
            new StorageTerminalBlock(AbstractBlock.Settings.copy(Blocks.IRON_BLOCK).strength(3.0F, 6.0F).luminance(s -> 6)));
    public static final Item TERMINAL_ITEM = Registry.register(Registries.ITEM, id("storage_terminal"), new BlockItem(TERMINAL, new Item.Settings()));

    public static final StorageCableBlock CABLE = Registry.register(Registries.BLOCK, id("storage_cable"),
            new StorageCableBlock(AbstractBlock.Settings.copy(Blocks.IRON_BARS).strength(1.0F).nonOpaque()));
    public static final Item CABLE_ITEM = Registry.register(Registries.ITEM, id("storage_cable"), new BlockItem(CABLE, new Item.Settings()));

    public static final com.mojang.serialization.MapCodec<StoragePortBlock> IMPORTER_CODEC =
            AbstractBlock.createCodec(settings -> new StoragePortBlock(false, settings));
    public static final com.mojang.serialization.MapCodec<StoragePortBlock> EXPORTER_CODEC =
            AbstractBlock.createCodec(settings -> new StoragePortBlock(true, settings));
    public static final StoragePortBlock IMPORTER = Registry.register(Registries.BLOCK, id("storage_importer"),
            new StoragePortBlock(false, AbstractBlock.Settings.copy(Blocks.IRON_BLOCK).strength(2.0F)));
    public static final StoragePortBlock EXPORTER = Registry.register(Registries.BLOCK, id("storage_exporter"),
            new StoragePortBlock(true, AbstractBlock.Settings.copy(Blocks.IRON_BLOCK).strength(2.0F)));
    public static final Item IMPORTER_ITEM = Registry.register(Registries.ITEM, id("storage_importer"), new BlockItem(IMPORTER, new Item.Settings()));
    public static final Item EXPORTER_ITEM = Registry.register(Registries.ITEM, id("storage_exporter"), new BlockItem(EXPORTER, new Item.Settings()));
    public static final net.minecraft.block.entity.BlockEntityType<StoragePortBlock.PortEntity> PORT_ENTITY = Registry.register(
            Registries.BLOCK_ENTITY_TYPE, id("storage_port"),
            net.minecraft.block.entity.BlockEntityType.Builder.create(StoragePortBlock.PortEntity::new, IMPORTER, EXPORTER).build());

    public static final ComponentType<GlobalPos> LINKED_TERMINAL = Registry.register(Registries.DATA_COMPONENT_TYPE, id("linked_terminal"),
            ComponentType.<GlobalPos>builder().codec(GlobalPos.CODEC).packetCodec(GlobalPos.PACKET_CODEC).build());
    public static final Item WIRELESS_TERMINAL = Registry.register(Registries.ITEM, id("wireless_terminal"),
            new WirelessTerminalItem(new Item.Settings().rarity(Rarity.RARE)));

    public static final ScreenHandlerType<StorageScreenHandler> SCREEN_HANDLER = Registry.register(Registries.SCREEN_HANDLER,
            id("storage_terminal"), new ScreenHandlerType<>(StorageScreenHandler::new, FeatureFlags.VANILLA_FEATURES));

    private static final PacketCodec<RegistryByteBuf, StorageNetwork.Entry> ENTRY_CODEC = PacketCodec.tuple(
            ItemStack.PACKET_CODEC, StorageNetwork.Entry::stack, PacketCodecs.VAR_INT, StorageNetwork.Entry::count, StorageNetwork.Entry::new);

    /** Servidor → cliente: contenido de la red. */
    public record ContentsPayload(List<StorageNetwork.Entry> entries) implements CustomPayload {
        public static final Id<ContentsPayload> ID = new Id<>(id("storage_contents"));
        public static final PacketCodec<RegistryByteBuf, ContentsPayload> CODEC =
                ENTRY_CODEC.collect(PacketCodecs.toList()).xmap(ContentsPayload::new, ContentsPayload::entries);

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    /** Cliente → servidor: clic en la cuadrícula (prototipo vacío = guardar lo del cursor). */
    public record ClickPayload(ItemStack prototype, int button, boolean shift) implements CustomPayload {
        public static final Id<ClickPayload> ID = new Id<>(id("storage_click"));
        public static final PacketCodec<RegistryByteBuf, ClickPayload> CODEC = PacketCodec.tuple(
                ItemStack.OPTIONAL_PACKET_CODEC, ClickPayload::prototype, PacketCodecs.VAR_INT, ClickPayload::button,
                PacketCodecs.BOOL, ClickPayload::shift, ClickPayload::new);

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    private static Identifier id(String name) {
        return Identifier.of(DragonRealmMod.MOD_ID, name);
    }

    public static void open(PlayerEntity player, World world, BlockPos terminal, boolean remote) {
        player.openHandledScreen(new SimpleNamedScreenHandlerFactory(
                (syncId, inventory, p) -> new StorageScreenHandler(syncId, inventory, world, terminal, remote),
                Text.translatable("screen.mimod.storage")));
        if (player.currentScreenHandler instanceof StorageScreenHandler handler && player instanceof ServerPlayerEntity server) {
            handler.sync(server, true);
        }
    }

    public static void init() {
        Drawers.init();
        PayloadTypeRegistry.playS2C().register(ContentsPayload.ID, ContentsPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(ClickPayload.ID, ClickPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ClickPayload.ID, (payload, context) -> {
            if (context.player().currentScreenHandler instanceof StorageScreenHandler handler) {
                handler.clickGrid(context.player(), payload.prototype(), payload.button(), payload.shift());
            }
        });
    }
}
