package com.example.myclient.mixin;

import com.example.myclient.gui.TargetHudHud;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ChatScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Рисуем Target HUD поверх чата. Вмешиваемся в отрисовку всех экранов,
// но срабатываем только когда открыт именно чат. Если метод экранов
// в 26.3 переименуют — require = 0 не даст игре упасть
@Mixin(net.minecraft.client.gui.screens.Screen.class)
public abstract class ScreenMixin {

    @Inject(method = "extractRenderState", at = @At("TAIL"), require = 0)
    private void calava$targetHudOverChat(GuiGraphicsExtractor graphics,
                                          int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if ((Object) this instanceof ChatScreen) {
            TargetHudHud.render(graphics);
        }
    }
}
