package com.mimod.artifact;

import com.mimod.DragonRealmMod;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.resource.featuretoggle.FeatureFlags;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.world.GameRules;

/** Ranuras de artefactos: guardado por jugador, bonus de vida y apertura de la pantalla (tecla K en el cliente). */
public final class Artifacts {
    public static final Identifier HEALTH_ID = Identifier.of(DragonRealmMod.MOD_ID, "artifacts");

    /** Se conserva entre muertes solo si quedan objetos (sin keepInventory se sueltan al morir). */
    public static final AttachmentType<ArtifactInventory> INVENTORY = AttachmentRegistry.<ArtifactInventory>builder()
            .persistent(ArtifactInventory.CODEC).copyOnDeath().initializer(ArtifactInventory::new)
            .buildAndRegister(Identifier.of(DragonRealmMod.MOD_ID, "artifacts"));

    public static final ScreenHandlerType<ArtifactScreenHandler> SCREEN_HANDLER = Registry.register(Registries.SCREEN_HANDLER,
            Identifier.of(DragonRealmMod.MOD_ID, "artifacts"), new ScreenHandlerType<>(ArtifactScreenHandler::new, FeatureFlags.VANILLA_FEATURES));

    /** Petición del cliente para abrir sus ranuras. */
    public record OpenPayload() implements CustomPayload {
        public static final Id<OpenPayload> ID = new Id<>(Identifier.of(DragonRealmMod.MOD_ID, "open_artifacts"));
        public static final PacketCodec<RegistryByteBuf, OpenPayload> CODEC = PacketCodec.unit(new OpenPayload());

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    private Artifacts() {}

    public static ArtifactInventory inventory(PlayerEntity player) {
        return player.getAttachedOrCreate(INVENTORY);
    }

    public static void open(ServerPlayerEntity player) {
        player.openHandledScreen(new SimpleNamedScreenHandlerFactory(
                (syncId, playerInventory, p) -> new ArtifactScreenHandler(syncId, playerInventory, inventory(p)),
                Text.translatable("screen.mimod.artifacts")));
    }

    /** Ajusta la vida máxima a los artefactos puestos (modificador persistente: la vida se conserva al volver a entrar). */
    public static void update(PlayerEntity player) {
        EntityAttributeInstance maxHealth = player.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
        if (maxHealth == null) return;
        int total = player.hasAttached(INVENTORY) ? inventory(player).totalHealth() : 0;
        EntityAttributeModifier current = maxHealth.getModifier(HEALTH_ID);
        if ((current == null ? 0 : current.value()) == total) return;
        maxHealth.removeModifier(HEALTH_ID);
        if (total > 0) maxHealth.addPersistentModifier(new EntityAttributeModifier(HEALTH_ID, total, EntityAttributeModifier.Operation.ADD_VALUE));
        if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
    }

    /** Experiencia que gana cada artefacto puesto al matar: 1 + la vida máxima de la víctima / 20 (los jefes dan mucha más). */
    public static int killXp(net.minecraft.entity.LivingEntity victim) {
        return 1 + Math.min(40, (int) (victim.getMaxHealth() / 20));
    }

    /** Reparte la experiencia de una muerte entre los artefactos puestos. Devuelve cuántos niveles subieron en total. */
    public static int onKill(ServerPlayerEntity player, net.minecraft.entity.LivingEntity victim) {
        if (!player.hasAttached(INVENTORY) || victim instanceof PlayerEntity) return 0;
        int ups = 0;
        for (ItemStack stack : inventory(player).getHeldStacks()) {
            int gained = ArtifactItem.addXp(stack, killXp(victim));
            if (gained > 0) {
                ups += gained;
                player.sendMessage(Text.translatable("artifact.mimod.level_up", stack.getName(), ArtifactItem.level(stack))
                        .formatted(net.minecraft.util.Formatting.GOLD), false);
            }
        }
        if (ups > 0) player.getWorld().playSound(null, player.getBlockPos(), net.minecraft.sound.SoundEvents.ENTITY_PLAYER_LEVELUP,
                net.minecraft.sound.SoundCategory.PLAYERS, 0.7F, 1.4F);
        return ups;
    }

    public static void init() {
        Mimic.init();
        PayloadTypeRegistry.playC2S().register(OpenPayload.ID, OpenPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(OpenPayload.ID, (payload, context) -> open(context.player()));
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTicks() % 10 == 0) server.getPlayerManager().getPlayerList().forEach(p -> {
                update(p);
                RelicItem.apply(p);
            });
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (source.getAttacker() instanceof ServerPlayerEntity killer) onKill(killer, entity);
            if (!(entity instanceof ServerPlayerEntity player) || !player.hasAttached(INVENTORY)
                    || player.getServerWorld().getGameRules().getBoolean(GameRules.KEEP_INVENTORY)) return;
            ArtifactInventory inventory = inventory(player);
            for (ItemStack stack : inventory.clearToList()) player.dropItem(stack, true, false);
        });
    }
}
