package com.example.myclient.gui;

import com.example.myclient.modules.impl.Crosshair;
import net.minecraft.client.gui.GuiGraphicsExtractor;

// CS-прицел: белый, размером с ванильный (15 пикселей в размахе)
public final class CrosshairHud {

    private CrosshairHud() {
    }

    public static void render(GuiGraphicsExtractor g) {
        if (!Crosshair.isActive()) {
            return;
        }
        int cx = g.guiWidth() / 2;
        int cy = g.guiHeight() / 2;

        int gap = 3;    // пустота в центре
        int len = 8;    // длина линии — размах как у ванильного прицела
        int thick = 2;  // толщина линии

        drawCross(g, cx, cy, gap, len, thick, 0xFF000000, true);
        drawCross(g, cx, cy, gap, len, thick, 0xFFFFFFFF, false);
    }

    private static void drawCross(GuiGraphicsExtractor g, int cx, int cy,
                                  int gap, int len, int thick, int color, boolean outline) {
        int grow = outline ? 1 : 0;
        int halfT = thick / 2;
        int halfT2 = (thick + 1) / 2;

        // Верхняя и нижняя линии
        g.fill(cx - halfT - grow, cy - gap - len - grow,
                cx + halfT2 + grow, cy - gap + grow, color);
        g.fill(cx - halfT - grow, cy + gap - grow,
                cx + halfT2 + grow, cy + gap + len + grow, color);
        // Левая и правая линии
        g.fill(cx - gap - len - grow, cy - halfT - grow,
                cx - gap + grow, cy + halfT2 + grow, color);
        g.fill(cx + gap - grow, cy - halfT - grow,
                cx + gap + len + grow, cy + halfT2 + grow, color);
    }
}
