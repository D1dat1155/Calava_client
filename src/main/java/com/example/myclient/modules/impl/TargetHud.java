package com.example.myclient.modules.impl;

import com.example.myclient.MyClient;
import com.example.myclient.modules.Module;
import net.minecraft.client.Minecraft;

import java.lang.reflect.Field;

// TargetHud: хранит цель под прицелом и обновляет её каждый тик.
// Рендер делает ваш TargetHud из пакета gui — он вызывает
// hasFreshTarget() и getTarget().
public class TargetHud extends Module {

    private Object target;
    private long lastSeen;

    public TargetHud() {
        super("Visuals", "TargetHud");
    }

    public static TargetHud get() {
        return MyClient.mm == null ? null : MyClient.mm.get(TargetHud.class);
    }

    public boolean hasFreshTarget() {
        return target != null
                && System.currentTimeMillis() - lastSeen < 1500;
    }

    // Универсальный тип: ваш код присваивает результат в LivingEntity,
    // компилятор выведет тип сам, unchecked-предупреждение — норма.
    @SuppressWarnings("unchecked")
    public <T> T getTarget() {
        return (T) target;
    }

    @Override
    public void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        Object entity = pickEntity(mc);
        if (entity != null && entity != mc.player) {
            target = entity;
            lastSeen = System.currentTimeMillis();
        }
    }

    private static Object pickEntity(Minecraft mc) {
        try {
            for (Field f : mc.getClass().getDeclaredFields()) {
                String n = f.getName().toLowerCase();
                if (n.contains("crosshairpick")) {
                    f.setAccessible(true);
                    return f.get(mc);
                }
            }
            // запасной вариант: поле типа Entity, но не сам игрок
            for (Field f : mc.getClass().getDeclaredFields()) {
                if (f.getType().getSimpleName().equals("Entity")) {
                    f.setAccessible(true);
                    Object v = f.get(mc);
                    if (v != null && v != mc.player) {
                        return v;
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }
}
