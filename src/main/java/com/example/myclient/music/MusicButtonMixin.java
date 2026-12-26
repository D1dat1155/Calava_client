package com.example.myclient.mixin;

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

// Кнопка "Музыка" на главном меню: рисуется и обрабатывается вручную,
// без ванильных виджетов, поэтому не ломается о версии.
@Mixin(TitleScreen.class)
public abstract class MusicButtonMixin {

    @Inject(method = "render", at = @At("TAIL"), require = 0)
    private void calava$musicDraw(GuiGraphicsExtractor g, int mouseX, int mouseY,
                                  float delta, CallbackInfo ci) {
        Screen self = (Screen) (Object) this;
        int x = self.width / 2 - 100, y = self.height - 30, w = 200, h = 20;
        g.fill(x + 2, y, x + w - 2, y + h, 0x50FFFFFF);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xD2101014);
        g.fill(x, y + 2, x + w, y + h - 2, 0xD2101014);
        String label = "Музыка";
        text(g, label, x + (w - width(label)) / 2, y + 6, 0xFFF2F4FA);
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true, require = 0)
    private void calava$musicClick(double mx, double my, int button,
                                   CallbackInfoReturnable<Boolean> cir) {
        Screen self = (Screen) (Object) this;
        int x = self.width / 2 - 100, y = self.height - 30;
        if (button == 0 && mx >= x && mx <= x + 200 && my >= y && my <= y + 20) {
            Minecraft.getInstance().setScreen(new MusicScreen(self));
            cir.setReturnValue(true);
        }
    }

    private static Object font() {
        return Minecraft.getInstance().font;
    }

    private static int width(String s) {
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
