package com.example.myclient.modules.impl;

import com.example.myclient.MyClient;
import com.example.myclient.modules.Module;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

import java.lang.reflect.Field;

// TargetHud: показывает под прицелом имя сущности и полоску её здоровья.
public class TargetHud extends Module {

    public TargetHud() {
        super("Visuals", "TargetHud");
        HudRenderCallback.EVENT.register((gui, delta) -> render(gui));
    }

    public static TargetHud get() {
        return MyClient.mm == null ? null : MyClient.mm.get(TargetHud.class);
    }

    private void render(GuiGraphics gui) {
        TargetHud t = MyClient.mm == null ? null : MyClient.mm.get(TargetHud.class);
        if (t == null || !t.isEnabled()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) {
            return;
        }

        Object entity = pickEntity(mc);
        if (entity == null) {
            return;
        }

        String name = safeString(entity, "getName");
        if (name == null || name.isEmpty()) {
            name = safeString(entity, "getDisplayName");
        }
        if (name == null || name.isEmpty()) {
            return;
        }

        int cx = mc.getWindow().getGuiScaledWidth() / 2;
        int cy = mc.getWindow().getGuiScaledHeight() / 2;
        int x = cx + 12;
        int y = cy - 8;

        gui.fill(x - 2, y - 12, x + 92, y + 2, 0xE00D0D12);
        gui.drawString(mc.font, name, x, y - 10, 0xFFEDEDF2);

        float hp = safeFloat(entity, "getHealth");
        float max = safeFloat(entity, "getMaxHealth");
        if (max > 0 && hp >= 0) {
            float frac = Math.min(1.0f, hp / max);
            gui.fill(x, y, x + 90, y + 2, 0xFF2A2A32);
            gui.fill(x, y, x + (int) (90 * frac), y + 2, 0xFF7BFFB0);
        }
    }

    private static Object pickEntity(Minecraft mc) {
        try {
            for (Field f : mc.getClass().getDeclaredFields()) {
                String n = f.getName().toLowerCase();
                if (n.contains("crosshairpick") || n.contains("crosshairPick".toLowerCase())) {
                    f.setAccessible(true);
                    return f.get(mc);
                }
            }
            // запасной вариант: первое поле типа Entity
            for (Field f : mc.getClass().getDeclaredFields()) {
                if (f.getType().getSimpleName().equals("Entity")) {
                    f.setAccessible(true);
                    Object v = f.get(mc);
                    if (v != null) {
                        return v;
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static String safeString(Object o, String method) {
        try {
            return String.valueOf(o.getClass().getMethod(method).invoke(o));
        } catch (Throwable e) {
            return null;
        }
    }

    private static float safeFloat(Object o, String method) {
        try {
            Object v = o.getClass().getMethod(method).invoke(o);
            if (v instanceof Number n) {
                return n.floatValue();
            }
        } catch (Throwable ignored) {
        }
        return -1;
    }
}
