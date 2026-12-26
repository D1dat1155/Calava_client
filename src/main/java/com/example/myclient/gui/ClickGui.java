package com.example.myclient.gui;

import com.example.myclient.MyClient;
import com.example.myclient.modules.Module;
import com.example.myclient.modules.ModuleManager;
import com.example.myclient.music.MusicManager;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

// ClickGui CALAVA: открывается по правому Shift.
// Панели по категориям слева, панель Music справа.
// Клик по заголовку — свернуть/развернуть, по строке — включить модуль.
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
    private final MusicManager music = MusicManager.INSTANCE;

    private int musicX;
    private final int musicY = 10;
    private boolean searchMode = false;
    private String query = "";

    public ClickGui() {
        super(Component.literal("CALAVA ClickGui"));
        this.mm = MyClient.mm;
    }

    @Override
    protected void init() {
        panels.clear();
        int x = 10;
        for (String cat : mm.getCategories()) {
            panels.add(new Panel(cat, x, 10));
            x += PANEL_W + 8;
        }
        musicX = this.width - MUSIC_W - 10;
        music.refresh();
    }

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float delta) {
        // затемнение фона
        gui.fill(0, 0, this.width, this.height, 0x80101010);

        for (Panel p : panels) {
            drawPanel(gui, p, mouseX, mouseY);
        }
        drawMusic(gui, mouseX, mouseY);
    }

    private void drawPanel(GuiGraphics gui, Panel p, int mx, int my) {
        boolean h = in(p.x, p.y, PANEL_W, HEADER_H, mx, my);
        gui.fill(p.x, p.y, p.x + PANEL_W, p.y + HEADER_H, h ? HOVER : HEADER);
        gui.drawString(this.font, (p.open ? "" : "+ ") + p.category, p.x + 4, p.y + 3, TEXT);

        if (!p.open) {
            return;
        }
        int ry = p.y + HEADER_H;
        for (Module m : p.modules) {
            boolean hover = in(p.x, ry, PANEL_W, ROW_H, mx, my);
            gui.fill(p.x, ry, p.x + PANEL_W, ry + ROW_H, hover ? HOVER : BG);
            gui.drawString(this.font, m.getName(), p.x + 4, ry + 3,
                    m.isEnabled() ? ACCENT : DIM);
            ry += ROW_H;
        }
    }

    private void drawMusic(GuiGraphics gui, int mx, int my) {
        boolean h = in(musicX, musicY, MUSIC_W, HEADER_H, mx, my);
        gui.fill(musicX, musicY, musicX + MUSIC_W, musicY + HEADER_H, h ? HOVER : HEADER);
        gui.drawString(this.font, "Music", musicX + 4, musicY + 3, TEXT);

        int ry = musicY + HEADER_H;

        // строка поиска / кнопка «Поиск песен >>»
        boolean hoverSearch = in(musicX, ry, MUSIC_W, ROW_H, mx, my);
        gui.fill(musicX, ry, musicX + MUSIC_W, ry + ROW_H, hoverSearch ? HOVER : BG);
        String label = searchMode ? ("> " + query + "_") : "Поиск песен >>";
        gui.drawString(this.font, label, musicX + 4, ry + 3,
                searchMode ? TEXT : DIM);
        ry += ROW_H;

        // список треков (не больше 8 видимых)
        int shown = Math.min(8, music.getVisible().size());
        for (int i = 0; i < shown; i++) {
            String track = music.getVisible().get(i);
            boolean hoverTrack = in(musicX, ry, MUSIC_W, ROW_H, mx, my);
            gui.fill(musicX, ry, musicX + MUSIC_W, ry + ROW_H, hoverTrack ? HOVER : BG);
            String prefix = music.isPlaying(track) ? "▮ " : "  ";
            String shortName = fit(track, MUSIC_W - 16);
            gui.drawString(this.font, prefix + shortName, musicX + 4, ry + 3,
                    music.isPlaying(track) ? ACCENT : TEXT);
            ry += ROW_H;
        }
        if (music.getVisible().isEmpty()) {
            gui.drawString(this.font, "нет треков", musicX + 4, ry + 3, DIM);
        }
    }

    private static String fit(String s, int maxChars) {
        return s.length() <= maxChars ? s : s.substring(0, Math.max(0, maxChars - 1)) + "…";
    }

    private static boolean in(int x, int y, int w, int h, int mx, int my) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int mx = (int) mouseX;
        int my = (int) mouseY;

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
                music.applyFilter(query);
            }
            return true;
        }
        ry += HEADER_H;
        if (searchMode) {
            ry += ROW_H; // строка ввода — клики не нужны
        }
        int shown = Math.min(8, music.getVisible().size());
        for (int i = 0; i < shown; i++) {
            if (in(musicX, ry, MUSIC_W, ROW_H, mx, my)) {
                music.toggle(music.getVisible().get(i));
                return true;
            }
            ry += ROW_H;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (searchMode) {
            if (keyCode == 256) { // ESC — выйти из поиска
                searchMode = false;
                query = "";
                music.applyFilter(query);
                return true;
            }
            if (keyCode == 259) { // Backspace
                if (!query.isEmpty()) {
                    query = query.substring(0, query.length() - 1);
                    music.applyFilter(query);
                }
                return true;
            }
            return true; // не даём ESC и прочее сбить режим поиска
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char ch, int modifiers) {
        if (searchMode) {
            query += ch;
            music.applyFilter(query);
            return true;
        }
        return super.charTyped(ch, modifiers);
    }
}
