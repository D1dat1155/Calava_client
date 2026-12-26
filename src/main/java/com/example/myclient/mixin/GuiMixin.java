package com.example.myclient.mixin;

import com.example.myclient.modules.impl.Crosshair;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Прячем ванильный прицел — наш рисуется поверх вместо него
@Mixin(Gui.class)
public abstract class GuiMixin {

    @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
    private void calava$hideVanillaCrosshair(GuiGraphics graphics, DeltaTracker delta, CallbackInfo ci) {
        if (Crosshair.isActive()) {
            ci.cancel();
        }
    }
}
