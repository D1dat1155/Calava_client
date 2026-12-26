package com.example.myclient.modules;

// Базовый модуль CALAVA. Поддерживает и двухаргументный, и
// трёхаргументный конструктор (третий — включён ли мод по умолчанию).
public abstract class Module {

    private final String name;
    private final String category;
    private boolean enabled;

    protected Module(String name, String category) {
        this(name, category, false);
    }

    protected Module(String name, String category, boolean enabledByDefault) {
        this.name = name;
        this.category = category;
        this.enabled = enabledByDefault;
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
        onToggle(enabled);
    }

    public void setEnabled(boolean value) {
        if (enabled != value) {
            toggle();
        }
    }

    // Хуки, которые могут переопределять модули
    protected void onEnable() {
    }

    protected void onDisable() {
    }

    protected void onToggle(boolean now) {
    }

    public void onTick() {
    }
}
