package com.example.myclient.config;

import com.example.myclient.MyClient;
import com.example.myclient.modules.Module;
import com.example.myclient.modules.ModuleManager;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

// Конфиг-менеджер: хранит включён/выключен для каждого модуля
// в файле config/calava.json внутри папки игры
public final class ConfigManager {

    private ConfigManager() {
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("calava.json");
    }

    public static void save() {
        try {
            ModuleManager mm = MyClient.moduleManager;
            if (mm == null) {
                return;
            }
            JsonObject root = new JsonObject();
            for (Module m : mm.getModules()) {
                root.addProperty(m.getCategory() + ":" + m.getName(), m.isEnabled());
            }
            Files.createDirectories(file().getParent());
            Files.writeString(file(), GSON.toJson(root), StandardCharsets.UTF_8);
        } catch (Exception e) {
            MyClient.LOGGER.warn("CALAVA: не удалось сохранить конфиг", e);
        }
    }

    public static void load() {
        try {
            Path f = file();
            if (!Files.exists(f)) {
                return; // первый запуск — конфига ещё нет
            }
            ModuleManager mm = MyClient.moduleManager;
            if (mm == null) {
                return;
            }
            JsonObject root = JsonParser.parseString(
                    Files.readString(f, StandardCharsets.UTF_8)).getAsJsonObject();
            for (Module m : mm.getModules()) {
                String key = m.getCategory() + ":" + m.getName();
                if (root.has(key) && root.get(key).isJsonPrimitive()) {
                    boolean on = root.get(key).getAsBoolean();
                    if (on != m.isEnabled()) {
                        m.toggle();
                    }
                }
            }
            MyClient.LOGGER.info("CALAVA: конфиг загружен");
        } catch (Exception e) {
            MyClient.LOGGER.warn("CALAVA: не удалось загрузить конфиг", e);
        }
    }
}
