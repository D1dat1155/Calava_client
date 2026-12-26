package com.example.myclient.mixin;

import com.example.myclient.modules.impl.Fullbright;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.world.level.LightLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Возвращаем максимальную освещённость, пока включён Fullbright.
// Настройку яркости игра обрезает до 100%, поэтому честный путь — только тут
@Mixin(LightTexture.class)
public abstract class LightTextureMixin {

    @Inject(method = "getBrightness", at = @At("RETURN"), cancellable = true)
    private void calava$fullbright(LightLayer layer, int light, CallbackInfoReturnable<Float> cir) {
        if (Fullbright.isActive()) {
            cir.setReturnValue(1.0f);
        }
    }
}
