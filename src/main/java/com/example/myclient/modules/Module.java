package com.example.myclient.modules;

public abstract class Module {

    private final String category;
    private final String name;
    private boolean enabled;

    public Module(String category, String name) {
        this.category = category;
        this.name = name;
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
