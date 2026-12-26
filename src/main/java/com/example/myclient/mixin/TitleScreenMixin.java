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
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Свой титульный экран: фото на весь экран, поверх — стеклянные кнопки.
// Ванильные кнопки убираем и ставим свои невидимые: они кликабельны,
// а рисуем мы их рамки вручную, как в меню чита.
// Открытие экранов делаем через поиск метода по именам-кандидатам,
// чтобы не зависеть от точного имени в этой версии игры.
@Mixin(TitleScreen.class)
public abstract class TitleScreenMixin extends Screen {

    private static final Identifier BG_TEX = Identifier.fromNamespaceAndPath(
            "myclient", "textures/gui/menu_bg.png");

    private static final int BTN_W = 200;
    private static final int BTN_H = 24;
    private static final int RADIUS = 3;

    private static final int PANEL = 0x99000000;
    private static final int BORDER = 0x50FFFFFF;
    private static final int TEXT = 0xFFF2F4FA;

    private Button btnSolo, btnMulti, btnOptions, btnQuit;
    private int btnX, btnY0;

    protected TitleScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void calava$customButtons(CallbackInfo ci) {
        this.clearWidgets(); // убираем ванильные кнопки титульника

        Minecraft mc = Minecraft.getInstance();
        btnX = (this.width - BTN_W) / 2;
        btnY0 = this.height / 2 - 40;
        int step = BTN_H + 6;

        btnSolo = Button.builder(Component.empty(), b ->
                        open(new SelectWorldScreen(this)))
                .bounds(btnX, btnY0, BTN_W, BTN_H).build();
        btnMulti = Button.builder(Component.empty(), b ->
                        open(new JoinMultiplayerScreen(this)))
                .bounds(btnX, btnY0 + step, BTN_W, BTN_H).build();
        btnOptions = Button.builder(Component.empty(), b ->
                        openOptions())
                .bounds(btnX, btnY0 + step * 2, BTN_W, BTN_H).build();
        btnQuit = Button.builder(Component.empty(), b ->
                        quit())
                .bounds(btnX, btnY0 + step * 3, BTN_W, BTN_H).build();

        addRenderableWidget(btnSolo);
        addRenderableWidget(btnMulti);
        addRenderableWidget(btnOptions);
        addRenderableWidget(btnQuit);

        // делаем их прозрачными, как в меню чита
        btnSolo.setAlpha(0f);
        btnMulti.setAlpha(0f);
        btnOptions.setAlpha(0f);
        btnQuit.setAlpha(0f);
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void calava$customTitle(GuiGraphicsExtractor g,
                                    int mouseX, int mouseY, float a, CallbackInfo ci) {
        ci.cancel(); // отменяем ванильную отрисовку титульника целиком

        // Фото на весь экран + лёгкое затемнение для читаемости
        g.fill(0, 0, this.width, this.height, 0xFF000000);
        g.blit(BG_TEX, 0, 0, 0, 0, this.width, this.height,
                this.width, this.height);
        g.fill(0, 0, this.width, this.height, 0x33000000);

        // Заголовок
        Component title = Component.literal("Calava Client");
        g.text(this.font, title,
                (this.width - this.font.width(title)) / 2, 30, 0xFFF2F4FA);

        // Рамки кнопок — на местах невидимых ванильных
        String[] labels = {"Одиночная игра", "Сетевая игра", "Настройки", "Выйти из игры"};
        int step = BTN_H + 6;
        for (int i = 0; i < labels.length; i++) {
            int x = btnX, y = btnY0 + step * i;
            rrect(g, x, y, BTN_W, BTN_H, BORDER);
            rrect(g, x + 1, y + 1, BTN_W - 2, BTN_H - 2, PANEL);
            Component c = Component.literal(labels[i]);
            boolean hover = mouseX >= x && mouseX <= x + BTN_W
                    && mouseY >= y && mouseY <= y + BTN_H;
            g.text(this.font, c,
                    x + (BTN_W - this.font.width(c)) / 2, y + 8,
                    hover ? 0xFFFFFFFF : TEXT);
        }

        // Версия внизу слева, как в ванилле
        g.text(this.font, Component.literal("Minecraft 26.3"),
                4, this.height - 14, 0xFFFFFFFF);
    }

    // Ищет метод открытия экрана среди известных имён и открывает переданный экран
    private static void open(Object screen) {
        try {
            for (Method m : Minecraft.class.getMethods()) {
                String n = m.getName();
                if ((n.equals("setScreen") || n.equals("openScreen") || n.equals("showScreen"))
                        && m.getParameterCount() == 1
                        && m.getParameterTypes()[0].isInstance(screen)) {
                    m.invoke(Minecraft.getInstance(), screen);
                    return;
                }
            }
        } catch (Throwable ignored) {
        }
    }

    // Экран настроек: имя класса может отличаться, поэтому ищем по двум вариантам
    private static void openOptions() {
        Class<?> cls = null;
        String[] candidates = {
                "net.minecraft.client.gui.screens.OptionsScreen",
                "net.minecraft.client.gui.screens.options.OptionsScreen"
        };
        for (String cn : candidates) {
            try {
                cls = Class.forName(cn);
                break;
            } catch (Throwable ignored) {
            }
        }
        if (cls == null) return;
        try {
            for (Constructor<?> c : cls.getConstructors()) {
                Class<?>[] p = c.getParameterTypes();
                if (p.length == 2 && p[0] == Screen.class) {
                    open(c.newInstance((Screen) (Object) null, new Object[]{null}));
                    return;
                }
            }
            open(cls.getConstructor(Screen.class).newInstance((Screen) (Object) null));
        } catch (Throwable ignored) {
        }
    }

    // Выход: ищем метод завершения по известным именам, крайний случай — принудительное закрытие
    private static void quit() {
        try {
            for (Method m : Minecraft.class.getMethods()) {
                String n = m.getName();
                if (m.getParameterCount() == 0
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
