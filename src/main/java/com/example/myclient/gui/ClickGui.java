package com.example.myclient.gui;

import com.example.myclient.MyClient;
import com.example.myclient.modules.Module;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.joml.Matrix3x2fStack;

import java.util.List;

public class ClickGui extends Screen {

    private static final int PANEL_W = 250; // ширина панели
    private static final int ROW_H = 28;    // высота строки модуля

    // Right Shift: числовой код вместо удалённых GLFW-констант
    private static final int KEY_RIGHT_SHIFT = 344;

    private final long openTime = System.currentTimeMillis();

    public ClickGui() {
        super(Component.literal("Calava Client"));
    }

    private List<Module> modules() {
        return MyClient.moduleManager.getModules();
    }

    // Прогресс анимации появления: 0..1 за 250 мс
    private float animProgress() {
        return Math.min(1f, (System.currentTimeMillis() - openTime) / 250f);
    }

    // Плавное замедление в конце — так анимация выглядит «дорогой»
    private static float easeOutCubic(float t) {
        return 1f - (float) Math.pow(1 - t, 3);
    }

    // В 26.3 экраны не «рисуют», а отдают состояние рендера:
    // render → extractRenderState, GuiGraphics → GuiGraphicsExtractor
    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        // Полупрозрачная затемняющая «вуаль» на весь экран
        graphics.fill(0, 0, this.width, this.height, 0x66000000);

        float eased = easeOutCubic(animProgress());
        int cx = this.width / 2;
        int cy = this.height / 2;
        // Высота панели сама подстраивается под число модулей
        int panelH = 45 + modules().size() * ROW_H + 10;

        Matrix3x2fStack matrices = graphics.pose();
        matrices.pushMatrix();
        // Масштаб панели: от 0.85 до 1.0, вокруг центра экрана
        float scale = 0.85f + 0.15f * eased;
        matrices.translate(cx, cy);
        matrices.scale(scale, scale);
        matrices.translate(-cx, -cy);

        int x = cx - PANEL_W / 2;
        int y = cy - panelH / 2;

        // Тёмная полупрозрачная панель и акцентная полоска сверху
        graphics.fill(x, y, x + PANEL_W, y + panelH, 0xF0101015);
        graphics.fill(x, y, x + PANEL_W, y + 3, 0xFF8A5CFF);

        // Цвет задаётся через withColor на самом тексте — 4 аргумента у drawString
        graphics.drawString(this.font,
                Component.literal("Calava Client").withColor(0xFFE6E6F0), x + 12, y + 10);
        graphics.drawString(this.font,
                Component.literal("Right Shift — закрыть").withColor(0xFF777788), x + 12, y + 24);

        // Строки модулей
        int by = y + 45;
        for (Module m : modules()) {
            boolean hover = mouseX >= x && mouseX <= x + PANEL_W && mouseY >= by && mouseY < by + ROW_H - 4;
            graphics.fill(x + 8, by, x + PANEL_W - 8, by + ROW_H - 4, hover ? 0xFF1B1B26 : 0xFF14141D);

            if (m.isEnabled()) {
                graphics.fill(x + 8, by, x + 11, by + ROW_H - 4, 0xFF8A5CFF);
            }
            graphics.drawString(this.font,
                    Component.literal(m.getName()).withColor(m.isEnabled() ? 0xFFB79AFF : 0xFFBFBFCB),
                    x + 20, by + 8);
            by += ROW_H;
        }

        matrices.popMatrix();
        super.extractRenderState(graphics, mouseX, mouseY, a);
    }

    // Мышь приходит объектом-событием + флаг двойного клика (проверено компилятором)
    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        if (click.button() == 0) { // левая кнопка
            int x = this.width / 2 - PANEL_W / 2;
            int panelH = 45 + modules().size() * ROW_H + 10;
            int by = this.height / 2 - panelH / 2 + 45;
            for (Module m : modules()) {
                if (click.x() >= x + 8 && click.x() <= x + PANEL_W - 8
                        && click.y() >= by && click.y() < by + ROW_H - 4) {
                    m.toggle();
                    return true;
                }
                by += ROW_H;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    // Клавиатура тоже объектом-событием (проверено компилятором)
    @Override
    public boolean keyPressed(KeyEvent input) {
        if (input.key() == KEY_RIGHT_SHIFT) {
            this.onClose();
            return true;
        }
        return super.keyPressed(input);
    }

    // Меню не ставит игру на паузу
    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
