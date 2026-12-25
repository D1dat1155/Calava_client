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
import net.minecraft.resources.ResourceLocation;

@Environment(EnvType.CLIENT)
public class MyClient implements ClientModInitializer {

    public static KeyMapping openMenu;
    public static ModuleManager moduleManager;

    // GLFW-константы из класспаса убрали, поэтому код клавиши пишем числом.
    // 344 — Right Shift (бывший GLFW_KEY_RIGHT_SHIFT)
    private static final int KEY_RIGHT_SHIFT = 344;

    @Override
    public void onInitializeClient() {
        moduleManager = new ModuleManager();

        // С 1.21.9 категория клавиш — отдельный объект, а не строка
        KeyMapping.Category category = KeyMapping.Category.register(
                ResourceLocation.fromNamespaceAndPath("myclient", "main"));

        openMenu = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.myclient.openmenu",
                InputConstants.Type.KEYBOARD,   // <-- если компилятор не найдёт KEYBOARD, см. список ниже
                KEY_RIGHT_SHIFT,
                category
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            moduleManager.onTick();

            while (openMenu.consumeClick()) {
                client.setScreen(new ClickGui());   // <-- если setScreen переименован, см. список ниже
            }
        });
    }
}
