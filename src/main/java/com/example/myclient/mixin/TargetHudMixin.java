package com.example.myclient.mixin;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Гибридный HUD: вотермарк (CALAVA + FPS + координаты) и Target HUD —
// карточка цели под прицелом: имя, дистанция, полоска здоровья с градиентом.
// Рисуется простыми прямоугольниками, на FPS не влияет.
// Класс HUD в этой версии называется иначе, чем в привычных сборках,
// поэтому цель задаём строкой и помечаем @Pseudo: сборка не сломается,
// даже если имя угадано неточно — мод просто не покажет панель.
// Если в GuiMixin.java указан другой класс — впиши его в targets.
@Pseudo
@Mixin(targets = "net.minecraft.client.gui.Gui")
public abstract class TargetHudMixin {

    private static final int RADIUS = 3;
    private static final int PANEL = 0xD2101014;
    private static final int PANEL_2 = 0xFF2A2A2A;
    private static final int BAR_BG = 0xFF1A1A1A;
    private static final int BORDER = 0x50FFFFFF;
    private static final int TEXT = 0xFFF2F4FA;
    private static final int MUTED = 0xFFB8BEC9;
    private static final int GRAD_A = 0xFFE91E63; // розовый
    private static final int GRAD_B = 0xFFFFEB3B; // жёлтый

    private static final Map<String, Field> FIELDS = new HashMap<>();
    private static final Map<String, Method> METHODS = new HashMap<>();

    @Inject(method = {"extractRenderState", "render"}, at = @At("TAIL"), require = 0)
    private void calava$hud(GuiGraphicsExtractor g, int mouseX, int mouseY, float a, CallbackInfo ci) {
        try {
            Object mc = Minecraft.getInstance();
            if (mc == null) return;
            double w = scaledSize(mc, true);
            double h = scaledSize(mc, false);
            Object font = findFont(mc);
            try { drawWatermark(g, font, mc, w); } catch (Throwable ignored) {}
            try { drawTargetPanel(g, font, mc, w, h); } catch (Throwable ignored) {}
        } catch (Throwable ignored) {
        }
    }

    // ---------------- вотермарк ----------------

    private static void drawWatermark(GuiGraphicsExtractor g, Object font,
                                      Object mc, double w) {
        int fps = intValue(mc);
        String line1 = "CALAVA | FPS: " + (fps >= 0 ? fps : "?");

        double[] pos = playerPos(mc);
        String line2 = pos == null ? null : String.format(Locale.US,
                "XYZ: %.1f / %.1f / %.1f", pos[0], pos[1], pos[2]);

        int f1 = fontWidth(font, line1);
        int f2 = line2 == null ? 0 : fontWidth(font, line2);
        int w1 = Math.max(f1, f2) + 12;
        int x = 4, y = 4;
        int hgt = line2 == null ? 14 : 26;

        rrect(g, x, y, w1, hgt, BORDER);
        rrect(g, x + 1, y + 1, w1 - 2, hgt - 2, PANEL);
        text(g, font, line1, x + 6, y + 4, TEXT);
        if (line2 != null) text(g, font, line2, x + 6, y + 16, MUTED);
    }

    // ---------------- Target HUD ----------------

    private static void drawTargetPanel(GuiGraphicsExtractor g, Object font,
                                        Object mc, double w, double h) {
        Object hit = fieldVal(mc, "entityhitresult");
        if (hit == null) hit = fieldVal(mc, "hitresult");
        if (hit == null) return;

        Object entity = objCall(hit, "getentity");
        if (entity == null) return;

        double maxHealth = num(entity, "maxhealth");
        double health = num(entity, "gethealth");
        if (maxHealth <= 0) return; // не живое существо — карточку не показываем

        Object player = fieldVal(mc, "player");
        if (player == null) player = objCall(mc, "cameraentity");
        double dist = player == null ? -1 : distance(entity, player);
        if (dist < 0 || dist > 12) return;

        String name = displayName(entity);
        if (name == null || name.isEmpty()) return;

        int pw = 190, ph = 52;
        int px = (int) Math.min(w / 2 + 30, w - pw - 8);
        int py = (int) Math.max(8, h / 2 - ph / 2);

        rrect(g, px, py, pw, ph, BORDER);
        rrect(g, px + 1, py + 1, pw - 2, ph - 2, PANEL);

        // плитка с первой буквой имени вместо головы
        rrect(g, px + 10, py + 9, 34, 34, PANEL_2);
        String letter = name.substring(0, 1).toUpperCase(Locale.ROOT);
        text(g, font, letter,
                px + 10 + (34 - fontWidth(font, letter)) / 2, py + 20, TEXT);

        text(g, font, name, px + 54, py + 12, TEXT);

        String distLine = String.format(Locale.US, "Расстояние: %.1fм", dist);
        text(g, font, distLine, px + 54, py + 24, MUTED);

        // полоска здоровья с градиентом розовый -> жёлтый
        int bx = px + 10, by = py + 40, bw = pw - 20, bh = 7;
        rrect(g, bx, by, bw, bh, BAR_BG);
        double frac = Math.max(0, Math.min(1, health / maxHealth));
        int fill = (int) ((bw - 2) * frac);
        int segs = 40;
        for (int i = 0; i < segs; i++) {
            double t = (double) i / (segs - 1);
            g.fill(bx + 1 + (int) ((bw - 2) * i / segs), by + 1,
                    bx + 1 + (int) ((bw - 2) * (i + 1) / segs), by + bh - 1,
                    lerp(GRAD_A, GRAD_B, t));
        }
        // подрезаем заливку по frac
        if (fill < bw - 2) {
            g.fill(bx + 1 + fill, by + 1, bx + bw - 1, by + bh - 1, BAR_BG);
        }
    }

    private static int lerp(int a, int b, double t) {
        int ra = (a >> 16) & 0xFF, ga = (a >> 8) & 0xFF, ba = a & 0xFF;
        int rb = (b >> 16) & 0xFF, gb = (b >> 8) & 0xFF, bb = b & 0xFF;
        int r = (int) (ra + (rb - ra) * t);
        int gg = (int) (ga + (gb - ga) * t);
        int bl = (int) (ba + (bb - ba) * t);
        return 0xFF000000 | (r << 16) | (gg << 8) | bl;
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

    private static Object findFont(Object mc) {
        Object font = fieldVal(mc, "textrenderer");
        if (font == null) font = fieldVal(mc, "font");
        return font;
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

    private static int intValue(Object mc) {
        Object v = fieldVal(mc, "fps");
        if (v instanceof Number n) return n.intValue();
        double d = num(mc, "getfps");
        return d >= 0 ? (int) d : -1;
    }

    private static double[] playerPos(Object mc) {
        Object player = fieldVal(mc, "player");
        if (player == null) player = objCall(mc, "cameraentity");
        if (player == null) return null;
        double x = num(player, "getx"), y = num(player, "gety"), z = num(player, "getz");
        if (x < 0 && y < 0 && z < 0) return null;
        return new double[]{x, y, z};
    }

    private static double distance(Object entity, Object player) {
        for (Method m : entity.getClass().getMethods()) {
            if (m.getParameterCount() == 1
                    && m.getName().toLowerCase().startsWith("distanceto")
                    && !m.getName().toLowerCase().contains("sq")
                    && isNumeric(m.getReturnType())
                    && m.getParameterTypes()[0].isInstance(player)) {
                try {
                    return ((Number) m.invoke(entity, player)).doubleValue();
                } catch (Throwable ignored) {
                }
            }
        }
        // запасной путь: считаем по координатам
        double[] a = posOf(entity), b = posOf(player);
        if (a == null || b == null) return -1;
        return Math.sqrt(sq(a[0] - b[0]) + sq(a[1] - b[1]) + sq(a[2] - b[2]));
    }

    private static double sq(double v) {
        return v * v;
    }

    private static double[] posOf(Object entity) {
        double x = num(entity, "getx"), y = num(entity, "gety"), z = num(entity, "getz");
        if (x < 0 && y < 0 && z < 0) return null;
        return new double[]{x, y, z};
    }

    private static String displayName(Object entity) {
        Object comp = objCall(entity, "getname");
        if (comp == null) return null;
        try {
            for (Method m : comp.getClass().getMethods()) {
                if (m.getParameterCount() == 0 && m.getName().equals("getString")
                        && m.getReturnType() == String.class) {
                    return (String) m.invoke(comp);
                }
            }
        } catch (Throwable ignored) {
        }
        return comp.toString();
    }

    private static Object objCall(Object holder, String token) {
        Method m = method(holder, token, 0, false);
        if (m == null) return null;
        try {
            return m.invoke(holder);
        } catch (Throwable ignored) {
            return null;
        }
    }

    // число: метод без аргументов, числовой результат, имя содержит токен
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
                if (token.equals("gethealth") && n.contains("max")) continue;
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

    private static int fontWidth(Object font, String s) {
        try {
            for (Method m : font.getClass().getMethods()) {
                if (m.getParameterCount() == 1 && m.getName().equalsIgnoreCase("width")
                        && isNumeric(m.getReturnType())) {
                    return ((Number) m.invoke(font, Component.literal(s))).intValue();
                }
            }
        } catch (Throwable ignored) {
        }
        return s.length() * 6;
    }

    private static void text(GuiGraphicsExtractor g, Object font, String s,
                             int x, int y, int color) {
        try {
            for (Method m : g.getClass().getMethods()) {
                if (m.getParameterCount() == 5 && m.getName().equals("text")) {
                    m.invoke(g, font, Component.literal(s), x, y, color);
                    return;
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static void rrect(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
        g.fill(x + RADIUS, y, x + w - RADIUS, y + h, color);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, color);
        g.fill(x, y + RADIUS, x + w, y + h - RADIUS, color);
    }
}
