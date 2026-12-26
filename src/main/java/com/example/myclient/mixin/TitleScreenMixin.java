package com.example.myclient.mixin;

import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.List;

import com.example.myclient.music.MusicScreen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Полное меню CALAVA: заменяет ванильный TitleScreen целиком.
// Чёрное стекло, свой заголовок, кнопки: Одиночная игра, Сетевая игра,
// Музыка, Выход. Рисование текста — через отражение, чтобы не зависеть
// от имени метода в этой версии игры.
@Mixin(TitleScreen.class)
public abstract class TitleScreenMixin {

    private static final int PANEL = 0xD2101014;
    private static final int ROW = 0x142A2A35;
    private static final int BORDER = 0x50FFFFFF;
    private static final int TEXT = 0xFFF2F4FA;
    private static final int MUTED = 0xFFB8BEC9;
    private static final int ACCENT = 0xFFE91E63;
    private static final int HOVER = 0x28E91E63;

    private final List<int[]> buttons = new ArrayList<>();
    private boolean drawn = false;

    // ---------- отрисовка ----------

    @Inject(method = "render", at = @At("HEAD"), cancellable = true, require = 0)
    private void calava$menu(GuiGraphicsExtractor g, int mx, int my, float delta,
                             CallbackInfo ci) {
        ci.cancel();
        Screen self = (Screen) (Object) this;
        drawn = true;
        buttons.clear();

        // фон: тёмная заливка + мягкая виньетка
        g.fill(0, 0, self.width, self.height, 0xFF0B0B0F);
        g.fillGradient(0, 0, self.width, self.height / 2, 0x66000000, 0x00000000);
        g.fillGradient(0, self.height / 2, self.width, self.height, 0x00000000, 0x66000000);

        // шапка-бренд
        String brand = "CALAVA";
        String sub = "client";
        int bx = self.width / 2 - textW(brand) / 2;
        text(g, brand, bx, 40, ACCENT);
        text(g, sub, self.width / 2 - textW(sub) / 2, 58, MUTED);

        // панель с кнопками
        int bw = 220, bh = 26, gap = 8;
        String[] labels = {"Одиночная игра", "Сетевая игра", "Музыка", "Выход"};
        int totalH = labels.length * bh + (labels.length - 1) * gap;
        int x = self.width / 2 - bw / 2;
        int y = self.height / 2 - totalH / 2 + 10;

        rrect(g, x - 12, y - 14, bw + 24, totalH + 28, BORDER);
        rrect(g, x - 11, y - 13, bw + 22, totalH + 26, PANEL);

        for (int i = 0; i < labels.length; i++) {
            boolean hover = mx >= x && mx <= x + bw && my >= y && my <= y + bh;
            rrect(g, x, y, bw, bh, BORDER);
            rrect(g, x + 1, y + 1, bw - 2, bh - 2, hover ? HOVER : ROW);
            String s = labels[i];
            int col = i == 2 ? ACCENT : (hover ? 0xFFFFFFFF : TEXT);
            text(g, s, x + (bw - textW(s)) / 2, y + 9, col);
            buttons.add(new int[]{x, y, bw, bh, i});
            y += bh + gap;
        }

        // низ: версия и подсказка
        String footer = "CALAVA client | модульное меню";
        text(g, footer, self.width / 2 - textW(footer) / 2, self.height - 24, MUTED);

        super.render(g, mx, my, delta);
    }

    // ---------- клики ----------

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true, require = 0)
    private void calava$click(double mx, double my, int button,
                              CallbackInfoReturnable<Boolean> cir) {
        if (!drawn || button != 0) {
            return;
        }
        for (int[] b : buttons) {
            if (mx >= b[0] && mx <= b[0] + b[2] && my >= b[1] && my <= b[1] + b[3]) {
                if (b[4] == 0) {
                    openScreen("net.minecraft.client.gui.screens.SelectWorldScreen");
                } else if (b[4] == 1) {
                    openScreen("net.minecraft.client.gui.screens.JoinMultiplayerScreen");
                } else if (b[4] == 2) {
                    Minecraft.getInstance().setScreen(
                            new MusicScreen((Screen) (Object) this));
                } else {
                    Minecraft.getInstance().stop();
                }
                cir.setReturnValue(true);
                return;
            }
        }
        // клики мимо кнопок не глушим — пусть ванильная логика живёт
    }

    // ---------- утилиты ----------

    private static void openScreen(String className) {
        try {
            Class<?> cls = Class.forName(className);
            Object parent = Minecraft.getInstance().screen;
            for (Constructor<?> c : cls.getDeclaredConstructors()) {
                if (c.getParameterCount() == 1
                        && c.getParameterTypes()[0].isInstance(parent)) {
                    c.setAccessible(true);
                    Minecraft.getInstance().setScreen((Screen) c.newInstance(parent));
                    return;
                }
            }
            System.out.println("CALAVA: не нашёл конструктор экрана " + className);
        } catch (Throwable t) {
            System.out.println("CALAVA: не удалось открыть " + className + ": " + t);
        }
    }

    private static void rrect(GuiGraphicsExtractor g, int x, int y, int w, int h,
                              int color) {
        g.fill(x + 2, y, x + w - 2, y + h, color);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, color);
        g.fill(x, y + 2, x + w, y + h - 2, color);
    }

    private static int textW(String s) {
        try {
            return ((net.minecraft.client.gui.Font) font()).width(s);
        } catch (Throwable t) {
            return s.length() * 6;
        }
    }

    private static void text(GuiGraphicsExtractor g, String s, int x, int y, int color) {
        Object font = font();
        try {
            for (java.lang.reflect.Method m : g.getClass().getMethods()) {
                if (m.getParameterCount() != 5) continue;
                String n = m.getName().toLowerCase();
                if (!(n.contains("drawstring") || n.contains("text"))) continue;
                if (!m.getParameterTypes()[0].isInstance(font)) continue;
                try {
                    if (m.getParameterTypes()[1] == String.class) {
                        m.invoke(g, font, s, x, y, color);
                    } else {
                        m.invoke(g, font, Component.literal(s), x, y, color);
                    }
                    return;
                } catch (Throwable ignored) {
                }
            }
        } catch (Throwable ignored) {
        }
    }
}
