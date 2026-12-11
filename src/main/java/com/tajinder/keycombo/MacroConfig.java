package com.tajinder.keycombo;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class MacroConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("keycombo.json");

    public List<Macro> macros = new ArrayList<>();

    public static MacroConfig load() {
        if (Files.exists(CONFIG_PATH)) {
            try (Reader reader = Files.newBufferedReader(CONFIG_PATH)) {
                MacroConfig cfg = GSON.fromJson(reader, MacroConfig.class);
                if (cfg != null) {
                    if (cfg.macros == null) {
                        cfg.macros = new ArrayList<>();
                    }
                    // sanitize
                    for (Macro m : cfg.macros) {
                        if (m.id == null || m.id.isEmpty()) {
                            m.id = java.util.UUID.randomUUID().toString();
                        }
                        if (m.name == null) m.name = "Unnamed Macro";
                        if (m.triggerKeyTranslationKey == null) {
                            m.triggerKeyTranslationKey = "key.keyboard.unknown";
                        }
                        if (m.steps == null) m.steps = new ArrayList<>();
                        for (MacroStep s : m.steps) {
                            if (s.keyTranslationKey == null) s.keyTranslationKey = "key.keyboard.unknown";
                            if (s.delayMs < 0) s.delayMs = 0;
                        }
                    }
                    return cfg;
                }
            } catch (IOException | JsonParseException e) {
                KeyComboMod.LOGGER.error("Failed to load keycombo config, using defaults", e);
            }
        }
        MacroConfig cfg = new MacroConfig();
        cfg.save();
        return cfg;
    }

    public void save() {
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            try (Writer writer = Files.newBufferedWriter(CONFIG_PATH)) {
                GSON.toJson(this, writer);
            }
        } catch (IOException e) {
            KeyComboMod.LOGGER.error("Failed to save keycombo config", e);
        }
    }
}
