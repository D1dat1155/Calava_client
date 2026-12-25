package com.example.myclient.modules;

import com.example.myclient.modules.impl.Fullbright;
import com.example.myclient.modules.impl.Sprint;

import java.util.ArrayList;
import java.util.List;

public class ModuleManager {

    // Порядок категорий — как на референсе; незнакомые категории добавятся в конец
    private static final List<String> ORDER = List.of(
            "Combat", "Movement", "Visuals", "Player", "Miscellaneous");

    private final List<Module> modules = new ArrayList<>();

    public ModuleManager() {
        modules.add(new Sprint());
        modules.add(new Fullbright());
        // новые модули добавляем сюда с указанием категории
    }

    public List<Module> getModules() {
        return modules;
    }

    public List<Module> getByCategory(String category) {
        List<Module> out = new ArrayList<>();
        for (Module m : modules) {
            if (m.getCategory().equals(category)) {
                out.add(m);
            }
        }
        return out;
    }

    public List<String> getCategories() {
        List<String> cats = new ArrayList<>();
        for (String c : ORDER) {
            for (Module m : modules) {
                if (m.getCategory().equals(c) && !cats.contains(c)) {
                    cats.add(c);
                }
            }
        }
        for (Module m : modules) {
            if (!cats.contains(m.getCategory())) {
                cats.add(m.getCategory());
            }
        }
        return cats;
    }

    public void onTick() {
        for (Module m : modules) {
            m.onTick();
        }
    }
}

