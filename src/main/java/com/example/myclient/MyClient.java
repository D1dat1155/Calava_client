package com.example.myclient;

import com.example.myclient.gui.ClickGui;
import com.example.myclient.modules.ModuleManager;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

@Environment(EnvType.CLIENT)
public class MyClient implements ClientModInitializer {

    public static KeyMapping openMenu;
    public static ModuleManager moduleManager;

    // GLFW-константы из класспаса убрали: 344 — Right Shift
    private static final int KEY_RIGHT_SHIFT = 344;

    @Override
    public void onInitializeClient() {
        moduleManager = new ModuleManager();

        // Категория клавиш — отдельный объект с Identifier
        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("myclient", "main"));

        openMenu = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.myclient.openmenu",
                InputConstants.Type.KEYBOARD,   // в 26.3 — KEYBOARD (GLFW заменён на SDL)
                KEY_RIGHT_SHIFT,
                category
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            moduleManager.onTick();

            while (openMenu.consumeClick()) {
                // В 26.2 setScreen переименован в setScreenAndShow
                client.setScreenAndShow(new ClickGui());
            }
        });
    }
}
