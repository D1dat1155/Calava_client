package com.example.myclient.gui;

import com.example.myclient.MyClient;
import com.example.myclient.modules.Module;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.List;

public class ClickGui extends Screen {

    private static final int PANEL_W = 110;  // ширина панели категории
    private static final int GAP = 6;        // зазор между панелями
    private static final int HEADER_H = 14;  // высота шапки
    private static final int ROW_H = 13;     // высота строки модуля
    private static final int PAD = 4;

    private static final int BG = 0xE6111A2C;      // тёмно-синее стекло
    private static final int BORDER = 0xFF2C3A5C;  // тонкая рамка
    private static final int HEADER = 0xFF1A2440;
    private static final int ROW = 0xFF161F38;
    private static final int ROW_HOVER = 0xFF1F2C4C;
    private static final int ACCENT = 0xFF5C7CFF;  // синий акцент
    private static final int TEXT = 0xFFF2F4FA;
    private static final int TEXT_DIM = 0xFF8A93A8;

    private final long openTime = System.currentTimeMillis();
    private final List<String> categories = MyClient.moduleManager.getCategories();

    // Сдвиг панелей анимацией — один и тот же для отрисовки и кликов
    private int animOffset;

    public ClickGui() {
        super(Component.literal("Calava Client"));
    }

    private float animProgress() {
        return Math.min(1f, (System.currentTimeMillis() - openTime) / 250f);
    }

    private static float easeOutCubic(float t) {
        return 1f - (float) Math.pow(1 - t, 3);
    }

    private int panelsTotalWidth() {
        return categories.size() * PANEL_W + (categories.size() - 1) * GAP;
    }

    private int maxPanelHeight() {
        int max = HEADER_H + PAD * 2;
        for (String c : categories) {
            max = Math.max(max, HEADER_H + PAD * 2
                    + MyClient.moduleManager.getByCategory(c).size() * ROW_H);
        }
        return max;
    }

    private int firstPanelX() {
        return (this.width - panelsTotalWidth()) / 2;
    }

    private int panelsY() {
        return (this.height - maxPanelHeight()) / 2 + animOffset;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        graphics.fill(0, 0, this.width, this.height, 0x66000000);

        float eased = easeOutCubic(animProgress());
        animOffset = (int) ((1f - eased) * 24f);

        int x = firstPanelX();
        int y = panelsY();

        for (String cat : categories) {
            List<Module> mods = MyClient.moduleManager.getByCategory(cat);
            int h = HEADER_H + PAD * 2 + mods.size() * ROW_H;

            // Корпус: два прямоугольника со сдвигом дают «скруглённые» углы
            graphics.fill(x + 1, y, x + PANEL_W - 1, y + h, BG);
            graphics.fill(x, y + 1, x + PANEL_W, y + h - 1, BG);

            // Тонкая рамка
            graphics.fill(x + 1, y, x + PANEL_W - 1, y + 1, BORDER);
            graphics.fill(x + 1, y + h - 1, x + PANEL_W - 1, y + h, BORDER);
            graphics.fill(x, y + 1, x + 1, y + h - 1, BORDER);
            graphics.fill(x + PANEL_W - 1, y + 1, x + PANEL_W, y + h - 1, BORDER);

            // Шапка с названием категории по центру
            graphics.fill(x + 1, y + 1, x + PANEL_W - 1, y + HEADER_H, HEADER);
            Component title = Component.literal(cat);
            graphics.text(this.font, title,
                    x + (PANEL_W - this.font.width(title)) / 2, y + 4, TEXT);

            // Строки модулей
            int ry = y + HEADER_H + PAD;
            for (Module m : mods) {
                boolean hover = mouseX >= x + 2 && mouseX <= x + PANEL_W - 2
                        && mouseY >= ry && mouseY < ry + ROW_H;
                graphics.fill(x + 2, ry, x + PANEL_W - 2, ry + ROW_H - 1,
                        hover ? ROW_HOVER : ROW);

                // Синяя полоска слева у включённого модуля — как на референсе
                if (m.isEnabled()) {
                    graphics.fill(x + 2, ry, x + 4, ry + ROW_H - 1, ACCENT);
                }

                graphics.text(this.font, Component.literal(m.getName()),
                        x + 7, ry + 3, m.isEnabled() ? ACCENT : TEXT);
                graphics.text(this.font, Component.literal("-"),
                        x + PANEL_W - 10, ry + 3, TEXT_DIM);
                ry += ROW_H;
            }

            x += PANEL_W + GAP;
        }

        super.extractRenderState(graphics, mouseX, mouseY, a);
    }

    // Геометрия та же, что при отрисовке, — тапы попадают точно
    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        if (click.button() == 0) {
            int mx = (int) click.x();
            int my = (int) click.y();
            int x = firstPanelX();
            int y = panelsY();

            for (String cat : categories) {
                List<Module> mods = MyClient.moduleManager.getByCategory(cat);
                int h = HEADER_H + PAD * 2 + mods.size() * ROW_H;
                boolean insidePanel = mx >= x && mx <= x + PANEL_W
                        && my >= y && my <= y + h;

                if (insidePanel) {
                    int ry = y + HEADER_H + PAD;
                    for (Module m : mods) {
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

            // Тап мимо панелей закрывает меню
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
