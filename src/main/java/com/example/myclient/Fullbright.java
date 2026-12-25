package com.example.myclient.modules.impl;

import com.example.myclient.modules.Module;
import net.minecraft.client.Minecraft;

public class Fullbright extends Module {

    public Fullbright() {
        super("Visuals", "Fullbright");
    }

    @Override
    protected void onEnable() {
        Minecraft.getInstance().options.gamma().set(16.0);
    }

    @Override
    protected void onDisable() {
        Minecraft.getInstance().options.gamma().set(1.0);
    }
}
