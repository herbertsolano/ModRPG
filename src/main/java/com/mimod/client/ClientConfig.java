package com.mimod.client;

import com.mimod.DragonRealmMod;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Opciones del cliente en config/mimod-client.properties (se guardan al cambiarlas con su tecla). */
public final class ClientConfig {
    private ClientConfig() {}

    public static boolean lookHud = true;
    public static boolean miniMap = true;
    /** Lista de objetos junto a los inventarios ({@link ItemPanel}). */
    public static boolean itemPanel = true;
    /** Cómo se ve la durabilidad en la descripción (tecla Ñ / punto y coma). */
    public static com.mimod.item.Durability.Mode durability = com.mimod.item.Durability.Mode.BAR;

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve(DragonRealmMod.MOD_ID + "-client.properties");
    }

    public static void load() {
        Properties p = new Properties();
        if (Files.exists(file())) {
            try (Reader in = Files.newBufferedReader(file())) {
                p.load(in);
            } catch (IOException e) {
                DragonRealmMod.LOGGER.warn("No se pudo leer la configuración del cliente", e);
            }
        }
        lookHud = Boolean.parseBoolean(p.getProperty("lookHud", "true"));
        miniMap = Boolean.parseBoolean(p.getProperty("miniMap", "true"));
        itemPanel = Boolean.parseBoolean(p.getProperty("itemPanel", "true"));
        try {
            durability = com.mimod.item.Durability.Mode.valueOf(p.getProperty("durability", "BAR"));
        } catch (IllegalArgumentException e) {
            durability = com.mimod.item.Durability.Mode.BAR;
        }
        MiniMapHud.visible = miniMap;
        save();
    }

    public static void save() {
        Properties p = new Properties();
        p.setProperty("lookHud", String.valueOf(lookHud));
        p.setProperty("miniMap", String.valueOf(MiniMapHud.visible));
        p.setProperty("itemPanel", String.valueOf(itemPanel));
        p.setProperty("durability", durability.name());
        try (Writer out = Files.newBufferedWriter(file())) {
            p.store(out, "Dragon Realm: panel de lo que miras (lookHud) y minimapa (miniMap), lista de objetos del inventario (itemPanel)");
        } catch (IOException e) {
            DragonRealmMod.LOGGER.warn("No se pudo guardar la configuración del cliente", e);
        }
    }
}
