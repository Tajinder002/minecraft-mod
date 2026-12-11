package com.tajinder.keycombo;

import com.tajinder.keycombo.screen.KeyComboScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class KeyComboMod implements ClientModInitializer {
    public static final String MOD_ID = "keycombo";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static MacroConfig config;
    private static MacroManager macroManager;

    public static KeyBinding openMenuKey;

    @Override
    public void onInitializeClient() {
        config = MacroConfig.load();
        macroManager = new MacroManager();

        openMenuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.keycombo.open_menu",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_K,
                "category.keycombo"
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openMenuKey.wasPressed()) {
                if (client.currentScreen == null) {
                    client.setScreen(new KeyComboScreen(null));
                }
            }
            macroManager.tick(client);
        });

        LOGGER.info("KeyCombo loaded with {} macro(s)", config.macros.size());
    }

    public static MacroConfig getConfig() {
        return config;
    }

    public static MacroManager getMacroManager() {
        return macroManager;
    }

    public static void saveConfig() {
        if (config != null) {
            config.save();
        }
    }
}
