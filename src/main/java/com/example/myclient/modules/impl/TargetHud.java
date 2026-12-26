package com.example.myclient.modules.impl;

import com.example.myclient.MyClient;
import com.example.myclient.modules.Module;
import net.minecraft.world.entity.LivingEntity;

public class TargetHud extends Module {

    private LivingEntity target;
    private long lastSeen;
    private static final long HOLD_MS = 3000; // сколько держится карточка после потери цели

    public TargetHud() {
        super("Combat", "Target HUD");
    }

    public static TargetHud get() {
        var mm = MyClient.moduleManager;
        return mm == null ? null : mm.get(TargetHud.class);
    }

    public static boolean isActive() {
        TargetHud th = get();
        return th != null && th.isEnabled();
    }

    public void setTarget(LivingEntity entity) {
        target = entity;
        lastSeen = System.currentTimeMillis();
    }

    public LivingEntity getTarget() {
        return target;
    }

    // Карточка видна, пока целимся в существо, и ещё 3 секунды после
    public boolean hasFreshTarget() {
        return target != null
                && target.isAlive()
                && System.currentTimeMillis() - lastSeen < HOLD_MS;
    }
}
