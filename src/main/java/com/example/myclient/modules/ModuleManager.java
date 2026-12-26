package com.example.myclient.modules;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Хранилище модулей CALAVA. Порядок категорий — как добавили.
public class ModuleManager {

    private final List<Module> modules = new ArrayList<>();

    public void register(Module m) {
        modules.add(m);
    }

    public List<String> getCategories() {
        Map<String, Integer> seen = new LinkedHashMap<>();
        for (Module m : modules) {
            seen.putIfAbsent(m.getCategory(), 0);
        }
        return new ArrayList<>(seen.keySet());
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

    public List<Module> all() {
        return new ArrayList<>(modules);
    }
}
