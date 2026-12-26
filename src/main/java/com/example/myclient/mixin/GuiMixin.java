package com.example.myclient.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Разведка: при первом вызове любого метода класса Gui выписывает
// в latest.log все его методы с точными сигнатурами и все поля.
// По этому дампу пишется точная инъекция для HUD и прицела.
@Pseudo
@Mixin(targets = "net.minecraft.client.gui.Gui")
public abstract class GuiMixin {

    private static boolean dumped = false;

    @Inject(method = "*", at = @At("HEAD"), require = 0)
    private void calava$dump(CallbackInfo ci) {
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
            Class<?> ggx = Class.forName("net.minecraft.client.gui.GuiGraphicsExtractor");
            System.out.println("CALAVA-DUMP: конструкторы GuiGraphicsExtractor:");
            for (java.lang.reflect.Constructor<?> c : ggx.getDeclaredConstructors()) {
                System.out.println("CALAVA-DUMP CTOR: " + c);
            }
        } catch (Throwable t) {
            System.out.println("CALAVA-DUMP FAILED: " + t);
        }
    }
}
