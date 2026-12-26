package com.example.myclient.mixin;

import com.example.myclient.modules.impl.Crosshair;
import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Прячем ванильный прицел — наш рисуется поверх вместо него.
// Обработчик без аргументов целевого метода: так он не зависит от того,
// как в 26.3 называются типы параметров, и всегда компилируется
@Mixin(Gui.class)
public abstract class GuiMixin {

    @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true, require = 0)
    private void calava$hideVanillaCrosshair(CallbackInfo ci) {
        if (Crosshair.isActive()) {
            ci.cancel();
        }
    }
}
