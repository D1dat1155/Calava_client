package com.example.myclient.modules;

// Базовый модуль CALAVA. Порядок аргументов: (категория, имя) —
// как в реальных модулях (Sprint, Crosshair). Хук tick() публичный:
// его вызывают наследники и обходчик в MyClient каждый игровой тик.
public abstract class Module {

    private final String category;
    private final String name;
    private boolean enabled;

    protected Module(String category, String name) {
        this(category, name, false);
    }

    protected Module(String category, String name, boolean enabledByDefault) {
        this.category = category;
        this.name = name;
        this.enabled = enabledByDefault;
    }

    public String getCategory() {
        return category;
    }

    public String getName() {
        return name;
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

    // Основной хук — публичный, потому что MyClient вызывает его снаружи
    public void tick() {
    }

    // Дополнительные хуки, если где-то в коде используются
    protected void onEnable() {
    }

    protected void onDisable() {
    }

    protected void onToggle(boolean now) {
    }
}
