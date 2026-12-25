package com.example.myclient;

import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MyClient implements ClientModInitializer {
    public static final String MOD_ID = "myclient";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitializeClient() {
        LOGGER.info("[MyClient] Клиент инициализирован. Следующий шаг — меню по Right Shift!");
    }
}
