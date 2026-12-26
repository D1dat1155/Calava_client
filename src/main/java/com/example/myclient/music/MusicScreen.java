package com.example.myclient.music;

import java.io.File;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

// Плеер CALAVA: не Screen, а оверлей. Рисуется из TitleScreenMixin,
// клики принимает тоже оттуда. Внутри только стандартная Java и
// отражение — компилируется в любой версии игры.
public class MusicScreen {

    private static final int PANEL = 0xD2101014;
    private static final int ROW = 0x142A2A35;
    private static final int ROW_SEL = 0x28E91E63;
    private static final int BORDER = 0x50FFFFFF;
    private static final int TEXT = 0xFFF2F4FA;
    private static final int MUTED = 0xFFB8BEC9;
    private static final int ACCENT = 0xFFE91E63;

    private final List<int[]> rows = new ArrayList<>();
    private final List<int[]> controls = new ArrayList<>();

    // вызывать при каждом кадре, пока открыт оверлей
    public void draw(Object g, int w, int h, int mx, int my) {
        fill(g, 0, 0, w, h, 0xE00D0D11);
        MusicScreen.fill(g, w / 2 - 124, 10, 248, 26, BORDER);
        MusicScreen.fill(g, w / 2 - 123, 11, 246, 24, PANEL);
        centerText(g, "CALAVA Музыка", w / 2, 17, TEXT);

        MusicManager.get().refresh();
        List<File> tracks = MusicManager.get().tracks();
        rows.clear();

        int x = w / 2 - 110;
        int y = 48;
        if (tracks.isEmpty()) {
            text(g, "Положи .wav файлы в папку calava/music", x, y, MUTED);
            y += 24;
        }
        for (int i = 0; i < Math.min(tracks.size(), 8); i++) {
            boolean sel = MusicManager.get().current() == i;
            fill(g, x, y, 220, 20, BORDER);
            fill(g, x + 1, y + 1, 218, 18, sel ? ROW_SEL : ROW);
            String label = (MusicManager.get().playing() && sel ? ">> " : "")
                    + MusicManager.get().name(i);
            if (label.length() > 34) {
                label = label.substring(0, 31) + "...";
            }
            text(g, label, x + 8, y + 7, sel ? ACCENT : TEXT);
            rows.add(new int[]{x, y, 220, 20, i});
            y += 24;
        }

        controls.clear();
        int cy = h - 64;
        String[] labels = {"<", "Стоп", ">",
                "Повтор: " + (MusicManager.get().loopEnabled() ? "вкл" : "выкл"),
                "Назад"};
        int total = 0;
        int[] ws = new int[labels.length];
        for (int i = 0; i < labels.length; i++) {
            ws[i] = labels[i].length() * 7 + 20;
            total += ws[i] + 6;
        }
        int cx = w / 2 - total / 2;
        for (int i = 0; i < labels.length; i++) {
            fill(g, cx, cy, ws[i], 20, BORDER);
            fill(g, cx + 1, cy + 1, ws[i] - 2, 18, PANEL);
            text(g, labels[i], cx + 10, cy + 7, TEXT);
            controls.add(new int[]{cx, cy, ws[i], 20, i});
            cx += ws[i] + 6;
        }

        String now = MusicManager.get().current() >= 0 && MusicManager.get().playing()
                ? "Играет: " + MusicManager.get().name(MusicManager.get().current())
                : "Остановлено";
        centerText(g, now, w / 2, h - 34, MUTED);
    }

    // вызывать при клике, вернуть true если клик обработан оверлеем
    public boolean click(double mx, double my) {
        for (int[] r : rows) {
            if (mx >= r[0] && mx <= r[0] + r[2] && my >= r[1] && my <= r[1] + r[3]) {
                MusicManager.get().play(r[4]);
                return true;
            }
        }
        for (int[] c : controls) {
            if (mx >= c[0] && mx <= c[0] + c[2] && my >= c[1] && my <= c[1] + c[3]) {
                if (c[4] == 0) MusicManager.get().prev();
                else if (c[4] == 1) MusicManager.get().stop();
                else if (c[4] == 2) MusicManager.get().next();
                else if (c[4] == 3) MusicManager.get().toggleLoop();
                return true; // «Назад» закрывает TitleScreenMixin
            }
        }
        return false;
    }

    // ---------- рисование через отражение ----------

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
            Object mc = net.minecraft.client.Minecraft.getInstance();
            for (java.lang.reflect.Field f : mc.getClass().getFields()) {
                if (f.getType().getSimpleName().toLowerCase().contains("font")) {
                    return f.get(mc);
                }
            }
            for (java.lang.reflect.Field f : mc.getClass().getDeclaredFields()) {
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
