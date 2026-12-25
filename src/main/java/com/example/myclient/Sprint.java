package com.example.myclient.modules.impl;

import com.example.myclient.modules.Module;
import net.minecraft.client.Minecraft;

public class Sprint extends Module {

    public Sprint() {
        super("Movement", "Sprint");
    }

    @Override
    protected void tick() {
        var player = Minecraft.getInstance().player;
        if (player == null || player.isSpectator() || player.isShiftKeyDown()) {
            return;
        }
        // Держим спринт, пока игрок идёт вперёд
        if (player.input != null && player.input.hasForwardImpulse()) {
            player.setSprinting(true);
        }
    }
}
