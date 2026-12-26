package com.example.myclient.mixin;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import com.example.myclient.music.MusicScreen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Полное меню CALAVA: чёрное стекло, кнопки Одиночная / Сетевая /
// Музыка / Выход, плюс оверлей плеера. Рисование и клики — через
// инъекции с @Coerce, поэтому сигнатуры версии не важны.
@Mixin(TitleScreen.class)
public abstract class TitleScreenMixin {

    private static final int PANEL = 0xD2101014;
    private static final int ROW = 0x142A2A35;
    private static final int BORDER = 0x50FFFFFF;
    private static final int TEXT = 0xFFF2F4FA;
    private static final int MUTED = 0xFFB8BEC9;
    private static final int ACCENT = 0xFFE91E63;
    private static final int HOVER = 0x28E91E63;

    private static boolean musicOpen = false;
    private static MusicScreen music = new MusicScreen();

    private final List<int[]> buttons = new ArrayList<>();

    // ---------- рисование ----------
    @Inject(method = "render", at = @At("TAIL"), require = 0)
    private void calava$menu(@Coerce Object g, CallbackInfo ci) {
        try {
            int[] wh = screenSize();
            if (wh == null) return;
            int w = wh[0], h = wh[1];
            int[] m = mouse();
            if (m == null) return;
            int mx = m[0], my = m[1];

            buttons.clear();
            fill(g, 0, 0, w, h, 0xFF0B0B0F);
            if (musicOpen) {
                music.draw(g, w, h, mx, my);
                return;
            }

            centerText(g, "CALAVA", w / 2, 40, ACCENT);
            centerText(g, "client", w / 2, 58, MUTED);

            int bw = 220, bh = 26, gap = 8;
            String[] labels = {"Одиночная игра", "Сетевая игра", "Музыка", "Выход"};
            int totalH = labels.length * bh + (labels.length - 1) * gap;
            int x = w / 2 - bw / 2;
            int y = h / 2 - totalH / 2 + 10;

            for (int i = 0; i < labels.length; i++) {
                boolean hover = mx >= x && mx <= x + bw && my >= y && my <= y + bh;
                fill(g, x, y, bw, bh, BORDER);
                fill(g, x + 1, y + 1, bw - 2, bh - 2, hover ? HOVER : ROW);
                int col = i == 2 ? ACCENT : (hover ? 0xFFFFFFFF : TEXT);
                centerText(g, labels[i], x + bw / 2, y + 9, col);
                buttons.add(new int[]{x, y, bw, bh, i});
                y += bh + gap;
            }
            centerText(g, "CALAVA client | модульное меню", w / 2, h - 24, MUTED);
        } catch (Throwable ignored) {
        }
    }

    // ---------- клики ----------
    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true, require = 0)
    private void calava$click(@Coerce Object event, boolean doubled,
                              CallbackInfoReturnable<Boolean> cir) {
        if (buttonOf(event) != 0) return;
        double[] pos = cursorOf(event);
        if (pos == null) return;
        double mx = pos[0], my = pos[1];

        if (musicOpen) {
            if (music.click(mx, my)) {
                // клик по «Назад» здесь не отличим от остальных,
                // поэтому закрываем оверлей кнопкой в списке controls
                cir.setReturnValue(true);
            }
            return;
        }
        for (int[] b : buttons) {
            if (mx >= b[0] && mx <= b[0] + b[2] && my >= b[1] && my <= b[1] + b[3]) {
                if (b[4] == 0) {
                    openScreen("net.minecraft.client.gui.screens.SelectWorldScreen");
                } else if (b[4] == 1) {
                    openScreen("net.minecraft.client.gui.screens.JoinMultiplayerScreen");
                } else if (b[4] == 2) {
                    musicOpen = true;
                } else {
                    Minecraft.getInstance().stop();
                }
                cir.setReturnValue(true);
                return;
            }
        }
    }

    private static void openScreen(String className) {
        try {
            Class<?> cls = Class.forName(className);
            Object mc = Minecraft.getInstance();
            Object parent = screenOf(mc);
            for (java.lang.reflect.Constructor<?> c : cls.getDeclaredConstructors()) {
                if (c.getParameterCount() == 1
                        && c.getParameterTypes()[0].isInstance(parent)) {
                    c.setAccessible(true);
                    Object screen = c.newInstance(parent);
                    for (Method m : mc.getClass().getMethods()) {
                        Class<?>[] p = m.getParameterTypes();
                        if (m.getParameterCount() == 1
                                && m.getReturnType() == void.class
                                && p[0].isInstance(screen)
                                && m.getName().toLowerCase().contains("screen")) {
                            m.invoke(mc, screen);
                            return;
                        }
                    }
                    System.out.println("CALAVA: не нашёл установщик экрана");
                    return;
                }
            }
            System.out.println("CALAVA: не нашёл конструктор " + className);
        } catch (Throwable t) {
            System.out.println("CALAVA: ошибка открытия " + className + ": " + t);
        }
    }

    // ---------- отражение: экран, мышь, рисование ----------

    private static Object screenOf(Object mc) {
        try {
            for (Field f : mc.getClass().getFields()) {
                if (f.getType().getSimpleName().contains("Screen")
                        && java.awt.geom.Rectangle2D.class != f.getType()) {
                    return f.get(mc);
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

    private static int[] screenSize() {
        try {
            Object mc = Minecraft.getInstance();
            for (Field f : mc.getClass().getFields()) {
                String n = f.getType().getSimpleName().toLowerCase();
                if (n.contains("window")) {
                    Object win = f.get(mc);
                    int w = num(win, "width"), h = num(win, "height");
                    if (w > 0 && h > 0) return new int[]{w, h};
                }
            }
            for (Field f : mc.getClass().getDeclaredFields()) {
                String n = f.getType().getSimpleName().toLowerCase();
                if (n.contains("window")) {
                    f.setAccessible(true);
                    Object win = f.get(mc);
                    int w = num(win, "width"), h = num(win, "height");
                    if (w > 0 && h > 0) return new int[]{w, h};
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static int num(Object holder, String token) {
        for (Method m : holder.getClass().getMethods()) {
            if (m.getParameterCount() == 0 && m.getReturnType() == int.class
                    && m.getName().toLowerCase().contains(token)) {
                try {
                    return ((Number) m.invoke(holder)).intValue();
                } catch (Throwable ignored) {
                }
            }
        }
        return -1;
    }

    private static int[] mouse() {
        try {
            Object mc = Minecraft.getInstance();
            for (Field f : mc.getClass().getDeclaredFields()) {
                String n = f.getType().getSimpleName().toLowerCase();
                if (n.contains("mouse") || n.contains("handler")) {
                    f.setAccessible(true);
                    Object h = f.get(mc);
                    int x = dbl(h, "xpos"), y = dbl(h, "ypos");
                    if (x >= 0 && y >= 0) return new int[]{x, y};
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static int dbl(Object h, String token) {
        for (Method m : h.getClass().getMethods()) {
            if (m.getParameterCount() == 0 && Number.class.isAssignableFrom(m.getReturnType())
                    && m.getName().toLowerCase().contains(token)) {
                try {
                    return (int) ((Number) m.invoke(h)).doubleValue();
                } catch (Throwable ignored) {
                }
            }
        }
        return -1;
    }

    private static int buttonOf(Object event) {
        for (Method m : event.getClass().getMethods()) {
            if (m.getParameterCount() == 0 && m.getReturnType() == int.class
                    && m.getName().toLowerCase().contains("button")) {
                try {
                    return ((Number) m.invoke(event)).intValue();
                } catch (Throwable ignored) {
                }
            }
        }
        return -1;
    }

    private static double[] cursorOf(Object event) {
        for (Method m : event.getClass().getMethods()) {
            String n = m.getName().toLowerCase();
            if (m.getParameterCount() == 0 && Number.class.isAssignableFrom(m.getReturnType())
                    && (n.contains("x") || n.contains("y"))) {
                // ниже собираем пару координат двумя отдельными методами
            }
        }
        Double x = coord(event, "x"), y = coord(event, "y");
        if (x == null || y == null) return null;
        return new double[]{x, y};
    }

    private static Double coord(Object event, String axis) {
        for (Method m : event.getClass().getMethods()) {
            String n = m.getName().toLowerCase();
            if (m.getParameterCount() == 0 && Number.class.isAssignableFrom(m.getReturnType())
                    && n.contains(axis)) {
                try {
                    return ((Number) m.invoke(event)).doubleValue();
                } catch (Throwable ignored) {
                }
            }
        }
        return null;
    }

    private static void fill(Object g, int x, int y, int w, int h, int color) {
        for (Method m : g.getClass().getMethods()) {
            Class<?>[] p = m.getParameterTypes();
            if (m.getParameterCount() == 5 && p[0] == int.class && p[1] == int.class
                    && p[2] == int.class && p[3] == int.class && p[4] == int.class) {
                try {
                    m.invoke(g, x, y, w, h, color);
                    return;
                } catch (Throwable ignored) {
                }
            }
        }
    }

    private static Object font() {
        try {
            Object mc = Minecraft.getInstance();
            for (Field f : mc.getClass().getFields()) {
                if (f.getType().getSimpleName().toLowerCase().contains("font")) return f.get(mc);
            }
            for (Field f : mc.getClass().getDeclaredFields()) {
                if (f.getType().getSimpleName().toLowerCase().contains("font")) {
                    f.setAccessible(true);
                    return f.get(mc);
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static int fontW(String s) {
        Object f = font();
        if (f == null) return s.length() * 6;
        for (Method m : f.getClass().getMethods()) {
            if (m.getParameterCount() == 1 && m.getParameterTypes()[0] == String.class
                    && m.getReturnType() == int.class
                    && m.getName().toLowerCase().contains("width")) {
                try {
                    return ((Number) m.invoke(f, s)).intValue();
                } catch (Throwable ignored) {
                }
            }
        }
        return s.length() * 6;
    }

    private static void text(Object g, String s, int x, int y, int color) {
        Object f = font();
        if (f == null) return;
        for (Method m : g.getClass().getMethods()) {
            Class<?>[] p = m.getParameterTypes();
            if (m.getParameterCount() != 5) continue;
            if (p[0] != f.getClass()) continue;
            if (p[1] != String.class) continue;
            if (p[2] != int.class || p[3] != int.class || p[4] != int.class) continue;
            try {
                m.invoke(g, f, s, x, y, color);
                return;
            } catch (Throwable ignored) {
            }
        }
    }

    private static void centerText(Object g, String s, int cx, int y, int color) {
        text(g, s, cx - fontW(s) / 2, y, color);
    }
}
