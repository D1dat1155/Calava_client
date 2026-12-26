package com.example.myclient.mixin;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Гибридный HUD: вотермарк (CALAVA + FPS + координаты) и Target HUD.
// Точка входа пока страховочная: обработчик принимает только CallbackInfo,
// поэтому валиден для любого метода и не может сломать игру.
// Точную сигнатуру с GuiGraphics возьмём из дампа методов класса Gui,
// который пишет HudDumpMixin в latest.log.
@Pseudo
@Mixin(targets = "net.minecraft.client.gui.Gui")
public abstract class TargetHudMixin {

    @Inject(method = {"extractRenderState", "render"}, at = @At("TAIL"), require = 0)
    private void calava$hud(CallbackInfo ci) {
        // заглушка до уточнения сигнатуры — рисование включим следующим коммитом
    }
}
