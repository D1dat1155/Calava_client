package com.example.myclient;

import com.example.myclient.config.ConfigManager;
import com.example.myclient.gui.ClickGui;
import com.example.myclient.modules.Module;
import com.example.myclient.modules.ModuleManager;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

import net.minecraft.client.Minecraft;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

// Ядро CALAVA. Регистрирует модули, каждый тик вызывает tick()
// включённых модулей, раз в 20 секунд сохраняет конфиг,
// открывает ClickGui по правому Shift / G / B.
// GLFW и методы окна/экрана дергаются через отражение — компилятору
// класс GLFW не нужен, а имена методов не зависят от маппингов.
public class MyClient implements ClientModInitializer {

    public static final Logger LOGGER = LoggerFactory.getLogger("calava");

    public static final ModuleManager mm = new ModuleManager();
    public static final ModuleManager moduleManager = mm;

    private static long cooldownUntil = 0L;
    private static int saveTimer = 0;
    private static boolean diagLogged = false;
    private static long windowCache = 0L;

    @Override
    public void onInitializeClient() {
        registerDefaults();
        ConfigManager.load();
        LOGGER.info("CALAVA: мод загружен, модулей: {}", mm.getModules().size());
        ClientTickEvents.END_CLIENT_TICK.register(MyClient::tick);
    }

    private static void tick(Minecraft mc) {
        // тики включённых модулей (Sprint и остальные)
        try {
            for (Module m : mm.getModules()) {
                if (m.isEnabled()) {
                    m.tick();
                }
            }
        } catch (Throwable t) {
            LOGGER.warn("CALAVA: ошибка тика модуля", t);
        }

        // автосохранение конфига раз в 20 секунд
        if (++saveTimer >= 400) {
            saveTimer = 0;
            ConfigManager.save();
        }

        // хоткей открытия GUI
        try {
            if (System.currentTimeMillis() < cooldownUntil) {
                return;
            }
            if (!anyHotkeyPressed()) {
                return;
            }
            if (getScreen(mc) == null) {
                setScreen(mc, new ClickGui());
                cooldownUntil = System.currentTimeMillis() + 300;
            }
        } catch (Throwable t) {
            LOGGER.warn("CALAVA: ошибка хоткея", t);
        }
    }

    // ---------- регистрация модулей ----------

    private static void registerDefaults() {
        mm.register(new com.example.myclient.modules.impl.Sprint());
        mm.register(new com.example.myclient.modules.impl.Fullbright());
        mm.register(new com.example.myclient.modules.impl.Crosshair());
        mm.register(new com.example.myclient.modules.impl.TargetHud());
    }

    // ---------- GLFW через отражение ----------

    private static boolean anyHotkeyPressed() {
        try {
            Class<?> glfw = Class.forName("org.lwjgl.glfw.GLFW");
            long win = windowHandle(mcInstance());

            if (!diagLogged) {
                diagLogged = true;
                LOGGER.info("CALAVA: хоткей-диагностика: окно = {}", win != 0 ? "найдено" : "НЕ найдено");
            }
            if (win == 0) {
                return false;
            }
            windowCache = win;

            String[] keys = {"GLFW_KEY_RIGHT_SHIFT", "GLFW_KEY_G", "GLFW_KEY_B"};
            Method m = glfw.getMethod("glfwGetKey", long.class, int.class);
            Object pressVal = glfw.getField("GLFW_PRESS").get(null);

            for (String k : keys) {
                int code = glfw.getField(k).getInt(null);
                int state = ((Integer) m.invoke(null, win, code));
                if (state == ((Integer) pressVal)) {
                    return true;
                }
            }
        } catch (Throwable t) {
            if (!diagLogged) {
                diagLogged = true;
                LOGGER.warn("CALAVA: хоткей не поднялся вообще", t);
            }
        }
        return false;
    }

    private static Object mcInstance() throws Exception {
        Class<?> cls = Class.forName("net.minecraft.client.Minecraft");
        return cls.getMethod("getInstance").invoke(null);
    }

    // ---------- окно и экран через отражение ----------

    private static long windowHandle(Object mc) {
        long h = 0;
        try {
            for (Method m : mc.getClass().getMethods()) {
                if (m.getParameterCount() == 0
                        && m.getReturnType().getSimpleName().contains("Window")) {
                    h = handleOf(m.invoke(mc));
                    if (h != 0) {
                        return h;
                    }
                }
            }
            for (Field f : mc.getClass().getDeclaredFields()) {
                if (f.getType().getSimpleName().contains("Window")) {
                    f.setAccessible(true);
                    h = handleOf(f.get(mc));
                    if (h != 0) {
                        return h;
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return windowCache;
    }

    private static long handleOf(Object window) {
        try {
            for (Method m : window.getClass().getMethods()) {
                if (m.getParameterCount() == 0 && m.getReturnType() == long.class) {
                    Object v = m.invoke(window);
                    if (v instanceof Long l && l != 0) {
                        return l;
                    }
                }
            }
            for (Field f : window.getClass().getDeclaredFields()) {
                if (f.getType() == long.class) {
                    f.setAccessible(true);
                    long v = f.getLong(window);
                    if (v != 0) {
                        return v;
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return 0;
    }

    private static Object getScreen(Object mc) {
        try {
            for (Method m : mc.getClass().getMethods()) {
                if (m.getParameterCount() == 0
                        && m.getReturnType().getSimpleName().contains("Screen")) {
                    return m.invoke(mc);
                }
            }
            for (Field f : mc.getClass().getDeclaredFields()) {
                if (f.getType().getSimpleName().contains("Screen")) {
                    f.setAccessible(true);
                    return f.get(mc);
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static void setScreen(Object mc, Object screen) throws Exception {
        for (Method m : mc.getClass().getMethods()) {
            Class<?>[] p = m.getParameterTypes();
            if (p.length == 1 && p[0].getSimpleName().contains("Screen")) {
                m.invoke(mc, screen);
                return;
            }
        }
        for (Method m : mc.getClass().getDeclaredMethods()) {
            Class<?>[] p = m.getParameterTypes();
            if (p.length == 1 && p[0].getSimpleName().contains("Screen")) {
                m.setAccessible(true);
                m.invoke(mc, screen);
                return;
            }
        }
    }
}
