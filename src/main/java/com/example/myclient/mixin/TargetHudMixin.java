package com.example.myclient.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Гибридный HUD: вотермарк (CALAVA + FPS + координаты) и Target HUD.
// Цель — класс net.minecraft.client.gui.Hud: его имя видно из
// конструктора класса Gui в последнем краш-логе. Рисование пока
// отключено: точную сигнатуру возьмём из дампа Hud в latest.log.
@Pseudo
@Mixin(targets = "net.minecraft.client.gui.Hud")
public abstract class TargetHudMixin {

    @Inject(method = {"extractRenderState", "render"}, at = @At("TAIL"), require = 0)
    private static void calava$hud(CallbackInfo ci) {
        // заглушка до уточнения сигнатуры — включим следующим коммитом
    }
}
