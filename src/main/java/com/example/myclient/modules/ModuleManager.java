package com.example.myclient.modules;

import java.util.ArrayList;
import java.util.List;

public class ModuleManager {

    private final List<Module> modules = new ArrayList<>();

    public ModuleManager() {
        // Пока это заглушки: в следующем шаге заменим их на живые модули
        modules.add(new Module("Fly"));
        modules.add(new Module("Speed"));
        modules.add(new Module("Fullbright"));
        modules.add(new Module("X-Ray"));
        modules.add(new Module("NoFall"));
    }

    public List<Module> getModules() {
        return modules;
    }

    // Поиск модуля по имени — пригодится для хоткеев и конфига
    public Module getByName(String name) {
        for (Module m : modules) {
            if (m.getName().equalsIgnoreCase(name)) return m;
        }
        return null;
    }

    // Каждый тик опрашиваем включённые модули
    public void onTick() {
        for (Module m : modules) {
            if (m.isEnabled()) m.onTick();
        }
    }
}
