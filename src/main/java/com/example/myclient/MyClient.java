package com.example.myclient;

import com.example.myclient.gui.ClickGui;
import com.example.myclient.modules.ModuleManager;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.Command;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Environment(EnvType.CLIENT)
public class MyClient implements ClientModInitializer {

    // Громкая метка в логе — по слову CALAVA легко найти наши строки
    public static final Logger LOGGER = LoggerFactory.getLogger("CalavaClient");

    public static KeyMapping openMenu;
    public static ModuleManager moduleManager;

    // R — код 82
    private static final int KEY_R = 82;

    // Флаг «надо открыть меню на следующем тике»
    private static boolean pendingOpen = false;

    @Override
    public void onInitializeClient() {
        LOGGER.info("CALAVA: мод загружается...");

        moduleManager = new ModuleManager();

        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("myclient", "main"));

        openMenu = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.myclient.openmenu",
                InputConstants.Type.KEYBOARD,
                KEY_R,
                category
        ));

        // Команда НЕ открывает меню сразу: чат закроется и утащит меню за собой.
        // Ставим флаг, а меню откроем на следующем тике, когда чат уже закрыт
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ClientCommands.literal("calava").executes(ctx -> {
                    pendingOpen = true;
                    return Command.SINGLE_SUCCESS;
                }))
        );

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            moduleManager.onTick();

            // Меню из команды: открываем, когда чат уже точно закрылся
            if (pendingOpen) {
                pendingOpen = false;
                LOGGER.info("CALAVA: открываю меню");
                client.setScreenAndShow(new ClickGui());
            }

            // Меню по клавише (для тех, у кого есть клавиатура)
            while (openMenu.consumeClick()) {
                LOGGER.info("CALAVA: открываю меню по клавише");
                client.setScreenAndShow(new ClickGui());
            }
        });

        LOGGER.info("CALAVA: мод загружен полностью");
    }
}
