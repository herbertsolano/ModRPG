package com.mimod.config;

import com.mimod.DragonRealmMod;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Archivos config/mimod-*.properties de las opciones del servidor y del cliente. */
public final class ConfigFile {
    private ConfigFile() {}

    private static Path path(String side) {
        return FabricLoader.getInstance().getConfigDir().resolve(DragonRealmMod.MOD_ID + "-" + side + ".properties");
    }

    public static Properties load(String side) {
        Properties p = new Properties();
        if (Files.exists(path(side))) try (Reader in = Files.newBufferedReader(path(side))) {
            p.load(in);
        } catch (IOException e) {
            DragonRealmMod.LOGGER.warn("No se pudo leer la configuración ({})", side, e);
        }
        return p;
    }

    public static void save(String side, Properties p, String comment) {
        try (Writer out = Files.newBufferedWriter(path(side))) {
            p.store(out, comment);
        } catch (IOException e) {
            DragonRealmMod.LOGGER.warn("No se pudo guardar la configuración ({})", side, e);
        }
    }
}
