package com.example.myclient.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.OptionsScreen;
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
// Ванильные кнопки удаляем и ставим свои невидимые: они кликабельны,
// а рисуем мы их рамки вручную, как в меню чита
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

    // Координаты наших кнопок — init() и рендер используют одни и те же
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

        addRenderableWidget(Button.builder(Component.empty(), b ->
                        mc.setScreen(new SelectWorldScreen(this)))
                .bounds(btnX, btnY0, BTN_W, BTN_H).build());
        addRenderableWidget(Button.builder(Component.empty(), b ->
                        mc.setScreen(new JoinMultiplayerScreen(this)))
                .bounds(btnX, btnY0 + step, BTN_W, BTN_H).build());
        addRenderableWidget(Button.builder(Component.empty(), b ->
                        mc.setScreen(new OptionsScreen(this, mc.options)))
                .bounds(btnX, btnY0 + step * 2, BTN_W, BTN_H).build());
        addRenderableWidget(Button.builder(Component.empty(), b ->
                        mc.stop())
                .bounds(btnX, btnY0 + step * 3, BTN_W, BTN_H).build());

        // делаем их прозрачными, как в меню чита
        for (var w : this.renderables) {
            if (w instanceof Button b) {
                b.setAlpha(0f);
            }
        }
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

    private static void rrect(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
        g.fill(x + RADIUS, y, x + w - RADIUS, y + h, color);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, color);
        g.fill(x, y + RADIUS, x + w, y + h - RADIUS, color);
    }
}
