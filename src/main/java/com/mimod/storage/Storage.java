package com.mimod.storage;

import com.mimod.Channel;
import com.mimod.Register;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.component.ComponentType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Rarity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.GlobalPos;
import net.minecraft.world.World;

import java.util.List;

import static com.mimod.DragonRealmMod.id;

/** Sistema de almacenamiento: terminal, mando inalámbrico, pantalla y paquetes. */
public final class Storage {
    private Storage() {}

    public static final StorageTerminalBlock TERMINAL = Register.block("storage_terminal",
            new StorageTerminalBlock(AbstractBlock.Settings.copy(Blocks.IRON_BLOCK).strength(3.0F, 6.0F).luminance(s -> 6)));

    public static final StorageCableBlock CABLE = Register.block("storage_cable",
            new StorageCableBlock(AbstractBlock.Settings.copy(Blocks.IRON_BARS).strength(1.0F).nonOpaque()));

    public static final StoragePortBlock IMPORTER = Register.block("storage_importer",
            new StoragePortBlock(false, AbstractBlock.Settings.copy(Blocks.IRON_BLOCK).strength(2.0F)));
    public static final StoragePortBlock EXPORTER = Register.block("storage_exporter",
            new StoragePortBlock(true, AbstractBlock.Settings.copy(Blocks.IRON_BLOCK).strength(2.0F)));
    public static final BlockEntityType<StoragePortBlock.PortEntity> PORT_ENTITY = Registry.register(
            Registries.BLOCK_ENTITY_TYPE, id("storage_port"),
            BlockEntityType.Builder.create(StoragePortBlock.PortEntity::new, IMPORTER, EXPORTER).build());

    public static final ComponentType<GlobalPos> LINKED_TERMINAL = Register.component("linked_terminal", GlobalPos.CODEC, GlobalPos.PACKET_CODEC);
    public static final Item WIRELESS_TERMINAL = Register.item("wireless_terminal", new WirelessTerminalItem(new Item.Settings().rarity(Rarity.RARE)));

    public static final ScreenHandlerType<StorageScreenHandler> SCREEN_HANDLER = Register.window("storage_terminal", StorageScreenHandler::new);

    private static final PacketCodec<RegistryByteBuf, StorageNetwork.Entry> ENTRY_CODEC = PacketCodec.tuple(
            ItemStack.PACKET_CODEC, StorageNetwork.Entry::stack, PacketCodecs.VAR_INT, StorageNetwork.Entry::count, StorageNetwork.Entry::new);

    /** Servidor → cliente: contenido de la red. */
    public static final Channel<List<StorageNetwork.Entry>> CONTENTS = Channel.toClient("storage_contents", ENTRY_CODEC.collect(PacketCodecs.toList()));

    /** Cliente → servidor: clic en la cuadrícula (prototipo vacío = guardar lo del cursor). */
    public record Click(ItemStack prototype, int button, boolean shift) {}

    public static final Channel<Click> CLICK = Channel.toServer("storage_click", PacketCodec.tuple(ItemStack.OPTIONAL_PACKET_CODEC, Click::prototype,
            PacketCodecs.VAR_INT, Click::button, PacketCodecs.BOOL, Click::shift, Click::new), (player, click) -> {
        if (player.currentScreenHandler instanceof StorageScreenHandler handler) handler.clickGrid(player, click.prototype, click.button, click.shift);
    });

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
    }
}
