package com.example.myclient.gui;

import com.example.myclient.MyClient;
import com.example.myclient.modules.Module;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.List;

public class ClickGui extends Screen {

    private static final int PANEL_W = 140;   // панели стали шире
    private static final int GAP = 8;
    private static final int HEADER_H = 24;
    private static final int ROW_H = 22;      // строки крупнее — удобно тапать
    private static final int PAD = 6;
    private static final int RADIUS = 2;      // скругление углов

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

    private final List<String> categories = MyClient.moduleManager.getCategories();
    private int panelH;

    public ClickGui() {
        super(Component.literal("Calava Client"));
    }

    private int panelsTotalWidth() {
        return categories.size() * PANEL_W + (categories.size() - 1) * GAP;
    }

    // Панели высокие всегда: минимум — половина высоты экрана
    private int computePanelH() {
        int max = this.height / 2;
        for (String c : categories) {
            max = Math.max(max,
                    HEADER_H + PAD * 2 + MyClient.moduleManager.getByCategory(c).size() * ROW_H);
        }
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

            // Рамка — скруглённая
            rrect(graphics, x, y, PANEL_W, panelH, BORDER);
            // Стеклянный корпус внутри рамки — тоже скруглённый
            rrect(graphics, x + 1, y + 1, PANEL_W - 2, panelH - 2, BG);

            // Шапка и блик под ней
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
