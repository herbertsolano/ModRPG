package com.mimod.world;

import com.mimod.DragonRealmMod;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.entity.LootableContainerBlockEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.loot.LootTable;
import net.minecraft.loot.context.LootContextParameterSet;
import net.minecraft.loot.context.LootContextParameters;
import net.minecraft.loot.context.LootContextTypes;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Botín por jugador (idea de Lootr): un cofre de estructura guarda su tabla de botín y cada jugador que lo abre
 * ve su propio contenido, generado para él. Así nadie se queda sin botín en un servidor.
 */
public final class PersonalLoot {
    public record Data(String table, long seed, Map<String, List<ItemStack>> players) {
        static final Codec<Data> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("table").forGetter(Data::table),
                Codec.LONG.fieldOf("seed").forGetter(Data::seed),
                Codec.unboundedMap(Codec.STRING, ItemStack.OPTIONAL_CODEC.listOf()).fieldOf("players").forGetter(Data::players)
        ).apply(i, Data::new));
    }

    public static final AttachmentType<Data> DATA = AttachmentRegistry.<Data>builder()
            .persistent(Data.CODEC).buildAndRegister(Identifier.of(DragonRealmMod.MOD_ID, "personal_loot"));

    private PersonalLoot() {}

    public static void init() {
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (world.isClient || player.isSpectator() || player.shouldCancelInteraction()
                    || !(player instanceof ServerPlayerEntity sp) || !(world.getBlockEntity(hit.getBlockPos()) instanceof LootableContainerBlockEntity box))
                return ActionResult.PASS;
            SimpleInventory inv = personal(sp, box);
            if (inv == null) return ActionResult.PASS;
            int rows = inv.size() / 9;
            ScreenHandlerType<GenericContainerScreenHandler> type = switch (rows) {
                case 1 -> ScreenHandlerType.GENERIC_9X1;
                case 2 -> ScreenHandlerType.GENERIC_9X2;
                case 4 -> ScreenHandlerType.GENERIC_9X4;
                case 5 -> ScreenHandlerType.GENERIC_9X5;
                case 6 -> ScreenHandlerType.GENERIC_9X6;
                default -> ScreenHandlerType.GENERIC_9X3;
            };
            sp.openHandledScreen(new SimpleNamedScreenHandlerFactory((id, playerInv, p) ->
                    new GenericContainerScreenHandler(type, id, playerInv, inv, rows), Text.translatable("loot.mimod.personal")));
            world.playSound(null, hit.getBlockPos(), SoundEvents.BLOCK_CHEST_OPEN, SoundCategory.BLOCKS, 0.5F, 1.0F);
            return ActionResult.SUCCESS;
        });
    }

    /** Inventario propio del jugador en ese cofre; null si el cofre no tiene botín de estructura. */
    public static SimpleInventory personal(ServerPlayerEntity player, LootableContainerBlockEntity box) {
        Data data = box.getAttached(DATA);
        if (data == null) {
            if (box.getLootTable() == null || box.size() % 9 != 0) return null;
            data = new Data(box.getLootTable().getValue().toString(), box.getLootTableSeed(), Map.of());
            box.setLootTable(null);
            box.setAttached(DATA, data);
            box.markDirty();
        }
        String id = player.getUuidAsString();
        SimpleInventory inv = new SimpleInventory(box.size());
        List<ItemStack> saved = data.players().get(id);
        if (saved != null) {
            for (int i = 0; i < saved.size() && i < inv.size(); i++) inv.setStack(i, saved.get(i).copy());
        } else {
            ServerWorld world = (ServerWorld) box.getWorld();
            LootTable table = world.getServer().getReloadableRegistries()
                    .getLootTable(RegistryKey.of(RegistryKeys.LOOT_TABLE, Identifier.of(data.table())));
            table.supplyInventory(inv, new LootContextParameterSet.Builder(world)
                    .add(LootContextParameters.ORIGIN, Vec3d.ofCenter(box.getPos())).add(LootContextParameters.THIS_ENTITY, player)
                    .luck(player.getLuck()).build(LootContextTypes.CHEST), data.seed() ^ player.getUuid().getMostSignificantBits());
            save(box, id, inv);
        }
        inv.addListener(changed -> save(box, id, inv));
        return inv;
    }

    private static void save(LootableContainerBlockEntity box, String id, SimpleInventory inv) {
        Data data = box.getAttached(DATA);
        if (data == null) return;
        Map<String, List<ItemStack>> players = new HashMap<>(data.players());
        List<ItemStack> stacks = new ArrayList<>();
        for (int i = 0; i < inv.size(); i++) stacks.add(inv.getStack(i).copy());
        players.put(id, stacks);
        box.setAttached(DATA, new Data(data.table(), data.seed(), players));
        box.markDirty();
    }
}
