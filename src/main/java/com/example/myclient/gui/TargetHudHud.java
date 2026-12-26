package com.example.myclient.gui;

import com.example.myclient.modules.impl.TargetHud;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;

// Карточка цели: матовое стекло со скруглениями, пиксельная мордочка,
// имя, дистанция и полоска хп с градиентом. Мордочки рисуются кодом —
// без текстур, поэтому компилируются на любой версии игры
public final class TargetHudHud {

    private TargetHudHud() {
    }

    private static final int PANEL = 0x99000000;   // матовое стекло
    private static final int BORDER = 0x50FFFFFF;  // светлая рамка
    private static final int TEXT = 0xFFF2F4FA;
    private static final int TEXT_DIM = 0xFFB9C2D8;
    private static final int RADIUS = 4;

    // Пиксельные мордочки 8x8: каждая строка — 8 символов, буква = цвет
    private static final Map<String, String[]> FACES = new HashMap<>();
    private static final Map<Character, Integer> PAL = new HashMap<>();

    static {
        PAL.put('W', 0xFFECECEC); // белая шерсть
        PAL.put('F', 0xFFEAD9B0); // светлое лицо
        PAL.put('P', 0xFFEFA0A8); // розовая свинья
        PAL.put('Z', 0xFF4E7A3A); // зомби
        PAL.put('S', 0xFFC9C9C9); // кость скелета
        PAL.put('K', 0xFFB58C6B); // кожа жителя/игрока
        PAL.put('H', 0xFF4A2F1E); // волосы
        PAL.put('E', 0xFF14141C); // глаза
        PAL.put('N', 0xFFE58BA5); // розовый нос
        PAL.put('D', 0xFF1E2410); // тёмные детали лица
        PAL.put('B', 0xFFE8912B); // клюв
        PAL.put('G', 0xFF4CA24C); // зелёный
        PAL.put('X', 0xFF5C6470); // заглушка

        FACES.put("minecraft:sheep", new String[]{
                "WWWWWWWW", "WWWWWWWW", "WWFFFFWW", "WFEFFEFW",
                "WFFFFFFW", "WWFNNFWW", "WWFNNFWW", "WWWWWWWW"});
        FACES.put("minecraft:cow", new String[]{
                "WWWWWWWW", "WBWWWWBW", "WWWWWWWW", "WWFFFFWW",
                "WFEFFEFW", "WFFFFFFW", "WWFNNFWW", "WWWWWWWW"});
        FACES.put("minecraft:pig", new String[]{
                "PPPPPPPP", "PPPPPPPP", "PPPPPPPP", "PPEPPEPP",
                "PPPPPPPP", "PPNNNNPP", "PPNNNNPP", "PPPPPPPP"});
        FACES.put("minecraft:zombie", new String[]{
                "ZZZZZZZZ", "ZZZZZZZZ", "ZZFFFFZZ", "ZFEFFEFE",
                "ZZFFFFZZ", "ZZFDDFZZ", "ZZFFFFZZ", "ZZZZZZZZ"});
        FACES.put("minecraft:skeleton", new String[]{
                "SSSSSSSS", "SSSSSSSS", "SSSSSSSS", "SSESSSES",
                "SSSSSSSS", "SSSDDSSS", "SSSSSSSS", "SSSSSSSS"});
        FACES.put("minecraft:chicken", new String[]{
                "WWWWWWWW", "WWWWWWWW", "WWWWWWWW", "WEWWWWWE",
                "WWWWWWWW", "WWBBBBWW", "WWWWWWWW", "WWWWWWWW"});
        FACES.put("minecraft:creeper", new String[]{
                "GGGGGGGG", "GGGGGGGG", "GDGGGGDG", "GDGGGGDG",
                "GGGDDGGG", "GGDDDDGG", "GGDDDDGG", "GGDGGDGG"});
        FACES.put("minecraft:villager", new String[]{
                "KKKKKKKK", "KKKKKKKK", "KEKKKKEK", "KKNNNNKK",
                "KKNNNNKK", "KKKKKKKK", "KKKKKKKK", "KKKKKKKK"});
        // Для игроков — стилизованный человечек
        FACES.put("player", new String[]{
                "HHHHHHHH", "HHHHHHHH", "KKKKKKKK", "KEKKKKEK",
                "KKKKKKKK", "KKKDDKKK", "KKKKKKKK", "KKKKKKKK"});
        // Заглушка для незнакомых мобов
        FACES.put("unknown", new String[]{
                "XXXXXXXX", "XXXXXXXX", "XEXXXXEX", "XXXXXXXX",
                "XXXXXXXX", "XXXXXXXX", "XXXXXXXX", "XXXXXXXX"});
    }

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
        int slot = 34;
        int fx = x + 8;
        int fy = y + 7;
        rrect(g, fx, fy, slot, slot, 0x66000000);
        drawFace(g, e, fx, fy, slot);

        // Имя и дистанция
        Minecraft mc = Minecraft.getInstance();
        g.text(mc.font, Component.literal(e.getName().getString()),
                fx + slot + 8, y + 10, TEXT);
        String dist = mc.player == null ? ""
                : String.format("%.1fm", mc.player.distanceTo(e));
        g.text(mc.font, Component.literal(dist), fx + slot + 8, y + 26, TEXT_DIM);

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
            g.fill(barX + 2 + i, barY + 2, barX + 3 + i, barY + barH - 2, hpColor(t));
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

    private static void drawFace(GuiGraphicsExtractor g, LivingEntity e,
                                 int fx, int fy, int slot) {
        String[] art;
        if (e instanceof Player) {
            art = FACES.get("player");
        } else {
            String id = BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString();
            art = FACES.get(id);
            if (art == null) {
                art = FACES.get("unknown");
            }
        }
        if (art == null) {
            return;
        }
        int cell = slot / 8;
        for (int row = 0; row < 8; row++) {
            String line = art[row];
            for (int col = 0; col < 8; col++) {
                int color = PAL.getOrDefault(line.charAt(col), 0xFF5C6470);
                g.fill(fx + col * cell, fy + row * cell,
                        fx + (col + 1) * cell, fy + (row + 1) * cell, color);
            }
        }
    }
}
