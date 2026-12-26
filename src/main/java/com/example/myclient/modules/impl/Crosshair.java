package com.example.myclient.modules.impl;

import com.example.myclient.MyClient;
import com.example.myclient.modules.Module;
import net.minecraft.client.Minecraft;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

// Crosshair: переключатель прицела. Сам рендер делает CrosshairHud
// из пакета gui — он проверяет isActive(). Здесь только состояние
// и вспомогательные методы для него.
public class Crosshair extends Module {

    public Crosshair() {
        super("Visuals", "Crosshair", true);
    }

    public static Crosshair get() {
        return MyClient.mm == null ? null : MyClient.mm.get(Crosshair.class);
    }

    public static boolean isActive() {
        Crosshair c = get();
        return c != null && c.isEnabled();
    }

    // ---- отражение вместо переименованных API ----

    static boolean guiHidden(Minecraft mc) {
        try {
            Object opts = mc.options;
            for (Method m : opts.getClass().getMethods()) {
                if (m.getParameterCount() == 0 && m.getReturnType() == boolean.class
                        && m.getName().toLowerCase().contains("hidegui")) {
                    return (Boolean) m.invoke(opts);
                }
            }
            for (Field f : opts.getClass().getDeclaredFields()) {
                if (f.getType() == boolean.class
                        && f.getName().toLowerCase().contains("hidegui")) {
                    f.setAccessible(true);
                    return f.getBoolean(opts);
                }
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    static int scaledSize(Minecraft mc, boolean width) {
        try {
            Object win = null;
            for (Field f : mc.getClass().getDeclaredFields()) {
                if (f.getType().getSimpleName().contains("Window")) {
                    f.setAccessible(true);
                    win = f.get(mc);
                    break;
                }
            }
            if (win == null) {
                return 0;
            }
            String want = width ? "width" : "height";
            String forbid = width ? "height" : "width";
            for (Method m : win.getClass().getMethods()) {
                String n = m.getName().toLowerCase();
                if (m.getParameterCount() == 0 && m.getReturnType() == int.class
                        && n.contains(want) && !n.contains(forbid)) {
                    return (Integer) m.invoke(win);
                }
            }
        } catch (Throwable ignored) {
        }
        return 0;
    }
}
