package com.example.myclient.gui;

import com.example.myclient.MyClient;
import com.example.myclient.modules.Module;
import com.example.myclient.music.MusicManager;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class ClickGui extends Screen {

    private static final int PANEL_W = 140;
    private static final int GAP = 8;
    private static final int HEADER_H = 24;
    private static final int ROW_H = 22;
    private static final int PAD = 6;
    private static final int RADIUS = 2;

    // Чёрное стекло
    private static final int BG = 0xC9000000;
    private static final int SHINE = 0x30FFFFFF;
    private static final int BORDER = 0x40FFFFFF;
    private static final int HEADER = 0x1CFFFFFF;
    private static final int ROW = 0x10FFFFFF;
    private static final int ROW_HOVER = 0x30FFFFFF;
    private static final int ACCENT = 0xFF7C9CFF;
    private static final int TEXT = 0xFFF2F4FA;
    private static final int TEXT_DIM = 0x90FFFFFF;

    // Панель музыки
    private static final String MUSIC_CAT = "Music";
    private static final int MAX_TRACK_ROWS = 6;

    private final List<String> categories = MyClient.moduleManager.getCategories();
    private final List<File> tracks = new ArrayList<>();
    private int panelH;

    public ClickGui() {
        super(Component.literal("Calava Client"));
    }

    // +1 — панель Music
    private int panelsTotalWidth() {
        int n = categories.size() + 1;
        return n * PANEL_W + (n - 1) * GAP;
    }

    private int musicRows() {
        int n = Math.max(tracks.size(), 1);
        if (n > MAX_TRACK_ROWS) {
            n = MAX_TRACK_ROWS;
        }
        return n + 2; // + Стоп + Повтор
    }

    // Панели высокие всегда: минимум — половина высоты экрана
    private int computePanelH() {
        int max = this.height / 2;
        for (String c : categories) {
            max = Math.max(max,
                    HEADER_H + PAD * 2 + MyClient.moduleManager.getByCategory(c).size() * ROW_H);
        }
        max = Math.max(max, HEADER_H + PAD * 2 + musicRows() * ROW_H);
        return max;
    }

    private int firstPanelX() {
        return (this.width - panelsTotalWidth()) / 2;
    }

    private int panelsY() {
        return (this.height - panelH) / 2;
    }

    // Прямоугольник со скруглёнными углами: три наложенных прямоугольника
    private static void rrect(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
        g.fill(x + RADIUS, y, x + w - RADIUS, y + h, color);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, color);
        g.fill(x, y + RADIUS, x + w, y + h - RADIUS, color);
    }

    @Override
    protected void init() {
        super.init();
        MusicManager.get().refresh();
        tracks.clear();
        tracks.addAll(MusicManager.get().tracks());
        panelH = computePanelH();

        int x = firstPanelX();
        for (String cat : categories) {
            List<Module> mods = MyClient.moduleManager.getByCategory(cat);
            int ry = panelsY() + HEADER_H + PAD;
            for (Module m : mods) {
                Button btn = Button.builder(Component.empty(), b -> m.toggle())
                        .bounds(x + 2, ry, PANEL_W - 4, ROW_H)
                        .build();
                btn.setAlpha(0f);
                addRenderableWidget(btn);
                ry += ROW_H;
            }
            x += PANEL_W + GAP;
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        graphics.fill(0, 0, this.width, this.height, 0x66000000);

        int x = firstPanelX();
        int y = panelsY();

        for (String cat : categories) {
            List<Module> mods = MyClient.moduleManager.getByCategory(cat);

            rrect(graphics, x, y, PANEL_W, panelH, BORDER);
            rrect(graphics, x + 1, y + 1, PANEL_W - 2, panelH - 2, BG);

            graphics.fill(x + 2, y + 1, x + PANEL_W - 2, y + HEADER_H, HEADER);
            graphics.fill(x + RADIUS, y + HEADER_H, x + PANEL_W - RADIUS, y + HEADER_H + 1, SHINE);

            Component title = Component.literal(cat);
            graphics.text(this.font, title,
                    x + (PANEL_W - this.font.width(title)) / 2, y + 7, TEXT);

            int ry = y + HEADER_H + PAD;
            for (Module m : mods) {
                boolean hover = mouseX >= x + 2 && mouseX <= x + PANEL_W - 2
                        && mouseY >= ry && mouseY < ry + ROW_H;
                graphics.fill(x + 3, ry, x + PANEL_W - 3, ry + ROW_H - 2,
                        hover ? ROW_HOVER : ROW);

                if (m.isEnabled()) {
                    graphics.fill(x + 3, ry, x + 6, ry + ROW_H - 2, ACCENT);
                }

                graphics.text(this.font, Component.literal(m.getName()),
                        x + 9, ry + 6, m.isEnabled() ? ACCENT : TEXT);
                graphics.text(this.font, Component.literal("-"),
                        x + PANEL_W - 12, ry + 6, TEXT_DIM);
                ry += ROW_H;
            }

            x += PANEL_W + GAP;
        }

        // ---------- панель Music ----------
        rrect(graphics, x, y, PANEL_W, panelH, BORDER);
        rrect(graphics, x + 1, y + 1, PANEL_W - 2, panelH - 2, BG);
        graphics.fill(x + 2, y + 1, x + PANEL_W - 2, y + HEADER_H, HEADER);
        graphics.fill(x + RADIUS, y + HEADER_H, x + PANEL_W - RADIUS, y + HEADER_H + 1, SHINE);

        Component mTitle = Component.literal(MUSIC_CAT);
        graphics.text(this.font, mTitle,
                x + (PANEL_W - this.font.width(mTitle)) / 2, y + 7, TEXT);

        int ry = y + HEADER_H + PAD;

        if (tracks.isEmpty()) {
            graphics.fill(x + 3, ry, x + PANEL_W - 3, ry + ROW_H - 2, ROW);
            Component hint = Component.literal("нет .wav");
            graphics.text(this.font, hint, x + 9, ry + 6, TEXT_DIM);
            ry += ROW_H;
        }

        int shown = Math.min(tracks.size(), MAX_TRACK_ROWS);
        for (int i = 0; i < shown; i++) {
            boolean cur = MusicManager.get().current() == i;
            boolean playing = cur && MusicManager.get().playing();
            boolean hover = mouseX >= x + 3 && mouseX <= x + PANEL_W - 3
                    && mouseY >= ry && mouseY < ry + ROW_H;
            graphics.fill(x + 3, ry, x + PANEL_W - 3, ry + ROW_H - 2,
                    hover ? ROW_HOVER : ROW);

            if (playing) {
                graphics.fill(x + 3, ry, x + 6, ry + ROW_H - 2, ACCENT);
            }

            String nm = (playing ? ">> " : "") + MusicManager.get().name(i);
            if (nm.length() > 16) {
                nm = nm.substring(0, 13) + "...";
            }
            graphics.text(this.font, Component.literal(nm),
                    x + 9, ry + 6, playing ? ACCENT : TEXT);
            ry += ROW_H;
        }

        // строка «Стоп»
        graphics.fill(x + 3, ry, x + PANEL_W - 3, ry + ROW_H - 2, ROW);
        graphics.text(this.font, Component.literal("Стоп"), x + 9, ry + 6, TEXT);
        ry += ROW_H;

        // строка «Повтор»
        graphics.fill(x + 3, ry, x + PANEL_W - 3, ry + ROW_H - 2, ROW);
        graphics.text(this.font,
                Component.literal("Повтор: " + (MusicManager.get().loopEnabled() ? "вкл" : "выкл")),
                x + 9, ry + 6, MusicManager.get().loopEnabled() ? ACCENT : TEXT);
        ry += ROW_H;

        super.extractRenderState(graphics, mouseX, mouseY, a);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        if (super.mouseClicked(click, doubled)) {
            return true;
        }
        if (click.button() == 0) {
            int mx = (int) click.x();
            int my = (int) click.y();
            int x = firstPanelX();
            int y = panelsY();

            for (String cat : categories) {
                boolean insidePanel = mx >= x && mx <= x + PANEL_W
                        && my >= y && my <= y + panelH;

                if (insidePanel) {
                    int ry = y + HEADER_H + PAD;
                    for (Module m : MyClient.moduleManager.getByCategory(cat)) {
                        if (my >= ry && my < ry + ROW_H) {
                            m.toggle();
                            return true;
                        }
                        ry += ROW_H;
                    }
                    return true;
                }
                x += PANEL_W + GAP;
            }

            // клики по панели Music
            boolean insideMusic = mx >= x && mx <= x + PANEL_W
                    && my >= y && my <= y + panelH;
            if (insideMusic) {
                int ry = y + HEADER_H + PAD;
                if (tracks.isEmpty()) {
                    ry += ROW_H;
                }
                int shown = Math.min(tracks.size(), MAX_TRACK_ROWS);
                for (int i = 0; i < shown; i++) {
                    if (my >= ry && my < ry + ROW_H) {
                        if (MusicManager.get().current() == i && MusicManager.get().playing()) {
                            MusicManager.get().stop();
                        } else {
                            MusicManager.get().play(i);
                        }
                        return true;
                    }
                    ry += ROW_H;
                }
                if (my >= ry && my < ry + ROW_H) {
                    MusicManager.get().stop();
                    return true;
                }
                ry += ROW_H;
                if (my >= ry && my < ry + ROW_H) {
                    MusicManager.get().toggleLoop();
                    return true;
                }
                return true;
            }

            this.onClose();
            return true;
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean keyPressed(KeyEvent input) {
        if (input.key() == 82) { // R
            this.onClose();
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
