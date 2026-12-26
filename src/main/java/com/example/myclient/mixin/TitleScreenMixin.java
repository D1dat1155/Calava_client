package com.example.myclient.mixin;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Свой титульный экран: чёрный фон с мягкой подсветкой, поверх — стеклянные кнопки.
// Ванильные кнопки убираем и ставим свои невидимые: они кликабельны,
// а рисуем мы их рамки вручную, как в меню чита.
// Открытие экранов ищем по типу параметра, а не по имени метода:
// в этой версии игры имена отличаются, но сам механизм один.
@Mixin(TitleScreen.class)
public abstract class TitleScreenMixin extends Screen {

    private static final int BTN_W = 200;
    private static final int BTN_H = 24;
    private static final int RADIUS = 3;

    private static final int PANEL = 0x99000000;
    private static final int PANEL_HOVER = 0xB0202020;
    private static final int BORDER = 0x50FFFFFF;
    private static final int TEXT = 0xFFF2F4FA;

    private int btnX, btnY0;

    protected TitleScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void calava$customButtons(CallbackInfo ci) {
        this.clearWidgets(); // убираем ванильные кнопки титульника

        btnX = (this.width - BTN_W) / 2;
        btnY0 = this.height / 2 - 40;
        int step = BTN_H + 6;

        addRenderableWidget(Button.builder(Component.empty(), b ->
                        open(new SelectWorldScreen(this)))
                .bounds(btnX, btnY0, BTN_W, BTN_H).build());
        addRenderableWidget(Button.builder(Component.empty(), b ->
                        open(new JoinMultiplayerScreen(this)))
                .bounds(btnX, btnY0 + step, BTN_W, BTN_H).build());
        addRenderableWidget(Button.builder(Component.empty(), b ->
                        openOptions())
                .bounds(btnX, btnY0 + step * 2, BTN_W, BTN_H).build());
        addRenderableWidget(Button.builder(Component.empty(), b ->
                        quit())
                .bounds(btnX, btnY0 + step * 3, BTN_W, BTN_H).build());

        // делаем их прозрачными, как в меню чита
        for (var w : this.children()) {
            if (w instanceof Button b) {
                b.setAlpha(0f);
            }
        }
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void calava$customTitle(GuiGraphicsExtractor g,
                                    int mouseX, int mouseY, float a, CallbackInfo ci) {
        ci.cancel(); // отменяем ванильную отрисовку титульника целиком

        // Чёрный фон + мягкая светлая подсветка сверху по центру
        g.fill(0, 0, this.width, this.height, 0xFF050505);
        for (int i = 0; i < 10; i++) {
            int glowH = 90 - i * 9;
            if (glowH <= 0) break;
            g.fill(this.width / 2 - 110 - i * 14, 0,
                    this.width / 2 + 110 + i * 14, glowH,
                    0x06000000 | (0x18 - i) << 4 & 0xFF);
        }

        // Заголовок
        Component title = Component.literal("Calava Client");
        g.text(this.font, title,
                (this.width - this.font.width(title)) / 2, 30, 0xFFF2F4FA);

        // Рамки кнопок — на местах невидимых ванильных
        String[] labels = {"Одиночная игра", "Сетевая игра", "Настройки", "Выйти из игры"};
        int step = BTN_H + 6;
        for (int i = 0; i < labels.length; i++) {
            int x = btnX, y = btnY0 + step * i;
            boolean hover = mouseX >= x && mouseX <= x + BTN_W
                    && mouseY >= y && mouseY <= y + BTN_H;
            rrect(g, x, y, BTN_W, BTN_H, BORDER);
            rrect(g, x + 1, y + 1, BTN_W - 2, BTN_H - 2,
                    hover ? PANEL_HOVER : PANEL);
            Component c = Component.literal(labels[i]);
            g.text(this.font, c,
                    x + (BTN_W - this.font.width(c)) / 2, y + 8,
                    hover ? 0xFFFFFFFF : TEXT);
        }

        // Версия внизу слева, как в ванилле
        g.text(this.font, Component.literal("Minecraft 26.3"),
                4, this.height - 14, 0xFFFFFFFF);
    }

    // Ищем ЛЮБОЙ публичный метод игры, который принимает наш экран:
    // сначала среди методов с «creen» в имени, потом среди всех.
    private static void open(Object screen) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || screen == null) return;
        try {
            for (Method m : mc.getClass().getMethods()) {
                if (m.getParameterCount() == 1
                        && m.getParameterTypes()[0].isInstance(screen)
                        && m.getReturnType() == void.class) {
                    m.invoke(mc, screen);
                    return;
                }
            }
        } catch (Throwable ignored) {
        }
    }

    // Экран настроек: пробуем несколько известных имён класса
    private static void openOptions() {
        String[] names = {
                "net.minecraft.client.gui.screens.OptionsScreen",
                "net.minecraft.client.gui.screens.options.OptionsScreen",
                "net.minecraft.client.gui.screens.Options",
                "net.minecraft.client.gui.screens.settings.OptionsScreen"
        };
        for (String cn : names) {
            try {
                Class<?> cls = Class.forName(cn);
                Constructor<?>[] ctors = cls.getConstructors();
                // сначала конструктор (Screen, ...), потом (Screen)
                for (Constructor<?> c : ctors) {
                    Class<?>[] p = c.getParameterTypes();
                    if (p.length >= 1 && p[0] == Screen.class) {
                        Object[] args = new Object[p.length];
                        for (int i = 1; i < p.length; i++) {
                            args[i] = p[i].isPrimitive() ? 0 : null;
                        }
                        open(c.newInstance(args));
                        return;
                    }
                }
            } catch (Throwable ignored) {
            }
        }
    }

    // Выход: ищем метод завершения по известным именам, крайний случай — принудительное закрытие
    private static void quit() {
        try {
            for (Method m : Minecraft.class.getMethods()) {
                String n = m.getName();
                if (m.getParameterCount() == 0
                        && m.getReturnType() == void.class
                        && (n.equals("stop") || n.equals("close")
                        || n.equals("quit") || n.equals("shutdown"))) {
                    m.invoke(Minecraft.getInstance());
                    return;
                }
            }
        } catch (Throwable ignored) {
        }
        System.exit(0);
    }

    private static void rrect(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
        g.fill(x + RADIUS, y, x + w - RADIUS, y + h, color);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, color);
        g.fill(x, y + RADIUS, x + w, y + h - RADIUS, color);
    }
}
