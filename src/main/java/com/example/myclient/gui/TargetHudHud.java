package com.example.myclient.gui;

import com.example.myclient.MyClient;
import com.example.myclient.modules.impl.TargetHud;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.Map;

public final class TargetHudHud {

    private TargetHudHud() {
    }

    // Где в текстуре моба лежит мордочка: u, v, размер, размер текстуры
    private record Face(int u, int v, int size, int texW, int texH) {
    }

    private static final Map<String, Face> FACES = new HashMap<>();

    static {
        FACES.put("minecraft:sheep", new Face(6, 8, 6, 64, 32));
        FACES.put("minecraft:cow", new Face(6, 8, 6, 64, 32));
        FACES.put("minecraft:pig", new Face(0, 8, 8, 64, 32));
        FACES.put("minecraft:zombie", new Face(8, 8, 8, 64, 64));
        FACES.put("minecraft:skeleton", new Face(8, 8, 8, 64, 32));
        FACES.put("minecraft:chicken", new Face(2, 8, 4, 64, 32));
        FACES.put("minecraft:creeper", new Face(8, 8, 8, 64, 32));
        FACES.put("minecraft:villager", new Face(8, 8, 8, 64, 64));
    }

    private static final int PANEL = 0x99000000;   // матовое стекло
    private static final int BORDER = 0x50FFFFFF;  // светлая рамка
    private static final int TEXT = 0xFFF2F4FA;
    private static final int RADIUS = 4;

    public static void render(GuiGraphicsExtractor g) {
        TargetHud th = TargetHud.get();
        if (th == null || !th.isEnabled() || !th.hasFreshTarget()) {
            return;
        }
        LivingEntity e = th.getTarget();
        if (e == null) {
            return;
        }

        int w = 150;
        int h = 58;
        int x = (g.guiWidth() - w) / 2;
        int y = (int) (g.guiHeight() * 0.22f);

        // Стеклянная карточка: рамка снаружи, полупрозрачное стекло внутри
        rrect(g, x, y, w, h, BORDER);
        rrect(g, x + 1, y + 1, w - 2, h - 2, PANEL);

        // Мордочка
        int faceSlot = 34;
        int fx = x + 8;
        int fy = y + 7;
        rrect(g, fx, fy, faceSlot, faceSlot, 0x66000000);
        drawFace(g, e, fx, fy, faceSlot);

        // Имя и дистанция
        String name = e.getName().getString();
        g.text(Minecraft.getInstance().font, net.minecraft.network.chat.Component.literal(name),
                fx + faceSlot + 8, y + 10, TEXT);
        var player = Minecraft.getInstance().player;
        String dist = player == null ? "" : String.format("%.1fm", player.distanceTo(e));
        g.text(Minecraft.getInstance().font, net.minecraft.network.chat.Component.literal(dist),
                fx + faceSlot + 8, y + 26, 0xFFB9C2D8);

        // Полоска хп: зелёный -> жёлтый -> красный
        float frac = e.getMaxHealth() <= 0 ? 0 : e.getHealth() / e.getMaxHealth();
        frac = Math.max(0f, Math.min(1f, frac));
        int barX = x + 8;
        int barY = y + h - 12;
        int barW = w - 16;
        int barH = 6;
        rrect(g, barX, barY, barW, barH, 0x55FFFFFF);
        int fill = (int) ((barW - RADIUS) * frac);
        for (int i = 0; i < fill; i++) {
            float t = barW <= 0 ? 0 : (float) i / (barW - RADIUS);
            int color = hpColor(t);
            g.fill(barX + 2 + i, barY + 2, barX + 3 + i, barY + barH - 2, color);
        }
    }

    // Цвет полоски: 0 = красный, 0.5 = жёлтый, 1 = зелёный
    private static int hpColor(float t) {
        int r, grn;
        if (t < 0.5f) {
            r = 255;
            grn = (int) (220 * (t / 0.5f));
        } else {
            r = (int) (255 * (1 - (t - 0.5f) / 0.5f));
            grn = 220;
        }
        return 0xFF000000 | (r << 16) | (grn << 8);
    }

    private static void rrect(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
        g.fill(x + RADIUS, y, x + w - RADIUS, y + h, color);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, color);
        g.fill(x, y + RADIUS, x + w, y + h - RADIUS, color);
    }

    private static ResourceLocation textureOf(LivingEntity e, Minecraft mc) {
        if (e instanceof AbstractClientPlayer p) {
            return mc.getSkinManager().getSkin(p.getUUID()).texture();
        }
        try {
            EntityRenderer renderer = mc.getEntityRenderDispatcher().getRenderer(e);
            return renderer.getTextureLocation(e);
        } catch (Exception ex) {
            return null;
        }
    }

    private static void drawFace(GuiGraphicsExtractor g, LivingEntity e, int fx, int fy, int slot) {
        Minecraft mc = Minecraft.getInstance();
        ResourceLocation tex = textureOf(e, mc);
        if (tex == null) {
            return;
        }
        int u = 8;
        int v = 8;
        int size = 8;
        int texW = 64;
        int texH = 64;
        if (!(e instanceof AbstractClientPlayer)) {
            String id = BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString();
            Face f = FACES.get(id);
            if (f == null) {
                return; // для этого моба мордочку пока не знаем
            }
            u = f.u();
            v = f.v();
            size = f.size();
            texW = f.texW();
            texH = f.texH();
        }
        int off = (slot - size) / 2;
        g.blit(RenderType.gui(), tex, fx + off, fy + off, u, v, size, size, texW, texH);
    }
}
