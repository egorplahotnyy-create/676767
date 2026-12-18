package dev.visualclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.Map;

/** Бинды на функции и на команды. Клавиши опрашиваются напрямую, поэтому они не мешают настройкам управления. */
public final class Binds {
    private static final boolean[] COM_DOWN = new boolean[GLFW.GLFW_KEY_LAST + 1];

    private static boolean valid(int key) {
        return key >= GLFW.GLFW_KEY_SPACE && key <= GLFW.GLFW_KEY_LAST;
    }

    private static boolean down(int key) {
        long window = GLFW.glfwGetCurrentContext();
        return window != 0 && valid(key) && GLFW.glfwGetKey(window, key) == GLFW.GLFW_PRESS;
    }

    /** Для режима HOLD: зажата ли клавиша функции прямо сейчас. */
    public static boolean held(Module m) {
        MinecraftClient mc = MinecraftClient.getInstance();
        return mc.currentScreen == null && down(m.key);
    }

    public static void tick(MinecraftClient mc) {
        boolean free = mc.currentScreen == null && mc.player != null;
        boolean changed = false;
        for (Module m : Module.values()) {
            boolean now = down(m.key);
            boolean pressed = now && !m.wasDown;
            m.wasDown = now;
            if (!pressed) continue;
            if (m == Module.ITEM_SCROLLER && m.enabled && mc.currentScreen instanceof HandledScreen<?> hs
                    && ItemMover.isContainer(hs)) {
                ItemMover.moveToContainer(hs);
                continue;
            }
            if (!free) continue;
            switch (m.mode) {
                case TOGGLE -> {
                    m.enabled = !m.enabled;
                    mc.player.sendMessage(Text.literal(m.title + (m.enabled ? " §aON" : " §cOFF")), true);
                    changed = true;
                }
                case ACTION -> {
                    if (m == Module.CLICK_PEARL && m.enabled) ClickPearl.trigger(mc);
                }
                case HOLD -> { }
            }
        }
        if (changed) Config.save();

        // Бинды на команды: нажатие сразу отправляет команду или сообщение.
        for (Map.Entry<Integer, String> e : Config.comBinds().entrySet()) {
            int k = e.getKey();
            if (!valid(k)) continue;
            boolean now = down(k);
            boolean pressed = now && !COM_DOWN[k];
            COM_DOWN[k] = now;
            if (pressed && free) Commands.run(mc, e.getValue());
        }
    }

    public static String name(int key) {
        if (!valid(key)) return "-";
        try {
            return InputUtil.Type.KEYSYM.createFromCode(key).getLocalizedText().getString().toUpperCase();
        } catch (RuntimeException e) {
            return "K" + key;
        }
    }

    /** Разбор названия клавиши из команды: g, f4, right.shift ... Меньше нуля: none или неизвестная. */
    public static int parse(String text) {
        if (text.equalsIgnoreCase("none") || text.equals("-")) return -1;
        try {
            return InputUtil.fromTranslationKey("key.keyboard." + text.toLowerCase()).getCode();
        } catch (RuntimeException e) {
            return -2;
        }
    }
}
