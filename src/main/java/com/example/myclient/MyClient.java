package com.example.myclient;

import com.example.myclient.gui.ClickGui;
import com.example.myclient.modules.ModuleManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

@Environment(EnvType.CLIENT)
public class MyClient implements ClientModInitializer {

    public static KeyBinding openMenu;
    public static ModuleManager moduleManager;

    @Override
    public void onInitializeClient() {
        moduleManager = new ModuleManager();

        openMenu = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.myclient.openmenu",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                "category.myclient"
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            moduleManager.onTick(); // обновляем включённые модули

            while (openMenu.wasPressed()) {
                client.setScreen(new ClickGui());
            }
        });
    }
}
