package com.example.myclient.modules.impl;

import com.example.myclient.MyClient;
import com.example.myclient.modules.Module;
import net.fabricmc.fabric.api.client.rendering.v1.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

// TargetHud: имя цели под прицелом и полоска её здоровья.
public class TargetHud extends Module {

    private Object target;
    private long lastSeen;

    public TargetHud() {
        super("Visuals", "TargetHud");
        HudElementRegistry.attachElementBefore(
                VanillaHudElements.CHAT,
                ResourceLocation.fromNamespaceAndPath("calava", "target_hud"),
                (graphics, delta) -> render(graphics));
    }

    public static TargetHud get() {
        return MyClient.mm == null ? null : MyClient.mm.get(TargetHud.class);
    }

    public boolean hasFreshTarget() {
        return target != null
                && System.currentTimeMillis() - lastSeen < 1500;
    }

    public Object getTarget() {
        return target;
    }

    private void render(Object graphics) {
        TargetHud t = get();
        if (t == null || !t.isEnabled()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || Crosshair.guiHidden(mc)) {
            return;
        }

        Object entity = pickEntity(mc);
        if (entity != null) {
            t.target = entity;
            t.lastSeen = System.currentTimeMillis();
        }
        if (!t.hasFreshTarget()) {
            return;
        }

        String name = safeString(t.target, "getName");
        if (name == null || name.isEmpty()) {
            name = safeString(t.target, "getDisplayName");
        }
        if (name == null || name.isEmpty()) {
            return;
        }

        int cx = Crosshair.scaledSize(mc, true) / 2;
        int cy = Crosshair.scaledSize(mc, false) / 2;
        int x = cx + 12;
        int y = cy - 8;

        graphics.fill(x - 2, y - 12, x + 92, y + 2, 0xE00D0D12);
        drawText(graphics, x, y - 10, name, 0xFFEDEDF2);

        float hp = safeFloat(t.target, "getHealth");
        float max = safeFloat(t.target, "getMaxHealth");
        if (max > 0 && hp >= 0) {
            float frac = Math.min(1.0f, hp / max);
            graphics.fill(x, y, x + 90, y + 2, 0xFF2A2A32);
            graphics.fill(x, y, x + (int) (90 * frac), y + 2, 0xFF7BFFB0);
        }
    }

    private static Object pickEntity(Minecraft mc) {
        try {
            for (Field f : mc.getClass().getDeclaredFields()) {
                String n = f.getName().toLowerCase();
                if (n.contains("crosshairpick") || n.contains("crosshairpickentity")) {
                    f.setAccessible(true);
                    return f.get(mc);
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

    // Рисование текста через отражение: точное имя метода в 26.3
    // могло смениться, ищем drawString/drawText по форме аргументов.
    private static void drawText(Object graphics, int x, int y, String s, int color) {
        try {
            Minecraft mc = Minecraft.getInstance();
            Object font = null;
            try {
                for (Field f : mc.getClass().getDeclaredFields()) {
                    if (f.getType().getSimpleName().equals("Font")) {
                        f.setAccessible(true);
                        font = f.get(mc);
                        break;
                    }
                }
            } catch (Throwable ignored) {
            }
            for (Method m : graphics.getClass().getMethods()) {
                String n = m.getName().toLowerCase();
                if (!(n.contains("drawstring") || n.contains("drawtext") || n.contains("text"))) {
                    continue;
                }
                Class<?>[] p = m.getParameterTypes();
                if (p.length >= 4 && p.length <= 5
                        && String.class.isAssignableFrom(p[1])
                        && p[2] == int.class && p[3] == int.class
                        && (p[0] == Object.class || font != null)) {
                    if (p.length == 4) {
                        m.invoke(graphics, font, s, x, y);
                    } else {
                        m.invoke(graphics, font, s, x, y, color);
                    }
                    return;
                }
            }
        } catch (Throwable ignored) {
        }
    }
}
