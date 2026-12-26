package com.example.myclient;

import com.example.myclient.gui.ClickGui;
import com.example.myclient.modules.ModuleManager;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;

import org.lwjgl.glfw.GLFW;

// Вход мода: держит ModuleManager, открывает ClickGui по RSHIFT.
// Дескриптор окна и текущий экран достаются через отражение,
// чтобы не зависеть от имён методов в маппингах.
public class MyClient implements ClientModInitializer {

    public static final ModuleManager moduleManager = new ModuleManager();

    private static long cooldownUntil = 0L;

    @Override
    public void onInitializeClient() {
        System.out.println("CALAVA: мод загружен");
        ClientTickEvents.END_CLIENT_TICK.register(mc -> tick(mc));
    }

    private static void tick(Minecraft mc) {
        try {
            long win = windowHandle(mc);
            if (win == 0) {
                return;
            }
            boolean pressed = GLFW.glfwGetKey(win, GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;
            boolean screenOpen = currentScreen(mc) != null;
            long now = System.currentTimeMillis();

            if (pressed && !screenOpen && now >= cooldownUntil) {
                mc.setScreen(new ClickGui());
                cooldownUntil = now + 300;
            }
        } catch (Throwable t) {
            System.out.println("CALAVA: ошибка хоткея: " + t);
        }
    }

    // ---------- отражение ----------

    private static long windowHandle(Minecraft mc) {
        try {
            // сначала метод getWindow()
            for (java.lang.reflect.Method m : mc.getClass().getMethods()) {
                if (m.getParameterCount() == 0
                        && m.getName().toLowerCase().contains("window")) {
                    Object w = m.invoke(mc);
                    long h = handleOf(w);
                    if (h != 0) {
                        return h;
                    }
                }
            }
            // затем поля Window
            for (java.lang.reflect.Field f : mc.getClass().getDeclaredFields()) {
                if (f.getType().getSimpleName().toLowerCase().contains("window")) {
                    f.setAccessible(true);
                    long h = handleOf(f.get(mc));
                    if (h != 0) {
                        return h;
                    }
                }
            }
        } catch (Throwable ignored) { }
        return 0;
    }

    private static long handleOf(Object window) {
        try {
            for (java.lang.reflect.Method m : window.getClass().getMethods()) {
                if (m.getParameterCount() == 0 && m.getReturnType() == long.class) {
                    Object v = m.invoke(window);
                    if (v instanceof Long l && l != 0) {
                        return l;
                    }
                }
            }
            for (java.lang.reflect.Field f : window.getClass().getDeclaredFields()) {
                if (f.getType() == long.class) {
                    f.setAccessible(true);
                    long v = f.getLong(window);
                    if (v != 0) {
                        return v;
                    }
                }
            }
        } catch (Throwable ignored) { }
        return 0;
    }

    private static Object currentScreen(Minecraft mc) {
        try {
            for (java.lang.reflect.Method m : mc.getClass().getMethods()) {
                if (m.getParameterCount() == 0
                        && m.getName().toLowerCase().contains("screen")
                        && !m.getReturnType().isPrimitive()) {
                    return m.invoke(mc);
                }
            }
            for (java.lang.reflect.Field f : mc.getClass().getDeclaredFields()) {
                if (f.getType().getSimpleName().contains("Screen")) {
                    f.setAccessible(true);
                    return f.get(mc);
                }
            }
        } catch (Throwable ignored) { }
        return null;
    }
}
