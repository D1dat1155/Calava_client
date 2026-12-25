package com.example.myclient.gui;

import com.example.myclient.MyClient;
import com.example.myclient.modules.Module;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.joml.Matrix3x2fStack;
import org.lwjgl.glfw.GLFW;

import java.util.List;

public class ClickGui extends Screen {

    private static final int PANEL_W = 250; // ширина панели
    private static final int ROW_H = 28;    // высота строки модуля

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

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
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

        // Тёмная полупрозрачная панель
        graphics.fill(x, y, x + PANEL_W, y + panelH, 0xF0101015);
        // Акцентная полоска сверху
        graphics.fill(x, y, x + PANEL_W, y + 3, 0xFF8A5CFF);
        // Заголовок и подсказка
        graphics.drawString(this.font, Component.literal("Calava Client"), x + 12, y + 10, 0xFFE6E6F0);
        graphics.drawString(this.font, Component.literal("Right Shift — закрыть"), x + 12, y + 24, 0xFF777788);

        // Строки модулей
        int by = y + 45;
        for (Module m : modules()) {
            boolean hover = mouseX >= x && mouseX <= x + PANEL_W && mouseY >= by && mouseY < by + ROW_H - 4;
            graphics.fill(x + 8, by, x + PANEL_W - 8, by + ROW_H - 4, hover ? 0xFF1B1B26 : 0xFF14141D);

            if (m.isEnabled()) {
                graphics.fill(x + 8, by, x + 11, by + ROW_H - 4, 0xFF8A5CFF);
            }
            graphics.drawString(this.font, Component.literal(m.getName()),
                    x + 20, by + 8, m.isEnabled() ? 0xFFB79AFF : 0xFFBFBFCB);
            by += ROW_H;
        }

        matrices.popMatrix();
        super.render(graphics, mouseX, mouseY, delta);
    }

    // Клик по строке модуля переключает его
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int x = this.width / 2 - PANEL_W / 2;
            int panelH = 45 + modules().size() * ROW_H + 10;
            int by = this.height / 2 - panelH / 2 + 45;
            for (Module m : modules()) {
                if (mouseX >= x + 8 && mouseX <= x + PANEL_W - 8 && mouseY >= by && mouseY < by + ROW_H - 4) {
                    m.toggle();
                    return true;
                }
                by += ROW_H;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    // Right Shift внутри открытого меню закрывает его
    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            this.close();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    // Меню не ставит игру на паузу
    @Override
    public boolean shouldPause() {
        return false;
    }
}
