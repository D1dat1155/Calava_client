package com.example.myclient;

import com.example.myclient.gui.ClickGui;
import com.example.myclient.modules.ModuleManager;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.Command;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

@Environment(EnvType.CLIENT)
public class MyClient implements ClientModInitializer {

    // Громкая метка в логе — по слову CALAVA легко найти наши строки
    public static final Logger LOGGER = LoggerFactory.getLogger("CalavaClient");

    public static KeyMapping openMenu;
    public static ModuleManager moduleManager;

    // R — код 82 (клавиша остаётся рабочей для тех, у кого есть клавиатура)
    private static final int KEY_R = 82;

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

        // Чат-команда /calava — главный способ открыть меню на телефоне
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(literal("calava").executes(ctx -> {
                    var client = ctx.getSource().getClient();
                    // Экран можно открывать только с клиентского потока
                    client.send(() -> client.setScreenAndShow(new ClickGui()));
                    return Command.SINGLE_SUCCESS;
                }))
        );

        LOGGER.info("CALAVA: команда /calava зарегистрирована");

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            moduleManager.onTick();

            while (openMenu.consumeClick()) {
                LOGGER.info("CALAVA: открываю меню по клавише");
                client.setScreenAndShow(new ClickGui());
            }
        });

        LOGGER.info("CALAVA: мод загружен полностью");
    }
}
