package com.mimod.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.mimod.DragonRealmMod;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Puntos que el jugador guarda en el mapa: uno por línea de la lista, en puntos.json junto al terreno explorado de cada mundo. */
public final class MapPoints {
    private MapPoints() {}

    /** {@code y} es null si se marcó sobre el mapa, donde no se sabe la altura; {@code color} = posición en {@link Ui#PINS}. */
    public static final class Point {
        public String name = "", dimension = "";
        public int x, z, color;
        public Integer y;
    }

    public static final int COLORS = 6;
    public static final List<Point> ALL = new ArrayList<>();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Path file;

    public static Point add(String name, String dimension, int x, Integer y, int z) {
        Point point = new Point();
        point.name = name;
        point.dimension = dimension;
        point.x = x;
        point.y = y;
        point.z = z;
        point.color = ALL.size() % COLORS;
        ALL.add(point);
        save();
        return point;
    }

    public static void load(Path folder) {
        file = folder.resolve("puntos.json");
        ALL.clear();
        if (Files.exists(file)) try {
            Point[] saved = GSON.fromJson(Files.readString(file), Point[].class);
            if (saved != null) for (Point point : saved) if (point != null && point.name != null && point.dimension != null) {
                point.color = Math.floorMod(point.color, COLORS);
                ALL.add(point);
            }
        } catch (IOException | JsonParseException e) {
            DragonRealmMod.LOGGER.warn("No se pudieron leer los puntos del mapa", e);
        }
    }

    public static void save() {
        if (file != null) try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, GSON.toJson(ALL));
        } catch (IOException e) {
            DragonRealmMod.LOGGER.warn("No se pudieron guardar los puntos del mapa", e);
        }
    }
}
