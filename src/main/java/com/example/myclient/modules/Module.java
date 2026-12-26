package com.example.myclient.modules;

// Базовый модуль CALAVA. Логику конкретных функций держат миксины,
// которые читают isEnabled() — поэтому классу достаточно состояния.
public abstract class Module {

    private final String name;
    private final String category;
    private boolean enabled;

    protected Module(String name, String category) {
        this.name = name;
        this.category = category;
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
        onToggle(enabled);
    }

    protected void onToggle(boolean now) {
        // переопределяется при необходимости
    }
}
