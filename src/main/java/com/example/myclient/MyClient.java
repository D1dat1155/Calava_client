package com.example.myclient;

import com.example.myclient.gui.ClickGui;
import com.example.myclient.modules.Module;
import com.example.myclient.modules.ModuleManager;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

import net.minecraft.client.Minecraft;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

// Ядро CALAVA. Регистрирует модули, каждый тик вызывает tick()
// включённых модулей, открывает ClickGui по правому Shift.
// GLFW и методы окна/экрана дергаются через отражение — компилятору
// класс GLFW не нужен, а имена методов не зависят от маппингов.
public class MyClient implements ClientModInitializer {

    public static final Logger LOGGER = LoggerFactory.getLogger("calava");

    public static final ModuleManager mm = new ModuleManager();
    public static final ModuleManager moduleManager = mm;

    private static long cooldownUntil = 0L;

    @Override
    public void onInitializeClient() {
        registerDefaults();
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

        // хоткей открытия GUI
        try {
            if (System.currentTimeMillis() < cooldownUntil) {
                return;
            }
            if (!keyRightShift()) {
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
        String[] candidates = {
                "com.example.myclient.modules.impl.Sprint",
                "com.example.myclient.modules.impl.Fullbright",
                "com.example.myclient.modules.impl.Crosshair",
                "com.example.myclient.modules.impl.TargetHud",
                "com.example.myclient.Fullbright",
                "com.example.myclient.Sprint",
                "com.example.myclient.Crosshair",
                "com.example.myclient.TargetHud"
        };
        for (String name : candidates) {
            tryRegister(name);
        }
    }

    private static void tryRegister(String className) {
        try {
            Class<?> cls = Class.forName(className);
            for (Constructor<?> c : cls.getDeclaredConstructors()) {
                if (c.getParameterCount() == 0) {
                    c.setAccessible(true);
                    Object m = c.newInstance();
                    if (m instanceof Module mod) {
                        mm.register(mod);
                    }
                    return;
                }
            }
        } catch (Throwable ignored) {
        }
    }

    // ---------- GLFW через отражение ----------

    private static boolean keyRightShift() {
        try {
            Class<?> glfw = Class.forName("org.lwjgl.glfw.GLFW");
            int keyCode = glfw.getField("GLFW_KEY_RIGHT_SHIFT").getInt(null);
            int pressVal = glfw.getField("GLFW_PRESS").getInt(null);
            long win = windowHandle(mcInstance());
            if (win == 0) {
                return false;
            }
            Method m = glfw.getMethod("glfwGetKey", long.class, int.class);
            return ((Integer) m.invoke(null, win, keyCode)) == pressVal;
        } catch (Throwable t) {
            return false;
        }
    }

    private static Object mcInstance() throws Exception {
        Class<?> cls = Class.forName("net.minecraft.client.Minecraft");
        return cls.getMethod("getInstance").invoke(null);
    }

    // ---------- окно и экран через отражение ----------

    private static long windowHandle(Object mc) {
        try {
            for (Method m : mc.getClass().getMethods()) {
                if (m.getParameterCount() == 0
                        && m.getReturnType().getSimpleName().contains("Window")) {
                    long h = handleOf(m.invoke(mc));
                    if (h != 0) {
                        return h;
                    }
                }
            }
            for (Field f : mc.getClass().getDeclaredFields()) {
                if (f.getType().getSimpleName().contains("Window")) {
                    f.setAccessible(true);
                    long h = handleOf(f.get(mc));
                    if (h != 0) {
                        return h;
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return 0;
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
