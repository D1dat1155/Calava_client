package com.example.myclient;

import com.example.myclient.config.ConfigManager;
import com.example.myclient.gui.ClickGui;
import com.example.myclient.modules.Module;
import com.example.myclient.modules.ModuleManager;
import com.example.myclient.modules.impl.Crosshair;
import com.example.myclient.modules.impl.Fullbright;
import com.example.myclient.modules.impl.Sprint;
import com.example.myclient.modules.impl.TargetHud;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;

import net.minecraft.client.Minecraft;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

// Ядро CALAVA v3.
// Главное: меню открывается командой в чате — набери .calava и Enter.
// Работает и команда /calava (регистрируется через command api).
// Плюс вотермарка, опрос клавиш и диагностика в логе.
public class MyClient implements ClientModInitializer {

    public static final Logger LOGGER = LoggerFactory.getLogger("calava");

    public static final ModuleManager mm = new ModuleManager();
    public static final ModuleManager moduleManager = mm;

    private static long cooldownUntil = 0L;
    private static int saveTimer = 0;
    private static int heartbeat = 0;
    private static boolean hudLogged = false;

    @Override
    public void onInitializeClient() {
        registerDefaults();
        ConfigManager.load();
        LOGGER.info("CALAVA v3: мод загружен, модулей: {}", mm.getModules().size());

        registerChatCommand();
        registerClientCommand();
        registerWatermark();

        ClientTickEvents.END_CLIENT_TICK.register(MyClient::tick);
    }

    private static void tick(Minecraft mc) {
        // тики включённых модулей
        try {
            for (Module m : mm.getModules()) {
                if (m.isEnabled()) {
                    m.tick();
                }
            }
        } catch (Throwable t) {
            LOGGER.warn("CALAVA: ошибка тика модуля", t);
        }

        // автосохранение конфига раз в 20 секунд
        if (++saveTimer >= 400) {
            saveTimer = 0;
            ConfigManager.save();
        }

        // «пульс» раз в 30 секунд — по нему видно, что клиент жив
        if (++heartbeat >= 600) {
            heartbeat = 0;
            LOGGER.info("CALAVA: клиент активен, тики идут");
        }

        // запасной опрос клавиш (правый Shift / G / B)
        try {
            pollKeys(mc);
        } catch (Throwable ignored) {
        }
    }

    private static void registerDefaults() {
        mm.register(new Sprint());
        mm.register(new Fullbright());
        mm.register(new Crosshair());
        mm.register(new TargetHud());
    }

    // ================= ОТКРЫТИЕ МЕНЮ =================

    public static void openMenu() {
        try {
            Minecraft mc = Minecraft.getInstance();
            if (getScreen(mc) != null) {
                return; // уже открыт какой-то экран
            }
            setScreen(mc, new ClickGui());
            cooldownUntil = System.currentTimeMillis() + 300;
            LOGGER.info("CALAVA: ClickGui открыт через чат");
        } catch (Throwable t) {
            LOGGER.warn("CALAVA: не удалось открыть ClickGui", t);
        }
    }

    // Команда в чате: .calava / !calava — сообщение не уходит в чат,
    // вместо этого открывается меню.
    private static void registerChatCommand() {
        try {
            ClientSendMessageEvents.ALLOW_CHAT.register((message) -> {
                String m = message == null ? "" : message.trim().toLowerCase();
                if (m.equals(".calava") || m.equals("!calava") || m.equals("/calava")) {
                    openMenu();
                    return false; // сообщение не отправляется
                }
                return true;
            });
            LOGGER.info("CALAVA: чат-команда активна — набери .calava в чате");
        } catch (Throwable t) {
            LOGGER.warn("CALAVA: message api недоступна", t);
        }
    }

    // Слэш-команда /calava — второй способ.
    private static void registerClientCommand() {
        try {
            ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
                try {
                    dispatcher.register(literal("calava").executes(ctx -> {
                        openMenu();
                        return 1;
                    }));
                    LOGGER.info("CALAVA: команда /calava зарегистрирована");
                } catch (Throwable t) {
                    LOGGER.warn("CALAVA: команда не зарегистрировалась", t);
                }
            });
        } catch (Throwable t) {
            LOGGER.warn("CALAVA: command api недоступна", t);
        }
    }

    // ================= ВОТЕРМАРКА =================

    private static void registerWatermark() {
        String[] registryNames = {
                "net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry",
                "net.fabricmc.fabric.api.client.rendering.v1.HudElementRegistry",
                "net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback"
        };
        for (String name : registryNames) {
            try {
                Class<?> reg = Class.forName(name);
                boolean ok;
                if (name.endsWith("HudRenderCallback")) {
                    Object event = reg.getField("EVENT").get(null);
                    Class<?> listenerIface = listenerInterface(event);
                    Method method = null;
                    for (Method candidate : event.getClass().getMethods()) {
                        if (candidate.getParameterCount() == 1
                                && candidate.getParameterTypes()[0] == listenerIface) {
                            method = candidate;
                            break;
                        }
                    }
                    ok = method != null && invoke(event, method,
                            new Object[]{proxyFor(listenerIface, "calava-hud")});
                } else {
                    ok = attachToRegistry(reg);
                }
                if (ok) {
                    if (!hudLogged) {
                        hudLogged = true;
                        LOGGER.info("CALAVA: вотермарка зарегистрирована через {}", name);
                    }
                    return;
                }
            } catch (Throwable ignored) {
                // пробуем следующий вариант
            }
        }
        LOGGER.warn("CALAVA: вотермарка НЕ зарегистрирована — пришли latest.log");
    }

    private static boolean attachToRegistry(Class<?> reg) {
        Object id = makeId();
        if (id == null) {
            return false;
        }
        for (Method m : reg.getMethods()) {
            String n = m.getName().toLowerCase();
            if (!(n.contains("attach") || n.contains("register") || n.contains("add"))) {
                continue;
            }
            Class<?>[] p = m.getParameterTypes();
            if (p.length < 2) {
                continue;
            }
            String p0 = p[0].getSimpleName();
            if (!(p0.contains("ResourceLocation") || p0.contains("Identifier"))) {
                continue;
            }
            if (!p[1].isInterface()) {
                continue;
            }
            Object[] args = new Object[p.length];
            args[0] = id;
            args[1] = proxyFor(p[1], "calava-hud-element");
            for (int i = 2; i < p.length; i++) {
                args[i] = defaultFor(p[i]);
            }
            if (invoke(null, m, args)) {
                return true;
            }
        }
        return false;
    }

    private static Object defaultFor(Class<?> c) {
        if (c == int.class) return 0;
        if (c == long.class) return 0L;
        if (c == boolean.class) return false;
        if (c == float.class) return 0f;
        if (c == double.class) return 0d;
        return null;
    }

    private static Class<?> listenerInterface(Object event) {
        for (Class<?> c : event.getClass().getInterfaces()) {
            return c;
        }
        return event.getClass();
    }

    private static Object makeId() {
        String[][] tries = {
                {"net.minecraft.resources.ResourceLocation", "fromNamespaceAndPath"},
                {"net.minecraft.resources.ResourceLocation", "of"},
                {"net.minecraft.util.ResourceLocation", "fromNamespaceAndPath"},
                {"net.minecraft.util.ResourceLocation", "of"},
                {"net.minecraft.util.Identifier", "of"}
        };
        for (String[] t : tries) {
            try {
                Class<?> c = Class.forName(t[0]);
                try {
                    Method m = c.getMethod(t[1], String.class, String.class);
                    return m.invoke(null, "calava", "watermark");
                } catch (NoSuchMethodException e) {
                    Method m = c.getMethod(t[1], String.class);
                    return m.invoke(null, "calava:watermark");
                }
            } catch (Throwable ignored) {
            }
        }
        return null;
    }

    private static Object proxyFor(Class<?> iface, String tag) {
        return Proxy.newProxyInstance(MyClient.class.getClassLoader(),
                new Class<?>[]{iface},
                (InvocationHandler) (proxy, method, args) -> {
                    if (method.getDeclaringClass() == Object.class) {
                        if (method.getName().equals("toString")) {
                            return tag;
                        }
                        return null;
                    }
                    if (args != null && args.length >= 1 && args[0] != null
                            && args[0].getClass().getSimpleName().contains("GuiGraphics")) {
                        try {
                            drawWatermark(args[0]);
                        } catch (Throwable ignored) {
                        }
                    }
                    return defaultFor(method.getReturnType());
                });
    }

    private static boolean invoke(Object target, Method m, Object[] args) {
        try {
            m.invoke(target, args);
            return true;
        } catch (Throwable e) {
            return false;
        }
    }

    private static void drawWatermark(Object graphics) {
        Minecraft mc = Minecraft.getInstance();
        Object font = fontOf(mc);
        fill(graphics, 4, 4, 4 + 58, 4 + 12, 0xE00D0D12);
        fill(graphics, 4, 4, 4 + 2, 4 + 12, 0xFF7BFFB0);
        text(graphics, font, "CALAVA", 9, 7, 0xFFE84BD7);
    }

    private static Object fontOf(Minecraft mc) {
        try {
            for (Field f : mc.getClass().getDeclaredFields()) {
                String t = f.getType().getSimpleName();
                if (t.equals("Font") || t.equals("FontRenderer")) {
                    f.setAccessible(true);
                    return f.get(mc);
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    // ================= ЗАПАСНОЙ ОПРОС КЛАВИШ =================

    private static void pollKeys(Minecraft mc) {
        try {
            if (System.currentTimeMillis() < cooldownUntil || getScreen(mc) != null) {
                return;
            }
            Class<?> glfw = Class.forName("org.lwjgl.glfw.GLFW");
            long win = windowHandle(mc);
            if (win == 0) {
                return;
            }
            Method get = glfw.getMethod("glfwGetKey", long.class, int.class);
            int press = glfw.getField("GLFW_PRESS").getInt(null);
            int[] hotkeys = {344, 71, 66}; // RightShift, G, B
            for (int code : hotkeys) {
                int state = (Integer) get.invoke(null, win, code);
                if (state == press) {
                    openMenu();
                    return;
                }
            }
        } catch (Throwable ignored) {
        }
    }

    // ---------- окно и экран через отражение ----------

    private static long windowHandle(Minecraft mc) {
        try {
            for (Method m : mc.getClass().getMethods()) {
                if (m.getParameterCount() == 0
                        && m.getReturnType().getSimpleName().contains("Window")) {
                    long h = handleOf(m.invoke(mc));
                    if (h != 0) {
                        return h;
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return 0;
    }

    private static long handleOf(Object window) {
        try {
            for (Method m : window.getClass().getMethods()) {
                if (m.getParameterCount() == 0 && m.getReturnType() == long.class) {
                    Object v = m.invoke(window);
                    if (v instanceof Long l && l != 0) {
                        return l;
                    }
                }
            }
            for (Field f : window.getClass().getDeclaredFields()) {
                if (f.getType() == long.class) {
                    f.setAccessible(true);
                    long v = f.getLong(window);
                    if (v != 0) {
                        return v;
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return 0;
    }

    private static Object getScreen(Minecraft mc) {
        try {
            for (Method m : mc.getClass().getMethods()) {
                if (m.getParameterCount() == 0
                        && m.getReturnType().getSimpleName().contains("Screen")) {
                    return m.invoke(mc);
                }
            }
            for (Field f : mc.getClass().getDeclaredFields()) {
                if (f.getType().getSimpleName().contains("Screen")) {
                    f.setAccessible(true);
                    return f.get(mc);
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static void setScreen(Minecraft mc, Object screen) throws Exception {
        for (Method m : mc.getClass().getMethods()) {
            Class<?>[] p = m.getParameterTypes();
            if (p.length == 1 && p[0].getSimpleName().contains("Screen")) {
                m.invoke(mc, screen);
                return;
            }
        }
        for (Method m : mc.getClass().getDeclaredMethods()) {
            Class<?>[] p = m.getParameterTypes();
            if (p.length == 1 && p[0].getSimpleName().contains("Screen")) {
                m.setAccessible(true);
                m.invoke(mc, screen);
                return;
            }
        }
    }

    // ---------- общие рисовалки ----------

    private static void fill(Object gui, int x1, int y1, int x2, int y2, int color) {
        try {
            for (Method m : gui.getClass().getMethods()) {
                if (m.getName().equals("fill") && m.getParameterCount() == 5
                        && m.getParameterTypes()[0] == int.class) {
                    m.invoke(gui, x1, y1, x2, y2, color);
                    return;
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static void text(Object gui, Object font, String s, int x, int y, int color) {
        try {
            for (Method m : gui.getClass().getMethods()) {
                String n = m.getName().toLowerCase();
                if (!(n.contains("drawstring") || n.contains("drawtext") || n.contains("text"))) {
                    continue;
                }
                Class<?>[] sig = m.getParameterTypes();
                if (font != null && sig.length >= 4 && sig.length <= 5
                        && String.class.isAssignableFrom(sig[1])
                        && sig[2] == int.class && sig[3] == int.class) {
                    if (sig.length == 4) {
                        m.invoke(gui, font, s, x, y);
                    } else {
                        m.invoke(gui, font, s, x, y, color);
                    }
                    return;
                }
                if (sig.length == 4 && String.class.isAssignableFrom(sig[0])
                        && sig[1] == int.class && sig[2] == int.class) {
                    m.invoke(gui, s, x, y, color);
                    return;
                }
            }
        } catch (Throwable ignored) {
        }
    }
}
