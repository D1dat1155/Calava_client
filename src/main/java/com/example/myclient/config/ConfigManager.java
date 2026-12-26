package com.example.myclient.config;

import com.example.myclient.MyClient;
import com.example.myclient.modules.Module;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.util.Properties;

// Конфиг CALAVA: состояния модулей. Автосохранение каждые 20 секунд
// из MyClient, загрузка — при старте клиента.
public class ConfigManager {

    private static final String FILE = "calava_config.properties";

    public static void save() {
        try (PrintWriter out = new PrintWriter(new FileWriter(FILE))) {
            for (Module m : MyClient.mm.getModules()) {
                out.println(m.getName() + "=" + m.isEnabled());
            }
        } catch (Exception e) {
            MyClient.LOGGER.warn("CALAVA: не удалось сохранить конфиг", e);
        }
    }

    public static void load() {
        File f = new File(FILE);
        if (!f.exists()) {
            return;
        }
        try (FileInputStream in = new FileInputStream(f)) {
            Properties props = new Properties();
            props.load(in);
            for (Module m : MyClient.mm.getModules()) {
                String v = props.getProperty(m.getName());
                if (v != null) {
                    m.setEnabled(Boolean.parseBoolean(v.trim()));
                }
            }
            MyClient.LOGGER.info("CALAVA: конфиг загружен");
        } catch (Exception e) {
            MyClient.LOGGER.warn("CALAVA: не удалось загрузить конфиг", e);
        }
    }
}
