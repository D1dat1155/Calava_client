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

    // GLFW-константы из класспаса убрали, код клавиши пишем числом.
    // 82 — клавиша R
    private static final int KEY_R = 82;

    @Override
    public void onInitializeClient() {
        moduleManager = new ModuleManager();

        // Категория клавиш — отдельный объект с Identifier
        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("myclient", "main"));

        openMenu = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.myclient.openmenu",
                InputConstants.Type.KEYBOARD,
                KEY_R,
                category
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            moduleManager.onTick();

            while (openMenu.consumeClick()) {
                client.setScreenAndShow(new ClickGui());
            }
        });
    }
}
