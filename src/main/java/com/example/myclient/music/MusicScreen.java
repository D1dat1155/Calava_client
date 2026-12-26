package com.example.myclient.music;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

// Экран плеера CALAVA: список треков из calava/music, кликабельные строки,
// кнопки внизу. Нарисовано вручную, как в ClickGui: без ванильных виджетов,
// поэтому не зависит от версионных имён классов интерфейса.
public class MusicScreen extends Screen {

    private static final int PANEL = 0xD2101014;
    private static final int ROW = 0x142A2A35;
    private static final int ROW_SEL = 0x28E91E63;
    private static final int BORDER = 0x50FFFFFF;
    private static final int TEXT = 0xFFF2F4FA;
    private static final int MUTED = 0xFFB8BEC9;
    private static final int ACCENT = 0xFFE91E63;

    private final Screen parent;
    private final List<int[]> rows = new ArrayList<>();
    private final List<int[]> controls = new ArrayList<>();

    public MusicScreen(Screen parent) {
        super(Component.literal("CALAVA Музыка"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        MusicManager.get().refresh();
    }

    @Override
    public void render(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, this.width, this.height, 0xE00D0D11);

        rrect(g, this.width / 2 - 120, 8, 240, 24, BORDER);
        rrect(g, this.width / 2 - 119, 9, 238, 22, PANEL);
        text(g, "CALAVA Музыка", this.width / 2 - font().width("CALAVA Музыка") / 2, 15, TEXT);

        MusicManager.get().refresh();
        List<File> tracks = MusicManager.get().tracks();
        rows.clear();

        int x = this.width / 2 - 110;
        int y = 44;
        if (tracks.isEmpty()) {
            text(g, "Положи .wav файлы в папку calava/music", x, y + 4, MUTED);
            y += 24;
        }
        for (int i = 0; i < Math.min(tracks.size(), 8); i++) {
            boolean sel = MusicManager.get().current() == i;
            rrect(g, x, y, 220, 20, BORDER);
            rrect(g, x + 1, y + 1, 218, 18, sel ? ROW_SEL : ROW);
            String label = (MusicManager.get().playing() && sel ? ">> " : "") + MusicManager.get().name(i);
            if (font().width(label) > 204) {
                label = label.substring(0, 30) + "...";
            }
            text(g, label, x + 8, y + 6, sel ? ACCENT : TEXT);
            rows.add(new int[]{x, y, 220, 20, i});
            y += 24;
        }

        // нижняя панель: < Стоп > Повтор Назад
        controls.clear();
        int cy = this.height - 64;
        String[] labels = {"<", "Стоп", ">", "Повтор: " + (MusicManager.get().loopEnabled() ? "вкл" : "выкл"), "Назад"};
        int wSum = 0;
        int[] ws = new int[labels.length];
        for (int i = 0; i < labels.length; i++) {
            ws[i] = font().width(labels[i]) + 16;
            wSum += ws[i] + 6;
        }
        int cx = this.width / 2 - wSum / 2;
        for (int i = 0; i < labels.length; i++) {
            rrect(g, cx, cy, ws[i], 20, BORDER);
            rrect(g, cx + 1, cy + 1, ws[i] - 2, 18, PANEL);
            text(g, labels[i], cx + 8, cy + 6, TEXT);
            controls.add(new int[]{cx, cy, ws[i], 20, i});
            cx += ws[i] + 6;
        }

        String now = MusicManager.get().current() >= 0 && MusicManager.get().playing()
                ? "Играет: " + MusicManager.get().name(MusicManager.get().current())
                : "Остановлено";
        text(g, now, this.width / 2 - font().width(now) / 2, this.height - 36, MUTED);

        super.render(g, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0) {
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
                    else onClose();
                    return true;
                }
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private static Object font() {
        return Minecraft.getInstance().font;
    }

    private static void rrect(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
        g.fill(x + 2, y, x + w - 2, y + h, color);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, color);
        g.fill(x, y + 2, x + w, y + h - 2, color);
    }

    // отрисовка строки без привязки к имени метода в этой версии игры
    private static void text(GuiGraphicsExtractor g, String s, int x, int y, int color) {
        Object font = font();
        try {
            for (java.lang.reflect.Method m : g.getClass().getMethods()) {
                if (m.getParameterCount() != 5) continue;
                String n = m.getName().toLowerCase();
                boolean textLike = n.contains("drawstring") || n.contains("text");
                if (!textLike || !m.getParameterTypes()[0].isInstance(font)) continue;
                try {
                    if (m.getParameterTypes()[1] == String.class) {
                        m.invoke(g, font, s, x, y, color);
                    } else {
                        m.invoke(g, font, Component.literal(s), x, y, color);
                    }
                    return;
                } catch (Throwable ignored) {
                }
            }
        } catch (Throwable ignored) {
        }
    }
}
