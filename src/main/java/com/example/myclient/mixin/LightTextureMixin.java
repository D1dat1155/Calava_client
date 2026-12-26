package com.example.myclient.mixin;

import com.example.myclient.modules.impl.Fullbright;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Возвращаем максимальную освещённость, пока включён Fullbright.
// Класс света в 26.3 переехал, поэтому целимся по строке и помечаем цель
// как «возможно отсутствующую»: если она не найдётся, игра не упадёт
@Pseudo
@Mixin(targets = "net.minecraft.client.renderer.LightTexture", remap = false)
public abstract class LightTextureMixin {

    @Inject(method = "getBrightness*", at = @At("RETURN"), cancellable = true, require = 0)
    private void calava$fullbright(CallbackInfoReturnable<Float> cir) {
        if (Fullbright.isActive()) {
            cir.setReturnValue(1.0f);
        }
    }
}
