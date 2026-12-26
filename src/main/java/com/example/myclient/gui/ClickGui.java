package com.example.myclient.gui;

import com.example.myclient.MyClient;
import com.example.myclient.modules.Module;
import com.example.myclient.modules.ModuleManager;
import com.example.myclient.music.MusicManager;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

// ClickGui CALAVA: открывается по правому Shift. Рендер — через
// extractRenderState (render() в 26.3 больше не переопределяется),
// ввод — через события MouseButtonEvent/KeyEvent.
public class ClickGui extends Screen {

    private static final int PANEL_W = 110;
    private static final int MUSIC_W = 150;
    private static final int ROW_H = 14;
    private static final int HEADER_H = 14;

    private static final int BG = 0xE00D0D12;
    private static final int HEADER = 0xE0471F6B;
    private static final int HOVER = 0xE01C1C24;
    private static final int TEXT = 0xFFEDEDF2;
    private static final int DIM = 0xFF9A9AA6;
    private static final int ACCENT = 0xFF7BFFB0;

    private final ModuleManager mm;
    private final List<Panel> panels = new ArrayList<>();
    private final MusicManager music = MusicManager.get();

    private int musicX;
    private final int musicY = 10;
    private boolean searchMode = false;
    private String query = "";

    public ClickGui() {
        super(Component.literal("CALAVA ClickGui"));
        this.mm = MyClient.mm;
    }

    private static class Panel {
        final String category;
        final List<Module> modules = new ArrayList<>();
        int x;
        final int y = 10;
        boolean open = true;

        Panel(String category, int x) {
            this.category = category;
            this.x = x;
        }
    }

    @Override
    protected void init() {
        panels.clear();
        int x = 10;
        for (String cat : mm.getCategories()) {
            Panel p = new Panel(cat, x);
            p.modules.addAll(mm.getByCategory(cat));
            panels.add(p);
            x += PANEL_W + 8;
        }
        musicX = this.width - MUSIC_W - 10;
        music.refresh();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor gui, int mouseX, int mouseY, float delta) {
        fill(gui, 0, 0, this.width, this.height, 0x80101010);
        for (Panel p : panels) {
            drawPanel(gui, p, mouseX, mouseY);
        }
        drawMusic(gui, mouseX, mouseY);
    }

    private void drawPanel(GuiGraphicsExtractor gui, Panel p, int mx, int my) {
        boolean h = in(p.x, p.y, PANEL_W, HEADER_H, mx, my);
        fill(gui, p.x, p.y, p.x + PANEL_W, p.y + HEADER_H, h ? HOVER : HEADER);
        text(gui, (p.open ? "" : "+ ") + p.category, p.x + 4, p.y + 3, TEXT);

        if (!p.open) {
            return;
        }
        int ry = p.y + HEADER_H;
        for (Module m : p.modules) {
            boolean hover = in(p.x, ry, PANEL_W, ROW_H, mx, my);
            fill(gui, p.x, ry, p.x + PANEL_W, ry + ROW_H, hover ? HOVER : BG);
            text(gui, m.getName(), p.x + 4, ry + 3, m.isEnabled() ? ACCENT : DIM);
            ry += ROW_H;
        }
    }

    private void drawMusic(GuiGraphicsExtractor gui, int mx, int my) {
        boolean h = in(musicX, musicY, MUSIC_W, HEADER_H, mx, my);
        fill(gui, musicX, musicY, musicX + MUSIC_W, musicY + HEADER_H, h ? HOVER : HEADER);
        text(gui, "Music", musicX + 4, musicY + 3, TEXT);

        int ry = musicY + HEADER_H;

        boolean hoverSearch = in(musicX, ry, MUSIC_W, ROW_H, mx, my);
        fill(gui, musicX, ry, musicX + MUSIC_W, ry + ROW_H, hoverSearch ? HOVER : BG);
        text(gui, searchMode ? ("> " + query + "_") : "Поиск песен >>",
                musicX + 4, ry + 3, searchMode ? TEXT : DIM);
        ry += ROW_H;

        int count = music.tracks().size();
        int shown = Math.min(8, count);
        for (int i = 0; i < shown; i++) {
            String track = music.name(i);
            boolean hoverTrack = in(musicX, ry, MUSIC_W, ROW_H, mx, my);
            fill(gui, musicX, ry, musicX + MUSIC_W, ry + ROW_H, hoverTrack ? HOVER : BG);
            boolean sel = music.current() == i && music.playing();
            text(gui, (sel ? "▮ " : "  ") + fit(track, MUSIC_W / 7 - 2),
                    musicX + 4, ry + 3, sel ? ACCENT : TEXT);
            ry += ROW_H;
        }
        if (count == 0) {
            text(gui, "нет треков", musicX + 4, ry + 3, DIM);
        }
    }

    private static String fit(String s, int maxChars) {
        return s.length() <= maxChars ? s : s.substring(0, Math.max(0, maxChars - 1)) + "…";
    }

    private static boolean in(int x, int y, int w, int h, int mx, int my) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        double mxX = numOf(click, "x", "getX", "mouseX");
        double myY = numOf(click, "y", "getY", "mouseY");
        int mx = (int) mxX;
        int my = (int) myY;

        for (Panel p : panels) {
            if (in(p.x, p.y, PANEL_W, HEADER_H, mx, my)) {
                p.open = !p.open;
                return true;
            }
            if (p.open) {
                int ry = p.y + HEADER_H;
                for (Module m : p.modules) {
                    if (in(p.x, ry, PANEL_W, ROW_H, mx, my)) {
                        m.toggle();
                        return true;
                    }
                    ry += ROW_H;
                }
            }
        }

        int ry = musicY;
        if (in(musicX, ry, MUSIC_W, HEADER_H, mx, my)) {
            searchMode = !searchMode;
            if (!searchMode) {
                query = "";
            }
            return true;
        }
        ry += HEADER_H;
        if (searchMode) {
            ry += ROW_H;
        }
        int shown = Math.min(8, music.tracks().size());
        for (int i = 0; i < shown; i++) {
            if (in(musicX, ry, MUSIC_W, ROW_H, mx, my)) {
                music.play(i);
                return true;
            }
            ry += ROW_H;
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int keyCode = numOf(event, "key", "getKey", "keyCode", "getKeyCode").intValue();
        if (searchMode) {
            if (keyCode == 256) {
                searchMode = false;
                query = "";
                return true;
            }
            if (keyCode == 259) {
                if (!query.isEmpty()) {
                    query = query.substring(0, query.length() - 1);
                }
                return true;
            }
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean charTyped(KeyEvent event) {
        if (searchMode) {
            char ch = charOf(event);
            if (ch != 0) {
                query += ch;
                return true;
            }
        }
        return super.charTyped(event);
    }

    // ---- отражение для полей событий (имена могли смениться) ----

    private static double numOf(Object o, String... names) {
        for (String want : names) {
            try {
                for (Method m : o.getClass().getMethods()) {
                    if (m.getParameterCount() == 0
                            && m.getName().equalsIgnoreCase(want)
                            && (m.getReturnType() == int.class
                            || m.getReturnType() == double.class)) {
                        return ((Number) m.invoke(o)).doubleValue();
                    }
                }
            } catch (Throwable ignored) {
            }
        }
        return -1;
    }

    private static char charOf(Object o) {
        try {
            for (Method m : o.getClass().getMethods()) {
                String n = m.getName().toLowerCase();
                if (m.getParameterCount() == 0
                        && (n.contains("codepoint") || n.contains("character")
                        || n.contains("keychar") || n.contains("char"))) {
                    Object v = m.invoke(o);
                    if (v instanceof Character c) {
                        return c;
                    }
                    if (v instanceof Integer i && i > 0 && i < 0x110000) {
                        return (char) i.intValue();
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return 0;
    }

    private static void fill(Object gui, int x1, int y1, int x2, int y2, int color) {
        try {
            for (Method m : gui.getClass().getMethods()) {
                if (m.getName().equals("fill") && m.getParameterCount() == 5
                        && m.getParameterTypes()[0] == int.class) {
                    m.invoke(gui, x1, y1, x2, y2, color);
                    return;
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private void text(Object gui, String s, int x, int y, int color) {
        try {
            for (Method m : gui.getClass().getMethods()) {
                String n = m.getName().toLowerCase();
                if (!(n.contains("drawstring") || n.contains("drawtext"))) {
                    continue;
                }
                Class<?>[] sig = m.getParameterTypes();
                if (sig.length == 4 && String.class.isAssignableFrom(sig[0])
                        && sig[1] == int.class && sig[2] == int.class) {
                    m.invoke(gui, s, x, y, color);
                    return;
                }
                if (sig.length == 5 && String.class.isAssignableFrom(sig[1])
                        && sig[2] == int.class && sig[3] == int.class) {
                    m.invoke(gui, this.font, s, x, y, color);
                    return;
                }
            }
        } catch (Throwable ignored) {
        }
    }
}
