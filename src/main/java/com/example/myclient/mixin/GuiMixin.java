package com.example.myclient.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Разведка: при первом вызове любого метода класса Gui выписывает
// в latest.log все его методы с точными сигнатурами и все поля.
// Обработчик обязателен статический: инъекция может попасть
// в конструктор, где перед super() разрешены только статические.
@Pseudo
@Mixin(targets = "net.minecraft.client.gui.Gui")
public abstract class GuiMixin {

    private static boolean dumped = false;

    @Inject(method = "*", at = @At("HEAD"), require = 0)
    private static void calava$dump(CallbackInfo ci) {
        if (dumped) return;
        dumped = true;
        try {
            Class<?> cls = Class.forName("net.minecraft.client.gui.Gui");
            System.out.println("CALAVA-DUMP: методы класса Gui:");
            for (java.lang.reflect.Method m : cls.getDeclaredMethods()) {
                System.out.println("CALAVA-DUMP METHOD: " + m);
            }
            System.out.println("CALAVA-DUMP: поля класса Gui:");
            for (java.lang.reflect.Field f : cls.getDeclaredFields()) {
                System.out.println("CALAVA-DUMP FIELD: " + f);
            }
            Class<?> hud = Class.forName("net.minecraft.client.gui.Hud");
            System.out.println("CALAVA-DUMP: методы класса Hud:");
            for (java.lang.reflect.Method m : hud.getDeclaredMethods()) {
                System.out.println("CALAVA-DUMP HUD METHOD: " + m);
            }
            System.out.println("CALAVA-DUMP: поля класса Hud:");
            for (java.lang.reflect.Field f : hud.getDeclaredFields()) {
                System.out.println("CALAVA-DUMP HUD FIELD: " + f);
            }
        } catch (Throwable t) {
            System.out.println("CALAVA-DUMP FAILED: " + t);
        }
    }
}
