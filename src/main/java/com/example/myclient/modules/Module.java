package com.example.myclient.modules;

import com.example.myclient.config.ConfigManager;

public abstract class Module {

    private final String category;
    private final String name;
    private boolean enabled;

    public Module(String category, String name) {
        this(category, name, false);
    }

    // Конструктор с начальным состоянием — модуль может быть включён сразу
    public Module(String category, String name, boolean enabled) {
        this.category = category;
        this.name = name;
        this.enabled = enabled;
    }

    public String getName() {
        return name;
    }

    public String getCategory() {
        return category;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void toggle() {
        enabled = !enabled;
        if (enabled) {
            onEnable();
        } else {
            onDisable();
        }
        // Мгновенно сохраняем новое состояние в конфиг
        ConfigManager.save();
    }

    // Вызывается каждый тик, только пока модуль включён
    public void onTick() {
        if (enabled) {
            tick();
        }
    }

    protected void onEnable() {
    }

    protected void onDisable() {
    }

    protected void tick() {
    }
}
