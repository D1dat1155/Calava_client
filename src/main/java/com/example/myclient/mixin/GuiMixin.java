package com.example.myclient.mixin;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Кастомный прицел: большой белый крест поверх ванильного,
// ванильный не прячем. Инъекция страховочная (require = 0):
// если имя метода прицела в этой версии другое, игра не падает —
// просто не дорисуется кастомный крест, а в логе будет предупреждение.
// Класс HUD в этой версии задаём строкой с @Pseudo, как в TargetHudMixin.
@Pseudo
@Mixin(targets = "net.minecraft.client.gui.Gui")
public abstract class GuiMixin {

    private static final int SHADOW = 0x88000000;
    private static final int WHITE = 0xFFFFFFFF;

    private static final Map<String, Field> FIELDS = new HashMap<>();
    private static final Map<String, Method> METHODS = new HashMap<>();

    @Inject(method = {"renderCrosshair", "renderCrossHair"}, at = @At("TAIL"), require = 0)
    private void calava$customCrosshair(GuiGraphicsExtractor g, CallbackInfo ci) {
        try {
            Object mc = Minecraft.getInstance();
            if (mc == null || g == null) return;
            double w = scaledSize(mc, true);
            double h = scaledSize(mc, false);
            if (w <= 0 || h <= 0) return;
            int cx = (int) (w / 2);
            int cy = (int) (h / 2);

            int arm = 8; // длина луча от центра
            int gap = 3; // отступ от центра
            int th = 1;  // толщина линии

            // сначала тень, потом белый крест
            cross(g, cx + 1, cy + 1, arm, gap, th, SHADOW);
            cross(g, cx, cy, arm, gap, th, WHITE);
        } catch (Throwable ignored) {
        }
    }

    private static void cross(GuiGraphicsExtractor g, int cx, int cy,
                              int arm, int gap, int th, int color) {
        // вертикальные лучи
        g.fill(cx - th / 2, cy - gap - arm, cx - th / 2 + th, cy - gap, color);
        g.fill(cx - th / 2, cy + gap, cx - th / 2 + th, cy + gap + arm, color);
        // горизонтальные лучи
        g.fill(cx - gap - arm, cy - th / 2, cx - gap, cy - th / 2 + th, color);
        g.fill(cx + gap, cy - th / 2, cx + gap + arm, cy - th / 2 + th, color);
        // точка в центре
        g.fill(cx - th, cy - th, cx + th, cy + th, color);
    }

    // ---------------- отражение с кэшем ----------------

    private static Object fieldVal(Object holder, String token) {
        if (holder == null) return null;
        String key = holder.getClass().getName() + "." + token;
        Field f = FIELDS.get(key);
        if (f == null && !FIELDS.containsKey(key)) {
            outer:
            for (Class<?> c = holder.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
                for (Field cand : c.getDeclaredFields()) {
                    String sn = cand.getType().getSimpleName().toLowerCase();
                    if (sn.contains(token)) {
                        cand.setAccessible(true);
                        f = cand;
                        break outer;
                    }
                }
            }
            FIELDS.put(key, f);
        }
        if (f == null) return null;
        try {
            return f.get(holder);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static double scaledSize(Object mc, boolean width) {
        Object window = fieldVal(mc, "window");
        if (window != null) {
            double v = num(window, width ? "scaledwidth" : "scaledheight");
            if (v > 0) return v;
            v = num(window, width ? "guiwidth" : "guiheight");
            if (v > 0) return v;
        }
        return 0;
    }

    private static double num(Object holder, String token) {
        Method m = method(holder, token, 0, true);
        if (m == null) return -1;
        try {
            return ((Number) m.invoke(holder)).doubleValue();
        } catch (Throwable ignored) {
            return -1;
        }
    }

    private static Method method(Object holder, String token, int params, boolean numeric) {
        if (holder == null) return null;
        String key = holder.getClass().getName() + "#" + token + "#" + params;
        Method f = METHODS.get(key);
        if (f == null && !METHODS.containsKey(key)) {
            for (Method cand : holder.getClass().getMethods()) {
                if (cand.getParameterCount() != params) continue;
                String n = cand.getName().toLowerCase();
                if (!n.contains(token)) continue;
                if (numeric && !isNumeric(cand.getReturnType())) continue;
                f = cand;
                break;
            }
            METHODS.put(key, f);
        }
        return f;
    }

    private static boolean isNumeric(Class<?> t) {
        return t == int.class || t == long.class || t == float.class
                || t == double.class || t == short.class || t == byte.class
                || Number.class.isAssignableFrom(t);
    }
}
