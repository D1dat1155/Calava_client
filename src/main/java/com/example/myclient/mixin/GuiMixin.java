package com.example.myclient.mixin;

import com.example.myclient.modules.impl.Crosshair;
import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Прячем ванильный прицел. Имя метода могли переименовать в 26.x,
// поэтому перебираем маски со звёздочкой — они перехватывают любой
// вариант названия с «rosshair» внутри. Если ни одна не совпадёт,
// мод не упадёт: require = 0 разрешает ноль совпадений
@Mixin(Gui.class)
public abstract class GuiMixin {

    @Inject(method = {
            "renderCrosshair*",
            "rendercrosshair*",
            "renderCrossHair*",
            "render*Crosshair*",
            "render*crosshair*"
    }, at = @At("HEAD"), cancellable = true, require = 0)
    private void calava$hideVanillaCrosshair(CallbackInfo ci) {
        if (Crosshair.isActive()) {
            ci.cancel();
        }
    }
}
