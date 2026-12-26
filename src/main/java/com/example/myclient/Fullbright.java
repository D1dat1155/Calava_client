package com.example.myclient.modules.impl;

import com.example.myclient.MyClient;
import com.example.myclient.modules.Module;

public class Fullbright extends Module {

    public Fullbright() {
        super("Visuals", "Fullbright");
    }

    // Спрашивают миксины света: включён ли модуль
    public static boolean isActive() {
        var mm = MyClient.moduleManager;
        Fullbright f = mm == null ? null : mm.get(Fullbright.class);
        return f != null && f.isEnabled();
    }
}
