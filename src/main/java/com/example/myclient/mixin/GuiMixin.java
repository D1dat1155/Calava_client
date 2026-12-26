package com.example.myclient.mixin;

import com.example.myclient.modules.impl.Crosshair;
import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Прячем ванильный прицел. В этой сборке Mixin принимают только точные
// имена методов (маски и regex запрещены без refmap), поэтому перебираем
// два варианта написания. require = 0 разрешает ноль совпадений —
// если имя переименовали, игра не упадёт, а наш прицел всё равно рисуется
@Mixin(Gui.class)
public abstract class GuiMixin {

    @Inject(method = {"renderCrosshair", "renderCrossHair"},
            at = @At("HEAD"), cancellable = true, require = 0)
    private void calava$hideVanillaCrosshair(CallbackInfo ci) {
        if (Crosshair.isActive()) {
            ci.cancel();
        }
    }
}
