package com.mimod.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.model.Dilation;
import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.model.ModelPartData;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.util.math.MathHelper;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Modelo de criatura descrito en {@code assets/mimod/rigs/<nombre>.json} (lo genera tools/gen_textures.py,
 * que también pinta la textura con las mismas UV). Cada pieza lleva el tipo de animación que usa {@link RigModel}.
 */
public record RigDefinition(String name, int textureWidth, int textureHeight, float scale, float shadow,
                            boolean glow, boolean heldItems, boolean followPitch, boolean slimeSize, List<Part> parts) {

    public record Box(float x, float y, float z, int sx, int sy, int sz, int u, int v, float grow) {}

    public record Part(String name, float px, float py, float pz, float rx, float ry, float rz,
                       String anim, float phase, List<Box> boxes, List<Part> children) {}

    public static RigDefinition load(String name) {
        String path = "/assets/mimod/rigs/" + name + ".json";
        try (InputStream in = RigDefinition.class.getResourceAsStream(path)) {
            if (in == null) throw new IllegalStateException("Falta " + path);
            try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
                JsonArray tex = json.getAsJsonArray("texture");
                List<Part> parts = new ArrayList<>();
                for (JsonElement p : json.getAsJsonArray("parts")) parts.add(part(p.getAsJsonObject()));
                return new RigDefinition(name, tex.get(0).getAsInt(), tex.get(1).getAsInt(),
                        json.get("scale").getAsFloat(), json.get("shadow").getAsFloat(), json.get("glow").getAsBoolean(),
                        json.get("held_items").getAsBoolean(), json.get("follow_pitch").getAsBoolean(),
                        json.get("slime_size").getAsBoolean(), parts);
            }
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo leer " + path, e);
        }
    }

    private static Part part(JsonObject json) {
        float[] pivot = floats(json.getAsJsonArray("pivot"));
        float[] rot = floats(json.getAsJsonArray("rot"));
        List<Box> boxes = new ArrayList<>();
        for (JsonElement e : json.getAsJsonArray("boxes")) {
            JsonObject b = e.getAsJsonObject();
            float[] o = floats(b.getAsJsonArray("o"));
            float[] s = floats(b.getAsJsonArray("s"));
            float[] uv = floats(b.getAsJsonArray("uv"));
            boxes.add(new Box(o[0], o[1], o[2], (int) s[0], (int) s[1], (int) s[2], (int) uv[0], (int) uv[1], b.get("grow").getAsFloat()));
        }
        List<Part> children = new ArrayList<>();
        for (JsonElement c : json.getAsJsonArray("children")) children.add(part(c.getAsJsonObject()));
        return new Part(json.get("name").getAsString(), pivot[0], pivot[1], pivot[2],
                rot[0] * MathHelper.RADIANS_PER_DEGREE, rot[1] * MathHelper.RADIANS_PER_DEGREE, rot[2] * MathHelper.RADIANS_PER_DEGREE,
                json.get("anim").getAsString(), json.get("phase").getAsFloat(), boxes, children);
    }

    private static float[] floats(JsonArray array) {
        float[] out = new float[array.size()];
        for (int i = 0; i < out.length; i++) out[i] = array.get(i).getAsFloat();
        return out;
    }

    public TexturedModelData texturedModelData() {
        ModelData data = new ModelData();
        for (Part part : parts) add(data.getRoot(), part);
        return TexturedModelData.of(data, textureWidth, textureHeight);
    }

    private static void add(ModelPartData parent, Part part) {
        ModelPartBuilder builder = ModelPartBuilder.create();
        for (Box b : part.boxes()) builder.uv(b.u(), b.v()).cuboid(b.x(), b.y(), b.z(), b.sx(), b.sy(), b.sz(), new Dilation(b.grow()));
        ModelPartData child = parent.addChild(part.name(), builder,
                ModelTransform.of(part.px(), part.py(), part.pz(), part.rx(), part.ry(), part.rz()));
        for (Part c : part.children()) add(child, c);
    }
}
