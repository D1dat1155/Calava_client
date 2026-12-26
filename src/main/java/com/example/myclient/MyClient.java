package com.example.myclient;

import com.example.myclient.config.ConfigManager;
import com.example.myclient.gui.ClickGui;
import com.example.myclient.gui.CrosshairHud;
import com.example.myclient.gui.TargetHudHud;
import com.example.myclient.modules.ModuleManager;
import com.example.myclient.modules.impl.TargetHud;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.Command;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.EntityHitResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@net.fabricmc.api.Environment(net.fabricmc.api.EnvType.CLIENT)
public class MyClient implements ClientModInitializer {

    public static final Logger LOGGER = LoggerFactory.getLogger("CalavaClient");

    public static KeyMapping openMenu;
    public static ModuleManager moduleManager;

    private static final int KEY_R = 82;
    private static boolean pendingOpen = false;

    @Override
    public void onInitializeClient() {
        LOGGER.info("CALAVA: мод загружается...");

        moduleManager = new ModuleManager();

        // Восстанавливаем включённые модули из прошлого запуска
        ConfigManager.load();

        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("myclient", "main"));

        openMenu = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.myclient.openmenu",
                InputConstants.Type.KEYBOARD,
                KEY_R,
                category
        ));

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ClientCommands.literal("calava").executes(ctx -> {
                    pendingOpen = true;
                    return Command.SINGLE_SUCCESS;
                }))
        );

        HudElementRegistry.addLast(
                Identifier.fromNamespaceAndPath("myclient", "crosshair"),
                (graphics, tickCounter) -> CrosshairHud.render(graphics)
        );

        HudElementRegistry.addLast(
                Identifier.fromNamespaceAndPath("myclient", "targethud"),
                (graphics, tickCounter) -> TargetHudHud.render(graphics)
        );

        // Финальное сохранение конфига при выходе из игры
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> ConfigManager.save());

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            moduleManager.onTick();

            // Запоминаем цель: то, на что наведён прицел в центре экрана
            TargetHud th = moduleManager.get(TargetHud.class);
            if (th != null && th.isEnabled()
                    && client.hitResult instanceof EntityHitResult ehr
                    && ehr.getEntity() instanceof net.minecraft.world.entity.LivingEntity le
                    && le != client.player) {
                th.setTarget(le);
            }

            if (pendingOpen) {
                pendingOpen = false;
                client.setScreenAndShow(new ClickGui());
            }

            while (openMenu.consumeClick()) {
                client.setScreenAndShow(new ClickGui());
            }
        });

        LOGGER.info("CALAVA: мод загружен полностью");
    }
}
