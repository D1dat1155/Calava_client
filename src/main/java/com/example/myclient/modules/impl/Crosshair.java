package com.example.myclient.modules.impl;

import com.example.myclient.MyClient;
import com.example.myclient.modules.Module;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

// Crosshair: рисует свой прицел по центру экрана, пока включён.
public class Crosshair extends Module {

    private static final int COLOR = 0xFFE84BD7; // фирменный розовый CALAVA

    public Crosshair() {
        super("Visuals", "Crosshair", true);
        HudRenderCallback.EVENT.register((gui, delta) -> render(gui));
    }

    public static Crosshair get() {
        return MyClient.mm == null ? null : MyClient.mm.get(Crosshair.class);
    }

    private void render(GuiGraphics gui) {
        Crosshair c = MyClient.mm == null ? null : MyClient.mm.get(Crosshair.class);
        if (c == null || !c.isEnabled()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) {
            return;
        }
        int cx = mc.getWindow().getGuiScaledWidth() / 2;
        int cy = mc.getWindow().getGuiScaledHeight() / 2;
        // перекрестие: горизонтальная и вертикальная полосы
        gui.fill(cx - 5, cy, cx + 6, cy + 1, COLOR);
        gui.fill(cx, cy - 5, cx + 1, cy + 6, COLOR);
    }
}
