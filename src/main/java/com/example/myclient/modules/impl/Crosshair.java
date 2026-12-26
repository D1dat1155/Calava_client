package com.example.myclient.modules.impl;

import com.example.myclient.MyClient;
import com.example.myclient.modules.Module;
import net.fabricmc.fabric.api.client.rendering.v1.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

// Crosshair: свой прицел по центру экрана. Регистрация через
// HudElementRegistry — HudRenderCallback в 26.3 больше не существует.
public class Crosshair extends Module {

    private static final int COLOR = 0xFFE84BD7; // фирменный розовый CALAVA

    public Crosshair() {
        super("Visuals", "Crosshair", true);
        HudElementRegistry.attachElementBefore(
                VanillaHudElements.CHAT,
                ResourceLocation.fromNamespaceAndPath("calava", "crosshair"),
                (graphics, delta) -> render(graphics));
    }

    public static Crosshair get() {
        return MyClient.mm == null ? null : MyClient.mm.get(Crosshair.class);
    }

    public static boolean isActive() {
        Crosshair c = get();
        return c != null && c.isEnabled();
    }

    private void render(Object graphics) {
        if (!isActive()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || guiHidden(mc)) {
            return;
        }
        int cx = scaledSize(mc, true) / 2;
        int cy = scaledSize(mc, false) / 2;
        // перекрестие: горизонтальная и вертикальная полосы
        graphics.fill(cx - 5, cy, cx + 6, cy + 1, COLOR);
        graphics.fill(cx, cy - 5, cx + 1, cy + 6, COLOR);
    }

    // ---- отражение вместо переименованных API ----

    static boolean guiHidden(Minecraft mc) {
        try {
            Object opts = mc.options;
            for (Method m : opts.getClass().getMethods()) {
                if (m.getParameterCount() == 0 && m.getReturnType() == boolean.class
                        && m.getName().toLowerCase().contains("hidegui")) {
                    return (Boolean) m.invoke(opts);
                }
            }
            for (Field f : opts.getClass().getDeclaredFields()) {
                if (f.getType() == boolean.class
                        && f.getName().toLowerCase().contains("hidegui")) {
                    f.setAccessible(true);
                    return f.getBoolean(opts);
                }
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    static int scaledSize(Minecraft mc, boolean width) {
        try {
            Object win = null;
            for (Field f : mc.getClass().getDeclaredFields()) {
                if (f.getType().getSimpleName().contains("Window")) {
                    f.setAccessible(true);
                    win = f.get(mc);
                    break;
                }
            }
            if (win == null) {
                return 0;
            }
            String want = width ? "width" : "height";
            String forbid = width ? "height" : "width";
            for (Method m : win.getClass().getMethods()) {
                String n = m.getName().toLowerCase();
                if (m.getParameterCount() == 0 && m.getReturnType() == int.class
                        && n.contains(want) && !n.contains(forbid)) {
                    return (Integer) m.invoke(win);
                }
            }
        } catch (Throwable ignored) {
        }
        return 0;
    }
}
