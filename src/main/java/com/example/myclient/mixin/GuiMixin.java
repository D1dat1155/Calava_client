package com.example.myclient.mixin;

import com.example.myclient.modules.impl.Crosshair;
import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Прячем ванильный прицел. Имя метода могли переименовать в 26.x,
// поэтому перебираем варианты: два точных имени и шаблон по регулярке —
// так миксин найдёт метод прицела, как бы тот ни назывался
@Mixin(Gui.class)
public abstract class GuiMixin {

    @Inject(method = {
            "renderCrosshair",
            "renderCrossHair",
            "regex:render\\w*[Cc]rosshair\\w*"
    }, at = @At("HEAD"), cancellable = true, require = 0)
    private void calava$hideVanillaCrosshair(CallbackInfo ci) {
        if (Crosshair.isActive()) {
            ci.cancel();
        }
    }
}
