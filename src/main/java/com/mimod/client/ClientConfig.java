package com.mimod.client;

import com.mimod.config.ConfigFile;
import com.mimod.item.Durability;

import java.util.Properties;

/** Opciones del cliente (config/mimod-client.properties): se guardan al cambiarlas. Opción nueva = una línea aquí y su texto. */
public enum ClientConfig {
    LOOK_HUD("lookHud"), MINI_MAP("miniMap"), ITEM_PANEL("itemPanel");

    /** Cómo se ve la durabilidad en la descripción (tecla Ñ / punto y coma). */
    static Durability.Mode durability = Durability.Mode.BAR;
    final String key;
    private boolean on = true;

    ClientConfig(String key) {
        this.key = key;
    }

    public boolean on() {
        return on;
    }

    public void toggle() {
        on = !on;
        save();
    }

    static void nextDurability() {
        durability = durability.next();
        save();
    }

    static void load() {
        Properties p = ConfigFile.load("client");
        for (ClientConfig option : values()) option.on = Boolean.parseBoolean(p.getProperty(option.key, "true"));
        for (Durability.Mode mode : Durability.Mode.values()) if (mode.name().equals(p.getProperty("durability"))) durability = mode;
        save();
    }

    private static void save() {
        Properties p = new Properties();
        for (ClientConfig option : values()) p.setProperty(option.key, String.valueOf(option.on));
        p.setProperty("durability", durability.name());
        ConfigFile.save("client", p, "Dragon Realm: panel de lo que miras (lookHud), minimapa (miniMap) y lista de objetos del inventario (itemPanel)");
    }
}
