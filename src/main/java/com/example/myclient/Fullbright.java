package com.example.myclient.modules.impl;

import com.example.myclient.MyClient;
import com.example.myclient.modules.Module;
import net.minecraft.client.Minecraft;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

// Fullbright: поднимает яркость через настройки клиента.
// isActive() нужен LightTextureMixin.
public class Fullbright extends Module {

    private static Double savedGamma = null;

    public Fullbright() {
        super("Visuals", "Fullbright");
    }

    public static Fullbright get() {
        return MyClient.mm == null ? null : MyClient.mm.get(Fullbright.class);
    }

    public static boolean isActive() {
        Fullbright f = get();
        return f != null && f.isEnabled();
    }

    @Override
    protected void onEnable() {
        savedGamma = readGamma();
        setGamma(16.0);
    }

    @Override
    protected void onDisable() {
        if (savedGamma != null) {
            setGamma(savedGamma);
            savedGamma = null;
        }
    }

    private static Object options() {
        try {
            Object mc = Minecraft.getInstance();
            for (Field f : mc.getClass().getDeclaredFields()) {
                if (f.getType().getSimpleName().contains("Options")) {
                    f.setAccessible(true);
                    return f.get(mc);
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static Double readGamma() {
        try {
            Object opts = options();
            if (opts == null) {
                return null;
            }
            for (Method m : opts.getClass().getMethods()) {
                if (m.getName().toLowerCase().contains("gamma")
                        && m.getParameterCount() == 0
                        && (m.getReturnType() == double.class
                        || m.getReturnType() == Double.class)) {
                    return (Double) m.invoke(opts);
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static void setGamma(double v) {
        try {
            Object opts = options();
            if (opts == null) {
                return;
            }
            for (Method m : opts.getClass().getMethods()) {
                if (m.getName().toLowerCase().contains("gamma")
                        && m.getParameterCount() == 1
                        && (m.getParameterTypes()[0] == double.class
                        || m.getParameterTypes()[0] == Double.class)) {
                    m.invoke(opts, v);
                }
            }
        } catch (Throwable ignored) {
        }
    }
}
