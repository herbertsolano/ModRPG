package com.mimod.client;

import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import org.lwjgl.glfw.GLFW;

/** Teclas del mod (se cambian en Opciones > Controles). Las que abren una ventana las usa {@link Tab}. */
public final class Keys {
    private Keys() {}

    public static final KeyBinding QUESTS = key("quests", GLFW.GLFW_KEY_J), CLASS = key("class", GLFW.GLFW_KEY_Y), SKILLS = key("talents", GLFW.GLFW_KEY_I),
            GRIMOIRE = key("grimoire", GLFW.GLFW_KEY_H), ARTIFACTS = key("artifacts", GLFW.GLFW_KEY_K), MAP = key("map", GLFW.GLFW_KEY_M),
            /** R = cómo se fabrica lo señalado (o abre el visor); U = en qué se usa. */
            RECIPES = key("recipes", GLFW.GLFW_KEY_R), USES = key("uses", GLFW.GLFW_KEY_U), OPTIONS = key("options", GLFW.GLFW_KEY_X),
            MINIMAP = key("minimap", GLFW.GLFW_KEY_N), LOOK = key("look_hud", GLFW.GLFW_KEY_O), DURABILITY = key("durability", GLFW.GLFW_KEY_SEMICOLON),
            SPELL = key("spell", GLFW.GLFW_KEY_B);
    public static final KeyBinding[] ABILITIES = {key("ability_1", GLFW.GLFW_KEY_Z), key("ability_2", GLFW.GLFW_KEY_G), key("ability_3", GLFW.GLFW_KEY_V)};

    /** Las registra al cargar la clase: tiene que ser durante el arranque del cliente, no la primera vez que se use una. */
    static void init() {}

    private static KeyBinding key(String name, int code) {
        return KeyBindingHelper.registerKeyBinding(new KeyBinding("key.mimod." + name, code, "key.categories.mimod"));
    }
}
