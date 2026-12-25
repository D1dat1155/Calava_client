package com.example.myclient.gui;

import com.example.myclient.MyClient;
import com.example.myclient.modules.Module;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.List;

public class ClickGui extends Screen {

    private static final int PANEL_W = 250; // ширина панели
    private static final int ROW_H = 28;    // высота строки модуля

    private final long openTime = System.currentTimeMillis();

    public ClickGui() {
        super(Text.literal("Calava Client"));
    }

    private List<Module> modules() {
        return MyClient.moduleManager.getModules();
    }

    private float animProgress() {
        return Math.min(1f, (System.currentTimeMillis() - openTime) / 250f);
    }

    private static float easeOutCubic(float t) {
        return 1f - (float) Math.pow(1 - t, 3);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, this.width, this.height, 0x66000000);

        float eased = easeOutCubic(animProgress());
        int cx = this.width / 2;
        int cy = this.height / 2;
        // высота панели сама подстраивается под число модулей
        int panelH = 45 + modules().size() * ROW_H + 10;

        context.getMatrices().push();
        float scale = 0.85f + 0.15f * eased;
        context.getMatrices().translate(cx, cy, 0);
        context.getMatrices().scale(scale, scale, 1f);
        context.getMatrices().translate(-cx, -cy, 0);

        int x = cx - PANEL_W / 2;
        int y = cy - panelH / 2;

        context.fill(x, y, x + PANEL_W, y + panelH, 0xF0101015);
        context.fill(x, y, x + PANEL_W, y + 3, 0xFF8A5CFF);
        context.drawTextWithShadow(this.textRenderer, Text.literal("Calava Client"), x + 12, y + 10, 0xFFE6E6F0);
        context.drawTextWithShadow(this.textRenderer, Text.literal("Right Shift — закрыть"), x + 12, y + 24, 0xFF777788);

        int by = y + 45;
        for (Module m : modules()) {
            boolean hover = mouseX >= x && mouseX <= x + PANEL_W && mouseY >= by && mouseY < by + ROW_H - 4;
            context.fill(x + 8, by, x + PANEL_W - 8, by + ROW_H - 4, hover ? 0xFF1B1B26 : 0xFF14141D);

            if (m.isEnabled()) {
                context.fill(x + 8, by, x + 11, by + ROW_H - 4, 0xFF8A5CFF);
            }
            context.drawTextWithShadow(this.textRenderer, Text.literal(m.getName()),
                    x + 20, by + 8, m.isEnabled() ? 0xFFB79AFF : 0xFFBFBFCB);
            by += ROW_H;
        }

        context.getMatrices().pop();
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int x = this.width / 2 - PANEL_W / 2;
            int by = this.height / 2 - (45 + modules().size() * ROW_H + 10) / 2 + 45;
            for (Module m : modules()) {
                if (mouseX >= x + 8 && mouseX <= x + PANEL_W - 8 && mouseY >= by && mouseY < by + ROW_H - 4) {
                    m.toggle(); // клик реально переключает модуль
                    return true;
                }
                by += ROW_H;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            this.close();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
