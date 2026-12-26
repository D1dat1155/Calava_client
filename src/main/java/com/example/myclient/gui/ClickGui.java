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

    private static final int PANEL_W = 110;   // ширина панели категории
    private static final int GAP = 6;         // зазор между панелями
    private static final int HEADER_H = 18;   // высота шапки
    private static final int ROW_H = 16;      // высота строки модуля
    private static final int PAD = 5;
    private static final int MIN_PANEL_H = 150; // панели всегда высокие

    // Чёрное стекло
    private static final int BG = 0xC9000000;       // почти непрозрачный чёрный
    private static final int SHINE = 0x30FFFFFF;    // блик по верхней кромке
    private static final int BORDER = 0x40FFFFFF;   // светлая тонкая рамка
    private static final int HEADER = 0x1CFFFFFF;   // полупрозрачная шапка
    private static final int ROW = 0x10FFFFFF;      // едва заметные строки
    private static final int ROW_HOVER = 0x30FFFFFF;
    private static final int ACCENT = 0xFF7C9CFF;   // синий акцент включённого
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

    // Все панели одной высоты — по самой наполненной категории
    private int computePanelH() {
        int max = MIN_PANEL_H;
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

    // init() вызывается при открытии меню и при изменении размера экрана.
    // Здесь создаём невидимые ванильные кнопки над каждой строкой модуля:
    // они обрабатывают тапы тем же механизмом, что и всё меню игры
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
                btn.setAlpha(0f); // кнопка полностью прозрачна, рисуем строки сами
                addRenderableWidget(btn);
                ry += ROW_H;
            }
            x += PANEL_W + GAP;
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        // Чёрная вуаль на весь экран поверх заблюренного фона игры
        graphics.fill(0, 0, this.width, this.height, 0x66000000);

        int x = firstPanelX();
        int y = panelsY();

        for (String cat : categories) {
            List<Module> mods = MyClient.moduleManager.getByCategory(cat);

            // Корпус панели: два прямоугольника со сдвигом = скруглённые углы
            graphics.fill(x + 1, y, x + PANEL_W - 1, y + panelH, BG);
            graphics.fill(x, y + 1, x + PANEL_W, y + panelH - 1, BG);

            // Рамка
            graphics.fill(x + 1, y, x + PANEL_W - 1, y + 1, BORDER);
            graphics.fill(x + 1, y + panelH - 1, x + PANEL_W - 1, y + panelH, BORDER);
            graphics.fill(x, y + 1, x + 1, y + panelH - 1, BORDER);
            graphics.fill(x + PANEL_W - 1, y + 1, x + PANEL_W, y + panelH - 1, BORDER);

            // Шапка + тонкий «стеклянный» блик под ней
            graphics.fill(x + 1, y + 1, x + PANEL_W - 1, y + HEADER_H, HEADER);
            graphics.fill(x + 2, y + HEADER_H, x + PANEL_W - 2, y + HEADER_H + 1, SHINE);

            Component title = Component.literal(cat);
            graphics.text(this.font, title,
                    x + (PANEL_W - this.font.width(title)) / 2, y + 5, TEXT);

            // Строки модулей
            int ry = y + HEADER_H + PAD;
            for (Module m : mods) {
                boolean hover = mouseX >= x + 2 && mouseX <= x + PANEL_W - 2
                        && mouseY >= ry && mouseY < ry + ROW_H;
                graphics.fill(x + 2, ry, x + PANEL_W - 2, ry + ROW_H - 1,
                        hover ? ROW_HOVER : ROW);

                if (m.isEnabled()) {
                    graphics.fill(x + 2, ry, x + 4, ry + ROW_H - 1, ACCENT);
                }

                graphics.text(this.font, Component.literal(m.getName()),
                        x + 7, ry + 4, m.isEnabled() ? ACCENT : TEXT);
                graphics.text(this.font, Component.literal("-"),
                        x + PANEL_W - 10, ry + 4, TEXT_DIM);
                ry += ROW_H;
            }

            x += PANEL_W + GAP;
        }

        super.extractRenderState(graphics, mouseX, mouseY, a);
    }

    // Сначала даём ванильным кнопкам обработать тап (основной путь на телефоне),
    // затем запасная ручная проверка, затем тап мимо панелей закрывает меню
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
                    return true; // клик по шапке — ничего не делаем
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
