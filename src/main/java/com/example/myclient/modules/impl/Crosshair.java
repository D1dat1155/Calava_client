package com.example.myclient.modules.impl;

import com.example.myclient.MyClient;
import com.example.myclient.modules.Module;

public class Crosshair extends Module {

    // Прицел включён сразу после запуска — как и просил
    public Crosshair() {
        super("Visuals", "Crosshair", true);
    }

    public static boolean isActive() {
        var mm = MyClient.moduleManager;
        Crosshair c = mm == null ? null : mm.get(Crosshair.class);
        return c != null && c.isEnabled();
    }
}
