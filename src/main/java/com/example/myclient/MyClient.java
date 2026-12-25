package com.example.myclient;

import com.example.myclient.gui.ClickGui;
import com.example.myclient.modules.ModuleManager;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

@Environment(EnvType.CLIENT)
public class MyClient implements ClientModInitializer {

    public static KeyMapping openMenu;
    public static ModuleManager moduleManager;

    @Override
    public void onInitializeClient() {
        moduleManager = new ModuleManager();

        openMenu = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.myclient.openmenu",        // ключ перевода из lang-файла
                InputConstants.Type.KEYSYM,     // клавиша клавиатуры
                GLFW.GLFW_KEY_RIGHT_SHIFT,      // сама клавиша
                "category.myclient"             // категория в настройках
        ));

        // Каждый игровой тик: обновляем модули и ловим нажатие меню
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            moduleManager.onTick();

            while (openMenu.consumeClick()) {
                client.setScreen(new ClickGui());
            }
        });
    }
}
