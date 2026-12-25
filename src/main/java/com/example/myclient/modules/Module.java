package com.example.myclient.modules;

// Пока не abstract: нам нужно создавать модули-заглушки через new Module("...")
// Когда появятся настоящие модули с логикой, снова сделаем abstract и будем наследовать
public class Module {

    private final String name;
    private boolean enabled;

    public Module(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public boolean isEnabled() {
        return enabled;
    }

    // Включение/выключение с вызовом событий — так модуль сможет
    // что-то сделать в момент включения (например, вывести сообщение)
    public void setEnabled(boolean value) {
        if (enabled == value) return; // если состояние не поменялось — ничего не делаем
        enabled = value;
        if (enabled) onEnable();
        else onDisable();
    }

    // Переключить состояние на противоположное — это дёргает меню по клику
    public void toggle() {
        setEnabled(!enabled);
    }

    // Пустые хуки: их переопределят настоящие модули на следующем шаге
    protected void onEnable() {}
    protected void onDisable() {}
    public void onTick() {} // вызывается каждый игровой тик (20 раз в секунду)
}
